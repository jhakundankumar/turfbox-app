package com.example

import com.example.data.engine.CricketEngine
import com.example.data.local.BallEntity
import com.example.data.local.MatchDao
import com.example.data.local.MatchEntity
import com.example.data.local.PlayerProfileDao
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.SavedTeamDao
import com.example.data.local.SavedTeamEntity
import com.example.data.local.TournamentDao
import com.example.data.local.TournamentEntity
import com.example.data.model.ExtraType
import com.example.data.model.WicketType
import com.example.data.repository.MatchRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerSelectionFlowTest {

    private class InMemoryMatchDao : MatchDao {
        val matches = LinkedHashMap<Long, MatchEntity>()
        val balls = mutableListOf<BallEntity>()
        private var nextMatchId = 1L
        private var nextBallId = 1L

        override fun observeAllMatches(): Flow<List<MatchEntity>> = flowOf(matches.values.filter { !it.isDeleted })
        override suspend fun getAllMatchesOnce(): List<MatchEntity> = matches.values.filter { !it.isDeleted }
        override fun observeDeletedMatches(): Flow<List<MatchEntity>> = flowOf(matches.values.filter { it.isDeleted })
        override suspend fun getDeletedMatchesOnce(): List<MatchEntity> = matches.values.filter { it.isDeleted }
        override fun observeMatchesByTournament(tournamentId: Long): Flow<List<MatchEntity>> =
            flowOf(matches.values.filter { it.tournamentId == tournamentId && !it.isDeleted })
        override fun observeMatch(matchId: Long): Flow<MatchEntity?> = flowOf(matches[matchId])
        override suspend fun getMatchById(matchId: Long): MatchEntity? = matches[matchId]

        override suspend fun insertMatch(match: MatchEntity): Long {
            val id = if (match.id == 0L) nextMatchId++ else match.id
            matches[id] = match.copy(id = id)
            return id
        }

        override suspend fun updateMatch(match: MatchEntity) {
            matches[match.id] = match
        }

        override suspend fun softDeleteMatch(matchId: Long, deletedAt: Long) {
            matches[matchId]?.let { matches[matchId] = it.copy(isDeleted = true, deletedAt = deletedAt) }
        }

        override suspend fun restoreMatch(matchId: Long, restoredAt: Long) {
            matches[matchId]?.let { matches[matchId] = it.copy(isDeleted = false, deletedAt = 0L) }
        }

        override suspend fun deleteMatchById(matchId: Long) {
            matches.remove(matchId)
        }

        override suspend fun emptyRecycleBin() {
            matches.entries.removeIf { it.value.isDeleted }
        }

        override suspend fun deleteAllMatches() {
            matches.clear()
        }

        override fun observeBallsForMatch(matchId: Long): Flow<List<BallEntity>> =
            flowOf(balls.filter { it.matchId == matchId }.sortedBy { it.sequenceNumber })

        override fun observeAllBalls(): Flow<List<BallEntity>> = flowOf(balls.toList())
        override suspend fun getAllBallsOnce(): List<BallEntity> = balls.toList()
        override suspend fun getBallsForMatch(matchId: Long): List<BallEntity> =
            balls.filter { it.matchId == matchId }.sortedBy { it.sequenceNumber }

        override suspend fun insertBall(ball: BallEntity): Long {
            val id = if (ball.id == 0L) nextBallId++ else ball.id
            balls.add(ball.copy(id = id))
            return id
        }

        override suspend fun updateBalls(balls: List<BallEntity>) {
            balls.forEach { updated ->
                val idx = this.balls.indexOfFirst { it.id == updated.id }
                if (idx >= 0) this.balls[idx] = updated
            }
        }

        override suspend fun deleteBallById(ballId: Long) {
            balls.removeIf { it.id == ballId }
        }

        override suspend fun deleteAllBalls() {
            balls.clear()
        }

        override suspend fun setShotZone(ballId: Long, zone: Int) {
            val idx = balls.indexOfFirst { it.id == ballId }
            if (idx >= 0) balls[idx] = balls[idx].copy(shotZone = zone)
        }
    }

    private class EmptyProfileDao : PlayerProfileDao {
        override fun observeAllProfiles(): Flow<List<PlayerProfileEntity>> = flowOf(emptyList())
        override suspend fun getAllProfilesOnce(): List<PlayerProfileEntity> = emptyList()
        override suspend fun insertProfile(profile: PlayerProfileEntity): Long = 1L
        override suspend fun updateProfile(profile: PlayerProfileEntity) {}
        override suspend fun deleteProfileById(id: Long) {}
        override suspend fun deleteAllProfiles() {}
    }

    private class EmptySavedTeamDao : SavedTeamDao {
        override fun observeAllTeams(): Flow<List<SavedTeamEntity>> = flowOf(emptyList())
        override suspend fun getAllTeamsOnce(): List<SavedTeamEntity> = emptyList()
        override suspend fun insertTeam(team: SavedTeamEntity): Long = 1L
        override suspend fun updateTeam(team: SavedTeamEntity) {}
        override suspend fun deleteTeamById(id: Long) {}
        override suspend fun deleteAllTeams() {}
    }

    private class InMemoryTournamentDao : TournamentDao {
        private var nextId = 1L
        private val items = mutableListOf<TournamentEntity>()
        override fun observeAllTournaments(): Flow<List<TournamentEntity>> = flowOf(items.toList())
        override suspend fun getAllTournamentsOnce(): List<TournamentEntity> = items.toList()
        override fun observeTournament(id: Long): Flow<TournamentEntity?> = flowOf(items.firstOrNull { it.id == id })
        override suspend fun insertTournament(tournament: TournamentEntity): Long {
            val id = nextId++
            items.add(tournament.copy(id = id))
            return id
        }
        override suspend fun deleteTournamentById(id: Long) {
            items.removeIf { it.id == id }
        }
        override suspend fun deleteAllTournaments() {
            items.clear()
        }
    }

    private fun createRepo(dao: InMemoryMatchDao): MatchRepository =
        MatchRepository(dao, EmptyProfileDao(), EmptySavedTeamDao(), InMemoryTournamentDao())

    @Test
    fun firstInningsRequiresExplicitOpenerAndBowlerSelection() = runTest {
        val dao = InMemoryMatchDao()
        val repo = createRepo(dao)

        val matchId = repo.createMatch(
            teamAName = "Turf Strikers",
            teamBName = "Box Royals",
            teamAPlayers = listOf("A1", "A2", "A3", "A4"),
            teamBPlayers = listOf("B1", "B2", "B3", "B4"),
            totalOvers = 4,
            playersPerTeam = 4,
            tossWinner = "A",
            tossDecision = "BAT",
            lastManStanding = true,
            wideRunValue = 1,
            noBallRunValue = 1,
            reballOnWide = true,
            reballOnNoBall = true,
            wicketPenaltyRuns = 0,
            opener1 = "",
            opener2 = "",
            openingBowler = ""
        )

        val initialSnap = CricketEngine.computeMatchSnapshot(dao.getMatchById(matchId)!!, dao.getBallsForMatch(matchId))
        assertTrue(initialSnap.activeInnings.needsOpeningSelection)
        assertEquals("", initialSnap.activeInnings.striker)
        assertEquals("", initialSnap.activeInnings.nonStriker)
        assertEquals("", initialSnap.activeInnings.currentBowler)

        // Delivery must be blocked until players are explicitly chosen
        repo.recordDelivery(matchId = matchId, runsScored = 4)
        assertEquals(0, dao.getBallsForMatch(matchId).size)

        // Partial selection must also be rejected
        repo.startFirstInnings(matchId, opener1 = "A3", opener2 = "", openingBowler = "B2")
        val stillPending = CricketEngine.computeMatchSnapshot(dao.getMatchById(matchId)!!, dao.getBallsForMatch(matchId))
        assertTrue(stillPending.activeInnings.needsOpeningSelection)

        // Explicit full selection unlocks scoring
        repo.startFirstInnings(matchId, opener1 = "A3", opener2 = "A1", openingBowler = "B2")
        val readySnap = CricketEngine.computeMatchSnapshot(dao.getMatchById(matchId)!!, dao.getBallsForMatch(matchId))
        assertFalse(readySnap.activeInnings.needsOpeningSelection)
        assertEquals("A3", readySnap.activeInnings.striker)
        assertEquals("A1", readySnap.activeInnings.nonStriker)
        assertEquals("B2", readySnap.activeInnings.currentBowler)

        repo.recordDelivery(matchId = matchId, runsScored = 6)
        assertEquals(1, dao.getBallsForMatch(matchId).size)
    }

    @Test
    fun wicketAndOverChangeBlockUntilNextPlayerIsExplicitlyChosen() = runTest {
        val dao = InMemoryMatchDao()
        val repo = createRepo(dao)

        val matchId = repo.createMatch(
            teamAName = "Turf Strikers",
            teamBName = "Box Royals",
            teamAPlayers = listOf("A1", "A2", "A3", "A4"),
            teamBPlayers = listOf("B1", "B2", "B3", "B4"),
            totalOvers = 2,
            playersPerTeam = 4,
            tossWinner = "A",
            tossDecision = "BAT",
            lastManStanding = true,
            wideRunValue = 1,
            noBallRunValue = 1,
            reballOnWide = true,
            reballOnNoBall = true,
            wicketPenaltyRuns = 0,
            opener1 = "A1",
            opener2 = "A2",
            openingBowler = "B1"
        )

        // Wicket without next batter must not default or record
        repo.recordDelivery(
            matchId = matchId,
            runsScored = 0,
            extraType = ExtraType.NONE,
            isWicket = true,
            wicketType = WicketType.BOWLED,
            dismissedBatterName = "A1",
            nextBatterName = ""
        )
        assertEquals(0, dao.getBallsForMatch(matchId).size)

        // Wicket with explicit next batter succeeds
        repo.recordDelivery(
            matchId = matchId,
            runsScored = 0,
            extraType = ExtraType.NONE,
            isWicket = true,
            wicketType = WicketType.BOWLED,
            dismissedBatterName = "A1",
            nextBatterName = "A4"
        )
        val afterWicket = CricketEngine.computeMatchSnapshot(dao.getMatchById(matchId)!!, dao.getBallsForMatch(matchId))
        assertEquals(1, afterWicket.activeInnings.wickets)
        assertEquals("A4", afterWicket.activeInnings.striker)

        // Finish over 1 (5 more legal balls)
        repeat(5) { repo.recordDelivery(matchId = matchId, runsScored = 0) }
        val overDone = CricketEngine.computeMatchSnapshot(dao.getMatchById(matchId)!!, dao.getBallsForMatch(matchId))
        assertTrue(overDone.activeInnings.needsNewBowler)
        assertEquals("", overDone.activeInnings.currentBowler)

        // Next ball blocked until bowler is explicitly chosen
        repo.recordDelivery(matchId = matchId, runsScored = 1)
        assertEquals(6, dao.getBallsForMatch(matchId).size)

        repo.selectBowler(matchId, "B3")
        repo.recordDelivery(matchId = matchId, runsScored = 2)
        val nextOverSnap = CricketEngine.computeMatchSnapshot(dao.getMatchById(matchId)!!, dao.getBallsForMatch(matchId))
        assertEquals("B3", nextOverSnap.activeInnings.currentBowler)
        assertEquals(7, dao.getBallsForMatch(matchId).size)
    }

    @Test
    fun rematchAndTournamentStartWithoutDefaultSelections() = runTest {
        val dao = InMemoryMatchDao()
        val repo = createRepo(dao)

        val originalId = repo.createMatch(
            teamAName = "Alpha",
            teamBName = "Beta",
            teamAPlayers = listOf("A1", "A2", "A3"),
            teamBPlayers = listOf("B1", "B2", "B3"),
            totalOvers = 2,
            playersPerTeam = 3,
            tossWinner = "A",
            tossDecision = "BAT",
            lastManStanding = true,
            wideRunValue = 1,
            noBallRunValue = 1,
            reballOnWide = true,
            reballOnNoBall = true,
            wicketPenaltyRuns = 0,
            opener1 = "A1",
            opener2 = "A2",
            openingBowler = "B1"
        )

        val rematchId = repo.createRematch(originalId)
        assertNotNull(rematchId)
        val rematchSnap = CricketEngine.computeMatchSnapshot(dao.getMatchById(rematchId!!)!!, emptyList())
        assertTrue(rematchSnap.activeInnings.needsOpeningSelection)
        assertEquals("", rematchSnap.activeInnings.striker)
        assertEquals("", rematchSnap.activeInnings.currentBowler)

        repo.createTournamentWithFixtures(
            name = "Cup",
            season = "Season 1",
            format = "League",
            totalOvers = 4,
            playersPerTeam = 4,
            teamNames = listOf("Team 1", "Team 2")
        )
        val tournamentMatches = dao.getAllMatchesOnce().filter { it.tournamentId != null }
        assertEquals(1, tournamentMatches.size)
        val tSnap = CricketEngine.computeMatchSnapshot(tournamentMatches.first(), emptyList())
        assertTrue(tSnap.activeInnings.needsOpeningSelection)
        assertEquals("", tSnap.activeInnings.striker)
        assertEquals("", tSnap.activeInnings.currentBowler)
    }

    @Test
    fun fifthWicketOfSixAllowsAddingNewBatterDirectlyWithoutSoloMode() = runTest {
        val dao = InMemoryMatchDao()
        val repo = createRepo(dao)

        val matchId = repo.createMatch(
            teamAName = "Turf Strikers",
            teamBName = "Box Royals",
            teamAPlayers = listOf("S1", "S2", "S3", "S4", "S5", "S6"),
            teamBPlayers = listOf("R1", "R2", "R3", "R4", "R5", "R6"),
            totalOvers = 6,
            playersPerTeam = 6,
            tossWinner = "A",
            tossDecision = "BAT",
            lastManStanding = true,
            wideRunValue = 1,
            noBallRunValue = 1,
            reballOnWide = true,
            reballOnNoBall = true,
            wicketPenaltyRuns = 0,
            opener1 = "S1",
            opener2 = "S2",
            openingBowler = "R1"
        )

        // 4 wickets fall (S1 -> S3, S3 -> S4, S4 -> S5, S5 -> S6)
        listOf("S3", "S4", "S5", "S6").forEach { next ->
            repo.recordDelivery(
                matchId = matchId,
                runsScored = 0,
                isWicket = true,
                wicketType = WicketType.BOWLED,
                nextBatterName = next
            )
        }
        val atFourDown = CricketEngine.computeMatchSnapshot(dao.getMatchById(matchId)!!, dao.getBallsForMatch(matchId))
        assertEquals(4, atFourDown.activeInnings.wickets)
        assertTrue(atFourDown.activeInnings.availableNextBatters.isEmpty())

        // 5th wicket falls — scorer adds a 7th player "S7" directly instead of solo mode
        repo.recordDelivery(
            matchId = matchId,
            runsScored = 0,
            isWicket = true,
            wicketType = WicketType.BOWLED,
            nextBatterName = "S7"
        )
        val afterFifth = CricketEngine.computeMatchSnapshot(dao.getMatchById(matchId)!!, dao.getBallsForMatch(matchId))
        assertEquals(5, afterFifth.activeInnings.wickets)
        assertFalse(afterFifth.activeInnings.isLastManActive)
        assertEquals(7, afterFifth.match.playersPerTeam)
        assertTrue("S7" in afterFifth.activeInnings.battingRoster)
        assertEquals("S7", afterFifth.activeInnings.striker)
        assertEquals("S2", afterFifth.activeInnings.nonStriker)
    }

    @Test
    fun fifthWicketEndInningsAndAddBatterToCreaseWorkCleanly() = runTest {
        val dao = InMemoryMatchDao()
        val repo = createRepo(dao)

        // Match 1: explicit end innings on 5th wicket of 6
        val match1 = repo.createMatch(
            teamAName = "A",
            teamBName = "B",
            teamAPlayers = listOf("A1", "A2", "A3", "A4", "A5", "A6"),
            teamBPlayers = listOf("B1", "B2", "B3", "B4", "B5", "B6"),
            totalOvers = 6,
            playersPerTeam = 6,
            tossWinner = "A",
            tossDecision = "BAT",
            lastManStanding = true,
            wideRunValue = 1,
            noBallRunValue = 1,
            reballOnWide = true,
            reballOnNoBall = true,
            wicketPenaltyRuns = 0,
            opener1 = "A1",
            opener2 = "A2",
            openingBowler = "B1"
        )
        listOf("A3", "A4", "A5", "A6").forEach { next ->
            repo.recordDelivery(matchId = match1, runsScored = 0, isWicket = true, wicketType = WicketType.BOWLED, nextBatterName = next)
        }
        repo.recordDelivery(
            matchId = match1,
            runsScored = 0,
            isWicket = true,
            wicketType = WicketType.BOWLED,
            nextBatterName = "",
            endInningsOnWicket = true
        )
        val snap1 = CricketEngine.computeMatchSnapshot(dao.getMatchById(match1)!!, dao.getBallsForMatch(match1))
        assertTrue(snap1.innings1.isCompleted)
        assertTrue(snap1.isInningsBreak)

        // Match 2: continue last wicket, then tap "+ Add player" on non-striker card
        val match2 = repo.createMatch(
            teamAName = "A",
            teamBName = "B",
            teamAPlayers = listOf("A1", "A2", "A3", "A4", "A5", "A6"),
            teamBPlayers = listOf("B1", "B2", "B3", "B4", "B5", "B6"),
            totalOvers = 6,
            playersPerTeam = 6,
            tossWinner = "A",
            tossDecision = "BAT",
            lastManStanding = true,
            wideRunValue = 1,
            noBallRunValue = 1,
            reballOnWide = true,
            reballOnNoBall = true,
            wicketPenaltyRuns = 0,
            opener1 = "A1",
            opener2 = "A2",
            openingBowler = "B1"
        )
        listOf("A3", "A4", "A5", "A6").forEach { next ->
            repo.recordDelivery(matchId = match2, runsScored = 0, isWicket = true, wicketType = WicketType.BOWLED, nextBatterName = next)
        }
        repo.recordDelivery(matchId = match2, runsScored = 0, isWicket = true, wicketType = WicketType.BOWLED, nextBatterName = "")
        val lastWicketSnap = CricketEngine.computeMatchSnapshot(dao.getMatchById(match2)!!, dao.getBallsForMatch(match2))
        assertTrue(lastWicketSnap.activeInnings.isLastManActive)
        assertEquals("", lastWicketSnap.activeInnings.nonStriker)

        // Add new batter directly to non-striker end
        repo.addBatterToCrease(match2, "Late Joiner")
        val afterAdd = CricketEngine.computeMatchSnapshot(dao.getMatchById(match2)!!, dao.getBallsForMatch(match2))
        assertFalse(afterAdd.activeInnings.isLastManActive)
        assertEquals("Late Joiner", afterAdd.activeInnings.nonStriker)
        assertEquals(7, afterAdd.match.playersPerTeam)
        assertTrue("Late Joiner" in afterAdd.activeInnings.battingRoster)
    }

    @Test
    fun rematchAppliesExplicitTossSelection() = runTest {
        val dao = InMemoryMatchDao()
        val repo = MatchRepository(dao, EmptyProfileDao(), EmptySavedTeamDao(), InMemoryTournamentDao())

        val sourceId = repo.createMatch(
            teamAName = "Turf Strikers",
            teamBName = "Box Royals",
            teamAPlayers = listOf("A1", "A2", "A3"),
            teamBPlayers = listOf("B1", "B2", "B3"),
            totalOvers = 4,
            playersPerTeam = 3,
            tossWinner = "A",
            tossDecision = "BAT",
            lastManStanding = true,
            wideRunValue = 1,
            noBallRunValue = 1,
            reballOnWide = true,
            reballOnNoBall = true,
            wicketPenaltyRuns = 0,
            opener1 = "A1",
            opener2 = "A2",
            openingBowler = "B1"
        )

        val rematchId = repo.createRematch(
            sourceMatchId = sourceId,
            tossWinner = "A",
            tossDecision = "BOWL"
        )
        assertNotNull(rematchId)
        val rematch = dao.getMatchById(rematchId!!)!!
        assertEquals("A", rematch.tossWinner)
        assertEquals("BOWL", rematch.tossDecision)

        val snap = CricketEngine.computeMatchSnapshot(rematch, emptyList())
        assertEquals("Box Royals", snap.innings1.battingTeamName)
        assertEquals("Turf Strikers", snap.innings1.bowlingTeamName)
        assertTrue(snap.innings1.needsOpeningSelection)
    }

    @Test
    fun staticBroadcastIdStaysConstantAcrossRestarts() {
        val staticId = "STATIC99"
        val firstServer = com.example.data.live.LiveMatchHostServer(
            enableUdpDiscovery = false,
            enableNsd = false,
            broadcastId = staticId
        )
        val secondServer = com.example.data.live.LiveMatchHostServer(
            enableUdpDiscovery = false,
            enableNsd = false,
            broadcastId = staticId
        )
        assertEquals(staticId, firstServer.broadcastId)
        assertEquals(staticId, secondServer.broadcastId)
        assertEquals(
            com.example.data.live.CloudLivePublisher(firstServer.broadcastId, "secret-1").viewerUrl,
            com.example.data.live.CloudLivePublisher(secondServer.broadcastId, "secret-1").viewerUrl
        )
    }

    private suspend fun startedMatch(repo: MatchRepository, dao: InMemoryMatchDao): Long {
        val id = dao.insertMatch(
            MatchEntity(
                teamAName = "A", teamBName = "B",
                teamAPlayersSerialized = "A1|||A2|||A3", teamBPlayersSerialized = "B1|||B2|||B3",
                totalOvers = 1, playersPerTeam = 3, tossWinner = "A", tossDecision = "BAT"
            )
        )
        repo.startFirstInnings(id, "A1", "A2", "B1")
        return id
    }

    @Test
    fun undoFirstBallOfAnOverKeepsTheChosenBowler() = runTest {
        val dao = InMemoryMatchDao()
        val repo = createRepo(dao)
        val id = startedMatch(repo, dao)
        repo.updateMatchTotalOvers(id, 2)
        repeat(6) { repo.recordDelivery(id, 0) }
        repo.selectBowler(id, "B2")
        repo.recordDelivery(id, 1)
        repo.undoLastBall(id)

        val inn = CricketEngine.computeMatchSnapshot(dao.getMatchById(id)!!, dao.getBallsForMatch(id)).activeInnings
        assertEquals(6, dao.balls.size)
        assertEquals("B2", inn.currentBowler)
        assertFalse(inn.needsNewBowler)
        assertEquals("A2", inn.striker)
    }

    @Test
    fun undoAfterSecondInningsOpenersKeepsFirstInningsBalls() = runTest {
        val dao = InMemoryMatchDao()
        val repo = createRepo(dao)
        val id = startedMatch(repo, dao)
        repeat(6) { repo.recordDelivery(id, 2) }
        repo.startSecondInnings(id, "B1", "B2", "A1")
        repo.undoLastBall(id)

        val snap = CricketEngine.computeMatchSnapshot(dao.getMatchById(id)!!, dao.getBallsForMatch(id))
        assertEquals(6, dao.balls.size)
        assertEquals(12, snap.innings1.totalRuns)
        assertTrue(snap.isInningsBreak)
        assertEquals("INNINGS_BREAK", dao.getMatchById(id)!!.status)
    }
}
