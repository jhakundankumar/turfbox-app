package com.example.data.live

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class FollowedInnings(val team: String, val runs: Int, val wickets: Int, val overs: String)

/** One match on another scorer's page. */
data class FollowedMatch(
    val id: String,
    val teamA: String,
    val teamB: String,
    val overs: Int,
    val over: Boolean,
    /** Not started yet */
    val soon: Boolean,
    /** No news for 2 minutes, or for 3 hours */
    val quiet: Boolean,
    val old: Boolean,
    val result: String,
    val startedAt: Long,
    val innings: List<FollowedInnings>
) {
    val title: String get() = "$teamA vs $teamB"

    /** [fresh]: the list was loaded just now. An old list cannot say that a match is still live. */
    fun state(fresh: Boolean): String = when {
        over -> "Result"
        soon -> "Coming up"
        old -> "Not finished"
        !fresh -> "Last score"
        quiet -> "Waiting for signal"
        else -> "Live"
    }
}

/** Another scorer's page with all matches. [more]: where the older ones start, 0 when there are none. */
data class Followed(
    val page: String,
    val name: String,
    val matches: List<FollowedMatch> = emptyList(),
    val at: Long = 0L,
    val failed: Boolean = false,
    val more: Int = 0,
    /** What "Show older matches" added; not saved */
    val older: List<FollowedMatch> = emptyList(),
    val olderMore: Int? = null
) {
    val fresh: Boolean get() = !failed && System.currentTimeMillis() - at < 60_000L
    val all: List<FollowedMatch> get() = (matches + older).distinctBy { it.id }
    val next: Int get() = olderMore ?: more
}

/** Same rules as in the web app (the end of app/engine.js); change both together. */
object FollowRules {
    /** The page in a link from "Let others watch", or null. */
    fun pageIn(text: String): String? =
        Regex("/l/([a-f0-9]{12})\\b", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)?.lowercase()

    /** Live first, then coming (next one first), then the rest (newest first). */
    val order: Comparator<FollowedMatch> = compareBy<FollowedMatch> { rank(it) }
        .thenBy { if (rank(it) == 1) it.startedAt else -it.startedAt }

    private fun rank(m: FollowedMatch) = if (m.over || (m.old && !m.soon)) 2 else if (m.soon) 1 else 0

    fun read(list: JSONArray?): List<FollowedMatch> = (0 until (list?.length() ?: 0)).mapNotNull { n ->
        val o = list?.optJSONObject(n) ?: return@mapNotNull null
        val id = o.optString("id")
        if (!Regex("[A-Za-z0-9-]{4,40}").matches(id)) return@mapNotNull null
        val innings = o.optJSONArray("innings") ?: JSONArray()
        FollowedMatch(
            id = id, teamA = o.optString("a"), teamB = o.optString("b"), overs = o.optInt("overs"),
            over = o.optBoolean("over"), soon = o.optBoolean("soon"), quiet = o.optBoolean("quiet"), old = o.optBoolean("old"),
            result = o.optString("result"), startedAt = o.optLong("on").takeIf { it > 0L } ?: o.optLong("at"),
            innings = (0 until innings.length()).mapNotNull { innings.optJSONObject(it) }
                .map { FollowedInnings(it.optString("team"), it.optInt("runs"), it.optInt("wickets"), it.optString("overs")) }
        )
    }

    fun write(list: List<FollowedMatch>): JSONArray = JSONArray().also { out ->
        list.forEach { m ->
            out.put(
                JSONObject().put("id", m.id).put("a", m.teamA).put("b", m.teamB).put("overs", m.overs).put("over", m.over)
                    .put("soon", m.soon).put("quiet", m.quiet).put("old", m.old).put("result", m.result).put("on", m.startedAt)
                    .put("innings", JSONArray().also { rows ->
                        m.innings.forEach { rows.put(JSONObject().put("team", it.team).put("runs", it.runs).put("wickets", it.wickets).put("overs", it.overs)) }
                    })
            )
        }
    }
}

