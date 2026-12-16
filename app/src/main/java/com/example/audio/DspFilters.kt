package com.example.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Stereo biquad IIR filter implementing RBJ Audio EQ Cookbook coefficients.
 */
class StereoBiquad {
    private var b0 = 1f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f

    private var x1L = 0f
    private var x2L = 0f
    private var y1L = 0f
    private var y2L = 0f

    private var x1R = 0f
    private var x2R = 0f
    private var y1R = 0f
    private var y2R = 0f

    fun setPeaking(sampleRate: Float, freqHz: Float, q: Float, gainDb: Float) {
        if (kotlin.math.abs(gainDb) < 0.05f) {
            b0 = 1f; b1 = 0f; b2 = 0f; a1 = 0f; a2 = 0f
            return
        }
        val a = 10f.pow(gainDb / 40f)
        val w0 = 2f * PI.toFloat() * (freqHz / sampleRate).coerceIn(0.001f, 0.47f)
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2f * q)

        val rawB0 = 1f + alpha * a
        val rawB1 = -2f * cosW0
        val rawB2 = 1f - alpha * a
        val rawA0 = 1f + alpha / a
        val rawA1 = -2f * cosW0
        val rawA2 = 1f - alpha / a

        val invA0 = 1f / rawA0
        b0 = rawB0 * invA0
        b1 = rawB1 * invA0
        b2 = rawB2 * invA0
        a1 = rawA1 * invA0
        a2 = rawA2 * invA0
    }

    fun setLowShelf(sampleRate: Float, freqHz: Float, gainDb: Float) {
        if (kotlin.math.abs(gainDb) < 0.05f) {
            b0 = 1f; b1 = 0f; b2 = 0f; a1 = 0f; a2 = 0f
            return
        }
        val a = 10f.pow(gainDb / 40f)
        val w0 = 2f * PI.toFloat() * (freqHz / sampleRate).coerceIn(0.001f, 0.45f)
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / 2f * sqrt(2f)
        val twoSqrtAAlpha = 2f * sqrt(a) * alpha

        val rawB0 = a * ((a + 1f) - (a - 1f) * cosW0 + twoSqrtAAlpha)
        val rawB1 = 2f * a * ((a - 1f) - (a + 1f) * cosW0)
        val rawB2 = a * ((a + 1f) - (a - 1f) * cosW0 - twoSqrtAAlpha)
        val rawA0 = (a + 1f) + (a - 1f) * cosW0 + twoSqrtAAlpha
        val rawA1 = -2f * ((a - 1f) + (a + 1f) * cosW0)
        val rawA2 = (a + 1f) + (a - 1f) * cosW0 - twoSqrtAAlpha

        val invA0 = 1f / rawA0
        b0 = rawB0 * invA0
        b1 = rawB1 * invA0
        b2 = rawB2 * invA0
        a1 = rawA1 * invA0
        a2 = rawA2 * invA0
    }

    fun setHighShelf(sampleRate: Float, freqHz: Float, gainDb: Float) {
        if (kotlin.math.abs(gainDb) < 0.05f) {
            b0 = 1f; b1 = 0f; b2 = 0f; a1 = 0f; a2 = 0f
            return
        }
        val a = 10f.pow(gainDb / 40f)
        val w0 = 2f * PI.toFloat() * (freqHz / sampleRate).coerceIn(0.001f, 0.45f)
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / 2f * sqrt(2f)
        val twoSqrtAAlpha = 2f * sqrt(a) * alpha

        val rawB0 = a * ((a + 1f) + (a - 1f) * cosW0 + twoSqrtAAlpha)
        val rawB1 = -2f * a * ((a - 1f) + (a + 1f) * cosW0)
        val rawB2 = a * ((a + 1f) + (a - 1f) * cosW0 - twoSqrtAAlpha)
        val rawA0 = (a + 1f) - (a - 1f) * cosW0 + twoSqrtAAlpha
        val rawA1 = 2f * ((a - 1f) - (a + 1f) * cosW0)
        val rawA2 = (a + 1f) - (a - 1f) * cosW0 - twoSqrtAAlpha

        val invA0 = 1f / rawA0
        b0 = rawB0 * invA0
        b1 = rawB1 * invA0
        b2 = rawB2 * invA0
        a1 = rawA1 * invA0
        a2 = rawA2 * invA0
    }

    fun processLeft(input: Float): Float {
        val out = b0 * input + b1 * x1L + b2 * x2L - a1 * y1L - a2 * y2L
        x2L = x1L
        x1L = input
        y2L = y1L
        y1L = if (out.isFinite()) out else 0f
        return y1L
    }

    fun processRight(input: Float): Float {
        val out = b0 * input + b1 * x1R + b2 * x2R - a1 * y1R - a2 * y2R
        x2R = x1R
        x1R = input
        y2R = y1R
        y1R = if (out.isFinite()) out else 0f
        return y1R
    }
}

