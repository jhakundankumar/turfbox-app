package com.example.data.live

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import com.example.data.model.ExtraType
import com.example.data.model.InningsState
import com.example.data.model.MatchSnapshot
import com.example.data.model.WicketType
import org.json.JSONArray
import org.json.JSONObject
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.util.Locale

object LiveNetworkConfig {
    const val UDP_DISCOVERY_PORT = 48915
    const val PREFERRED_WS_PORT = 48916
    const val NSD_SERVICE_TYPE = "_turfbox._tcp."
    const val P2P_DNS_SD_SERVICE_TYPE = "_turfbox._tcp"
    const val PROTOCOL_VERSION = 1
    const val APP_TAG = "turfbox_live"
    const val PACKET_BEACON = "BEACON"
    const val PACKET_DISCOVER = "DISCOVER"
    const val PACKET_BYE = "BYE"
}

enum class LiveDiscoveryTransport {
    WIFI_LAN,
    WIFI_DIRECT
}

/** One match on the internet: its own viewer link, and the mistakes viewers flagged. */
data class CloudLive(
    val url: String,
    val reports: List<String> = emptyList(),
    /** False for a shared match where nothing is happening: finished, not started, or left open long ago */
    val active: Boolean = true
)

data class HostBroadcastState(
    val isLive: Boolean = false,
    val matchId: Long? = null,
    val broadcastId: String = "",
    val port: Int = 0,
    /** Internet viewer link (TurfBox Live on Vercel); works from anywhere, not just the same Wi-Fi. */
    val cloudUrl: String? = null,
    val hostAddresses: List<String> = emptyList(),
    val viewerCount: Int = 0,
    val errorMessage: String? = null,
    val p2pActive: Boolean = false,
    val p2pPermissionMissing: Boolean = false,
    val p2pStatusText: String? = null,
    val p2pGroupName: String? = null,
    /** Mistakes flagged by internet viewers; read-only viewers can only suggest, the scorer decides. */
    val viewerReports: List<String> = emptyList(),
    /** Every match this phone sends to the internet, by match id. Wi-Fi and Wi-Fi Direct carry only [matchId]. */
    val cloud: Map<Long, CloudLive> = emptyMap()
) {
    /** What the scoring screen of one match shows. */
    fun forMatch(id: Long): HostBroadcastState {
        val live = cloud[id]
        return when {
            isLive && matchId == id -> copy(cloudUrl = live?.url, viewerReports = live?.reports.orEmpty())
            live != null -> HostBroadcastState(isLive = true, matchId = id, cloudUrl = live.url, viewerReports = live.reports)
            else -> HostBroadcastState(errorMessage = errorMessage)
        }
    }

    /** What the home screen shows: live when any match is. */
    fun anyMatch() = copy(isLive = isLive || cloud.values.any { it.active })

    val liveUrls: List<String>
        get() = listOfNotNull(cloudUrl) +
            if (port > 0) hostAddresses.map { "http://$it:$port" } else emptyList()

    val primaryUrl: String?
        get() = liveUrls.firstOrNull()
}

enum class SpectatorConnectionStatus {
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    BROADCAST_ENDED,
    ERROR
}

data class DiscoveredLiveMatch(
    val broadcastId: String,
    val hostIp: String,
    val port: Int,
    val teamAName: String,
    val teamBName: String,
    val battingTeamName: String,
    val bowlingTeamName: String,
    val scoreText: String,
    val oversText: String,
    val totalOvers: Int,
    val inningsNumber: Int,
    val statusLine: String,
    val venue: String,
    val isMatchOver: Boolean,
    val isInningsBreak: Boolean,
    val viewerCount: Int,
    val lastSeenMs: Long,
    val transport: LiveDiscoveryTransport = LiveDiscoveryTransport.WIFI_LAN,
    val p2pDeviceAddress: String? = null,
    val p2pDeviceName: String? = null
)

data class LiveBallDto(
    val label: String,
    val isWicket: Boolean,
    val isFour: Boolean,
    val isSix: Boolean,
    val isExtra: Boolean,
    val isMasterOver: Boolean
)

data class LiveBatterDto(
    val name: String,
    val runs: Int,
    val ballsFaced: Int,
    val fours: Int,
    val sixes: Int,
    val isOut: Boolean,
    val dismissalText: String,
    val didBat: Boolean
) {
    val strikeRate: Double
        get() = if (ballsFaced == 0) 0.0 else (runs.toDouble() * 100.0) / ballsFaced.toDouble()
}

data class LiveBowlerDto(
    val name: String,
    val oversFormatted: String,
    val maidens: Int,
    val runsConceded: Int,
    val wickets: Int,
    val economyRate: Double
)

