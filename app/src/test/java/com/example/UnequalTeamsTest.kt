package com.example

import com.example.data.engine.CricketEngine
import com.example.data.local.MatchEntity
import com.example.data.local.RosterSerializer
import org.junit.Assert.assertEquals
import org.junit.Test

class UnequalTeamsTest {
    private fun match(lastMan: Boolean) = MatchEntity(
        teamAName = "A",
        teamBName = "B",
        teamAPlayersSerialized = RosterSerializer.serialize(listOf("a1", "a2", "a3")),
        teamBPlayersSerialized = RosterSerializer.serialize(listOf("b1", "b2", "b3", "b4", "b5")),
        totalOvers = 6,
        playersPerTeam = 5,
        tossWinner = "A",
        tossDecision = "BAT",
        lastManStanding = lastMan,
        status = "IN_PROGRESS",
        currentInnings = 1,
        inn1Opener1 = "a1",
        inn1Opener2 = "a2",
        inn1OpeningBowler = "b1",
        activeStriker = "a1",
        activeNonStriker = "a2",
        activeBowler = "b1",
        matchTitle = "t"
    )

    @Test
    fun smallerTeamIsAllOutByItsOwnSize() {
        assertEquals(2, CricketEngine.computeMatchSnapshot(match(lastMan = false), emptyList()).innings1.maxWickets)
        assertEquals(3, CricketEngine.computeMatchSnapshot(match(lastMan = true), emptyList()).innings1.maxWickets)
    }
}
