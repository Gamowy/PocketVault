package com.app.tcgscanner.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import com.app.tcgscanner.R
import com.app.tcgscanner.ui.components.CardScannerIcons
import com.app.tcgscanner.ui.components.PokedexIcons
import kotlinx.serialization.Serializable

@Serializable
data object ScannerRoute : NavKey

@Serializable
data class ScanResultRoute(
    val imagePath: String,
) : NavKey

@Serializable
data object CollectionRoute : NavKey

@Serializable
data object ManualAddCardRoute : NavKey

@Serializable
data class CardDetailRoute(
    val cardId: String,
    val fromScan: Boolean = false,
    val fromManualSearch: Boolean = false,
    val collectionEntryId: Long? = null,
) : NavKey

@Serializable
data object SettingsRoute : NavKey

@Serializable
data object AboutRoute : NavKey

data class TopLevelDestination(
    val route: NavKey,
    @StringRes val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val TOP_LEVEL_DESTINATIONS: List<TopLevelDestination> = listOf(
    TopLevelDestination(
        route = ScannerRoute,
        labelResId = R.string.nav_scanner,
        selectedIcon = CardScannerIcons.Filled,
        unselectedIcon = CardScannerIcons.Outlined
    ),
    TopLevelDestination(
        route = CollectionRoute,
        labelResId = R.string.nav_collection,
        selectedIcon = PokedexIcons.Filled,
        unselectedIcon = PokedexIcons.Outlined
    ),
    TopLevelDestination(
        route = SettingsRoute,
        labelResId = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )
)

val TOP_LEVEL_ROUTES: Set<NavKey> = TOP_LEVEL_DESTINATIONS.map { it.route }.toSet()
