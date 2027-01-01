package com.example.data.repository

import com.example.data.engine.CricketEngine
import com.example.data.local.BackupManager
import com.example.data.local.BallEntity
import com.example.data.local.MatchDao
import com.example.data.local.MatchEntity
import com.example.data.local.PlayerProfileDao
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.RosterSerializer
import com.example.data.local.SavedTeamDao
import com.example.data.local.SavedTeamEntity
import com.example.data.local.TournamentDao
import com.example.data.local.TournamentEntity
import com.example.data.model.ExtraType
import com.example.data.model.MatchSnapshot
import com.example.data.model.PlayerCareerStats
import com.example.data.model.TournamentSnapshot
import com.example.data.model.TurfRecords
import com.example.data.model.WicketType
import com.example.data.live.Follows
import com.example.data.sync.PhoneSync
import com.example.data.transfer.TransferredMatchBundle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class MatchRepository(
    private val matchDao: MatchDao,
    private val playerProfileDao: PlayerProfileDao,
    private val savedTeamDao: SavedTeamDao,
    private val tournamentDao: TournamentDao
) {

    fun observeAllProfiles(): Flow<List<PlayerProfileEntity>> =
        playerProfileDao.observeAllProfiles()

    fun observeSavedTeams(): Flow<List<SavedTeamEntity>> =
        savedTeamDao.observeAllTeams()

    fun observeAllMatchSnapshots(): Flow<List<MatchSnapshot>> =
        combine(
            matchDao.observeAllMatches(),
            matchDao.observeAllBalls()
        ) { matches, allBalls ->
            val ballsByMatch = allBalls.groupBy { it.matchId }
            matches.map { match ->
                CricketEngine.computeMatchSnapshot(match, ballsByMatch[match.id].orEmpty())
            }
        }

    fun observeDeletedMatchSnapshots(): Flow<List<MatchSnapshot>> =
        combine(
            matchDao.observeDeletedMatches(),
            matchDao.observeAllBalls()
        ) { matches, allBalls ->
            val ballsByMatch = allBalls.groupBy { it.matchId }
            matches.map { match ->
                CricketEngine.computeMatchSnapshot(match, ballsByMatch[match.id].orEmpty())
            }
        }

    fun observeMatchSnapshot(matchId: Long): Flow<MatchSnapshot?> =
        combine(
            matchDao.observeMatch(matchId),
            matchDao.observeBallsForMatch(matchId)
        ) { match, balls ->
            match?.takeIf { !it.isDeleted }?.let { CricketEngine.computeMatchSnapshot(it, balls) }
        }

    fun observeTournamentSnapshots(): Flow<List<TournamentSnapshot>> =
        combine(
            tournamentDao.observeAllTournaments(),
            observeAllMatchSnapshots()
        ) { tournaments, allMatches ->
            val byTournament = allMatches.filter { it.match.tournamentId != null }.groupBy { it.match.tournamentId }
            tournaments.map { tr ->
                CricketEngine.computeTournamentSnapshot(tr, byTournament[tr.id].orEmpty())
            }
        }

    fun observeTournamentSnapshot(tournamentId: Long): Flow<TournamentSnapshot?> =
        combine(
            tournamentDao.observeTournament(tournamentId),
            observeAllMatchSnapshots()
        ) { tournament, allMatches ->
            tournament?.let { tr ->
                val trMatches = allMatches.filter { it.match.tournamentId == tr.id }
                CricketEngine.computeTournamentSnapshot(tr, trMatches)
            }
        }

    fun observePlayerCareerStats(): Flow<List<PlayerCareerStats>> =
        combine(
            playerProfileDao.observeAllProfiles(),
            observeAllMatchSnapshots()
        ) { profiles, snapshots ->
            CricketEngine.computeCareerStats(profiles, snapshots)
        }

    fun observeTurfRecords(): Flow<TurfRecords> =
        observeAllMatchSnapshots().combine(playerProfileDao.observeAllProfiles()) { snapshots, _ ->
            CricketEngine.computeTurfRecords(snapshots)
        }

    // Player Profile CRUD
    suspend fun setShotZone(ballId: Long, zone: Int) = matchDao.setShotZone(ballId, zone)

    suspend fun savePlayerProfile(profile: PlayerProfileEntity): Long {
        return if (profile.id == 0L) {
            playerProfileDao.insertProfile(profile)
        } else {
            playerProfileDao.updateProfile(profile)
            profile.id
        }
    }

    suspend fun deletePlayerProfile(id: Long) {
        playerProfileDao.deleteProfileById(id)
    }

    // Saved Teams CRUD
    suspend fun saveTeam(team: SavedTeamEntity): Long {
        return if (team.id == 0L) {
            savedTeamDao.insertTeam(team)
        } else {
            savedTeamDao.updateTeam(team)
            team.id
        }
    }

    suspend fun deleteTeam(id: Long) {
        savedTeamDao.deleteTeamById(id)
    }

    // Tournaments CRUD & Round-Robin / Knockout Fixture Generation
    suspend fun createTournamentWithFixtures(
        name: String,
        season: String,
        format: String,
        totalOvers: Int,
        playersPerTeam: Int,
        teamNames: List<String>
    ): Long {
        val cleanTeams = teamNames.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanTeams.size < 2) return 0L

        val savedTeamsByName = savedTeamDao.getAllTeamsOnce().associateBy { it.name.trim().lowercase() }

        val tournamentId = tournamentDao.insertTournament(
            TournamentEntity(
                name = name.trim().ifBlank { "TurfBox Cup" },
                season = season.trim().ifBlank { "Season 1" },
                format = format,
                totalOvers = totalOvers.coerceIn(1, 50),
                playersPerTeam = playersPerTeam.coerceIn(2, 11),
                teamNamesSerialized = RosterSerializer.serialize(cleanTeams)
            )
        )

        val pairs = mutableListOf<Pair<String, String>>()
        if (format == "Knockout") {
            var i = 0
            while (i + 1 < cleanTeams.size) {
                pairs.add(cleanTeams[i] to cleanTeams[i + 1])
                i += 2
            }
        } else {
            // Round-robin League fixtures
            for (i in cleanTeams.indices) {
                for (j in (i + 1) until cleanTeams.size) {
                    pairs.add(cleanTeams[i] to cleanTeams[j])
                }
            }
        }

        pairs.forEachIndexed { idx, (teamA, teamB) ->
            val savedA = savedTeamsByName[teamA.lowercase()]
            val savedB = savedTeamsByName[teamB.lowercase()]
            val rosterA = buildRoster(savedA, teamA, playersPerTeam)
            val rosterB = buildRoster(savedB, teamB, playersPerTeam)

            matchDao.insertMatch(
                MatchEntity(
                    teamAName = teamA,
                    teamBName = teamB,
                    teamAPlayersSerialized = RosterSerializer.serialize(rosterA),
                    teamBPlayersSerialized = RosterSerializer.serialize(rosterB),
                    totalOvers = totalOvers.coerceIn(1, 50),
                    playersPerTeam = playersPerTeam.coerceIn(2, 11),
                    tossWinner = "A",
                    tossDecision = "BAT",
                    lastManStanding = true,
                    status = "SCHEDULED",
                    currentInnings = 1,
                    inn1Opener1 = "",
                    inn1Opener2 = "",
                    inn1OpeningBowler = "",
                    activeStriker = "",
                    activeNonStriker = "",
                    activeBowler = "",
                    matchTitle = "Match ${idx + 1}: $teamA vs $teamB",
                    teamACaptain = rosterA.firstOrNull().orEmpty(),
                    teamBCaptain = rosterB.firstOrNull().orEmpty(),
                    tournamentId = tournamentId
                )
            )
        }

        return tournamentId
    }

    private fun buildRoster(saved: SavedTeamEntity?, teamName: String, count: Int): List<String> {
        // The captain first, so a captain is always in the squad that plays
        val existing = saved?.let { t ->
            RosterSerializer.deserialize(t.playersSerialized).sortedByDescending { it.equals(t.captainName.trim(), ignoreCase = true) }
        }.orEmpty()
        return if (existing.size >= count) {
            existing.take(count)
        } else if (existing.size >= 2) {
            existing // ponytail: real squad shorter than the format plays as-is, no dummy names
        } else {
            val shortPrefix = teamName.split(" ").firstOrNull()?.take(8) ?: "Player"
            existing + List(count - existing.size) { "$shortPrefix ${existing.size + it + 1}" }
        }
    }

    suspend fun deleteTournament(tournamentId: Long) {
        val matches = matchDao.getAllMatchesOnce().filter { it.tournamentId == tournamentId }
        matches.forEach { matchDao.deleteMatchById(it.id) }
        tournamentDao.deleteTournamentById(tournamentId)
    }

    // Matches CRUD
    suspend fun createMatch(
        teamAName: String,
        teamBName: String,
        teamAPlayers: List<String>,
        teamBPlayers: List<String>,
        totalOvers: Int,
        playersPerTeam: Int,
        tossWinner: String,
        tossDecision: String,
        lastManStanding: Boolean,
        wideRunValue: Int,
        noBallRunValue: Int,
        reballOnWide: Boolean,
        reballOnNoBall: Boolean,
        wicketPenaltyRuns: Int,
        opener1: String,
        opener2: String,
        openingBowler: String,
        venue: String = "Box Cricket Turf",
        ballType: String = "Tennis Ball",
        matchType: String = "Box Cricket",
        groundSize: String = "Small (Indoor)",
        masterOversPerInnings: Int = 0,
        masterOverRunMultiplier: Int = 2,
        masterOverWicketPenalty: Int = -10,
        masterOverDoubleExtras: Boolean = true,
        allowRetire: Boolean = true,
        matchTitle: String = ""
    ): Long {
        val cleanA = teamAName.trim().ifBlank { "Team 1" }
        val cleanB = teamBName.trim().ifBlank { "Team 2" }
        val cleanMasterOvers = masterOversPerInnings.coerceIn(0, 2)
        val cleanMultiplier = 2
        val cleanPenalty = -kotlin.math.abs(masterOverWicketPenalty).coerceIn(0, 50)
        val match = MatchEntity(
            teamAName = cleanA,
            teamBName = cleanB,
            teamAPlayersSerialized = RosterSerializer.serialize(teamAPlayers),
            teamBPlayersSerialized = RosterSerializer.serialize(teamBPlayers),
            totalOvers = totalOvers.coerceIn(1, 50),
            playersPerTeam = playersPerTeam.coerceIn(2, 15),
            tossWinner = tossWinner,
            tossDecision = tossDecision,
            lastManStanding = lastManStanding,
            wideRunValue = wideRunValue,
            noBallRunValue = noBallRunValue,
            reballOnWide = reballOnWide,
            reballOnNoBall = reballOnNoBall,
            wicketPenaltyRuns = wicketPenaltyRuns,
            status = "IN_PROGRESS",
            currentInnings = 1,
            inn1Opener1 = opener1,
            inn1Opener2 = opener2,
            inn1OpeningBowler = openingBowler,
            activeStriker = opener1,
            activeNonStriker = if (playersPerTeam > 1) opener2 else "",
            activeBowler = openingBowler,
            venue = venue.trim().ifBlank { "Box Cricket Turf" },
            ballType = ballType.trim().ifBlank { "Tennis Ball" },
            matchType = matchType,
            groundSize = groundSize,
            enableMasterOver = cleanMasterOvers > 0,
            masterOversPerInnings = cleanMasterOvers,
            masterOverRunMultiplier = cleanMultiplier,
            masterOverWicketPenalty = cleanPenalty,
            masterOverDoubleExtras = masterOverDoubleExtras,
            allowRetire = allowRetire,
            matchTitle = matchTitle.trim().ifBlank { "$cleanA vs $cleanB" },
            teamACaptain = teamAPlayers.firstOrNull().orEmpty(),
            teamBCaptain = teamBPlayers.firstOrNull().orEmpty()
        )
        return matchDao.insertMatch(match)
    }

    suspend fun createRematch(
        sourceMatchId: Long,
        tossWinner: String? = null,
        tossDecision: String? = null
    ): Long? {
        val old = matchDao.getMatchById(sourceMatchId) ?: return null
        val teamAPlayers = RosterSerializer.deserialize(old.teamAPlayersSerialized)
        val teamBPlayers = RosterSerializer.deserialize(old.teamBPlayersSerialized)
        val resolvedTossWinner = when (tossWinner?.uppercase()) {
            "A", "B" -> tossWinner.uppercase()
            else -> if (old.tossWinner == "A") "B" else "A"
        }
        val resolvedTossDecision = when (tossDecision?.uppercase()) {
            "BAT", "BOWL" -> tossDecision.uppercase()
            else -> old.tossDecision
        }
        return createMatch(
            teamAName = old.teamAName,
            teamBName = old.teamBName,
            teamAPlayers = teamAPlayers,
            teamBPlayers = teamBPlayers,
            totalOvers = old.totalOvers,
            playersPerTeam = old.playersPerTeam,
            tossWinner = resolvedTossWinner,
            tossDecision = resolvedTossDecision,
            lastManStanding = old.lastManStanding,
            wideRunValue = old.wideRunValue,
            noBallRunValue = old.noBallRunValue,
            reballOnWide = old.reballOnWide,
            reballOnNoBall = old.reballOnNoBall,
            wicketPenaltyRuns = old.wicketPenaltyRuns,
            opener1 = "",
            opener2 = "",
            openingBowler = "",
            venue = old.venue,
            ballType = old.ballType,
            matchType = old.matchType,
            groundSize = old.groundSize,
            masterOversPerInnings = old.masterOversPerInnings,
            masterOverRunMultiplier = old.masterOverRunMultiplier,
            masterOverWicketPenalty = old.masterOverWicketPenalty,
            masterOverDoubleExtras = old.masterOverDoubleExtras,
            allowRetire = old.allowRetire,
            matchTitle = old.matchTitle
        )
    }

    suspend fun updateMasterOverRules(
        matchId: Long,
        masterOversPerInnings: Int,
        runMultiplier: Int,
        wicketPenalty: Int,
        doubleExtras: Boolean
    ) {
        val match = matchDao.getMatchById(matchId) ?: return
        val cleanCount = masterOversPerInnings.coerceIn(0, 2)
        val cleanMult = 2
        val cleanPenalty = -kotlin.math.abs(wicketPenalty).coerceIn(0, 50)
        saveMatch(
            match.copy(
                enableMasterOver = cleanCount > 0,
                masterOversPerInnings = cleanCount,
                masterOverRunMultiplier = cleanMult,
                masterOverWicketPenalty = cleanPenalty,
                masterOverDoubleExtras = doubleExtras,
                masterOverActiveInCurrentOver = if (cleanCount == 0) false else match.masterOverActiveInCurrentOver,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleMasterOverActive(matchId: Long) {
        val match = matchDao.getMatchById(matchId) ?: return
        val allowed = match.masterOversPerInnings
        if (allowed <= 0) return

        val turningOn = !match.masterOverActiveInCurrentOver
        if (turningOn) {
            val allBalls = matchDao.getBallsForMatch(matchId)
            val snap = CricketEngine.computeMatchSnapshot(match, allBalls)
            val inn = snap.activeInnings
            val alreadyConsumedOtherOvers = if (inn.currentOverHasMasterBall) inn.masterOversUsed - 1 else inn.masterOversUsed
            if (alreadyConsumedOtherOvers >= allowed) return
        }

        saveMatch(
            match.copy(
                masterOverActiveInCurrentOver = turningOn,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun recordDelivery(
        matchId: Long,
        runsScored: Int,
        extraType: ExtraType = ExtraType.NONE,
        isWicket: Boolean = false,
        wicketType: WicketType = WicketType.NONE,
        dismissedBatterName: String = "",
        fielderName: String = "",
        nextBatterName: String = "",
        endInningsOnWicket: Boolean = false
    ) {
        val match = matchDao.getMatchById(matchId) ?: return
        val allBalls = matchDao.getBallsForMatch(matchId)
        val snapshot = CricketEngine.computeMatchSnapshot(match, allBalls)
        val innings = snapshot.activeInnings

        if (innings.isCompleted || snapshot.isMatchOver || snapshot.isInningsBreak || innings.needsOpeningSelection || innings.needsNewBowler) return
        if (innings.striker.isBlank() || innings.currentBowler.isBlank()) return

        val bowler = innings.currentBowler

        val isLegalDelivery = when (extraType) {
            ExtraType.WIDE -> !match.reballOnWide
            ExtraType.NO_BALL -> !match.reballOnNoBall
            else -> true
        }

        val extraRuns = when (extraType) {
            ExtraType.WIDE -> match.wideRunValue
            ExtraType.NO_BALL -> match.noBallRunValue
            else -> 0
        }

        val nextLegalBallInOver = if (isLegalDelivery) innings.ballsInCurrentOver + 1 else innings.ballsInCurrentOver
        val willCompleteOver = isLegalDelivery && nextLegalBallInOver >= 6

        var afterStriker = innings.striker
        var afterNonStriker = innings.nonStriker

        val shouldRotateOnRuns = !innings.isLastManActive &&
            afterNonStriker.isNotBlank() &&
            (runsScored % 2 == 1)

        if (shouldRotateOnRuns) {
            val tmp = afterStriker
            afterStriker = afterNonStriker
            afterNonStriker = tmp
        }

        var minPlayersPerTeam = match.playersPerTeam
        var declareCurrentInnings = false

        val actualDismissed = if (isWicket) dismissedBatterName.ifBlank { innings.striker } else ""
        if (isWicket) {
            val newWicketsCount = innings.wickets + 1
            val incoming = nextBatterName.trim()

            if (incoming.isNotBlank()) {
                val alreadyOut = innings.batters.any { it.name.equals(incoming, ignoreCase = true) && it.isOut }
                val survivor = if (afterStriker == actualDismissed) afterNonStriker else afterStriker
                val sameAsSurvivor = survivor.isNotBlank() && survivor.equals(incoming, ignoreCase = true)
                if (alreadyOut || sameAsSurvivor) return

                if (afterStriker == actualDismissed) {
                    afterStriker = incoming
                } else if (afterNonStriker == actualDismissed) {
                    afterNonStriker = incoming
                } else {
                    afterStriker = incoming
                }

                val activeCreaseCount = listOf(afterStriker, afterNonStriker).count { it.isNotBlank() }
                val requiredTeamSize = if (match.lastManStanding) {
                    newWicketsCount + activeCreaseCount
                } else {
                    maxOf(newWicketsCount + activeCreaseCount, newWicketsCount + 1)
                }
                minPlayersPerTeam = maxOf(match.playersPerTeam, requiredTeamSize).coerceIn(2, 15)
            } else if (endInningsOnWicket) {
                if (afterStriker == actualDismissed) afterStriker = ""
                if (afterNonStriker == actualDismissed) afterNonStriker = ""
                declareCurrentInnings = true
            } else {
                val entersLastMan = match.lastManStanding && newWicketsCount == (innings.maxWickets - 1)
                val allOut = newWicketsCount >= innings.maxWickets

                if (allOut) {
                    if (afterStriker == actualDismissed) afterStriker = ""
                    if (afterNonStriker == actualDismissed) afterNonStriker = ""
                } else if (entersLastMan) {
                    val survivor = if (actualDismissed == afterStriker) afterNonStriker else afterStriker
                    afterStriker = survivor
                    afterNonStriker = ""
                } else {
                    return
                }
            }
        }

        if (willCompleteOver && afterStriker.isNotBlank() && afterNonStriker.isNotBlank()) {
            val tmp = afterStriker
            afterStriker = afterNonStriker
            afterNonStriker = tmp
        }

        val afterBowler = if (willCompleteOver) "" else bowler
        val nextSeq = (allBalls.maxOfOrNull { it.sequenceNumber } ?: 0) + 1

        val ball = BallEntity(
            matchId = matchId,
            inningsNumber = snapshot.activeInningsNumber,
            sequenceNumber = nextSeq,
            overNumber = innings.completedOvers,
            ballInOver = nextLegalBallInOver,
            strikerName = innings.striker,
            nonStrikerName = innings.nonStriker,
            bowlerName = bowler,
            runsScored = runsScored,
            extraRuns = extraRuns,
            extraType = extraType.code,
            isLegalDelivery = isLegalDelivery,
            isManualOverAdvance = false,
            isMasterOver = match.masterOversPerInnings > 0 && match.masterOverActiveInCurrentOver,
            isWicket = isWicket,
            wicketType = if (isWicket) wicketType.code else WicketType.NONE.code,
            dismissedBatterName = actualDismissed,
            fielderName = fielderName,
            afterStrikerName = afterStriker,
            afterNonStrikerName = afterNonStriker,
            afterBowlerName = afterBowler
        )

        matchDao.insertBall(ball)
        syncMatchStatusAndRoster(
            matchId = matchId,
            activeStriker = afterStriker,
            activeNonStriker = afterNonStriker,
            activeBowler = afterBowler,
            resetMasterOver = willCompleteOver,
            minPlayersPerTeam = minPlayersPerTeam,
            declareCurrentInnings = declareCurrentInnings
        )
    }

    suspend fun advanceOverManually(matchId: Long) {
        val match = matchDao.getMatchById(matchId) ?: return
        val allBalls = matchDao.getBallsForMatch(matchId)
        val snapshot = CricketEngine.computeMatchSnapshot(match, allBalls)
        val innings = snapshot.activeInnings

        if (innings.isCompleted || snapshot.isMatchOver || snapshot.isInningsBreak || innings.needsOpeningSelection || innings.needsNewBowler) return
        if (innings.striker.isBlank() || innings.currentBowler.isBlank()) return

        val bowler = innings.currentBowler

        var afterStriker = innings.striker
        var afterNonStriker = innings.nonStriker
        if (!innings.isLastManActive && afterStriker.isNotBlank() && afterNonStriker.isNotBlank()) {
            val tmp = afterStriker
            afterStriker = afterNonStriker
            afterNonStriker = tmp
        }

        val nextSeq = (allBalls.maxOfOrNull { it.sequenceNumber } ?: 0) + 1
        val manualOverBall = BallEntity(
            matchId = matchId,
            inningsNumber = snapshot.activeInningsNumber,
            sequenceNumber = nextSeq,
            overNumber = innings.completedOvers,
            ballInOver = 6,
            strikerName = innings.striker,
            nonStrikerName = innings.nonStriker,
            bowlerName = bowler,
            runsScored = 0,
            extraRuns = 0,
            extraType = ExtraType.MANUAL_OVER.code,
            isLegalDelivery = false,
            isManualOverAdvance = true,
            isMasterOver = false,
            isWicket = false,
            wicketType = WicketType.NONE.code,
            afterStrikerName = afterStriker,
            afterNonStrikerName = afterNonStriker,
            afterBowlerName = ""
        )

        matchDao.insertBall(manualOverBall)
        syncMatchStatusAndRoster(
            matchId = matchId,
            activeStriker = afterStriker,
            activeNonStriker = afterNonStriker,
            activeBowler = "",
            resetMasterOver = true
        )
    }

    /**
     * Fixes the runs or extra type of an already-recorded ball. Only types with the same legality
     * are allowed (a legal ball can't become a re-bowled wide), so over/ball numbering stays valid.
     * ponytail: later balls keep their recorded batters; only the latest ball's strike is re-rotated.
     */
    suspend fun editBall(matchId: Long, ballId: Long, runs: Int, extraType: ExtraType) {
        val match = matchDao.getMatchById(matchId) ?: return
        val allBalls = matchDao.getBallsForMatch(matchId)
        val ball = allBalls.firstOrNull { it.id == ballId } ?: return
        if (ball.isManualOverAdvance || extraType == ExtraType.MANUAL_OVER) return
        if (isLegal(match, extraType) != ball.isLegalDelivery) return

        var updated = ball.copy(
            runsScored = runs.coerceIn(0, 7),
            extraType = extraType.code,
            extraRuns = when (extraType) {
                ExtraType.WIDE -> match.wideRunValue
                ExtraType.NO_BALL -> match.noBallRunValue
                else -> 0
            }
        )
        val isLatest = ball.sequenceNumber == allBalls.maxOf { it.sequenceNumber }
        val parityChanged = (ball.runsScored % 2) != (updated.runsScored % 2)
        if (isLatest && parityChanged && !ball.isWicket &&
            updated.afterStrikerName.isNotBlank() && updated.afterNonStrikerName.isNotBlank()
        ) {
            updated = updated.copy(afterStrikerName = ball.afterNonStrikerName, afterNonStrikerName = ball.afterStrikerName)
        }
        matchDao.updateBalls(listOf(updated))
        syncMatchStatusAndRoster(
            matchId = matchId,
            activeStriker = if (isLatest) updated.afterStrikerName else match.activeStriker,
            activeNonStriker = if (isLatest) updated.afterNonStrikerName else match.activeNonStriker,
            activeBowler = match.activeBowler,
            resetMasterOver = false
        )
    }

    private fun isLegal(match: MatchEntity, extraType: ExtraType): Boolean = when (extraType) {
        ExtraType.WIDE -> !match.reballOnWide
        ExtraType.NO_BALL -> !match.reballOnNoBall
        ExtraType.MANUAL_OVER -> false
        else -> true
    }

    suspend fun undoLastBall(matchId: Long) {
        val match = matchDao.getMatchById(matchId) ?: return
        val allBalls = matchDao.getBallsForMatch(matchId)
        val lastBall = allBalls.maxByOrNull { it.sequenceNumber }

        val remainingBalls: List<BallEntity>
        val updatedMatch: MatchEntity
        if (match.currentInnings == 2 && lastBall?.inningsNumber != 2) {
            // 2nd innings openers picked but no ball bowled yet: undo only that choice, keep every ball
            remainingBalls = allBalls
            updatedMatch = match.copy(
                currentInnings = 1,
                inn2Declared = false,
                inn2Opener1 = "",
                inn2Opener2 = "",
                inn2OpeningBowler = "",
                activeStriker = "",
                activeNonStriker = "",
                activeBowler = "",
                masterOverActiveInCurrentOver = false,
                updatedAt = System.currentTimeMillis()
            )
        } else {
            if (lastBall == null) return
            matchDao.deleteBallById(lastBall.id)
            remainingBalls = allBalls.filter { it.id != lastBall.id }
            // The ball itself records who was batting and bowling, so go back to exactly that
            updatedMatch = match.copy(
                currentInnings = lastBall.inningsNumber,
                inn1Declared = if (lastBall.inningsNumber == 1) false else match.inn1Declared,
                inn2Declared = if (lastBall.inningsNumber == 2) false else match.inn2Declared,
                activeStriker = lastBall.strikerName,
                activeNonStriker = lastBall.nonStrikerName,
                activeBowler = lastBall.bowlerName,
                masterOverActiveInCurrentOver = lastBall.isMasterOver,
                updatedAt = System.currentTimeMillis()
            )
        }
        val snapshot = CricketEngine.computeMatchSnapshot(updatedMatch, remainingBalls)
        val status = when {
            snapshot.isMatchOver -> "COMPLETED"
            snapshot.isInningsBreak -> "INNINGS_BREAK"
            else -> "IN_PROGRESS"
        }
        saveMatch(
            updatedMatch.copy(
                status = status,
                resultSummary = snapshot.resultText
            )
        )
    }

    suspend fun swapStrike(matchId: Long) {
        val match = matchDao.getMatchById(matchId) ?: return
        val allBalls = matchDao.getBallsForMatch(matchId)
        val snapshot = CricketEngine.computeMatchSnapshot(match, allBalls)
        val inn = snapshot.activeInnings
        if (inn.isLastManActive || inn.nonStriker.isBlank()) return
        saveMatch(
            match.copy(
                activeStriker = inn.nonStriker,
                activeNonStriker = inn.striker,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun selectBowler(matchId: Long, bowlerName: String) {
        val match = matchDao.getMatchById(matchId) ?: return
        val cleanName = bowlerName.trim()
        if (cleanName.isBlank()) return

        val allBalls = matchDao.getBallsForMatch(matchId)
        val snapshot = CricketEngine.computeMatchSnapshot(match, allBalls)
        val activeInn = snapshot.activeInnings
        var updatedMatch = match.copy(
            activeBowler = cleanName,
            updatedAt = System.currentTimeMillis()
        )

        if (cleanName !in activeInn.bowlingRoster) {
            if (activeInn.bowlingTeamName == match.teamAName) {
                val list = RosterSerializer.deserialize(match.teamAPlayersSerialized) + cleanName
                updatedMatch = updatedMatch.copy(teamAPlayersSerialized = RosterSerializer.serialize(list))
            } else {
                val list = RosterSerializer.deserialize(match.teamBPlayersSerialized) + cleanName
                updatedMatch = updatedMatch.copy(teamBPlayersSerialized = RosterSerializer.serialize(list))
            }
        }
        saveMatch(updatedMatch)
    }

    suspend fun changeBatter(
        matchId: Long,
        isStriker: Boolean,
        newBatterName: String,
        replacePreviousBallsInInnings: Boolean = false
    ) {
        val match = matchDao.getMatchById(matchId) ?: return
        val rawName = newBatterName.trim()
        if (rawName.isBlank()) return

        val allBalls = matchDao.getBallsForMatch(matchId)
        val snapshot = CricketEngine.computeMatchSnapshot(match, allBalls)
        val activeInn = snapshot.activeInnings
        if (snapshot.isMatchOver || snapshot.isInningsBreak || activeInn.isCompleted) return

        // Reuse exact casing if the player is already in the batting squad
        val cleanName = activeInn.battingRoster.firstOrNull { it.equals(rawName, ignoreCase = true) } ?: rawName
        val oldBatter = if (isStriker) activeInn.striker else activeInn.nonStriker
        val otherBatter = if (isStriker) activeInn.nonStriker else activeInn.striker

        if (cleanName.equals(oldBatter, ignoreCase = true)) return

        // If user picked the player already at the other end, simply swap strike
        if (otherBatter.isNotBlank() && cleanName.equals(otherBatter, ignoreCase = true)) {
            if (!activeInn.isLastManActive) {
                swapStrike(matchId)
            }
            return
        }

        // Reject selecting a batter who is already dismissed in this innings
        val isAlreadyOut = activeInn.batters.any { it.name.equals(cleanName, ignoreCase = true) && it.isOut }
        if (isAlreadyOut) return

        val newStriker = if (isStriker) cleanName else activeInn.striker
        val newNonStriker = if (isStriker) activeInn.nonStriker else cleanName
        val activeInningsNumber = snapshot.activeInningsNumber
        val currentInningsBalls = allBalls.filter { it.inningsNumber == activeInningsNumber }

        // Only allow transferring prior balls if the new batter has not already batted in this innings
        val newBatterHasPriorBalls = activeInn.batters.any {
            it.name.equals(cleanName, ignoreCase = true) && (it.ballsFaced > 0 || it.runs != 0)
        }
        val shouldTransferHistory = replacePreviousBallsInInnings && oldBatter.isNotBlank() && !newBatterHasPriorBalls
        val shouldUpdateOpener = shouldTransferHistory || currentInningsBalls.isEmpty()

        var updatedMatch = match.copy(
            activeStriker = newStriker,
            activeNonStriker = newNonStriker,
            updatedAt = System.currentTimeMillis()
        )

        if (shouldUpdateOpener) {
            if (activeInningsNumber == 1) {
                val updatedOp1 = when {
                    oldBatter.isNotBlank() && updatedMatch.inn1Opener1 == oldBatter -> cleanName
                    currentInningsBalls.isEmpty() && isStriker -> cleanName
                    else -> updatedMatch.inn1Opener1
                }
                val updatedOp2 = when {
                    oldBatter.isNotBlank() && updatedMatch.inn1Opener2 == oldBatter -> cleanName
                    currentInningsBalls.isEmpty() && !isStriker -> cleanName
                    else -> updatedMatch.inn1Opener2
                }
                updatedMatch = updatedMatch.copy(
                    inn1Opener1 = updatedOp1,
                    inn1Opener2 = updatedOp2
                )
            } else {
                val updatedOp1 = when {
                    oldBatter.isNotBlank() && updatedMatch.inn2Opener1 == oldBatter -> cleanName
                    currentInningsBalls.isEmpty() && isStriker -> cleanName
                    else -> updatedMatch.inn2Opener1
                }
                val updatedOp2 = when {
                    oldBatter.isNotBlank() && updatedMatch.inn2Opener2 == oldBatter -> cleanName
                    currentInningsBalls.isEmpty() && !isStriker -> cleanName
                    else -> updatedMatch.inn2Opener2
                }
                updatedMatch = updatedMatch.copy(
                    inn2Opener1 = updatedOp1,
                    inn2Opener2 = updatedOp2
                )
            }
        }

        // Add newly typed batter to batting team's roster automatically
        if (activeInn.battingRoster.none { it.equals(cleanName, ignoreCase = true) }) {
            if (activeInn.battingTeamName == match.teamAName) {
                val list = RosterSerializer.deserialize(match.teamAPlayersSerialized) + cleanName
                updatedMatch = updatedMatch.copy(teamAPlayersSerialized = RosterSerializer.serialize(list))
            } else {
                val list = RosterSerializer.deserialize(match.teamBPlayersSerialized) + cleanName
                updatedMatch = updatedMatch.copy(teamBPlayersSerialized = RosterSerializer.serialize(list))
            }
        }

        val updatedBallsForCalc = if (shouldTransferHistory && currentInningsBalls.isNotEmpty()) {
            val changedBalls = mutableListOf<BallEntity>()
            val remappedAll = allBalls.map { ball ->
                if (ball.inningsNumber != activeInningsNumber) {
                    ball
                } else {
                    val rewritten = ball.copy(
                        strikerName = if (ball.strikerName == oldBatter) cleanName else ball.strikerName,
                        nonStrikerName = if (ball.nonStrikerName == oldBatter) cleanName else ball.nonStrikerName,
                        afterStrikerName = if (ball.afterStrikerName == oldBatter) cleanName else ball.afterStrikerName,
                        afterNonStrikerName = if (ball.afterNonStrikerName == oldBatter) cleanName else ball.afterNonStrikerName,
                        dismissedBatterName = if (ball.dismissedBatterName == oldBatter) cleanName else ball.dismissedBatterName
                    )
                    if (rewritten != ball) {
                        changedBalls.add(rewritten)
                    }
                    rewritten
                }
            }
            if (changedBalls.isNotEmpty()) {
                matchDao.updateBalls(changedBalls)
            }
            remappedAll
        } else {
            allBalls
        }

        val finalSnap = CricketEngine.computeMatchSnapshot(updatedMatch, updatedBallsForCalc)
        val status = when {
            finalSnap.isMatchOver -> "COMPLETED"
            finalSnap.isInningsBreak -> "INNINGS_BREAK"
            else -> "IN_PROGRESS"
        }
        saveMatch(
            updatedMatch.copy(
                status = status,
                resultSummary = finalSnap.resultText
            )
        )
    }

    /** Parks a freshly created match as SCHEDULED; toss and openers are picked when it is opened. */
    suspend fun markScheduled(matchId: Long) {
        val m = matchDao.getMatchById(matchId) ?: return
        saveMatch(
            m.copy(
                status = "SCHEDULED",
                inn1Opener1 = "", inn1Opener2 = "", inn1OpeningBowler = "",
                activeStriker = "", activeNonStriker = "", activeBowler = "",
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    /** Toss for a scheduled match; ignored once balls are bowled. */
    suspend fun setToss(matchId: Long, tossWinner: String, tossDecision: String) {
        val m = matchDao.getMatchById(matchId) ?: return
        if (m.status != "SCHEDULED" || matchDao.getBallsForMatch(matchId).isNotEmpty()) return
        saveMatch(m.copy(tossWinner = tossWinner, tossDecision = tossDecision, updatedAt = System.currentTimeMillis()))
    }

    suspend fun startFirstInnings(
        matchId: Long,
        opener1: String,
        opener2: String,
        openingBowler: String
    ) {
        val match = matchDao.getMatchById(matchId) ?: return
        val cleanOp1 = opener1.trim()
        val cleanOp2 = if (match.playersPerTeam > 1) opener2.trim() else ""
        val cleanBowler = openingBowler.trim()
        if (cleanOp1.isBlank() || cleanBowler.isBlank()) return
        if (match.playersPerTeam > 1 && (cleanOp2.isBlank() || cleanOp2.equals(cleanOp1, ignoreCase = true))) return

        val teamABatsFirst = (match.tossWinner == "A" && match.tossDecision == "BAT") ||
            (match.tossWinner == "B" && match.tossDecision == "BOWL")
        val teamA = RosterSerializer.deserialize(match.teamAPlayersSerialized).toMutableList()
        val teamB = RosterSerializer.deserialize(match.teamBPlayersSerialized).toMutableList()
        val batList = if (teamABatsFirst) teamA else teamB
        val bowlList = if (teamABatsFirst) teamB else teamA
        if (cleanOp1 !in batList) batList.add(cleanOp1)
        if (cleanOp2.isNotBlank() && cleanOp2 !in batList) batList.add(cleanOp2)
        if (cleanBowler !in bowlList) bowlList.add(cleanBowler)

        val updated = match.copy(
            currentInnings = 1,
            status = "IN_PROGRESS",
            teamAPlayersSerialized = RosterSerializer.serialize(teamA),
            teamBPlayersSerialized = RosterSerializer.serialize(teamB),
            inn1Opener1 = cleanOp1,
            inn1Opener2 = cleanOp2,
            inn1OpeningBowler = cleanBowler,
            activeStriker = cleanOp1,
            activeNonStriker = cleanOp2,
            activeBowler = cleanBowler,
            updatedAt = System.currentTimeMillis()
        )
        saveMatch(updated)
    }

    suspend fun startSecondInnings(
        matchId: Long,
        opener1: String,
        opener2: String,
        openingBowler: String
    ) {
        val match = matchDao.getMatchById(matchId) ?: return
        val cleanOp1 = opener1.trim()
        val cleanOp2 = if (match.playersPerTeam > 1) opener2.trim() else ""
        val cleanBowler = openingBowler.trim()
        if (cleanOp1.isBlank() || cleanBowler.isBlank()) return
        if (match.playersPerTeam > 1 && (cleanOp2.isBlank() || cleanOp2.equals(cleanOp1, ignoreCase = true))) return

        val teamABatsFirst = (match.tossWinner == "A" && match.tossDecision == "BAT") ||
            (match.tossWinner == "B" && match.tossDecision == "BOWL")
        val teamA = RosterSerializer.deserialize(match.teamAPlayersSerialized).toMutableList()
        val teamB = RosterSerializer.deserialize(match.teamBPlayersSerialized).toMutableList()
        val batList = if (teamABatsFirst) teamB else teamA
        val bowlList = if (teamABatsFirst) teamA else teamB
        if (cleanOp1 !in batList) batList.add(cleanOp1)
        if (cleanOp2.isNotBlank() && cleanOp2 !in batList) batList.add(cleanOp2)
        if (cleanBowler !in bowlList) bowlList.add(cleanBowler)

        val updated = match.copy(
            currentInnings = 2,
            status = "IN_PROGRESS",
            teamAPlayersSerialized = RosterSerializer.serialize(teamA),
            teamBPlayersSerialized = RosterSerializer.serialize(teamB),
            inn2Opener1 = cleanOp1,
            inn2Opener2 = cleanOp2,
            inn2OpeningBowler = cleanBowler,
            activeStriker = cleanOp1,
            activeNonStriker = cleanOp2,
            activeBowler = cleanBowler,
            masterOverActiveInCurrentOver = false,
            updatedAt = System.currentTimeMillis()
        )
        saveMatch(updated)
    }

    suspend fun declareCurrentInnings(matchId: Long) {
        val match = matchDao.getMatchById(matchId) ?: return
        val allBalls = matchDao.getBallsForMatch(matchId)
        val updated = if (match.currentInnings == 1) {
            match.copy(inn1Declared = true, updatedAt = System.currentTimeMillis())
        } else {
            match.copy(inn2Declared = true, updatedAt = System.currentTimeMillis())
        }
        val snapshot = CricketEngine.computeMatchSnapshot(updated, allBalls)
        val status = when {
            snapshot.isMatchOver -> "COMPLETED"
            snapshot.isInningsBreak -> "INNINGS_BREAK"
            else -> "IN_PROGRESS"
        }
        saveMatch(
            updated.copy(
                status = status,
                resultSummary = snapshot.resultText
            )
        )
    }

    suspend fun moveMatchToRecycleBin(matchId: Long) {
        matchDao.softDeleteMatch(matchId, System.currentTimeMillis())
    }

    suspend fun restoreMatchFromRecycleBin(matchId: Long) {
        matchDao.restoreMatch(matchId, System.currentTimeMillis())
    }

    suspend fun emptyRecycleBin() {
        matchDao.emptyRecycleBin()
    }

    suspend fun deleteMatch(matchId: Long) {
        matchDao.deleteMatchById(matchId)
    }

    suspend fun updateMatchTotalOvers(matchId: Long, newTotalOvers: Int) {
        val match = matchDao.getMatchById(matchId) ?: return
        val allBalls = matchDao.getBallsForMatch(matchId)
        val snap = CricketEngine.computeMatchSnapshot(match, allBalls)
        val active = snap.activeInnings
        val minRequiredOvers = (active.completedOvers + if (active.ballsInCurrentOver > 0) 1 else 0).coerceAtLeast(1)
        val cleanOvers = newTotalOvers.coerceIn(minRequiredOvers, 50)
        val updated = match.copy(
            totalOvers = cleanOvers,
            updatedAt = System.currentTimeMillis()
        )
        val finalSnap = CricketEngine.computeMatchSnapshot(updated, allBalls)
        val status = when {
            finalSnap.isMatchOver -> "COMPLETED"
            finalSnap.isInningsBreak -> "INNINGS_BREAK"
            else -> "IN_PROGRESS"
        }
        saveMatch(
            updated.copy(
                status = status,
                resultSummary = finalSnap.resultText
            )
        )
    }

    suspend fun addPlayerToMatch(
        matchId: Long,
        isTeamA: Boolean,
        playerName: String,
        increaseTeamSize: Boolean = true
    ) {
        val clean = playerName.trim()
        if (clean.isBlank()) return
        val match = matchDao.getMatchById(matchId) ?: return
        val allBalls = matchDao.getBallsForMatch(matchId)

        val rosterA = RosterSerializer.deserialize(match.teamAPlayersSerialized).toMutableList()
        val rosterB = RosterSerializer.deserialize(match.teamBPlayersSerialized).toMutableList()
        val targetRoster = if (isTeamA) rosterA else rosterB

        if (targetRoster.any { it.equals(clean, ignoreCase = true) }) return
        targetRoster.add(clean)

        val newPlayersPerTeam = if (increaseTeamSize) {
            maxOf(match.playersPerTeam, targetRoster.size).coerceIn(2, 15)
        } else {
            match.playersPerTeam
        }

        val updated = match.copy(
            teamAPlayersSerialized = RosterSerializer.serialize(rosterA),
            teamBPlayersSerialized = RosterSerializer.serialize(rosterB),
            playersPerTeam = newPlayersPerTeam,
            updatedAt = System.currentTimeMillis()
        )
        val finalSnap = CricketEngine.computeMatchSnapshot(updated, allBalls)
        val status = when {
            finalSnap.isMatchOver -> "COMPLETED"
            finalSnap.isInningsBreak -> "INNINGS_BREAK"
            else -> "IN_PROGRESS"
        }
        saveMatch(
            updated.copy(
                status = status,
                resultSummary = finalSnap.resultText
            )
        )
    }

    suspend fun addBatterToCrease(
        matchId: Long,
        playerName: String
    ) {
        val clean = playerName.trim()
        if (clean.isBlank()) return
        val match = matchDao.getMatchById(matchId) ?: return
        val allBalls = matchDao.getBallsForMatch(matchId)
        val snapshot = CricketEngine.computeMatchSnapshot(match, allBalls)
        val activeInn = snapshot.activeInnings
        if (snapshot.isMatchOver || snapshot.isInningsBreak || activeInn.isCompleted) return

        val alreadyOut = activeInn.batters.any { it.name.equals(clean, ignoreCase = true) && it.isOut }
        val alreadyBatting = clean.equals(activeInn.striker, ignoreCase = true) ||
            clean.equals(activeInn.nonStriker, ignoreCase = true)
        if (alreadyOut || alreadyBatting) return

        val isTeamABatting = activeInn.battingTeamName == match.teamAName
        val rosterA = RosterSerializer.deserialize(match.teamAPlayersSerialized).toMutableList()
        val rosterB = RosterSerializer.deserialize(match.teamBPlayersSerialized).toMutableList()
        val battingRoster = if (isTeamABatting) rosterA else rosterB
        if (battingRoster.none { it.equals(clean, ignoreCase = true) }) {
            battingRoster.add(clean)
        }

        val newStriker = if (activeInn.striker.isBlank()) clean else activeInn.striker
        val newNonStriker = if (activeInn.striker.isBlank()) activeInn.nonStriker else clean
        val newPlayersPerTeam = maxOf(
            match.playersPerTeam,
            battingRoster.size,
            activeInn.wickets + 2
        ).coerceIn(2, 15)

        val updated = match.copy(
            teamAPlayersSerialized = RosterSerializer.serialize(rosterA),
            teamBPlayersSerialized = RosterSerializer.serialize(rosterB),
            playersPerTeam = newPlayersPerTeam,
            activeStriker = newStriker,
            activeNonStriker = newNonStriker,
            updatedAt = System.currentTimeMillis()
        )
        val finalSnap = CricketEngine.computeMatchSnapshot(updated, allBalls)
        val status = when {
            finalSnap.isMatchOver -> "COMPLETED"
            finalSnap.isInningsBreak -> "INNINGS_BREAK"
            else -> "IN_PROGRESS"
        }
        saveMatch(
            updated.copy(
                status = status,
                resultSummary = finalSnap.resultText
            )
        )
    }

    suspend fun updateMatchCaptains(
        matchId: Long,
        teamACaptain: String,
        teamBCaptain: String
    ) {
        val match = matchDao.getMatchById(matchId) ?: return
        saveMatch(
            match.copy(
                teamACaptain = teamACaptain.trim(),
                teamBCaptain = teamBCaptain.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    // Offline JSON Backup & Restore + Clear Data
    suspend fun exportAllDataJson(): String {
        return BackupManager.exportToJson(
            profiles = playerProfileDao.getAllProfilesOnce(),
            teams = savedTeamDao.getAllTeamsOnce(),
            tournaments = tournamentDao.getAllTournamentsOnce(),
            matches = matchDao.getAllMatchesOnce(),
            balls = matchDao.getAllBallsOnce()
        )
    }

    suspend fun importAllDataJson(json: String): Result<String> {
        return runCatching {
            val parsed = BackupManager.parseBackupJson(json)
            clearAllData(keepSharing = true)

            parsed.profiles.forEach { playerProfileDao.insertProfile(it) }
            parsed.teams.forEach { savedTeamDao.insertTeam(it) }

            val tournamentIdMap = mutableMapOf<Long, Long>()
            parsed.tournaments.forEach { (oldId, tr) ->
                val newId = tournamentDao.insertTournament(tr)
                tournamentIdMap[oldId] = newId
            }

            val matchIdMap = mutableMapOf<Long, Long>()
            parsed.matches.forEach { (oldId, oldTournamentId, match) ->
                val mappedTournamentId = oldTournamentId?.let { tournamentIdMap[it] }
                val newId = matchDao.insertMatch(match.copy(tournamentId = mappedTournamentId))
                matchIdMap[oldId] = newId
            }

            parsed.balls.forEach { (oldMatchId, ball) ->
                val newMatchId = matchIdMap[oldMatchId]
                if (newMatchId != null) {
                    matchDao.insertBall(ball.copy(matchId = newMatchId))
                }
            }

            "Restored ${parsed.matches.size} matches, ${parsed.teams.size} teams, ${parsed.profiles.size} players & ${parsed.tournaments.size} tournaments"
        }
    }

    suspend fun exportSingleMatchBundle(matchId: Long): TransferredMatchBundle? {
        val match = matchDao.getMatchById(matchId) ?: return null
        val balls = matchDao.getBallsForMatch(matchId).sortedBy { it.sequenceNumber }
        val rosterNames = (
            RosterSerializer.deserialize(match.teamAPlayersSerialized) +
                RosterSerializer.deserialize(match.teamBPlayersSerialized)
            ).map { it.trim().lowercase() }.toSet()
        val matchingProfiles = playerProfileDao.getAllProfilesOnce()
            .filter { it.name.trim().lowercase() in rosterNames }
        return TransferredMatchBundle(
            match = match,
            balls = balls,
            profiles = matchingProfiles
        )
    }

    suspend fun importTransferredMatch(bundle: TransferredMatchBundle): Long {
        val existingNames = playerProfileDao.getAllProfilesOnce()
            .map { it.name.trim().lowercase() }
            .toSet()
        bundle.profiles.forEach { profile ->
            val key = profile.name.trim().lowercase()
            if (key.isNotBlank() && key !in existingNames) {
                playerProfileDao.insertProfile(profile.copy(id = 0L))
            }
        }

        val newMatchId = matchDao.insertMatch(
            bundle.match.copy(
                id = 0L,
                tournamentId = null,
                updatedAt = System.currentTimeMillis()
            )
        )

        bundle.balls.sortedBy { it.sequenceNumber }.forEach { ball ->
            matchDao.insertBall(
                ball.copy(
                    id = 0L,
                    matchId = newMatchId
                )
            )
        }

        return newMatchId
    }

    /** [keepSharing]: a backup is put back right after this, so "Share all my matches" stays as it was. */
    suspend fun clearAllData(keepSharing: Boolean = false) {
        PhoneSync.disconnectCurrent(keepSharing)
        if (!keepSharing) Follows.clearCurrent()
        matchDao.deleteAllBalls()
        matchDao.deleteAllMatches()
        tournamentDao.deleteAllTournaments()
        savedTeamDao.deleteAllTeams()
        playerProfileDao.deleteAllProfiles()
    }

    /** Every match update goes through here, so a player who joins mid-match is also kept in My Teams and Players. */
    private suspend fun saveMatch(match: MatchEntity) {
        val before = matchDao.getMatchById(match.id)
        matchDao.updateMatch(match)
        if (before == null) return
        keepNewPlayers(match.teamAName, before.teamAPlayersSerialized, match.teamAPlayersSerialized)
        keepNewPlayers(match.teamBName, before.teamBPlayersSerialized, match.teamBPlayersSerialized)
    }

    private suspend fun keepNewPlayers(teamName: String, rosterBefore: String, rosterAfter: String) {
        val added = RosterSerializer.added(rosterBefore, rosterAfter)
        if (added.isEmpty()) return

        val known = playerProfileDao.getAllProfilesOnce().map { it.name.trim().lowercase() }.toSet()
        added.filter { it.lowercase() !in known }.forEach { playerProfileDao.insertProfile(PlayerProfileEntity(name = it)) }

        val team = savedTeamDao.getAllTeamsOnce().firstOrNull { it.name.trim().equals(teamName.trim(), ignoreCase = true) } ?: return
        val missing = RosterSerializer.added(team.playersSerialized, RosterSerializer.serialize(added))
        if (missing.isNotEmpty()) {
            val squad = RosterSerializer.deserialize(team.playersSerialized) + missing
            savedTeamDao.updateTeam(team.copy(playersSerialized = RosterSerializer.serialize(squad)))
        }
    }

    private suspend fun syncMatchStatusAndRoster(
        matchId: Long,
        activeStriker: String,
        activeNonStriker: String,
        activeBowler: String,
        resetMasterOver: Boolean,
        minPlayersPerTeam: Int = 0,
        declareCurrentInnings: Boolean = false
    ) {
        val match = matchDao.getMatchById(matchId) ?: return
        val allBalls = matchDao.getBallsForMatch(matchId)
        var updatedMatch = match.copy(
            playersPerTeam = maxOf(match.playersPerTeam, minPlayersPerTeam).coerceIn(2, 15),
            inn1Declared = if (declareCurrentInnings && match.currentInnings == 1) true else match.inn1Declared,
            inn2Declared = if (declareCurrentInnings && match.currentInnings == 2) true else match.inn2Declared,
            activeStriker = activeStriker,
            activeNonStriker = activeNonStriker,
            activeBowler = activeBowler,
            masterOverActiveInCurrentOver = if (resetMasterOver) false else match.masterOverActiveInCurrentOver,
            updatedAt = System.currentTimeMillis()
        )

        val preSnap = CricketEngine.computeMatchSnapshot(updatedMatch, allBalls)
        val battingTeam = preSnap.activeInnings.battingTeamName
        val roster = preSnap.activeInnings.battingRoster.toMutableList()
        var rosterChanged = false
        listOf(activeStriker, activeNonStriker).filter { it.isNotBlank() }.forEach { player ->
            if (roster.none { it.equals(player, ignoreCase = true) }) {
                roster.add(player)
                rosterChanged = true
            }
        }
        if (rosterChanged) {
            updatedMatch = if (battingTeam == match.teamAName) {
                updatedMatch.copy(
                    teamAPlayersSerialized = RosterSerializer.serialize(roster),
                    playersPerTeam = maxOf(updatedMatch.playersPerTeam, roster.size).coerceIn(2, 15)
                )
            } else {
                updatedMatch.copy(
                    teamBPlayersSerialized = RosterSerializer.serialize(roster),
                    playersPerTeam = maxOf(updatedMatch.playersPerTeam, roster.size).coerceIn(2, 15)
                )
            }
        }

        val finalSnap = CricketEngine.computeMatchSnapshot(updatedMatch, allBalls)
        val status = when {
            finalSnap.isMatchOver -> "COMPLETED"
            finalSnap.isInningsBreak -> "INNINGS_BREAK"
            else -> "IN_PROGRESS"
        }
        saveMatch(
            updatedMatch.copy(
                status = status,
                resultSummary = finalSnap.resultText
            )
        )
    }
}
