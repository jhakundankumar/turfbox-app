package com.example.data.engine

import com.example.data.local.BallEntity
import com.example.data.local.MatchEntity
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.RosterSerializer
import com.example.data.model.BatterStats
import com.example.data.model.BowlerStats
import com.example.data.model.ExtraType
import com.example.data.model.ExtrasBreakdown
import com.example.data.model.FallOfWicket
import com.example.data.model.InningsState
import com.example.data.model.MatchSnapshot
import com.example.data.local.TournamentEntity
import com.example.data.model.MvpAward
import com.example.data.model.MvpRankingEntry
import com.example.data.model.OverSummary
import com.example.data.model.PlayerCareerStats
import com.example.data.model.PointsTableRow
import com.example.data.model.TournamentSnapshot
import com.example.data.model.TurfRecords
import com.example.data.model.WicketType
import java.util.Locale

object CricketEngine {

    fun getFirstBattingTeam(match: MatchEntity): Pair<String, List<String>> {
        val teamAPlayers = RosterSerializer.deserialize(match.teamAPlayersSerialized)
        val teamBPlayers = RosterSerializer.deserialize(match.teamBPlayersSerialized)
        val teamABatsFirst = (match.tossWinner == "A" && match.tossDecision == "BAT") ||
            (match.tossWinner == "B" && match.tossDecision == "BOWL")
        return if (teamABatsFirst) {
            match.teamAName to teamAPlayers
        } else {
            match.teamBName to teamBPlayers
        }
    }

    fun getSecondBattingTeam(match: MatchEntity): Pair<String, List<String>> {
        val teamAPlayers = RosterSerializer.deserialize(match.teamAPlayersSerialized)
        val teamBPlayers = RosterSerializer.deserialize(match.teamBPlayersSerialized)
        val teamABatsFirst = (match.tossWinner == "A" && match.tossDecision == "BAT") ||
            (match.tossWinner == "B" && match.tossDecision == "BOWL")
        return if (teamABatsFirst) {
            match.teamBName to teamBPlayers
        } else {
            match.teamAName to teamAPlayers
        }
    }

    fun computeMatchSnapshot(match: MatchEntity, allBalls: List<BallEntity>): MatchSnapshot {
        val (team1Name, team1Roster) = getFirstBattingTeam(match)
        val (team2Name, team2Roster) = getSecondBattingTeam(match)

        val inn1Balls = allBalls.filter { it.inningsNumber == 1 }.sortedBy { it.sequenceNumber }
        val inn2Balls = allBalls.filter { it.inningsNumber == 2 }.sortedBy { it.sequenceNumber }

        val inn1 = computeInningsState(
            match = match,
            inningsNumber = 1,
            battingTeamName = team1Name,
            bowlingTeamName = team2Name,
            battingRoster = team1Roster,
            bowlingRoster = team2Roster,
            balls = inn1Balls,
            opener1 = match.inn1Opener1.ifBlank { inn1Balls.firstOrNull()?.strikerName.orEmpty() },
            opener2 = match.inn1Opener2.ifBlank { inn1Balls.firstOrNull()?.nonStrikerName.orEmpty() },
            openingBowler = match.inn1OpeningBowler.ifBlank { inn1Balls.firstOrNull()?.bowlerName.orEmpty() },
            isDeclared = match.inn1Declared,
            targetToChase = null,
            activeStrikerOverride = if (match.currentInnings == 1) match.activeStriker else "",
            activeNonStrikerOverride = if (match.currentInnings == 1) match.activeNonStriker else "",
            activeBowlerOverride = if (match.currentInnings == 1) match.activeBowler else ""
        )

        val target = if (inn1.isCompleted) (inn1.totalRuns + 1).coerceAtLeast(1) else null

        val hasSecondInningsStarted = match.currentInnings == 2 || inn2Balls.isNotEmpty() || match.inn2Opener1.isNotBlank()
        val inn2 = if (hasSecondInningsStarted) {
            computeInningsState(
                match = match,
                inningsNumber = 2,
                battingTeamName = team2Name,
                bowlingTeamName = team1Name,
                battingRoster = team2Roster,
                bowlingRoster = team1Roster,
                balls = inn2Balls,
                opener1 = match.inn2Opener1.ifBlank { inn2Balls.firstOrNull()?.strikerName.orEmpty() },
                opener2 = match.inn2Opener2.ifBlank { inn2Balls.firstOrNull()?.nonStrikerName.orEmpty() },
                openingBowler = match.inn2OpeningBowler.ifBlank { inn2Balls.firstOrNull()?.bowlerName.orEmpty() },
                isDeclared = match.inn2Declared,
                targetToChase = target,
                activeStrikerOverride = if (match.currentInnings == 2) match.activeStriker else "",
                activeNonStrikerOverride = if (match.currentInnings == 2) match.activeNonStriker else "",
                activeBowlerOverride = if (match.currentInnings == 2) match.activeBowler else ""
            )
        } else null

        val isInningsBreak = inn1.isCompleted && inn2 == null
        val isMatchOver = inn1.isCompleted && inn2 != null && inn2.isCompleted

        val runsNeeded = if (target != null && inn2 != null && !isMatchOver) {
            (target - inn2.totalRuns).coerceAtLeast(0)
        } else null

        val ballsRemaining = if (inn2 != null && !isMatchOver) {
            inn2.remainingBalls
        } else null

        val requiredRunRate = if (runsNeeded != null && ballsRemaining != null && ballsRemaining > 0) {
            (runsNeeded.toDouble() * 6.0) / ballsRemaining.toDouble()
        } else null

        val resultText = when {
            isMatchOver && inn2 != null -> {
                when {
                    inn2.totalRuns >= (target ?: (inn1.totalRuns + 1)) -> {
                        val wicketsLeft = (inn2.maxWickets - inn2.wickets).coerceAtLeast(1)
                        val unit = if (wicketsLeft == 1) "wicket" else "wickets"
                        "${inn2.battingTeamName} won by $wicketsLeft $unit"
                    }
                    inn1.totalRuns > inn2.totalRuns -> {
                        val margin = inn1.totalRuns - inn2.totalRuns
                        val unit = if (margin == 1) "run" else "runs"
                        "${inn1.battingTeamName} won by $margin $unit"
                    }
                    else -> "Match Tied (${inn1.totalRuns} each)"
                }
            }
            isInningsBreak -> "${inn1.battingTeamName} scored ${inn1.totalRuns}/${inn1.wickets}. Target: $target"
            inn2 != null && runsNeeded != null && ballsRemaining != null ->
                "${inn2.battingTeamName} need $runsNeeded in $ballsRemaining balls"
            else -> "${inn1.battingTeamName} batting • ${inn1.oversFormatted}/${match.totalOvers} ov"
        }

        val mvpRankings = calculateMvpRankings(inn1, inn2)
        val mvp = if (isMatchOver) {
            mvpRankings.firstOrNull()?.let { top ->
                MvpAward(
                    playerName = top.playerName,
                    teamName = top.teamName,
                    summaryLine = top.summaryLine,
                    points = (top.rating * 10).toInt()
                )
            }
        } else null

        return MatchSnapshot(
            match = match,
            innings1 = inn1,
            innings2 = inn2,
            activeInningsNumber = if (inn2 != null) 2 else 1,
            target = target,
            runsNeeded = runsNeeded,
            ballsRemaining = ballsRemaining,
            requiredRunRate = requiredRunRate,
            isMatchOver = isMatchOver,
            isInningsBreak = isInningsBreak,
            resultText = resultText,
            mvp = mvp,
            allBallsCount = allBalls.size,
            mvpRankings = mvpRankings
        )
    }

