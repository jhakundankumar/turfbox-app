package com.example.data.local

import org.json.JSONArray
import org.json.JSONObject

object BackupManager {

    fun exportToJson(
        profiles: List<PlayerProfileEntity>,
        teams: List<SavedTeamEntity>,
        tournaments: List<TournamentEntity>,
        matches: List<MatchEntity>,
        balls: List<BallEntity>
    ): String {
        val root = JSONObject()
        root.put("app", "TurfBox")
        root.put("version", 2)
        root.put("exportedAt", System.currentTimeMillis())

        val profilesArr = JSONArray()
        profiles.forEach { p ->
            profilesArr.put(
                JSONObject().apply {
                    put("name", p.name)
                    put("preferredBattingOrder", p.preferredBattingOrder)
                    put("battingPosition", p.battingPosition)
                    put("bowlingStyle", p.bowlingStyle)
                    put("createdAt", p.createdAt)
                }
            )
        }
        root.put("profiles", profilesArr)

        val teamsArr = JSONArray()
        teams.forEach { t ->
            teamsArr.put(
                JSONObject().apply {
                    put("name", t.name)
                    put("captainName", t.captainName)
                    put("playersSerialized", t.playersSerialized)
                    put("createdAt", t.createdAt)
                }
            )
        }
        root.put("teams", teamsArr)

        val tournamentsArr = JSONArray()
        tournaments.forEach { tr ->
            tournamentsArr.put(
                JSONObject().apply {
                    put("oldId", tr.id)
                    put("name", tr.name)
                    put("season", tr.season)
                    put("format", tr.format)
                    put("totalOvers", tr.totalOvers)
                    put("playersPerTeam", tr.playersPerTeam)
                    put("teamNamesSerialized", tr.teamNamesSerialized)
                    put("createdAt", tr.createdAt)
                }
            )
        }
        root.put("tournaments", tournamentsArr)

        val matchesArr = JSONArray()
        matches.forEach { m ->
            matchesArr.put(
                JSONObject().apply {
                    put("oldId", m.id)
                    put("teamAName", m.teamAName)
                    put("teamBName", m.teamBName)
                    put("teamAPlayersSerialized", m.teamAPlayersSerialized)
                    put("teamBPlayersSerialized", m.teamBPlayersSerialized)
                    put("totalOvers", m.totalOvers)
                    put("playersPerTeam", m.playersPerTeam)
                    put("tossWinner", m.tossWinner)
                    put("tossDecision", m.tossDecision)
                    put("lastManStanding", m.lastManStanding)
                    put("wideRunValue", m.wideRunValue)
                    put("noBallRunValue", m.noBallRunValue)
                    put("reballOnWide", m.reballOnWide)
                    put("reballOnNoBall", m.reballOnNoBall)
                    put("wicketPenaltyRuns", m.wicketPenaltyRuns)
                    put("status", m.status)
                    put("currentInnings", m.currentInnings)
                    put("inn1Opener1", m.inn1Opener1)
                    put("inn1Opener2", m.inn1Opener2)
                    put("inn1OpeningBowler", m.inn1OpeningBowler)
                    put("inn2Opener1", m.inn2Opener1)
                    put("inn2Opener2", m.inn2Opener2)
                    put("inn2OpeningBowler", m.inn2OpeningBowler)
                    put("activeStriker", m.activeStriker)
                    put("activeNonStriker", m.activeNonStriker)
                    put("activeBowler", m.activeBowler)
                    put("inn1Declared", m.inn1Declared)
                    put("inn2Declared", m.inn2Declared)
                    put("venue", m.venue)
                    put("ballType", m.ballType)
                    put("matchType", m.matchType)
                    put("groundSize", m.groundSize)
                    put("enableMasterOver", m.enableMasterOver)
                    put("masterOversPerInnings", m.masterOversPerInnings)
                    put("masterOverRunMultiplier", m.masterOverRunMultiplier)
                    put("masterOverWicketPenalty", m.masterOverWicketPenalty)
                    put("masterOverDoubleExtras", m.masterOverDoubleExtras)
                    put("allowRetire", m.allowRetire)
                    put("matchTitle", m.matchTitle)
                    if (m.tournamentId != null) put("oldTournamentId", m.tournamentId)
                    put("masterOverActiveInCurrentOver", m.masterOverActiveInCurrentOver)
                    put("resultSummary", m.resultSummary)
                    put("createdAt", m.createdAt)
                    put("updatedAt", m.updatedAt)
                }
            )
        }
        root.put("matches", matchesArr)

        val ballsArr = JSONArray()
        balls.forEach { b ->
            ballsArr.put(
                JSONObject().apply {
                    put("oldMatchId", b.matchId)
                    put("inningsNumber", b.inningsNumber)
                    put("sequenceNumber", b.sequenceNumber)
                    put("overNumber", b.overNumber)
                    put("ballInOver", b.ballInOver)
                    put("strikerName", b.strikerName)
                    put("nonStrikerName", b.nonStrikerName)
                    put("bowlerName", b.bowlerName)
                    put("runsScored", b.runsScored)
                    put("extraRuns", b.extraRuns)
                    put("extraType", b.extraType)
                    put("isLegalDelivery", b.isLegalDelivery)
                    put("isManualOverAdvance", b.isManualOverAdvance)
                    put("isMasterOver", b.isMasterOver)
                    put("isWicket", b.isWicket)
                    put("wicketType", b.wicketType)
                    put("dismissedBatterName", b.dismissedBatterName)
                    put("fielderName", b.fielderName)
                    put("afterStrikerName", b.afterStrikerName)
                    put("afterNonStrikerName", b.afterNonStrikerName)
                    put("afterBowlerName", b.afterBowlerName)
                    put("timestamp", b.timestamp)
                    put("shotZone", b.shotZone)
                }
            )
        }
        root.put("balls", ballsArr)

        return root.toString(2)
    }

