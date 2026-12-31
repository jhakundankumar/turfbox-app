package com.example.data.sync

import android.content.Context
import androidx.room.withTransaction
import com.example.data.engine.CricketEngine
import com.example.data.live.CloudLivePublisher
import com.example.data.local.AppDatabase
import com.example.data.local.BallEntity
import com.example.data.local.MatchEntity
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.RosterSerializer
import com.example.data.local.SavedTeamEntity
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
    fun fits(key: String) = key.length <= MAX_KEY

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

    fun match(m: MatchEntity, balls: List<BallEntity>): JSONObject {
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
    fun clean(key: String, o: JSONObject): JSONObject = when (key[0]) {
        'p' -> player(player(o))
        't' -> team(team(o))
        else -> match(match(o), balls(o, 0L))
    }

    /** Equal for equal records. The time of the last change does not count. */
    fun hash(o: JSONObject): String {
        val copy = JSONObject()
        o.keys().forEach { if (it != "updatedAt") copy.put(it, o.get(it)) }
        return MessageDigest.getInstance("MD5").digest(copy.toString().toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }
}

data class SyncConflict(val key: String, val title: String, val thisPhone: String, val otherPhone: String)

data class PhoneSyncUi(
    val code: String? = null,
    /** "", "offline", "server", or "gone" when the code no longer exists */
    val error: String = "",
    val syncedAt: Long = 0L,
    /** Matches another phone is scoring */
    val scoredElsewhere: Set<String> = emptySet(),
    val conflict: SyncConflict? = null
) {
    fun isScoredElsewhere(match: MatchEntity) =
        scoredElsewhere.isNotEmpty() && match.tournamentId == null && SyncCodec.matchKey(match) in scoredElsewhere
}

/**
 * Keeps matches, teams and players the same on every phone that has the code. Tournaments and photos stay on this phone.
 * There is no change log: each record is compared with what was last synced, so nothing can be forgotten.
 * The web app has the same rules in app/sync.js; change both together.
 */
class PhoneSync private constructor(context: Context) {

    private class Entry(val rev: Long, val hash: String, val owner: String)
    private class Other(val rev: Long, val owner: String, val data: JSONObject)
    private class Local(val id: Long, val data: JSONObject, val hash: String)
    private class HttpError(val status: Int) : IOException("HTTP $status")

    private class Group(val code: String, val me: String) {
        var since = 0L
        val entries = HashMap<String, Entry>()
        val conflicts = LinkedHashMap<String, Other>()
    }

    private val db = AppDatabase.getInstance(context)
    private val prefs = context.getSharedPreferences("turfbox_sync", Context.MODE_PRIVATE)
    private val running = Mutex() // one sync at a time
    private val lock = Mutex() // guards group, never held during network calls
    private val wake = Channel<Unit>(Channel.CONFLATED)
    private var group: Group? = load()
    private var error = ""
    private var syncedAt = 0L

    /** True while a match is open: check more often, so a take-over on the other phone shows at once. */
    @Volatile
    var matchOpen = false

    private val _ui = MutableStateFlow(uiOf(group, null))
    val ui: StateFlow<PhoneSyncUi> = _ui.asStateFlow()

    // ---- Called by the screens ----

    /** Makes a new code. Returns null when it worked, else what went wrong. */
    suspend fun create(): String? = connect(randomText(12), create = true)

    suspend fun join(code: String): String? = connect(code, create = false)

    private suspend fun connect(code: String, create: Boolean): String? = withContext(Dispatchers.Default) {
        lock.withLock { group = Group(code, randomText(10)) }
        sync(create)
        val problem = error
        if (problem.isEmpty()) {
            null
        } else {
            disconnect()
            if (problem == "gone") "No phone uses that code. A backup code does not work here."
            else "Could not connect. Check your internet and try again."
        }
    }

    suspend fun disconnect() {
        lock.withLock {
            group = null
            error = ""
            syncedAt = 0L
            prefs.edit().clear().commit()
        }
        publish()
    }

    /** From now on this phone scores the match and the others only show it. */
    suspend fun takeOver(match: MatchEntity) {
        lock.withLock {
            val g = group ?: return
            val key = SyncCodec.matchKey(match)
            val e = g.entries[key] ?: return
            g.entries[key] = Entry(e.rev, "", g.me)
            save(g)
        }
        publish()
        wake.trySend(Unit)
    }

    /** Both phones changed this match: keep this phone's version, or the other one. */
    suspend fun choose(key: String, thisPhone: Boolean) {
        lock.withLock {
            val g = group ?: return
            val other = g.conflicts[key] ?: return
            if (thisPhone) {
                g.entries[key] = Entry(other.rev, "", g.me)
            } else {
                db.withTransaction { write(key, readLocal()[key], other.data) }
                g.entries[key] = Entry(other.rev, SyncCodec.hash(other.data), other.owner)
            }
            g.conflicts.remove(key)
            save(g)
        }
        publish()
        wake.trySend(Unit)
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
                ) { _, _, _, _, _ -> Unit }.collectLatest {
                    delay(400) // one tap can change several tables
                    wake.trySend(Unit)
                }
            }
            while (true) {
                sync(create = false)
                withTimeoutOrNull(if (matchOpen) 4_000L else 20_000L) { wake.receive() }
            }
        }
    }

    // ---- Sync ----

    private suspend fun sync(create: Boolean) = running.withLock {
        val g = lock.withLock { group } ?: return@withLock
        val problem = try {
            exchange(g, create)
            ""
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpError) {
            if (e.status == 404) "gone" else "server"
        } catch (e: IOException) {
            "offline"
        } catch (e: Exception) {
            "server"
        }
        lock.withLock {
            if (group === g) {
                error = problem
                if (problem.isEmpty()) syncedAt = System.currentTimeMillis()
            }
        }
        publish()
    }

    private suspend fun exchange(g: Group, create: Boolean) {
        var more = false
        for (turn in 0 until 200) {
            val changes = JSONArray()
            val sent = HashMap<String, Entry>()
            val since = lock.withLock {
                if (group !== g) return
                val now = readLocal()
                if (now.isEmpty() && g.entries.isNotEmpty()) {
                    // This phone's data was wiped: fetch everything again instead of deleting it on the other phones
                    g.entries.clear()
                    g.conflicts.clear()
                    g.since = 0L
                }
                // A new phone listens before it speaks
                if (g.since > 0L || turn > 0) collectChanges(g, now, changes, sent)
                g.since
            }
            if (turn > 0 && changes.length() == 0 && !more) return

            val request = JSONObject().put("since", since).put("changes", changes).put("create", create)
            val reply = withContext(Dispatchers.IO) { post(g.code, request) }

            lock.withLock {
                if (group !== g) return
                try {
                    receive(g, reply, sent)
                } catch (e: Exception) {
                    if (group === g) group = load() ?: g // nothing was written, so forget what was noted
                    throw e
                }
            }
            more = reply.optBoolean("more")
        }
    }

    private fun collectChanges(g: Group, now: Map<String, Local>, changes: JSONArray, sent: MutableMap<String, Entry>) {
        var size = 0
        fun add(key: String, base: Long, owner: String, data: JSONObject?, hash: String) {
            val length = data?.toString()?.length ?: 100
            if (changes.length() > 0 && (size + length > 400_000 || changes.length() >= 300)) return // next turn
            size += length
            changes.put(
                JSONObject().put("k", key).put("base", base)
                    .put("v", JSONObject().put("o", owner).put("d", data ?: JSONObject.NULL))
            )
            sent[key] = Entry(base, hash, owner)
        }
        now.forEach { (key, local) ->
            val e = g.entries[key]
            if (key !in g.conflicts && (e == null || e.hash != local.hash)) {
                add(key, e?.rev ?: 0L, e?.owner ?: g.me, local.data, local.hash)
            }
        }
        g.entries.forEach { (key, e) -> if (key !in now) add(key, e.rev, g.me, null, "") }
    }

    private suspend fun receive(g: Group, reply: JSONObject, sent: Map<String, Entry>) {
        reply.optJSONObject("ok")?.let { ok ->
            ok.keys().forEach { key ->
                val s = sent[key] ?: return@forEach
                if (s.hash.isEmpty()) {
                    g.entries.remove(key)
                } else {
                    // Taken over while this was being sent? Then send that next
                    val owner = g.entries[key]?.owner ?: s.owner
                    g.entries[key] = Entry(ok.getLong(key), if (owner == s.owner) s.hash else "", owner)
                }
            }
        }
        val docs = reply.optJSONArray("docs") ?: JSONArray()
        if (docs.length() > 0) {
            db.withTransaction {
                val now = readLocal().toMutableMap()
                for (i in 0 until docs.length()) receiveOne(g, now, docs.getJSONObject(i))
            }
        }
        g.since = reply.getLong("rev")
        save(g)
    }

    private suspend fun receiveOne(g: Group, now: MutableMap<String, Local>, doc: JSONObject) {
        val key = doc.getString("k")
        val rev = doc.getLong("rev")
        val value = doc.getJSONObject("v")
        val owner = value.optString("o")
        val entry = g.entries[key]
        val mine = now[key]
        if (entry != null && rev <= entry.rev) return
        val data = value.optJSONObject("d")?.let { SyncCodec.clean(key, it) }
        val hash = data?.let { SyncCodec.hash(it) } ?: ""

        suspend fun store(record: JSONObject?) {
            val id = write(key, mine, record)
            if (record == null) now.remove(key) else now[key] = Local(id, record, SyncCodec.hash(record))
        }

        g.conflicts.remove(key)
        when {
            mine == null -> if (data == null) {
                g.entries.remove(key)
            } else {
                store(data)
                g.entries[key] = Entry(rev, hash, owner)
            }
            data != null && hash == mine.hash -> g.entries[key] = Entry(rev, hash, owner)
            // Nothing new on this phone, or a player (the other phone's details win)
            (entry != null && entry.hash == mine.hash) || (data != null && key.startsWith("p:")) -> {
                store(data)
                if (data == null) g.entries.remove(key) else g.entries[key] = Entry(rev, hash, owner)
            }
            // Deleted there, changed here: keep it
            data == null -> g.entries[key] = Entry(rev, "", g.me)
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
                g.entries[key] = Entry(rev, hash, owner)
            }
            // Both scored this match: the user picks
            else -> g.conflicts[key] = Other(rev, owner, data)
        }
    }

    // ---- This phone's data ----

    private suspend fun readLocal(): Map<String, Local> {
        val out = LinkedHashMap<String, Local>()
        fun add(key: String, id: Long, data: JSONObject) {
            if (key !in out && SyncCodec.fits(key)) out[key] = Local(id, data, SyncCodec.hash(data))
        }
        db.playerProfileDao().getAllProfilesOnce().sortedBy { it.id }.forEach { add(SyncCodec.playerKey(it), it.id, SyncCodec.player(it)) }
        db.savedTeamDao().getAllTeamsOnce().sortedBy { it.id }.forEach { add(SyncCodec.teamKey(it), it.id, SyncCodec.team(it)) }
        val balls = db.matchDao().getAllBallsOnce().groupBy { it.matchId }
        (db.matchDao().getAllMatchesOnce() + db.matchDao().getDeletedMatchesOnce())
            .filter { it.tournamentId == null }
            .sortedBy { it.id }
            .forEach { add(SyncCodec.matchKey(it), it.id, SyncCodec.match(it, balls[it.id].orEmpty())) }
        return out
    }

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
        val id = if (oldId == 0L) dao.insertMatch(match) else oldId.also { dao.updateMatch(match.copy(id = it)) }
        // Only the balls that differ are replaced
        val before = dao.getBallsForMatch(id)
        val after = SyncCodec.balls(data, id)
        val same = before.zip(after).takeWhile { (a, b) -> a.copy(id = 0L) == b }.size
        before.drop(same).forEach { dao.deleteBallById(it.id) }
        after.drop(same).forEach { dao.insertBall(it) }
        return id
    }

    // ---- What the screens show ----

    private suspend fun publish() {
        val g = lock.withLock { group }
        val key = g?.let { lock.withLock { it.conflicts.keys.firstOrNull() } }
        val conflict = if (g != null && key != null) describe(g, key) else null
        lock.withLock { _ui.value = uiOf(group, conflict.takeIf { group === g }) }
    }

    private fun uiOf(g: Group?, conflict: SyncConflict?) = PhoneSyncUi(
        code = g?.code,
        error = error,
        syncedAt = syncedAt,
        scoredElsewhere = g?.entries.orEmpty().filter { (key, e) -> key.startsWith("m:") && e.owner != g?.me }.keys.toSet(),
        conflict = conflict
    )

    private suspend fun describe(g: Group, key: String): SyncConflict? {
        val other = lock.withLock { g.conflicts[key] }?.data ?: return null
        val mine = readLocal()[key]?.data ?: return null
        fun line(o: JSONObject): String {
            val inn = CricketEngine.computeMatchSnapshot(SyncCodec.match(o), SyncCodec.balls(o, 0L)).activeInnings
            return "${inn.battingTeamName} ${inn.totalRuns}/${inn.wickets} (${inn.oversFormatted})"
        }
        return SyncConflict(key, "${other.optString("teamAName")} vs ${other.optString("teamBName")}", line(mine), line(other))
    }

    // ---- Saved state and network ----

    private fun save(g: Group) {
        val entries = JSONObject()
        g.entries.forEach { (key, e) -> entries.put(key, JSONObject().put("rev", e.rev).put("h", e.hash).put("o", e.owner)) }
        val conflicts = JSONObject()
        g.conflicts.forEach { (key, c) -> conflicts.put(key, JSONObject().put("rev", c.rev).put("o", c.owner).put("d", c.data)) }
        val state = JSONObject().put("code", g.code).put("me", g.me).put("since", g.since).put("e", entries).put("c", conflicts)
        prefs.edit().putString("state", state.toString()).apply()
    }

    private fun load(): Group? = runCatching {
        val o = JSONObject(prefs.getString("state", null) ?: return null)
        Group(o.getString("code"), o.getString("me")).apply {
            since = o.getLong("since")
            val e = o.getJSONObject("e")
            e.keys().forEach { key -> e.getJSONObject(key).let { entries[key] = Entry(it.getLong("rev"), it.getString("h"), it.getString("o")) } }
            val c = o.getJSONObject("c")
            c.keys().forEach { key -> c.getJSONObject(key).let { conflicts[key] = Other(it.getLong("rev"), it.getString("o"), it.getJSONObject("d")) } }
        }
    }.getOrNull()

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
        @Volatile
        private var instance: PhoneSync? = null

        fun get(context: Context): PhoneSync =
            instance ?: synchronized(this) { instance ?: PhoneSync(context.applicationContext).also { instance = it } }

        /** Before this phone's data is cleared or replaced, so the other phones keep theirs. */
        suspend fun disconnectCurrent() {
            instance?.disconnect()
        }
    }
}
