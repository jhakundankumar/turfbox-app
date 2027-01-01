package com.example.data.sync

import android.content.Context
import android.os.Build
import android.util.Base64
import androidx.room.withTransaction
import com.example.data.engine.CricketEngine
import com.example.data.live.CloudLivePublisher
import com.example.data.local.AppDatabase
import com.example.data.local.BallEntity
import com.example.data.local.MatchEntity
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.RosterSerializer
import com.example.data.local.SavedTeamEntity
import com.example.data.local.TournamentEntity
import com.example.ui.photos.PhotoStore
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

/** Records as they travel between phones. Field names and defaults must stay the same as in the web app (app/sync.js). */
object SyncCodec {
    private const val MAX_KEY = 200

    fun playerKey(p: PlayerProfileEntity) = "p:" + p.name.trim().lowercase()
    fun teamKey(t: SavedTeamEntity) = "t:" + t.name.trim().lowercase()
    fun matchKey(m: MatchEntity) = "m:${m.createdAt}:${m.teamAName.trim().lowercase()}:${m.teamBName.trim().lowercase()}"
    fun cupKey(t: TournamentEntity) = "c:${t.createdAt}:${t.name.trim().lowercase()}"
    fun fits(key: String) = key.length <= MAX_KEY

    fun shareUrl(code: String) = "${CloudLivePublisher.BASE_URL}/app/#/join/$code"

    /** The 12-letter code in a share link, or typed by hand. */
    fun codeIn(text: String): String? =
        Regex("join/([a-z0-9]{12})\\b", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)?.lowercase()
            ?: text.lowercase().filter { it in 'a'..'z' || it in '0'..'9' }.takeIf { it.length == 12 }

    /** A 6-digit number that stands for a long code. It may be typed as "652 282". */
    fun shortIn(text: String): String? =
        text.filterNot { it.isWhitespace() || it == '-' }.takeIf { t -> t.length == 6 && t.all { it in '0'..'9' } }

    /** A link that makes its opener the scorer also names the phone that gave it: join/<code>/<phone>. */
    fun giverIn(text: String): String? =
        Regex("join/[a-z0-9]{12}/([a-z0-9]{10})\\b", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)?.lowercase()

    fun player(p: PlayerProfileEntity): JSONObject = JSONObject()
        .put("name", p.name)
        .put("preferredBattingOrder", p.preferredBattingOrder)
        .put("battingPosition", p.battingPosition)
        .put("bowlingStyle", p.bowlingStyle)
        .put("createdAt", p.createdAt)

    fun player(o: JSONObject) = PlayerProfileEntity(
        name = o.optString("name"),
        preferredBattingOrder = o.optString("preferredBattingOrder", "Top Order (1-3)"),
        battingPosition = o.optInt("battingPosition", 1),
        bowlingStyle = o.optString("bowlingStyle", "Fast"),
        createdAt = o.optLong("createdAt")
    )

    fun team(t: SavedTeamEntity): JSONObject = JSONObject()
        .put("name", t.name)
        .put("captainName", t.captainName)
        .put("playersSerialized", t.playersSerialized)
        .put("createdAt", t.createdAt)

    fun team(o: JSONObject) = SavedTeamEntity(
        name = o.optString("name"),
        captainName = o.optString("captainName"),
        playersSerialized = o.optString("playersSerialized"),
        createdAt = o.optLong("createdAt")
    )

    fun tournament(c: TournamentEntity): JSONObject = JSONObject()
        .put("name", c.name)
        .put("season", c.season)
        .put("format", c.format)
        .put("totalOvers", c.totalOvers)
        .put("playersPerTeam", c.playersPerTeam)
        .put("teamNamesSerialized", c.teamNamesSerialized)
        .put("createdAt", c.createdAt)

    fun tournament(o: JSONObject) = TournamentEntity(
        name = o.optString("name"),
        season = o.optString("season", "Season 1"),
        format = o.optString("format", "League"),
        totalOvers = o.optInt("totalOvers", 6),
        playersPerTeam = o.optInt("playersPerTeam", 6),
        teamNamesSerialized = o.optString("teamNamesSerialized"),
        createdAt = o.optLong("createdAt")
    )

    /** [data]: the JPEG in base64. Photos are kept by name, like career stats; the name is always written in lower case here. */
    fun photo(name: String, data: String): JSONObject = JSONObject().put("name", name.trim().lowercase()).put("data", data)

    fun isPhoto(data: String) = data.length < 90_000 && Regex("[A-Za-z0-9+/]+=*").matches(data)

    /** [cup]: key of the match's tournament. Ids differ on each phone, so the key travels. */
    fun match(m: MatchEntity, balls: List<BallEntity>, cup: String? = null): JSONObject {
        val list = JSONArray()
        balls.forEach { list.put(ball(it)) }
        return JSONObject()
            .put("teamAName", m.teamAName)
            .put("teamBName", m.teamBName)
            .put("teamAPlayersSerialized", m.teamAPlayersSerialized)
            .put("teamBPlayersSerialized", m.teamBPlayersSerialized)
            .put("totalOvers", m.totalOvers)
            .put("playersPerTeam", m.playersPerTeam)
            .put("tossWinner", m.tossWinner)
            .put("tossDecision", m.tossDecision)
            .put("lastManStanding", m.lastManStanding)
            .put("wideRunValue", m.wideRunValue)
            .put("noBallRunValue", m.noBallRunValue)
            .put("reballOnWide", m.reballOnWide)
            .put("reballOnNoBall", m.reballOnNoBall)
            .put("wicketPenaltyRuns", m.wicketPenaltyRuns)
            .put("status", m.status)
            .put("currentInnings", m.currentInnings)
            .put("inn1Opener1", m.inn1Opener1)
            .put("inn1Opener2", m.inn1Opener2)
            .put("inn1OpeningBowler", m.inn1OpeningBowler)
            .put("inn2Opener1", m.inn2Opener1)
            .put("inn2Opener2", m.inn2Opener2)
            .put("inn2OpeningBowler", m.inn2OpeningBowler)
            .put("activeStriker", m.activeStriker)
            .put("activeNonStriker", m.activeNonStriker)
            .put("activeBowler", m.activeBowler)
            .put("inn1Declared", m.inn1Declared)
            .put("inn2Declared", m.inn2Declared)
            .put("venue", m.venue)
            .put("ballType", m.ballType)
            .put("matchType", m.matchType)
            .put("groundSize", m.groundSize)
            .put("enableMasterOver", m.enableMasterOver)
            .put("masterOversPerInnings", m.masterOversPerInnings)
            .put("masterOverRunMultiplier", m.masterOverRunMultiplier)
            .put("masterOverWicketPenalty", m.masterOverWicketPenalty)
            .put("masterOverDoubleExtras", m.masterOverDoubleExtras)
            .put("allowRetire", m.allowRetire)
            .put("matchTitle", m.matchTitle)
            .put("masterOverActiveInCurrentOver", m.masterOverActiveInCurrentOver)
            .put("resultSummary", m.resultSummary)
            .put("teamACaptain", m.teamACaptain)
            .put("teamBCaptain", m.teamBCaptain)
            .put("isDeleted", m.isDeleted)
            .put("deletedAt", m.deletedAt)
            .put("createdAt", m.createdAt)
            .put("updatedAt", m.updatedAt)
            .put("balls", list)
            .also { if (cup != null) it.put("tournament", cup) }
    }