/** Other scorers this phone follows. Their matches are only to watch, and never mix with this phone's own. */
class Follows private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("turfbox_follows", Context.MODE_PRIVATE)
    private val _list = MutableStateFlow(load())
    val list: StateFlow<List<Followed>> = _list.asStateFlow()

    /** Returns null when it worked, else what is wrong. [own]: the address of this phone's own page. */
    fun add(link: String, name: String, own: String): String? {
        val page = FollowRules.pageIn(link)
        return when {
            page == null ->
                if (Regex("/[mt]/").containsMatchIn(link)) "This link is for one match or tournament. Ask for the link from \"Let others watch\"."
                else "Paste the whole link. It has /l/ in it."
            page == FollowRules.pageIn(own) -> "This is your own link. Your matches are already here."
            _list.value.any { it.page == page } -> "You already follow this link"
            name.isBlank() -> "Enter a name, so you know whose matches they are"
            _list.value.size >= 20 -> "You can follow 20 scorers. Unfollow one first."
            else -> {
                _list.update { it + Followed(page, name.trim()) }
                save()
                null
            }
        }
    }

    fun rename(page: String, name: String) {
        change(page) { it.copy(name = name.trim()) }
        save()
    }

    fun remove(page: String) {
        _list.update { all -> all.filter { it.page != page } }
        save()
    }

    /** Loads every followed page. True when all answered. */
    suspend fun refresh(): Boolean = withContext(Dispatchers.IO) {
        val before = _list.value
        coroutineScope {
            before.map { f ->
                async {
                    val reply = load(f.page, 0)
                    change(f.page) {
                        if (reply == null) it.copy(failed = true)
                        else it.copy(matches = reply.first, more = reply.second, at = System.currentTimeMillis(), failed = false)
                    }
                }
            }.awaitAll()
        }
        val now = _list.value
        if (now.map { it.matches } != before.map { it.matches }) save()
        now.none { it.failed }
    }

    /** False without a connection. */
    suspend fun loadOlder(page: String): Boolean = withContext(Dispatchers.IO) {
        val from = _list.value.firstOrNull { it.page == page }?.next ?: 0
        if (from == 0) return@withContext true
        val reply = load(page, from) ?: return@withContext false
        change(page) { it.copy(older = it.older + reply.first, olderMore = reply.second) }
        true
    }

    private fun change(page: String, edit: (Followed) -> Followed) =
        _list.update { all -> all.map { if (it.page == page) edit(it) else it } }

    private fun load(page: String, from: Int): Pair<List<FollowedMatch>, Int>? = runCatching {
        val conn = URL("${CloudLivePublisher.BASE_URL}/api/live/$page?from=$from").openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 8_000
            conn.readTimeout = 8_000
            conn.useCaches = false
            if (conn.responseCode != 200) return@runCatching null
            val o = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            FollowRules.read(o.optJSONArray("matches")) to o.optInt("more")
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun load(): List<Followed> = runCatching {
        val saved = JSONArray(prefs.getString("list", null) ?: "[]")
        (0 until saved.length()).map { saved.getJSONObject(it) }
            .map { Followed(it.getString("page"), it.getString("name"), FollowRules.read(it.optJSONArray("matches")), it.optLong("at")) }
    }.getOrDefault(emptyList())

    private fun save() {
        val out = JSONArray()
        _list.value.forEach {
            out.put(JSONObject().put("page", it.page).put("name", it.name).put("at", it.at).put("matches", FollowRules.write(it.matches)))
        }
        prefs.edit().putString("list", out.toString()).apply()
    }

    companion object {
        @Volatile
        private var instance: Follows? = null

        fun get(context: Context): Follows =
            instance ?: synchronized(this) { instance ?: Follows(context.applicationContext).also { instance = it } }

        /** "Clear all data" also stops following. */
        fun clearCurrent() {
            instance?.let { f ->
                f._list.value = emptyList()
                f.save()
            }
        }
    }
}
