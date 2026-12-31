package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MatchDao {
    @Query("SELECT * FROM matches WHERE isDeleted = 0 ORDER BY updatedAt DESC")
    fun observeAllMatches(): Flow<List<MatchEntity>>

    @Query("SELECT * FROM matches WHERE isDeleted = 0 ORDER BY updatedAt DESC")
    suspend fun getAllMatchesOnce(): List<MatchEntity>

    @Query("SELECT * FROM matches WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun observeDeletedMatches(): Flow<List<MatchEntity>>

    @Query("SELECT * FROM matches WHERE isDeleted = 1")
    suspend fun getDeletedMatchesOnce(): List<MatchEntity>

    @Query("SELECT * FROM matches WHERE tournamentId = :tournamentId AND isDeleted = 0 ORDER BY id ASC")
    fun observeMatchesByTournament(tournamentId: Long): Flow<List<MatchEntity>>

    @Query("SELECT * FROM matches WHERE id = :matchId")
    fun observeMatch(matchId: Long): Flow<MatchEntity?>

    @Query("SELECT * FROM matches WHERE id = :matchId")
    suspend fun getMatchById(matchId: Long): MatchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(match: MatchEntity): Long

    @Update
    suspend fun updateMatch(match: MatchEntity)

    @Query("UPDATE matches SET isDeleted = 1, deletedAt = :deletedAt, updatedAt = :deletedAt WHERE id = :matchId")
    suspend fun softDeleteMatch(matchId: Long, deletedAt: Long)

    @Query("UPDATE matches SET isDeleted = 0, deletedAt = 0, updatedAt = :restoredAt WHERE id = :matchId")
    suspend fun restoreMatch(matchId: Long, restoredAt: Long)

    @Query("DELETE FROM matches WHERE id = :matchId")
    suspend fun deleteMatchById(matchId: Long)

    @Query("DELETE FROM matches WHERE isDeleted = 1")
    suspend fun emptyRecycleBin()

    @Query("DELETE FROM matches")
    suspend fun deleteAllMatches()

    @Query("SELECT * FROM balls WHERE matchId = :matchId ORDER BY inningsNumber ASC, sequenceNumber ASC")
    fun observeBallsForMatch(matchId: Long): Flow<List<BallEntity>>

    @Query("SELECT * FROM balls ORDER BY matchId ASC, inningsNumber ASC, sequenceNumber ASC")
    fun observeAllBalls(): Flow<List<BallEntity>>

    @Query("SELECT * FROM balls ORDER BY matchId ASC, inningsNumber ASC, sequenceNumber ASC")
    suspend fun getAllBallsOnce(): List<BallEntity>

    @Query("SELECT * FROM balls WHERE matchId = :matchId ORDER BY inningsNumber ASC, sequenceNumber ASC")
    suspend fun getBallsForMatch(matchId: Long): List<BallEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBall(ball: BallEntity): Long

    @Update
    suspend fun updateBalls(balls: List<BallEntity>)

    @Query("UPDATE balls SET shotZone = :zone WHERE id = :ballId")
    suspend fun setShotZone(ballId: Long, zone: Int)

    @Query("DELETE FROM balls WHERE id = :ballId")
    suspend fun deleteBallById(ballId: Long)

    @Query("DELETE FROM balls")
    suspend fun deleteAllBalls()
}

@Dao
interface PlayerProfileDao {
    @Query("SELECT * FROM player_profiles ORDER BY battingPosition ASC, name ASC")
    fun observeAllProfiles(): Flow<List<PlayerProfileEntity>>

    @Query("SELECT * FROM player_profiles ORDER BY battingPosition ASC, name ASC")
    suspend fun getAllProfilesOnce(): List<PlayerProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: PlayerProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: PlayerProfileEntity)

    @Query("DELETE FROM player_profiles WHERE id = :id")
    suspend fun deleteProfileById(id: Long)

    @Query("DELETE FROM player_profiles")
    suspend fun deleteAllProfiles()
}

@Dao
interface SavedTeamDao {
    @Query("SELECT * FROM saved_teams ORDER BY createdAt DESC")
    fun observeAllTeams(): Flow<List<SavedTeamEntity>>

    @Query("SELECT * FROM saved_teams ORDER BY createdAt DESC")
    suspend fun getAllTeamsOnce(): List<SavedTeamEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeam(team: SavedTeamEntity): Long

    @Update
    suspend fun updateTeam(team: SavedTeamEntity)

    @Query("DELETE FROM saved_teams WHERE id = :id")
    suspend fun deleteTeamById(id: Long)

    @Query("DELETE FROM saved_teams")
    suspend fun deleteAllTeams()
}

@Dao
interface TournamentDao {
    @Query("SELECT * FROM tournaments ORDER BY createdAt DESC")
    fun observeAllTournaments(): Flow<List<TournamentEntity>>

    @Query("SELECT * FROM tournaments ORDER BY createdAt DESC")
    suspend fun getAllTournamentsOnce(): List<TournamentEntity>

    @Query("SELECT * FROM tournaments WHERE id = :id")
    fun observeTournament(id: Long): Flow<TournamentEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTournament(tournament: TournamentEntity): Long

    @Query("DELETE FROM tournaments WHERE id = :id")
    suspend fun deleteTournamentById(id: Long)

    @Query("DELETE FROM tournaments")
    suspend fun deleteAllTournaments()
}
