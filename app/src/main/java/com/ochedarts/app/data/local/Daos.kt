package com.ochedarts.app.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerDao {
    @Query("SELECT * FROM players WHERE isArchived = 0 ORDER BY name COLLATE NOCASE ASC")
    fun observeActivePlayers(): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players ORDER BY name COLLATE NOCASE ASC")
    fun observeAllPlayers(): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players WHERE id = :id")
    suspend fun getById(id: Long): PlayerEntity?

    @Query("SELECT COUNT(*) FROM players")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(player: PlayerEntity): Long

    @Update
    suspend fun update(player: PlayerEntity)

    @Query("UPDATE players SET isArchived = 1 WHERE id = :id")
    suspend fun archive(id: Long)

    @Query("DELETE FROM players WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM matches WHERE player1Id = :playerId OR player2Id = :playerId")
    suspend fun matchCountForPlayer(playerId: Long): Int
}

@Dao
interface MatchDao {
    @Query("SELECT * FROM matches ORDER BY startedAt DESC")
    fun observeAllMatches(): Flow<List<MatchEntity>>

    @Query("SELECT * FROM matches WHERE isCompleted = 0 ORDER BY startedAt DESC LIMIT 1")
    fun observeLatestIncompleteMatch(): Flow<MatchEntity?>

    @Query("SELECT * FROM matches WHERE id = :matchId")
    suspend fun getById(matchId: Long): MatchEntity?

    @Insert
    suspend fun insert(match: MatchEntity): Long

    @Update
    suspend fun update(match: MatchEntity)

    @Query("DELETE FROM matches WHERE id = :matchId")
    suspend fun deleteById(matchId: Long)
}

@Dao
interface VisitDao {
    @Query("SELECT * FROM visits ORDER BY matchId ASC, visitIndex ASC")
    fun observeAllVisits(): Flow<List<VisitEntity>>

    @Query("SELECT * FROM visits WHERE matchId = :matchId ORDER BY visitIndex ASC")
    suspend fun getVisitsForMatch(matchId: Long): List<VisitEntity>

    @Insert
    suspend fun insert(visit: VisitEntity): Long

    @Insert
    suspend fun insertAll(visits: List<VisitEntity>)

    @Query("DELETE FROM visits WHERE matchId = :matchId")
    suspend fun deleteVisitsForMatch(matchId: Long)

    @Query("DELETE FROM visits WHERE matchId = :matchId AND visitIndex = (SELECT MAX(visitIndex) FROM visits WHERE matchId = :matchId)")
    suspend fun deleteLastVisit(matchId: Long)
}
