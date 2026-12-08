package com.example.data.engine

import com.example.data.model.PlayerCareerStats

/** Splits today's players into two evenly matched teams using their career stats. */
object FairTeams {

    /**
     * Rough match impact per game: runs scored (boosted by strike rate) plus wickets.
     * Null for players with no matches yet; [split] gives them the group's middle rating.
     */
    fun rating(s: PlayerCareerStats?): Double? {
        if (s == null || s.matchesPlayed == 0) return null
        val runsPerMatch = s.totalRuns.toDouble() / s.matchesPlayed
        val srBoost = (s.strikeRate / 100.0).coerceIn(0.5, 2.0)
        val wicketsPerMatch = s.totalWickets.toDouble() / s.matchesPlayed
        return runsPerMatch * srBoost + wicketsPerMatch * 12.0 + 1.0
    }

    /**
     * Strongest first, each player joins the weaker team while it still has room
     * (sizes differ by at most one). ponytail: greedy, within a player of optimal; fine for 4-30 players.
     */
    fun split(players: List<String>, ratings: Map<String, Double?>): Pair<List<String>, List<String>> {
        val known = ratings.values.filterNotNull().sorted()
        val middle = if (known.isEmpty()) 10.0 else known[known.size / 2]
        val rated = players.distinct().map { it to (ratings[it] ?: middle) }.sortedByDescending { it.second }
        val maxSize = (rated.size + 1) / 2
        val a = mutableListOf<String>(); val b = mutableListOf<String>()
        var sumA = 0.0; var sumB = 0.0
        rated.forEach { (name, r) ->
            val toA = when {
                a.size >= maxSize -> false
                b.size >= maxSize -> true
                else -> sumA <= sumB
            }
            if (toA) { a += name; sumA += r } else { b += name; sumB += r }
        }
        return a to b
    }
}