    fun match(o: JSONObject) = MatchEntity(
        teamAName = o.optString("teamAName"),
        teamBName = o.optString("teamBName"),
        teamAPlayersSerialized = o.optString("teamAPlayersSerialized"),
        teamBPlayersSerialized = o.optString("teamBPlayersSerialized"),
        totalOvers = o.optInt("totalOvers", 6),
        playersPerTeam = o.optInt("playersPerTeam", 7),
        tossWinner = o.optString("tossWinner", "A"),
        tossDecision = o.optString("tossDecision", "BAT"),
        lastManStanding = o.optBoolean("lastManStanding", true),
        wideRunValue = o.optInt("wideRunValue", 1),
        noBallRunValue = o.optInt("noBallRunValue", 1),
        reballOnWide = o.optBoolean("reballOnWide", true),
        reballOnNoBall = o.optBoolean("reballOnNoBall", true),
        wicketPenaltyRuns = o.optInt("wicketPenaltyRuns", 0),
        status = o.optString("status", "IN_PROGRESS"),
        currentInnings = o.optInt("currentInnings", 1),
        inn1Opener1 = o.optString("inn1Opener1"),
        inn1Opener2 = o.optString("inn1Opener2"),
        inn1OpeningBowler = o.optString("inn1OpeningBowler"),
        inn2Opener1 = o.optString("inn2Opener1"),
        inn2Opener2 = o.optString("inn2Opener2"),
        inn2OpeningBowler = o.optString("inn2OpeningBowler"),
        activeStriker = o.optString("activeStriker"),
        activeNonStriker = o.optString("activeNonStriker"),
        activeBowler = o.optString("activeBowler"),
        inn1Declared = o.optBoolean("inn1Declared", false),
        inn2Declared = o.optBoolean("inn2Declared", false),
        venue = o.optString("venue", "Box Cricket Turf"),
        ballType = o.optString("ballType", "Tennis Ball"),
        matchType = o.optString("matchType", "Box Cricket"),
        groundSize = o.optString("groundSize", "Small (Indoor)"),
        enableMasterOver = o.optBoolean("enableMasterOver", false),
        masterOversPerInnings = o.optInt("masterOversPerInnings", 0),
        masterOverRunMultiplier = o.optInt("masterOverRunMultiplier", 2),
        masterOverWicketPenalty = o.optInt("masterOverWicketPenalty", -10),
        masterOverDoubleExtras = o.optBoolean("masterOverDoubleExtras", true),
        allowRetire = o.optBoolean("allowRetire", true),
        matchTitle = o.optString("matchTitle"),
        masterOverActiveInCurrentOver = o.optBoolean("masterOverActiveInCurrentOver", false),
        resultSummary = o.optString("resultSummary"),
        teamACaptain = o.optString("teamACaptain"),
        teamBCaptain = o.optString("teamBCaptain"),
        isDeleted = o.optBoolean("isDeleted", false),
        deletedAt = o.optLong("deletedAt"),
        createdAt = o.optLong("createdAt"),
        updatedAt = o.optLong("updatedAt")
    )

    /** Values equal to the default are left out to keep a match small. */
    fun ball(b: BallEntity): JSONObject {
        val o = JSONObject()
        fun put(name: String, value: Any, default: Any) {
            if (value != default) o.put(name, value)
        }
        put("inningsNumber", b.inningsNumber, 1)
        put("sequenceNumber", b.sequenceNumber, 0)
        put("overNumber", b.overNumber, 0)
        put("ballInOver", b.ballInOver, 1)
        put("strikerName", b.strikerName, "")
        put("nonStrikerName", b.nonStrikerName, "")
        put("bowlerName", b.bowlerName, "")
        put("runsScored", b.runsScored, 0)
        put("extraRuns", b.extraRuns, 0)
        put("extraType", b.extraType, "NONE")
        put("isLegalDelivery", b.isLegalDelivery, true)
        put("isManualOverAdvance", b.isManualOverAdvance, false)
        put("isMasterOver", b.isMasterOver, false)
        put("isWicket", b.isWicket, false)
        put("wicketType", b.wicketType, "NONE")
        put("dismissedBatterName", b.dismissedBatterName, "")
        put("fielderName", b.fielderName, "")
        put("afterStrikerName", b.afterStrikerName, "")
        put("afterNonStrikerName", b.afterNonStrikerName, "")
        put("afterBowlerName", b.afterBowlerName, "")
        put("timestamp", b.timestamp, 0L)
        put("shotZone", b.shotZone, -1)
        return o
    }

    fun balls(o: JSONObject, matchId: Long): List<BallEntity> {
        val list = o.optJSONArray("balls") ?: JSONArray()
        return (0 until list.length()).mapNotNull { list.optJSONObject(it) }.map { ball(it, matchId) }
            .sortedWith(compareBy({ it.inningsNumber }, { it.sequenceNumber }))
    }

    private fun ball(o: JSONObject, matchId: Long) = BallEntity(
        matchId = matchId,
        inningsNumber = o.optInt("inningsNumber", 1),
        sequenceNumber = o.optInt("sequenceNumber", 0),
        overNumber = o.optInt("overNumber", 0),
        ballInOver = o.optInt("ballInOver", 1),
        strikerName = o.optString("strikerName"),
        nonStrikerName = o.optString("nonStrikerName"),
        bowlerName = o.optString("bowlerName"),
        runsScored = o.optInt("runsScored", 0),
        extraRuns = o.optInt("extraRuns", 0),
        extraType = o.optString("extraType", "NONE"),
        isLegalDelivery = o.optBoolean("isLegalDelivery", true),
        isManualOverAdvance = o.optBoolean("isManualOverAdvance", false),
        isMasterOver = o.optBoolean("isMasterOver", false),
        isWicket = o.optBoolean("isWicket", false),
        wicketType = o.optString("wicketType", "NONE"),
        dismissedBatterName = o.optString("dismissedBatterName"),
        fielderName = o.optString("fielderName"),
        afterStrikerName = o.optString("afterStrikerName"),
        afterNonStrikerName = o.optString("afterNonStrikerName"),
        afterBowlerName = o.optString("afterBowlerName"),
        timestamp = o.optLong("timestamp"),
        shotZone = o.optInt("shotZone", -1)
    )

    /** Reads a record from another phone and writes it our way, so equal records give equal text. */
    fun clean(key: String, o: JSONObject, alone: Boolean = false): JSONObject = when (key[0]) {
        'p' -> player(player(o))
        't' -> team(team(o))
        'c' -> tournament(tournament(o))
        'f' -> photo(key.drop(2), o.optString("data").takeIf { isPhoto(it) }.orEmpty())
        else -> match(match(o), balls(o, 0L), o.optString("tournament").takeIf { !alone && it.length <= MAX_KEY && Regex("c:\\d+:.*").matches(it) })
    }