    private fun computeInningsState(
        match: MatchEntity,
        inningsNumber: Int,
        battingTeamName: String,
        bowlingTeamName: String,
        battingRoster: List<String>,
        bowlingRoster: List<String>,
        balls: List<BallEntity>,
        opener1: String,
        opener2: String,
        openingBowler: String,
        isDeclared: Boolean,
        targetToChase: Int?,
        activeStrikerOverride: String,
        activeNonStrikerOverride: String,
        activeBowlerOverride: String
    ): InningsState {
        // ponytail: teams may be unequal; the batting side's own roster decides all-out
        val teamSize = if (battingRoster.size >= 2) minOf(match.playersPerTeam, battingRoster.size) else match.playersPerTeam
        val maxWickets = if (match.lastManStanding) {
            teamSize.coerceAtLeast(1)
        } else {
            (teamSize - 1).coerceAtLeast(1)
        }

        val batterOrder = LinkedHashSet<String>()
        if (opener1.isNotBlank()) batterOrder.add(opener1)
        if (opener2.isNotBlank() && teamSize > 1) batterOrder.add(opener2)

        val batterRuns = mutableMapOf<String, Int>()
        val batterBalls = mutableMapOf<String, Int>()
        val batterFours = mutableMapOf<String, Int>()
        val batterSixes = mutableMapOf<String, Int>()
        val batterOut = mutableMapOf<String, Boolean>()
        val batterDismissal = mutableMapOf<String, String>()
        val batterDidBat = mutableMapOf<String, Boolean>()

        if (opener1.isNotBlank()) batterDidBat[opener1] = true
        if (opener2.isNotBlank() && teamSize > 1) batterDidBat[opener2] = true

        val bowlerOrder = LinkedHashSet<String>()
        if (openingBowler.isNotBlank()) bowlerOrder.add(openingBowler)

        val bowlerLegalBalls = mutableMapOf<String, Int>()
        val bowlerManualOvers = mutableMapOf<String, Int>()
        val bowlerRuns = mutableMapOf<String, Int>()
        val bowlerWickets = mutableMapOf<String, Int>()
        val bowlerWides = mutableMapOf<String, Int>()
        val bowlerNoBalls = mutableMapOf<String, Int>()
        val bowlerDots = mutableMapOf<String, Int>()
        val bowlerMaidens = mutableMapOf<String, Int>()

        var totalRuns = 0
        var totalWickets = 0
        var totalFours = 0
        var totalSixes = 0
        var widesTotal = 0
        var noBallsTotal = 0
        var byesTotal = 0
        var legByesTotal = 0
        var penaltyTotal = 0

        var completedOvers = 0
        var ballsInCurrentOver = 0
        var isFreeHit = false
        var previousOverBowler = ""

        val fallOfWickets = mutableListOf<FallOfWicket>()
        val oversHistory = mutableListOf<OverSummary>()
        var currentOverBalls = mutableListOf<BallEntity>()
        var currentOverRuns = 0
        var currentOverWickets = 0
        var currentOverBowler = openingBowler
        var currentOverConcededByBowler = 0

        for (ball in balls) {
            if (ball.strikerName.isNotBlank()) {
                batterOrder.add(ball.strikerName)
                batterDidBat[ball.strikerName] = true
            }
            if (ball.nonStrikerName.isNotBlank()) {
                batterOrder.add(ball.nonStrikerName)
                batterDidBat[ball.nonStrikerName] = true
            }
            if (ball.afterStrikerName.isNotBlank()) {
                batterOrder.add(ball.afterStrikerName)
                batterDidBat[ball.afterStrikerName] = true
            }
            if (ball.afterNonStrikerName.isNotBlank()) {
                batterOrder.add(ball.afterNonStrikerName)
                batterDidBat[ball.afterNonStrikerName] = true
            }
            if (ball.bowlerName.isNotBlank()) {
                bowlerOrder.add(ball.bowlerName)
                currentOverBowler = ball.bowlerName
            }

            if (ball.isManualOverAdvance || ball.extraType == ExtraType.MANUAL_OVER.code) {
                // Manual advance over closes the current over cleanly
                val overBowler = ball.bowlerName.ifBlank { currentOverBowler }
                if (overBowler.isNotBlank()) {
                    // Credit bowler with 1 manual over if they had 0 legal balls in this over,
                    // otherwise adjust so economy rate reflects the over bowled
                    val legalInThisOver = currentOverBalls.count { it.isLegalDelivery }
                    if (legalInThisOver == 0) {
                        bowlerManualOvers[overBowler] = (bowlerManualOvers[overBowler] ?: 0) + 1
                    } else {
                        // Top up remaining balls to complete the over for bowler stats
                        val topUp = (6 - legalInThisOver).coerceAtLeast(0)
                        bowlerLegalBalls[overBowler] = (bowlerLegalBalls[overBowler] ?: 0) + topUp
                    }
                    if (currentOverConcededByBowler == 0 && legalInThisOver > 0) {
                        bowlerMaidens[overBowler] = (bowlerMaidens[overBowler] ?: 0) + 1
                    }
                    previousOverBowler = overBowler
                }

                oversHistory.add(
                    OverSummary(
                        overNumber = completedOvers + 1,
                        bowlerName = overBowler,
                        runsInOver = currentOverRuns,
                        wicketsInOver = currentOverWickets,
                        balls = currentOverBalls.toList(),
                        isManualAdvanced = true,
                        scoreAtOverEnd = totalRuns,
                        wicketsAtOverEnd = totalWickets,
                        battersFaced = currentOverBalls.map { it.strikerName }.filter { it.isNotBlank() }.distinct()
                    )
                )
                completedOvers += 1
                ballsInCurrentOver = 0
                currentOverBalls = mutableListOf()
                currentOverRuns = 0
                currentOverWickets = 0
                currentOverConcededByBowler = 0
                isFreeHit = false
                continue
            }

            val extraType = ExtraType.fromCode(ball.extraType)
            val wicketType = WicketType.fromCode(ball.wicketType)
            val runMultiplier = if (ball.isMasterOver) match.masterOverRunMultiplier.coerceIn(1, 5) else 1
            val extraMultiplier = if (ball.isMasterOver && match.masterOverDoubleExtras) runMultiplier else 1
            val effectiveRunsScored = when (extraType) {
                ExtraType.BYE, ExtraType.LEG_BYE -> ball.runsScored * extraMultiplier
                else -> ball.runsScored * runMultiplier
            }
            val effectiveExtraRuns = ball.extraRuns * extraMultiplier

            var ballTotalRuns = effectiveRunsScored + effectiveExtraRuns
            var bowlerChargedRuns = 0

            when (extraType) {
                ExtraType.NONE -> {
                    batterRuns[ball.strikerName] = (batterRuns[ball.strikerName] ?: 0) + effectiveRunsScored
                    batterBalls[ball.strikerName] = (batterBalls[ball.strikerName] ?: 0) + 1
                    if (ball.runsScored == 4) {
                        batterFours[ball.strikerName] = (batterFours[ball.strikerName] ?: 0) + 1
                        totalFours += 1
                    } else if (ball.runsScored == 6) {
                        batterSixes[ball.strikerName] = (batterSixes[ball.strikerName] ?: 0) + 1
                        totalSixes += 1
                    }
                    bowlerChargedRuns = effectiveRunsScored
                    if (ball.runsScored == 0) {
                        bowlerDots[ball.bowlerName] = (bowlerDots[ball.bowlerName] ?: 0) + 1
                    }
                    isFreeHit = false
                }
                ExtraType.WIDE -> {
                    widesTotal += effectiveExtraRuns + effectiveRunsScored
                    bowlerWides[ball.bowlerName] = (bowlerWides[ball.bowlerName] ?: 0) + 1
                    bowlerChargedRuns = effectiveExtraRuns + effectiveRunsScored
                }
                ExtraType.NO_BALL -> {
                    noBallsTotal += effectiveExtraRuns
                    bowlerNoBalls[ball.bowlerName] = (bowlerNoBalls[ball.bowlerName] ?: 0) + 1
                    batterBalls[ball.strikerName] = (batterBalls[ball.strikerName] ?: 0) + 1
                    if (ball.runsScored > 0) {
                        batterRuns[ball.strikerName] = (batterRuns[ball.strikerName] ?: 0) + effectiveRunsScored
                        if (ball.runsScored == 4) {
                            batterFours[ball.strikerName] = (batterFours[ball.strikerName] ?: 0) + 1
                            totalFours += 1
                        } else if (ball.runsScored == 6) {
                            batterSixes[ball.strikerName] = (batterSixes[ball.strikerName] ?: 0) + 1
                            totalSixes += 1
                        }
                    }
                    bowlerChargedRuns = effectiveExtraRuns + effectiveRunsScored
                    isFreeHit = true
                }
                ExtraType.BYE -> {
                    byesTotal += effectiveRunsScored
                    batterBalls[ball.strikerName] = (batterBalls[ball.strikerName] ?: 0) + 1
                    bowlerChargedRuns = 0
                    if (ball.runsScored == 0) {
                        bowlerDots[ball.bowlerName] = (bowlerDots[ball.bowlerName] ?: 0) + 1
                    }
                    isFreeHit = false
                }
                ExtraType.LEG_BYE -> {
                    legByesTotal += effectiveRunsScored
                    batterBalls[ball.strikerName] = (batterBalls[ball.strikerName] ?: 0) + 1
                    bowlerChargedRuns = 0
                    if (ball.runsScored == 0) {
                        bowlerDots[ball.bowlerName] = (bowlerDots[ball.bowlerName] ?: 0) + 1
                    }
                    isFreeHit = false
                }
                ExtraType.MANUAL_OVER -> Unit
            }

            if (ball.isWicket) {
                totalWickets += 1
                currentOverWickets += 1
                if (wicketType != WicketType.RETIRED) {
                    val wicketPenalty = if (ball.isMasterOver) match.masterOverWicketPenalty else match.wicketPenaltyRuns
                    if (wicketPenalty != 0) {
                        penaltyTotal += wicketPenalty
                        ballTotalRuns += wicketPenalty
                    }
                }

                val dismissed = ball.dismissedBatterName.ifBlank { ball.strikerName }
                batterOrder.add(dismissed)
                batterDidBat[dismissed] = true
                batterOut[dismissed] = true
                batterDismissal[dismissed] = formatDismissal(wicketType, ball.bowlerName, ball.fielderName)

                if (wicketType.creditsBowler) {
                    bowlerWickets[ball.bowlerName] = (bowlerWickets[ball.bowlerName] ?: 0) + 1
                }
            }

            totalRuns += ballTotalRuns
            currentOverRuns += ballTotalRuns
            bowlerRuns[ball.bowlerName] = (bowlerRuns[ball.bowlerName] ?: 0) + bowlerChargedRuns
            currentOverConcededByBowler += bowlerChargedRuns

            if (ball.isLegalDelivery) {
                bowlerLegalBalls[ball.bowlerName] = (bowlerLegalBalls[ball.bowlerName] ?: 0) + 1
                ballsInCurrentOver += 1
            }

            currentOverBalls.add(ball)

            if (ball.isWicket) {
                val dismissed = ball.dismissedBatterName.ifBlank { ball.strikerName }
                val overMark = if (ballsInCurrentOver == 6) {
                    "${completedOvers + 1}.0"
                } else {
                    "$completedOvers.$ballsInCurrentOver"
                }
                fallOfWickets.add(
                    FallOfWicket(
                        wicketNumber = totalWickets,
                        scoreAtFall = totalRuns,
                        overFormatted = overMark,
                        batterName = dismissed
                    )
                )
            }

            if (ballsInCurrentOver >= 6) {
                if (currentOverConcededByBowler == 0) {
                    bowlerMaidens[ball.bowlerName] = (bowlerMaidens[ball.bowlerName] ?: 0) + 1
                }
                previousOverBowler = ball.bowlerName
                oversHistory.add(
                    OverSummary(
                        overNumber = completedOvers + 1,
                        bowlerName = ball.bowlerName,
                        runsInOver = currentOverRuns,
                        wicketsInOver = currentOverWickets,
                        balls = currentOverBalls.toList(),
                        isManualAdvanced = false,
                        scoreAtOverEnd = totalRuns,
                        wicketsAtOverEnd = totalWickets,
                        battersFaced = currentOverBalls.map { it.strikerName }.filter { it.isNotBlank() }.distinct()
                    )
                )
                completedOvers += 1
                ballsInCurrentOver = 0
                currentOverBalls = mutableListOf()
                currentOverRuns = 0
                currentOverWickets = 0
                currentOverConcededByBowler = 0
            }
        }

        // Determine active striker, non-striker, and bowler
        val lastBall = balls.lastOrNull()
        var striker = if (activeStrikerOverride.isNotBlank()) {
            activeStrikerOverride
        } else {
            lastBall?.afterStrikerName?.ifBlank { opener1 } ?: opener1
        }
        var nonStriker = if (activeNonStrikerOverride.isNotBlank()) {
            activeNonStrikerOverride
        } else {
            lastBall?.afterNonStrikerName ?: if (teamSize > 1) opener2 else ""
        }

        val isLastManActive = match.lastManStanding &&
            totalWickets == (teamSize - 1) &&
            totalWickets < maxWickets

        if (isLastManActive) {
            nonStriker = ""
        }

        val overJustEnded = lastBall != null && ballsInCurrentOver == 0 &&
            (lastBall.isManualOverAdvance || lastBall.isLegalDelivery)

        val currentBowler = when {
            activeBowlerOverride.isNotBlank() -> activeBowlerOverride
            overJustEnded -> ""
            lastBall != null -> lastBall.afterBowlerName.ifBlank { lastBall.bowlerName }
            else -> openingBowler
        }

        // Ensure active crease batters (including mid-match batter replacements) appear as batting
        if (striker.isNotBlank() && batterOut[striker] != true) {
            batterOrder.add(striker)
            batterDidBat[striker] = true
        }
        if (nonStriker.isNotBlank() && batterOut[nonStriker] != true) {
            batterOrder.add(nonStriker)
            batterDidBat[nonStriker] = true
        }

        // Add any remaining roster members who did not bat
        battingRoster.forEach { batterOrder.add(it) }
        val battersList = batterOrder.map { name ->
            BatterStats(
                name = name,
                runs = batterRuns[name] ?: 0,
                ballsFaced = batterBalls[name] ?: 0,
                fours = batterFours[name] ?: 0,
                sixes = batterSixes[name] ?: 0,
                isOut = batterOut[name] ?: false,
                dismissalText = if (batterOut[name] == true) {
                    batterDismissal[name] ?: "out"
                } else if (batterDidBat[name] == true) {
                    "not out"
                } else {
                    "yet to bat"
                },
                didBat = batterDidBat[name] == true
            )
        }

        val bowlersList = bowlerOrder
            .filter { name ->
                (bowlerLegalBalls[name] ?: 0) > 0 ||
                    (bowlerManualOvers[name] ?: 0) > 0 ||
                    (bowlerWides[name] ?: 0) > 0 ||
                    (bowlerNoBalls[name] ?: 0) > 0 ||
                    name == currentBowler
            }
            .map { name ->
                BowlerStats(
                    name = name,
                    legalBalls = bowlerLegalBalls[name] ?: 0,
                    completedOversManual = bowlerManualOvers[name] ?: 0,
                    runsConceded = bowlerRuns[name] ?: 0,
                    wickets = bowlerWickets[name] ?: 0,
                    wides = bowlerWides[name] ?: 0,
                    noBalls = bowlerNoBalls[name] ?: 0,
                    maidens = bowlerMaidens[name] ?: 0,
                    dotBalls = bowlerDots[name] ?: 0
                )
            }

        val effectiveOvers = completedOvers.toDouble() + (ballsInCurrentOver.toDouble() / 6.0)
        val crr = if (effectiveOvers > 0.0) totalRuns.toDouble() / effectiveOvers else 0.0

        val oversFinished = completedOvers >= match.totalOvers
        val allOut = totalWickets >= maxWickets
        val targetReached = targetToChase != null && totalRuns >= targetToChase
        val isCompleted = isDeclared || oversFinished || allOut || targetReached

        val requiresNonStriker = teamSize > 1 && !isLastManActive
        val needsOpeningSelection = !isCompleted &&
            balls.isEmpty() &&
            (striker.isBlank() || (requiresNonStriker && nonStriker.isBlank()) || currentBowler.isBlank())

        val needsNewBowler = !isCompleted && !needsOpeningSelection && overJustEnded && currentBowler.isBlank()

        if (striker.isNotBlank() && batterOut[striker] == true && !isCompleted) {
            val replacement = battingRoster.firstOrNull { it != nonStriker && batterOut[it] != true }
            if (replacement != null) striker = replacement
        }

        val usedMasterOverNumbers = balls.filter { it.isMasterOver }.map { it.overNumber }.toSet()
        val currentOverHasMasterBall = currentOverBalls.any { it.isMasterOver }

        return InningsState(
            inningsNumber = inningsNumber,
            battingTeamName = battingTeamName,
            bowlingTeamName = bowlingTeamName,
            battingRoster = battingRoster,
            bowlingRoster = bowlingRoster,
            totalRuns = totalRuns,
            wickets = totalWickets,
            maxWickets = maxWickets,
            completedOvers = completedOvers,
            ballsInCurrentOver = ballsInCurrentOver,
            totalOversLimit = match.totalOvers,
            currentRunRate = crr,
            extras = ExtrasBreakdown(
                wides = widesTotal,
                noBalls = noBallsTotal,
                byes = byesTotal,
                legByes = legByesTotal,
                penalties = penaltyTotal
            ),
            totalFours = totalFours,
            totalSixes = totalSixes,
            batters = battersList,
            bowlers = bowlersList,
            fallOfWickets = fallOfWickets,
            oversHistory = oversHistory,
            currentOverBalls = currentOverBalls,
            striker = striker,
            nonStriker = nonStriker,
            currentBowler = currentBowler,
            previousOverBowler = previousOverBowler,
            isFreeHit = isFreeHit,
            isLastManActive = isLastManActive,
            isCompleted = isCompleted,
            needsNewBowler = needsNewBowler,
            needsOpeningSelection = needsOpeningSelection,
            totalBallsRecorded = balls.size,
            currentOverRuns = currentOverRuns,
            masterOversUsed = usedMasterOverNumbers.size,
            currentOverHasMasterBall = currentOverHasMasterBall
        )
    }

