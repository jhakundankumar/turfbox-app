package com.example.data.live

import com.example.data.local.BallEntity
import com.example.data.model.ExtraType
import com.example.data.model.InningsState
import com.example.data.model.MatchSnapshot
import com.example.data.model.WicketType

/**
 * Plain-language ball-by-ball lines, shared by the web viewer's commentary feed and the
 * scorer's voice announcements. Pure functions so they are easy to test.
 */
object Commentary {

    /** All balls of an innings in bowling order, manual over-ends dropped. */
    fun balls(inn: InningsState): List<BallEntity> =
        (inn.oversHistory.flatMap { it.balls } + inn.currentOverBalls)
            .distinctBy { it.id }
            .filter { !it.isManualOverAdvance }
            .sortedBy { it.sequenceNumber }

    /** Newest first, at most [limit] lines across both innings. */
    fun recent(snapshot: MatchSnapshot, limit: Int = 12): List<String> {
        val mult = snapshot.match.masterOverRunMultiplier
        return listOfNotNull(snapshot.innings1, snapshot.innings2)
            .flatMap { balls(it) }
            .takeLast(limit)
            .reversed()
            .map { line(it, mult) }
    }

    fun line(ball: BallEntity, masterMult: Int = 2): String {
        val at = "${ball.overNumber}.${ball.ballInOver}"
        val bowler = ball.bowlerName.ifBlank { "the bowler" }
        val batter = ball.strikerName.ifBlank { "the batter" }
        val extra = ExtraType.fromCode(ball.extraType)
        val wicket = WicketType.fromCode(ball.wicketType)
        val master = ball.isMasterOver && ball.runsScored > 0 && extra == ExtraType.NONE
        val runs = if (master) ball.runsScored * masterMult else ball.runsScored
        val text = when {
            ball.isWicket && wicket == WicketType.RETIRED -> "${ball.dismissedBatterName.ifBlank { batter }} retires."
            ball.isWicket -> {
                val out = ball.dismissedBatterName.ifBlank { batter }
                val how = when (wicket) {
                    WicketType.CAUGHT, WicketType.ONE_HAND_CATCH ->
                        if (ball.fielderName.isNotBlank()) "caught by ${ball.fielderName}" else "caught"
                    WicketType.RUN_OUT -> if (ball.fielderName.isNotBlank()) "run out by ${ball.fielderName}" else "run out"
                    WicketType.STUMPED -> "stumped"
                    WicketType.CAUGHT_AND_BOWLED -> "caught and bowled"
                    WicketType.HIT_WICKET -> "hit wicket"
                    else -> "bowled"
                }
                "OUT! $out is $how. $bowler strikes!"
            }
            extra == ExtraType.WIDE -> {
                val total = ball.extraRuns + ball.runsScored
                if (total > 1) "Wide from $bowler, $total runs added." else "Wide from $bowler."
            }
            extra == ExtraType.NO_BALL ->
                if (ball.runsScored > 0) "No ball! $batter gets ${plural(ball.runsScored, "run")} off it. Free hit next."
                else "No ball from $bowler. Free hit next."
            extra == ExtraType.BYE -> "${plural(ball.runsScored, "bye")}."
            extra == ExtraType.LEG_BYE -> "${plural(ball.runsScored, "leg bye")}."
            ball.runsScored == 6 -> "SIX! $batter launches $bowler over the top!"
            ball.runsScored == 4 -> "FOUR! $batter finds the boundary off $bowler."
            ball.runsScored == 0 -> "Dot ball. $bowler beats $batter."
            else -> "$batter takes ${plural(ball.runsScored, "run")}."
        }
        val masterNote = if (master) " Master over: counts as $runs!" else ""
        return "$at $text$masterNote"
    }

    /** Short line for text-to-speech, with the score after boundaries and wickets. */
    fun speech(ball: BallEntity, inn: InningsState): String {
        val extra = ExtraType.fromCode(ball.extraType)
        val score = "${inn.battingTeamName} ${inn.totalRuns} for ${inn.wickets}"
        return when {
            ball.isWicket -> "Wicket! ${ball.dismissedBatterName.ifBlank { ball.strikerName }} is out. $score"
            extra == ExtraType.WIDE -> "Wide"
            extra == ExtraType.NO_BALL -> "No ball. Free hit"
            extra != ExtraType.NONE -> plural(ball.runsScored, "bye")
            ball.runsScored == 6 -> "Six! $score"
            ball.runsScored == 4 -> "Four! $score"
            ball.runsScored == 0 -> "Dot ball"
            else -> plural(ball.runsScored, "run")
        }
    }

    private fun plural(n: Int, word: String) = if (n == 1) "1 $word" else "$n ${word}s"
}
