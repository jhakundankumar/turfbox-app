package com.example

import com.example.data.local.PlayerProfileEntity
import com.example.data.model.PlayerCareerStats
import com.example.ui.screens.LeaderboardCategory
import com.example.ui.screens.leaderboard
import com.example.ui.screens.playerAwards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LeaderboardTest {
    private fun p(id: Long, runs: Int, balls: Int, sixes: Int = 0, hs: Int = 0) =
        PlayerCareerStats(PlayerProfileEntity(id = id, name = "P$id"), matchesPlayed = 1, totalRuns = runs, totalBallsFaced = balls, totalSixes = sixes, highestScore = hs)

    @Test
    fun runsRankedHighestFirst_andZeroLeftOut() {
        val board = leaderboard(listOf(p(1, 10, 10), p(2, 40, 30), p(3, 0, 2)), LeaderboardCategory.RUNS)
        assertEquals(listOf(2L, 1L), board.map { it.first.profile.id })
    }

    @Test
    fun strikeRateNeeds20Balls() {
        val board = leaderboard(listOf(p(1, 12, 2), p(2, 30, 20)), LeaderboardCategory.STRIKE_RATE)
        assertEquals(listOf(2L), board.map { it.first.profile.id })
        assertEquals("150.0", board.single().second)
    }

    @Test
    fun awardsFromMilestones() {
        val a = playerAwards(p(1, 520, 300, sixes = 21, hs = 64))
        assertTrue(a.any { "Fifty club" in it })
        assertTrue(a.any { "500 runs" in it })
        assertTrue(a.any { "Big hitter" in it })
        assertTrue(playerAwards(p(2, 5, 5)).isEmpty())
    }
}
