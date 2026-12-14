package com.safenet.android.core.meditation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MindResetPolicyTest {

    @Test
    fun `exact 15 minute session maps all 6 phases cleanly`() {
        assertEquals(MindResetPhase.QUOTE_NARRATION, MindResetPolicy.phaseForElapsedSeconds(0))
        assertEquals(MindResetPhase.QUOTE_NARRATION, MindResetPolicy.phaseForElapsedSeconds(59))
        assertEquals(MindResetPhase.MEDITATION_INTRO, MindResetPolicy.phaseForElapsedSeconds(60))
        assertEquals(MindResetPhase.MEDITATION_INTRO, MindResetPolicy.phaseForElapsedSeconds(179))
        assertEquals(MindResetPhase.GUIDED_BREATHING, MindResetPolicy.phaseForElapsedSeconds(180))
        assertEquals(MindResetPhase.GUIDED_BREATHING, MindResetPolicy.phaseForElapsedSeconds(479))
        assertEquals(MindResetPhase.SILENT_MEDITATION, MindResetPolicy.phaseForElapsedSeconds(480))
        assertEquals(MindResetPhase.SILENT_MEDITATION, MindResetPolicy.phaseForElapsedSeconds(659))
        assertEquals(MindResetPhase.GOALS_NARRATION, MindResetPolicy.phaseForElapsedSeconds(660))
        assertEquals(MindResetPhase.GOALS_NARRATION, MindResetPolicy.phaseForElapsedSeconds(839))
        assertEquals(MindResetPhase.FINAL_REFLECTION, MindResetPolicy.phaseForElapsedSeconds(840))
        assertEquals(MindResetPhase.FINAL_REFLECTION, MindResetPolicy.phaseForElapsedSeconds(900))
    }

    @Test
    fun `goal highlight rotates individually across all 5 goals between 11 and 14 minutes`() {
        assertEquals(-1, MindResetPolicy.scheduledGoalIndex(659))
        assertEquals(0, MindResetPolicy.scheduledGoalIndex(660))
        assertEquals(1, MindResetPolicy.scheduledGoalIndex(696))
        assertEquals(2, MindResetPolicy.scheduledGoalIndex(732))
        assertEquals(3, MindResetPolicy.scheduledGoalIndex(768))
        assertEquals(4, MindResetPolicy.scheduledGoalIndex(804))
        assertEquals(-1, MindResetPolicy.scheduledGoalIndex(840))
    }

    @Test
    fun `monotonic timer ignores wall clock forward tampering during same boot`() {
        val state = MindResetPolicy.createTimerState(
            wallNowMs = 1_700_000_000_000L,
            monotonicNowMs = 100_000L,
            bootCount = 7
        )

        // User jumps system clock forward by 1 hour while bootCount + monotonic clock only advanced 30s
        val snap = MindResetPolicy.evaluateTimer(
            state = state,
            wallNowMs = 1_700_003_600_000L,
            monotonicNowMs = 130_000L,
            currentBootCount = 7
        )

        assertTrue(snap.isSessionActive)
        assertFalse(snap.isCompleted)
        assertEquals(870, snap.remainingSeconds)
        assertEquals(30, snap.elapsedSeconds)
    }

    @Test
    fun `timer persists across device reboot via wall deadline`() {
        val state = MindResetPolicy.createTimerState(
            wallNowMs = 1_700_000_000_000L,
            monotonicNowMs = 500_000L,
            bootCount = 7
        )

        // Device rebooted (bootCount=8, monotonic restarted at 20_000L), 600s elapsed since start
        val afterReboot = MindResetPolicy.evaluateTimer(
            state = state,
            wallNowMs = 1_700_000_600_000L,
            monotonicNowMs = 20_000L,
            currentBootCount = 8
        )

        assertTrue(afterReboot.isSessionActive)
        assertFalse(afterReboot.isCompleted)
        assertEquals(300, afterReboot.remainingSeconds)
        assertEquals(600, afterReboot.elapsedSeconds)
        assertEquals(MindResetPhase.SILENT_MEDITATION, afterReboot.currentPhase)

        // Full 15 minutes elapsed marks completed cleanly without exceeding bounds
        val done = MindResetPolicy.evaluateTimer(
            state = state,
            wallNowMs = 1_700_000_900_000L,
            monotonicNowMs = 320_000L,
            currentBootCount = 8
        )
        assertTrue(done.isCompleted)
        assertEquals(0, done.remainingSeconds)
        assertEquals(MindResetPhase.FINAL_REFLECTION, done.currentPhase)
    }

    @Test
    fun `personal goals normalizer pads exactly 5 non-hardcoded slots`() {
        val normalized = MindResetPolicy.normalizePersonalGoals(listOf("  Focus on studies ", "Daily workout"))
        assertEquals(5, normalized.size)
        assertEquals("Focus on studies", normalized[0])
        assertEquals("Daily workout", normalized[1])
        assertEquals("", normalized[2])
        assertEquals("", normalized[3])
        assertEquals("", normalized[4])
    }
}
