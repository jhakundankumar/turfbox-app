package com.example.data.model

import com.example.data.local.BallEntity
import com.example.data.local.MatchEntity
import com.example.data.local.PlayerProfileEntity

enum class ExtraType(val code: String, val label: String) {
    NONE("NONE", "Fair"),
    WIDE("WIDE", "Wide"),
    NO_BALL("NO_BALL", "No Ball"),
    BYE("BYE", "Bye"),
    LEG_BYE("LEG_BYE", "Leg Bye"),
    MANUAL_OVER("MANUAL_OVER", "Over Ended");

    companion object {
        fun fromCode(code: String): ExtraType = entries.firstOrNull { it.code == code } ?: NONE
    }
}

enum class WicketType(val code: String, val label: String, val creditsBowler: Boolean, val needsFielder: Boolean) {
    NONE("NONE", "Not Out", false, false),
    BOWLED("BOWLED", "Bowled", true, false),
    CAUGHT("CAUGHT", "Caught", true, true),
    ONE_HAND_CATCH("ONE_HAND_CATCH", "One-Hand Catch", true, true),
    RUN_OUT("RUN_OUT", "Run Out", false, true),
    STUMPED("STUMPED", "Stumped", true, true),
    HIT_WICKET("HIT_WICKET", "Hit Wicket", true, false),
    CAUGHT_AND_BOWLED("CAUGHT_AND_BOWLED", "Caught & Bowled", true, false),
    RETIRED("RETIRED", "Retired Out", false, false);

    companion object {
        fun fromCode(code: String): WicketType = entries.firstOrNull { it.code == code } ?: NONE
    }
}

enum class BowlingStyleOption(val label: String) {
    FAST("Fast"),
    MEDIUM_PACE("Medium Pace"),
    OFF_SPIN("Off Spin"),
    LEG_SPIN("Leg Spin"),
    LEFT_ARM_SPIN("Left-Arm Spin"),
    NONE("None / Batter")
}

enum class BattingOrderOption(val label: String, val defaultPos: Int) {
    OPENER("Opener (1-2)", 1),
    TOP_ORDER("Top Order (3)", 3),
    MIDDLE_ORDER("Middle Order (4-5)", 4),
    FINISHER("Finisher (6+)", 6)
}

data class BatterStats(
    val name: String,
    val runs: Int = 0,
    val ballsFaced: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val isOut: Boolean = false,
    val dismissalText: String = "not out",
    val didBat: Boolean = false
) {
    val strikeRate: Double
        get() = if (ballsFaced == 0) 0.0 else (runs.toDouble() * 100.0) / ballsFaced.toDouble()
}

data class BowlerStats(
    val name: String,
    val legalBalls: Int = 0,
    val completedOversManual: Int = 0,
    val runsConceded: Int = 0,
    val wickets: Int = 0,
    val wides: Int = 0,
    val noBalls: Int = 0,
    val maidens: Int = 0,
    val dotBalls: Int = 0
) {
    val totalEffectiveOvers: Double
        get() = completedOversManual.toDouble() + (legalBalls.toDouble() / 6.0)

    val oversFormatted: String
        get() {
            val fullOvers = completedOversManual + (legalBalls / 6)
            val remBalls = legalBalls % 6
            return "$fullOvers.$remBalls"
        }

    val economyRate: Double
        get() = if (totalEffectiveOvers <= 0.0) 0.0 else runsConceded.toDouble() / totalEffectiveOvers
}

data class FallOfWicket(
    val wicketNumber: Int,
    val scoreAtFall: Int,
    val overFormatted: String,
    val batterName: String
)

data class OverSummary(
    val overNumber: Int, // 1-based for display
    val bowlerName: String,
    val runsInOver: Int,
    val wicketsInOver: Int,
    val balls: List<BallEntity>,
    val isManualAdvanced: Boolean = false,
    val scoreAtOverEnd: Int = 0,
    val wicketsAtOverEnd: Int = 0,
    val battersFaced: List<String> = emptyList()
)

data class ExtrasBreakdown(
    val wides: Int = 0,
    val noBalls: Int = 0,
    val byes: Int = 0,
    val legByes: Int = 0,
    val penalties: Int = 0
) {
    val total: Int get() = wides + noBalls + byes + legByes + penalties
}