    private fun formatDismissal(type: WicketType, bowler: String, fielder: String): String {
        return when (type) {
            WicketType.BOWLED -> "b $bowler"
            WicketType.CAUGHT -> if (fielder.isNotBlank()) "c $fielder b $bowler" else "c & b $bowler"
            WicketType.ONE_HAND_CATCH -> if (fielder.isNotBlank()) "1H c $fielder b $bowler" else "1H c b $bowler"
            WicketType.RUN_OUT -> if (fielder.isNotBlank()) "run out ($fielder)" else "run out"
            WicketType.STUMPED -> if (fielder.isNotBlank()) "st $fielder b $bowler" else "st b $bowler"
            WicketType.HIT_WICKET -> "hit wkt b $bowler"
            WicketType.CAUGHT_AND_BOWLED -> "c & b $bowler"
            WicketType.RETIRED -> "retired out"
            WicketType.NONE -> "not out"
        }
    }

    private fun calculateMvpRankings(inn1: InningsState, inn2: InningsState?): List<MvpRankingEntry> {
        data class Candidate(
            val name: String,
            val team: String,
            var runs: Int = 0,
            var balls: Int = 0,
            var fours: Int = 0,
            var sixes: Int = 0,
            var isNotOut: Boolean = false,
            var didBat: Boolean = false,
            var wickets: Int = 0,
            var runsConceded: Int = 0,
            var maidens: Int = 0,
            var oversFormatted: String = "0.0",
            var overs: Double = 0.0,
            var didBowl: Boolean = false
        )

        val candidates = mutableMapOf<String, Candidate>()

        fun processInnings(inn: InningsState) {
            inn.batters.filter { it.didBat }.forEach { b ->
                val c = candidates.getOrPut(b.name) { Candidate(b.name, inn.battingTeamName) }
                c.runs += b.runs
                c.balls += b.ballsFaced
                c.fours += b.fours
                c.sixes += b.sixes
                c.isNotOut = !b.isOut
                c.didBat = true
            }
            inn.bowlers.forEach { bw ->
                if (bw.totalEffectiveOvers > 0.0 || bw.wickets > 0 || bw.runsConceded > 0) {
                    val c = candidates.getOrPut(bw.name) { Candidate(bw.name, inn.bowlingTeamName) }
                    c.wickets += bw.wickets
                    c.runsConceded += bw.runsConceded
                    c.maidens += bw.maidens
                    c.overs += bw.totalEffectiveOvers
                    c.oversFormatted = bw.oversFormatted
                    c.didBowl = true
                }
            }
        }

        processInnings(inn1)
        if (inn2 != null) processInnings(inn2)

        return candidates.values
            .map { c ->
                val battingImpact = (c.runs * 0.10) + (c.fours * 0.15) + (c.sixes * 0.30) +
                    if (c.balls >= 6) ((c.runs * 100.0 / c.balls) - 100.0).coerceIn(-30.0, 100.0) * 0.01 else 0.0
                val economyBonus = if (c.overs >= 1.0) {
                    val eco = c.runsConceded / c.overs
                    ((9.0 - eco).coerceIn(-4.0, 8.0)) * 0.25
                } else 0.0
                val bowlingImpact = (c.wickets * 2.25) + (c.maidens * 0.75) + economyBonus
                val rating = (battingImpact + bowlingImpact).coerceAtLeast(0.0)

                val parts = mutableListOf<String>()
                if (c.didBat) parts.add("${c.runs}${if (c.isNotOut) "*" else ""}(${c.balls})")
                if (c.didBowl) parts.add("${c.wickets}/${c.runsConceded}")
                val summary = if (parts.isEmpty()) "Match impact" else parts.joinToString(" • ")

                Triple(c, rating, summary)
            }
            .sortedByDescending { it.second }
            .mapIndexed { idx, (c, rating, summary) ->
                MvpRankingEntry(
                    rank = idx + 1,
                    playerName = c.name,
                    teamName = c.team,
                    runs = c.runs,
                    ballsFaced = c.balls,
                    fours = c.fours,
                    sixes = c.sixes,
                    isNotOut = c.isNotOut,
                    didBat = c.didBat,
                    wickets = c.wickets,
                    runsConceded = c.runsConceded,
                    maidens = c.maidens,
                    oversFormatted = c.oversFormatted,
                    didBowl = c.didBowl,
                    rating = rating,
                    summaryLine = summary
                )
            }
    }

