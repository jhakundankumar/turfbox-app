package com.example

import com.example.data.local.BallEntity
import com.example.data.local.MatchEntity
import com.example.data.local.TournamentEntity
import com.example.data.sync.SyncCodec
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SyncCodecTest {

    private val match = MatchEntity(
        id = 9L, teamAName = "Lions ", teamBName = "TIGERS", teamAPlayersSerialized = "A1|||A2", teamBPlayersSerialized = "B1|||B2",
        totalOvers = 4, playersPerTeam = 2, tossWinner = "B", tossDecision = "BOWL", masterOverWicketPenalty = -5, createdAt = 1700000000123L
    )
    private val balls = listOf(
        BallEntity(
            id = 5L, matchId = 9L, inningsNumber = 1, sequenceNumber = 1, overNumber = 0, ballInOver = 1, strikerName = "A1", nonStrikerName = "A2",
            bowlerName = "B1", runsScored = 4, extraRuns = 0, extraType = "NONE", isLegalDelivery = true, isWicket = false, wicketType = "NONE",
            afterStrikerName = "A1", afterNonStrikerName = "A2", afterBowlerName = "B1", timestamp = 1700000000456L, shotZone = 3
        )
    )

    @Test
    fun aMatchSurvivesTheTripBetweenPhones() {
        val sent = JSONObject(SyncCodec.match(match, balls).toString())
        assertEquals(match.copy(id = 0L), SyncCodec.match(sent))
        assertEquals(balls.map { it.copy(id = 0L, matchId = 2L) }, SyncCodec.balls(sent, 2L))
        // Same key as the web app makes
        assertEquals("m:1700000000123:lions:tigers", SyncCodec.matchKey(match))
    }

    @Test
    fun theCodeIsFoundInALinkOrTypedText() {
        assertEquals("acdfwznpvdy5", SyncCodec.codeIn(SyncCodec.shareUrl("acdfwznpvdy5")))
        assertEquals("acdfwznpvdy5", SyncCodec.codeIn("Score Lions vs Tigers with me: " + SyncCodec.shareUrl("acdfwznpvdy5")))
        assertEquals("acdfwznpvdy5", SyncCodec.codeIn(" ACDF wznp-vdy5 "))
        assertEquals(null, SyncCodec.codeIn("acdf"))
        assertEquals("052282", SyncCodec.shortIn(" 052 282 "))
        assertEquals(null, SyncCodec.shortIn("05228"))
        assertEquals(null, SyncCodec.shortIn("acdfwz"))
        assertEquals(null, SyncCodec.codeIn("052 282"))
        val give = SyncCodec.shareUrl("acdfwznpvdy5") + "/ab12cd34ef"
        assertEquals("acdfwznpvdy5", SyncCodec.codeIn(give))
        assertEquals("ab12cd34ef", SyncCodec.giverIn("Open this: $give"))
        assertEquals(null, SyncCodec.giverIn(SyncCodec.shareUrl("acdfwznpvdy5")))
    }

    @Test
    fun hashIgnoresOnlyTheTimeOfTheLastChange() {
        val a = SyncCodec.match(match, balls)
        assertEquals(SyncCodec.hash(a), SyncCodec.hash(SyncCodec.clean("m:x", JSONObject(a.toString()).put("updatedAt", 5L).put("unknown", 1))))
        assertNotEquals(SyncCodec.hash(a), SyncCodec.hash(SyncCodec.match(match, emptyList())))
    }

    @Test
    fun tournamentsAndPhotosAreCleaned() {
        val cup = TournamentEntity(id = 3L, name = "Winter Cup", format = "Knockout", totalOvers = 4, teamNamesSerialized = "A|||B", createdAt = 17L)
        assertEquals("c:17:winter cup", SyncCodec.cupKey(cup))
        assertEquals(cup.copy(id = 0L), SyncCodec.tournament(JSONObject(SyncCodec.tournament(cup).toString())))
        val sent = SyncCodec.match(match, balls, SyncCodec.cupKey(cup))
        assertEquals("c:17:winter cup", SyncCodec.clean("m:x", sent).getString("tournament"))
        assertEquals(false, SyncCodec.clean("m:x", sent, alone = true).has("tournament"))
        assertEquals(SyncCodec.hash(SyncCodec.match(match, balls)), SyncCodec.hash(sent)) // a deleted tournament is not an edit
        assertEquals("", SyncCodec.clean("f:ravi", JSONObject().put("name", "Ravi").put("data", "\" onerror=")).getString("data"))
        assertEquals("aGVsbG8=", SyncCodec.clean("f:ravi", JSONObject().put("name", "Ravi").put("data", "aGVsbG8=")).getString("data"))
    }
}
