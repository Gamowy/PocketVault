package com.app.tcgscanner.ui.views

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.app.tcgscanner.R
import com.app.tcgscanner.models.CardMeta
import com.app.tcgscanner.models.CardPricingState
import com.app.tcgscanner.ui.components.CardMarketPricingCard
import com.app.tcgscanner.ui.components.POKEMON_CARD_ASPECT_RATIO
import com.app.tcgscanner.ui.components.PokedexScreenHeader
import com.app.tcgscanner.ui.components.TcgBackdrop
import com.app.tcgscanner.ui.components.TcgCardArtwork
import com.app.tcgscanner.ui.components.rememberHoloBorderBrush
import com.app.tcgscanner.ui.navigation.CardDetailRoute
import com.app.tcgscanner.ui.navigation.CollectionRoute
import com.app.tcgscanner.ui.theme.TcgScannerTheme
import com.app.tcgscanner.ui.theme.TcgTheme
import com.app.tcgscanner.viewmodels.CardDetailViewModel
import com.app.tcgscanner.viewmodels.CardImageState
import com.app.tcgscanner.viewmodels.CardScannerUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow

fun EntryProviderScope<NavKey>.collectionSection(
    reselectEvents: Flow<NavKey>,
    scannerState: StateFlow<CardScannerUiState>,
    findCardMeta: (cardId: String) -> CardMeta?,
    onLoadCardDetails: (cardId: String) -> Unit,
    onCardClick: (cardId: String) -> Unit,
    onBack: () -> Unit,
) {
    entry<CollectionRoute> {
        CollectionScreen(
            reselectEvents = reselectEvents,
            findCardMeta = findCardMeta,
            onCardClick = onCardClick,
        )
    }

    entry<CardDetailRoute> { key ->
        val viewModel: CardDetailViewModel = viewModel(
            factory = CardDetailViewModel.Factory(key),
        )
        val uiState by scannerState.collectAsStateWithLifecycle()
        val cardId = viewModel.route.cardId

        LaunchedEffect(cardId) {
            onLoadCardDetails(cardId)
        }

        CardDetailScreen(
            cardId = cardId,
            cardMeta = findCardMeta(cardId),
            imageState = uiState.cardImages[cardId],
            pricingState = uiState.cardPricing[cardId],
            onBack = onBack,
        )
    }
}

@Composable
fun CollectionScreen(
    reselectEvents: Flow<NavKey>,
    onCardClick: (cardId: String) -> Unit,
    modifier: Modifier = Modifier,
    findCardMeta: (cardId: String) -> CardMeta? = { null },
) {
    val gridState = rememberLazyGridState()
    val sampleCards = (1..25).map { index -> "sv3pt5-${100 + index}" }

    LaunchedEffect(reselectEvents) {
        reselectEvents.collect { route ->
            if (route == CollectionRoute) {
                gridState.animateScrollToItem(0)
            }
        }
    }

    TcgBackdrop(
        modifier = modifier.fillMaxSize(),
        accentColor = TcgTheme.colors.cardBackBlue,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PokedexScreenHeader(
                title = stringResource(R.string.nav_collection),
                subtitle = stringResource(R.string.collection_binder_subtitle),
                trailing = {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = TcgTheme.colors.tcgGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, TcgTheme.colors.tcgGold.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = stringResource(R.string.collection_count_format, sampleCards.size),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(sampleCards, key = { it }) { cardId ->
                    BinderCardTile(
                        cardId = cardId,
                        cardMeta = findCardMeta(cardId),
                        onClick = { onCardClick(cardId) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BinderCardTile(
    cardId: String,
    cardMeta: CardMeta?,
    onClick: () -> Unit,
) {
    val numberTag = cardMeta?.localId ?: cardId.substringAfterLast("-", cardId)
    val displayTitle = cardMeta?.name ?: stringResource(R.string.collection_card_title, cardId)
    val displaySubtitle = cardMeta?.set_name ?: stringResource(R.string.collection_card_subtitle)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = dropUnlessResumed(block = onClick)),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Sleeved card pocket visual
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(POKEMON_CARD_ASPECT_RATIO)
                    .clip(RoundedCornerShape(10.dp))
                    .border(
                        width = 1.dp,
                        brush = rememberHoloBorderBrush(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp),
                    ),
            ) {
                Image(
                    painter = painterResource(R.drawable.card_back),
                    contentDescription = displayTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                // Subtle holographic diagonal sleeve sheen
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.14f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.45f),
                                ),
                            ),
                        ),
                )

                // Top-end collector number pill
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF141318).copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, TcgTheme.colors.tcgGold.copy(alpha = 0.65f)),
                ) {
                    Text(
                        text = "#$numberTag",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = TcgTheme.colors.tcgGold,
                    )
                }

                // Bottom ID badge
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF141318).copy(alpha = 0.74f),
                ) {
                    Text(
                        text = cardId,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = displaySubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun CardDetailScreen(
    cardId: String,
    cardMeta: CardMeta?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    imageState: CardImageState? = null,
    pricingState: CardPricingState? = null,
) {
    TcgBackdrop(
        modifier = modifier.fillMaxSize(),
        accentColor = TcgTheme.colors.tcgGold,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PokedexScreenHeader(
                title = cardMeta?.name ?: stringResource(R.string.card_detail_title),
                subtitle = cardMeta?.set_name,
                onBack = dropUnlessResumed(block = onBack),
                trailing = {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = cardMeta?.set_id?.uppercase() ?: cardId.substringBefore("-").uppercase(),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Hero Card Showcase Stage
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.5.dp, rememberHoloBorderBrush(alpha = 0.65f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        TcgTheme.colors.tcgGold.copy(alpha = 0.16f),
                                        TcgTheme.colors.holoAccent.copy(alpha = 0.10f),
                                        Color.Transparent,
                                    ),
                                ),
                            )
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        TcgCardArtwork(
                            cardName = cardMeta?.name ?: cardId,
                            imageState = imageState ?: CardImageState.Unavailable,
                            useHighRes = true,
                            cornerRadius = 16.dp,
                            modifier = Modifier
                                .width(230.dp)
                                .aspectRatio(POKEMON_CARD_ASPECT_RATIO)
                                .shadow(elevation = 16.dp, shape = RoundedCornerShape(16.dp))
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(16.dp),
                                ),
                        )
                    }
                }

                // Collector Metadata Spec Card
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = cardMeta?.name ?: stringResource(R.string.collection_card_title, cardId),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        if (cardMeta != null) {
                            SpecRow(
                                label = stringResource(R.string.card_detail_set_label),
                                value = cardMeta.set_name,
                            )
                            SpecRow(
                                label = stringResource(R.string.card_detail_set_code_label),
                                value = cardMeta.set_id.uppercase(),
                            )
                            SpecRow(
                                label = stringResource(R.string.card_detail_number_label),
                                value = "#${cardMeta.localId}",
                            )
                        }

                        SpecRow(
                            label = stringResource(R.string.card_detail_id_label),
                            value = cardId,
                        )
                    }
                }

                // Cardmarket Pricing Card
                CardMarketPricingCard(pricingState = pricingState)

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun SpecRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CollectionScreenPreview() {
    TcgScannerTheme {
        CollectionScreen(
            reselectEvents = emptyFlow(),
            onCardClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CollectionScreenDarkPreview() {
    TcgScannerTheme(darkTheme = true) {
        CollectionScreen(
            reselectEvents = emptyFlow(),
            onCardClick = {},
        )
    }
}
