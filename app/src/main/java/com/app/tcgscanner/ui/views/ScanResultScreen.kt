package com.app.tcgscanner.ui.views

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import com.app.tcgscanner.R
import com.app.tcgscanner.models.CardMatch
import com.app.tcgscanner.models.RecognitionResult
import com.app.tcgscanner.models.RecognitionStatus
import com.app.tcgscanner.ui.theme.TcgTheme
import com.app.tcgscanner.viewmodels.CardScannerUiState
import kotlinx.coroutines.flow.StateFlow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanResultScreen(
    imagePath: String,
    scannerState: StateFlow<CardScannerUiState>,
    onIdentifyRequested: (imagePath: String) -> Unit,
    onViewCardDetail: (cardId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentScannerState by scannerState.collectAsStateWithLifecycle()

    val result = currentScannerState.result?.takeIf { it.imagePath == imagePath }
    val scannerError = currentScannerState.error

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.scan_result_title)) },
                navigationIcon = {
                    IconButton(onClick = dropUnlessResumed(block = onBack)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        when {
            currentScannerState.isLoadingModel || currentScannerState.isRecognizing ||
                (result == null && currentScannerState.error == null) -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = if (currentScannerState.isLoadingModel) {
                                stringResource(R.string.scan_result_loading_model)
                            } else {
                                stringResource(
                                    R.string.scan_result_matching,
                                    currentScannerState.accelerator.name,
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            scannerError != null && result == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = scannerError,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { onIdentifyRequested(imagePath) }) {
                        Text(stringResource(R.string.action_retry))
                    }
                }
            }

            result != null -> {
                ScanResultContent(
                    result = result,
                    acceleratorName = currentScannerState.accelerator.name,
                    onViewCardDetail = onViewCardDetail,
                    onBack = onBack,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                )
            }
        }
    }
}

@Composable
private fun ScanResultContent(
    result: RecognitionResult,
    acceleratorName: String,
    onViewCardDetail: (cardId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val topMatch = result.topMatches.firstOrNull()

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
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
                    onOpenDetail = { onViewCardDetail(topMatch.card.id) },
                )
            }
        }

        item {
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
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        itemsIndexed(
            items = result.topMatches,
            key = { _, item -> item.card.id },
        ) { index, match ->
            CandidateRow(
                rank = index + 1,
                match = match,
                onClick = { onViewCardDetail(match.card.id) },
            )
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = dropUnlessResumed(block = onBack),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.action_back_to_preview))
            }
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
        shape = MaterialTheme.shapes.medium,
        color = tint.copy(alpha = 0.14f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = stringResource(labelResId),
                style = MaterialTheme.typography.titleSmall,
                color = tint,
            )
        }
    }
}

@Composable
private fun TopMatchCard(
    match: CardMatch,
    result: RecognitionResult,
    acceleratorName: String,
    onOpenDetail: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = match.card.name,
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = stringResource(
                    R.string.card_set_format,
                    match.card.set_name,
                    match.card.set_id,
                    match.card.localId,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    R.string.scan_result_scores,
                    result.confidence,
                    result.margin,
                    match.hybridScore,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(
                    R.string.scan_result_diagnostics,
                    result.rotationDegrees,
                    (result.bestInset * 100).toInt(),
                    acceleratorName,
                    result.inferenceTimeMs,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = dropUnlessResumed(block = onOpenDetail),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.action_open_card_details))
            }
        }
    }
}

@Composable
private fun CandidateRow(
    rank: Int,
    match: CardMatch,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = dropUnlessResumed(block = onClick)),
    ) {
        ListItem(
            leadingContent = {
                Text(
                    text = stringResource(R.string.candidate_rank_format, rank),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            },
            headlineContent = { Text(match.card.name) },
            supportingContent = {
                Text(
                    stringResource(
                        R.string.candidate_supporting_format,
                        match.card.set_name,
                        match.card.set_id,
                        match.card.localId,
                        match.hybridScore,
                        match.embSim,
                        match.phashSim,
                    ),
                )
            },
            trailingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                )
            },
        )
    }
}
