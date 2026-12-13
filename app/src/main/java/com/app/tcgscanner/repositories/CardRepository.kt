package com.app.tcgscanner.repositories

import android.content.Context
import com.app.tcgscanner.models.CardMeta
import com.app.tcgscanner.core.ml.CardEmbedder
import kotlinx.serialization.json.Json
import java.nio.ByteBuffer
import java.nio.ByteOrder

class CardIndexData(
    val cards: List<CardMeta>,
    /** Flattened [nCards * 960] float32 row-major embedding matrix. */
    val embeddings: FloatArray,
    /** Flattened [nCards * 4] LongArray for 256-bit full-card pHash. */
    val phashFull: LongArray,
    /** Flattened [nCards * 4] LongArray for 256-bit art-box pHash. */
    val phashArt: LongArray,
) {
    val size: Int get() = cards.size
    private val cardsById: Map<String, CardMeta> = cards.associateBy { it.id }

    fun findById(id: String): CardMeta? = cardsById[id]
}

fun interface CardIndexLoader {
    fun load(): CardIndexData
}

fun interface CardCatalogLoader {
    fun load(): List<CardMeta>
}

object CardRepository {
    private val json = Json { ignoreUnknownKeys = true }

    fun loadCatalogFromAssets(context: Context): List<CardMeta> {
        val metaJson = context.assets.open("cards_meta.json").bufferedReader().use { it.readText() }
        return json.decodeFromString<List<CardMeta>>(metaJson)
    }

    fun loadFromAssets(context: Context): CardIndexData {
        val assets = context.assets

        val cards = loadCatalogFromAssets(context)
        val n = cards.size

        // Load card_embeddings.f16 (little-endian IEEE-754 float16, n * 960 * 2 bytes)
        val embBytes = assets.open("card_embeddings.f16").use { it.readBytes() }
        val expectedEmbBytes = n * CardEmbedder.EMB_DIM * 2
        require(embBytes.size == expectedEmbBytes) {
            "Expected $expectedEmbBytes bytes in card_embeddings.f16, got ${embBytes.size}"
        }
        val embBuffer = ByteBuffer.wrap(embBytes).order(ByteOrder.LITTLE_ENDIAN)
        val embeddings = FloatArray(n * CardEmbedder.EMB_DIM)
        for (i in embeddings.indices) {
            embeddings[i] = halfToFloat(embBuffer.short.toInt() and 0xFFFF)
        }

        // Load card_phash.bin (n * 64 bytes: 32 bytes full pHash + 32 bytes art pHash)
        val phBytes = assets.open("card_phash.bin").use { it.readBytes() }
        val expectedPhBytes = n * 64
        require(phBytes.size == expectedPhBytes) {
            "Expected $expectedPhBytes bytes in card_phash.bin, got ${phBytes.size}"
        }
        val phBuffer = ByteBuffer.wrap(phBytes).order(ByteOrder.BIG_ENDIAN)
        val phashFull = LongArray(n * 4)
        val phashArt = LongArray(n * 4)
        for (i in 0 until n) {
            val base = i * 4
            for (w in 0 until 4) phashFull[base + w] = phBuffer.long
            for (w in 0 until 4) phashArt[base + w] = phBuffer.long
        }

        return CardIndexData(
            cards = cards,
            embeddings = embeddings,
            phashFull = phashFull,
            phashArt = phashArt,
        )
    }

    /**
     * Converts IEEE-754 binary16 (in lower 16 bits of [halfBits]) to IEEE-754 binary32 [Float].
     */
    private fun halfToFloat(halfBits: Int): Float {
        val sign = (halfBits ushr 15) and 0x0001
        var exp = (halfBits ushr 10) and 0x001F
        var mant = halfBits and 0x03FF

        val floatBits = when (exp) {
            0 -> {
                if (mant == 0) {
                    sign shl 31
                } else {
                    // Subnormal half -> normalize
                    while ((mant and 0x0400) == 0) {
                        mant = mant shl 1
                        exp -= 1
                    }
                    exp += 1
                    mant = mant and 0x03FF.inv()
                    (sign shl 31) or ((exp + 112) shl 23) or (mant shl 13)
                }
            }
            31 -> {
                // Inf or NaN
                (sign shl 31) or 0x7F800000 or (mant shl 13)
            }
            else -> {
                (sign shl 31) or ((exp + 112) shl 23) or (mant shl 13)
            }
        }
        return Float.fromBits(floatBits)
    }
}
