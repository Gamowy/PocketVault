package com.app.tcgscanner.ui.views

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.app.tcgscanner.R
import com.app.tcgscanner.models.AppLanguage
import com.app.tcgscanner.models.PricingProvider
import com.app.tcgscanner.models.ThemeMode
import com.app.tcgscanner.models.UserPreferences
import com.app.tcgscanner.ui.components.AppLogo
import com.app.tcgscanner.ui.components.PokedexScreenHeader
import com.app.tcgscanner.ui.components.TCG_FLOATING_NAV_BAR_CLEARANCE
import com.app.tcgscanner.ui.components.TcgBackdrop
import com.app.tcgscanner.ui.components.rememberHoloBorderBrush
import com.app.tcgscanner.ui.navigation.AboutRoute
import com.app.tcgscanner.ui.navigation.SettingsRoute
import com.app.tcgscanner.ui.theme.TcgScannerTheme
import com.app.tcgscanner.ui.theme.TcgTheme
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

fun EntryProviderScope<NavKey>.settingsSection(
    userPreferences: State<UserPreferences>,
    cachedCardCount: StateFlow<Int>,
    collectionCardCount: StateFlow<Int>,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onAppLanguageSelected: (AppLanguage) -> Unit,
    onPricingProviderSelected: (PricingProvider) -> Unit,
    onClearCardCache: () -> Unit,
    onWipeCollection: () -> Unit,
    onAboutClick: () -> Unit,
    onBack: () -> Unit,
) {
    entry<SettingsRoute> {
        val currentCachedCount by cachedCardCount.collectAsStateWithLifecycle()
        val currentCollectionCount by collectionCardCount.collectAsStateWithLifecycle()
        SettingsScreen(
            userPreferences = userPreferences.value,
            cachedCardCount = currentCachedCount,
            collectionCardCount = currentCollectionCount,
            onThemeModeSelected = onThemeModeSelected,
            onAppLanguageSelected = onAppLanguageSelected,
            onPricingProviderSelected = onPricingProviderSelected,
            onClearCardCache = onClearCardCache,
            onWipeCollection = onWipeCollection,
            onAboutClick = onAboutClick,
        )
    }

    entry<AboutRoute> {
        AboutScreen(
            onBack = onBack,
        )
    }
}

