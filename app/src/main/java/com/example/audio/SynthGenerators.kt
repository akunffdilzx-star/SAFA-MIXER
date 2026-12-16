package com.example.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Generates seamless 44.1kHz stereo studio stems & reference signals in pure PCM float arrays
 * so every mixer channel produces authentic live audio immediately on launch.
 */
object SynthGenerators {
    const val SAMPLE_RATE = 44100

    fun createBuiltInBuffer(type: ChannelSourceType): Pair<FloatArray, FloatArray> {
        val durationSec = when (type) {
            ChannelSourceType.DRUM_GROOVE,
            ChannelSourceType.BASS_SYNTH,
            ChannelSourceType.WARM_PAD -> 9.6f // 4 bars at 100 BPM = 9.6s seamless loop
            ChannelSourceType.TEST_TONE_440,
            ChannelSourceType.PINK_NOISE -> 4.0f
            else -> 4.0f
        }
        val frames = (SAMPLE_RATE * durationSec).toInt()
        val left = FloatArray(frames)
        val right = FloatArray(frames)

        when (type) {
            ChannelSourceType.DRUM_GROOVE -> renderDrumGroove(left, right)
            ChannelSourceType.BASS_SYNTH -> renderBassSynth(left, right)
            ChannelSourceType.WARM_PAD -> renderWarmPad(left, right)
            ChannelSourceType.TEST_TONE_440 -> renderTestTone(left, right)
            ChannelSourceType.PINK_NOISE -> renderPinkNoise(left, right)
            else -> Unit
        }
        return left to right
    }

    private fun renderDrumGroove(left: FloatArray, right: FloatArray) {
        val frames = left.size
        val stepFrames = frames / 64 // 4 bars * 16 steps = 64 sixteenth notes
        val rng = Random(42)

        for (step in 0 until 64) {
            val start = step * stepFrames
            val barStep = step % 16
            val hasKick = barStep == 0 || barStep == 6 || barStep == 8 || (barStep == 14 && step % 32 >= 16)
            val hasSnare = barStep == 4 || barStep == 12
            val hasHat = barStep % 2 == 0 || barStep == 15

            if (hasKick) {
                val kickLen = minOf((0.28f * SAMPLE_RATE).toInt(), frames - start)
                var phase = 0f
                for (i in 0 until kickLen) {
                    val t = i.toFloat() / SAMPLE_RATE
                    val freq = 46f + 115f * exp(-t * 28f)
                    phase += 2f * PI.toFloat() * freq / SAMPLE_RATE
                    val env = exp(-t * 11f)
                    val s = tanh(sin(phase) * 1.4f) * env * 0.85f
                    val idx = start + i
                    left[idx] += s
                    right[idx] += s
                }
            }

            if (hasSnare) {
                val snareLen = minOf((0.22f * SAMPLE_RATE).toInt(), frames - start)
                var lp = 0f
                for (i in 0 until snareLen) {
                    val t = i.toFloat() / SAMPLE_RATE
                    val noise = (rng.nextFloat() * 2f - 1f)
                    lp += 0.35f * (noise - lp)
                    val body = sin(2f * PI.toFloat() * 185f * t) * exp(-t * 24f)
                    val env = exp(-t * 16f)
                    val s = ((noise - lp * 0.4f) * 0.52f + body * 0.45f) * env
                    val idx = start + i
                    left[idx] += s * 0.92f
                    right[idx] += s * 1.0f
                }
            }

            if (hasHat) {
                val hatLen = minOf((0.065f * SAMPLE_RATE).toInt(), frames - start)
                var prev = 0f
                for (i in 0 until hatLen) {
                    val t = i.toFloat() / SAMPLE_RATE
                    val white = rng.nextFloat() * 2f - 1f
                    val hp = white - prev * 0.85f
                    prev = white
                    val accent = if (barStep % 4 == 2) 0.34f else 0.19f
                    val s = hp * exp(-t * 58f) * accent
                    val idx = start + i
                    left[idx] += s * 0.85f
                    right[idx] += s * 1.15f
                }
            }
        }
    }

