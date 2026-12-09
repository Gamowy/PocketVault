package com.app.tcgscanner.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.app.tcgscanner.R
import com.app.tcgscanner.ui.navigation.TopLevelDestination
import com.app.tcgscanner.ui.theme.TcgTheme
import com.app.tcgscanner.viewmodels.CardImageState

const val POKEMON_CARD_ASPECT_RATIO = 2.5f / 3.5f

/**
 * Bottom clearance above system navigation bar insets for content overlaid by [TcgFloatingNavBar].
 */
val TCG_FLOATING_NAV_BAR_CLEARANCE = 84.dp

/**
 * Subtle Poké Ball watermark and atmospheric radial glow backdrop used across app screens.
 */
@Composable
fun TcgBackdrop(
    modifier: Modifier = Modifier,
    accentColor: Color = TcgTheme.colors.pokeballRed,
    content: @Composable BoxScope.() -> Unit,
) {
    val surfaceColor = MaterialTheme.colorScheme.background
    val watermarkColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.045f)
    val secondaryGlow = TcgTheme.colors.cardBackBlue.copy(alpha = 0.06f)
    val primaryGlow = accentColor.copy(alpha = 0.07f)

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(surfaceColor)
                .drawWithCache {
                    val primaryCenter = Offset(size.width * 0.92f, size.height * 0.08f)
                    val primaryRadius = size.minDimension * 0.78f
                    val primaryBrush = Brush.radialGradient(
                        colors = listOf(primaryGlow, Color.Transparent),
                        center = primaryCenter,
                        radius = primaryRadius,
                    )

                    val secondaryCenter = Offset(size.width * 0.08f, size.height * 0.88f)
                    val secondaryRadius = size.minDimension * 0.7f
                    val secondaryBrush = Brush.radialGradient(
                        colors = listOf(secondaryGlow, Color.Transparent),
                        center = secondaryCenter,
                        radius = secondaryRadius,
                    )

                    val watermarkRadius = size.minDimension * 0.36f
                    val watermarkCenter = Offset(size.width * 0.94f, size.height * 0.11f)
                    val innerRingRadius = watermarkRadius * 0.30f
                    val outerStroke = Stroke(width = 16.dp.toPx())
                    val bandStrokeWidth = 14.dp.toPx()
                    val innerStroke = Stroke(width = 12.dp.toPx())
                    val leftBandStart = Offset(watermarkCenter.x - watermarkRadius, watermarkCenter.y)
                    val leftBandEnd = Offset(watermarkCenter.x - innerRingRadius, watermarkCenter.y)
                    val rightBandStart = Offset(watermarkCenter.x + innerRingRadius, watermarkCenter.y)
                    val rightBandEnd = Offset(watermarkCenter.x + watermarkRadius, watermarkCenter.y)

                    onDrawBehind {
                        drawCircle(
                            brush = primaryBrush,
                            radius = primaryRadius,
                            center = primaryCenter,
                        )
                        drawCircle(
                            brush = secondaryBrush,
                            radius = secondaryRadius,
                            center = secondaryCenter,
                        )
                        drawCircle(
                            color = watermarkColor,
                            radius = watermarkRadius,
                            center = watermarkCenter,
                            style = outerStroke,
                        )
                        drawLine(
                            color = watermarkColor,
                            start = leftBandStart,
                            end = leftBandEnd,
                            strokeWidth = bandStrokeWidth,
                        )
                        drawLine(
                            color = watermarkColor,
                            start = rightBandStart,
                            end = rightBandEnd,
                            strokeWidth = bandStrokeWidth,
                        )
                        drawCircle(
                            color = watermarkColor,
                            radius = innerRingRadius,
                            center = watermarkCenter,
                            style = innerStroke,
                        )
                    }
                },
            content = content,
        )
    }
}

/**
 * Bespoke Pokédex-inspired screen header featuring a glowing optical sensor lens,
 * tri-LED indicators, optional back navigation, trailing action/badge, and stepped bezel line.
 */
@Composable
fun PokedexScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val holoCyan = TcgTheme.colors.holoAccent
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    val accentLineColor = TcgTheme.colors.pokeballRed.copy(alpha = 0.7f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 66.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                PokedexSensorLens(
                    lensColor = holoCyan,
                    modifier = Modifier.size(34.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (trailing != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    content = trailing,
                )
            }
        }

        // Signature stepped Pokédex bezel divider
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp),
        ) {
            val stepStartX = size.width * 0.34f
            val stepEndX = size.width * 0.42f
            val lowY = size.height - 2.dp.toPx()
            val highY = 2.dp.toPx()

            val fullPath = Path().apply {
                moveTo(0f, lowY)
                lineTo(stepStartX, lowY)
                lineTo(stepEndX, highY)
                lineTo(size.width, highY)
            }
            drawPath(
                path = fullPath,
                color = dividerColor,
                style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round),
            )

            // Highlight accent segment along the left bezel
            val accentPath = Path().apply {
                moveTo(16.dp.toPx(), lowY)
                lineTo(stepStartX, lowY)
                lineTo(stepEndX, highY)
            }
            drawPath(
                path = accentPath,
                color = accentLineColor,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
fun PokedexSensorLens(
    lensColor: Color,
    modifier: Modifier = Modifier,
) {
    val ringColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val borderColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Outer metallic ring
        drawCircle(color = borderColor, radius = radius, center = center)
        drawCircle(color = ringColor, radius = radius * 0.88f, center = center)

        // Deep glowing cyan/holo sensor glass
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.85f),
                    lensColor,
                    lensColor.copy(alpha = 0.72f),
                ),
                center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f),
                radius = radius * 0.9f,
            ),
            radius = radius * 0.72f,
            center = center,
        )

        // Specular highlight glint
        drawCircle(
            color = Color.White.copy(alpha = 0.82f),
            radius = radius * 0.18f,
            center = Offset(center.x - radius * 0.24f, center.y - radius * 0.24f),
        )
    }
}

