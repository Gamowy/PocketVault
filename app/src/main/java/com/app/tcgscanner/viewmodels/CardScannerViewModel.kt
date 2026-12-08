package com.app.tcgscanner.viewmodels

import android.app.Application
import android.graphics.BitmapFactory
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.app.tcgscanner.R
import com.app.tcgscanner.db.TcgScannerDatabase
import com.app.tcgscanner.models.CardDetailsState
import com.app.tcgscanner.models.CardMeta
import com.app.tcgscanner.models.CardPricingState
import com.app.tcgscanner.models.RecognitionResult
import com.app.tcgscanner.repositories.CardIndexData
import com.app.tcgscanner.repositories.CardRepository
import com.app.tcgscanner.services.CardEmbedder
import com.app.tcgscanner.services.CardRecognizer
import com.app.tcgscanner.services.TcgDexFetch
import com.app.tcgscanner.services.resolveCardDetailInfo
import com.app.tcgscanner.services.resolveCardPricing
import com.app.tcgscanner.services.resolveImageUrl
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.LiteRtException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.Executors

sealed interface CardImageState {
    data object Loading : CardImageState
    data class Loaded(val highResUrl: String, val lowResUrl: String) : CardImageState
    data object Unavailable : CardImageState
}

data class CardScannerUiState(
    val isLoadingModel: Boolean = false,
    val ready: Boolean = false,
    val accelerator: Accelerator = Accelerator.CPU,
    val isRecognizing: Boolean = false,
    val result: RecognitionResult? = null,
    val error: String? = null,
    val totalIndexedCards: Int = 0,
    val cardImages: Map<String, CardImageState> = emptyMap(),
    val cardPricing: Map<String, CardPricingState> = emptyMap(),
    val cardDetails: Map<String, CardDetailsState> = emptyMap(),
)

class CardScannerViewModel(app: Application) : AndroidViewModel(app) {
    private val executor = Executors.newSingleThreadExecutor()
    private val scope = CoroutineScope(
        SupervisorJob() + executor.asCoroutineDispatcher(),
    )
    private val tcgDexFetch = TcgDexFetch(
        cachedCardDao = TcgScannerDatabase.getInstance(app).cachedCardDao(),
    )
    private val activeFetchJobs = mutableSetOf<Job>()

    private var recognizer: CardRecognizer? = null
    private var cachedIndex: CardIndexData? = null
    private var preferredAccelerator: Accelerator = Accelerator.GPU

    private val _uiState = MutableStateFlow(CardScannerUiState())
    val uiState: StateFlow<CardScannerUiState> = _uiState.asStateFlow()

