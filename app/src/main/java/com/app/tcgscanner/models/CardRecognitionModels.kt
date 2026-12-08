package com.app.tcgscanner.models

import kotlinx.serialization.Serializable

@Serializable
data class CardMeta(
    val id: String,
    val name: String,
    val set_id: String,
    val set_name: String,
    val localId: String,
)

enum class RecognitionStatus {
    RECOGNIZED,
    UNCERTAIN,
    NOT_RECOGNIZED,
}

data class CardMatch(
    val card: CardMeta,
    val row: Int,
    val hybridScore: Float,
    val embSim: Float,
    val phashSim: Float,
    val confidence: Float,
)

data class RecognitionResult(
    val imagePath: String,
    val status: RecognitionStatus,
    val confidence: Float,
    val margin: Float,
    val rotationDegrees: Int,
    val bestInset: Float,
    val topMatches: List<CardMatch>,
    val inferenceTimeMs: Long,
)
