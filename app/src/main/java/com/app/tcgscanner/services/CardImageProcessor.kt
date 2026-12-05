package com.app.tcgscanner.services

import android.graphics.Bitmap
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Kotlin 1:1 port of the image preprocessing, separable INTER_AREA resize,
 * and 256-bit DCT pHash logic from `android_reference.py`.
 */
object CardImageProcessor {
    const val CARD_W = 400
    const val CARD_H = 560
    const val EMB_SIZE = 224

    // ART_BOX = (32, 56, 368, 280) on a 400x560 card
    private const val ART_X0 = 32
    private const val ART_Y0 = 56
    private const val ART_X1 = 368
    private const val ART_Y1 = 280

    val INSETS = floatArrayOf(0.0f, 0.02f, 0.04f, 0.06f, 0.08f)

    // _DCT[u][x] = cos(pi * u * (2*x + 1) / 128.0) for u in 0..15, x in 0..63
    private val dctMatrix = Array(16) { u ->
        DoubleArray(64) { x ->
            cos(PI * u * (2 * x + 1) / 128.0)
        }
    }

    data class RgbImage(
        val width: Int,
        val height: Int,
        /** RGB bytes, length = width * height * 3, values in 0..255. */
        val rgb: ByteArray,
    )

    private class AxisWeights(
        val startIndices: IntArray,
        val endIndices: IntArray,
        val rowWeights: Array<DoubleArray>,
    )

    private fun computeAxisWeights(nIn: Int, nOut: Int): AxisWeights {
        val s = nIn.toDouble() / nOut.toDouble()
        val starts = IntArray(nOut)
        val ends = IntArray(nOut)
        val rows = Array(nOut) { DoubleArray(0) }

        if (s >= 1.0) {
            for (i in 0 until nOut) {
                val a = i * s
                val b = (i + 1) * s
                val jStart = floor(a).toInt()
                val jEnd = min(nIn, ceil(b).toInt())
                starts[i] = jStart
                ends[i] = jEnd
                val w = DoubleArray(max(0, jEnd - jStart))
                for (j in jStart until jEnd) {
                    w[j - jStart] = (min(b, j + 1.0) - max(a, j.toDouble())) / s
                }
                rows[i] = w
            }
        } else {
            for (i in 0 until nOut) {
                val x = (i + 0.5) * s - 0.5
                val j = floor(x).toInt()
                val f = x - j
                val j0 = min(max(j, 0), nIn - 1)
                val j1 = min(max(j + 1, 0), nIn - 1)
                val jStart = min(j0, j1)
                val jEnd = max(j0, j1) + 1
                starts[i] = jStart
                ends[i] = jEnd
                val w = DoubleArray(jEnd - jStart)
                w[j0 - jStart] += 1.0 - f
                w[j1 - jStart] += f
                rows[i] = w
            }
        }
        return AxisWeights(starts, endIndices = ends, rowWeights = rows)
    }

    /**
     * Converts an Android [Bitmap] into an [RgbImage] cropped around the centered
     * 5:7 card framing region (matching the scanner's 5:7 guide overlay + ~5% margin).
     */
    fun bitmapToCardFrameRgb(bitmap: Bitmap): RgbImage {
        val argbBitmap = if (bitmap.config == Bitmap.Config.ARGB_8888) {
            bitmap
        } else {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
        }
        val srcW = argbBitmap.width
        val srcH = argbBitmap.height

        // Match the 0.76f centered 5:7 guide box + ~5% margin on each side (~0.84f width).
        val targetAspect = CARD_W.toFloat() / CARD_H.toFloat()
        var cropW = (srcW * 0.84f).toInt().coerceAtLeast(1)
        var cropH = (cropW / targetAspect).toInt().coerceAtLeast(1)
        if (cropH > srcH) {
            cropH = (srcH * 0.94f).toInt().coerceAtLeast(1)
            cropW = (cropH * targetAspect).toInt().coerceAtLeast(1)
        }
        cropW = cropW.coerceAtMost(srcW)
        cropH = cropH.coerceAtMost(srcH)

        val offsetX = (srcW - cropW) / 2
        val offsetY = (srcH - cropH) / 2

        val pixels = IntArray(cropW * cropH)
        argbBitmap.getPixels(pixels, 0, cropW, offsetX, offsetY, cropW, cropH)
        if (argbBitmap !== bitmap) {
            argbBitmap.recycle()
        }

        val rgb = ByteArray(cropW * cropH * 3)
        for (i in pixels.indices) {
            val p = pixels[i]
            val base = i * 3
            rgb[base] = ((p shr 16) and 0xFF).toByte()
            rgb[base + 1] = ((p shr 8) and 0xFF).toByte()
            rgb[base + 2] = (p and 0xFF).toByte()
        }
        return RgbImage(width = cropW, height = cropH, rgb = rgb)
    }