    fun computeCareerStats(
        profiles: List<PlayerProfileEntity>,
        snapshots: List<MatchSnapshot>
    ): List<PlayerCareerStats> {
        val chronological = snapshots.sortedBy { it.match.createdAt }
        return profiles.map { profile ->
            val key = profile.name.trim().lowercase(Locale.getDefault())
            var matchesPlayed = 0
            var totalRuns = 0
            var totalBalls = 0
            var totalFours = 0
            var totalSixes = 0
            var highestScore = 0
            var dismissals = 0
            var totalWickets = 0
            var totalRunsConceded = 0
            var totalOversBowled = 0.0
            var masterOverRuns = 0
            var catches = 0
            var runOuts = 0
            var stumpings = 0
            var mvpCount = 0
            val teamCounts = mutableMapOf<String, Int>()
            val inningsScores = mutableListOf<Pair<Int, Boolean>>()

            chronological.forEach { snap ->
                var appearedInMatch = false
                if (snap.mvp?.playerName?.trim()?.lowercase(Locale.getDefault()) == key) {
                    mvpCount += 1
                }
                listOfNotNull(snap.innings1, snap.innings2).forEach { inn ->
                    val batter = inn.batters.firstOrNull {
                        it.didBat && it.name.trim().lowercase(Locale.getDefault()) == key
                    }
                    if (batter != null) {
                        appearedInMatch = true
                        totalRuns += batter.runs
                        totalBalls += batter.ballsFaced
                        totalFours += batter.fours
                        totalSixes += batter.sixes
                        if (batter.isOut) dismissals += 1
                        if (batter.runs > highestScore) highestScore = batter.runs
                        inningsScores.add(batter.runs to !batter.isOut)
                        teamCounts[inn.battingTeamName] = (teamCounts[inn.battingTeamName] ?: 0) + 1
                    }

                    val bowler = inn.bowlers.firstOrNull {
                        it.name.trim().lowercase(Locale.getDefault()) == key && it.totalEffectiveOvers > 0.0
                    }
                    if (bowler != null) {
                        appearedInMatch = true
                        totalWickets += bowler.wickets
                        totalRunsConceded += bowler.runsConceded
                        totalOversBowled += bowler.totalEffectiveOvers
                        teamCounts[inn.bowlingTeamName] = (teamCounts[inn.bowlingTeamName] ?: 0) + 1
                    }

                    val allInnBalls = inn.oversHistory.flatMap { it.balls } + inn.currentOverBalls
                    val mult = snap.match.masterOverRunMultiplier.coerceIn(1, 5)
                    allInnBalls.forEach { ball ->
                        val extra = ExtraType.fromCode(ball.extraType)
                        if (ball.isMasterOver &&
                            ball.strikerName.trim().lowercase(Locale.getDefault()) == key &&
                            (extra == ExtraType.NONE || extra == ExtraType.NO_BALL)
                        ) {
                            masterOverRuns += ball.runsScored * mult
                        }
                        if (ball.isWicket && ball.fielderName.trim().lowercase(Locale.getDefault()) == key) {
                            when (WicketType.fromCode(ball.wicketType)) {
                                WicketType.CAUGHT, WicketType.ONE_HAND_CATCH -> catches += 1
                                WicketType.RUN_OUT -> runOuts += 1
                                WicketType.STUMPED -> stumpings += 1
                                else -> Unit
                            }
                        } else if (ball.isWicket &&
                            WicketType.fromCode(ball.wicketType) == WicketType.CAUGHT_AND_BOWLED &&
                            ball.bowlerName.trim().lowercase(Locale.getDefault()) == key
                        ) {
                            catches += 1
                        }
                    }
                }
                if (appearedInMatch) matchesPlayed += 1
            }

            PlayerCareerStats(
                profile = profile,
                matchesPlayed = matchesPlayed,
                totalRuns = totalRuns,
                totalBallsFaced = totalBalls,
                totalFours = totalFours,
                totalSixes = totalSixes,
                highestScore = highestScore,
                totalWickets = totalWickets,
                totalRunsConceded = totalRunsConceded,
                totalOversBowled = totalOversBowled,
                dismissals = dismissals,
                masterOverRuns = masterOverRuns,
                catches = catches,
                runOuts = runOuts,
                stumpings = stumpings,
                mvpCount = mvpCount,
                primaryTeamName = teamCounts.maxByOrNull { it.value }?.key.orEmpty(),
                recentInnings = inningsScores.takeLast(6)
            )
        }
    }

