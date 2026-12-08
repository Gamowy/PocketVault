package com.app.tcgscanner.ui.views

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.ScreenRotationAlt
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import com.app.tcgscanner.R
import com.app.tcgscanner.models.CardMatch
import com.app.tcgscanner.models.CardPricingState
import com.app.tcgscanner.models.PricingProvider
import com.app.tcgscanner.models.RecognitionResult
import com.app.tcgscanner.models.RecognitionStatus
import com.app.tcgscanner.models.TcgPlayerVariantType
import com.app.tcgscanner.models.formatCardPrice
import com.app.tcgscanner.services.CardRecognizer
import com.app.tcgscanner.ui.components.CardPricingStrip
import com.app.tcgscanner.ui.components.Chip
import com.app.tcgscanner.ui.components.POKEMON_CARD_ASPECT_RATIO
import com.app.tcgscanner.ui.components.PokeballEmblem
import com.app.tcgscanner.ui.components.PokedexScreenHeader
import com.app.tcgscanner.ui.components.TcgBackdrop
import com.app.tcgscanner.ui.components.TcgCardArtwork
import com.app.tcgscanner.ui.components.rememberHoloBorderBrush
import com.app.tcgscanner.ui.theme.TcgTheme
import com.app.tcgscanner.viewmodels.CardImageState
import com.app.tcgscanner.viewmodels.CardScannerUiState
import kotlinx.coroutines.flow.StateFlow