data class LiveFallOfWicketDto(
    val wicketNumber: Int,
    val scoreAtFall: Int,
    val overFormatted: String,
    val batterName: String
)

data class LiveExtrasDto(
    val total: Int,
    val wides: Int,
    val noBalls: Int,
    val byes: Int,
    val legByes: Int,
    val penalties: Int
)

data class LiveInningsDto(
    val inningsNumber: Int,
    val battingTeamName: String,
    val bowlingTeamName: String,
    val totalRuns: Int,
    val wickets: Int,
    val maxWickets: Int,
    val oversFormatted: String,
    val totalOversLimit: Int,
    val remainingBalls: Int,
    val currentRunRate: Double,
    val striker: String,
    val nonStriker: String,
    val currentBowler: String,
    val isFreeHit: Boolean,
    val isLastManActive: Boolean,
    val currentOverRuns: Int,
    val currentOverNumber: Int,
    val emptySlotsInOver: Int,
    val currentOverBalls: List<LiveBallDto>,
    val batters: List<LiveBatterDto>,
    val bowlers: List<LiveBowlerDto>,
    val fallOfWickets: List<LiveFallOfWicketDto>,
    val extras: LiveExtrasDto
)

data class LiveSpectatorSnapshot(
    val broadcastId: String,
    val updatedAtMs: Long,
    val teamAName: String,
    val teamBName: String,
    val teamACaptain: String,
    val teamBCaptain: String,
    val totalOvers: Int,
    val venue: String,
    val activeInningsNumber: Int,
    val target: Int?,
    val runsNeeded: Int?,
    val ballsRemaining: Int?,
    val requiredRunRate: Double?,
    val isMatchOver: Boolean,
    val isInningsBreak: Boolean,
    val resultText: String,
    val masterOverActiveNow: Boolean,
    val masterOverMultiplier: Int,
    val viewerCount: Int,
    val innings1: LiveInningsDto,
    val innings2: LiveInningsDto?,
    /** Newest-first ball-by-ball lines for the web viewer. */
    val commentary: List<String> = emptyList(),
    /** The page with all matches sorts by this, and shows a [scheduled] match as coming up. */
    val startedAt: Long = 0L,
    val scheduled: Boolean = false
) {
    val activeInnings: LiveInningsDto
        get() = if (activeInningsNumber == 2 && innings2 != null) innings2 else innings1
}

object LiveBroadcastCodec {

    fun fromMatchSnapshot(
        broadcastId: String,
        snapshot: MatchSnapshot,
        viewerCount: Int = 0
    ): LiveSpectatorSnapshot {
        val active = snapshot.activeInnings
        val masterActive = snapshot.match.masterOverActiveInCurrentOver || active.currentOverHasMasterBall
        return LiveSpectatorSnapshot(
            broadcastId = broadcastId,
            updatedAtMs = System.currentTimeMillis(),
            teamAName = snapshot.match.teamAName,
            teamBName = snapshot.match.teamBName,
            teamACaptain = snapshot.match.teamACaptain,
            teamBCaptain = snapshot.match.teamBCaptain,
            totalOvers = snapshot.match.totalOvers,
            venue = snapshot.match.venue,
            activeInningsNumber = snapshot.activeInningsNumber,
            target = snapshot.target,
            runsNeeded = snapshot.runsNeeded,
            ballsRemaining = snapshot.ballsRemaining,
            requiredRunRate = snapshot.requiredRunRate,
            isMatchOver = snapshot.isMatchOver,
            isInningsBreak = snapshot.isInningsBreak,
            resultText = snapshot.resultText,
            masterOverActiveNow = masterActive,
            masterOverMultiplier = snapshot.match.masterOverRunMultiplier,
            viewerCount = viewerCount,
            innings1 = toInningsDto(snapshot.innings1, snapshot.match.masterOverRunMultiplier),
            innings2 = snapshot.innings2?.let { toInningsDto(it, snapshot.match.masterOverRunMultiplier) },
            commentary = Commentary.recent(snapshot),
            startedAt = snapshot.match.createdAt,
            scheduled = snapshot.match.status == "SCHEDULED"
        )
    }