    fun computeTurfRecords(snapshots: List<MatchSnapshot>): TurfRecords {
        if (snapshots.isEmpty()) return TurfRecords()

        var bestTeamRuns = Int.MIN_VALUE
        var bestTeamLabel = "—"
        val runsByPlayer = mutableMapOf<String, Int>()
        val wicketsByPlayer = mutableMapOf<String, Int>()
        var totalSixes = 0
        var totalFours = 0

        snapshots.forEach { snap ->
            listOfNotNull(snap.innings1, snap.innings2).forEach { inn ->
                totalSixes += inn.totalSixes
                totalFours += inn.totalFours
                if (inn.totalRuns > bestTeamRuns) {
                    bestTeamRuns = inn.totalRuns
                    bestTeamLabel = "${inn.totalRuns}/${inn.wickets} (${inn.battingTeamName})"
                }
                inn.batters.filter { it.didBat }.forEach { b ->
                    runsByPlayer[b.name] = (runsByPlayer[b.name] ?: 0) + b.runs
                }
                inn.bowlers.forEach { bw ->
                    wicketsByPlayer[bw.name] = (wicketsByPlayer[bw.name] ?: 0) + bw.wickets
                }
            }
        }

        val topBatter = runsByPlayer.maxByOrNull { it.value }
        val topBowler = wicketsByPlayer.maxByOrNull { it.value }

        return TurfRecords(
            totalMatches = snapshots.size,
            completedMatches = snapshots.count { it.isMatchOver },
            highestTeamScore = if (bestTeamRuns > Int.MIN_VALUE) bestTeamLabel else "—",
            topRunScorer = if (topBatter != null && topBatter.value > 0) "${topBatter.key} (${topBatter.value})" else "—",
            topWicketTaker = if (topBowler != null && topBowler.value > 0) "${topBowler.key} (${topBowler.value}W)" else "—",
            totalSixesHit = totalSixes,
            totalFoursHit = totalFours
        )
    }