    data class ParsedBackup(
        val profiles: List<PlayerProfileEntity>,
        val teams: List<SavedTeamEntity>,
        val tournaments: List<Pair<Long, TournamentEntity>>,
        val matches: List<Triple<Long, Long?, MatchEntity>>,
        val balls: List<Pair<Long, BallEntity>>
    )

    fun parseBackupJson(raw: String): ParsedBackup {
        val root = JSONObject(raw)

        val profiles = mutableListOf<PlayerProfileEntity>()
        root.optJSONArray("profiles")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                profiles.add(
                    PlayerProfileEntity(
                        name = o.getString("name"),
                        preferredBattingOrder = o.optString("preferredBattingOrder", "Top Order (1-3)"),
                        battingPosition = o.optInt("battingPosition", 1),
                        bowlingStyle = o.optString("bowlingStyle", "Fast"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val teams = mutableListOf<SavedTeamEntity>()
        root.optJSONArray("teams")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                teams.add(
                    SavedTeamEntity(
                        name = o.getString("name"),
                        captainName = o.optString("captainName", ""),
                        playersSerialized = o.optString("playersSerialized", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val tournaments = mutableListOf<Pair<Long, TournamentEntity>>()
        root.optJSONArray("tournaments")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val oldId = o.optLong("oldId", i.toLong() + 1)
                tournaments.add(
                    oldId to TournamentEntity(
                        name = o.getString("name"),
                        season = o.optString("season", "Season 1"),
                        format = o.optString("format", "League"),
                        totalOvers = o.optInt("totalOvers", 6),
                        playersPerTeam = o.optInt("playersPerTeam", 6),
                        teamNamesSerialized = o.optString("teamNamesSerialized", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val matches = mutableListOf<Triple<Long, Long?, MatchEntity>>()
        root.optJSONArray("matches")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val oldId = o.optLong("oldId", i.toLong() + 1)
                val oldTournamentId = if (o.has("oldTournamentId")) o.optLong("oldTournamentId") else null
                matches.add(
                    Triple(
                        oldId,
                        oldTournamentId,
                        MatchEntity(
                            teamAName = o.getString("teamAName"),
                            teamBName = o.getString("teamBName"),
                            teamAPlayersSerialized = o.optString("teamAPlayersSerialized", ""),
                            teamBPlayersSerialized = o.optString("teamBPlayersSerialized", ""),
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
                            inn1Opener1 = o.optString("inn1Opener1", ""),
                            inn1Opener2 = o.optString("inn1Opener2", ""),
                            inn1OpeningBowler = o.optString("inn1OpeningBowler", ""),
                            inn2Opener1 = o.optString("inn2Opener1", ""),
                            inn2Opener2 = o.optString("inn2Opener2", ""),
                            inn2OpeningBowler = o.optString("inn2OpeningBowler", ""),
                            activeStriker = o.optString("activeStriker", ""),
                            activeNonStriker = o.optString("activeNonStriker", ""),
                            activeBowler = o.optString("activeBowler", ""),
                            inn1Declared = o.optBoolean("inn1Declared", false),
                            inn2Declared = o.optBoolean("inn2Declared", false),
                            venue = o.optString("venue", "Box Cricket Turf"),
                            ballType = o.optString("ballType", "Tennis Ball"),
                            matchType = o.optString("matchType", "Box Cricket"),
                            groundSize = o.optString("groundSize", "Small (Indoor)"),
                            enableMasterOver = o.optBoolean("enableMasterOver", false),
                            masterOversPerInnings = o.optInt("masterOversPerInnings", if (o.optBoolean("enableMasterOver", false)) 1 else 0),
                            masterOverRunMultiplier = o.optInt("masterOverRunMultiplier", 2).coerceIn(1, 5),
                            masterOverWicketPenalty = o.optInt("masterOverWicketPenalty", -10),
                            masterOverDoubleExtras = o.optBoolean("masterOverDoubleExtras", true),
                            allowRetire = o.optBoolean("allowRetire", true),
                            matchTitle = o.optString("matchTitle", ""),
                            masterOverActiveInCurrentOver = o.optBoolean("masterOverActiveInCurrentOver", false),
                            resultSummary = o.optString("resultSummary", ""),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                )
            }
        }

        val balls = mutableListOf<Pair<Long, BallEntity>>()
        root.optJSONArray("balls")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val oldMatchId = o.getLong("oldMatchId")
                balls.add(
                    oldMatchId to BallEntity(
                        matchId = 0L,
                        inningsNumber = o.optInt("inningsNumber", 1),
                        sequenceNumber = o.optInt("sequenceNumber", i + 1),
                        overNumber = o.optInt("overNumber", 0),
                        ballInOver = o.optInt("ballInOver", 1),
                        strikerName = o.optString("strikerName", ""),
                        nonStrikerName = o.optString("nonStrikerName", ""),
                        bowlerName = o.optString("bowlerName", ""),
                        runsScored = o.optInt("runsScored", 0),
                        extraRuns = o.optInt("extraRuns", 0),
                        extraType = o.optString("extraType", "NONE"),
                        isLegalDelivery = o.optBoolean("isLegalDelivery", true),
                        isManualOverAdvance = o.optBoolean("isManualOverAdvance", false),
                        isMasterOver = o.optBoolean("isMasterOver", false),
                        isWicket = o.optBoolean("isWicket", false),
                        wicketType = o.optString("wicketType", "NONE"),
                        dismissedBatterName = o.optString("dismissedBatterName", ""),
                        fielderName = o.optString("fielderName", ""),
                        afterStrikerName = o.optString("afterStrikerName", ""),
                        afterNonStrikerName = o.optString("afterNonStrikerName", ""),
                        afterBowlerName = o.optString("afterBowlerName", ""),
                        timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                        shotZone = o.optInt("shotZone", -1)
                    )
                )
            }
        }

        return ParsedBackup(profiles, teams, tournaments, matches, balls)
    }
}
