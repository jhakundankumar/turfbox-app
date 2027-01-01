package com.example

import com.example.data.engine.CricketEngine
import com.example.data.live.LiveBroadcastCodec
import com.example.data.local.MatchEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The page with all matches needs the start time, and knows a match that has not started. */
@RunWith(RobolectricTestRunner::class) // real org.json
@Config(sdk = [36])
class SharedPageTest {
    private fun sent(status: String) = LiveBroadcastCodec.encodeSnapshotJsonObject(
        LiveBroadcastCodec.fromMatchSnapshot(
            "AB12CD34",
            CricketEngine.computeMatchSnapshot(MatchEntity(
                teamAName = "Lions", teamBName = "Bears", teamAPlayersSerialized = "", teamBPlayersSerialized = "", totalOvers = 2,
                playersPerTeam = 2, tossWinner = "A", tossDecision = "BAT", status = status, createdAt = 1234L
            ), emptyList())
        )
    )

    @Test
    fun scheduledMatchIsMarked() {
        assertTrue(sent("SCHEDULED").getBoolean("scheduled"))
        assertFalse(sent("IN_PROGRESS").has("scheduled"))
        assertEquals(1234L, sent("IN_PROGRESS").getLong("startedAt"))
    }
}