    fun formatBallPill(ball: BallEntity, masterOverWicketPenalty: Int = -10): String {
        if (ball.isManualOverAdvance || ball.extraType == ExtraType.MANUAL_OVER.code) return "OV"
        val extra = ExtraType.fromCode(ball.extraType)
        val wicketType = WicketType.fromCode(ball.wicketType)
        return when {
            ball.isWicket && extra == ExtraType.NONE -> {
                when {
                    ball.isMasterOver && wicketType != WicketType.RETIRED && ball.runsScored == 0 && masterOverWicketPenalty != 0 ->
                        "W$masterOverWicketPenalty"
                    ball.runsScored > 0 -> "W+${ball.runsScored}"
                    else -> "W"
                }
            }
            ball.isWicket && extra == ExtraType.WIDE -> "W+WD"
            ball.isWicket && extra == ExtraType.NO_BALL -> "W+NB"
            extra == ExtraType.WIDE -> if (ball.runsScored > 0) "WD+${ball.runsScored}" else "WD"
            extra == ExtraType.NO_BALL -> if (ball.runsScored > 0) "NB+${ball.runsScored}" else "NB"
            extra == ExtraType.BYE -> "${ball.runsScored}B"
            extra == ExtraType.LEG_BYE -> "${ball.runsScored}LB"
            ball.runsScored == 0 -> "•"
            else -> ball.runsScored.toString()
        }
    }