    private fun toInningsDto(inn: InningsState, masterMult: Int): LiveInningsDto {
        val balls = inn.currentOverBalls.filter { !it.isManualOverAdvance }.map { ball ->
            val extra = ExtraType.fromCode(ball.extraType)
            val wicket = WicketType.fromCode(ball.wicketType)
            val label = when {
                ball.isWicket && wicket == WicketType.RETIRED -> "RET"
                ball.isWicket -> if (ball.runsScored > 0) "W+${ball.runsScored}" else "W"
                extra == ExtraType.WIDE -> {
                    val total = ball.extraRuns + ball.runsScored
                    if (total > 1) "${total}WD" else "WD"
                }
                extra == ExtraType.NO_BALL -> {
                    if (ball.runsScored > 0) "NB+${ball.runsScored}" else "NB"
                }
                extra == ExtraType.BYE -> "${ball.runsScored}B"
                extra == ExtraType.LEG_BYE -> "${ball.runsScored}LB"
                ball.isMasterOver && ball.runsScored > 0 -> "${ball.runsScored * masterMult}"
                else -> ball.runsScored.toString()
            }
            LiveBallDto(
                label = label,
                isWicket = ball.isWicket,
                isFour = !ball.isWicket && extra == ExtraType.NONE && ball.runsScored == 4,
                isSix = !ball.isWicket && extra == ExtraType.NONE && ball.runsScored == 6,
                isExtra = extra != ExtraType.NONE,
                isMasterOver = ball.isMasterOver
            )
        }
        return LiveInningsDto(
            inningsNumber = inn.inningsNumber,
            battingTeamName = inn.battingTeamName,
            bowlingTeamName = inn.bowlingTeamName,
            totalRuns = inn.totalRuns,
            wickets = inn.wickets,
            maxWickets = inn.maxWickets,
            oversFormatted = inn.oversFormatted,
            totalOversLimit = inn.totalOversLimit,
            remainingBalls = inn.remainingBalls,
            currentRunRate = inn.currentRunRate,
            striker = inn.striker,
            nonStriker = inn.nonStriker,
            currentBowler = inn.currentBowler,
            isFreeHit = inn.isFreeHit,
            isLastManActive = inn.isLastManActive,
            currentOverRuns = inn.currentOverRuns,
            currentOverNumber = (inn.completedOvers + 1).coerceAtMost(inn.totalOversLimit),
            emptySlotsInOver = (6 - inn.ballsInCurrentOver).coerceAtLeast(0),
            currentOverBalls = balls,
            batters = inn.batters.map {
                LiveBatterDto(
                    name = it.name,
                    runs = it.runs,
                    ballsFaced = it.ballsFaced,
                    fours = it.fours,
                    sixes = it.sixes,
                    isOut = it.isOut,
                    dismissalText = it.dismissalText,
                    didBat = it.didBat
                )
            },
            bowlers = inn.bowlers.map {
                LiveBowlerDto(
                    name = it.name,
                    oversFormatted = it.oversFormatted,
                    maidens = it.maidens,
                    runsConceded = it.runsConceded,
                    wickets = it.wickets,
                    economyRate = it.economyRate
                )
            },
            fallOfWickets = inn.fallOfWickets.map {
                LiveFallOfWicketDto(
                    wicketNumber = it.wicketNumber,
                    scoreAtFall = it.scoreAtFall,
                    overFormatted = it.overFormatted,
                    batterName = it.batterName
                )
            },
            extras = LiveExtrasDto(
                total = inn.extras.total,
                wides = inn.extras.wides,
                noBalls = inn.extras.noBalls,
                byes = inn.extras.byes,
                legByes = inn.extras.legByes,
                penalties = inn.extras.penalties
            )
        )
    }

    fun toDiscoveredSummary(
        snapshot: LiveSpectatorSnapshot,
        hostIp: String,
        port: Int,
        nowMs: Long = System.currentTimeMillis()
    ): DiscoveredLiveMatch {
        val active = snapshot.activeInnings
        val status = when {
            snapshot.isMatchOver -> snapshot.resultText.ifBlank { "Match completed" }
            snapshot.isInningsBreak -> "Innings break · Target ${(snapshot.innings1.totalRuns + 1)}"
            snapshot.runsNeeded != null && snapshot.ballsRemaining != null ->
                "${active.battingTeamName} need ${snapshot.runsNeeded} off ${snapshot.ballsRemaining}b"
            else -> "CRR ${String.format(Locale.US, "%.2f", active.currentRunRate)} · ${active.battingTeamName} batting"
        }
        return DiscoveredLiveMatch(
            broadcastId = snapshot.broadcastId,
            hostIp = hostIp,
            port = port,
            teamAName = snapshot.teamAName,
            teamBName = snapshot.teamBName,
            battingTeamName = active.battingTeamName,
            bowlingTeamName = active.bowlingTeamName,
            scoreText = "${active.totalRuns}/${active.wickets}",
            oversText = active.oversFormatted,
            totalOvers = snapshot.totalOvers,
            inningsNumber = snapshot.activeInningsNumber,
            statusLine = status,
            venue = snapshot.venue,
            isMatchOver = snapshot.isMatchOver,
            isInningsBreak = snapshot.isInningsBreak,
            viewerCount = snapshot.viewerCount,
            lastSeenMs = nowMs
        )
    }

