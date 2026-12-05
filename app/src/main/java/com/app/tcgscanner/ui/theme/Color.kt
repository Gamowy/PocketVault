package com.app.tcgscanner.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Core Pokémon TCG Brand Palette
val PokeballRed = Color(0xFFDC0A2D)
val CardBackBlue = Color(0xFF1E4C9A)
val TcgGold = Color(0xFFFFCB05)

// Light Color Scheme Tokens
val LightPrimary = Color(0xFFCC001F)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFFFDAD7)
val LightOnPrimaryContainer = Color(0xFF410004)

val LightSecondary = Color(0xFF1E4C9A)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFD9E2FF)
val LightOnSecondaryContainer = Color(0xFF001945)

val LightTertiary = Color(0xFF8C6200)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFFFDF9B)
val LightOnTertiaryContainer = Color(0xFF2D1D00)

val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF410002)

val LightBackground = Color(0xFFFBF8F8)
val LightOnBackground = Color(0xFF1D1B1C)
val LightSurface = Color(0xFFFBF8F8)
val LightOnSurface = Color(0xFF1D1B1C)
val LightSurfaceVariant = Color(0xFFF1DFE0)
val LightOnSurfaceVariant = Color(0xFF514344)
val LightOutline = Color(0xFF847374)
val LightOutlineVariant = Color(0xFFD5C2C3)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF6F2F3)
val LightSurfaceContainer = Color(0xFFF0ECED)
val LightSurfaceContainerHigh = Color(0xFFEAE6E7)
val LightSurfaceContainerHighest = Color(0xFFE4E0E1)

// Dark Color Scheme Tokens
val DarkPrimary = Color(0xFFFFB3AC)
val DarkOnPrimary = Color(0xFF68000A)
val DarkPrimaryContainer = Color(0xFF930012)
val DarkOnPrimaryContainer = Color(0xFFFFDAD7)

val DarkSecondary = Color(0xFFB0C6FF)
val DarkOnSecondary = Color(0xFF002D6F)
val DarkSecondaryContainer = Color(0xFF053B8B)
val DarkOnSecondaryContainer = Color(0xFFD9E2FF)

val DarkTertiary = Color(0xFFF6C244)
val DarkOnTertiary = Color(0xFF473000)
val DarkTertiaryContainer = Color(0xFF6A4800)
val DarkOnTertiaryContainer = Color(0xFFFFDF9B)

val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)

val DarkBackground = Color(0xFF141316)
val DarkOnBackground = Color(0xFFE6E1E4)
val DarkSurface = Color(0xFF141316)
val DarkOnSurface = Color(0xFFE6E1E4)
val DarkSurfaceVariant = Color(0xFF514344)
val DarkOnSurfaceVariant = Color(0xFFD5C2C3)
val DarkOutline = Color(0xFF9E8C8E)
val DarkOutlineVariant = Color(0xFF514344)
val DarkSurfaceContainerLowest = Color(0xFF0F0E11)
val DarkSurfaceContainerLow = Color(0xFF1C1B1E)
val DarkSurfaceContainer = Color(0xFF201F23)
val DarkSurfaceContainerHigh = Color(0xFF2B292D)
val DarkSurfaceContainerHighest = Color(0xFF363438)

/**
 * Semantic brand & scanner colors beyond standard Material 3 roles.
 */
@Immutable
data class TcgExtendedColors(
    val pokeballRed: Color,
    val cardBackBlue: Color,
    val tcgGold: Color,
    val onTcgGold: Color,
    val scanSuccess: Color,
    val scanWarning: Color,
    val holoAccent: Color,
)

val LightTcgExtendedColors = TcgExtendedColors(
    pokeballRed = PokeballRed,
    cardBackBlue = CardBackBlue,
    tcgGold = TcgGold,
    onTcgGold = Color(0xFF2D1D00),
    scanSuccess = Color(0xFF1B8A4B),
    scanWarning = Color(0xFFD97706),
    holoAccent = Color(0xFF00ACC1),
)

val DarkTcgExtendedColors = TcgExtendedColors(
    pokeballRed = Color(0xFFFF5263),
    cardBackBlue = Color(0xFF6A9CFF),
    tcgGold = Color(0xFFFFD54F),
    onTcgGold = Color(0xFF2D1D00),
    scanSuccess = Color(0xFF4ADE80),
    scanWarning = Color(0xFFFBBF24),
    holoAccent = Color(0xFF4DD0E1),
)

/**
 * Official-inspired Pokémon TCG Energy Type colors for card badges & filters.
 */
@Immutable
data class PokemonEnergyColors(
    val grass: Color = Color(0xFF4CAF50),
    val fire: Color = Color(0xFFE53935),
    val water: Color = Color(0xFF1E88E5),
    val lightning: Color = Color(0xFFFBC02D),
    val psychic: Color = Color(0xFF9C27B0),
    val fighting: Color = Color(0xFFD84315),
    val darkness: Color = Color(0xFF37474F),
    val metal: Color = Color(0xFF78909C),
    val fairy: Color = Color(0xFFEC407A),
    val dragon: Color = Color(0xFFC59B27),
    val colorless: Color = Color(0xFFBDBDBD),
)