    val cachedCardCount: StateFlow<Int> = tcgDexFetch.observeCachedCardCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0,
        )

    fun load(preferred: Accelerator = Accelerator.GPU) {
        preferredAccelerator = preferred
        scope.launch {
            loadModelLocked(preferred)
        }
    }

    private fun loadModelLocked(preferred: Accelerator): CardRecognizer? {
        recognizer?.let { return it }
        _uiState.update { it.copy(isLoadingModel = true, error = null) }

        val appContext = getApplication<Application>()

        val indexData = try {
            cachedIndex ?: CardRepository.loadFromAssets(appContext).also { cachedIndex = it }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isLoadingModel = false,
                    error = e.localizedMessage ?: appContext.getString(R.string.error_load_card_database),
                )
            }
            return null
        }

        val (embedder, selectedAccelerator) = try {
            CardEmbedder(appContext, preferred) to preferred
        } catch (gpuError: LiteRtException) {
            if (preferred != Accelerator.CPU) {
                try {
                    CardEmbedder(appContext, Accelerator.CPU) to Accelerator.CPU
                } catch (cpuError: LiteRtException) {
                    _uiState.update {
                        it.copy(
                            isLoadingModel = false,
                            error = cpuError.localizedMessage ?: appContext.getString(R.string.error_load_card_embedder),
                        )
                    }
                    return null
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoadingModel = false,
                        error = gpuError.localizedMessage ?: appContext.getString(R.string.error_load_card_embedder),
                    )
                }
                return null
            }
        }

        val createdRecognizer = CardRecognizer(embedder = embedder, index = indexData)
        recognizer = createdRecognizer
        _uiState.update {
            it.copy(
                isLoadingModel = false,
                ready = true,
                accelerator = selectedAccelerator,
                totalIndexedCards = indexData.size,
                error = null,
            )
        }
        return createdRecognizer
    }

    fun identifyCard(imagePath: String) {
        val currentResult = _uiState.value.result
        if (currentResult != null && currentResult.imagePath == imagePath) {
            return
        }

        _uiState.update { it.copy(isRecognizing = true, error = null) }

        scope.launch {
            val latestResult = _uiState.value.result
            if (latestResult != null && latestResult.imagePath == imagePath) {
                _uiState.update { it.copy(isRecognizing = false) }
                return@launch
            }

            val appContext = getApplication<Application>()
            val activeRecognizer = recognizer ?: loadModelLocked(preferredAccelerator)
            if (activeRecognizer == null) {
                _uiState.update { it.copy(isRecognizing = false) }
                return@launch
            }

            _uiState.update { it.copy(isRecognizing = true, error = null) }

            try {
                val file = File(imagePath)
                if (!file.exists()) {
                    _uiState.update {
                        it.copy(
                            isRecognizing = false,
                            error = appContext.getString(R.string.error_captured_image_not_found),
                        )
                    }
                    return@launch
                }

                val bitmap = BitmapFactory.decodeFile(imagePath)
                if (bitmap == null) {
                    _uiState.update {
                        it.copy(
                            isRecognizing = false,
                            error = appContext.getString(R.string.error_decode_captured_image),
                        )
                    }
                    return@launch
                }

                val recognitionResult = try {
                    activeRecognizer.recognizeBitmap(bitmap, imagePath)
                } finally {
                    bitmap.recycle()
                }
                Log.d("TEST", "DONE")
                _uiState.update {
                    it.copy(
                        isRecognizing = false,
                        result = recognitionResult,
                        error = null,
                    )
                }
                fetchCardDetails(recognitionResult.topMatches.map { it.card.id })
            } catch (e: LiteRtException) {
                _uiState.update {
                    it.copy(
                        isRecognizing = false,
                        error = e.localizedMessage ?: appContext.getString(R.string.error_litert_inference),
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isRecognizing = false,
                        error = e.localizedMessage ?: appContext.getString(R.string.error_card_recognition_failed),
                    )
                }
            }
        }
    }

    private fun fetchCardDetails(cardIds: List<String>) {
        val currentState = _uiState.value
        val idsToFetch = cardIds.distinct().filter { id ->
            val currentDetails = currentState.cardDetails[id]
            currentDetails == null || currentDetails is CardDetailsState.Unavailable
        }
        if (idsToFetch.isEmpty()) return

        _uiState.update { state ->
            state.copy(
                cardImages = state.cardImages + idsToFetch
                    .filter { state.cardImages[it] !is CardImageState.Loaded }
                    .associateWith { CardImageState.Loading },
                cardPricing = state.cardPricing + idsToFetch
                    .filter { state.cardPricing[it] !is CardPricingState.Loaded }
                    .associateWith { CardPricingState.Loading },
                cardDetails = state.cardDetails + idsToFetch
                    .filter { state.cardDetails[it] !is CardDetailsState.Loaded }
                    .associateWith { CardDetailsState.Loading },
            )
        }

        // Fetch all requested cards concurrently so cache hits resolve immediately
        // and uncached Top-5 candidates don't wait on one another.
        idsToFetch.forEach { cardId ->
            val job = viewModelScope.launch {
                val card = tcgDexFetch.fetchCardAsync(cardId)
                val highResUrl = card?.resolveImageUrl(highQuality = true)
                val lowResUrl = card?.resolveImageUrl(highQuality = false)
                val imageState = if (highResUrl != null && lowResUrl != null) {
                    CardImageState.Loaded(highResUrl = highResUrl, lowResUrl = lowResUrl)
                } else {
                    CardImageState.Unavailable
                }
                val pricingState = card?.resolveCardPricing()?.let { pricing ->
                    CardPricingState.Loaded(pricing)
                } ?: CardPricingState.Unavailable
                val detailsState = card?.resolveCardDetailInfo()?.let { details ->
                    CardDetailsState.Loaded(details)
                } ?: CardDetailsState.Unavailable

                _uiState.update { state ->
                    state.copy(
                        cardImages = state.cardImages + (cardId to imageState),
                        cardPricing = state.cardPricing + (cardId to pricingState),
                        cardDetails = state.cardDetails + (cardId to detailsState),
                    )
                }
            }
            activeFetchJobs.add(job)
            job.invokeOnCompletion { activeFetchJobs.remove(job) }
        }
    }

    fun loadCardDetails(cardId: String) {
        fetchCardDetails(listOf(cardId))
    }

    fun loadCardsDetails(cardIds: List<String>) {
        fetchCardDetails(cardIds)
    }

    fun clearCardCache() {
        activeFetchJobs.toList().forEach { it.cancel() }
        activeFetchJobs.clear()
        _uiState.update { state ->
            state.copy(
                cardImages = emptyMap(),
                cardPricing = emptyMap(),
                cardDetails = emptyMap(),
            )
        }
        viewModelScope.launch {
            tcgDexFetch.clearCache()
        }
    }

    fun findCardMeta(cardId: String): CardMeta? = cachedIndex?.findById(cardId)

    override fun onCleared() {
        tcgDexFetch.close()
        scope.launch {
            recognizer?.close()
            recognizer = null
        }.invokeOnCompletion {
            scope.cancel()
        }
        executor.shutdown()
    }
}