    fun encodeBeaconPacket(snapshot: LiveSpectatorSnapshot, port: Int): String {
        val summary = toDiscoveredSummary(snapshot, hostIp = "", port = port)
        return JSONObject().apply {
            put("app", LiveNetworkConfig.APP_TAG)
            put("v", LiveNetworkConfig.PROTOCOL_VERSION)
            put("type", LiveNetworkConfig.PACKET_BEACON)
            put("bid", summary.broadcastId)
            put("port", port)
            put("teamA", summary.teamAName)
            put("teamB", summary.teamBName)
            put("bat", summary.battingTeamName)
            put("bowl", summary.bowlingTeamName)
            put("score", summary.scoreText)
            put("overs", summary.oversText)
            put("totOv", summary.totalOvers)
            put("inn", summary.inningsNumber)
            put("status", summary.statusLine)
            put("venue", summary.venue)
            put("over", summary.isMatchOver)
            put("brk", summary.isInningsBreak)
            put("viewers", summary.viewerCount)
        }.toString()
    }

    fun decodeBeaconPacket(raw: String, senderIp: String, nowMs: Long = System.currentTimeMillis()): DiscoveredLiveMatch? {
        return runCatching {
            val obj = JSONObject(raw)
            if (obj.optString("app") != LiveNetworkConfig.APP_TAG) return null
            if (obj.optString("type") != LiveNetworkConfig.PACKET_BEACON) return null
            val bid = obj.optString("bid", "").trim()
            val port = obj.optInt("port", 0)
            if (bid.isBlank() || port <= 0) return null
            DiscoveredLiveMatch(
                broadcastId = bid,
                hostIp = senderIp,
                port = port,
                teamAName = obj.optString("teamA", "Team A"),
                teamBName = obj.optString("teamB", "Team B"),
                battingTeamName = obj.optString("bat", "Team A"),
                bowlingTeamName = obj.optString("bowl", "Team B"),
                scoreText = obj.optString("score", "0/0"),
                oversText = obj.optString("overs", "0.0"),
                totalOvers = obj.optInt("totOv", 6),
                inningsNumber = obj.optInt("inn", 1),
                statusLine = obj.optString("status", "Live"),
                venue = obj.optString("venue", ""),
                isMatchOver = obj.optBoolean("over", false),
                isInningsBreak = obj.optBoolean("brk", false),
                viewerCount = obj.optInt("viewers", 0),
                lastSeenMs = nowMs
            )
        }.getOrNull()
    }

    fun encodeDiscoverProbe(): String {
        return JSONObject().apply {
            put("app", LiveNetworkConfig.APP_TAG)
            put("v", LiveNetworkConfig.PROTOCOL_VERSION)
            put("type", LiveNetworkConfig.PACKET_DISCOVER)
        }.toString()
    }

    fun isDiscoverProbe(raw: String): Boolean {
        return runCatching {
            val obj = JSONObject(raw)
            obj.optString("app") == LiveNetworkConfig.APP_TAG &&
                obj.optString("type") == LiveNetworkConfig.PACKET_DISCOVER
        }.getOrDefault(false)
    }

    fun encodeByePacket(broadcastId: String): String {
        return JSONObject().apply {
            put("app", LiveNetworkConfig.APP_TAG)
            put("v", LiveNetworkConfig.PROTOCOL_VERSION)
            put("type", LiveNetworkConfig.PACKET_BYE)
            put("bid", broadcastId)
        }.toString()
    }