/**
 * 1024-point Radix-2 Cooley-Tukey FFT producing 32 logarithmic RTA bands in 0..1 range.
 */
class FftAnalyzer(private val fftSize: Int = 1024, private val sampleRate: Float = 44100f) {
    private val real = FloatArray(fftSize)
    private val imag = FloatArray(fftSize)
    private val window = FloatArray(fftSize) { i ->
        (0.5 * (1.0 - cos(2.0 * PI * i / (fftSize - 1)))).toFloat()
    }
    private val smoothedBands = FloatArray(32)

    fun computeBands(monoSamples: FloatArray): List<Float> {
        val count = min(monoSamples.size, fftSize)
        for (i in 0 until fftSize) {
            real[i] = if (i < count) monoSamples[i] * window[i] else 0f
            imag[i] = 0f
        }
        fftInPlace(real, imag)

        val numBins = fftSize / 2
        val minFreq = 30f
        val maxFreq = 18000f
        val bands = ArrayList<Float>(32)

        for (band in 0 until 32) {
            val f0 = minFreq * (maxFreq / minFreq).pow(band / 32f)
            val f1 = minFreq * (maxFreq / minFreq).pow((band + 1) / 32f)
            val bin0 = max(1, (f0 * fftSize / sampleRate).toInt())
            val bin1 = min(numBins - 1, max(bin0, (f1 * fftSize / sampleRate).toInt()))

            var peakMag = 0f
            for (b in bin0..bin1) {
                val mag = hypot(real[b], imag[b]) / (fftSize * 0.25f)
                if (mag > peakMag) peakMag = mag
            }
            val db = 20f * log10(max(peakMag, 1e-5f))
            val norm = ((db + 64f) / 64f).coerceIn(0f, 1f)
            val prev = smoothedBands[band]
            val smoothed = if (norm > prev) {
                prev + (norm - prev) * 0.65f
            } else {
                prev * 0.84f + norm * 0.16f
            }
            smoothedBands[band] = smoothed
            bands.add(smoothed)
        }
        return bands
    }

    private fun fftInPlace(re: FloatArray, im: FloatArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val half = len shr 1
            val angle = (-2.0 * PI / len)
            val wLenRe = cos(angle).toFloat()
            val wLenIm = sin(angle).toFloat()
            var i = 0
            while (i < n) {
                var wRe = 1f
                var wIm = 0f
                for (k in 0 until half) {
                    val uRe = re[i + k]
                    val uIm = im[i + k]
                    val idx = i + k + half
                    val tRe = re[idx] * wRe - im[idx] * wIm
                    val tIm = re[idx] * wIm + im[idx] * wRe
                    re[idx] = uRe - tRe
                    im[idx] = uIm - tIm
                    re[i + k] = uRe + tRe
                    im[i + k] = uIm + tIm
                    val nextRe = wRe * wLenRe - wIm * wLenIm
                    wIm = wRe * wLenIm + wIm * wLenRe
                    wRe = nextRe
                }
                i += len
            }
            len = len shl 1
        }
    }
}

fun dbToLinear(db: Float): Float {
    return if (db <= -59.5f) 0f else 10f.pow(db / 20f)
}

fun linearToNormMeter(linear: Float): Float {
    val db = 20f * log10(max(linear, 1e-4f))
    return ((db + 54f) / 57f).coerceIn(0f, 1f)
}
