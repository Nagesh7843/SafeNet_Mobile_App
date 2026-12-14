package com.safenet.android.core.streak

import com.safenet.android.domain.model.SecurityEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class ProtectionStreakHeatmapTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun dayMillis(dayOffset: Int, baseDay: Calendar): Long {
        return (baseDay.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, dayOffset)
        }.timeInMillis
    }

    @Test
    fun `continuous maintained days compute streak and protected count without dummy data`() {
        val today = Calendar.getInstance(utc, Locale.US).apply {
            set(2026, Calendar.DECEMBER, 14, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val fiveDaysAgoMorning = dayMillis(-4, today) - 10 * 3600_000L

        val events = listOf(
            SecurityEvent(
                timestamp = fiveDaysAgoMorning,
                severity = "INFO",
                eventType = SecurityEventTypes.PROTECTION_ENABLED,
                description = "Enabled"
            )
        )

        val summary = ProtectionStreakHeatmapCalculator.buildHeatmap(
            events = events,
            isLockOrProtectionCurrentlyEnabled = true,
            windowDays = 10,
            nowMs = today.timeInMillis,
            timeZone = utc,
            locale = Locale.US
        )

        assertEquals(10, summary.cells.size)
        // First 5 days have no persisted events -> UNTRACKED
        assertTrue(summary.cells.take(5).all { it.status == HeatmapDayStatus.UNTRACKED })
        // Last 5 days remained protected -> MAINTAINED
        assertTrue(summary.cells.drop(5).all { it.status == HeatmapDayStatus.MAINTAINED })
        assertEquals(5, summary.currentStreakDays)
        assertEquals(5, summary.longestStreakDays)
        assertEquals(5, summary.protectedDaysCount)
    }

    @Test
    fun `unsuccessful disable attempt marks day red while distinguishing from actual disable`() {
        val today = Calendar.getInstance(utc, Locale.US).apply {
            set(2026, Calendar.DECEMBER, 14, 15, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val events = listOf(
            SecurityEvent(
                timestamp = dayMillis(-5, today),
                severity = "INFO",
                eventType = SecurityEventTypes.PROTECTION_ENABLED,
                description = "Enabled"
            ),
            SecurityEvent(
                timestamp = dayMillis(-2, today),
                severity = "WARNING",
                eventType = SecurityEventTypes.DISABLE_ATTEMPT,
                description = "Wrong PIN entered"
            ),
            SecurityEvent(
                timestamp = dayMillis(-1, today),
                severity = "WARNING",
                eventType = SecurityEventTypes.PROTECTION_DISABLED,
                description = "Actual disable"
            ),
            SecurityEvent(
                timestamp = dayMillis(0, today) - 3600_000L,
                severity = "INFO",
                eventType = SecurityEventTypes.PROTECTION_ENABLED,
                description = "Re-enabled today"
            )
        )

        val summary = ProtectionStreakHeatmapCalculator.buildHeatmap(
            events = events,
            isLockOrProtectionCurrentlyEnabled = true,
            windowDays = 7,
            nowMs = today.timeInMillis,
            timeZone = utc,
            locale = Locale.US
        )

        val attemptCell = summary.cells[4] // -2 days
        val disabledCell = summary.cells[5] // -1 day
        val todayCell = summary.cells[6] // today

        assertEquals(HeatmapDayStatus.AT_RISK, attemptCell.status)
        assertEquals("Attempt to disable protection recorded", attemptCell.reason)

        assertEquals(HeatmapDayStatus.AT_RISK, disabledCell.status)
        assertEquals("Protection was disabled", disabledCell.reason)

        assertEquals(HeatmapDayStatus.MAINTAINED, todayCell.status)
        assertEquals(1, summary.currentStreakDays)
        assertEquals(3, summary.longestStreakDays) // days -5, -4, -3
        assertEquals(4, summary.protectedDaysCount)
    }

    @Test
    fun `empty database yields zero protected days and no fake green squares`() {
        val today = Calendar.getInstance(utc, Locale.US).apply {
            set(2026, Calendar.DECEMBER, 14, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val summary = ProtectionStreakHeatmapCalculator.buildHeatmap(
            events = emptyList(),
            isLockOrProtectionCurrentlyEnabled = false,
            windowDays = 14,
            nowMs = today.timeInMillis,
            timeZone = utc,
            locale = Locale.US
        )

        assertTrue(summary.cells.all { it.status == HeatmapDayStatus.UNTRACKED })
        assertEquals(0, summary.currentStreakDays)
        assertEquals(0, summary.longestStreakDays)
        assertEquals(0, summary.protectedDaysCount)
    }
}