    fun decodeByeBroadcastId(raw: String): String? {
        return runCatching {
            val obj = JSONObject(raw)
            if (obj.optString("app") != LiveNetworkConfig.APP_TAG) return null
            if (obj.optString("type") != LiveNetworkConfig.PACKET_BYE) return null
            obj.optString("bid", "").takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun encodeSnapshotMessage(snapshot: LiveSpectatorSnapshot): String {
        return JSONObject().apply {
            put("type", "snapshot")
            put("readOnly", true)
            put("payload", encodeSnapshotJsonObject(snapshot))
        }.toString()
    }

    fun encodeEndedMessage(broadcastId: String): String {
        return JSONObject().apply {
            put("type", "ended")
            put("bid", broadcastId)
        }.toString()
    }

    fun encodeReadOnlyRejectionMessage(): String {
        return JSONObject().apply {
            put("type", "error")
            put("code", "READ_ONLY")
            put("message", "Spectators have strictly read-only access.")
        }.toString()
    }

    fun encodeSnapshotJson(snapshot: LiveSpectatorSnapshot): String =
        encodeSnapshotJsonObject(snapshot).toString()

    fun encodeSnapshotJsonObject(s: LiveSpectatorSnapshot): JSONObject = JSONObject().apply {
        put("broadcastId", s.broadcastId)
        put("updatedAtMs", s.updatedAtMs)
        put("teamAName", s.teamAName)
        put("teamBName", s.teamBName)
        put("teamACaptain", s.teamACaptain)
        put("teamBCaptain", s.teamBCaptain)
        put("totalOvers", s.totalOvers)
        put("venue", s.venue)
        put("activeInningsNumber", s.activeInningsNumber)
        if (s.target != null) put("target", s.target)
        if (s.runsNeeded != null) put("runsNeeded", s.runsNeeded)
        if (s.ballsRemaining != null) put("ballsRemaining", s.ballsRemaining)
        if (s.requiredRunRate != null) put("requiredRunRate", s.requiredRunRate)
        put("isMatchOver", s.isMatchOver)
        put("isInningsBreak", s.isInningsBreak)
        put("resultText", s.resultText)
        put("masterOverActiveNow", s.masterOverActiveNow)
        put("masterOverMultiplier", s.masterOverMultiplier)
        put("viewerCount", s.viewerCount)
        put("innings1", encodeInnings(s.innings1))
        if (s.innings2 != null) put("innings2", encodeInnings(s.innings2))
        put("commentary", org.json.JSONArray(s.commentary))
        if (s.startedAt > 0L) put("startedAt", s.startedAt)
        if (s.scheduled) put("scheduled", true)
    }

    private fun encodeInnings(inn: LiveInningsDto): JSONObject = JSONObject().apply {
        put("inningsNumber", inn.inningsNumber)
        put("battingTeamName", inn.battingTeamName)
        put("bowlingTeamName", inn.bowlingTeamName)
        put("totalRuns", inn.totalRuns)
        put("wickets", inn.wickets)
        put("maxWickets", inn.maxWickets)
        put("oversFormatted", inn.oversFormatted)
        put("totalOversLimit", inn.totalOversLimit)
        put("remainingBalls", inn.remainingBalls)
        put("currentRunRate", inn.currentRunRate)
        put("striker", inn.striker)
        put("nonStriker", inn.nonStriker)
        put("currentBowler", inn.currentBowler)
        put("isFreeHit", inn.isFreeHit)
        put("isLastManActive", inn.isLastManActive)
        put("currentOverRuns", inn.currentOverRuns)
        put("currentOverNumber", inn.currentOverNumber)
        put("emptySlotsInOver", inn.emptySlotsInOver)
        put("currentOverBalls", JSONArray().apply {
            inn.currentOverBalls.forEach { b ->
                put(JSONObject().apply {
                    put("l", b.label)
                    put("w", b.isWicket)
                    put("f", b.isFour)
                    put("s", b.isSix)
                    put("e", b.isExtra)
                    put("m", b.isMasterOver)
                })
            }
        })
        put("batters", JSONArray().apply {
            inn.batters.forEach { b ->
                put(JSONObject().apply {
                    put("n", b.name)
                    put("r", b.runs)
                    put("b", b.ballsFaced)
                    put("f", b.fours)
                    put("s", b.sixes)
                    put("o", b.isOut)
                    put("d", b.dismissalText)
                    put("db", b.didBat)
                })
            }
        })
        put("bowlers", JSONArray().apply {
            inn.bowlers.forEach { bw ->
                put(JSONObject().apply {
                    put("n", bw.name)
                    put("ov", bw.oversFormatted)
                    put("m", bw.maidens)
                    put("r", bw.runsConceded)
                    put("w", bw.wickets)
                    put("ec", bw.economyRate)
                })
            }
        })
        put("fow", JSONArray().apply {
            inn.fallOfWickets.forEach { f ->
                put(JSONObject().apply {
                    put("wn", f.wicketNumber)
                    put("sc", f.scoreAtFall)
                    put("ov", f.overFormatted)
                    put("bn", f.batterName)
                })
            }
        })
        put("extras", JSONObject().apply {
            put("t", inn.extras.total)
            put("wd", inn.extras.wides)
            put("nb", inn.extras.noBalls)
            put("b", inn.extras.byes)
            put("lb", inn.extras.legByes)
            put("p", inn.extras.penalties)
        })
    }

    fun decodeSnapshotJson(raw: String): LiveSpectatorSnapshot? {
        return runCatching {
            val obj = JSONObject(raw)
            val payload = if (obj.has("payload")) obj.getJSONObject("payload") else obj
            decodeSnapshotJsonObject(payload)
        }.getOrNull()
    }

    fun decodeSnapshotJsonObject(obj: JSONObject): LiveSpectatorSnapshot {
        return LiveSpectatorSnapshot(
            broadcastId = obj.optString("broadcastId", ""),
            updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis()),
            teamAName = obj.optString("teamAName", "Team A"),
            teamBName = obj.optString("teamBName", "Team B"),
            teamACaptain = obj.optString("teamACaptain", ""),
            teamBCaptain = obj.optString("teamBCaptain", ""),
            totalOvers = obj.optInt("totalOvers", 6),
            venue = obj.optString("venue", ""),
            activeInningsNumber = obj.optInt("activeInningsNumber", 1),
            target = if (obj.has("target")) obj.optInt("target") else null,
            runsNeeded = if (obj.has("runsNeeded")) obj.optInt("runsNeeded") else null,
            ballsRemaining = if (obj.has("ballsRemaining")) obj.optInt("ballsRemaining") else null,
            requiredRunRate = if (obj.has("requiredRunRate")) obj.optDouble("requiredRunRate") else null,
            isMatchOver = obj.optBoolean("isMatchOver", false),
            isInningsBreak = obj.optBoolean("isInningsBreak", false),
            resultText = obj.optString("resultText", ""),
            masterOverActiveNow = obj.optBoolean("masterOverActiveNow", false),
            masterOverMultiplier = obj.optInt("masterOverMultiplier", 2),
            viewerCount = obj.optInt("viewerCount", 0),
            innings1 = decodeInnings(obj.getJSONObject("innings1")),
            innings2 = if (obj.has("innings2") && !obj.isNull("innings2")) {
                decodeInnings(obj.getJSONObject("innings2"))
            } else null
        )
    }

    private fun decodeInnings(obj: JSONObject): LiveInningsDto {
        val ballsArr = obj.optJSONArray("currentOverBalls") ?: JSONArray()
        val balls = (0 until ballsArr.length()).map { i ->
            val b = ballsArr.getJSONObject(i)
            LiveBallDto(
                label = b.optString("l", "0"),
                isWicket = b.optBoolean("w", false),
                isFour = b.optBoolean("f", false),
                isSix = b.optBoolean("s", false),
                isExtra = b.optBoolean("e", false),
                isMasterOver = b.optBoolean("m", false)
            )
        }
        val battersArr = obj.optJSONArray("batters") ?: JSONArray()
        val batters = (0 until battersArr.length()).map { i ->
            val b = battersArr.getJSONObject(i)
            LiveBatterDto(
                name = b.optString("n", ""),
                runs = b.optInt("r", 0),
                ballsFaced = b.optInt("b", 0),
                fours = b.optInt("f", 0),
                sixes = b.optInt("s", 0),
                isOut = b.optBoolean("o", false),
                dismissalText = b.optString("d", "not out"),
                didBat = b.optBoolean("db", false)
            )
        }
        val bowlersArr = obj.optJSONArray("bowlers") ?: JSONArray()
        val bowlers = (0 until bowlersArr.length()).map { i ->
            val bw = bowlersArr.getJSONObject(i)
            LiveBowlerDto(
                name = bw.optString("n", ""),
                oversFormatted = bw.optString("ov", "0.0"),
                maidens = bw.optInt("m", 0),
                runsConceded = bw.optInt("r", 0),
                wickets = bw.optInt("w", 0),
                economyRate = bw.optDouble("ec", 0.0)
            )
        }
        val fowArr = obj.optJSONArray("fow") ?: JSONArray()
        val fows = (0 until fowArr.length()).map { i ->
            val f = fowArr.getJSONObject(i)
            LiveFallOfWicketDto(
                wicketNumber = f.optInt("wn", 1),
                scoreAtFall = f.optInt("sc", 0),
                overFormatted = f.optString("ov", "0.0"),
                batterName = f.optString("bn", "")
            )
        }
        val extObj = obj.optJSONObject("extras") ?: JSONObject()
        return LiveInningsDto(
            inningsNumber = obj.optInt("inningsNumber", 1),
            battingTeamName = obj.optString("battingTeamName", "Team A"),
            bowlingTeamName = obj.optString("bowlingTeamName", "Team B"),
            totalRuns = obj.optInt("totalRuns", 0),
            wickets = obj.optInt("wickets", 0),
            maxWickets = obj.optInt("maxWickets", 6),
            oversFormatted = obj.optString("oversFormatted", "0.0"),
            totalOversLimit = obj.optInt("totalOversLimit", 6),
            remainingBalls = obj.optInt("remainingBalls", 0),
            currentRunRate = obj.optDouble("currentRunRate", 0.0),
            striker = obj.optString("striker", ""),
            nonStriker = obj.optString("nonStriker", ""),
            currentBowler = obj.optString("currentBowler", ""),
            isFreeHit = obj.optBoolean("isFreeHit", false),
            isLastManActive = obj.optBoolean("isLastManActive", false),
            currentOverRuns = obj.optInt("currentOverRuns", 0),
            currentOverNumber = obj.optInt("currentOverNumber", 1),
            emptySlotsInOver = obj.optInt("emptySlotsInOver", 6),
            currentOverBalls = balls,
            batters = batters,
            bowlers = bowlers,
            fallOfWickets = fows,
            extras = LiveExtrasDto(
                total = extObj.optInt("t", 0),
                wides = extObj.optInt("wd", 0),
                noBalls = extObj.optInt("nb", 0),
                byes = extObj.optInt("b", 0),
                legByes = extObj.optInt("lb", 0),
                penalties = extObj.optInt("p", 0)
            )
        )
    }
}

object WifiDirectTxtCodec {
    private fun clamp(text: String, maxLen: Int): String =
        text.replace("\n", " ").trim().take(maxLen)

