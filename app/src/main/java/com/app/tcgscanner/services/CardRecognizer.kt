package com.app.tcgscanner.services

import android.graphics.Bitmap
import android.os.SystemClock
import com.app.tcgscanner.models.CardMatch
import com.app.tcgscanner.models.RecognitionResult
import com.app.tcgscanner.models.RecognitionStatus
import com.app.tcgscanner.repositories.CardIndexData
import com.app.tcgscanner.utils.CardImageProcessor
import java.lang.Long.bitCount

/**
 * Combines LiteRT [CardEmbedder] embeddings and 256-bit pHash similarity
 * matching `android_reference.py` (`hybrid = emb_sim + 0.5 * phash_sim`).
 */
class CardRecognizer(
    private val embedder: CardEmbedder,
    val index: CardIndexData,
) : AutoCloseable {

    private data class CandidateScore(
        val topHybrid: Float,
        val candidateIndex: Int,
        val rotationDegrees: Int,
        val embSim: FloatArray,
        val phashSim: FloatArray,
        val hybrid: FloatArray,
    )

    fun recognizeBitmap(
        bitmap: Bitmap,
        imagePath: String,
        topK: Int = 5,
    ): RecognitionResult {
        val startMs = SystemClock.elapsedRealtime()
        val frameRgb = CardImageProcessor.bitmapToCardFrameRgb(bitmap)
        val crops = CardImageProcessor.frameCrops(frameRgb)

        var best: CandidateScore? = null
        for ((ci, cardCrop) in crops.withIndex()) {
            for (rot in intArrayOf(0, 180)) {
                val oriented = if (rot == 0) cardCrop else CardImageProcessor.rotate180(cardCrop)
                val scored = scoreCard(oriented, ci, rot)
                if (best == null || scored.topHybrid > best.topHybrid) {
                    best = scored
                }
            }
        }

        val winner = checkNotNull(best)
        val (confidence, margin) = computeConfidence(winner.hybrid)
        val status = when {
            confidence >= CONF_HIGH -> RecognitionStatus.RECOGNIZED
            confidence >= CONF_LOW -> RecognitionStatus.UNCERTAIN
            else -> RecognitionStatus.NOT_RECOGNIZED
        }

        val topIndices = topKIndices(winner.hybrid, topK)
        val topMatches = topIndices.map { idx ->
            CardMatch(
                card = index.cards[idx],
                row = idx,
                hybridScore = winner.hybrid[idx],
                embSim = winner.embSim[idx],
                phashSim = winner.phashSim[idx],
            )
        }

        return RecognitionResult(
            imagePath = imagePath,
            status = status,
            confidence = confidence,
            margin = margin,
            rotationDegrees = winner.rotationDegrees,
            bestInset = CardImageProcessor.INSETS[winner.candidateIndex],
            topMatches = topMatches,
            inferenceTimeMs = SystemClock.elapsedRealtime() - startMs,
        )
    }

    private fun scoreCard(
        card: CardImageProcessor.RgbImage,
        candidateIndex: Int,
        rotationDegrees: Int,
    ): CandidateScore {
        val input = CardImageProcessor.toModelInput(card)
        val embedding = embedder.infer(input)
        val (fullBits, artBits) = CardImageProcessor.cardPhash(card)

        val n = index.size
        val embDim = CardEmbedder.EMB_DIM
        val dbEmb = index.embeddings
        val dbFull = index.phashFull
        val dbArt = index.phashArt

        val embSim = FloatArray(n)
        val phashSim = FloatArray(n)
        val hybrid = FloatArray(n)
        var maxHybrid = Float.NEGATIVE_INFINITY

        val f0 = fullBits[0]
        val f1 = fullBits[1]
        val f2 = fullBits[2]
        val f3 = fullBits[3]
        val a0 = artBits[0]
        val a1 = artBits[1]
        val a2 = artBits[2]
        val a3 = artBits[3]

        for (i in 0 until n) {
            val embOffset = i * embDim
            var dot = 0f
            for (d in 0 until embDim) {
                dot += dbEmb[embOffset + d] * embedding[d]
            }

            val phOffset = i * 4
            val distFull = bitCount(dbFull[phOffset] xor f0) +
                bitCount(dbFull[phOffset + 1] xor f1) +
                bitCount(dbFull[phOffset + 2] xor f2) +
                bitCount(dbFull[phOffset + 3] xor f3)
            val distArt = bitCount(dbArt[phOffset] xor a0) +
                bitCount(dbArt[phOffset + 1] xor a1) +
                bitCount(dbArt[phOffset + 2] xor a2) +
                bitCount(dbArt[phOffset + 3] xor a3)

            val phSim = 0.5f * (1.0f - distFull / 256.0f) + 0.5f * (1.0f - distArt / 256.0f)
            val hyb = dot + PHASH_WEIGHT * phSim

            embSim[i] = dot
            phashSim[i] = phSim
            hybrid[i] = hyb
            if (hyb > maxHybrid) {
                maxHybrid = hyb
            }
        }

        return CandidateScore(
            topHybrid = maxHybrid,
            candidateIndex = candidateIndex,
            rotationDegrees = rotationDegrees,
            embSim = embSim,
            phashSim = phashSim,
            hybrid = hybrid,
        )
    }

    private fun computeConfidence(hybrid: FloatArray): Pair<Float, Float> {
        var bestIdx = 0
        var bestVal = hybrid[0]
        for (i in 1 until hybrid.size) {
            if (hybrid[i] > bestVal) {
                bestVal = hybrid[i]
                bestIdx = i
            }
        }
        val bestName = index.cards[bestIdx].name
        var otherBest = Float.NEGATIVE_INFINITY
        for (i in hybrid.indices) {
            if (index.cards[i].name != bestName && hybrid[i] > otherBest) {
                otherBest = hybrid[i]
            }
        }
        val margin = bestVal - otherBest
        return (bestVal + margin) to margin
    }

    private fun topKIndices(scores: FloatArray, k: Int): List<Int> {
        val count = minOf(k, scores.size)
        val topIdx = IntArray(count) { -1 }
        val topVal = FloatArray(count) { Float.NEGATIVE_INFINITY }

        for (i in scores.indices) {
            val v = scores[i]
            if (v <= topVal[count - 1]) continue
            var pos = count - 1
            while (pos > 0 && v > topVal[pos - 1]) {
                topVal[pos] = topVal[pos - 1]
                topIdx[pos] = topIdx[pos - 1]
                pos--
            }
            topVal[pos] = v
            topIdx[pos] = i
        }
        return topIdx.filter { it >= 0 }
    }

    override fun close() {
        embedder.close()
    }

    companion object {
        const val PHASH_WEIGHT = 0.5f
        const val CONF_HIGH = 1.06f
        const val CONF_LOW = 0.92f
    }
}
