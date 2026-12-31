package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "player_profiles")
data class PlayerProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val preferredBattingOrder: String = "Top Order (1-3)",
    val battingPosition: Int = 1,
    val bowlingStyle: String = "Fast",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_teams")
data class SavedTeamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val captainName: String = "",
    val playersSerialized: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tournaments")
data class TournamentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val season: String = "Season 1",
    val format: String = "League", // League, Knockout
    val totalOvers: Int = 6,
    val playersPerTeam: Int = 6,
    val teamNamesSerialized: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "matches")
data class MatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val teamAName: String,
    val teamBName: String,
    val teamAPlayersSerialized: String,
    val teamBPlayersSerialized: String,
    val totalOvers: Int,
    val playersPerTeam: Int,
    val tossWinner: String, // "A" or "B"
    val tossDecision: String, // "BAT" or "BOWL"
    val lastManStanding: Boolean = true,
    val wideRunValue: Int = 1,
    val noBallRunValue: Int = 1,
    val reballOnWide: Boolean = true,
    val reballOnNoBall: Boolean = true,
    val wicketPenaltyRuns: Int = 0,
    val status: String = "IN_PROGRESS", // SCHEDULED, IN_PROGRESS, INNINGS_BREAK, COMPLETED
    val currentInnings: Int = 1,
    val inn1Opener1: String = "",
    val inn1Opener2: String = "",
    val inn1OpeningBowler: String = "",
    val inn2Opener1: String = "",
    val inn2Opener2: String = "",
    val inn2OpeningBowler: String = "",
    val activeStriker: String = "",
    val activeNonStriker: String = "",
    val activeBowler: String = "",
    val inn1Declared: Boolean = false,
    val inn2Declared: Boolean = false,
    val venue: String = "Box Cricket Turf",
    val ballType: String = "Tennis Ball",
    val matchType: String = "Box Cricket",
    val groundSize: String = "Small (Indoor)",
    val enableMasterOver: Boolean = false,
    val masterOversPerInnings: Int = 0, // 0 = not selected, 1 or 2 = allowed master overs per innings
    val masterOverRunMultiplier: Int = 2, // 1, 2, or 3 (default 2X)
    val masterOverWicketPenalty: Int = -10, // runs deducted on wicket in master over (default -10)
    val masterOverDoubleExtras: Boolean = true, // whether extras also multiply in master over
    val allowRetire: Boolean = true,
    val matchTitle: String = "",
    val tournamentId: Long? = null,
    val masterOverActiveInCurrentOver: Boolean = false,
    val resultSummary: String = "",
    val teamACaptain: String = "",
    val teamBCaptain: String = "",
    val isDeleted: Boolean = false,
    val deletedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "balls",
    foreignKeys = [
        ForeignKey(
            entity = MatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["matchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["matchId", "inningsNumber", "sequenceNumber"])]
)
data class BallEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val matchId: Long,
    val inningsNumber: Int,
    val sequenceNumber: Int,
    val overNumber: Int,
    val ballInOver: Int,
    val strikerName: String,
    val nonStrikerName: String,
    val bowlerName: String,
    val runsScored: Int,
    val extraRuns: Int,
    val extraType: String, // NONE, WIDE, NO_BALL, BYE, LEG_BYE, MANUAL_OVER
    val isLegalDelivery: Boolean,
    val isManualOverAdvance: Boolean = false,
    val isMasterOver: Boolean = false,
    val isWicket: Boolean,
    val wicketType: String,
    val dismissedBatterName: String = "",
    val fielderName: String = "",
    val afterStrikerName: String,
    val afterNonStrikerName: String,
    val afterBowlerName: String,
    val timestamp: Long = System.currentTimeMillis(),
    val shotZone: Int = -1 // wagon wheel: 0..7 clockwise from straight (0 = straight), -1 = not recorded
)

object RosterSerializer {
    private const val DELIMITER = "|||"

    fun serialize(players: List<String>): String =
        players.map { it.trim() }.filter { it.isNotEmpty() }.joinToString(DELIMITER)

    fun deserialize(raw: String): List<String> =
        if (raw.isBlank()) emptyList() else raw.split(DELIMITER).map { it.trim() }.filter { it.isNotEmpty() }

    /** Names in [after] that [before] doesn't have, ignoring case. */
    fun added(before: String, after: String): List<String> {
        val had = deserialize(before).map { it.lowercase() }.toSet()
        return deserialize(after).filter { it.lowercase() !in had }.distinctBy { it.lowercase() }
    }
}