    /** Equal for equal records. The time of the last change does not count, and a deleted tournament is not an edit of its matches. */
    fun hash(o: JSONObject): String {
        val copy = JSONObject()
        o.keys().forEach { if (it != "updatedAt" && it != "tournament") copy.put(it, o.get(it)) }
        return MessageDigest.getInstance("MD5").digest(copy.toString().toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }
}

data class SyncConflict(val key: String, val title: String, val thisPhone: String, val otherPhone: String)

/** Another phone asks to score a match this phone is scoring. */
data class ScoreRequest(val key: String, val title: String, val who: String, val owner: String, val time: Long)

/** This phone asked to score a match at [since]. After 30 seconds without an answer it may take over. */
data class ScoreWish(val key: String, val since: Long, val refused: Boolean = false)

/** A match that has its own code. [mine]: this phone shared it, so this phone can stop it. */
data class SharedMatch(val code: String, val mine: Boolean)

/** A phone that uses this phone's code. [seen]: when it last synced. */
data class ConnectedPhone(val id: String, val name: String, val seen: Long, val isThis: Boolean)

data class JoinResult(val problem: String?, val matchId: Long? = null)

/** What the page with all matches still needs: channels to [hide] (id to key), and matches to [list] that another phone scores (match key to "ID:key"). */
data class PageWork(val hide: Map<String, String> = emptyMap(), val list: Map<String, String> = emptyMap())

/** A match in the list where the user picks what others can watch. */
data class WatchMatch(val key: String, val title: String, val time: Long, val status: String, val shown: Boolean)

data class PhoneSyncUi(
    val code: String? = null,
    /** "", "offline", "server", or "gone" when the code no longer exists */
    val error: String = "",
    val syncedAt: Long = 0L,
    /** This person's name, shown to the other scorers */
    val name: String = "",
    val phones: List<ConnectedPhone> = emptyList(),
    /** The page with all shared matches of this phone and its connected phones */
    val livePage: String = "",
    /** Every match is shared without tapping Make Live */
    val shareAll: Boolean = false,
    /** Matches another phone is scoring, with the scorer's name ("" when not known) */
    val scoredElsewhere: Map<String, String> = emptyMap(),
    /** Matches that cannot be reached now, so the score may be old */
    val offline: Set<String> = emptySet(),
    val shared: Map<String, SharedMatch> = emptyMap(),
    val wish: ScoreWish? = null,
    val request: ScoreRequest? = null,
    val conflict: SyncConflict? = null
) {
    fun isScoredElsewhere(match: MatchEntity) = scoredElsewhere.isNotEmpty() && SyncCodec.matchKey(match) in scoredElsewhere
}

/** A 6-digit [number] for [code]. The server accepts it once, until [until]. [phones]: how many were connected when it was made. */
class ShortCode(val number: String, val code: String, val until: Long, val phones: Int)

/**
 * Keeps records the same on every phone that has the code. Each code is one group: the main group holds all matches, teams,
 * players, tournaments and player photos; a shared match is a group with only that match in it.
 * There is no change log: each record is compared with what was last synced, so nothing can be forgotten.
 * Who scores a match and its live link are kept once for all groups ([Marks]), so news from one group reaches the others.
 * The web app has the same rules in app/sync.js; change both together.
 */
class PhoneSync private constructor(context: Context) {

    private class Entry(val rev: Long, val hash: String, val owner: String, val live: String)
    private class Other(val rev: Long, val owner: String, val live: String, val data: JSONObject)
    private class Local(val id: Long, val data: JSONObject, val hash: String)
    private class Ask(val key: String, val owner: String, val time: Long, val refused: Boolean)
    private class HttpError(val status: Int) : IOException("HTTP $status")

    private class Marks(val me: String, val pass: String, var board: String) {
        // [pass] proves this phone to the server; [board] is the secret of the page with all shared matches
        var name = ""
        val own = HashMap<String, String>() // match key -> scorer as "phone id~name"
        val live = HashMap<String, String>() // match key -> live channel as "ID:key:1", or ":0" when stopped
        var all = false // share every match without tapping Make Live
        val done = HashMap<String, String>() // match key -> what viewers already have of it
        val hide = HashMap<String, String>() // live channel id -> key, until the server has hidden it
        val tag: String get() = "$me~$name".take(40)
    }

    private class Group(var code: String) { // changes when a phone is removed
        var only: String? = null // the one match this code is for
        var host = false // this phone shared it
        var make = false // the code is new
        var oneOnly = false // accept only a one-match code
        var since = 0L
        val entries = HashMap<String, Entry>()
        val conflicts = LinkedHashMap<String, Other>()

        // Not saved
        var asks: List<Ask> = emptyList()
        var phones: List<ConnectedPhone> = emptyList()
        var say: JSONObject? = null
        var gone = false
        var closed = false
        var news = false
        var error = ""
        var syncedAt = 0L
    }

    private val app = context.applicationContext
    private val db = AppDatabase.getInstance(context)
    private val photos = HashMap<String, Pair<Long, String>>() // file -> time of its last change, base64
    private val prefs = context.getSharedPreferences("turfbox_sync", Context.MODE_PRIVATE)
    private val background = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val running = Mutex() // one sync at a time
    private val lock = Mutex() // guards everything below, never held during network calls
    private val wake = Channel<Unit>(Channel.CONFLATED)
    private var marks = newMarks()
    private var main: Group? = null
    private val shares = mutableListOf<Group>()
    private var wish: ScoreWish? = null
    private val answered = HashSet<String>()

    /** True while a match is open: check more often, so a take-over on the other phone shows at once. */
    @Volatile
    var matchOpen = false

    private val _ui = MutableStateFlow(PhoneSyncUi())
    val ui: StateFlow<PhoneSyncUi> = _ui.asStateFlow()

    private val _liveLinks = MutableStateFlow<Map<String, String>>(emptyMap())

    /** Live channels ("ID:key") of the matches this phone must send to the internet. */
    val liveLinks: StateFlow<Map<String, String>> = _liveLinks.asStateFlow()

    private val _pageWork = MutableStateFlow(PageWork())
    val pageWork: StateFlow<PageWork> = _pageWork.asStateFlow()
    private val ended = HashSet<String>() // live was stopped, and viewers keep the last score

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        load()
        save()
        PhotoStore.onChange = { wake.trySend(Unit) }
        _ui.value = uiOf(null, null)
        _liveLinks.value = linksToSend()
        _pageWork.value = workToDo()
    }

    // ---- Called by the screens ----

    /** Makes a new code for the whole phone. Returns null when it worked, else what went wrong. */
    suspend fun create(): String? = connect(Group(randomText(12)).apply { make = true })

    /** A short number for the whole-phone code, or null when the server can't be reached. */
    suspend fun shortCode(): ShortCode? = withContext(Dispatchers.IO) {
        val g = lock.withLock { main } ?: return@withContext null
        val code = g.code
        val reply = runCatching { post(code, JSONObject().put("short", true)) }.getOrNull() ?: return@withContext null
        ShortCode(reply.getString("short"), code, System.currentTimeMillis() + reply.getLong("secs") * 1000, g.phones.size)
    }

    /** Connects with a short number from the other phone. Returns null when it worked, else what went wrong. */
    suspend fun joinShort(number: String): String? {
        val reply = withContext(Dispatchers.IO) { runCatching { post(number, JSONObject()).getString("code") } }
        val code = reply.getOrNull() ?: return when ((reply.exceptionOrNull() as? HttpError)?.status) {
            404 -> "That number does not work. It may be old or already used. Get a new one."
            429 -> "Too many tries. Wait 10 minutes, or use the long code."
            else -> "Could not connect. Check your internet and try again."
        }
        return join(code).problem
    }

    /** [oneOnly]: accept only a shared match, so a whole-phone code can't send everything by mistake. */
    suspend fun join(code: String, oneOnly: Boolean = false): JoinResult {
        val known = lock.withLock { groups().firstOrNull { it.code == code } }
        val g = known ?: Group(code)
        if (known == null) {
            g.oneOnly = oneOnly || lock.withLock { main != null } // one main group per phone
            connect(g)?.let { return JoinResult(it) }
        }
        return JoinResult(null, g.only?.let { matchIdFor(it) })
    }

