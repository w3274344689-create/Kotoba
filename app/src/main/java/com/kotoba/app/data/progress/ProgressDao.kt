package com.kotoba.app.data.progress

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {
    @Query("SELECT * FROM fsrs_card_states")
    fun observeAllStates(): Flow<List<FsrsCardEntity>>

    @Query("SELECT * FROM fsrs_card_states")
    suspend fun getAllStates(): List<FsrsCardEntity>

    @Query("SELECT * FROM fsrs_card_states WHERE card_id = :cardId LIMIT 1")
    suspend fun getState(cardId: String): FsrsCardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertState(entity: FsrsCardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStates(entities: List<FsrsCardEntity>)

    @Insert
    suspend fun insertReviewLog(log: ReviewLogEntity): Long

    @Query("DELETE FROM fsrs_card_states WHERE card_id = :cardId")
    suspend fun deleteState(cardId: String)

    @Query("DELETE FROM review_logs WHERE id = :logId")
    suspend fun deleteReviewLog(logId: Long)

    @Insert
    suspend fun insertReviewLogs(logs: List<ReviewLogEntity>)

    @Query("SELECT * FROM review_logs ORDER BY reviewed_at_epoch_ms DESC LIMIT 5000")
    suspend fun getRecentReviewLogs(): List<ReviewLogEntity>

    @Query("SELECT * FROM review_logs WHERE reviewed_at_epoch_ms >= :sinceEpochMs ORDER BY reviewed_at_epoch_ms DESC")
    fun observeLogsSince(sinceEpochMs: Long): Flow<List<ReviewLogEntity>>

    @Query("SELECT COUNT(*) FROM review_logs WHERE reviewed_at_epoch_ms >= :sinceEpochMs")
    fun observeReviewCountSince(sinceEpochMs: Long): Flow<Int>

    @Query("DELETE FROM review_logs WHERE reviewed_at_epoch_ms < :cutoffEpochMs")
    suspend fun pruneLogsOlderThan(cutoffEpochMs: Long): Int

    @Query(
        """
        DELETE FROM review_logs
        WHERE id NOT IN (
            SELECT id FROM review_logs
            ORDER BY reviewed_at_epoch_ms DESC
            LIMIT :maxRows
        )
        """
    )
    suspend fun pruneLogsExceedingLimit(maxRows: Int): Int
}
