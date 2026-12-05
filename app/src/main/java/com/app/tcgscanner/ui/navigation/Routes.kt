package com.app.tcgscanner.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object ScannerRoute : NavKey

@Serializable
data class CapturedCardPreviewRoute(
    val imagePath: String,
) : NavKey

@Serializable
data class ScanResultRoute(
    val cardId: String,
    val confidence: Float,
) : NavKey

@Serializable
data object CollectionRoute : NavKey

@Serializable
data class CardDetailRoute(
    val cardId: String
) : NavKey

@Serializable
data object SettingsRoute : NavKey

@Serializable
data object AboutRoute : NavKey

data class TopLevelDestination(
    val route: NavKey,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val TOP_LEVEL_DESTINATIONS: List<TopLevelDestination> = listOf(
    TopLevelDestination(
        route = ScannerRoute,
        label = "Scanner",
        selectedIcon = Icons.Filled.QrCodeScanner,
        unselectedIcon = Icons.Outlined.QrCodeScanner
    ),
    TopLevelDestination(
        route = CollectionRoute,
        label = "Collection",
        selectedIcon = Icons.Filled.CollectionsBookmark,
        unselectedIcon = Icons.Outlined.CollectionsBookmark
    ),
    TopLevelDestination(
        route = SettingsRoute,
        label = "Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )
)

val TOP_LEVEL_ROUTES: Set<NavKey> = TOP_LEVEL_DESTINATIONS.map { it.route }.toSet()
