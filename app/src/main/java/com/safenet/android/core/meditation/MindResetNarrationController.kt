package com.safenet.android.core.meditation

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.safenet.android.core.quotes.DailyQuote
import java.util.Locale

/**
 * Modular Android TextToSpeech narration controller for Mind Reset.
 * Supports quote narration, guided breathing instructions, highlighted personal goal narration,
 * final reflection, pause/resume, replay, and mute.
 */
class MindResetNarrationController(
    context: Context,
    private val onGoalHighlightChanged: (Int) -> Unit = {},
    private val onSpeakingChanged: (Boolean) -> Unit = {}
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var isMuted = false
    private var isPaused = false
    private var pendingUtterances: List<Pair<String, String>> = emptyList()
    private var lastQueue: List<Pair<String, String>> = emptyList()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                tts?.setSpeechRate(0.92f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        mainHandler.post {
                            onSpeakingChanged(true)
                            if (utteranceId != null && utteranceId.startsWith("goal_")) {
                                val index = utteranceId.removePrefix("goal_").toIntOrNull()
                                if (index != null) {
                                    onGoalHighlightChanged(index)
                                }
                            } else {
                                onGoalHighlightChanged(-1)
                            }
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post {
                            if (utteranceId == "goals_end" || utteranceId == "goal_4") {
                                onGoalHighlightChanged(-1)
                            }
                            onSpeakingChanged(false)
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post {
                            onSpeakingChanged(false)
                        }
                    }
                })
                isReady = true
                if (pendingUtterances.isNotEmpty() && !isPaused && !isMuted) {
                    val toSpeak = pendingUtterances
                    pendingUtterances = emptyList()
                    enqueueItems(toSpeak)
                }
            }
        }
    }

    fun speakQuotePhase(quote: DailyQuote) {
        val items = listOf(
            "quote_intro" to "Today's reminder.",
            "quote_text" to quote.quote,
            "quote_lesson" to quote.lesson,
            "quote_closing" to MindResetPolicy.POST_QUOTE_SCRIPT
        )
        enqueueItems(items)
    }

    fun speakMeditationIntro() {
        val items = MindResetPolicy.MEDITATION_INTRO_LINES.mapIndexed { idx, line ->
            "intro_$idx" to line
        }
        enqueueItems(items)
    }

    fun speakBreathingCue(cueIndex: Int, text: String) {
        enqueueItems(listOf("breath_$cueIndex" to text))
    }

    fun speakGoalsPhase(goals: List<String>) {
        val cleaned = goals.map { it.trim() }
        val hasAnyGoal = cleaned.any { it.isNotEmpty() }
        if (!hasAnyGoal) {
            enqueueItems(
                listOf(
                    "goals_empty" to "You can add your five personal goals below so SafeNet can read them aloud to remind you what matters most."
                )
            )
            return
        }

        val items = mutableListOf<Pair<String, String>>()
        items.add("goals_intro" to "Remember your five personal goals.")
        for (i in 0 until 5) {
            val text = cleaned.getOrNull(i).orEmpty()
            if (text.isNotEmpty()) {
                items.add("goal_$i" to "Goal ${i + 1}. $text")
            }
        }
        items.add("goals_end" to "These goals deserve your focus.")
        enqueueItems(items)
    }

    fun speakFinalReflection() {
        enqueueItems(listOf("final_reflection" to MindResetPolicy.FINAL_REFLECTION_SCRIPT))
    }

    fun pause() {
        isPaused = true
        try {
            tts?.stop()
        } catch (_: Exception) {}
        onSpeakingChanged(false)
    }

    fun resume() {
        isPaused = false
        if (!isMuted && lastQueue.isNotEmpty()) {
            enqueueItems(lastQueue)
        }
    }

    fun replay() {
        isPaused = false
        if (!isMuted && lastQueue.isNotEmpty()) {
            enqueueItems(lastQueue)
        }
    }

    fun setMuted(muted: Boolean) {
        isMuted = muted
        if (muted) {
            try {
                tts?.stop()
            } catch (_: Exception) {}
            onSpeakingChanged(false)
        }
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {}
        tts = null
        isReady = false
    }

    private fun enqueueItems(items: List<Pair<String, String>>) {
        lastQueue = items
        if (isMuted || isPaused) return
        if (!isReady) {
            pendingUtterances = items
            return
        }
        val engine = tts ?: return
        items.forEachIndexed { index, (id, text) ->
            val mode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            engine.speak(text, mode, null, id)
        }
    }
}