    private fun renderBassSynth(left: FloatArray, right: FloatArray) {
        val frames = left.size
        val stepFrames = frames / 32 // Eighth-note bass pattern
        // C minor pentatonic bassline (C2, Eb2, F2, G2, Bb2)
        val midiNotes = intArrayOf(
            36, 36, 39, 36, 43, 41, 39, 36,
            36, 36, 43, 41, 46, 43, 39, 41,
            36, 36, 39, 36, 43, 41, 39, 34,
            36, 39, 41, 43, 41, 39, 34, 36
        )
        var phase = 0f
        var subPhase = 0f
        var lp = 0f

        for (step in 0 until 32) {
            val start = step * stepFrames
            val end = if (step == 31) frames else (step + 1) * stepFrames
            val freq = 440f * 2f.pow((midiNotes[step] - 69) / 12f)
            val noteLen = end - start

            for (i in 0 until noteLen) {
                val idx = start + i
                val tNorm = i.toFloat() / noteLen
                val env = (minOf(1f, i / 220f)) * exp(-tNorm * 2.2f)
                phase = (phase + freq / SAMPLE_RATE) % 1f
                subPhase = (subPhase + (freq * 0.5f) / SAMPLE_RATE) % 1f

                val saw = phase * 2f - 1f
                val sub = sin(2f * PI.toFloat() * subPhase)
                val cutoff = 0.08f + 0.16f * exp(-tNorm * 3.5f)
                lp += cutoff * (saw - lp)

                val sample = (lp * 0.65f + sub * 0.45f) * env * 0.72f
                left[idx] = sample
                right[idx] = sample
            }
        }
    }

    private fun renderWarmPad(left: FloatArray, right: FloatArray) {
        val frames = left.size
        // Cm9 -> Abmaj7 warm chord progression
        val chords = arrayOf(
            floatArrayOf(130.81f, 155.56f, 196.00f, 233.08f, 293.66f), // Cm9
            floatArrayOf(103.83f, 155.56f, 196.00f, 246.94f, 311.13f)  // Abmaj9
        )
        val half = frames / 2
        val phasesL = FloatArray(5)
        val phasesR = FloatArray(5)

        for (i in 0 until frames) {
            val chordIdx = if (i < half) 0 else 1
            val local = if (i < half) i else i - half
            val tNorm = local.toFloat() / half
            val env = sin(PI.toFloat() * tNorm).pow(0.45f)
            val freqs = chords[chordIdx]

            var sumL = 0f
            var sumR = 0f
            for (v in 0 until 5) {
                val fL = freqs[v] * 0.9985f
                val fR = freqs[v] * 1.0015f
                phasesL[v] = (phasesL[v] + fL / SAMPLE_RATE) % 1f
                phasesR[v] = (phasesR[v] + fR / SAMPLE_RATE) % 1f
                sumL += sin(2f * PI.toFloat() * phasesL[v]) + 0.25f * sin(4f * PI.toFloat() * phasesL[v])
                sumR += sin(2f * PI.toFloat() * phasesR[v]) + 0.25f * sin(4f * PI.toFloat() * phasesR[v])
            }
            left[i] = (sumL / 5f) * env * 0.55f
            right[i] = (sumR / 5f) * env * 0.55f
        }
    }

    private fun renderTestTone(left: FloatArray, right: FloatArray) {
        val frames = left.size
        for (i in 0 until frames) {
            val s = sin(2f * PI.toFloat() * 440f * i / SAMPLE_RATE) * 0.35f
            left[i] = s
            right[i] = s
        }
    }

    private fun renderPinkNoise(left: FloatArray, right: FloatArray) {
        val rng = Random(99)
        var b0 = 0f; var b1 = 0f; var b2 = 0f; var b3 = 0f; var b4 = 0f; var b5 = 0f; var b6 = 0f
        for (i in left.indices) {
            val white = rng.nextFloat() * 2f - 1f
            b0 = 0.99886f * b0 + white * 0.0555179f
            b1 = 0.99332f * b1 + white * 0.0750759f
            b2 = 0.96900f * b2 + white * 0.1538520f
            b3 = 0.86650f * b3 + white * 0.3104856f
            b4 = 0.55000f * b4 + white * 0.5329522f
            b5 = -0.7616f * b5 - white * 0.0168980f
            val pink = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362f) * 0.06f
            b6 = white * 0.115926f
            left[i] = pink
            right[i] = pink
        }
    }
}
