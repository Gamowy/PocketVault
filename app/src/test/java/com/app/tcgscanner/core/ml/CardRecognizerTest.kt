package com.app.tcgscanner.core.ml

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import com.app.tcgscanner.models.RecognitionStatus
import com.app.tcgscanner.repositories.CardIndexData
import com.app.tcgscanner.testing.FakeCardEmbeddingEngine
import com.app.tcgscanner.testing.TestFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class CardRecognizerTest {

    @Test
    fun confidenceToPercent_matchesCalibratedThresholdsAndHandlesNonFinite() {
        assertEquals(50, CardRecognizer.confidenceToPercent(CardRecognizer.CONF_LOW))
        assertEquals(80, CardRecognizer.confidenceToPercent(CardRecognizer.CONF_HIGH))
        assertEquals(0, CardRecognizer.confidenceToPercent(Float.NaN))
        assertEquals(0, CardRecognizer.confidenceToPercent(Float.POSITIVE_INFINITY))
        assertEquals(0, CardRecognizer.confidenceToPercent(Float.NEGATIVE_INFINITY))
        assertTrue(CardRecognizer.confidenceToPercent(2.0f) in 95..100)
        assertTrue(CardRecognizer.confidenceToPercent(-1.0f) in 0..5)
    }

    @Test
    fun recognizeBitmap_ranksMatchingEmbeddingFirstAndComputesRecognizedStatus() {
        val cards = listOf(TestFixtures.charizardMeta, TestFixtures.furretMeta, TestFixtures.mewExMeta)
        val n = cards.size
        val embeddings = FloatArray(n * CardEmbedder.EMB_DIM)
        // Card 0 -> axis 0, Card 1 -> axis 1, Card 2 -> axis 2
        embeddings[0 * CardEmbedder.EMB_DIM + 0] = 1f
        embeddings[1 * CardEmbedder.EMB_DIM + 1] = 1f
        embeddings[2 * CardEmbedder.EMB_DIM + 2] = 1f

        val index = CardIndexData(
            cards = cards,
            embeddings = embeddings,
            phashFull = LongArray(n * 4),
            phashArt = LongArray(n * 4),
        )

        // Engine always predicts Card 1 (Furret) strongly
        val fakeEngine = FakeCardEmbeddingEngine {
            FloatArray(CardEmbedder.EMB_DIM).also { it[1] = 1f }
        }
        val recognizer = CardRecognizer(embedder = fakeEngine, index = index)

        val bitmap = Bitmap.createBitmap(250, 350, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.DKGRAY)
        }

        val result = recognizer.recognizeBitmap(bitmap, imagePath = "/tmp/test.jpg", topK = 3)
        bitmap.recycle()
        recognizer.close()

        assertEquals("/tmp/test.jpg", result.imagePath)
        assertEquals(3, result.topMatches.size)
        assertEquals(TestFixtures.furretMeta.id, result.topMatches.first().card.id)
        assertEquals(RecognitionStatus.RECOGNIZED, result.status)
        assertTrue(result.margin > 0.5f)
        assertTrue(fakeEngine.closed)
        assertTrue(fakeEngine.inferCallCount > 0)
    }

    @Test
    fun recognizeBitmap_whenNoStrongMatch_returnsNotRecognized() {
        val cards = listOf(TestFixtures.charizardMeta, TestFixtures.furretMeta)
        val n = cards.size
        val embeddings = FloatArray(n * CardEmbedder.EMB_DIM)
        embeddings[0 * CardEmbedder.EMB_DIM + 0] = 1f
        embeddings[1 * CardEmbedder.EMB_DIM + 1] = 1f

        val index = CardIndexData(
            cards = cards,
            embeddings = embeddings,
            phashFull = LongArray(n * 4) { -1L },
            phashArt = LongArray(n * 4) { -1L },
        )

        // Orthogonal embedding -> 0 similarity to all cards, 0 margin
        val fakeEngine = FakeCardEmbeddingEngine {
            FloatArray(CardEmbedder.EMB_DIM).also { it[2] = 1f }
        }
        val recognizer = CardRecognizer(embedder = fakeEngine, index = index)
        val bitmap = Bitmap.createBitmap(250, 350, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.BLACK)
        }

        val result = recognizer.recognizeBitmap(bitmap, imagePath = "/tmp/unknown.jpg", topK = 2)
        bitmap.recycle()
        recognizer.close()

        assertEquals(RecognitionStatus.NOT_RECOGNIZED, result.status)
        assertEquals(0f, result.margin, 0.001f)
    }
}