    /** Gives one match its own code, so another person can score it and see nothing else. */
    suspend fun share(key: String): String? {
        if (lock.withLock { shares.any { it.only == key } }) return null
        return connect(Group(randomText(12)).apply { only = key; host = true; make = true })
    }

    /** Link that makes whoever opens it first the scorer. It works only while this phone is the scorer. */
    fun giveUrl(code: String) = "${SyncCodec.shareUrl(code)}/${marks.me}"

    /** Opened with [giveUrl]: score here now, unless somebody else became the scorer since. */
    suspend fun accept(code: String, giver: String) {
        syncAll()
        val key = lock.withLock { groups().firstOrNull { it.code == code }?.only } ?: return
        val owner = lock.withLock { if (isLocked(key)) marks.own[key] else null } ?: return
        if (owner.substringBefore('~') == giver) {
            takeOver(key)
            _messages.tryEmit("You are scoring now")
        } else {
            _messages.tryEmit("${owner.substringAfter('~', "").ifEmpty { "Another phone" }} is scoring now. Tap Ask to score.")
        }
    }

    suspend fun stopSharing(key: String): String? {
        val g = lock.withLock { shares.firstOrNull { it.only == key && it.host } } ?: return null
        val sent = withContext(Dispatchers.IO) { runCatching { post(g.code, JSONObject().put("drop", true)) }.isSuccess }
        if (!sent) return "Could not stop sharing. Check your internet and try again."
        lock.withLock {
            shares.remove(g)
            g.closed = true
            marks.own[key] = marks.tag // the other person may have been scoring
            tidy()
        }
        publish()
        wake.trySend(Unit)
        return null
    }

    private suspend fun connect(g: Group): String? = withContext(Dispatchers.Default) {
        running.withLock {
            attempt(g)
            lock.withLock {
                if (g.error.isEmpty() && !g.gone) {
                    if (g.only != null) shares.add(g) else main = g
                    save()
                } else {
                    tidy()
                }
            }
        }
        publish()
        wake.trySend(Unit)
        when {
            g.gone || g.error == "gone" -> "That code does not work. It may have been stopped, or be a backup code."
            g.error == "all" ->
                if (lock.withLock { main != null }) "This phone is already connected. Disconnect it first."
                else "That code connects whole phones. Enter it in Settings, Connect phones and computers."
            g.error.isNotEmpty() -> "Could not connect. Check your internet and try again."
            else -> null
        }
    }

    /** Stops syncing the whole phone. Single shared matches stay shared. */
    suspend fun disconnect() {
        lock.withLock {
            marks.live.keys.removeAll { isLocked(it) } // the scorer keeps the live link
            main?.let { leave(it.code) }
            main?.closed = true
            main = null
            tidy()
        }
        publish()
    }

    /** Before this phone's data is cleared or replaced. */
    private suspend fun leaveAll(keepSharing: Boolean) {
        lock.withLock {
            marks.live.keys.removeAll { isLocked(it) }
            // With no other phone, nobody could hide them later
            marks.live.filterValues { it.endsWith(":1") }.keys.toList().forEach { if (main == null) hideNow(it) else ended.add(it) }
            marks.live.clear()
            marks.done.clear()
            if (!keepSharing) marks.all = false
            groups().forEach { g ->
                g.closed = true
                if (g === main) leave(g.code)
                if (g.host) background.launch { runCatching { post(g.code, JSONObject().put("drop", true)) } }
            }
            main = null
            shares.clear()
            wish = null
            tidy()
        }
        publish()
    }

    /** Takes this phone off the list the other phones see. */
    private fun leave(code: String) {
        val body = JSONObject().put("leave", true).put("phone", phone())
        background.launch { runCatching { post(code, body) } }
    }

    /** The group moves to a new code. The other phones follow by themselves; the removed one cannot. Returns null when it worked. */
    suspend fun removePhone(id: String): String? = withContext(Dispatchers.IO) {
        val worked = running.withLock {
            val g = lock.withLock { main } ?: return@withLock false
            val code = runCatching { post(g.code, JSONObject().put("remove", id)).getString("moved") }.getOrNull() ?: return@withLock false
            lock.withLock {
                g.code = code
                g.phones = g.phones.filter { it.id != id }
                marks.own.keys.toList().forEach { if (marks.own.getValue(it).substringBefore('~') == id) marks.own[it] = marks.tag }
                save()
            }
            true
        }
        publish()
        wake.trySend(Unit)
        if (worked) null else "Could not remove it. Check your internet and try again."
    }

    suspend fun setName(name: String) {
        lock.withLock {
            marks.name = name.replace("~", "").trim().take(24)
            marks.own.keys.toList().forEach { if (isMe(marks.own.getValue(it))) marks.own[it] = marks.tag }
            save()
        }
        publish()
        wake.trySend(Unit)
    }

    /** Asks the scorer's phone. The answer shows in [ui]. */
    suspend fun askToScore(key: String) {
        lock.withLock {
            wish = ScoreWish(key, System.currentTimeMillis())
            groupsOf(key).forEach { it.say = JSONObject().put("k", key).put("o", marks.tag) }
        }
        publish()
        wake.trySend(Unit)
    }

    suspend fun cancelAsk() {
        lock.withLock { wish = null }
        publish()
    }

    suspend fun answer(request: ScoreRequest, allow: Boolean) {
        lock.withLock {
            answered.add(request.key + request.time)
            if (allow) {
                marks.own[request.key] = request.owner
                save()
            } else {
                groups().filter { g -> g.asks.any { it.key == request.key && it.time == request.time } }
                    .forEach { it.say = JSONObject().put("k", request.key).put("o", request.owner).put("no", 1) }
            }
        }
        publish()
        wake.trySend(Unit)
    }

    /**
     * A match saved for later on another phone: nobody is scoring it yet, so there is nobody to ask.
     * Syncs first, in case the other phone has just started it.
     */
    suspend fun startHere(key: String) {
        syncAll()
        val match = db.matchDao().getAllMatchesOnce().firstOrNull { SyncCodec.matchKey(it) == key } ?: return
        if (match.status == "SCHEDULED") takeOver(key)
        else if (lock.withLock { isLocked(key) }) _messages.tryEmit("Another phone has just started this match")
    }

    /** From now on this phone scores the match and the others only show it. */
    suspend fun takeOver(key: String) {
        lock.withLock {
            wish = null
            marks.own[key] = marks.tag
            save()
        }
        publish()
        wake.trySend(Unit)
    }

    /** Both phones changed this match: keep this phone's version, or the other one. */
    suspend fun choose(key: String, thisPhone: Boolean) {
        lock.withLock {
            val g = groups().firstOrNull { key in it.conflicts } ?: return
            val other = g.conflicts.getValue(key)
            if (thisPhone) {
                marks.own[key] = marks.tag
                g.entries[key] = Entry(other.rev, "", other.owner, other.live)
            } else {
                db.withTransaction { write(key, readLocal(g)[key], other.data) }
                marks.own[key] = other.owner
                setLink(key, other.live)
                g.entries[key] = Entry(other.rev, SyncCodec.hash(other.data), other.owner, other.live)
            }
            g.conflicts.remove(key)
            save()
        }
        publish()
        wake.trySend(Unit)
    }

    // ---- Live links: each match has its own, and it travels with the match ----

    /** [channel]: the "ID:key" to use when the match has none yet. */
    suspend fun setLive(key: String, on: Boolean, channel: String? = null) {
        lock.withLock {
            val now = marks.live[key]?.substringBeforeLast(':') ?: channel ?: newChannel()
            marks.live[key] = "$now:${if (on) 1 else 0}"
            marks.done.remove(key)
            if (on) {
                marks.hide.remove(now.substringBefore(':'))
                ended.remove(key)
            } else {
                ended.add(key)
            }
            save()
        }
        publish()
        wake.trySend(Unit)
    }

