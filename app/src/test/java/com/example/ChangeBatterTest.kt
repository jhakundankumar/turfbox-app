package com.example

import com.example.data.engine.CricketEngine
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
import com.example.data.repository.MatchRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangeBatterTest {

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

    private class EmptyTournamentDao : TournamentDao {
        override fun observeAllTournaments(): Flow<List<TournamentEntity>> = flowOf(emptyList())
        override suspend fun getAllTournamentsOnce(): List<TournamentEntity> = emptyList()
        override fun observeTournament(id: Long): Flow<TournamentEntity?> = flowOf(null)
        override suspend fun insertTournament(tournament: TournamentEntity): Long = 1L
        override suspend fun deleteTournamentById(id: Long) {}
        override suspend fun deleteAllTournaments() {}
    }

    private fun sampleMatch(): MatchEntity = MatchEntity(
        id = 1L,
        teamAName = "Turf Strikers",
        teamBName = "Box Royals",
        teamAPlayersSerialized = RosterSerializer.serialize(listOf("Aarav", "Kabir", "Rahul", "Dev", "Ishaan", "Kunal")),
        teamBPlayersSerialized = RosterSerializer.serialize(listOf("Rohan", "Vikram", "Sid", "Aman", "Nikhil", "Yash")),
        totalOvers = 6,
        playersPerTeam = 6,
        tossWinner = "A",
        tossDecision = "BAT",
        inn1Opener1 = "Aarav",
        inn1Opener2 = "Kabir",
        inn1OpeningBowler = "Rohan",
        activeStriker = "Aarav",
        activeNonStriker = "Kabir",
        activeBowler = "Rohan"
    )

    @Test
    fun changeWrongOpenerBeforeAnyBallCleanlyReplacesOpenerAndReturnsOldPlayerToAvailable() = runTest {
        val dao = InMemoryMatchDao()
        val repo = MatchRepository(dao, EmptyProfileDao(), EmptySavedTeamDao(), EmptyTournamentDao())
        val matchId = dao.insertMatch(sampleMatch())

        repo.changeBatter(
            matchId = matchId,
            isStriker = true,
            newBatterName = "Rahul",
            replacePreviousBallsInInnings = true
        )

        val updatedMatch = dao.getMatchById(matchId)!!
        val snap = CricketEngine.computeMatchSnapshot(updatedMatch, dao.getBallsForMatch(matchId))
        val inn = snap.activeInnings

        assertEquals("Rahul", inn.striker)
        assertEquals("Kabir", inn.nonStriker)
        assertEquals("Rahul", updatedMatch.inn1Opener1)
        assertTrue("Aarav should be back in availableNextBatters", "Aarav" in inn.availableNextBatters)
        assertFalse("Aarav should not be marked didBat", inn.batters.first { it.name == "Aarav" }.didBat)
        assertTrue("Rahul should be marked didBat", inn.batters.first { it.name == "Rahul" }.didBat)
    }

    @Test
    fun changeWrongBatterMidInningsWithTransferMovesRunsAndBallsToCorrectPlayer() = runTest {
        val dao = InMemoryMatchDao()
        val repo = MatchRepository(dao, EmptyProfileDao(), EmptySavedTeamDao(), EmptyTournamentDao())
        val matchId = dao.insertMatch(sampleMatch())

        // Aarav mistakenly bats 2 balls: scores 4 and 6 = 10(2)
        repo.recordDelivery(matchId, runsScored = 4, extraType = ExtraType.NONE)
        repo.recordDelivery(matchId, runsScored = 6, extraType = ExtraType.NONE)

        // Scorer realizes it was actually Rahul batting, not Aarav!
        repo.changeBatter(
            matchId = matchId,
            isStriker = true,
            newBatterName = "Rahul",
            replacePreviousBallsInInnings = true
        )

        val updatedMatch = dao.getMatchById(matchId)!!
        val snap = CricketEngine.computeMatchSnapshot(updatedMatch, dao.getBallsForMatch(matchId))
        val inn = snap.activeInnings

        assertEquals("Rahul", inn.striker)
        val rahulStats = inn.batters.first { it.name == "Rahul" }
        val aaravStats = inn.batters.first { it.name == "Aarav" }
        assertEquals(10, rahulStats.runs)
        assertEquals(2, rahulStats.ballsFaced)
        assertEquals(1, rahulStats.fours)
        assertEquals(1, rahulStats.sixes)
        assertEquals(0, aaravStats.runs)
        assertEquals(0, aaravStats.ballsFaced)
        assertFalse(aaravStats.didBat)
        assertTrue("Aarav" in inn.availableNextBatters)
    }

    @Test
    fun changeBatterWithoutTransferKeepsPreviousBatterRunsAndStartsNewBatterFresh() = runTest {
        val dao = InMemoryMatchDao()
        val repo = MatchRepository(dao, EmptyProfileDao(), EmptySavedTeamDao(), EmptyTournamentDao())
        val matchId = dao.insertMatch(sampleMatch())

        repo.recordDelivery(matchId, runsScored = 4, extraType = ExtraType.NONE)

        // Replace striker going forward (e.g. retired hurt / substitute)
        repo.changeBatter(
            matchId = matchId,
            isStriker = true,
            newBatterName = "Dev",
            replacePreviousBallsInInnings = false
        )

        val updatedMatch = dao.getMatchById(matchId)!!
        val snap = CricketEngine.computeMatchSnapshot(updatedMatch, dao.getBallsForMatch(matchId))
        val inn = snap.activeInnings

        assertEquals("Dev", inn.striker)
        val aaravStats = inn.batters.first { it.name == "Aarav" }
        val devStats = inn.batters.first { it.name == "Dev" }
        assertEquals(4, aaravStats.runs)
        assertEquals(1, aaravStats.ballsFaced)
        assertFalse(aaravStats.isOut)
        assertEquals(0, devStats.runs)
        assertEquals(0, devStats.ballsFaced)
        assertTrue(devStats.didBat)
    }

    @Test
    fun changeNonStrikerWithNewCustomPlayerAddsPlayerToSquad() = runTest {
        val dao = InMemoryMatchDao()
        val repo = MatchRepository(dao, EmptyProfileDao(), EmptySavedTeamDao(), EmptyTournamentDao())
        val matchId = dao.insertMatch(sampleMatch())

        repo.changeBatter(
            matchId = matchId,
            isStriker = false,
            newBatterName = "Surya",
            replacePreviousBallsInInnings = true
        )

        val updatedMatch = dao.getMatchById(matchId)!!
        val snap = CricketEngine.computeMatchSnapshot(updatedMatch, dao.getBallsForMatch(matchId))
        val inn = snap.activeInnings

        assertEquals("Surya", inn.nonStriker)
        assertTrue("Surya" in inn.battingRoster)
    }

    @Test
    fun selectingOtherCreaseBatterSwapsStrikeInsteadOfDuplicating() = runTest {
        val dao = InMemoryMatchDao()
        val repo = MatchRepository(dao, EmptyProfileDao(), EmptySavedTeamDao(), EmptyTournamentDao())
        val matchId = dao.insertMatch(sampleMatch())

        repo.changeBatter(
            matchId = matchId,
            isStriker = true,
            newBatterName = "Kabir",
            replacePreviousBallsInInnings = true
        )

        val updatedMatch = dao.getMatchById(matchId)!!
        val snap = CricketEngine.computeMatchSnapshot(updatedMatch, dao.getBallsForMatch(matchId))
        assertEquals("Kabir", snap.activeInnings.striker)
        assertEquals("Aarav", snap.activeInnings.nonStriker)
    }
}