    /**
     * Builds a compact DNS-SD TXT record map (well within Wi-Fi Direct's ~255-byte TXT frame limit)
     * advertising a read-only TurfBox live match to nearby Android peers without any router or internet.
     */
    fun encodeTxtRecord(snapshot: LiveSpectatorSnapshot, port: Int): Map<String, String> {
        val summary = LiveBroadcastCodec.toDiscoveredSummary(snapshot, hostIp = "", port = port)
        return linkedMapOf(
            "app" to LiveNetworkConfig.APP_TAG,
            "v" to LiveNetworkConfig.PROTOCOL_VERSION.toString(),
            "bid" to clamp(summary.broadcastId, 20),
            "p" to port.toString(),
            "tA" to clamp(summary.teamAName, 20),
            "tB" to clamp(summary.teamBName, 20),
            "bat" to clamp(summary.battingTeamName, 20),
            "sc" to clamp(summary.scoreText, 12),
            "ov" to clamp(summary.oversText, 8),
            "to" to summary.totalOvers.toString(),
            "in" to summary.inningsNumber.toString(),
            "vw" to summary.viewerCount.toString(),
            "mo" to if (summary.isMatchOver) "1" else "0",
            "ib" to if (summary.isInningsBreak) "1" else "0",
            "st" to clamp(summary.statusLine, 36)
        )
    }

