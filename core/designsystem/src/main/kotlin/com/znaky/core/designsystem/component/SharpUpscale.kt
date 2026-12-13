package com.znaky.core.designsystem.component

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Enlarges an ARGB picture with a Lanczos-3 filter.
 *
 * The official question pictures are about 500–600 px wide, but a phone shows them about 1000 px wide.
 * Left to the GPU they are stretched with a plain bilinear filter, which makes lines and digits soft.
 * Lanczos is the classic sharper resampling filter (the one photo editors use for «Resize»): it only
 * interpolates between the original pixels, it adds nothing that is not in the picture and the file
 * in the app stays the untouched original.
 */
internal object SharpUpscale {

    private const val A = 3

    private fun lanczos(x: Double): Double {
        if (x == 0.0) return 1.0
        if (abs(x) >= A) return 0.0
        val px = PI * x
        return A * sin(px) * sin(px / A) / (px * px)
    }

    /** Weights of the source pixels for every target pixel along one axis. */
    private class Taps(val start: IntArray, val weights: Array<DoubleArray>)

    private fun taps(src: Int, dst: Int): Taps {
        val scale = src.toDouble() / dst
        val start = IntArray(dst)
        val weights = Array(dst) { i ->
            val center = (i + 0.5) * scale - 0.5
            val first = floor(center).toInt() - A + 1
            start[i] = first
            val w = DoubleArray(2 * A) { k -> lanczos(center - (first + k)) }
            val sum = w.sum()
            for (k in w.indices) w[k] /= sum
            w
        }
        return Taps(start, weights)
    }

    /** Returns [dstW]×[dstH] pixels; only enlarging is meant (for shrinking the platform filter is fine). */
    fun upscale(pixels: IntArray, w: Int, h: Int, dstW: Int, dstH: Int): IntArray {
        val tx = taps(w, dstW)
        val ty = taps(h, dstH)
        // Horizontal pass: w×h → dstW×h, four channels as doubles.
        val mid = DoubleArray(dstW * h * 4)
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until dstW) {
                var a = 0.0; var r = 0.0; var g = 0.0; var b = 0.0
                val s = tx.start[x]
                val wt = tx.weights[x]
                for (k in wt.indices) {
                    val p = pixels[row + (s + k).coerceIn(0, w - 1)]
                    val f = wt[k]
                    a += f * (p ushr 24); r += f * ((p shr 16) and 0xFF); g += f * ((p shr 8) and 0xFF); b += f * (p and 0xFF)
                }
                val o = (y * dstW + x) * 4
                mid[o] = a; mid[o + 1] = r; mid[o + 2] = g; mid[o + 3] = b
            }
        }
        // Vertical pass: dstW×h → dstW×dstH.
        val out = IntArray(dstW * dstH)
        for (y in 0 until dstH) {
            val s = ty.start[y]
            val wt = ty.weights[y]
            for (x in 0 until dstW) {
                var a = 0.0; var r = 0.0; var g = 0.0; var b = 0.0
                for (k in wt.indices) {
                    val o = ((s + k).coerceIn(0, h - 1) * dstW + x) * 4
                    val f = wt[k]
                    a += f * mid[o]; r += f * mid[o + 1]; g += f * mid[o + 2]; b += f * mid[o + 3]
                }
                out[y * dstW + x] = (clamp(a) shl 24) or (clamp(r) shl 16) or (clamp(g) shl 8) or clamp(b)
            }
        }
        return out
    }

    private fun clamp(v: Double): Int = v.roundToInt().coerceIn(0, 255)

    /** Target size for a picture shown [targetW] px wide: never smaller than the original, at most 4×. */
    fun targetSize(w: Int, h: Int, targetW: Int): Pair<Int, Int>? {
        if (w <= 0 || h <= 0 || targetW <= w) return null
        val dw = minOf(targetW, w * 4)
        return dw to ceil(h.toDouble() * dw / w).toInt()
    }
}
