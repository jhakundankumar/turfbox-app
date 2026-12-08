package com.example

import com.example.data.live.DiscoveredLiveMatch
import com.example.data.live.LiveBallDto
import com.example.data.live.LiveBatterDto
import com.example.data.live.LiveBowlerDto
import com.example.data.live.LiveDiscoveryTransport
import com.example.data.live.LiveExtrasDto
import com.example.data.live.LiveInningsDto
import com.example.data.live.LiveSpectatorSnapshot
import com.example.data.live.LiveWifiNetworkHelper
import com.example.data.live.WifiDirectTxtCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiDirectCodecTest {

    private fun sampleSnapshot(runs: Int = 75, wickets: Int = 3): LiveSpectatorSnapshot {
        val inn1 = LiveInningsDto(
            inningsNumber = 1,
            battingTeamName = "Turf Strikers",
            bowlingTeamName = "Box Royals",
            totalRuns = runs,
            wickets = wickets,
            maxWickets = 6,
            oversFormatted = "3.2",
            totalOversLimit = 6,
            remainingBalls = 16,
            currentRunRate = 12.6,
            striker = "Aarav",
            nonStriker = "Kabir",
            currentBowler = "Rohan",
            isFreeHit = false,
            isLastManActive = false,
            currentOverRuns = 10,
            currentOverNumber = 4,
            emptySlotsInOver = 4,
            currentOverBalls = listOf(
                LiveBallDto("4", false, true, false, false, false),
                LiveBallDto("6", false, false, true, false, false)
            ),
            batters = listOf(
                LiveBatterDto("Aarav", 28, 12, 2, 3, false, "not out", true),
                LiveBatterDto("Kabir", 12, 8, 1, 0, false, "not out", true)
            ),
            bowlers = listOf(
                LiveBowlerDto("Rohan", "1.2", 0, 14, 1, 10.5)
            ),
            fallOfWickets = emptyList(),
            extras = LiveExtrasDto(total = 2, wides = 2, noBalls = 0, byes = 0, legByes = 0, penalties = 0)
        )
        return LiveSpectatorSnapshot(
            broadcastId = "TESTLIVE",
            updatedAtMs = 1_700_000_000_000L,
            teamAName = "Super Long Turf Strikers Championship Squad",
            teamBName = "Box Royals",
            teamACaptain = "Aarav",
            teamBCaptain = "Rohan",
            totalOvers = 6,
            venue = "Arena 1",
            activeInningsNumber = 1,
            target = null,
            runsNeeded = null,
            ballsRemaining = null,
            requiredRunRate = null,
            isMatchOver = false,
            isInningsBreak = false,
            resultText = "Live",
            masterOverActiveNow = false,
            masterOverMultiplier = 2,
            viewerCount = 4,
            innings1 = inn1,
            innings2 = null
        )
    }

    @Test
    fun wifiDirectTxtCodecRoundTripAndValidation() {
        val snap = sampleSnapshot()
        val txt = WifiDirectTxtCodec.encodeTxtRecord(snap, 48916)

        // Ensure compact DNS-SD TXT footprint (must stay safely within ~255-byte P2P TXT budget)
        val encodedSize = txt.entries.sumOf { (k, v) -> k.length + v.length + 2 }
        assertTrue("Expected compact TXT record (< 240 bytes), got $encodedSize", encodedSize < 240)

        val decoded = WifiDirectTxtCodec.decodeTxtRecord(
            record = txt,
            deviceAddress = "02:11:22:33:44:55",
            deviceName = "Scorer Pixel",
            nowMs = 1_700_000_005_000L
        )
        assertNotNull(decoded)
        assertEquals("TESTLIVE", decoded!!.broadcastId)
        assertEquals(48916, decoded.port)
        assertEquals("75/3", decoded.scoreText)
        assertEquals("3.2", decoded.oversText)
        assertEquals(4, decoded.viewerCount)
        assertEquals(LiveDiscoveryTransport.WIFI_DIRECT, decoded.transport)
        assertEquals("02:11:22:33:44:55", decoded.p2pDeviceAddress)
        assertEquals("Scorer Pixel", decoded.p2pDeviceName)
        assertTrue(decoded.teamAName.length <= 20)

        // Foreign app TXT record must be rejected
        val foreign = txt.toMutableMap().apply { put("app", "other_app") }
        assertNull(
            WifiDirectTxtCodec.decodeTxtRecord(
                record = foreign,
                deviceAddress = "02:11:22:33:44:55",
                deviceName = "Other Phone"
            )
        )

        // Missing device address must be rejected
        assertNull(
            WifiDirectTxtCodec.decodeTxtRecord(
                record = txt,
                deviceAddress = "",
                deviceName = "Scorer Pixel"
            )
        )

        // Invalid port must be rejected
        val badPort = txt.toMutableMap().apply { put("p", "0") }
        assertNull(
            WifiDirectTxtCodec.decodeTxtRecord(
                record = badPort,
                deviceAddress = "02:11:22:33:44:55",
                deviceName = "Scorer Pixel"
            )
        )
    }

    @Test
    fun wifiDirectMergeDeduplicatesAndPrefersReachableLan() {
        val lanMatch = DiscoveredLiveMatch(
            broadcastId = "MATCH_SHARED",
            hostIp = "192.168.43.1",
            port = 48916,
            teamAName = "Turf Strikers",
            teamBName = "Box Royals",
            battingTeamName = "Turf Strikers",
            bowlingTeamName = "Box Royals",
            scoreText = "54/1",
            oversText = "4.0",
            totalOvers = 6,
            inningsNumber = 1,
            statusLine = "Live",
            venue = "Turf A",
            isMatchOver = false,
            isInningsBreak = false,
            viewerCount = 2,
            lastSeenMs = 2000L,
            transport = LiveDiscoveryTransport.WIFI_LAN
        )
        val duplicateP2p = lanMatch.copy(
            hostIp = "",
            lastSeenMs = 2500L,
            transport = LiveDiscoveryTransport.WIFI_DIRECT,
            p2pDeviceAddress = "02:AA:BB:CC:DD:EE",
            p2pDeviceName = "Scorer A"
        )
        val p2pOnly = lanMatch.copy(
            broadcastId = "MATCH_P2P_ONLY",
            hostIp = "",
            lastSeenMs = 3000L,
            transport = LiveDiscoveryTransport.WIFI_DIRECT,
            p2pDeviceAddress = "02:FF:EE:DD:CC:BB",
            p2pDeviceName = "Scorer B"
        )

        val merged = WifiDirectTxtCodec.mergeDiscoveredMatches(
            lanMatches = listOf(lanMatch),
            p2pMatches = listOf(duplicateP2p, p2pOnly)
        )
        assertEquals(2, merged.size)
        // Sorted by lastSeenMs descending -> p2pOnly (3000) then lanMatch (2000)
        assertEquals("MATCH_P2P_ONLY", merged[0].broadcastId)
        assertEquals(LiveDiscoveryTransport.WIFI_DIRECT, merged[0].transport)
        assertEquals("MATCH_SHARED", merged[1].broadcastId)
        assertEquals(LiveDiscoveryTransport.WIFI_LAN, merged[1].transport)
        assertEquals("192.168.43.1", merged[1].hostIp)

        assertTrue(LiveWifiNetworkHelper.isWifiDirectSubnetIp("192.168.49.1"))
        assertFalse(LiveWifiNetworkHelper.isWifiDirectSubnetIp("192.168.43.1"))
    }
}
