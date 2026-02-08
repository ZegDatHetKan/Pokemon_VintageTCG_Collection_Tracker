package com.pokemonvintage.tracker.data.repository

import com.pokemonvintage.tracker.data.local.dao.SetCollectionDao
import com.pokemonvintage.tracker.data.local.entity.SetCollectionEntity
import com.pokemonvintage.tracker.domain.model.CardRarityCategory
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.domain.model.ProgressEditionFilter
import com.pokemonvintage.tracker.domain.model.SetCollection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SetCollectionRepository @Inject constructor(
    private val dao: SetCollectionDao
) {

    fun getCollectionsForSet(setId: String): Flow<List<SetCollection>> {
        return dao.getCollectionsForSet(setId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun getCollectionsForSetOnce(setId: String): List<SetCollection> {
        return dao.getCollectionsForSetOnce(setId).map { it.toDomain() }
    }

    suspend fun getAllCollections(): List<SetCollection> {
        return dao.getAllCollections().map { it.toDomain() }
    }

    /**
     * Ensures at least one (default) collection exists for the given set.
     * Returns true if a default collection was created.
     */
    suspend fun ensureDefaultCollection(setId: String): Boolean {
        val count = dao.getCollectionCountForSet(setId)
        if (count == 0) {
            dao.insertCollection(
                SetCollectionEntity(
                    setId = setId,
                    name = "Full Set",
                    languages = "",
                    edition = "ANY",
                    minCondition = "",
                    cardSubset = "",
                    sortOrder = 0,
                    isDefault = true
                )
            )
            return true
        }
        return false
    }

    suspend fun addCollection(collection: SetCollection): Long {
        val nextOrder = dao.getNextSortOrder(collection.setId)
        return dao.insertCollection(collection.toEntity().copy(sortOrder = nextOrder))
    }

    suspend fun updateCollection(collection: SetCollection) {
        dao.updateCollection(collection.toEntity())
    }

    suspend fun deleteCollection(id: Long) {
        dao.deleteCollection(id)
    }

    /**
     * Swaps the sort order of two collections, used for move up/down reordering.
     */
    suspend fun swapCollectionOrder(collectionA: SetCollection, collectionB: SetCollection) {
        dao.updateSortOrder(collectionA.id, collectionB.sortOrder)
        dao.updateSortOrder(collectionB.id, collectionA.sortOrder)
    }

    // ---- Entity ↔ Domain conversion ----

    private fun SetCollectionEntity.toDomain(): SetCollection {
        return SetCollection(
            id = id,
            setId = setId,
            name = name,
            languages = if (languages.isBlank()) {
                emptySet()
            } else {
                languages.split(",").mapNotNull { name ->
                    try { Language.valueOf(name) } catch (_: Exception) { null }
                }.toSet()
            },
            edition = try {
                ProgressEditionFilter.valueOf(edition)
            } catch (_: Exception) {
                ProgressEditionFilter.ANY
            },
            minCondition = if (minCondition.isBlank()) {
                null
            } else {
                try { Condition.valueOf(minCondition) } catch (_: Exception) { null }
            },
            cardSubset = if (cardSubset.isBlank()) {
                emptySet()
            } else {
                cardSubset.split(",").mapNotNull { name ->
                    try { CardRarityCategory.valueOf(name) } catch (_: Exception) { null }
                }.toSet()
            },
            sortOrder = sortOrder,
            isDefault = isDefault
        )
    }

    private fun SetCollection.toEntity(): SetCollectionEntity {
        return SetCollectionEntity(
            id = id,
            setId = setId,
            name = name,
            languages = languages.joinToString(",") { it.name },
            edition = edition.name,
            minCondition = minCondition?.name ?: "",
            cardSubset = cardSubset.joinToString(",") { it.name },
            sortOrder = sortOrder,
            isDefault = isDefault
        )
    }
}