/**
 * Custom floating pill navigation dock replacing the generic Material 3 NavigationBar.
 */
@Composable
fun TcgFloatingNavBar(
    destinations: List<TopLevelDestination>,
    selectedIndex: Int,
    onDestinationSelected: (TopLevelDestination) -> Unit,
    darkSurface: Boolean,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (darkSurface) {
        Color(0xFF17161B).copy(alpha = 0.94f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f)
    }
    val borderColor = if (darkSurface) {
        Color.White.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    }
    val activePillColor = TcgTheme.colors.pokeballRed.copy(alpha = 0.24f)
    val activeContentColor = if (darkSurface) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val inactiveContentColor = if (darkSurface) {
        Color.White.copy(alpha = 0.62f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = containerColor,
            shadowElevation = if (darkSurface) 10.dp else 6.dp,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEachIndexed { index, destination ->
                    val isSelected = index == selectedIndex
                    val label = stringResource(destination.labelResId)
                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) activePillColor else Color.Transparent,
                        animationSpec = tween(220),
                        label = "navPillBg",
                    )
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) activeContentColor else inactiveContentColor,
                        animationSpec = tween(220),
                        label = "navTint",
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(pillBg)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = { onDestinationSelected(destination) },
                            )
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isSelected) {
                                destination.selectedIcon
                            } else {
                                destination.unselectedIcon
                            },
                            contentDescription = label,
                            tint = tint,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Reusable Poké Ball emblem drawn cleanly on Canvas for branding and hero elements.
 */
@Composable
fun PokeballEmblem(
    modifier: Modifier = Modifier,
    redColor: Color = TcgTheme.colors.pokeballRed,
    outlineColor: Color = Color(0xFF1D1B1C),
    centerGlowColor: Color = Color.White,
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val bandStroke = size.minDimension * 0.11f

        drawArc(
            color = redColor,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
        )
        drawArc(
            color = Color.White,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = true,
        )
        drawLine(
            color = outlineColor,
            start = Offset(0f, center.y),
            end = Offset(size.width, center.y),
            strokeWidth = bandStroke,
        )
        drawCircle(
            color = outlineColor,
            radius = radius - (bandStroke * 0.25f),
            center = center,
            style = Stroke(width = bandStroke * 0.55f),
        )
        drawCircle(
            color = outlineColor,
            radius = radius * 0.34f,
            center = center,
        )
        drawCircle(
            color = centerGlowColor,
            radius = radius * 0.21f,
            center = center,
        )
        drawCircle(
            color = outlineColor.copy(alpha = 0.25f),
            radius = radius * 0.11f,
            center = center,
            style = Stroke(width = 1.5.dp.toPx()),
        )
    }
}

/**
 * Holographic border brush inspired by rare Pokémon TCG foil cards.
 */
@Composable
fun rememberHoloBorderBrush(alpha: Float = 0.65f): Brush {
    val gold = TcgTheme.colors.tcgGold.copy(alpha = alpha)
    val holo = TcgTheme.colors.holoAccent.copy(alpha = alpha)
    val blue = TcgTheme.colors.cardBackBlue.copy(alpha = alpha)
    val red = TcgTheme.colors.pokeballRed.copy(alpha = alpha * 0.85f)
    return remember(gold, holo, blue, red) {
        Brush.linearGradient(
            colors = listOf(gold, holo, blue, red, gold),
        )
    }
}

/**
 * Shared TCG Card Artwork display with Coil 3 loading and real Pokémon card back fallback.
 */
@Composable
fun TcgCardArtwork(
    cardName: String,
    imageState: CardImageState?,
    useHighRes: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
        contentAlignment = Alignment.Center,
    ) {
        when (imageState) {
            null, CardImageState.Loading -> {
                TcgCardShimmerPlaceholder(useHighRes = useHighRes)
            }

            CardImageState.Unavailable -> {
                CardBackArtwork()
            }

            is CardImageState.Loaded -> {
                val context = LocalContext.current
                val imageUrl = if (useHighRes) imageState.highResUrl else imageState.lowResUrl
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(R.string.cd_card_image, cardName),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        TcgCardShimmerPlaceholder(useHighRes = useHighRes)
                    },
                    error = {
                        CardBackArtwork()
                    },
                )
            }
        }
    }
}

@Composable
private fun TcgCardShimmerPlaceholder(useHighRes: Boolean) {
    val transition = rememberInfiniteTransition(label = "cardShimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "cardShimmerAlpha",
    )
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = TcgTheme.colors.holoAccent.copy(alpha = 0.08f + (progress * 0.10f))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(if (useHighRes) 28.dp else 16.dp),
            strokeWidth = if (useHighRes) 2.5.dp else 2.dp,
            color = TcgTheme.colors.tcgGold,
        )
    }
}

@Composable
fun CardBackArtwork(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.card_back),
        contentDescription = stringResource(R.string.scan_result_image_unavailable),
        contentScale = ContentScale.Crop,
        modifier = modifier.fillMaxSize(),
    )
}
