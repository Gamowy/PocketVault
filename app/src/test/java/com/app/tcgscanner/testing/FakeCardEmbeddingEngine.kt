package com.app.tcgscanner.testing

import com.app.tcgscanner.core.ml.CardEmbedder
import com.app.tcgscanner.core.ml.CardEmbeddingEngine

class FakeCardEmbeddingEngine(
    private val inferBlock: (FloatArray) -> FloatArray = {
        FloatArray(CardEmbedder.EMB_DIM).also { it[0] = 1f }
    },
) : CardEmbeddingEngine {

    var closed: Boolean = false
        private set

    var inferCallCount: Int = 0
        private set

    override fun infer(input: FloatArray): FloatArray {
        inferCallCount++
        return inferBlock(input)
    }

    override fun close() {
        closed = true
    }
}