    private fun newChannel() = "${randomText(8).uppercase()}:${randomText(32)}"

    /** True when the live was stopped, not just moved to another phone. */
    suspend fun isLiveStopped(key: String) = lock.withLock { marks.live[key]?.endsWith(":0") == true }

    /** True once after the live was stopped in a way that keeps the last score for viewers. */
    suspend fun takeEnded(key: String) = lock.withLock { ended.remove(key) }

    suspend fun matchIds(): Map<String, Long> = db.matchDao().getAllMatchesOnce().associate { SyncCodec.matchKey(it) to it.id }
    suspend fun matchIdFor(key: String): Long? = matchIds()[key]

    // ---- The page where others watch all matches (same rules as in the web app) ----

    /** [hideAll]: when turning it off, also hide what is on the page now. */
    suspend fun setShareAll(on: Boolean, hideAll: Boolean = false) {
        lock.withLock {
            marks.all = on
            if (hideAll) marks.live.filterValues { it.endsWith(":1") }.keys.toList().forEach { hideNow(it) }
            save()
        }
        autoShare()
        publish()
        wake.trySend(Unit)
    }

    /** Viewers can't open this match any more. */
    suspend fun hide(key: String, tell: Boolean = false) {
        lock.withLock {
            hideNow(key)
            save()
        }
        publish()
        wake.trySend(Unit)
        if (tell) _messages.tryEmit("Hidden. Viewers can not open it any more.")
    }

    private fun hideNow(key: String) {
        val link = marks.live[key]?.substringBeforeLast(':') ?: return
        marks.live[key] = "$link:0"
        marks.done.remove(key)
        ended.remove(key)
        marks.hide[link.substringBefore(':')] = link.substringAfter(':')
    }

    suspend fun watchList(): List<WatchMatch> {
        val matches = db.matchDao().getAllMatchesOnce().sortedByDescending { it.createdAt }
        return lock.withLock {
            matches.map {
                val key = SyncCodec.matchKey(it)
                WatchMatch(key, "${it.teamAName} vs ${it.teamBName}", it.createdAt, it.status, marks.live[key]?.endsWith(":1") == true)
            }.distinctBy { it.key }
        }
    }

    /** A match that never had a link gets one. One that was hidden or stopped keeps its ":0". */
    private suspend fun autoShare() {
        if (!lock.withLock { marks.all }) return
        val keys = db.matchDao().getAllMatchesOnce().map { SyncCodec.matchKey(it) }
        val added = lock.withLock {
            val synced = main.let { it != null && it.error.isEmpty() && it.syncedAt > 0L }
            val new = keys.filter { key ->
                key !in marks.live && SyncCodec.fits(key) &&
                    groupsOf(key).none { it.only != null && !it.host } && // somebody else's match
                    (synced || !isLocked(key)) // the other phone may have made its link already
            }
            new.forEach { marks.live[it] = newChannel() + ":1" }
            if (new.isNotEmpty()) save()
            new.isNotEmpty()
        }
        if (!added) return
        publish()
        wake.trySend(Unit)
    }

    suspend fun isSent(key: String, stamp: String) = lock.withLock { marks.done[key] == stamp }

    suspend fun markSent(key: String, stamp: String) = lock.withLock {
        if (marks.live[key]?.endsWith(":1") == true) { // not hidden meanwhile
            marks.done[key] = stamp
            save()
        }
    }

    suspend fun markHidden(id: String) = lock.withLock {
        marks.hide.remove(id)
        save()
        _pageWork.value = workToDo()
    }

    suspend fun markListed(key: String) = lock.withLock {
        marks.done[key] = "listed ${livePage()}"
        save()
        _pageWork.value = workToDo()
    }

    private fun workToDo(): PageWork {
        val listed = "listed ${livePage()}"
        val others = marks.live.filter { (key, link) -> link.endsWith(":1") && isLocked(key) && marks.done[key] != listed }
        return PageWork(marks.hide.toMap(), others.mapValues { it.value.substringBeforeLast(':') })
    }

    private fun setLink(key: String, link: String) {
        if (link.isEmpty()) marks.live.remove(key) else marks.live[key] = link
    }

    private fun linksToSend() = marks.live.filter { (key, link) -> link.endsWith(":1") && !isLocked(key) }.mapValues { it.value.substringBeforeLast(':') }

    // ---- Groups ----

    private fun groups() = listOfNotNull(main) + shares
    private fun groupsOf(key: String) = groups().filter { it.only == key || key in it.entries || key in it.conflicts }
    private fun isMe(owner: String) = owner.substringBefore('~') == marks.me
    private fun isLocked(key: String) = marks.own[key].let { !it.isNullOrEmpty() && !isMe(it) } && groupsOf(key).isNotEmpty()

    /** Matches that are in no group any more belong to this phone again. */
    private fun tidy() {
        marks.own.keys.retainAll { groupsOf(it).isNotEmpty() }
        save()
    }

    private fun forget(g: Group, key: String) {
        g.entries.remove(key)
        marks.own.remove(key)
        marks.live.remove(key)
    }

    /** Runs while the app is on screen: after every change, and every few seconds to fetch news. */
    suspend fun runWhileVisible() = withContext(Dispatchers.Default) {
        coroutineScope {
            launch {
                combine(
                    db.matchDao().observeAllMatches(),
                    db.matchDao().observeDeletedMatches(),
                    db.matchDao().observeAllBalls(),
                    db.playerProfileDao().observeAllProfiles(),
                    db.savedTeamDao().observeAllTeams()
                ) { _, _, _, _, _ -> Unit }.combine(db.tournamentDao().observeAllTournaments()) { _, _ -> Unit }.collectLatest {
                    delay(400) // one tap can change several tables
                    wake.trySend(Unit)
                }
            }
            while (true) {
                syncAll()
                autoShare()
                val asking = ui.value.wish?.refused == false
                withTimeoutOrNull(if (asking) 2_000L else if (matchOpen) 4_000L else 6_000L) { wake.receive() }
            }
        }
    }

    // ---- Sync ----

    private suspend fun syncAll() = running.withLock {
        val list = lock.withLock { groups() }
        if (list.isEmpty()) return@withLock
        list.forEach { attempt(it) }
        lock.withLock {
            closeEnded()
            main?.let { g -> if (g.error == "gone") marks.live.keys.removeAll(g.entries.keys) } // removed from the group: the live links stay with the others
            wish?.let { w ->
                if (!isLocked(w.key)) {
                    wish = null
                    _messages.tryEmit("You are scoring now")
                } else if (groupsOf(w.key).any { g -> g.asks.any { it.key == w.key && it.refused && isMe(it.owner) } }) {
                    wish = w.copy(refused = true)
                }
            }
        }
        publish()
        if (list.size > 1 && list.any { it.news }) wake.trySend(Unit) // pass the news on to the other groups
    }

    private suspend fun attempt(g: Group) {
        g.news = false
        g.error = try {
            exchange(g)
            g.make = false
            g.syncedAt = System.currentTimeMillis()
            ""
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpError) {
            if (e.status == 404) "gone" else if (e.status == WHOLE_PHONE) "all" else "server"
        } catch (e: IOException) {
            "offline"
        } catch (e: Exception) {
            "server"
        }
    }

