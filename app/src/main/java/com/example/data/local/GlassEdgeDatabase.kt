package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TradeEntity::class,
        SettingsEntity::class,
        WeeklyReviewEntity::class,
        StrategyDocEntity::class,
        ApprovalQueueEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GlassEdgeDatabase : RoomDatabase() {
    abstract fun tradeDao(): TradeDao
    abstract fun settingsDao(): SettingsDao
    abstract fun weeklyReviewDao(): WeeklyReviewDao
    abstract fun strategyDocDao(): StrategyDocDao
    abstract fun approvalQueueDao(): ApprovalQueueDao

    companion object {
        @Volatile
        private var INSTANCE: GlassEdgeDatabase? = null

        fun getInstance(context: Context): GlassEdgeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GlassEdgeDatabase::class.java,
                    "glassedge.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