    fun buildShareableSummary(snapshot: MatchSnapshot): String {
        val sb = StringBuilder()
        sb.appendLine("TURFBOX • BOX CRICKET SCORECARD")
        sb.appendLine("${snapshot.match.teamAName} vs ${snapshot.match.teamBName} (${snapshot.match.totalOvers} Overs)")
        sb.appendLine("--------------------------------")
        sb.appendLine(snapshot.resultText)
        sb.appendLine()

        fun appendInnings(inn: InningsState) {
            sb.appendLine("${inn.battingTeamName}: ${inn.totalRuns}/${inn.wickets} (${inn.oversFormatted}/${inn.totalOversLimit} ov) | CRR ${String.format(Locale.US, "%.2f", inn.currentRunRate)}")
            sb.appendLine("4s: ${inn.totalFours} | 6s: ${inn.totalSixes} | Extras: ${inn.extras.total}")
            val topBatters = inn.batters.filter { it.didBat }.sortedByDescending { it.runs }.take(3)
            topBatters.forEach { b ->
                sb.appendLine("  ${b.name}: ${b.runs}(${b.ballsFaced}) [4s:${b.fours}, 6s:${b.sixes}]")
            }
            val topBowlers = inn.bowlers.filter { it.totalEffectiveOvers > 0.0 }
                .sortedWith(compareByDescending<BowlerStats> { it.wickets }.thenBy { it.economyRate })
                .take(3)
            topBowlers.forEach { bw ->
                sb.appendLine("  ${bw.name}: ${bw.wickets}/${bw.runsConceded} (${bw.oversFormatted} ov, Econ ${String.format(Locale.US, "%.2f", bw.economyRate)})")
            }
            sb.appendLine()
        }

        appendInnings(snapshot.innings1)
        snapshot.innings2?.let { appendInnings(it) }
        snapshot.mvp?.let {
            sb.appendLine("MVP: ${it.playerName} (${it.teamName}) - ${it.summaryLine}")
        }
        return sb.toString().trim()
    }