    /** Shared matches that were stopped or deleted, or ended a day ago, leave their group. This phone keeps its copy. */
    private suspend fun closeEnded() {
        if (shares.isEmpty()) return
        val matches = (db.matchDao().getAllMatchesOnce() + db.matchDao().getDeletedMatchesOnce()).associateBy { SyncCodec.matchKey(it) }
        val dayAgo = System.currentTimeMillis() - 86_400_000L
        val ended = shares.filter { g ->
            val m = matches[g.only]
            g.gone || g.error == "gone" || (m != null && m.status == "COMPLETED" && m.updatedAt < dayAgo)
        }
        if (ended.isEmpty()) return
        shares.removeAll(ended)
        ended.forEach { g ->
            g.closed = true
            val key = g.only
            if (key == null || g.host) return@forEach
            if (groupsOf(key).isEmpty()) marks.live.remove(key) // the live link stays with the owner
            val m = matches[key]
            if (m != null && !m.isDeleted && m.updatedAt >= dayAgo) {
                _messages.tryEmit("${m.teamAName} vs ${m.teamBName} is not shared any more. This phone keeps its own copy.")
            }
        }
        tidy()
    }

    private suspend fun exchange(g: Group) {
        var more = false
        for (turn in 0 until 200) {
            val changes = JSONArray()
            val sent = HashMap<String, Entry>()
            val (since, say) = lock.withLock {
                if (g.closed) return
                val only = g.only
                val now = readLocal(g)
                if (only == null && now.isEmpty() && g.entries.isNotEmpty()) {
                    // This phone's data was wiped: fetch everything again instead of deleting it on the other phones
                    g.entries.clear()
                    g.conflicts.clear()
                    g.since = 0L
                }
                // A new phone listens before it speaks
                if (g.since > 0L || turn > 0) {
                    // Someone scoring for another person deleted their copy: leave, without deleting it for the owner
                    if (only != null && !g.host && now[only]?.data?.optBoolean("isDeleted") != false) {
                        g.gone = true
                        return
                    }
                    collectChanges(g, now, changes, sent)
                }
                g.since to g.say
            }
            if (turn > 0 && changes.length() == 0 && !more && say == null) return

            val request = JSONObject().put("since", since).put("changes", changes).put("create", g.make).put("v", 2).put("phone", phone())
            if (g.only == null) request.put("board", marks.board)
            if (g.make) g.only?.let { request.put("only", it) }
            if (say != null) request.put("ask", say)
            val reply = withContext(Dispatchers.IO) { post(g.code, request) }
            val moved = reply.optString("moved")
            if (moved.isNotEmpty()) { // a phone was removed, so the others got a new code
                lock.withLock {
                    g.code = moved
                    save()
                }
                more = true
                continue
            }
            val scope = reply.optString("only")
            if (g.oneOnly && scope.isEmpty()) throw HttpError(WHOLE_PHONE)

            lock.withLock {
                if (g.closed) return
                if (g.say === say) g.say = null
                if (scope.isNotEmpty()) g.only = scope // the code of one shared match: never send anything else
                reply.optString("board").takeIf { it.isNotEmpty() }?.let { marks.board = it }
                reply.optJSONArray("phones")?.let { list ->
                    g.phones = (0 until list.length()).map { list.getJSONObject(it) }
                        .map { ConnectedPhone(it.optString("id"), it.optString("name"), it.optLong("at"), it.optString("id") == marks.me) }
                        .sortedWith(compareByDescending<ConnectedPhone> { it.isThis }.thenByDescending { it.seen })
                }
                val asks = reply.optJSONArray("asks") ?: JSONArray()
                g.asks = (0 until asks.length()).map { asks.getJSONObject(it) }
                    .map { Ask(it.optString("k"), it.optString("o"), it.optLong("t"), it.optInt("no") == 1) }
                receive(g, reply, sent)
            }
            more = reply.optBoolean("more")
            if (g.gone) return
        }
    }

    private fun collectChanges(g: Group, now: Map<String, Local>, changes: JSONArray, sent: MutableMap<String, Entry>) {
        var size = 0
        fun add(key: String, base: Long, data: JSONObject?, hash: String) {
            val length = data?.toString()?.length ?: 100
            if (changes.length() > 0 && (size + length > 400_000 || changes.length() >= 300)) return // next turn
            size += length
            val isMatch = key.startsWith("m:")
            val owner = if (isMatch) marks.own.getOrPut(key) { marks.tag } else ""
            val live = if (isMatch) marks.live[key].orEmpty() else ""
            changes.put(
                JSONObject().put("k", key).put("base", base)
                    .put("v", JSONObject().put("o", owner).put("l", live).put("d", data ?: JSONObject.NULL))
            )
            sent[key] = Entry(base, hash, owner, live)
        }
        now.forEach { (key, local) ->
            if (key in g.conflicts) return@forEach
            val e = g.entries[key]
            val changed = e == null || e.hash != local.hash ||
                (key.startsWith("m:") && (e.owner != marks.own.getOrPut(key) { marks.tag } || e.live != marks.live[key].orEmpty()))
            if (changed) add(key, e?.rev ?: 0L, local.data, local.hash)
        }
        g.entries.forEach { (key, e) -> if (key !in now) add(key, e.rev, null, "") }
    }

    private suspend fun receive(g: Group, reply: JSONObject, sent: Map<String, Entry>) {
        val entries = HashMap(g.entries)
        val conflicts = LinkedHashMap(g.conflicts)
        val own = HashMap(marks.own)
        val live = HashMap(marks.live)
        try {
            reply.optJSONObject("ok")?.let { ok ->
                ok.keys().forEach { key ->
                    val s = sent[key] ?: return@forEach
                    if (s.hash.isEmpty()) forget(g, key) else g.entries[key] = Entry(ok.getLong(key), s.hash, s.owner, s.live)
                }
            }
            val docs = reply.optJSONArray("docs") ?: JSONArray()
            if (docs.length() > 0) {
                db.withTransaction {
                    val now = readLocal(g).toMutableMap()
                    for (i in 0 until docs.length()) receiveOne(g, now, docs.getJSONObject(i))
                }
                g.news = true
            }
        } catch (e: Exception) { // nothing was written, so forget what was noted
            g.entries.clear()
            g.entries.putAll(entries)
            g.conflicts.clear()
            g.conflicts.putAll(conflicts)
            marks.own.clear()
            marks.own.putAll(own)
            marks.live.clear()
            marks.live.putAll(live)
            throw e
        }
        g.since = reply.getLong("rev")
        save()
    }

