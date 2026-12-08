package com.example

import com.example.data.live.LiveBallDto
import com.example.data.live.LiveBatterDto
import com.example.data.live.LiveBowlerDto
import com.example.data.live.LiveBroadcastCodec
import com.example.data.live.LiveExtrasDto
import com.example.data.live.LiveInningsDto
import com.example.data.live.LiveMatchHostServer
import com.example.data.live.LiveSpectatorClient
import com.example.data.live.LiveSpectatorSnapshot
import com.example.data.live.SpectatorConnectionStatus
import com.example.data.live.WebSocketFraming
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.BufferedInputStream
import java.net.Socket

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiveBroadcastServerTest {

    private fun sampleSnapshot(runs: Int = 42, wickets: Int = 1): LiveSpectatorSnapshot {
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
            teamAName = "Turf Strikers",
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
            viewerCount = 0,
            innings1 = inn1,
            innings2 = null
        )
    }

    @Test
    fun beaconAndSnapshotRoundTrip() {
        val snap = sampleSnapshot(runs = 68, wickets = 2)
        val encodedSnap = LiveBroadcastCodec.encodeSnapshotJson(snap)
        val decodedSnap = LiveBroadcastCodec.decodeSnapshotJson(encodedSnap)
        assertNotNull(decodedSnap)
        assertEquals(68, decodedSnap!!.innings1.totalRuns)
        assertEquals("Aarav", decodedSnap.teamACaptain)

        val beacon = LiveBroadcastCodec.encodeBeaconPacket(snap, 48916)
        val discovered = LiveBroadcastCodec.decodeBeaconPacket(beacon, "192.168.43.1")
        assertNotNull(discovered)
        assertEquals("68/2", discovered!!.scoreText)
        assertEquals("192.168.43.1", discovered.hostIp)
        assertEquals(48916, discovered.port)
    }

    @Test
    fun serverEnforcesStrictReadOnlyHttpAndStreamsWebSocketUpdates() {
        val server = LiveMatchHostServer(
            context = null,
            preferredPort = 0,
            enableUdpDiscovery = false,
            enableNsd = false
        )
        val startResult = server.start(sampleSnapshot(runs = 42, wickets = 1))
        assertTrue(startResult.isSuccess)
        val port = startResult.getOrThrow()

        try {
            // 0. Browser GET / serves offline read-only HTML scoreboard
            Socket("127.0.0.1", port).use { sock ->
                sock.soTimeout = 3_000
                val req = "GET / HTTP/1.1\r\nHost: 127.0.0.1:$port\r\nConnection: close\r\n\r\n"
                sock.getOutputStream().write(req.toByteArray(Charsets.US_ASCII))
                sock.getOutputStream().flush()
                val resp = sock.getInputStream().readBytes().toString(Charsets.UTF_8)
                assertTrue("Expected 200 OK for GET /, got: ${resp.take(120)}", resp.contains("200 OK"))
                assertTrue("Expected text/html content type", resp.contains("text/html"))
                assertTrue("Expected TurfBox read-only scoreboard HTML", resp.contains("TurfBox Live Scoreboard"))
            }

            // 1. Non-GET HTTP mutation request must be rejected with 405 READ_ONLY_SERVER
            Socket("127.0.0.1", port).use { sock ->
                sock.soTimeout = 3_000
                val req = "POST /live HTTP/1.1\r\nHost: 127.0.0.1:$port\r\nContent-Length: 0\r\n\r\n"
                sock.getOutputStream().write(req.toByteArray(Charsets.US_ASCII))
                sock.getOutputStream().flush()
                val resp = sock.getInputStream().readBytes().toString(Charsets.UTF_8)
                assertTrue("Expected 405 Method Not Allowed, got: $resp", resp.contains("405 Method Not Allowed"))
                assertTrue("Expected READ_ONLY_SERVER body, got: $resp", resp.contains("READ_ONLY_SERVER"))
            }

            // 2. Spectator WebSocket client connects and receives initial + live pushed score
            val client = LiveSpectatorClient(context = null, hostIp = "127.0.0.1", port = port)
            client.connect()
            try {
                waitUntil(3_000) {
                    client.status.value == SpectatorConnectionStatus.CONNECTED &&
                        client.snapshot.value?.innings1?.totalRuns == 42
                }
                assertEquals(42, client.snapshot.value?.innings1?.totalRuns)

                // Push live score update from host
                server.updateSnapshot(sampleSnapshot(runs = 48, wickets = 1))
                waitUntil(3_000) {
                    client.snapshot.value?.innings1?.totalRuns == 48
                }
                assertEquals(48, client.snapshot.value?.innings1?.totalRuns)
            } finally {
                client.disconnect()
            }

            // 3. Rogue WebSocket client trying to send a write command receives READ_ONLY rejection
            Socket("127.0.0.1", port).use { sock ->
                sock.soTimeout = 3_000
                val key = WebSocketFraming.generateClientKey()
                val handshake = "GET /live HTTP/1.1\r\nHost: 127.0.0.1:$port\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Key: $key\r\nSec-WebSocket-Version: 13\r\n\r\n"
                sock.getOutputStream().write(handshake.toByteArray(Charsets.US_ASCII))
                sock.getOutputStream().flush()

                val input = BufferedInputStream(sock.getInputStream())
                // Skip HTTP 101 headers
                val headerSb = StringBuilder()
                while (!headerSb.endsWith("\r\n\r\n")) {
                    val b = input.read()
                    if (b == -1) break
                    headerSb.append(b.toChar())
                }
                assertTrue(headerSb.toString().contains("101 Switching Protocols"))

                // Read initial snapshot frame
                val initialFrame = WebSocketFraming.readFrame(input)
                assertNotNull(initialFrame)
                assertTrue(initialFrame!!.text.contains("\"snapshot\""))

                // Attempt unauthorized write over WebSocket
                WebSocketFraming.writeClientFrame(
                    sock.getOutputStream(),
                    WebSocketFraming.OPCODE_TEXT,
                    """{"action":"recordRuns","runs":6}""".toByteArray(Charsets.UTF_8)
                )
                val rejection = WebSocketFraming.readFrame(input)
                assertNotNull(rejection)
                assertTrue("Expected READ_ONLY error frame, got: ${rejection!!.text}", rejection.text.contains("READ_ONLY"))
            }
        } finally {
            server.stop()
        }
    }

    private fun waitUntil(timeoutMs: Long, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return
            Thread.sleep(30)
        }
    }
}
