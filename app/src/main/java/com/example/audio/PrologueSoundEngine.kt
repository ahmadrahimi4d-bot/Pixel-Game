package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight, zero-asset procedural sound synthesizer for the 3-act motion comic prologue.
 * Generates soft short PCM cues in memory via Android AudioTrack and wraps playback safely so
 * muted/headless environments (including Robolectric unit tests) never fail.
 */
object PrologueSoundEngine {
    private const val SAMPLE_RATE = 22_050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun playBeatCue(actIndex: Int, panelIndex: Int, enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            runCatching {
                val samples = when {
                    actIndex == 0 && panelIndex == 0 -> synthSpaceOrbit()
                    actIndex == 0 && panelIndex == 1 -> synthNavLockAlert()
                    actIndex == 0 && panelIndex == 2 -> synthDiveWhoosh()
                    actIndex == 1 && panelIndex == 0 -> synthTreetopCrash()
                    actIndex == 1 && panelIndex == 1 -> synthWreckSteam()
                    actIndex == 1 && panelIndex == 2 -> synthFoxGentleChime()
                    actIndex == 2 && panelIndex == 0 -> synthRobotBoot()
                    actIndex == 2 && panelIndex == 1 -> synthDawnBreeze()
                    else -> synthPortalHarmonic()
                }
                playPcmBlocking(samples)
            }
        }
    }

    private fun playPcmBlocking(pcm: ShortArray) {
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            val durationMs = ((pcm.size.toFloat() / SAMPLE_RATE) * 1000f).toLong() + 40L
            Thread.sleep(durationMs)
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    private fun synthSpaceOrbit(): ShortArray = generatePcm(0.45f) { t, dur ->
        val env = sin((t / dur) * PI).toFloat()
        val wave = sin(2.0 * PI * 196.0 * t) * 0.55 + sin(2.0 * PI * 293.66 * t) * 0.35
        (wave * env * 0.16).toFloat()
    }

    private fun synthNavLockAlert(): ShortArray = generatePcm(0.42f) { t, _ ->
        // Two clean sci-fi alert chirps
        val inFirst = t in 0.04f..0.15f
        val inSecond = t in 0.21f..0.34f
        if (!inFirst && !inSecond) return@generatePcm 0f
        val local = if (inFirst) t - 0.04f else t - 0.21f
        val env = exp(-local * 14f) * sin((local / 0.12f).coerceIn(0f, 1f) * PI).toFloat()
        val freq = if (inFirst) 680.0 else 540.0
        (sin(2.0 * PI * freq * t) * env * 0.20).toFloat()
    }

    private fun synthDiveWhoosh(): ShortArray {
        val rng = Random(11)
        var lp = 0f
        return generatePcm(0.46f) { t, dur ->
            val env = sin((t / dur) * PI).toFloat()
            val noise = rng.nextFloat() * 2f - 1f
            lp += 0.09f * (noise - lp)
            val sweep = sin(2.0 * PI * (240.0 - 110.0 * (t / dur)) * t).toFloat() * 0.25f
            (lp * 0.45f + sweep) * env * 0.22f
        }
    }

    private fun synthTreetopCrash(): ShortArray {
        val rng = Random(27)
        var lp = 0f
        return generatePcm(0.40f) { t, _ ->
            val env = exp(-t * 9.5f)
            val thud = sin(2.0 * PI * (110.0 - 55.0 * t.coerceAtMost(0.4f)) * t).toFloat() * 0.7f
            val crackle = rng.nextFloat() * 2f - 1f
            lp += 0.18f * (crackle - lp)
            (thud + lp * 0.45f) * env * 0.26f
        }
    }

    private fun synthWreckSteam(): ShortArray {
        val rng = Random(43)
        var lp = 0f
        return generatePcm(0.36f) { t, dur ->
            val env = sin((t / dur) * PI).toFloat()
            val n = rng.nextFloat() * 2f - 1f
            lp += 0.06f * (n - lp)
            lp * env * 0.14f
        }
    }

    private fun synthFoxGentleChime(): ShortArray = generatePcm(0.34f) { t, _ ->
        val noteFreq = if (t < 0.16f) 523.25 else 659.25
        val local = if (t < 0.16f) t else t - 0.16f
        val env = exp(-local * 11f)
        (sin(2.0 * PI * noteFreq * t) * env * 0.15).toFloat()
    }

    private fun synthRobotBoot(): ShortArray = generatePcm(0.38f) { t, dur ->
        val frac = (t / dur).coerceIn(0f, 1f)
        val env = sin(frac * PI).toFloat() * exp(-t * 3.5f)
        val freq = 330.0 + 330.0 * frac
        (sin(2.0 * PI * freq * t) * env * 0.17).toFloat()
    }

    private fun synthDawnBreeze(): ShortArray {
        val rng = Random(71)
        var lp = 0f
        return generatePcm(0.40f) { t, dur ->
            val env = sin((t / dur) * PI).toFloat()
            val n = rng.nextFloat() * 2f - 1f
            lp += 0.04f * (n - lp)
            val tone = sin(2.0 * PI * 392.0 * t).toFloat() * 0.18f
            (lp * 0.3f + tone) * env * 0.15f
        }
    }

    private fun synthPortalHarmonic(): ShortArray = generatePcm(0.62f) { t, dur ->
        val env = sin((t / dur) * PI).toFloat() * exp(-t * 2.1f)
        val root = sin(2.0 * PI * 220.0 * t) * 0.45
        val fifth = sin(2.0 * PI * 329.63 * t) * 0.32
        val shimmer = sin(2.0 * PI * 659.25 * t) * 0.16
        ((root + fifth + shimmer) * env * 0.22).toFloat()
    }

    private inline fun generatePcm(
        durationSec: Float,
        crossinline sampleFn: (t: Float, dur: Float) -> Float,
    ): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(1)
        return ShortArray(count) { i ->
            val t = i.toFloat() / SAMPLE_RATE
            val v = sampleFn(t, durationSec).coerceIn(-0.95f, 0.95f)
            (v * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
