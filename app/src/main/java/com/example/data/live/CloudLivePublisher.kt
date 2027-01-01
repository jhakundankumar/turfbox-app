package com.example.data.live

import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import org.json.JSONObject

/**
 * Pushes the host's live snapshot to TurfBox Live on Vercel so anyone on the internet
 * can follow the match at [viewerUrl]. Best effort: failures (no data, flaky signal)
 * are ignored and the next ball's snapshot simply retries.
 */
class CloudLivePublisher(
    private val broadcastId: String,
    // Secret per broadcast: the first push claims the id, so only this phone can update it.
    private val key: String = UUID.randomUUID().toString(),
    // Also lists the match on the page with all live matches
    private val board: String? = null
) {
    @Volatile
    private var listed = false

    data class PublishResult(
        val success: Boolean,
        val reports: List<String> = emptyList()
    )

    val viewerUrl: String get() = "$BASE_URL/m/$broadcastId"

    /** Blocking; call from Dispatchers.IO. Returns whether the push succeeded and any viewer reports. */
    fun publishWithResult(snapshot: LiveSpectatorSnapshot): PublishResult {
        val reports = post(LiveBroadcastCodec.encodeSnapshotJsonObject(snapshot))
        return if (reports != null) {
            PublishResult(success = true, reports = reports)
        } else {
            PublishResult(success = false)
        }
    }

    /** Blocking; call from Dispatchers.IO. Returns mistake reports viewers sent since the last push. */
    fun publish(snapshot: LiveSpectatorSnapshot): List<String> =
        publishWithResult(snapshot).reports

    /** Blocking; call from Dispatchers.IO. Tells web viewers the broadcast ended. */
    fun publishEnded() { post(JSONObject().put("ended", true)) }

    /** Blocking; call from Dispatchers.IO. Pushes any JSON state (used for tournament pages). */
    fun publishState(state: JSONObject): Boolean = post(state) != null

    private fun post(state: JSONObject): List<String>? =
        runCatching {
            val conn = URL("$BASE_URL/api/match/$broadcastId").openConnection() as HttpURLConnection
            try {
                conn.requestMethod = "POST"
                conn.connectTimeout = 8_000
                conn.readTimeout = 8_000
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                val list = board != null && !listed && !state.optBoolean("ended")
                val body = JSONObject().put("key", key).put("state", state).also { if (list) it.put("board", board) }.toString()
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode != 200) return@runCatching null
                if (list) listed = true
                parseReports(conn.inputStream.bufferedReader().use { it.readText() })
            } finally {
                conn.disconnect()
            }
        }.getOrNull()

    companion object {
        const val BASE_URL = "https://turfbox-live.vercel.app"

        internal fun parseReports(response: String): List<String> {
            val arr = JSONObject(response).optJSONArray("reports") ?: return emptyList()
            return (0 until arr.length()).map { arr.getString(it) }
        }
    }
}
