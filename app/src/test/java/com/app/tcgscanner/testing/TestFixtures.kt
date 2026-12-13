package com.app.tcgscanner.testing

import com.app.tcgscanner.core.db.CollectionCardEntity
import com.app.tcgscanner.core.db.CollectionCardWithPrice
import com.app.tcgscanner.models.CardCondition
import com.app.tcgscanner.models.CardDetailInfo
import com.app.tcgscanner.models.CardMarketPriceVariant
import com.app.tcgscanner.models.CardMarketPricing
import com.app.tcgscanner.models.CardMatch
import com.app.tcgscanner.models.CardMeta
import com.app.tcgscanner.models.CardPricing
import com.app.tcgscanner.models.CardSetInfo
import com.app.tcgscanner.models.RecognitionResult
import com.app.tcgscanner.models.RecognitionStatus
import com.app.tcgscanner.models.TcgPlayerPriceVariant
import com.app.tcgscanner.models.TcgPlayerPricing
import com.app.tcgscanner.models.TcgPlayerVariantType
import com.app.tcgscanner.services.TcgDexCardBriefDto
import com.app.tcgscanner.services.TcgDexCardCountDto
import com.app.tcgscanner.services.TcgDexCardDto
import com.app.tcgscanner.services.TcgDexCardMarketDto
import com.app.tcgscanner.services.TcgDexPricingDto
import com.app.tcgscanner.services.TcgDexSetResumeDto
import com.app.tcgscanner.services.TcgDexTcgPlayerDto
import com.app.tcgscanner.services.TcgDexTcgPlayerVariantDto

object TestFixtures {
    val charizardMeta = CardMeta(
        id = "base1-4",
        name = "Charizard",
        set_id = "base1",
        set_name = "Base Set",
        localId = "4",
    )

    val furretMeta = CardMeta(
        id = "swsh3-136",
        name = "Furret",
        set_id = "swsh3",
        set_name = "Darkness Ablaze",
        localId = "136",
    )

    val mewExMeta = CardMeta(
        id = "sv03.5-151",
        name = "Mew ex",
        set_id = "sv03.5",
        set_name = "151",
        localId = "151",
    )

    val pikachuMeta = CardMeta(
        id = "base1-58",
        name = "Pikachu",
        set_id = "base1",
        set_name = "Base Set",
        localId = "58",
    )

    val sampleCatalog: List<CardMeta> = listOf(
        charizardMeta,
        furretMeta,
        mewExMeta,
        pikachuMeta,
    )

    fun cardDetailInfo(
        id: String = furretMeta.id,
        localId: String = furretMeta.localId,
        name: String = furretMeta.name,
        setId: String = furretMeta.set_id,
        setName: String = furretMeta.set_name,
        officialCount: Int? = 189,
        stage: String? = "Stage1",
        evolveFrom: String? = "Sentret",
        rarity: String? = "Uncommon",
        illustrator: String? = "tetsuya koizumi",
        types: List<String> = listOf("Colorless"),
        description: String? = "It makes a nest to suit its long and skinny body.",
    ) = CardDetailInfo(
        id = id,
        localId = localId,
        name = name,
        category = "Pokemon",
        illustrator = illustrator,
        rarity = rarity,
        set = CardSetInfo(
            id = setId,
            name = setName,
            officialCount = officialCount,
            totalCount = officialCount?.plus(12),
        ),
        types = types,
        stage = stage,
        evolveFrom = evolveFrom,
        description = description,
    )

    fun cardPricing(
        cmTrend: Float? = 1.25f,
        tpMarket: Float? = 1.50f,
    ) = CardPricing(
        cardmarket = CardMarketPricing(
            currency = "EUR",
            updated = "2026-04-01T12:00:00Z",
            normal = CardMarketPriceVariant(trend = cmTrend, low = 0.50f, avg = 1.10f),
        ),
        tcgplayer = TcgPlayerPricing(
            currency = "USD",
            updated = "2026-04-01T12:00:00Z",
            variants = listOf(
                TcgPlayerPriceVariant(
                    type = TcgPlayerVariantType.NORMAL,
                    market = tpMarket,
                    low = 0.80f,
                    mid = 1.40f,
                    high = 3.00f,
                ),
            ),
        ),
    )