    fun computeTournamentSnapshot(
        tournament: TournamentEntity,
        matches: List<MatchSnapshot>
    ): TournamentSnapshot {
        val teams = RosterSerializer.deserialize(tournament.teamNamesSerialized)

        data class Acc(
            var played: Int = 0,
            var won: Int = 0,
            var lost: Int = 0,
            var tied: Int = 0,
            var points: Int = 0,
            var runsFor: Int = 0,
            var oversFor: Double = 0.0,
            var runsAgainst: Int = 0,
            var oversAgainst: Double = 0.0
        )

        val tableMap = linkedMapOf<String, Acc>()
        teams.forEach { tableMap[it] = Acc() }

        matches.filter { it.isMatchOver && it.innings2 != null }.forEach { snap ->
            val inn1 = snap.innings1
            val inn2 = snap.innings2!!
            val t1 = tableMap.getOrPut(inn1.battingTeamName) { Acc() }
            val t2 = tableMap.getOrPut(inn2.battingTeamName) { Acc() }

            t1.played += 1
            t2.played += 1

            val t1OversFaced = if (inn1.wickets >= inn1.maxWickets) {
                inn1.totalOversLimit.toDouble()
            } else {
                (inn1.completedOvers + inn1.ballsInCurrentOver / 6.0).coerceAtLeast(1.0 / 6.0)
            }
            val t2OversFaced = if (inn2.wickets >= inn2.maxWickets) {
                inn2.totalOversLimit.toDouble()
            } else {
                (inn2.completedOvers + inn2.ballsInCurrentOver / 6.0).coerceAtLeast(1.0 / 6.0)
            }

            t1.runsFor += inn1.totalRuns
            t1.oversFor += t1OversFaced
            t1.runsAgainst += inn2.totalRuns
            t1.oversAgainst += t2OversFaced

            t2.runsFor += inn2.totalRuns
            t2.oversFor += t2OversFaced
            t2.runsAgainst += inn1.totalRuns
            t2.oversAgainst += t1OversFaced

            when {
                inn1.totalRuns > inn2.totalRuns -> {
                    t1.won += 1
                    t1.points += 2
                    t2.lost += 1
                }
                inn2.totalRuns > inn1.totalRuns -> {
                    t2.won += 1
                    t2.points += 2
                    t1.lost += 1
                }
                else -> {
                    t1.tied += 1
                    t2.tied += 1
                    t1.points += 1
                    t2.points += 1
                }
            }
        }

        val sortedRows = tableMap.entries.map { (team, acc) ->
            val forRate = if (acc.oversFor > 0.0) acc.runsFor / acc.oversFor else 0.0
            val againstRate = if (acc.oversAgainst > 0.0) acc.runsAgainst / acc.oversAgainst else 0.0
            PointsTableRow(
                teamName = team,
                played = acc.played,
                won = acc.won,
                lost = acc.lost,
                tied = acc.tied,
                points = acc.points,
                netRunRate = forRate - againstRate
            )
        }
            .sortedWith(compareByDescending<PointsTableRow> { it.points }.thenByDescending { it.netRunRate }.thenByDescending { it.won })
            .mapIndexed { idx, row -> row.copy(rank = idx + 1) }

        return TournamentSnapshot(
            tournament = tournament,
            teams = teams,
            matches = matches,
            pointsTable = sortedRows
        )
    }
}
