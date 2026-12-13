package com.app.tcgscanner.core.ml

import android.content.Context
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.CompiledModel
import com.google.ai.edge.litert.Environment
import com.google.ai.edge.litert.TensorBuffer

private val environment by lazy { Environment.create() }

interface CardEmbeddingEngine : AutoCloseable {
    fun infer(input: FloatArray): FloatArray
}

fun interface CardEmbedderFactory {
    fun create(accelerator: Accelerator): CardEmbeddingEngine
}

class CardEmbedder(
    context: Context,
    accelerator: Accelerator,
) : CardEmbeddingEngine {

    private val model = CompiledModel.create(
        context.assets,
        MODEL_ASSET_NAME,
        CompiledModel.Options(accelerator),
        environment,
    )
    private val inputs = mutableListOf<TensorBuffer>()
    private val outputs = mutableListOf<TensorBuffer>()

    init {
        try {
            inputs += model.createInputBuffers()
            outputs += model.createOutputBuffers()
            // Warm-up inference so shader/graph compilation doesn't stall first scan.
            infer(FloatArray(INPUT_SIZE))
        } catch (e: Exception) {
            close()
            throw e
        }
    }

    override fun infer(input: FloatArray): FloatArray {
        require(input.size == INPUT_SIZE) {
            "Expected $INPUT_SIZE floats, got ${input.size}"
        }
        inputs[0].writeFloat(input)
        model.run(inputs, outputs)
        return outputs[0].readFloat()
    }

    override fun close() {
        (inputs + outputs).forEach { it.close() }
        inputs.clear()
        outputs.clear()
        model.close()
    }

    companion object {
        const val MODEL_ASSET_NAME = "card_embedder_fp16.tflite"
        const val EMB_SIZE = 224
        const val EMB_DIM = 960
        const val INPUT_SIZE = EMB_SIZE * EMB_SIZE * 3
    }
}
