package com.app.tcgscanner.ui.views

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import com.app.tcgscanner.R
import com.app.tcgscanner.ui.components.POKEMON_CARD_ASPECT_RATIO
import com.app.tcgscanner.ui.components.PokedexScreenHeader
import com.app.tcgscanner.ui.components.TcgBackdrop
import com.app.tcgscanner.ui.components.TcgCardArtwork
import com.app.tcgscanner.ui.theme.TcgScannerTheme
import com.app.tcgscanner.ui.theme.TcgTheme
import com.app.tcgscanner.viewmodels.CardImageState
import com.app.tcgscanner.viewmodels.CardScannerUiState
import com.app.tcgscanner.viewmodels.ManualCardSearchUiState
import com.app.tcgscanner.viewmodels.ManualCardSearchViewModel
import com.app.tcgscanner.viewmodels.ManualSearchResultItem
import com.app.tcgscanner.viewmodels.ManualSearchSetOption
import com.app.tcgscanner.viewmodels.ManualSearchSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun ManualAddCardScreen(
    searchStateFlow: StateFlow<ManualCardSearchUiState>,
    scannerState: StateFlow<CardScannerUiState>,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSourceSelected: (ManualSearchSource) -> Unit,
    onSetSelected: (String?) -> Unit,
    onRetryOnlineSearch: () -> Unit,
    onLoadCardDetails: (cardId: String) -> Unit,
    onCardClick: (ManualSearchResultItem) -> Unit,
    onQuickAddClick: (ManualSearchResultItem) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val searchState by searchStateFlow.collectAsStateWithLifecycle()
    val scannerUiState by scannerState.collectAsStateWithLifecycle()

    val headerSubtitle = if (searchState.totalLocalCards > 0) {
        stringResource(R.string.manual_add_subtitle_offline, searchState.totalLocalCards)
    } else {
        stringResource(R.string.manual_add_subtitle)
    }

    TcgBackdrop(
        modifier = modifier.fillMaxSize(),
        accentColor = TcgTheme.colors.holoAccent,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            PokedexScreenHeader(
                title = stringResource(R.string.manual_add_title),
                subtitle = headerSubtitle,
                onBack = dropUnlessResumed(block = onBack),
            )

            ManualSearchControls(
                state = searchState,
                onQueryChange = onQueryChange,
                onClearQuery = onClearQuery,
                onSourceSelected = onSourceSelected,
                onSetSelected = onSetSelected,
            )

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    searchState.source == ManualSearchSource.LOCAL && searchState.isLoadingCatalog -> {
                        SearchLoadingState(
                            message = stringResource(R.string.manual_add_loading_catalog),
                        )
                    }

                    searchState.source == ManualSearchSource.ONLINE && searchState.isSearchingOnline -> {
                        SearchLoadingState(
                            message = stringResource(R.string.manual_add_searching_online),
                        )
                    }

                    searchState.source == ManualSearchSource.ONLINE && searchState.onlineError != null -> {
                        OnlineSearchErrorState(
                            onRetry = onRetryOnlineSearch,
                            onSwitchOffline = { onSourceSelected(ManualSearchSource.LOCAL) },
                        )
                    }

                    searchState.source == ManualSearchSource.LOCAL &&
                        searchState.query.isBlank() &&
                        searchState.selectedSetId == null -> {
                        InitialSearchPromptState(
                            title = stringResource(R.string.manual_add_prompt_local_title),
                            subtitle = stringResource(
                                R.string.manual_add_prompt_local_subtitle,
                                searchState.totalLocalCards,
                            ),
                            icon = Icons.Outlined.Search,
                            accentColor = TcgTheme.colors.holoAccent,
                        )
                    }

                    searchState.source == ManualSearchSource.ONLINE &&
                        !ManualCardSearchViewModel.isOnlineQueryReady(searchState.query) -> {
                        InitialSearchPromptState(
                            title = stringResource(R.string.manual_add_prompt_online_title),
                            subtitle = stringResource(R.string.manual_add_prompt_online_subtitle),
                            icon = Icons.Outlined.Public,
                            accentColor = TcgTheme.colors.tcgGold,
                        )
                    }

                    searchState.results.isEmpty() -> {
                        NoSearchResultsState(
                            source = searchState.source,
                            query = searchState.query.trim(),
                            onSearchOnline = { onSourceSelected(ManualSearchSource.ONLINE) },
                            onSwitchOffline = { onSourceSelected(ManualSearchSource.LOCAL) },
                        )
                    }

                    else -> {
                        ManualSearchResultsList(
                            state = searchState,
                            cardImages = scannerUiState.cardImages,
                            onLoadCardDetails = onLoadCardDetails,
                            onCardClick = onCardClick,
                            onQuickAddClick = onQuickAddClick,
                            onSearchOnline = { onSourceSelected(ManualSearchSource.ONLINE) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualSearchControls(
    state: ManualCardSearchUiState,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSourceSelected: (ManualSearchSource) -> Unit,
    onSetSelected: (String?) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var setMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Search Input Bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                width = 1.dp,
                color = if (state.query.isNotBlank()) {
                    TcgTheme.colors.holoAccent.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                },
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (state.query.isEmpty()) {
                        Text(
                            text = stringResource(
                                if (state.source == ManualSearchSource.LOCAL) {
                                    R.string.manual_add_search_placeholder_local
                                } else {
                                    R.string.manual_add_search_placeholder_online
                                },
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = state.query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(TcgTheme.colors.holoAccent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { focusManager.clearFocus() },
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (state.query.isNotEmpty()) {
                    IconButton(
                        onClick = onClearQuery,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        // Hybrid Source Switcher (Offline Catalog / TCGdex Online)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SourceToggleChip(
                label = stringResource(R.string.manual_add_source_offline),
                icon = Icons.Outlined.Storage,
                selected = state.source == ManualSearchSource.LOCAL,
                accentColor = TcgTheme.colors.holoAccent,
                onClick = { onSourceSelected(ManualSearchSource.LOCAL) },
                modifier = Modifier.weight(1f),
            )

            SourceToggleChip(
                label = stringResource(R.string.manual_add_source_online),
                icon = Icons.Outlined.Public,
                selected = state.source == ManualSearchSource.ONLINE,
                accentColor = TcgTheme.colors.tcgGold,
                onClick = { onSourceSelected(ManualSearchSource.ONLINE) },
                modifier = Modifier.weight(1f),
            )
        }

        // Optional Set Filter when browsing Offline Catalog
        if (state.source == ManualSearchSource.LOCAL && state.availableSets.isNotEmpty()) {
            val selectedSet = state.availableSets.firstOrNull { it.setId == state.selectedSetId }
            val setLabel = selectedSet?.setName ?: stringResource(R.string.collection_filter_all_sets)
            val setActive = state.selectedSetId != null

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { setMenuExpanded = true },
                        shape = RoundedCornerShape(999.dp),
                        color = if (setActive) {
                            TcgTheme.colors.cardBackBlue.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (setActive) {
                                TcgTheme.colors.cardBackBlue.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            },
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CollectionsBookmark,
                                contentDescription = null,
                                tint = if (setActive) {
                                    TcgTheme.colors.cardBackBlue
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = setLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (setActive) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (setActive) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 200.dp),
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = setMenuExpanded,
                        onDismissRequest = { setMenuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.collection_filter_all_sets),
                                    fontWeight = if (!setActive) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            },
                            trailingIcon = if (!setActive) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = TcgTheme.colors.cardBackBlue,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            } else {
                                null
                            },
                            onClick = {
                                setMenuExpanded = false
                                onSetSelected(null)
                            },
                        )

                        HorizontalDivider()

                        state.availableSets.forEach { setOption ->
                            val isSelected = state.selectedSetId == setOption.setId
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = setOption.setName,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        Text(
                                            text = "(${setOption.count})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                                trailingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = TcgTheme.colors.cardBackBlue,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    setMenuExpanded = false
                                    onSetSelected(setOption.setId)
                                },
                            )
                        }
                    }
                }

                if (setActive) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onSetSelected(null) },
                        shape = RoundedCornerShape(999.dp),
                        color = TcgTheme.colors.pokeballRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, TcgTheme.colors.pokeballRed.copy(alpha = 0.5f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = null,
                                tint = TcgTheme.colors.pokeballRed,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.collection_filter_reset),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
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
private fun SourceToggleChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            accentColor.copy(alpha = 0.16f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                accentColor.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ManualSearchResultsList(
    state: ManualCardSearchUiState,
    cardImages: Map<String, CardImageState>,
    onLoadCardDetails: (cardId: String) -> Unit,
    onCardClick: (ManualSearchResultItem) -> Unit,
    onQuickAddClick: (ManualSearchResultItem) -> Unit,
    onSearchOnline: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            val countText = if (state.totalMatchingCount > state.results.size) {
                stringResource(
                    R.string.manual_add_results_count_format,
                    state.results.size,
                    state.totalMatchingCount,
                )
            } else {
                stringResource(
                    R.string.manual_add_results_showing_format,
                    state.results.size,
                )
            }
            Text(
                text = countText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }

        items(
            items = state.results,
            key = { "${it.isFromOnline}_${it.cardId}" },
        ) { item ->
            val resolvedImageState = item.toDirectImageState() ?: cardImages[item.cardId]

            if (!item.isFromOnline && resolvedImageState == null) {
                LaunchedEffect(item.cardId) {
                    onLoadCardDetails(item.cardId)
                }
            }

            ManualCardResultRow(
                item = item,
                imageState = resolvedImageState,
                onClick = { onCardClick(item) },
                onQuickAddClick = { onQuickAddClick(item) },
            )
        }

        if (state.totalMatchingCount > state.results.size) {
            item {
                Text(
                    text = stringResource(R.string.manual_add_refine_hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                )
            }
        }

        if (state.source == ManualSearchSource.LOCAL && state.query.trim().length >= 2) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onSearchOnline,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Public,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            R.string.manual_add_search_online_cta,
                            state.query.trim(),
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun ManualCardResultRow(
    item: ManualSearchResultItem,
    imageState: CardImageState?,
    onClick: () -> Unit,
    onQuickAddClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = dropUnlessResumed(block = onClick)),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TcgCardArtwork(
                cardName = item.name,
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
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Text(
                            text = stringResource(R.string.card_number_format, item.localId),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = item.setName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (item.isFromOnline) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = TcgTheme.colors.tcgGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, TcgTheme.colors.tcgGold.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = stringResource(R.string.manual_add_online_badge),
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Surface(
                onClick = onQuickAddClick,
                shape = CircleShape,
                color = TcgTheme.colors.pokeballRed,
                contentColor = Color.White,
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.manual_add_quick_add_cd, item.name),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchLoadingState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(
                color = TcgTheme.colors.holoAccent,
                modifier = Modifier.size(32.dp),
                strokeWidth = 3.dp,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InitialSearchPromptState(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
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
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun NoSearchResultsState(
    source: ManualSearchSource,
    query: String,
    onSearchOnline: () -> Unit,
    onSwitchOffline: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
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
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(TcgTheme.colors.holoAccent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SearchOff,
                        contentDescription = null,
                        tint = TcgTheme.colors.holoAccent,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Text(
                    text = stringResource(
                        if (source == ManualSearchSource.LOCAL) {
                            R.string.manual_add_no_local_matches_title
                        } else {
                            R.string.manual_add_no_online_matches_title
                        },
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(
                        if (source == ManualSearchSource.LOCAL) {
                            R.string.manual_add_no_local_matches_subtitle
                        } else {
                            R.string.manual_add_no_online_matches_subtitle
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(4.dp))

                if (source == ManualSearchSource.LOCAL && query.isNotEmpty()) {
                    Button(
                        onClick = onSearchOnline,
                        shape = MaterialTheme.shapes.large,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TcgTheme.colors.pokeballRed,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Public,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.manual_add_search_online_cta, query),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else if (source == ManualSearchSource.ONLINE) {
                    FilledTonalButton(
                        onClick = onSwitchOffline,
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Storage,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.manual_add_switch_offline_cta))
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineSearchErrorState(
    onRetry: () -> Unit,
    onSwitchOffline: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.errorContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.manual_add_online_error_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(R.string.manual_add_online_error_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onRetry,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_retry))
                }

                FilledTonalButton(
                    onClick = onSwitchOffline,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Storage,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.manual_add_switch_offline_cta))
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ManualAddCardScreenPreview() {
    val sampleState = MutableStateFlow(
        ManualCardSearchUiState(
            query = "Charizard",
            source = ManualSearchSource.LOCAL,
            availableSets = listOf(
                ManualSearchSetOption(setId = "base1", setName = "Base Set", count = 102),
                ManualSearchSetOption(setId = "sv03.5", setName = "151", count = 207),
            ),
            totalLocalCards = 5242,
            isLoadingCatalog = false,
            results = listOf(
                ManualSearchResultItem(
                    cardId = "base1-4",
                    name = "Charizard",
                    localId = "4",
                    setId = "base1",
                    setName = "Base Set",
                ),
                ManualSearchResultItem(
                    cardId = "sv03.5-199",
                    name = "Charizard ex",
                    localId = "199",
                    setId = "sv03.5",
                    setName = "151",
                ),
            ),
            totalMatchingCount = 2,
        ),
    )
    TcgScannerTheme(darkTheme = true) {
        ManualAddCardScreen(
            searchStateFlow = sampleState,
            scannerState = MutableStateFlow(CardScannerUiState()),
            onQueryChange = {},
            onClearQuery = {},
            onSourceSelected = {},
            onSetSelected = {},
            onRetryOnlineSearch = {},
            onLoadCardDetails = {},
            onCardClick = {},
            onQuickAddClick = {},
            onBack = {},
        )
    }
}