    fun decodeTxtRecord(
        record: Map<String, String>,
        deviceAddress: String,
        deviceName: String,
        resolvedHostIp: String = "",
        nowMs: Long = System.currentTimeMillis()
    ): DiscoveredLiveMatch? {
        if (record["app"] != LiveNetworkConfig.APP_TAG) return null
        val bid = record["bid"]?.trim().orEmpty()
        val port = record["p"]?.toIntOrNull() ?: 0
        if (bid.isBlank() || port <= 0 || deviceAddress.isBlank()) return null

        val teamA = record["tA"]?.takeIf { it.isNotBlank() } ?: "Team A"
        val teamB = record["tB"]?.takeIf { it.isNotBlank() } ?: "Team B"
        val batting = record["bat"]?.takeIf { it.isNotBlank() } ?: teamA
        val bowling = if (batting.equals(teamA, ignoreCase = true)) teamB else teamA

        return DiscoveredLiveMatch(
            broadcastId = bid,
            hostIp = resolvedHostIp,
            port = port,
            teamAName = teamA,
            teamBName = teamB,
            battingTeamName = batting,
            bowlingTeamName = bowling,
            scoreText = record["sc"]?.takeIf { it.isNotBlank() } ?: "0/0",
            oversText = record["ov"]?.takeIf { it.isNotBlank() } ?: "0.0",
            totalOvers = record["to"]?.toIntOrNull() ?: 6,
            inningsNumber = record["in"]?.toIntOrNull() ?: 1,
            statusLine = record["st"]?.takeIf { it.isNotBlank() } ?: "Live via Wi-Fi Direct",
            venue = "",
            isMatchOver = record["mo"] == "1",
            isInningsBreak = record["ib"] == "1",
            viewerCount = record["vw"]?.toIntOrNull() ?: 0,
            lastSeenMs = nowMs,
            transport = LiveDiscoveryTransport.WIFI_DIRECT,
            p2pDeviceAddress = deviceAddress,
            p2pDeviceName = deviceName.ifBlank { "Nearby Scorer" }
        )
    }

