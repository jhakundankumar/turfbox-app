package com.example.data.live

import android.content.Context
import com.example.data.model.InningsState
import com.example.data.model.TournamentSnapshot
import java.util.Locale
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

/** Publishes a tournament's standings and fixtures to TurfBox Live at [url]. Blocking calls: use Dispatchers.IO. */
object TournamentWebPublisher {
    private const val PREFS = "turfbox_tournament_links"

    /** Web id for this tournament, or null if it was never shared (so we don't publish unasked). */
    fun sharedId(context: Context, tournamentId: Long): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("id_$tournamentId", null)

    fun url(webId: String) = "${CloudLivePublisher.BASE_URL}/t/$webId"

    /** Makes (once) the web id and key, then publishes. Returns the web id, or null if the upload failed. */
    fun share(context: Context, snapshot: TournamentSnapshot): String? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val tid = snapshot.tournament.id
        val id = prefs.getString("id_$tid", null) ?: ("tour-" + UUID.randomUUID().toString().replace("-", "").take(10))
        val key = prefs.getString("key_$tid", null) ?: UUID.randomUUID().toString()
        if (!CloudLivePublisher(id, key).publishState(encode(snapshot))) return null
        prefs.edit().putString("id_$tid", id).putString("key_$tid", key).apply()
        return id
    }

    /** Republishes an already-shared tournament; no-op otherwise. */
    fun refresh(context: Context, snapshot: TournamentSnapshot) {
        if (sharedId(context, snapshot.tournament.id) != null) share(context, snapshot)
    }

    fun encode(s: TournamentSnapshot): JSONObject = JSONObject().apply {
        put("kind", "tournament")
        put("name", s.tournament.name)
        put("season", s.tournament.season)
        put("format", s.tournament.format)
        put("overs", s.tournament.totalOvers)
        put("table", JSONArray().apply {
            s.pointsTable.forEach { r ->
                put(JSONObject().apply {
                    put("rank", r.rank); put("team", r.teamName); put("p", r.played); put("w", r.won)
                    put("l", r.lost); put("t", r.tied); put("pts", r.points)
                    put("nrr", String.format(Locale.US, "%+.2f", r.netRunRate))
                })
            }
        })
        put("fixtures", JSONArray().apply {
            s.matches.sortedBy { it.match.createdAt }.forEach { m ->
                put(JSONObject().apply {
                    put("a", m.match.teamAName)
                    put("b", m.match.teamBName)
                    put("status", when {
                        m.isMatchOver -> "Result"
                        m.match.status == "SCHEDULED" -> "Upcoming"
                        else -> "Live"
                    })
                    val scores = listOfNotNull(score(m.innings1), m.innings2?.let(::score))
                    put("score", if (m.match.status == "SCHEDULED") "" else scores.joinToString("  ·  "))
                    put("result", if (m.isMatchOver) m.resultText else "")
                })
            }
        })
    }

    private fun score(i: InningsState): String? =
        if (i.totalRuns == 0 && i.wickets == 0 && i.completedOvers == 0 && i.ballsInCurrentOver == 0) null
        else "${i.battingTeamName} ${i.totalRuns}/${i.wickets} (${i.completedOvers}.${i.ballsInCurrentOver})"
}
