package com.fiti.health.sensing.storage

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

/**
 * Minimal M2 DAO for [DailyFeatureEntity] supporting upsert, ordered reads, row count,
 * and 14-day rolling retention pruning.
 *
 * Official API source: https://developer.android.com/reference/androidx/room/Dao
 */
@Dao
interface DailyFeatureDao {
    @Upsert
    suspend fun upsert(row: DailyFeatureEntity)

    @Query("SELECT * FROM daily_feature_rows ORDER BY epoch_day ASC")
    suspend fun getAll(): List<DailyFeatureEntity>

    @Query("SELECT COUNT(*) FROM daily_feature_rows")
    suspend fun count(): Int

    @Query("DELETE FROM daily_feature_rows WHERE epoch_day < :cutoffEpochDay")
    suspend fun deleteOlderThan(cutoffEpochDay: Long): Int
}
