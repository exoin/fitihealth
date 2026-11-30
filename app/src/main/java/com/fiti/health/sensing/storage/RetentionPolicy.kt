package com.fiti.health.sensing.storage

/**
 * Pure-Kotlin 14-day rolling local retention calculation.
 *
 * Rows with `epochDay < retentionCutoffEpochDay(todayEpochDay)` are eligible for pruning,
 * retaining exactly [windowDays] inclusive days ending on [todayEpochDay].
 */
object RetentionPolicy {
    const val DEFAULT_RETENTION_WINDOW_DAYS: Long = 14L

    fun retentionCutoffEpochDay(
        todayEpochDay: Long,
        windowDays: Long = DEFAULT_RETENTION_WINDOW_DAYS,
    ): Long {
        require(windowDays >= 1L) { "Retention window must be at least 1 day, got $windowDays." }
        return todayEpochDay - (windowDays - 1L)
    }
}
