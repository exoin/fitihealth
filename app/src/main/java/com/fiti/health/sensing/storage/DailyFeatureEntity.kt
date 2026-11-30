package com.fiti.health.sensing.storage

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Minimal M2 local daily feature row stored in the encrypted Room database.
 *
 * Scope boundary: holds only the primary key and minimal nullable placeholder columns needed
 * to prove encrypted persistence, 14-day retention pruning, and Instant Wipe in M2.
 * No M3 baseline math or sensor collectors are included here.
 *
 * Official API source: https://developer.android.com/reference/androidx/room/Entity
 */
@Entity(tableName = "daily_feature_rows")
data class DailyFeatureEntity(
    @PrimaryKey
    @ColumnInfo(name = "epoch_day")
    val epochDay: Long,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long,
    @ColumnInfo(name = "data_completeness")
    val dataCompleteness: Double? = null,
    @ColumnInfo(name = "ema_score")
    val emaScore: Int? = null,
    @ColumnInfo(name = "note_tag")
    val noteTag: String? = null,
)