    fun cropAndResize(
        src: RgbImage,
        x0: Int,
        y0: Int,
        x1: Int,
        y1: Int,
        dstW: Int,
        dstH: Int,
    ): RgbImage {
        val cropW = (x1 - x0).coerceAtLeast(1)
        val cropH = (y1 - y0).coerceAtLeast(1)
        val wy = computeAxisWeights(cropH, dstH)
        val wx = computeAxisWeights(cropW, dstW)

        // Vertical pass: (dstH, cropW, 3)
        val intermediate = DoubleArray(dstH * cropW * 3)
        for (oy in 0 until dstH) {
            val ys = wy.startIndices[oy]
            val ye = wy.endIndices[oy]
            val weightsY = wy.rowWeights[oy]
            val outRowOffset = oy * cropW * 3

            for (iy in ys until ye) {
                val wY = weightsY[iy - ys]
                val srcRowOffset = ((y0 + iy) * src.width + x0) * 3
                for (ix in 0 until cropW) {
                    val sIdx = srcRowOffset + ix * 3
                    val dIdx = outRowOffset + ix * 3
                    intermediate[dIdx] += wY * (src.rgb[sIdx].toInt() and 0xFF)
                    intermediate[dIdx + 1] += wY * (src.rgb[sIdx + 1].toInt() and 0xFF)
                    intermediate[dIdx + 2] += wY * (src.rgb[sIdx + 2].toInt() and 0xFF)
                }
            }
        }

        // Horizontal pass: (dstH, dstW, 3) rounded to u8
        val out = ByteArray(dstH * dstW * 3)
        for (oy in 0 until dstH) {
            val interRowOffset = oy * cropW * 3
            val outRowOffset = oy * dstW * 3
            for (ox in 0 until dstW) {
                val xs = wx.startIndices[ox]
                val xe = wx.endIndices[ox]
                val weightsX = wx.rowWeights[ox]
                var r = 0.0
                var g = 0.0
                var b = 0.0
                for (ix in xs until xe) {
                    val wX = weightsX[ix - xs]
                    val idx = interRowOffset + ix * 3
                    r += wX * intermediate[idx]
                    g += wX * intermediate[idx + 1]
                    b += wX * intermediate[idx + 2]
                }
                val outIdx = outRowOffset + ox * 3
                out[outIdx] = floor(r + 0.5).toInt().coerceIn(0, 255).toByte()
                out[outIdx + 1] = floor(g + 0.5).toInt().coerceIn(0, 255).toByte()
                out[outIdx + 2] = floor(b + 0.5).toInt().coerceIn(0, 255).toByte()
            }
        }
        return RgbImage(width = dstW, height = dstH, rgb = out)
    }

    fun frameCrops(frame: RgbImage, insets: FloatArray = INSETS): List<RgbImage> {
        val w = frame.width
        val h = frame.height
        return insets.map { t ->
            val x0 = (t * w).toInt()
            val x1 = (w - t * w).toInt()
            val y0 = (t * h).toInt()
            val y1 = (h - t * h).toInt()
            cropAndResize(frame, x0, y0, x1, y1, CARD_W, CARD_H)
        }
    }

    fun rotate180(card: RgbImage): RgbImage {
        val nPixels = card.width * card.height
        val out = ByteArray(card.rgb.size)
        for (i in 0 until nPixels) {
            val srcBase = i * 3
            val dstBase = (nPixels - 1 - i) * 3
            out[dstBase] = card.rgb[srcBase]
            out[dstBase + 1] = card.rgb[srcBase + 1]
            out[dstBase + 2] = card.rgb[srcBase + 2]
        }
        return RgbImage(width = card.width, height = card.height, rgb = out)
    }