    private suspend fun receiveOne(g: Group, now: MutableMap<String, Local>, doc: JSONObject) {
        val key = doc.getString("k")
        val rev = doc.getLong("rev")
        val value = doc.getJSONObject("v")
        val owner = value.optString("o")
        val live = value.optString("l")
        val entry = g.entries[key]
        val mine = now[key]
        val only = g.only
        if ((only != null && key != only) || (entry != null && rev <= entry.rev)) return
        if (key[0] !in "mptcf") return // from a newer version
        val raw = value.optJSONObject("d")
        // The owner removed a shared match: stop here and keep this phone's copy
        if (only != null && !g.host && (raw == null || raw.optBoolean("isDeleted"))) {
            g.gone = true
            return
        }
        val data = raw?.let { SyncCodec.clean(key, it, alone = only != null) }
        val hash = data?.let { SyncCodec.hash(it) } ?: ""

        fun note(h: String) {
            g.entries[key] = Entry(rev, h, owner, live)
        }
        suspend fun store(record: JSONObject?) {
            val id = write(key, mine, record)
            if (record == null) now.remove(key) else now[key] = Local(id, record, SyncCodec.hash(record))
        }

        g.conflicts.remove(key)
        if (data != null && key.startsWith("m:")) {
            // A take-over or Make Live tapped here since the last sync stays; everything else comes from the other phone
            val scoring = !isLocked(key)
            if (entry == null || marks.own.getOrPut(key) { marks.tag } == entry.owner) marks.own[key] = owner
            if (entry == null || marks.live[key].orEmpty() == entry.live) {
                val wasOn = marks.live[key]?.endsWith(":1") == true
                setLink(key, live)
                // Another phone hid it while this one was sending the score
                if (wasOn && scoring && live.endsWith(":0") && !isLocked(key)) hideNow(key)
            }
        }
        when {
            mine == null -> if (data == null) {
                forget(g, key)
            } else {
                store(data)
                note(hash)
            }
            data != null && hash == mine.hash -> note(hash)
            // Nothing new on this phone, or a player, tournament or photo (the other phone's details win)
            (entry != null && entry.hash == mine.hash) || (data != null && key[0] in "pcf") -> {
                store(data)
                if (data == null) forget(g, key) else note(hash)
            }
            // Deleted there, changed here: keep it
            data == null -> {
                if (key.startsWith("m:")) marks.own[key] = marks.tag
                note("")
            }
            // Both changed the squad: keep everyone
            key.startsWith("t:") -> {
                val theirs = data.getString("playersSerialized")
                val extra = RosterSerializer.added(theirs, mine.data.getString("playersSerialized"))
                val merged = SyncCodec.team(data).let {
                    it.copy(
                        captainName = it.captainName.ifEmpty { mine.data.getString("captainName") },
                        playersSerialized = RosterSerializer.serialize(RosterSerializer.deserialize(theirs) + extra)
                    )
                }
                store(SyncCodec.team(merged))
                note(hash)
            }
            // Both scored this match: the user picks
            else -> g.conflicts[key] = Other(rev, owner, live, data)
        }
    }

    // ---- This phone's data ----

    /** Everything, or just one match when the group is for that match. */
    private suspend fun readLocal(g: Group): Map<String, Local> {
        val only = g.only
        val out = LinkedHashMap<String, Local>()
        fun add(key: String, id: Long, data: JSONObject) {
            if (key !in out && SyncCodec.fits(key)) out[key] = Local(id, data, SyncCodec.hash(data))
        }
        val cups = HashMap<Long, String>()
        if (only == null) {
            val profiles = db.playerProfileDao().getAllProfilesOnce().sortedBy { it.id }
            profiles.forEach { add(SyncCodec.playerKey(it), it.id, SyncCodec.player(it)) }
            // A photo can arrive before its player, so names the group already has count too
            (profiles.map { it.name.trim().lowercase() } + g.entries.keys.filter { it.startsWith("f:") }.map { it.drop(2) }).distinct().forEach { name ->
                readPhoto(name)?.let { add("f:$name", 0L, SyncCodec.photo(name, it)) }
            }
            db.tournamentDao().getAllTournamentsOnce().sortedBy { it.id }.forEach {
                cups[it.id] = SyncCodec.cupKey(it)
                add(SyncCodec.cupKey(it), it.id, SyncCodec.tournament(it))
            }
            db.savedTeamDao().getAllTeamsOnce().sortedBy { it.id }.forEach { add(SyncCodec.teamKey(it), it.id, SyncCodec.team(it)) }
        }
        val matches = (db.matchDao().getAllMatchesOnce() + db.matchDao().getDeletedMatchesOnce())
            .filter { only == null || SyncCodec.matchKey(it) == only }
            .sortedBy { it.id }
        val balls = if (only == null) db.matchDao().getAllBallsOnce().groupBy { it.matchId }
        else matches.associate { it.id to db.matchDao().getBallsForMatch(it.id) }
        matches.forEach { add(SyncCodec.matchKey(it), it.id, SyncCodec.match(it, balls[it.id].orEmpty(), it.tournamentId?.let { t -> cups[t] })) }
        return out
    }

    private fun readPhoto(name: String): String? {
        val file: File = PhotoStore.playerFile(app, name)
        if (!file.exists()) return null
        val time = file.lastModified()
        photos[file.path]?.let { if (it.first == time) return it.second }
        return runCatching { Base64.encodeToString(file.readBytes(), Base64.NO_WRAP) }.getOrNull()
            ?.takeIf { SyncCodec.isPhoto(it) }?.also { photos[file.path] = time to it }
    }

    private suspend fun cupId(key: String) = db.tournamentDao().getAllTournamentsOnce().firstOrNull { SyncCodec.cupKey(it) == key }?.id

    /** Stores a record exactly as it is; null deletes it. Returns its id on this phone. */
    private suspend fun write(key: String, old: Local?, data: JSONObject?): Long {
        val id = old?.id ?: 0L
        when (key[0]) {
            'p' -> {
                val dao = db.playerProfileDao()
                if (data == null) dao.deleteProfileById(id)
                else if (id == 0L) return dao.insertProfile(SyncCodec.player(data))
                else dao.updateProfile(SyncCodec.player(data).copy(id = id))
            }
            't' -> {
                val dao = db.savedTeamDao()
                if (data == null) dao.deleteTeamById(id)
                else if (id == 0L) return dao.insertTeam(SyncCodec.team(data))
                else dao.updateTeam(SyncCodec.team(data).copy(id = id))
            }
            'c' -> {
                val dao = db.tournamentDao()
                if (data == null) dao.deleteTournamentById(id)
                else return dao.insertTournament(SyncCodec.tournament(data).copy(id = if (id != 0L) id else cupId(key) ?: 0L))
            }
            'f' -> {
                val file = PhotoStore.playerFile(app, key.drop(2))
                val bytes = data?.optString("data").orEmpty().takeIf { it.isNotEmpty() }?.let { Base64.decode(it, Base64.NO_WRAP) }
                if (bytes == null) PhotoStore.delete(file) else PhotoStore.write(file, bytes)
            }
            else -> return writeMatch(id, data)
        }
        return id
    }

    private suspend fun writeMatch(oldId: Long, data: JSONObject?): Long {
        val dao = db.matchDao()
        if (data == null) {
            dao.deleteMatchById(oldId)
            return oldId
        }
        val match = SyncCodec.match(data)
        val cup = data.optString("tournament").ifEmpty { null }?.let { key ->
            // Its details may still be on the way
            cupId(key) ?: db.tournamentDao().insertTournament(
                TournamentEntity(name = key.split(":", limit = 3)[2], createdAt = key.split(":")[1].toLongOrNull() ?: 0L)
            )
        }
        val id = if (oldId == 0L) {
            dao.insertMatch(match.copy(tournamentId = cup))
        } else {
            dao.updateMatch(match.copy(id = oldId, tournamentId = cup ?: dao.getMatchById(oldId)?.tournamentId))
            oldId
        }
        // Only the balls that differ are replaced
        val before = dao.getBallsForMatch(id)
        val after = SyncCodec.balls(data, id)
        val same = before.zip(after).takeWhile { (a, b) -> a.copy(id = 0L) == b }.size
        before.drop(same).forEach { dao.deleteBallById(it.id) }
        after.drop(same).forEach { dao.insertBall(it) }
        return id
    }

    // ---- What the screens show ----