@Composable
fun ScanResultScreen(
    imagePath: String,
    scannerState: StateFlow<CardScannerUiState>,
    pricingProvider: PricingProvider,
    onIdentifyRequested: (imagePath: String) -> Unit,
    onLoadCardsDetails: (cardIds: List<String>) -> Unit,
    onAddToCollection: (cardId: String) -> Unit,
    onViewCardDetail: (cardId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentScannerState by scannerState.collectAsStateWithLifecycle()

    val result = currentScannerState.result?.takeIf { it.imagePath == imagePath }
    val scannerError = currentScannerState.error

    val missingCardIds = result?.topMatches
        ?.map { it.card.id }
        ?.filter { it !in currentScannerState.cardDetails }
        .orEmpty()

    LaunchedEffect(missingCardIds) {
        if (missingCardIds.isNotEmpty()) {
            onLoadCardsDetails(missingCardIds)
        }
    }

    val accentForStatus = when (result?.status) {
        RecognitionStatus.RECOGNIZED -> TcgTheme.colors.scanSuccess
        RecognitionStatus.UNCERTAIN -> TcgTheme.colors.scanWarning
        RecognitionStatus.NOT_RECOGNIZED -> MaterialTheme.colorScheme.error
        null -> TcgTheme.colors.holoAccent
    }

    TcgBackdrop(
        modifier = modifier.fillMaxSize(),
        accentColor = accentForStatus,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PokedexScreenHeader(
                title = stringResource(R.string.scan_result_title),
                onBack = dropUnlessResumed(block = onBack),
            )

            when {
                currentScannerState.isLoadingModel || currentScannerState.isRecognizing ||
                    (result == null && currentScannerState.error == null) -> {
                    ScanningProgressState(
                        message = if (currentScannerState.isLoadingModel) {
                            stringResource(R.string.scan_result_loading_model)
                        } else {
                            stringResource(R.string.scan_result_matching)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding(),
                    )
                }

                scannerError != null && result == null -> {
                    ScanErrorState(
                        errorMessage = scannerError,
                        onRetry = { onIdentifyRequested(imagePath) },
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding(),
                    )
                }

                result != null -> {
                    ScanResultContent(
                        result = result,
                        acceleratorName = currentScannerState.accelerator.name,
                        cardImages = currentScannerState.cardImages,
                        cardPricing = currentScannerState.cardPricing,
                        pricingProvider = pricingProvider,
                        onAddToCollection = onAddToCollection,
                        onViewCardDetail = onViewCardDetail,
                        onBack = onBack,
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ScanningProgressState(
    message: String,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "scanningAnim")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
        ),
        label = "pokeballSpin",
    )
    val sweep by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "cardScanLine",
    )

    val holo = TcgTheme.colors.holoAccent
    val gold = TcgTheme.colors.tcgGold

    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(126.dp)
                    .aspectRatio(POKEMON_CARD_ASPECT_RATIO)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(
                        width = 1.5.dp,
                        brush = rememberHoloBorderBrush(alpha = 0.75f),
                        shape = RoundedCornerShape(16.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                PokeballEmblem(
                    modifier = Modifier
                        .size(54.dp)
                        .rotate(rotation),
                )

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val y = size.height * sweep
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, holo, gold, holo, Color.Transparent),
                        ),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            ) {
                Text(
                    text = message,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun ScanErrorState(
    errorMessage: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.errorContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onRetry,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Text(stringResource(R.string.action_retry))
                }
            }
        }
    }
}

@Composable
private fun ScanResultContent(
    result: RecognitionResult,
    acceleratorName: String,
    cardImages: Map<String, CardImageState>,
    cardPricing: Map<String, CardPricingState>,
    pricingProvider: PricingProvider,
    onAddToCollection: (cardId: String) -> Unit,
    onViewCardDetail: (cardId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val topMatch = result.topMatches.firstOrNull()

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            StatusBanner(status = result.status)
        }

        if (topMatch != null) {
            item {
                TopMatchCard(
                    match = topMatch,
                    result = result,
                    acceleratorName = acceleratorName,
                    imageState = cardImages[topMatch.card.id],
                    pricingState = cardPricing[topMatch.card.id],
                    pricingProvider = pricingProvider,
                    onAddToCollection = { onAddToCollection(topMatch.card.id) },
                    onOpenDetail = { onViewCardDetail(topMatch.card.id) },
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(TcgTheme.colors.tcgGold),
                )
                Text(
                    text = stringResource(
                        if (result.status == RecognitionStatus.UNCERTAIN) {
                            R.string.scan_result_candidates_uncertain
                        } else {
                            R.string.scan_result_candidates
                        },
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        itemsIndexed(
            items = result.topMatches,
            key = { _, item -> item.card.id },
        ) { index, match ->
            CandidateRow(
                rank = index + 1,
                match = match,
                imageState = cardImages[match.card.id],
                pricingState = cardPricing[match.card.id],
                pricingProvider = pricingProvider,
                onClick = { onViewCardDetail(match.card.id) },
            )
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = dropUnlessResumed(block = onBack),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.QrCodeScanner,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_back_to_scanner))
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun StatusBanner(status: RecognitionStatus) {
    val (labelResId, tint, icon) = when (status) {
        RecognitionStatus.RECOGNIZED -> Triple(
            R.string.scan_status_recognized,
            TcgTheme.colors.scanSuccess,
            Icons.Filled.CheckCircle,
        )
        RecognitionStatus.UNCERTAIN -> Triple(
            R.string.scan_status_uncertain,
            TcgTheme.colors.scanWarning,
            Icons.AutoMirrored.Filled.HelpOutline,
        )
        RecognitionStatus.NOT_RECOGNIZED -> Triple(
            R.string.scan_status_not_recognized,
            MaterialTheme.colorScheme.error,
            Icons.Filled.WarningAmber,
        )
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.38f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = stringResource(labelResId),
                style = MaterialTheme.typography.titleSmall,
                color = tint,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TopMatchCard(
    match: CardMatch,
    result: RecognitionResult,
    acceleratorName: String,
    imageState: CardImageState?,
    pricingState: CardPricingState?,
    pricingProvider: PricingProvider,
    onAddToCollection: () -> Unit,
    onOpenDetail: () -> Unit,
) {
    val confidencePercent = CardRecognizer.confidenceToPercent(result.confidence)
    val confidenceColor = when (result.status) {
        RecognitionStatus.RECOGNIZED -> TcgTheme.colors.scanSuccess
        RecognitionStatus.UNCERTAIN -> TcgTheme.colors.scanWarning
        RecognitionStatus.NOT_RECOGNIZED -> MaterialTheme.colorScheme.error
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.5.dp, rememberHoloBorderBrush(alpha = 0.6f)),
        shadowElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
        ) {
            // Spotlight Card Showcase Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                TcgTheme.colors.holoAccent.copy(alpha = 0.18f),
                                TcgTheme.colors.cardBackBlue.copy(alpha = 0.08f),
                                Color.Transparent,
                            ),
                        ),
                    )
                    .padding(top = 20.dp, bottom = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                TcgCardArtwork(
                    cardName = match.card.name,
                    imageState = imageState,
                    useHighRes = true,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .width(196.dp)
                        .aspectRatio(POKEMON_CARD_ASPECT_RATIO)
                        .shadow(elevation = 14.dp, shape = RoundedCornerShape(14.dp))
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(14.dp),
                        ),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = match.card.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = TcgTheme.colors.tcgGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, TcgTheme.colors.tcgGold.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = stringResource(R.string.card_number_format, match.card.localId),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.card_detail_id, match.card.id),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Set name pill + Confidence % badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        ) {
                            Text(
                                text = stringResource(R.string.card_set_format, match.card.set_name),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = confidenceColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, confidenceColor.copy(alpha = 0.4f)),
                    ) {
                        Text(
                            text = stringResource(R.string.scan_result_scores, confidencePercent),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = confidenceColor,
                        )
                    }
                }

                // Confidence bar
                LinearProgressIndicator(
                    progress = { (confidencePercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = confidenceColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )

                // Compact telemetry diagnostics strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Chip(
                        icon = Icons.Outlined.ScreenRotationAlt,
                        label = stringResource(R.string.scan_result_diag_orientation, result.rotationDegrees),
                    )
                    Chip(
                        icon = Icons.Outlined.CropFree,
                        label = stringResource(R.string.scan_result_diag_inset, (result.bestInset * 100).toInt()),
                    )
                    Chip(
                        icon = Icons.Outlined.Speed,
                        label = stringResource(
                            R.string.scan_result_diag_perf,
                            acceleratorName,
                            result.inferenceTimeMs,
                        ),
                    )
                }

                // Default provider quick pricing summary
                CardPricingStrip(
                    pricingState = pricingState,
                    provider = pricingProvider,
                )

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = dropUnlessResumed(block = onAddToCollection),
                    shape = MaterialTheme.shapes.large,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TcgTheme.colors.pokeballRed,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_add_to_collection),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                FilledTonalButton(
                    onClick = dropUnlessResumed(block = onOpenDetail),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.action_open_card_details),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CandidateRow(
    rank: Int,
    match: CardMatch,
    imageState: CardImageState?,
    pricingState: CardPricingState?,
    pricingProvider: PricingProvider,
    onClick: () -> Unit,
) {
    val confidencePercent = CardRecognizer.confidenceToPercent(match.confidence)
    val (medalBg, medalFg) = when (rank) {
        1 -> TcgTheme.colors.tcgGold to TcgTheme.colors.onTcgGold
        2 -> Color(0xFF94A3B8).copy(alpha = 0.25f) to MaterialTheme.colorScheme.onSurface
        3 -> Color(0xFFCD7F32).copy(alpha = 0.25f) to MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = dropUnlessResumed(block = onClick)),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (rank == 1) 1.25.dp else 1.dp,
            color = if (rank == 1) {
                TcgTheme.colors.tcgGold.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = medalBg,
                modifier = Modifier.size(30.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.candidate_rank_format, rank),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = medalFg,
                    )
                }
            }

            TcgCardArtwork(
                cardName = match.card.name,
                imageState = imageState,
                useHighRes = false,
                cornerRadius = 6.dp,
                modifier = Modifier
                    .width(44.dp)
                    .aspectRatio(POKEMON_CARD_ASPECT_RATIO)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(6.dp),
                    ),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = match.card.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Text(
                            text = stringResource(R.string.card_number_format, match.card.localId),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = stringResource(
                        R.string.candidate_supporting_format,
                        match.card.set_name,
                        confidencePercent,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LinearProgressIndicator(
                        progress = { (confidencePercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = if (rank == 1) TcgTheme.colors.tcgGold else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                    CandidatePriceBadge(
                        pricingState = pricingState,
                        provider = pricingProvider,
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CandidatePriceBadge(
    pricingState: CardPricingState?,
    provider: PricingProvider,
) {
    val badgeAccent = when (provider) {
        PricingProvider.CARDMARKET -> TcgTheme.colors.tcgGold
        PricingProvider.TCGPLAYER -> TcgTheme.colors.holoAccent
    }

    when (pricingState) {
        null, CardPricingState.Loading -> {
            CircularProgressIndicator(
                modifier = Modifier.size(12.dp),
                strokeWidth = 1.5.dp,
                color = badgeAccent,
            )
        }

        CardPricingState.Unavailable -> {
            Text(
                text = stringResource(R.string.pricing_dash),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        is CardPricingState.Loaded -> {
            val label: String? = when (provider) {
                PricingProvider.CARDMARKET -> {
                    val cm = pricingState.pricing.cardmarket
                    val primaryVariant = cm?.let { if (it.normal.hasAnyPrice) it.normal else it.holo }
                    val price = primaryVariant?.primaryPrice
                    if (cm != null && price != null) {
                        val formatted = formatCardPrice(price, cm.currency)
                        if (!cm.normal.hasAnyPrice) {
                            stringResource(R.string.pricing_holo_chip_format, formatted)
                        } else {
                            formatted
                        }
                    } else {
                        null
                    }
                }

                PricingProvider.TCGPLAYER -> {
                    val tp = pricingState.pricing.tcgplayer
                    val primaryVariant = tp?.primaryVariant
                    val price = primaryVariant?.primaryPrice
                    if (tp != null && price != null) {
                        val formatted = formatCardPrice(price, tp.currency)
                        if (primaryVariant.type == TcgPlayerVariantType.HOLOFOIL ||
                            primaryVariant.type == TcgPlayerVariantType.REVERSE_HOLOFOIL
                        ) {
                            stringResource(R.string.pricing_holo_chip_format, formatted)
                        } else {
                            formatted
                        }
                    } else {
                        null
                    }
                }
            }

            if (label != null) {
                Chip(
                    label = label,
                    containerColor = badgeAccent.copy(alpha = 0.18f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
            } else {
                Text(
                    text = stringResource(R.string.pricing_dash),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
