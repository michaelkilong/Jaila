package com.eimemes.jaila.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Mixed-radix complex FFT for any size whose prime factors are small
 * (6144 = 2^11*3, 7680 = 2^9*3*5, 4096, 2048 ...). Thread-safe: all scratch is per call.
 * inverse = true is unnormalised (caller divides by n).
 */
class Fft(val n: Int) {
    private val cosT = FloatArray(n) { cos(2.0 * PI * it / n).toFloat() }
    private val sinT = FloatArray(n) { sin(2.0 * PI * it / n).toFloat() }
    private val factors: IntArray

    init {
        val f = ArrayList<Int>()
        var m = n
        var p = 2
        while (m > 1) {
            if (m % p == 0) { f.add(p); m /= p } else p++
        }
        factors = f.toIntArray()
    }

    fun transform(re: FloatArray, im: FloatArray, inverse: Boolean) {
        val yr = FloatArray(n)
        val yi = FloatArray(n)
        val sr = Array(factors.size) { FloatArray(factors[it]) }
        val si = Array(factors.size) { FloatArray(factors[it]) }
        rec(re, im, 0, 1, yr, yi, 0, n, 0, if (inverse) 1f else -1f, sr, si)
        System.arraycopy(yr, 0, re, 0, n)
        System.arraycopy(yi, 0, im, 0, n)
    }

    private fun rec(
        xr: FloatArray, xi: FloatArray, xo: Int, xs: Int,
        yr: FloatArray, yi: FloatArray, yo: Int,
        len: Int, fi: Int, sign: Float,
        scratchR: Array<FloatArray>, scratchI: Array<FloatArray>,
    ) {
        if (len == 1) {
            yr[yo] = xr[xo]
            yi[yo] = xi[xo]
            return
        }
        val p = factors[fi]
        val m = len / p
        for (q in 0 until p) {
            rec(xr, xi, xo + q * xs, xs * p, yr, yi, yo + q * m, m, fi + 1, sign, scratchR, scratchI)
        }
        val step = n / len
        val tr = scratchR[fi]
        val ti = scratchI[fi]
        for (k in 0 until m) {
            for (q in 0 until p) {
                tr[q] = yr[yo + q * m + k]
                ti[q] = yi[yo + q * m + k]
            }
            for (r in 0 until p) {
                val base = k + r * m
                var sumR = 0f
                var sumI = 0f
                for (q in 0 until p) {
                    val idx = ((q * base) % len) * step
                    val c = cosT[idx]
                    val s = sign * sinT[idx]
                    sumR += tr[q] * c - ti[q] * s
                    sumI += tr[q] * s + ti[q] * c
                }
                yr[yo + base] = sumR
                yi[yo + base] = sumI
            }
        }
    }
}
