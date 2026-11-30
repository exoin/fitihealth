package com.fiti.health.sensing.storage

/**
 * Pure-Kotlin rolling local retention calculation aligned with the personal baseline window.
 *
 * Rows with `epochDay < retentionCutoffEpochDay(todayEpochDay, windowDays)` are eligible for
 * pruning, retaining `windowDays + 1` inclusive epoch days `[todayEpochDay - windowDays .. todayEpochDay]`
 * so the full `windowDays`-day historical baseline `[t - windowDays .. t - 1]` plus day `t` itself
 * remain available.
 */
object RetentionPolicy {
    const val DEFAULT_RETENTION_WINDOW_DAYS: Long = 14L

    fun retentionCutoffEpochDay(
        todayEpochDay: Long,
        windowDays: Long = DEFAULT_RETENTION_WINDOW_DAYS,
    ): Long {
        require(windowDays >= 1L) { "Retention window must be at least 1 day, got $windowDays." }
        return todayEpochDay - windowDays
    }
}
