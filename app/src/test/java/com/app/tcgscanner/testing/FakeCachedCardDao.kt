package com.app.tcgscanner.testing

import com.app.tcgscanner.core.db.CachedCardDao
import com.app.tcgscanner.core.db.CachedCardEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeCachedCardDao(
    private val protectedCardIds: () -> Set<String> = { emptySet() },
) : CachedCardDao {

    private val entries = MutableStateFlow<Map<String, CachedCardEntity>>(emptyMap())

    val currentEntries: Map<String, CachedCardEntity>
        get() = entries.value

    override suspend fun getById(cardId: String): CachedCardEntity? = entries.value[cardId]

    override suspend fun upsert(entity: CachedCardEntity) {
        entries.update { it + (entity.cardId to entity) }
    }

    override fun observeCount(): Flow<Int> = entries.map { it.size }

    override suspend fun clearAll() {
        entries.value = emptyMap()
    }

    override suspend fun pruneToLimit(maxEntries: Int) {
        val protected = protectedCardIds()
        entries.update { map ->
            val keptIds = map.values
                .sortedByDescending { it.fetchedAtMs }
                .take(maxEntries)
                .map { it.cardId }
                .toSet()
            map.filterKeys { it in keptIds || it in protected }
        }
    }
}
