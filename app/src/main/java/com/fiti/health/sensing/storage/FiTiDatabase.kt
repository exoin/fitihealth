package com.fiti.health.sensing.storage

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Encrypted local Room database for FiTi Health (M2).
 *
 * Attached to `net.zetetic:sqlcipher-android:4.20.0` via `SupportOpenHelperFactory` inside
 * [DatabaseSessionManager].
 *
 * Official API source: https://developer.android.com/reference/androidx/room/RoomDatabase
 */
@Database(
    entities = [DailyFeatureEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class FiTiDatabase : RoomDatabase() {
    abstract fun dailyFeatureDao(): DailyFeatureDao
}
