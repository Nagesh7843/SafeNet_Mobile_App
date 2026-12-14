package com.safenet.android.core.meditation

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import kotlin.math.PI
import kotlin.math.sin

/**
 * Generates calm harmonic ambient sound in-memory via AudioTrack (zero external assets).
 * Respects mute, volume slider, and Android AudioManager focus changes cleanly.
 */
class AmbientSoundPlayer(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: AudioFocusRequest? = null

    @Volatile
    private var isPlaying = false

    @Volatile
    private var isMuted = false

    @Volatile
    private var volume = 0.28f

    @Volatile
    private var audioFocusDuck = 1.0f

    private var workerThread: Thread? = null

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> pause()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> audioFocusDuck = 0.0f
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> audioFocusDuck = 0.25f
            AudioManager.AUDIOFOCUS_GAIN -> audioFocusDuck = 1.0f
        }
    }

    fun start() {
        if (isPlaying) return
        requestFocus()
        isPlaying = true
        val thread = Thread({ runAudioLoop() }, "SafeNet-AmbientSound").apply {
            isDaemon = true
        }
        workerThread = thread
        thread.start()
    }

    fun pause() {
        isPlaying = false
        try {
            workerThread?.interrupt()
        } catch (_: Exception) {}
        workerThread = null
        abandonFocus()
    }

    fun setMuted(muted: Boolean) {
        isMuted = muted
    }

    fun setVolume(newVolume: Float) {
        volume = newVolume.coerceIn(0f, 1f)
    }

    fun release() {
        pause()
    }

    private fun runAudioLoop() {
        val sampleRate = 22050
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Exception) {
            isPlaying = false
            return
        }

        val chunkSamples = 1024
        val pcm = ShortArray(chunkSamples)
        var phase1 = 0.0
        var phase2 = 0.0
        var phase3 = 0.0
        var lfoPhase = 0.0

        val step1 = 2.0 * PI * 174.0 / sampleRate
        val step2 = 2.0 * PI * 261.0 / sampleRate
        val step3 = 2.0 * PI * 392.0 / sampleRate
        val stepLfo = 2.0 * PI * 0.12 / sampleRate

        try {
            track.play()
            while (isPlaying && !Thread.currentThread().isInterrupted) {
                val gain = if (isMuted) 0f else (volume * audioFocusDuck * 0.18f)
                for (i in 0 until chunkSamples) {
                    val lfo = 0.65 + 0.35 * sin(lfoPhase)
                    val sample = (0.50 * sin(phase1) + 0.32 * sin(phase2) + 0.18 * sin(phase3)) * lfo
                    pcm[i] = (sample * gain * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()

                    phase1 = (phase1 + step1) % (2.0 * PI)
                    phase2 = (phase2 + step2) % (2.0 * PI)
                    phase3 = (phase3 + step3) % (2.0 * PI)
                    lfoPhase = (lfoPhase + stepLfo) % (2.0 * PI)
                }
                track.write(pcm, 0, chunkSamples)
            }
        } catch (_: Exception) {
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Exception) {}
        }
    }

    private fun requestFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusListener)
                .build()
            focusRequest = req
            am.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        }
    }

    private fun abandonFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { am.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(focusListener)
        }
    }
}
