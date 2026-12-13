package com.app.tcgscanner.models

import com.app.tcgscanner.testing.TestFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class CardPricingModelsTest {

    @Test
    fun cardMarketVariant_primaryPrice_followsPriorityOrder() {
        assertEquals(1.0f, CardMarketPriceVariant(trend = 1.0f, avg = 2.0f, low = 3.0f).primaryPrice)
        assertEquals(2.0f, CardMarketPriceVariant(avg = 2.0f, low = 3.0f).primaryPrice)
        assertEquals(3.0f, CardMarketPriceVariant(low = 3.0f, avg7 = 4.0f).primaryPrice)
        assertEquals(4.0f, CardMarketPriceVariant(avg7 = 4.0f, avg30 = 5.0f).primaryPrice)
        assertEquals(5.0f, CardMarketPriceVariant(avg30 = 5.0f, avg1 = 6.0f).primaryPrice)
        assertEquals(6.0f, CardMarketPriceVariant(avg1 = 6.0f).primaryPrice)
        assertNull(CardMarketPriceVariant().primaryPrice)
        assertFalse(CardMarketPriceVariant().hasAnyPrice)
    }

    @Test
    fun cardMarketPricing_updatedDate_stripsTimeComponent() {
        val pricing = CardMarketPricing(updated = "2026-04-01T14:30:00Z")
        assertEquals("2026-04-01", pricing.updatedDate)
        assertNull(CardMarketPricing(updated = "   ").updatedDate)
    }

    @Test
    fun tcgPlayerPricing_selectsPrimaryAndSecondaryNonEmptyVariants() {
        val emptyNormal = TcgPlayerPriceVariant(type = TcgPlayerVariantType.NORMAL)
        val holo = TcgPlayerPriceVariant(type = TcgPlayerVariantType.HOLOFOIL, market = 12.5f)
        val reverse = TcgPlayerPriceVariant(type = TcgPlayerVariantType.REVERSE_HOLOFOIL, mid = 3.0f)

        val pricing = TcgPlayerPricing(variants = listOf(emptyNormal, holo, reverse))

        assertTrue(pricing.hasAnyPrice)
        assertEquals(holo, pricing.primaryVariant)
        assertEquals(reverse, pricing.secondaryVariant)
        assertEquals(12.5f, holo.primaryPrice)
        assertEquals(3.0f, reverse.primaryPrice)
    }

    @Test
    fun formatCardPrice_formatsUsdEurAndUnknownCurrencyFallback() {
        val usd = formatCardPrice(12.5f, "usd", Locale.US)
        assertTrue("Expected $ symbol in '$usd'", usd.contains("$"))
        assertTrue("Expected 12.50 in '$usd'", usd.contains("12.50"))

        val eur = formatCardPrice(4.2f, "EUR", Locale.US)
        assertTrue("Expected 4.20 in '$eur'", eur.contains("4.20"))

        val unknown = formatCardPrice(9.9f, "POKE", Locale.US)
        assertEquals("9.90 POKE", unknown)
    }

    @Test
    fun cardDetailInfo_shouldShowEvolveFrom_hidesForBasicStage() {
        val stage1 = TestFixtures.cardDetailInfo(stage = "Stage1", evolveFrom = "Sentret")
        val basicWithEvolveFrom = TestFixtures.cardDetailInfo(stage = "Basic", evolveFrom = "Pichu")
        val blankEvolveFrom = TestFixtures.cardDetailInfo(stage = "Stage2", evolveFrom = "  ")

        assertTrue(stage1.shouldShowEvolveFrom)
        assertFalse(basicWithEvolveFrom.shouldShowEvolveFrom)
        assertFalse(blankEvolveFrom.shouldShowEvolveFrom)
    }

    @Test
    fun collectionFilterState_hasActiveFilters_tracksQueryConditionAndSet() {
        assertFalse(CollectionFilterState().hasActiveFilters)
        assertFalse(CollectionFilterState(searchQuery = "   ").hasActiveFilters)
        assertTrue(CollectionFilterState(searchQuery = "Mew").hasActiveFilters)
        assertTrue(CollectionFilterState(selectedConditions = setOf(CardCondition.MINT)).hasActiveFilters)
        assertTrue(CollectionFilterState(selectedSetId = "base1").hasActiveFilters)
    }

    @Test
    fun cardCondition_fromStorageKey_isCaseInsensitiveWithNearMintFallback() {
        assertEquals(CardCondition.MINT, CardCondition.fromStorageKey("mint"))
        assertEquals(CardCondition.LIGHTLY_PLAYED, CardCondition.fromStorageKey("LIGHTLY_PLAYED"))
        assertEquals(CardCondition.NEAR_MINT, CardCondition.fromStorageKey(null))
        assertEquals(CardCondition.NEAR_MINT, CardCondition.fromStorageKey("UNKNOWN_GRADE"))
    }

    @Test
    fun appLanguage_fromLanguageTag_mapsPolishEnglishAndFallback() {
        assertEquals(AppLanguage.POLISH, AppLanguage.fromLanguageTag("pl-PL"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromLanguageTag("en-US"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromLanguageTag("de-DE"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromLanguageTag(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromLanguageTag(""))
    }
}
