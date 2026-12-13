package com.app.tcgscanner.core.db

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.app.tcgscanner.models.CardCondition
import com.app.tcgscanner.testing.TestFixtures
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class TcgScannerDatabaseTest {

    private lateinit var database: TcgScannerDatabase
    private lateinit var collectionDao: CollectionCardDao
    private lateinit var cachedDao: CachedCardDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        database = Room.inMemoryDatabaseBuilder(context, TcgScannerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        collectionDao = database.collectionCardDao()
        cachedDao = database.cachedCardDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun observeAll_joinsCachedPricesAndOrdersNewestFirst() = runTest {
        cachedDao.upsert(
            CachedCardEntity(
                cardId = "swsh3-136",
                name = "Furret",
                setId = "swsh3",
                setName = "Darkness Ablaze",
                localId = "136",
                rarity = "Uncommon",
                cardmarketPrice = 0.25f,
                tcgplayerPrice = 0.29f,
                payloadJson = "{}",
                fetchedAtMs = 5_000L,
            ),
        )

        val olderId = collectionDao.insert(
            TestFixtures.collectionEntity(
                id = 0L,
                cardId = "swsh3-136",
                addedAtMs = 1_000L,
            ),
        )
        val newerId = collectionDao.insert(
            TestFixtures.collectionEntity(
                id = 0L,
                cardId = "base1-4",
                name = "Charizard",
                setId = "base1",
                setName = "Base Set",
                localId = "4",
                addedAtMs = 2_000L,
            ),
        )

        val results = collectionDao.observeAll().first()
        assertEquals(2, results.size)
        assertEquals(newerId, results[0].entry.id)
        assertNull(results[0].cardmarketPrice)

        assertEquals(olderId, results[1].entry.id)
        assertEquals(0.25f, results[1].cardmarketPrice)
        assertEquals(0.29f, results[1].tcgplayerPrice)
        assertEquals(5_000L, results[1].cachedFetchedAtMs)
    }

    @Test
    fun backfillImageUrls_fillsNullsWithoutOverwritingExistingUrls() = runTest {
        val missingBothId = collectionDao.insert(
            TestFixtures.collectionEntity(
                id = 0L,
                cardId = "swsh3-136",
                imageLowUrl = null,
                imageHighUrl = null,
            ),
        )
        val hasLowOnlyId = collectionDao.insert(
            TestFixtures.collectionEntity(
                id = 0L,
                cardId = "swsh3-136",
                imageLowUrl = "https://existing/low.webp",
                imageHighUrl = null,
            ),
        )

        collectionDao.backfillImageUrls(
            cardId = "swsh3-136",
            imageLowUrl = "https://new/low.webp",
            imageHighUrl = "https://new/high.webp",
        )

        val first = collectionDao.observeById(missingBothId).first()
        assertEquals("https://new/low.webp", first?.imageLowUrl)
        assertEquals("https://new/high.webp", first?.imageHighUrl)

        val second = collectionDao.observeById(hasLowOnlyId).first()
        assertEquals("https://existing/low.webp", second?.imageLowUrl)
        assertEquals("https://new/high.webp", second?.imageHighUrl)
    }

    @Test
    fun updateConditionDeleteAndClearAll_workAsExpected() = runTest {
        val id = collectionDao.insert(
            TestFixtures.collectionEntity(id = 0L, condition = CardCondition.NEAR_MINT),
        )
        assertEquals(1, collectionDao.observeCount().first())

        collectionDao.updateCondition(id, CardCondition.DAMAGED.name)
        assertEquals(CardCondition.DAMAGED, collectionDao.observeById(id).first()?.parsedCondition)

        collectionDao.deleteById(id)
        assertEquals(0, collectionDao.observeCount().first())

        collectionDao.insert(TestFixtures.collectionEntity(id = 0L))
        collectionDao.insert(TestFixtures.collectionEntity(id = 0L, cardId = "base1-4"))
        assertEquals(2, collectionDao.observeCount().first())

        collectionDao.clearAll()
        assertEquals(0, collectionDao.observeCount().first())
    }

    @Test
    fun pruneToLimit_evictsOldestNonCollectionEntriesWhileProtectingCollectionCards() = runTest {
        // Card A is in collection and is the OLDEST cached entry — must NOT be evicted
        collectionDao.insert(TestFixtures.collectionEntity(id = 0L, cardId = "card-a"))
        cachedDao.upsert(cachedEntity("card-a", fetchedAtMs = 100L))
        cachedDao.upsert(cachedEntity("card-b", fetchedAtMs = 200L))
        cachedDao.upsert(cachedEntity("card-c", fetchedAtMs = 300L))
        cachedDao.upsert(cachedEntity("card-d", fetchedAtMs = 400L))

        cachedDao.pruneToLimit(maxEntries = 2)

        assertNotNull(cachedDao.getById("card-a")) // protected by collection_cards
        assertNull(cachedDao.getById("card-b"))    // evicted
        assertNotNull(cachedDao.getById("card-c")) // kept (top 2 newest)
        assertNotNull(cachedDao.getById("card-d")) // kept (top 2 newest)
    }

    private fun cachedEntity(cardId: String, fetchedAtMs: Long) = CachedCardEntity(
        cardId = cardId,
        name = cardId,
        setId = "set1",
        setName = "Set 1",
        localId = "1",
        rarity = null,
        cardmarketPrice = null,
        tcgplayerPrice = null,
        payloadJson = "{}",
        fetchedAtMs = fetchedAtMs,
    )
}
