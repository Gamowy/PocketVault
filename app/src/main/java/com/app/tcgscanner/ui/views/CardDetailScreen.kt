package com.app.tcgscanner.ui.views

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.app.tcgscanner.R
import com.app.tcgscanner.core.db.CollectionCardEntity
import com.app.tcgscanner.models.CardCondition
import com.app.tcgscanner.models.CardDetailInfo
import com.app.tcgscanner.models.CardDetailsState
import com.app.tcgscanner.models.CardMarketPriceVariant
import com.app.tcgscanner.models.CardMarketPricing
import com.app.tcgscanner.models.CardMeta
import com.app.tcgscanner.models.CardPricing
import com.app.tcgscanner.models.CardPricingState
import com.app.tcgscanner.models.CardSetInfo
import com.app.tcgscanner.models.PricingProvider
import com.app.tcgscanner.models.TcgPlayerPriceVariant
import com.app.tcgscanner.models.TcgPlayerPricing
import com.app.tcgscanner.models.TcgPlayerVariantType
import com.app.tcgscanner.ui.components.CardMarketPricingCard
import com.app.tcgscanner.ui.components.Chip
import com.app.tcgscanner.ui.components.POKEMON_CARD_ASPECT_RATIO
import com.app.tcgscanner.ui.components.PokedexScreenHeader
import com.app.tcgscanner.ui.components.TcgBackdrop
import com.app.tcgscanner.ui.components.TcgCardArtwork
import com.app.tcgscanner.ui.components.TcgPlayerPricingCard
import com.app.tcgscanner.ui.components.rememberHoloBorderBrush
import com.app.tcgscanner.ui.theme.PokemonEnergyColors
import com.app.tcgscanner.ui.theme.TcgScannerTheme
import com.app.tcgscanner.ui.theme.TcgTheme
import com.app.tcgscanner.viewmodels.CardImageState
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CardDetailScreen(
    cardId: String,
    cardMeta: CardMeta?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    imageState: CardImageState? = null,
    pricingState: CardPricingState? = null,
    detailsState: CardDetailsState? = null,
    defaultPricingProvider: PricingProvider = PricingProvider.CARDMARKET,
    showAddToCollection: Boolean = false,
    onAddToCollection: (() -> Unit)? = null,
    collectionEntry: CollectionCardEntity? = null,
    onUpdateCondition: ((CardCondition) -> Unit)? = null,
    onRemoveFromCollection: (() -> Unit)? = null,
) {
    val details = (detailsState as? CardDetailsState.Loaded)?.details
    val displayName = details?.name
        ?: collectionEntry?.name
        ?: cardMeta?.name
        ?: stringResource(R.string.card_detail_title)
    val displaySetName = details?.set?.name ?: collectionEntry?.setName ?: cardMeta?.set_name
    val displaySetCode = (
        details?.set?.id
            ?: collectionEntry?.setId?.takeIf { it.isNotBlank() }
            ?: cardMeta?.set_id
            ?: cardId.substringBefore("-")
        ).uppercase(Locale.ROOT)
    val displayLocalId = details?.localId ?: collectionEntry?.localId ?: cardMeta?.localId
    val savedCollectionImage = if (
        collectionEntry?.imageHighUrl != null && collectionEntry.imageLowUrl != null
    ) {
        CardImageState.Loaded(
            highResUrl = collectionEntry.imageHighUrl,
            lowResUrl = collectionEntry.imageLowUrl,
        )
    } else {
        null
    }
    val resolvedImageState = (imageState as? CardImageState.Loaded)
        ?: savedCollectionImage
        ?: imageState
        ?: CardImageState.Loading

    var showRemoveConfirmDialog by remember { mutableStateOf(false) }

    TcgBackdrop(
        modifier = modifier.fillMaxSize(),
        accentColor = TcgTheme.colors.tcgGold,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PokedexScreenHeader(
                title = displayName,
                subtitle = displaySetName,
                onBack = dropUnlessResumed(block = onBack),
                trailing = {
                    when {
                        showAddToCollection && onAddToCollection != null -> {
                            Button(
                                onClick = dropUnlessResumed(block = onAddToCollection),
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TcgTheme.colors.pokeballRed,
                                    contentColor = Color.White,
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.height(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = stringResource(R.string.action_add_to_collection),
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.action_add_short),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        collectionEntry != null && onRemoveFromCollection != null -> {
                            Surface(
                                onClick = { showRemoveConfirmDialog = true },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(R.string.action_remove_from_collection),
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.action_remove_short),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }
                        }

                        else -> {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    details?.set?.symbolUrl?.let { symbolUrl ->
                                        SetSymbolImage(
                                            symbolUrl = symbolUrl,
                                            setName = details.set.name,
                                            size = 16.dp,
                                        )
                                    }
                                    Text(
                                        text = displaySetCode,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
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
                verticalArrangement = Arrangement.spacedBy(16.dp),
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
                            cardName = details?.name ?: collectionEntry?.name ?: cardMeta?.name ?: cardId,
                            imageState = resolvedImageState,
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

                // Collection Entry Card (Added datetime + Condition dropdown)
                if (collectionEntry != null && onUpdateCondition != null) {
                    CollectionEntryCard(
                        entry = collectionEntry,
                        onConditionSelected = onUpdateCondition,
                    )
                }

                // Collector Metadata & Pokémon Attributes Card
                CardAttributesCard(
                    cardId = cardId,
                    displayName = details?.name
                        ?: collectionEntry?.name
                        ?: cardMeta?.name
                        ?: stringResource(R.string.collection_card_title, cardId),
                    localId = displayLocalId,
                    officialSetCount = details?.set?.officialCount,
                    details = details,
                    isLoadingDetails = detailsState == null || detailsState is CardDetailsState.Loading,
                )

                // Set Info Card (Name, Code, Logo, Symbol)
                val fallbackSet = when {
                    details?.set != null -> details.set
                    cardMeta != null -> CardSetInfo(id = cardMeta.set_id, name = cardMeta.set_name)
                    collectionEntry != null && collectionEntry.setId.isNotBlank() -> CardSetInfo(
                        id = collectionEntry.setId,
                        name = collectionEntry.setName,
                    )
                    else -> null
                }
                if (fallbackSet != null) {
                    CardSetShowcaseCard(setInfo = fallbackSet)
                }

                // Pricing Cards (User's default provider shown above the other)
                when (defaultPricingProvider) {
                    PricingProvider.CARDMARKET -> {
                        CardMarketPricingCard(
                            pricingState = pricingState,
                            isDefault = true,
                        )
                        TcgPlayerPricingCard(
                            pricingState = pricingState,
                            isDefault = false,
                        )
                    }

                    PricingProvider.TCGPLAYER -> {
                        TcgPlayerPricingCard(
                            pricingState = pricingState,
                            isDefault = true,
                        )
                        CardMarketPricingCard(
                            pricingState = pricingState,
                            isDefault = false,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showRemoveConfirmDialog && onRemoveFromCollection != null) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirmDialog = false },
            title = {
                Text(text = stringResource(R.string.collection_remove_dialog_title))
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.collection_remove_dialog_message,
                        displayName,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRemoveConfirmDialog = false
                        onRemoveFromCollection()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(text = stringResource(R.string.action_remove_short))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirmDialog = false }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun CollectionEntryCard(
    entry: CollectionCardEntity,
    onConditionSelected: (CardCondition) -> Unit,
) {
    val currentCondition = entry.parsedCondition
    val conditionColor = cardConditionColor(currentCondition)
    var dropdownExpanded by remember { mutableStateOf(false) }
    val formattedAddedAt = remember(entry.addedAtMs) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())
            .format(Date(entry.addedAtMs))
    }

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, conditionColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(conditionColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inventory2,
                            contentDescription = null,
                            tint = conditionColor,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.collection_entry_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = conditionColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, conditionColor.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = currentCondition.shortCode,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = conditionColor,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            SpecRow(
                label = stringResource(R.string.collection_entry_added_label),
                value = formattedAddedAt,
                icon = Icons.Outlined.Schedule,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = stringResource(R.string.collection_entry_condition_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Box {
                    Surface(
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { dropdownExpanded = true },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, conditionColor.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = stringResource(currentCondition.labelResId),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false },
                    ) {
                        CardCondition.entries.forEach { option ->
                            val optionColor = cardConditionColor(option)
                            val selected = option == currentCondition
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = optionColor.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, optionColor.copy(alpha = 0.45f)),
                                        ) {
                                            Text(
                                                text = option.shortCode,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = optionColor,
                                            )
                                        }
                                        Text(
                                            text = stringResource(option.labelResId),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    }
                                },
                                trailingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = optionColor,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    dropdownExpanded = false
                                    if (!selected) {
                                        onConditionSelected(option)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun cardConditionColor(condition: CardCondition): Color {
    return when (condition) {
        CardCondition.MINT -> TcgTheme.colors.holoAccent
        CardCondition.NEAR_MINT -> TcgTheme.colors.scanSuccess
        CardCondition.LIGHTLY_PLAYED -> TcgTheme.colors.tcgGold
        CardCondition.MODERATELY_PLAYED -> TcgTheme.colors.scanWarning
        CardCondition.HEAVILY_PLAYED -> Color(0xFFEA580C)
        CardCondition.DAMAGED -> MaterialTheme.colorScheme.error
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardAttributesCard(
    cardId: String,
    displayName: String,
    localId: String?,
    officialSetCount: Int?,
    details: CardDetailInfo?,
    isLoadingDetails: Boolean,
) {
    val numberFormatted = when {
        localId != null && officialSetCount != null -> "$localId / $officialSetCount"
        localId != null -> "#$localId"
        else -> null
    }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (localId != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = TcgTheme.colors.tcgGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, TcgTheme.colors.tcgGold.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = stringResource(R.string.card_number_format, localId),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Pokémon Energy Types Pills
            if (!details?.types.isNullOrEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.card_detail_types_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        details.types.forEach { typeName ->
                            EnergyTypeBadge(typeName = typeName)
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            if (details != null) {
                details.stage?.let { stage ->
                    SpecRow(
                        label = stringResource(R.string.card_detail_stage_label),
                        value = formatStageLabel(stage),
                        icon = Icons.Outlined.Layers,
                    )
                }

                if (details.shouldShowEvolveFrom) {
                    SpecRow(
                        label = stringResource(R.string.card_detail_evolves_from_label),
                        value = details.evolveFrom.orEmpty(),
                        icon = Icons.AutoMirrored.Outlined.TrendingUp,
                    )
                }

                details.rarity?.let { rarity ->
                    SpecRow(
                        label = stringResource(R.string.card_detail_rarity_label),
                        value = rarity,
                        icon = Icons.Outlined.AutoAwesome,
                    )
                }

                details.illustrator?.let { illustrator ->
                    SpecRow(
                        label = stringResource(R.string.card_detail_illustrator_label),
                        value = illustrator,
                        icon = Icons.Outlined.Brush,
                    )
                }
            } else if (isLoadingDetails) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = TcgTheme.colors.tcgGold,
                    )
                    Text(
                        text = stringResource(R.string.card_detail_loading_info),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (numberFormatted != null) {
                SpecRow(
                    label = stringResource(R.string.card_detail_number_label),
                    value = numberFormatted,
                    icon = Icons.Outlined.Tag,
                )
            }

            SpecRow(
                label = stringResource(R.string.card_detail_id_label),
                value = cardId,
                icon = Icons.Outlined.Badge,
            )

            details?.description?.let { description ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(2.dp))
                                .background(TcgTheme.colors.tcgGold),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.card_detail_description_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardSetShowcaseCard(
    setInfo: CardSetInfo,
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(TcgTheme.colors.cardBackBlue.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CollectionsBookmark,
                            contentDescription = null,
                            tint = TcgTheme.colors.cardBackBlue,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.card_detail_set_label),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Chip(label = setInfo.id.uppercase(Locale.ROOT))
            }

            // Set Logo Banner (when available)
            setInfo.logoUrl?.let { logoUrl ->
                val context = LocalContext.current
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(logoUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(R.string.cd_set_logo, setInfo.name),
                    contentScale = ContentScale.Fit,
                    loading = {},
                    error = {},
                    success = {
                        val imageScope = this
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            imageScope.SubcomposeAsyncImageContent(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 64.dp),
                            )
                        }
                    },
                )
            }

            // Set Symbol + Set Name Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                setInfo.symbolUrl?.let { symbolUrl ->
                    SetSymbolImage(
                        symbolUrl = symbolUrl,
                        setName = setInfo.name,
                        size = 28.dp,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = setInfo.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${stringResource(R.string.card_detail_set_code_label)}: ${setInfo.id.uppercase(Locale.ROOT)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SetSymbolImage(
    symbolUrl: String,
    setName: String,
    size: androidx.compose.ui.unit.Dp,
) {
    val context = LocalContext.current
    // Light neutral pill keeps dark/monochrome TCGdex set symbols clearly legible in both Light & Dark themes.
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(symbolUrl)
            .crossfade(true)
            .build(),
        contentDescription = stringResource(R.string.cd_set_symbol, setName),
        contentScale = ContentScale.Fit,
        loading = {},
        error = {},
        success = {
            val imageScope = this
            Box(
                modifier = Modifier
                    .size(size + 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.92f))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(8.dp),
                    )
                    .padding(4.dp),
                contentAlignment = Alignment.Center,
            ) {
                imageScope.SubcomposeAsyncImageContent(modifier = Modifier.fillMaxSize())
            }
        },
    )
}

@Composable
private fun EnergyTypeBadge(
    typeName: String,
) {
    val energyColor = resolveEnergyColor(typeName, TcgTheme.energyColors)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = energyColor.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, energyColor.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(energyColor),
            )
            Text(
                text = typeName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private fun resolveEnergyColor(typeName: String, colors: PokemonEnergyColors): Color {
    return when (typeName.trim().lowercase(Locale.ROOT)) {
        "grass" -> colors.grass
        "fire" -> colors.fire
        "water" -> colors.water
        "lightning", "electric" -> colors.lightning
        "psychic" -> colors.psychic
        "fighting" -> colors.fighting
        "darkness", "dark" -> colors.darkness
        "metal", "steel" -> colors.metal
        "fairy" -> colors.fairy
        "dragon" -> colors.dragon
        "colorless" -> colors.colorless
        else -> colors.colorless
    }
}

private fun formatStageLabel(stage: String): String {
    return when {
        stage.equals("Stage1", ignoreCase = true) -> "Stage 1"
        stage.equals("Stage2", ignoreCase = true) -> "Stage 2"
        else -> stage
    }
}

@Composable
private fun SpecRow(
    label: String,
    value: String,
    icon: ImageVector? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CardDetailScreenPreview() {
    val sampleDetails = CardDetailInfo(
        id = "swsh3-136",
        localId = "136",
        name = "Furret",
        category = "Pokemon",
        illustrator = "tetsuya koizumi",
        rarity = "Uncommon",
        set = CardSetInfo(
            id = "swsh3",
            name = "Darkness Ablaze",
            logoUrl = null,
            symbolUrl = null,
            officialCount = 189,
            totalCount = 201,
        ),
        types = listOf("Colorless"),
        stage = "Stage1",
        evolveFrom = "Sentret",
        description = "It makes a nest to suit its long and skinny body. The nest is impossible for other Pokémon to enter.",
    )
    val sampleCardMarket = CardMarketPricing(
        currency = "EUR",
        updated = "2026-04-01",
        normal = CardMarketPriceVariant(trend = 0.25f, low = 0.05f, avg = 0.22f),
        holo = CardMarketPriceVariant(trend = 0.65f, low = 0.15f, avg = 0.58f),
    )
    val sampleTcgPlayer = TcgPlayerPricing(
        currency = "USD",
        updated = "2026-04-01",
        variants = listOf(
            TcgPlayerPriceVariant(
                type = TcgPlayerVariantType.NORMAL,
                market = 0.29f,
                low = 0.10f,
                mid = 0.30f,
                high = 1.00f,
            ),
            TcgPlayerPriceVariant(
                type = TcgPlayerVariantType.REVERSE_HOLOFOIL,
                market = 0.72f,
                low = 0.25f,
                mid = 0.75f,
                high = 1.99f,
            ),
        ),
    )

    TcgScannerTheme(darkTheme = true) {
        CardDetailScreen(
            cardId = "swsh3-136",
            cardMeta = CardMeta(
                id = "swsh3-136",
                name = "Furret",
                set_id = "swsh3",
                set_name = "Darkness Ablaze",
                localId = "136",
            ),
            onBack = {},
            imageState = CardImageState.Unavailable,
            pricingState = CardPricingState.Loaded(
                CardPricing(
                    cardmarket = sampleCardMarket,
                    tcgplayer = sampleTcgPlayer,
                ),
            ),
            detailsState = CardDetailsState.Loaded(sampleDetails),
            defaultPricingProvider = PricingProvider.TCGPLAYER,
        )
    }
}
