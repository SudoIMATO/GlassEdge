package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TradeDao {
    @Query("SELECT * FROM trades WHERE isDeleted = 0 ORDER BY date DESC, entryTime DESC")
    fun observeActiveTrades(): Flow<List<TradeEntity>>

    @Query("SELECT * FROM trades ORDER BY date DESC, entryTime DESC")
    suspend fun getAllTradesSnapshot(): List<TradeEntity>

    @Query("SELECT * FROM trades WHERE id = :id LIMIT 1")
    suspend fun getTradeById(id: String): TradeEntity?

    @Query("SELECT * FROM trades WHERE id = :id LIMIT 1")
    fun observeTradeById(id: String): Flow<TradeEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrade(trade: TradeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrades(trades: List<TradeEntity>)

    @Query("UPDATE trades SET isDeleted = 1, updatedAtMs = :now WHERE id = :id")
    suspend fun softDeleteTrade(id: String, now: Long)

    @Query("DELETE FROM trades WHERE isDemo = 1")
    suspend fun clearDemoTrades()

    @Query("SELECT COUNT(*) FROM trades WHERE isDeleted = 0")
    suspend fun countActiveTrades(): Int
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM trading_settings WHERE id = 'default' LIMIT 1")
    fun observeSettings(): Flow<SettingsEntity?>

    @Query("SELECT * FROM trading_settings WHERE id = 'default' LIMIT 1")
    suspend fun getSettings(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: SettingsEntity)
}

@Dao
interface WeeklyReviewDao {
    @Query("SELECT * FROM weekly_reviews WHERE isDeleted = 0 ORDER BY weekStart DESC")
    fun observeReviews(): Flow<List<WeeklyReviewEntity>>

    @Query("SELECT * FROM weekly_reviews")
    suspend fun getAllReviewsSnapshot(): List<WeeklyReviewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReview(review: WeeklyReviewEntity)

    @Query("UPDATE weekly_reviews SET isDeleted = 1, updatedAtMs = :now WHERE id = :id")
    suspend fun softDeleteReview(id: String, now: Long)

    @Query("DELETE FROM weekly_reviews WHERE isDemo = 1")
    suspend fun clearDemoReviews()
}

@Dao
interface StrategyDocDao {
    @Query("SELECT * FROM strategy_docs")
    fun observeDocs(): Flow<List<StrategyDocEntity>>

    @Query("SELECT * FROM strategy_docs WHERE docKey = :key LIMIT 1")
    suspend fun getDoc(key: String): StrategyDocEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDoc(doc: StrategyDocEntity)
}

@Dao
interface ApprovalQueueDao {
    @Query("SELECT * FROM approval_queue WHERE resolved = 0 ORDER BY createdAtMs DESC")
    fun observePending(): Flow<List<ApprovalQueueEntity>>

    @Query("SELECT * FROM approval_queue WHERE resolved = 0")
    suspend fun getPendingSnapshot(): List<ApprovalQueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: ApprovalQueueEntity)

    @Query("UPDATE approval_queue SET resolved = 1 WHERE id = :id")
    suspend fun markResolved(id: String)

    @Query("DELETE FROM approval_queue WHERE entityId = :entityId AND gateType = :gateType")
    suspend fun clearByEntityAndGate(entityId: String, gateType: String)
}