    private suspend fun publish() = lock.withLock {
        val conflict = groups().firstOrNull { it.conflicts.isNotEmpty() }?.let { describe(it, it.conflicts.keys.first()) }
        _ui.value = uiOf(conflict, firstRequest())
        _liveLinks.value = linksToSend()
        _pageWork.value = workToDo()
    }

    private suspend fun firstRequest(): ScoreRequest? {
        val asks = groups().flatMap { it.asks }
            .filter { !it.refused && !isMe(it.owner) && !isLocked(it.key) && it.key + it.time !in answered }
        if (asks.isEmpty()) return null
        val matches = db.matchDao().getAllMatchesOnce().associateBy { SyncCodec.matchKey(it) }
        return asks.firstNotNullOfOrNull { a ->
            matches[a.key]?.let { ScoreRequest(a.key, "${it.teamAName} vs ${it.teamBName}", a.owner.substringAfter('~', ""), a.owner, a.time) }
        }
    }

    private fun uiOf(conflict: SyncConflict?, request: ScoreRequest?) = PhoneSyncUi(
        code = main?.code,
        error = main?.error.orEmpty(),
        syncedAt = main?.syncedAt ?: 0L,
        name = marks.name,
        phones = main?.phones.orEmpty(),
        livePage = livePage(),
        shareAll = marks.all,
        scoredElsewhere = marks.own.filterKeys { isLocked(it) }.mapValues { it.value.substringAfter('~', "") },
        offline = marks.own.keys.filter { key -> groupsOf(key).let { g -> g.isNotEmpty() && g.all { it.error.isNotEmpty() } } }.toSet(),
        shared = shares.mapNotNull { g -> g.only?.let { it to SharedMatch(g.code, g.host) } }.toMap(),
        wish = wish,
        request = request,
        conflict = conflict
    )

    private suspend fun describe(g: Group, key: String): SyncConflict? {
        val other = g.conflicts[key]?.data ?: return null
        val mine = readLocal(g)[key]?.data ?: return null
        fun line(o: JSONObject): String {
            val inn = CricketEngine.computeMatchSnapshot(SyncCodec.match(o), SyncCodec.balls(o, 0L)).activeInnings
            return "${inn.battingTeamName} ${inn.totalRuns}/${inn.wickets} (${inn.oversFormatted})"
        }
        return SyncConflict(key, "${other.optString("teamAName")} vs ${other.optString("teamBName")}", line(mine), line(other))
    }

    // ---- Saved state and network ----

    /** Secret that puts a match on this phone's page with all shared matches. */
    val board: String get() = marks.board

    /** The page id is made from the secret, so people who only watch cannot add matches to the page. */
    private fun livePage(): String {
        val hash = MessageDigest.getInstance("SHA-256").digest(marks.board.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
        return "${CloudLivePublisher.BASE_URL}/l/${hash.take(12)}"
    }

    private fun newMarks(me: String = randomText(10), pass: String = "", board: String = "") =
        Marks(me, pass.ifEmpty { randomText(16) }, board.ifEmpty { randomText(16) })

    private fun phone(): JSONObject = JSONObject().put("id", marks.me).put("pass", marks.pass)
        .put("name", if (marks.name.isEmpty()) Build.MODEL else "${marks.name} (${Build.MODEL})")

    private fun save() {
        val state = JSONObject()
            .put(
                "marks",
                JSONObject().put("me", marks.me).put("name", marks.name).put("pass", marks.pass).put("board", marks.board)
                    .put("own", JSONObject(marks.own.toMap())).put("live", JSONObject(marks.live.toMap()))
                    .put("all", marks.all).put("done", JSONObject(marks.done.toMap())).put("hide", JSONObject(marks.hide.toMap()))
            )
            .put("shares", JSONArray().also { list -> shares.forEach { list.put(toJson(it)) } })
        main?.let { state.put("main", toJson(it)) }
        prefs.edit().putString("state", state.toString()).apply()
    }

    private fun toJson(g: Group): JSONObject {
        val entries = JSONObject()
        g.entries.forEach { (key, e) -> entries.put(key, JSONObject().put("rev", e.rev).put("h", e.hash).put("o", e.owner).put("l", e.live)) }
        val conflicts = JSONObject()
        g.conflicts.forEach { (key, c) -> conflicts.put(key, JSONObject().put("rev", c.rev).put("o", c.owner).put("l", c.live).put("d", c.data)) }
        return JSONObject().put("code", g.code).put("only", g.only.orEmpty()).put("host", g.host)
            .put("v", 2).put("since", g.since).put("e", entries).put("c", conflicts)
    }

    private fun toGroup(o: JSONObject) = Group(o.getString("code")).apply {
        only = o.optString("only").ifEmpty { null }
        host = o.optBoolean("host")
        since = if (o.optInt("v") == 2) o.getLong("since") else 0L // the last version did not get tournaments and photos: read everything once more
        val e = o.getJSONObject("e")
        e.keys().forEach { key -> e.getJSONObject(key).let { entries[key] = Entry(it.getLong("rev"), it.getString("h"), it.getString("o"), it.optString("l")) } }
        val c = o.getJSONObject("c")
        c.keys().forEach { key -> c.getJSONObject(key).let { conflicts[key] = Other(it.getLong("rev"), it.getString("o"), it.optString("l"), it.getJSONObject("d")) } }
    }

    private fun load() {
        runCatching {
            val o = JSONObject(prefs.getString("state", null) ?: return)
            if (o.has("code")) { // saved before matches could be shared one by one
                val old = toGroup(o)
                marks = newMarks(o.getString("me"))
                old.entries.forEach { (key, e) -> if (key.startsWith("m:")) marks.own[key] = e.owner }
                main = old
                return
            }
            val m = o.getJSONObject("marks")
            val saved = newMarks(m.getString("me"), m.optString("pass"), m.optString("board"))
            saved.name = m.optString("name")
            m.getJSONObject("own").let { own -> own.keys().forEach { saved.own[it] = own.getString(it) } }
            m.getJSONObject("live").let { live -> live.keys().forEach { saved.live[it] = live.getString(it) } }
            saved.all = m.optBoolean("all")
            m.optJSONObject("done")?.let { done -> done.keys().forEach { saved.done[it] = done.getString(it) } }
            m.optJSONObject("hide")?.let { hide -> hide.keys().forEach { saved.hide[it] = hide.getString(it) } }
            val list = o.getJSONArray("shares")
            val groups = (0 until list.length()).map { toGroup(list.getJSONObject(it)) }
            main = o.optJSONObject("main")?.let { toGroup(it) }
            marks = saved
            shares.addAll(groups)
        }
    }

    private fun post(code: String, body: JSONObject): JSONObject {
        val conn = URL("${CloudLivePublisher.BASE_URL}/api/sync/$code").openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 15_000
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode != 200) throw HttpError(conn.responseCode)
            return JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        } finally {
            conn.disconnect()
        }
    }

    private fun randomText(length: Int): String {
        val alphabet = "abcdefghjkmnpqrstuvwxyz23456789" // no 0/o/1/l/i: easy to read aloud
        val random = SecureRandom()
        return (1..length).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
    }

    companion object {
        private const val WHOLE_PHONE = -1

        @Volatile
        private var instance: PhoneSync? = null

        fun get(context: Context): PhoneSync =
            instance ?: synchronized(this) { instance ?: PhoneSync(context.applicationContext).also { instance = it } }

        /** Before this phone's data is cleared or replaced, so the other phones keep theirs. */
        suspend fun disconnectCurrent(keepSharing: Boolean) {
            instance?.leaveAll(keepSharing)
        }
    }
}