    fun collectionEntity(
        id: Long = 1L,
        cardId: String = furretMeta.id,
        name: String = furretMeta.name,
        setId: String = furretMeta.set_id,
        setName: String = furretMeta.set_name,
        localId: String = furretMeta.localId,
        imageLowUrl: String? = null,
        imageHighUrl: String? = null,
        condition: CardCondition = CardCondition.NEAR_MINT,
        addedAtMs: Long = 1_700_000_000_000L,
    ) = CollectionCardEntity(
        id = id,
        cardId = cardId,
        name = name,
        setId = setId,
        setName = setName,
        localId = localId,
        imageLowUrl = imageLowUrl,
        imageHighUrl = imageHighUrl,
        condition = condition.name,
        addedAtMs = addedAtMs,
    )

    fun collectionCardWithPrice(
        entity: CollectionCardEntity = collectionEntity(),
        cardmarketPrice: Float? = 1.25f,
        tcgplayerPrice: Float? = 1.50f,
        cachedFetchedAtMs: Long? = 1_700_000_000_000L,
    ) = CollectionCardWithPrice(
        entry = entity,
        cardmarketPrice = cardmarketPrice,
        tcgplayerPrice = tcgplayerPrice,
        cachedFetchedAtMs = cachedFetchedAtMs,
    )

    fun tcgDexCardDto(
        id: String = furretMeta.id,
        localId: String = furretMeta.localId,
        name: String = furretMeta.name,
        image: String? = "https://assets.tcgdex.net/en/swsh/swsh3/136",
        setId: String = furretMeta.set_id,
        setName: String = furretMeta.set_name,
        cmTrend: Float? = 0.25f,
        tpMarket: Float? = 0.29f,
    ) = TcgDexCardDto(
        id = id,
        localId = localId,
        name = name,
        category = "Pokemon",
        image = image,
        illustrator = "tetsuya koizumi",
        rarity = "Uncommon",
        set = TcgDexSetResumeDto(
            id = setId,
            name = setName,
            logo = "https://assets.tcgdex.net/en/swsh/swsh3/logo",
            symbol = "https://assets.tcgdex.net/univ/swsh/swsh3/symbol",
            cardCount = TcgDexCardCountDto(official = 189, total = 201),
        ),
        types = listOf("Colorless"),
        stage = "Stage1",
        evolveFrom = "Sentret",
        description = "It makes a nest to suit its long and skinny body.",
        pricing = TcgDexPricingDto(
            cardmarket = TcgDexCardMarketDto(
                updated = "2026-04-01T00:00:00Z",
                unit = "EUR",
                trend = cmTrend,
                low = 0.05f,
                avg = 0.22f,
            ),
            tcgplayer = TcgDexTcgPlayerDto(
                updated = "2026-04-01T00:00:00Z",
                unit = "USD",
                normal = TcgDexTcgPlayerVariantDto(
                    marketPrice = tpMarket,
                    lowPrice = 0.10f,
                    midPrice = 0.30f,
                    highPrice = 1.00f,
                ),
            ),
        ),
    )

    fun tcgDexBriefDto(
        id: String = charizardMeta.id,
        localId: String = charizardMeta.localId,
        name: String = charizardMeta.name,
        image: String? = "https://assets.tcgdex.net/en/base/base1/4",
    ) = TcgDexCardBriefDto(
        id = id,
        localId = localId,
        name = name,
        image = image,
    )

    fun recognitionResult(
        imagePath: String = "/tmp/card.jpg",
        status: RecognitionStatus = RecognitionStatus.RECOGNIZED,
        matches: List<CardMatch> = listOf(
            CardMatch(
                card = furretMeta,
                row = 0,
                hybridScore = 1.25f,
                embSim = 0.90f,
                phashSim = 0.70f,
                confidence = 1.15f,
            ),
            CardMatch(
                card = charizardMeta,
                row = 1,
                hybridScore = 0.80f,
                embSim = 0.55f,
                phashSim = 0.50f,
                confidence = 0.65f,
            ),
        ),
    ) = RecognitionResult(
        imagePath = imagePath,
        status = status,
        confidence = matches.firstOrNull()?.confidence ?: 0f,
        margin = 0.45f,
        rotationDegrees = 0,
        bestInset = 0.04f,
        topMatches = matches,
        inferenceTimeMs = 42L,
    )
}