    fun toModelInput(card: RgbImage): FloatArray {
        val resized = cropAndResize(card, 0, 0, card.width, card.height, EMB_SIZE, EMB_SIZE)
        val out = FloatArray(resized.rgb.size)
        for (i in resized.rgb.indices) {
            out[i] = (resized.rgb[i].toInt() and 0xFF) / 255.0f
        }
        return out
    }

    /**
     * Computes both 256-bit pHashes (full card and art box) packed as 4 Longs each
     * in MSB-first bit order matching `numpy.packbits(..., axis=1)`.
     */
    fun cardPhash(card: RgbImage): Pair<LongArray, LongArray> {
        val full = phashBits(card, 0, 0, card.width, card.height)
        val art = phashBits(card, ART_X0, ART_Y0, ART_X1, ART_Y1)
        return full to art
    }

    private fun phashBits(
        img: RgbImage,
        x0: Int,
        y0: Int,
        x1: Int,
        y1: Int,
    ): LongArray {
        val cropW = x1 - x0
        val cropH = y1 - y0
        val gray = DoubleArray(cropW * cropH)
        for (y in 0 until cropH) {
            val srcRow = ((y0 + y) * img.width + x0) * 3
            val dstRow = y * cropW
            for (x in 0 until cropW) {
                val idx = srcRow + x * 3
                val r = (img.rgb[idx].toInt() and 0xFF).toDouble()
                val g = (img.rgb[idx + 1].toInt() and 0xFF).toDouble()
                val b = (img.rgb[idx + 2].toInt() and 0xFF).toDouble()
                gray[dstRow + x] = floor(0.299 * r + 0.587 * g + 0.114 * b + 0.5)
            }
        }

        val g64 = resizeGrayNoRound(gray, cropW, cropH, 64, 64)

        // temp = g64 @ _DCT.T -> (64, 16)
        val temp = DoubleArray(64 * 16)
        for (y in 0 until 64) {
            val gRow = y * 64
            val tRow = y * 16
            for (v in 0 until 16) {
                val dctRow = dctMatrix[v]
                var sum = 0.0
                for (x in 0 until 64) {
                    sum += g64[gRow + x] * dctRow[x]
                }
                temp[tRow + v] = sum
            }
        }

        // d = _DCT @ temp -> (16, 16)
        val d = DoubleArray(256)
        for (u in 0 until 16) {
            val dctRow = dctMatrix[u]
            val dRow = u * 16
            for (v in 0 until 16) {
                var sum = 0.0
                for (y in 0 until 64) {
                    sum += dctRow[y] * temp[y * 16 + v]
                }
                d[dRow + v] = sum
            }
        }

        val sorted = d.copyOf().apply { sort() }
        val median = (sorted[127] + sorted[128]) / 2.0

        val packed = LongArray(4)
        for (idx in 0 until 256) {
            if (d[idx] > median) {
                val wordIdx = idx ushr 6
                val bitShift = 63 - (idx and 63)
                packed[wordIdx] = packed[wordIdx] or (1L shl bitShift)
            }
        }
        return packed
    }

    private fun resizeGrayNoRound(
        gray: DoubleArray,
        srcW: Int,
        srcH: Int,
        dstW: Int,
        dstH: Int,
    ): DoubleArray {
        val wy = computeAxisWeights(srcH, dstH)
        val wx = computeAxisWeights(srcW, dstW)

        val intermediate = DoubleArray(dstH * srcW)
        for (oy in 0 until dstH) {
            val ys = wy.startIndices[oy]
            val ye = wy.endIndices[oy]
            val weightsY = wy.rowWeights[oy]
            val outRow = oy * srcW
            for (iy in ys until ye) {
                val wY = weightsY[iy - ys]
                val srcRow = iy * srcW
                for (ix in 0 until srcW) {
                    intermediate[outRow + ix] += wY * gray[srcRow + ix]
                }
            }
        }

        val out = DoubleArray(dstH * dstW)
        for (oy in 0 until dstH) {
            val interRow = oy * srcW
            val outRow = oy * dstW
            for (ox in 0 until dstW) {
                val xs = wx.startIndices[ox]
                val xe = wx.endIndices[ox]
                val weightsX = wx.rowWeights[ox]
                var sum = 0.0
                for (ix in xs until xe) {
                    sum += weightsX[ix - xs] * intermediate[interRow + ix]
                }
                out[outRow + ox] = sum
            }
        }
        return out
    }
}
