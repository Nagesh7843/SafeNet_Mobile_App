package com.safenet.android.core.lock

import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.TimeUnit

class StrictLockPolicyTest {

    @Test
    fun testOvernightRiskHours() {
        // 22:00 to 07:00
        assertTrue(StrictLockPolicy.isWithinRiskHours(22, 22, 7))
        assertTrue(StrictLockPolicy.isWithinRiskHours(23, 22, 7))
        assertTrue(StrictLockPolicy.isWithinRiskHours(0, 22, 7))
        assertTrue(StrictLockPolicy.isWithinRiskHours(6, 22, 7))

        assertFalse(StrictLockPolicy.isWithinRiskHours(7, 22, 7))
        assertFalse(StrictLockPolicy.isWithinRiskHours(14, 22, 7))
        assertFalse(StrictLockPolicy.isWithinRiskHours(21, 22, 7))
    }

    @Test
    fun testSameDayAndFullDayRiskHours() {
        // 09:00 to 17:00
        assertTrue(StrictLockPolicy.isWithinRiskHours(9, 9, 17))
        assertTrue(StrictLockPolicy.isWithinRiskHours(16, 9, 17))
        assertFalse(StrictLockPolicy.isWithinRiskHours(17, 9, 17))
        assertFalse(StrictLockPolicy.isWithinRiskHours(8, 9, 17))

        // 24h coverage when start == end
        assertTrue(StrictLockPolicy.isWithinRiskHours(3, 0, 0))
        assertTrue(StrictLockPolicy.isWithinRiskHours(15, 0, 0))
    }

    @Test
    fun testCleanStreakCalculation() {
        val now = 1_700_000_000_000L
        val start = now - (TimeUnit.DAYS.toMillis(5) + TimeUnit.HOURS.toMillis(7))
        assertEquals(5, StrictLockPolicy.calculateCleanDays(start, now))
        assertEquals(7, StrictLockPolicy.calculateCleanHoursRemainder(start, now))
    }

    @Test
    fun testTenMinuteDeactivationCooldown() {
        val start = 1_700_000_000_000L
        assertEquals(600, StrictLockPolicy.computeCooldownRemainingSeconds(start, start))
        assertEquals("10:00", StrictLockPolicy.formatCountdownMmSs(600))

        // After 4 minutes 15 seconds -> 5 minutes 45 seconds remaining (345s)
        val mid = start + TimeUnit.MINUTES.toMillis(4) + TimeUnit.SECONDS.toMillis(15)
        assertEquals(345, StrictLockPolicy.computeCooldownRemainingSeconds(start, mid))
        assertEquals("05:45", StrictLockPolicy.formatCountdownMmSs(345))

        // After 10 minutes -> 0s remaining, window not yet expired
        val done = start + TimeUnit.MINUTES.toMillis(10)
        assertEquals(0, StrictLockPolicy.computeCooldownRemainingSeconds(start, done))
        assertFalse(StrictLockPolicy.isCooldownWindowExpired(start, done))

        // After 13 minutes -> 2-minute ready window expired
        val expired = start + TimeUnit.MINUTES.toMillis(13)
        assertTrue(StrictLockPolicy.isCooldownWindowExpired(start, expired))
    }
}
