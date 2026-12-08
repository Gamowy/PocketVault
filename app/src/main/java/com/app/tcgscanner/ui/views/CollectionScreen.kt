package com.app.tcgscanner.ui.views

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.app.tcgscanner.R
import com.app.tcgscanner.models.CardMeta
import com.app.tcgscanner.ui.navigation.CardDetailRoute
import com.app.tcgscanner.ui.navigation.CollectionRoute
import com.app.tcgscanner.ui.theme.TcgScannerTheme
import com.app.tcgscanner.viewmodels.CardDetailViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

fun EntryProviderScope<NavKey>.collectionSection(
    reselectEvents: Flow<NavKey>,
    findCardMeta: (cardId: String) -> CardMeta?,
    onCardClick: (cardId: String) -> Unit,
    onBack: () -> Unit
) {
    entry<CollectionRoute> {
        CollectionScreen(
            reselectEvents = reselectEvents,
            onCardClick = onCardClick
        )
    }

    entry<CardDetailRoute> { key ->
        val viewModel: CardDetailViewModel = viewModel(
            factory = CardDetailViewModel.Factory(key)
        )
        CardDetailScreen(
            cardId = viewModel.route.cardId,
            cardMeta = findCardMeta(viewModel.route.cardId),
            onBack = onBack
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionScreen(
    reselectEvents: Flow<NavKey>,
    onCardClick: (cardId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val sampleCards = (1..25).map { index -> "sv3pt5-${100 + index}" }

    LaunchedEffect(reselectEvents) {
        reselectEvents.collect { route ->
            if (route == CollectionRoute) {
                listState.animateScrollToItem(0)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_collection)) }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(sampleCards, key = { it }) { cardId ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = dropUnlessResumed { onCardClick(cardId) })
                ) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.collection_card_title, cardId)) },
                        supportingContent = { Text(stringResource(R.string.collection_card_subtitle)) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardDetailScreen(
    cardId: String,
    cardMeta: CardMeta?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(cardMeta?.name ?: stringResource(R.string.card_detail_title)) },
                navigationIcon = {
                    IconButton(onClick = dropUnlessResumed(block = onBack)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = cardMeta?.name ?: stringResource(R.string.card_detail_id, cardId),
                style = MaterialTheme.typography.headlineSmall
            )
            if (cardMeta != null) {
                Text(
                    text = stringResource(
                        R.string.card_set_format,
                        cardMeta.set_name,
                        cardMeta.set_id,
                        cardMeta.localId
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = stringResource(R.string.card_detail_id, cardId),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CollectionScreenPreview() {
    TcgScannerTheme {
        CollectionScreen(
            reselectEvents = emptyFlow(),
            onCardClick = {}
        )
    }
}