    /**
     * Merges LAN/Hotspot and Wi-Fi Direct discovered lists by broadcastId.
     * Prefers already-reachable WIFI_LAN entries when the same broadcast is visible on both transports.
     */
    fun mergeDiscoveredMatches(
        lanMatches: List<DiscoveredLiveMatch>,
        p2pMatches: List<DiscoveredLiveMatch>
    ): List<DiscoveredLiveMatch> {
        val merged = LinkedHashMap<String, DiscoveredLiveMatch>()
        p2pMatches.forEach { merged[it.broadcastId] = it }
        lanMatches.forEach { merged[it.broadcastId] = it }
        return merged.values.sortedByDescending { it.lastSeenMs }
    }
}

object LiveWifiNetworkHelper {

    fun findActiveWifiNetwork(context: Context): Network? {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return null
        return runCatching {
            cm.allNetworks.firstOrNull { net ->
                val caps = cm.getNetworkCapabilities(net)
                caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            }
        }.getOrNull()
    }

    fun isWifiConnected(context: Context): Boolean = findActiveWifiNetwork(context) != null

    fun isWifiDirectSubnetIp(ip: String): Boolean = ip.startsWith("192.168.49.")

    fun findLocalP2pInterfaceAddress(): Inet4Address? {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching null
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                val name = iface.name.lowercase(Locale.US)
                if (!name.startsWith("p2p")) continue
                for (addr in iface.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                        return@runCatching addr
                    }
                }
            }
            null
        }.getOrNull()
    }

    fun getWifiGatewayIp(context: Context): String? {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val wifiNet = findActiveWifiNetwork(context)
        if (cm != null && wifiNet != null) {
            val fromRoutes = runCatching {
                cm.getLinkProperties(wifiNet)?.routes
                    ?.mapNotNull { it.gateway }
                    ?.firstOrNull { it is Inet4Address && !it.isLoopbackAddress && !it.isAnyLocalAddress }
                    ?.hostAddress
            }.getOrNull()
            if (!fromRoutes.isNullOrBlank()) return fromRoutes
        }
        // Fallback via WifiManager DHCP info
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        return runCatching {
            @Suppress("DEPRECATION")
            val gwInt = wm?.dhcpInfo?.gateway ?: 0
            if (gwInt == 0) return@runCatching null
            val bytes = byteArrayOf(
                (gwInt and 0xFF).toByte(),
                ((gwInt ushr 8) and 0xFF).toByte(),
                ((gwInt ushr 16) and 0xFF).toByte(),
                ((gwInt ushr 24) and 0xFF).toByte()
            )
            InetAddress.getByAddress(bytes).hostAddress
        }.getOrNull()
    }

    fun getLocalIpv4Addresses(): List<String> {
        val scored = mutableListOf<Pair<Int, String>>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                val name = iface.name.lowercase(Locale.US)
                // Skip cellular, VPN tunnels, and dummy interfaces so QR URL points to local Wi-Fi / Hotspot / P2P
                if (name.startsWith("rmnet") || name.startsWith("ccmni") || name.startsWith("pdp") ||
                    name.startsWith("tun") || name.startsWith("ppp") || name.startsWith("dummy")
                ) {
                    continue
                }
                for (addr in iface.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                        val ip = addr.hostAddress ?: continue
                        val priority = when {
                            name.startsWith("ap") || name.startsWith("swlan") || name.startsWith("softap") -> 0
                            ip.startsWith("192.168.43.") -> 1
                            name.startsWith("wlan") && !name.startsWith("p2p") -> 2
                            ip.startsWith("192.168.") && !ip.startsWith("192.168.49.") -> 3
                            name.startsWith("p2p") || ip.startsWith("192.168.49.") -> 4
                            ip.startsWith("10.") || ip.startsWith("172.") -> 5
                            else -> 6
                        }
                        scored.add(priority to ip)
                    }
                }
            }
        }
        return scored.sortedBy { it.first }.map { it.second }.distinct()
    }

    fun getBroadcastAddresses(): List<InetAddress> {
        val result = linkedSetOf<InetAddress>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (ifaceAddr in iface.interfaceAddresses) {
                    val bcast = ifaceAddr.broadcast
                    if (bcast is Inet4Address && !bcast.isLoopbackAddress) {
                        result.add(bcast)
                    }
                }
            }
        }
        runCatching {
            result.add(InetAddress.getByName("255.255.255.255"))
        }
        return result.toList()
    }
}