@Composable
fun SettingsScreen(
    userPreferences: UserPreferences,
    cachedCardCount: Int,
    collectionCardCount: Int,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onAppLanguageSelected: (AppLanguage) -> Unit,
    onPricingProviderSelected: (PricingProvider) -> Unit,
    onClearCardCache: () -> Unit,
    onWipeCollection: () -> Unit,
    onAboutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val cacheClearedMessage = stringResource(R.string.settings_cache_cleared_message)
    val collectionWipedMessage = stringResource(R.string.settings_collection_wiped_message)
    var showWipeConfirmDialog by remember { mutableStateOf(false) }

    TcgBackdrop(
        modifier = modifier.fillMaxSize(),
        accentColor = TcgTheme.colors.pokeballRed,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
            PokedexScreenHeader(
                title = stringResource(R.string.nav_settings),
                subtitle = stringResource(R.string.settings_header_subtitle),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Appearance Section with Visual Theme Swatches
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSectionTitle(
                        title = stringResource(R.string.settings_section_appearance),
                        accent = TcgTheme.colors.tcgGold,
                    )

                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_theme_title),
                                style = MaterialTheme.typography.titleMedium,
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .selectableGroup(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ThemeMode.entries.forEach { mode ->
                                    ThemeChoiceTile(
                                        mode = mode,
                                        selected = mode == userPreferences.themeMode,
                                        onClick = { onThemeModeSelected(mode) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }

                // Preferences Section with One-Tap Language Selector
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSectionTitle(
                        title = stringResource(R.string.settings_section_preferences),
                        accent = TcgTheme.colors.holoAccent,
                    )

                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = null,
                                    tint = TcgTheme.colors.holoAccent,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = stringResource(R.string.settings_language_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }

                            Column(
                                modifier = Modifier.selectableGroup(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AppLanguage.entries.forEach { language ->
                                    LanguageOptionRow(
                                        language = language,
                                        selected = language == userPreferences.appLanguage,
                                        onClick = { onAppLanguageSelected(language) },
                                    )
                                }
                            }
                        }
                    }

                    // Default Pricing Provider Selector
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    val providerIconTint by animateColorAsState(
                                        targetValue = when (userPreferences.pricingProvider) {
                                            PricingProvider.CARDMARKET -> TcgTheme.colors.tcgGold
                                            PricingProvider.TCGPLAYER -> TcgTheme.colors.holoAccent
                                        },
                                        label = "pricingHeaderIconTint",
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.Sell,
                                        contentDescription = null,
                                        tint = providerIconTint,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_pricing_provider_title),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.settings_pricing_provider_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Column(
                                modifier = Modifier.selectableGroup(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                PricingProvider.entries.forEach { provider ->
                                    PricingProviderOptionRow(
                                        provider = provider,
                                        selected = provider == userPreferences.pricingProvider,
                                        onClick = { onPricingProviderSelected(provider) },
                                    )
                                }
                            }
                        }
                    }

                    // Card Cache & Pricing Refresh Card
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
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
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Storage,
                                        contentDescription = null,
                                        tint = TcgTheme.colors.holoAccent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_cache_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (cachedCardCount > 0) {
                                        TcgTheme.colors.holoAccent.copy(alpha = 0.16f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                ) {
                                    Text(
                                        text = if (cachedCardCount > 0) {
                                            stringResource(R.string.settings_cache_count, cachedCardCount)
                                        } else {
                                            stringResource(R.string.settings_cache_empty)
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (cachedCardCount > 0) {
                                            TcgTheme.colors.holoAccent
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }

                            Text(
                                text = stringResource(R.string.settings_cache_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            FilledTonalButton(
                                onClick = {
                                    onClearCardCache()
                                    coroutineScope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(cacheClearedMessage)
                                    }
                                },
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.settings_cache_clear_action),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }

                    // Saved Collection Wipe Card
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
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
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteForever,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_collection_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (collectionCardCount > 0) {
                                        MaterialTheme.colorScheme.errorContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                ) {
                                    Text(
                                        text = when (collectionCardCount) {
                                            0 -> stringResource(R.string.settings_cache_empty)
                                            1 -> stringResource(R.string.collection_count_single)
                                            else -> stringResource(
                                                R.string.collection_count_format,
                                                collectionCardCount,
                                            )
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (collectionCardCount > 0) {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }

                            Text(
                                text = stringResource(R.string.settings_collection_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            FilledTonalButton(
                                onClick = { showWipeConfirmDialog = true },
                                enabled = collectionCardCount > 0,
                                shape = MaterialTheme.shapes.large,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteForever,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.settings_collection_wipe_action),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }

                // Application / About Section
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSectionTitle(
                        title = stringResource(R.string.settings_section_info),
                        accent = TcgTheme.colors.pokeballRed,
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.extraLarge)
                            .clickable(onClick = dropUnlessResumed(block = onAboutClick)),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.25.dp, rememberHoloBorderBrush(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            AppLogo(modifier = Modifier.size(42.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_about_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = stringResource(R.string.settings_about_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Spacer(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .height(TCG_FLOATING_NAV_BAR_CLEARANCE + 8.dp),
                )
            }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = TCG_FLOATING_NAV_BAR_CLEARANCE + 4.dp,
                    ),
            )
        }
    }

    if (showWipeConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showWipeConfirmDialog = false },
            title = {
                Text(text = stringResource(R.string.settings_collection_wipe_dialog_title))
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.settings_collection_wipe_dialog_message,
                        collectionCardCount,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showWipeConfirmDialog = false
                        onWipeCollection()
                        coroutineScope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(collectionWipedMessage)
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(text = stringResource(R.string.settings_collection_wipe_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirmDialog = false }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SettingsSectionTitle(
    title: String,
    accent: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(start = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accent),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ThemeChoiceTile(
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            TcgTheme.colors.pokeballRed
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        },
        label = "themeTileBorder",
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f)
        },
        label = "themeTileBg",
    )

    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton,
            ),
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Miniature Theme Preview Swatch
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(8.dp),
                    ),
            ) {
                when (mode) {
                    ThemeMode.LIGHT -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFFFBF8F8)),
                        )
                    }

                    ThemeMode.DARK -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF141316)),
                        )
                    }

                    ThemeMode.SYSTEM -> {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(Color(0xFFFBF8F8)),
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(Color(0xFF141316)),
                            )
                        }
                    }
                }

                // Accent dot bar inside preview swatch
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) TcgTheme.colors.pokeballRed else TcgTheme.colors.cardBackBlue,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when (mode) {
                            ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                            ThemeMode.LIGHT -> Icons.Outlined.LightMode
                            ThemeMode.DARK -> Icons.Outlined.DarkMode
                        },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }

            Text(
                text = stringResource(mode.labelResId()),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun LanguageOptionRow(
    language: AppLanguage,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val badgeCode = when (language) {
        AppLanguage.SYSTEM -> "AUTO"
        AppLanguage.ENGLISH -> "EN"
        AppLanguage.POLISH -> "PL"
    }
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
        },
        label = "langRowBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            TcgTheme.colors.pokeballRed
        } else {
            Color.Transparent
        },
        label = "langRowBorder",
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton,
            ),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.5.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (selected) {
                    TcgTheme.colors.pokeballRed
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
            ) {
                Text(
                    text = badgeCode,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = stringResource(language.labelResId()),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.weight(1f),
            )

            if (selected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = TcgTheme.colors.pokeballRed,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun PricingProviderOptionRow(
    provider: PricingProvider,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val currencyBadge = when (provider) {
        PricingProvider.CARDMARKET -> "EUR"
        PricingProvider.TCGPLAYER -> "USD"
    }
    val accentColor = when (provider) {
        PricingProvider.CARDMARKET -> TcgTheme.colors.tcgGold
        PricingProvider.TCGPLAYER -> TcgTheme.colors.holoAccent
    }
    val onAccentColor = when (provider) {
        PricingProvider.CARDMARKET -> TcgTheme.colors.onTcgGold
        PricingProvider.TCGPLAYER -> Color(0xFF002026)
    }
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            accentColor.copy(alpha = 0.16f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
        },
        label = "pricingProviderRowBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            accentColor
        } else {
            Color.Transparent
        },
        label = "pricingProviderRowBorder",
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton,
            ),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.5.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (selected) {
                    accentColor
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
            ) {
                Text(
                    text = currencyBadge,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) onAccentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = stringResource(provider.labelResId()),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.weight(1f),
            )

            if (selected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@StringRes
private fun ThemeMode.labelResId(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}

@StringRes
private fun AppLanguage.labelResId(): Int = when (this) {
    AppLanguage.SYSTEM -> R.string.settings_language_system
    AppLanguage.ENGLISH -> R.string.settings_language_english
    AppLanguage.POLISH -> R.string.settings_language_polish
}

@StringRes
private fun PricingProvider.labelResId(): Int = when (this) {
    PricingProvider.CARDMARKET -> R.string.pricing_cardmarket_title
    PricingProvider.TCGPLAYER -> R.string.pricing_tcgplayer_title
}

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showEasterEgg by remember { mutableStateOf(false) }
    val logoRotation = remember { Animatable(0f) }
    val logoScale = remember { Animatable(1f) }
    val coroutineScope = rememberCoroutineScope()

    TcgBackdrop(
        modifier = modifier.fillMaxSize(),
        accentColor = TcgTheme.colors.pokeballRed,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PokedexScreenHeader(
                title = stringResource(R.string.about_title),
                onBack = dropUnlessResumed(block = onBack),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Branded Pokédex Hero Card
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.5.dp, rememberHoloBorderBrush(alpha = 0.65f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        TcgTheme.colors.pokeballRed.copy(alpha = 0.12f),
                                        Color.Transparent,
                                    ),
                                ),
                            )
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AppLogo(
                            modifier = Modifier
                                .size(76.dp)
                                .graphicsLayer {
                                    rotationZ = logoRotation.value
                                    scaleX = logoScale.value
                                    scaleY = logoScale.value
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    showEasterEgg = !showEasterEgg
                                    coroutineScope.launch {
                                        launch {
                                            logoScale.animateTo(1.14f, tween(110))
                                            logoScale.animateTo(
                                                1f,
                                                spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMedium,
                                                ),
                                            )
                                        }
                                        launch {
                                            val target = logoRotation.targetValue + 360f
                                            logoRotation.animateTo(
                                                target,
                                                spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessLow,
                                                ),
                                            )
                                        }
                                    }
                                },
                        )

                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )

                        Text(
                            text = stringResource(R.string.about_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )

                        AnimatedVisibility(
                            visible = showEasterEgg,
                            enter = fadeIn(tween(260)) + expandVertically(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            ),
                            exit = fadeOut(tween(180)) + shrinkVertically(tween(200)),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = TcgTheme.colors.holoAccent.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, rememberHoloBorderBrush(alpha = 0.7f)),
                            ) {
                                Text(
                                    text = stringResource(R.string.about_easter_egg),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }

                // Feature Highlight Badges
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AboutFeatureRow(
                        icon = Icons.Outlined.Bolt,
                        accent = TcgTheme.colors.pokeballRed,
                        label = stringResource(R.string.about_feature_offline),
                    )
                    AboutFeatureRow(
                        icon = Icons.Outlined.AutoAwesome,
                        accent = TcgTheme.colors.holoAccent,
                        label = stringResource(R.string.about_feature_ai),
                    )
                    AboutFeatureRow(
                        icon = Icons.Outlined.CollectionsBookmark,
                        accent = TcgTheme.colors.cardBackBlue,
                        label = stringResource(R.string.about_feature_collection),
                    )
                    AboutFeatureRow(
                        icon = Icons.Outlined.Image,
                        accent = TcgTheme.colors.tcgGold,
                        label = stringResource(R.string.about_feature_database),
                    )
                    AboutFeatureRow(
                        icon = Icons.Outlined.Sell,
                        accent = TcgTheme.colors.scanSuccess,
                        label = stringResource(R.string.about_feature_pricing),
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutFeatureRow(
    icon: ImageVector,
    accent: Color,
    label: String,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    TcgScannerTheme {
        SettingsScreen(
            userPreferences = UserPreferences(),
            cachedCardCount = 12,
            collectionCardCount = 8,
            onThemeModeSelected = {},
            onAppLanguageSelected = {},
            onPricingProviderSelected = {},
            onClearCardCache = {},
            onWipeCollection = {},
            onAboutClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenDarkPreview() {
    TcgScannerTheme(darkTheme = true) {
        SettingsScreen(
            userPreferences = UserPreferences(
                themeMode = ThemeMode.DARK,
                appLanguage = AppLanguage.POLISH,
                pricingProvider = PricingProvider.TCGPLAYER,
            ),
            cachedCardCount = 42,
            collectionCardCount = 24,
            onThemeModeSelected = {},
            onAppLanguageSelected = {},
            onPricingProviderSelected = {},
            onClearCardCache = {},
            onWipeCollection = {},
            onAboutClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AboutScreenPreview() {
    TcgScannerTheme {
        AboutScreen(onBack = {})
    }
}
