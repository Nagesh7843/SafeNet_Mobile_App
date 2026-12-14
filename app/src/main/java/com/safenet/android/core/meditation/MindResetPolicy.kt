package com.safenet.android.core.meditation

enum class MindResetPhase(
    val title: String,
    val startSecondInclusive: Int,
    val endSecondExclusive: Int,
    val timeRangeLabel: String
) {
    QUOTE_NARRATION("Today's Quote Narration", 0, 60, "00:00 – 01:00"),
    MEDITATION_INTRO("Meditation Introduction", 60, 180, "01:00 – 03:00"),
    GUIDED_BREATHING("Guided Breathing", 180, 480, "03:00 – 08:00"),
    SILENT_MEDITATION("Silent Meditation", 480, 660, "08:00 – 11:00"),
    GOALS_NARRATION("Five Personal Goals", 660, 840, "11:00 – 14:00"),
    FINAL_REFLECTION("Final Reflection", 840, 901, "14:00 – 15:00")
}

data class MindResetTimerState(
    val isActive: Boolean,
    val wallStartMs: Long,
    val wallDeadlineMs: Long,
    val monotonicStartMs: Long,
    val monotonicDeadlineMs: Long,
    val bootCountAtStart: Int
)

data class MindResetTimerSnapshot(
    val isSessionActive: Boolean,
    val isCompleted: Boolean,
    val remainingSeconds: Int,
    val elapsedSeconds: Int,
    val currentPhase: MindResetPhase,
    val progressFraction: Float
)

object MindResetPolicy {
    const val SESSION_DURATION_SECONDS = 15 * 60 // 900 seconds (15 minutes)
    const val SESSION_DURATION_MS = SESSION_DURATION_SECONDS * 1000L

    const val QUOTE_SIGNATURE = "Take care, Nagesh Gaikwad"
    const val POST_QUOTE_SCRIPT =
        "Take a deep breath. Remember your goals. You are in control of your next decision."
    const val FINAL_REFLECTION_SCRIPT =
        "You have remembered what matters to you. Your goals deserve your attention. Make your next decision consciously."

    val MEDITATION_INTRO_LINES = listOf(
        "Sit comfortably and relax.",
        "Relax your shoulders.",
        "Bring your attention back to the present moment."
    )

    val BREATHING_VOICE_CUES = listOf(
        "Sit comfortably and relax.",
        "Slowly breathe in.",
        "Gently breathe out.",
        "Relax your shoulders.",
        "Let your thoughts pass without judging them.",
        "Bring your attention back to the present moment."
    )

    fun createTimerState(
        wallNowMs: Long,
        monotonicNowMs: Long,
        bootCount: Int
    ): MindResetTimerState {
        return MindResetTimerState(
            isActive = true,
            wallStartMs = wallNowMs,
            wallDeadlineMs = wallNowMs + SESSION_DURATION_MS,
            monotonicStartMs = monotonicNowMs,
            monotonicDeadlineMs = monotonicNowMs + SESSION_DURATION_MS,
            bootCountAtStart = bootCount
        )
    }

    /**
     * Computes remaining seconds using monotonic elapsedRealtime during the same boot session
     * (preventing wall-clock tampering) and wall-clock deadline after a device reboot.
     * Completing meditation or timer expiration never shortens or clears active protection.
     */
    fun evaluateTimer(
        state: MindResetTimerState,
        wallNowMs: Long,
        monotonicNowMs: Long,
        currentBootCount: Int
    ): MindResetTimerSnapshot {
        if (!state.isActive) {
            return MindResetTimerSnapshot(
                isSessionActive = false,
                isCompleted = false,
                remainingSeconds = 0,
                elapsedSeconds = 0,
                currentPhase = MindResetPhase.QUOTE_NARRATION,
                progressFraction = 0f
            )
        }

        val sameBoot = state.bootCountAtStart >= 0 &&
            currentBootCount == state.bootCountAtStart &&
            monotonicNowMs >= state.monotonicStartMs

        val remainingMs: Long = if (sameBoot) {
            (state.monotonicDeadlineMs - monotonicNowMs).coerceIn(0L, SESSION_DURATION_MS)
        } else {
            (state.wallDeadlineMs - wallNowMs).coerceIn(0L, SESSION_DURATION_MS)
        }

        val remainingSec = ((remainingMs + 999L) / 1000L).toInt().coerceIn(0, SESSION_DURATION_SECONDS)
        val elapsedSec = (SESSION_DURATION_SECONDS - remainingSec).coerceIn(0, SESSION_DURATION_SECONDS)
        val isCompleted = remainingMs <= 0L

        return MindResetTimerSnapshot(
            isSessionActive = true,
            isCompleted = isCompleted,
            remainingSeconds = remainingSec,
            elapsedSeconds = elapsedSec,
            currentPhase = phaseForElapsedSeconds(elapsedSec),
            progressFraction = elapsedSec.toFloat() / SESSION_DURATION_SECONDS.toFloat()
        )
    }

    fun phaseForElapsedSeconds(elapsedSeconds: Int): MindResetPhase {
        val clamped = elapsedSeconds.coerceIn(0, SESSION_DURATION_SECONDS)
        return when {
            clamped < MindResetPhase.QUOTE_NARRATION.endSecondExclusive -> MindResetPhase.QUOTE_NARRATION
            clamped < MindResetPhase.MEDITATION_INTRO.endSecondExclusive -> MindResetPhase.MEDITATION_INTRO
            clamped < MindResetPhase.GUIDED_BREATHING.endSecondExclusive -> MindResetPhase.GUIDED_BREATHING
            clamped < MindResetPhase.SILENT_MEDITATION.endSecondExclusive -> MindResetPhase.SILENT_MEDITATION
            clamped < MindResetPhase.GOALS_NARRATION.endSecondExclusive -> MindResetPhase.GOALS_NARRATION
            else -> MindResetPhase.FINAL_REFLECTION
        }
    }

    /**
     * Returns which of the 5 personal goals (0..4) corresponds to the current elapsed second
     * inside the 11:00–14:00 phase, or -1 outside that window.
     */
    fun scheduledGoalIndex(elapsedSeconds: Int, goalCount: Int = 5): Int {
        if (goalCount <= 0) return -1
        val start = MindResetPhase.GOALS_NARRATION.startSecondInclusive
        val end = MindResetPhase.GOALS_NARRATION.endSecondExclusive
        if (elapsedSeconds < start || elapsedSeconds >= end) return -1
        val windowLen = end - start
        val slice = (elapsedSeconds - start) * goalCount / windowLen
        return slice.coerceIn(0, goalCount - 1)
    }

    fun normalizePersonalGoals(raw: List<String>): List<String> {
        return List(5) { idx ->
            raw.getOrNull(idx)?.trim() ?: ""
        }
    }
}