data class InningsState(
    val inningsNumber: Int,
    val battingTeamName: String,
    val bowlingTeamName: String,
    val battingRoster: List<String>,
    val bowlingRoster: List<String>,
    val totalRuns: Int,
    val wickets: Int,
    val maxWickets: Int,
    val completedOvers: Int,
    val ballsInCurrentOver: Int,
    val totalOversLimit: Int,
    val currentRunRate: Double,
    val extras: ExtrasBreakdown,
    val totalFours: Int,
    val totalSixes: Int,
    val batters: List<BatterStats>,
    val bowlers: List<BowlerStats>,
    val fallOfWickets: List<FallOfWicket>,
    val oversHistory: List<OverSummary>,
    val currentOverBalls: List<BallEntity>,
    val striker: String,
    val nonStriker: String,
    val currentBowler: String,
    val previousOverBowler: String,
    val isFreeHit: Boolean,
    val isLastManActive: Boolean,
    val isCompleted: Boolean,
    val needsNewBowler: Boolean,
    val needsOpeningSelection: Boolean = false,
    val totalBallsRecorded: Int,
    val currentOverRuns: Int = 0,
    val masterOversUsed: Int = 0,
    val currentOverHasMasterBall: Boolean = false
) {
    val oversFormatted: String
        get() = "$completedOvers.$ballsInCurrentOver"

    val remainingBalls: Int
        get() = ((totalOversLimit - completedOvers) * 6 - ballsInCurrentOver).coerceAtLeast(0)

    val availableNextBatters: List<String>
        get() {
            val outOrBatting = batters.filter { it.isOut }.map { it.name }.toSet() +
                setOf(striker, nonStriker).filter { it.isNotBlank() }
            return battingRoster.filter { it !in outOrBatting }
        }
}

data class MvpAward(
    val playerName: String,
    val teamName: String,
    val summaryLine: String,
    val points: Int
)

data class MvpRankingEntry(
    val rank: Int,
    val playerName: String,
    val teamName: String,
    val runs: Int,
    val ballsFaced: Int,
    val fours: Int,
    val sixes: Int,
    val isNotOut: Boolean,
    val didBat: Boolean,
    val wickets: Int,
    val runsConceded: Int,
    val maidens: Int,
    val oversFormatted: String,
    val didBowl: Boolean,
    val rating: Double,
    val summaryLine: String
)

data class MatchSnapshot(
    val match: MatchEntity,
    val innings1: InningsState,
    val innings2: InningsState?,
    val activeInningsNumber: Int,
    val target: Int?,
    val runsNeeded: Int?,
    val ballsRemaining: Int?,
    val requiredRunRate: Double?,
    val isMatchOver: Boolean,
    val isInningsBreak: Boolean,
    val resultText: String,
    val mvp: MvpAward?,
    val allBallsCount: Int,
    val mvpRankings: List<MvpRankingEntry> = emptyList()
) {
    val activeInnings: InningsState
        get() = if (activeInningsNumber == 2 && innings2 != null) innings2 else innings1
}

data class PlayerCareerStats(
    val profile: PlayerProfileEntity,
    val matchesPlayed: Int = 0,
    val totalRuns: Int = 0,
    val totalBallsFaced: Int = 0,
    val totalFours: Int = 0,
    val totalSixes: Int = 0,
    val highestScore: Int = 0,
    val totalWickets: Int = 0,
    val totalRunsConceded: Int = 0,
    val totalOversBowled: Double = 0.0,
    val dismissals: Int = 0,
    val masterOverRuns: Int = 0,
    val catches: Int = 0,
    val runOuts: Int = 0,
    val stumpings: Int = 0,
    val mvpCount: Int = 0,
    val primaryTeamName: String = "",
    val recentInnings: List<Pair<Int, Boolean>> = emptyList()
) {
    val strikeRate: Double
        get() = if (totalBallsFaced == 0) 0.0 else (totalRuns * 100.0) / totalBallsFaced
    val battingAverage: Double
        get() = if (dismissals == 0) totalRuns.toDouble() else totalRuns.toDouble() / dismissals.toDouble()
    val economyRate: Double
        get() = if (totalOversBowled <= 0.0) 0.0 else totalRunsConceded / totalOversBowled
}

data class TurfRecords(
    val totalMatches: Int = 0,
    val completedMatches: Int = 0,
    val highestTeamScore: String = "—",
    val topRunScorer: String = "—",
    val topWicketTaker: String = "—",
    val totalSixesHit: Int = 0,
    val totalFoursHit: Int = 0
)

data class PointsTableRow(
    val rank: Int = 1,
    val teamName: String,
    val played: Int = 0,
    val won: Int = 0,
    val lost: Int = 0,
    val tied: Int = 0,
    val points: Int = 0,
    val netRunRate: Double = 0.0
)

data class TournamentSnapshot(
    val tournament: com.example.data.local.TournamentEntity,
    val teams: List<String>,
    val matches: List<MatchSnapshot>,
    val pointsTable: List<PointsTableRow>
)
