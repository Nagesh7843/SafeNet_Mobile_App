package com.safenet.android.core.streak

import com.safenet.android.domain.model.SecurityEvent
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Persisted security event type constants stored in SQLite `SecurityEvent`.
 * Actual disables and unsuccessful disable attempts are stored as distinct types.
 */
object SecurityEventTypes {
    const val PROTECTION_ENABLED = "PROTECTION_ENABLED"
    const val PROTECTION_DISABLED = "PROTECTION_DISABLED"
    const val DISABLE_ATTEMPT = "DISABLE_ATTEMPT"
    const val ANTI_UNINSTALL_TAMPER_BLOCKED = "ANTI_UNINSTALL_TAMPER_BLOCKED"

    fun isActualDisable(eventType: String): Boolean {
        return eventType == PROTECTION_DISABLED
    }

    fun isDisableAttempt(eventType: String): Boolean {
        return eventType == DISABLE_ATTEMPT || eventType == ANTI_UNINSTALL_TAMPER_BLOCKED
    }
}

enum class HeatmapDayStatus {
    MAINTAINED,
    AT_RISK,
    UNTRACKED
}

data class HeatmapDayCell(
    val dayIndex: Int,
    val dayStartMs: Long,
    val dateLabel: String,
    val status: HeatmapDayStatus,
    val reason: String
)

data class ProtectionStreakSummary(
    val cells: List<HeatmapDayCell>,
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val protectedDaysCount: Int
)

object ProtectionStreakHeatmapCalculator {

    const val DEFAULT_WINDOW_DAYS = 60

    fun buildHeatmap(
        events: List<SecurityEvent>,
        isLockOrProtectionCurrentlyEnabled: Boolean,
        windowDays: Int = DEFAULT_WINDOW_DAYS,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.getDefault()
    ): ProtectionStreakSummary {
        val totalDays = windowDays.coerceAtLeast(1)
        val sortedEvents = events.sortedBy { it.timestamp }

        val todayStartCal = Calendar.getInstance(timeZone, locale).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStartMs = todayStartCal.timeInMillis

        val windowStartCal = (todayStartCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -(totalDays - 1))
        }
        val windowStartMs = windowStartCal.timeInMillis

        // Build exact day boundaries [dayStart, dayEnd) across all days in window
        val dayBoundaries = ArrayList<Pair<Long, Long>>(totalDays)
        val cursorCal = windowStartCal.clone() as Calendar
        repeat(totalDays) {
            val start = cursorCal.timeInMillis
            cursorCal.add(Calendar.DAY_OF_YEAR, 1)
            val end = cursorCal.timeInMillis
            dayBoundaries.add(start to end)
        }

        // Determine state carried into the start of the window from earlier events
        var statePriorToWindowEnabled = false
        for (event in sortedEvents) {
            if (event.timestamp >= windowStartMs) break
            when {
                event.eventType == SecurityEventTypes.PROTECTION_ENABLED -> statePriorToWindowEnabled = true
                SecurityEventTypes.isActualDisable(event.eventType) -> statePriorToWindowEnabled = false
            }
        }

        val formatter = SimpleDateFormat("MMM d, yyyy", locale).apply {
            this.timeZone = timeZone
        }

        val cells = ArrayList<HeatmapDayCell>(totalDays)
        var protectionEnabledAtDayStart = statePriorToWindowEnabled
        var eventCursor = 0
        while (eventCursor < sortedEvents.size && sortedEvents[eventCursor].timestamp < windowStartMs) {
            eventCursor++
        }

        for (i in 0 until totalDays) {
            val (dayStart, dayEnd) = dayBoundaries[i]
            val isToday = (dayStart == todayStartMs)

            var hadActualDisable = false
            var hadDisableAttempt = false
            var hadEnableToday = false
            var enabledAtDayEnd = protectionEnabledAtDayStart

            while (eventCursor < sortedEvents.size && sortedEvents[eventCursor].timestamp < dayEnd) {
                val event = sortedEvents[eventCursor]
                when {
                    event.eventType == SecurityEventTypes.PROTECTION_ENABLED -> {
                        hadEnableToday = true
                        enabledAtDayEnd = true
                    }
                    SecurityEventTypes.isActualDisable(event.eventType) -> {
                        hadActualDisable = true
                        enabledAtDayEnd = false
                    }
                    SecurityEventTypes.isDisableAttempt(event.eventType) -> {
                        hadDisableAttempt = true
                    }
                }
                eventCursor++
            }

            // Reconcile live lock/protection flag only on today when no events have been logged yet
            if (isToday && !hadActualDisable && isLockOrProtectionCurrentlyEnabled && !protectionEnabledAtDayStart && !hadEnableToday) {
                enabledAtDayEnd = true
            }

            val (status, reason) = when {
                hadActualDisable && hadDisableAttempt ->
                    HeatmapDayStatus.AT_RISK to "Protection disabled & disable attempt recorded"
                hadActualDisable ->
                    HeatmapDayStatus.AT_RISK to "Protection was disabled"
                hadDisableAttempt ->
                    HeatmapDayStatus.AT_RISK to "Attempt to disable protection recorded"
                protectionEnabledAtDayStart || (hadEnableToday && enabledAtDayEnd) || (isToday && isLockOrProtectionCurrentlyEnabled) ->
                    HeatmapDayStatus.MAINTAINED to "Protection maintained"
                else ->
                    HeatmapDayStatus.UNTRACKED to "No protection data recorded"
            }

            cells.add(
                HeatmapDayCell(
                    dayIndex = i,
                    dayStartMs = dayStart,
                    dateLabel = formatter.format(Date(dayStart)),
                    status = status,
                    reason = reason
                )
            )
            protectionEnabledAtDayStart = enabledAtDayEnd
        }

        var protectedDays = 0
        var longestStreak = 0
        var runningStreak = 0
        for (cell in cells) {
            if (cell.status == HeatmapDayStatus.MAINTAINED) {
                protectedDays++
                runningStreak++
                if (runningStreak > longestStreak) {
                    longestStreak = runningStreak
                }
            } else {
                runningStreak = 0
            }
        }

        val currentStreak = computeCurrentStreak(cells)

        return ProtectionStreakSummary(
            cells = cells,
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            protectedDaysCount = protectedDays
        )
    }

    private fun computeCurrentStreak(cells: List<HeatmapDayCell>): Int {
        if (cells.isEmpty()) return 0
        val last = cells.last()
        var idx = cells.lastIndex
        if (last.status == HeatmapDayStatus.UNTRACKED) {
            idx--
        }
        var streak = 0
        while (idx >= 0 && cells[idx].status == HeatmapDayStatus.MAINTAINED) {
            streak++
            idx--
        }
        return streak
    }
}
