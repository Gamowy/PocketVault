package com.app.tcgscanner.models

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class AppLanguage(val languageTag: String?) {
    SYSTEM(null),
    ENGLISH("en"),
    POLISH("pl"),
    ;

    companion object {
        fun fromLanguageTag(tag: String?): AppLanguage {
            if (tag.isNullOrBlank()) return SYSTEM
            val normalized = tag.lowercase()
            return when {
                normalized.startsWith("pl") -> POLISH
                normalized.startsWith("en") -> ENGLISH
                else -> SYSTEM
            }
        }
    }
}

enum class PricingProvider {
    CARDMARKET,
    TCGPLAYER,
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val pricingProvider: PricingProvider = PricingProvider.CARDMARKET,
)
