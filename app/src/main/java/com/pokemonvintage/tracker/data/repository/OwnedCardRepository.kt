package com.pokemonvintage.tracker.data.repository

import com.pokemonvintage.tracker.data.local.dao.OwnedCardWithDetails
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Edition
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.domain.model.OwnedCard
import kotlinx.coroutines.flow.Flow

interface OwnedCardRepository {
    fun getOwnedCardsByCardId(cardId: String): Flow<List<OwnedCard>>
    suspend fun addOrUpdateOwnedCard(ownedCard: OwnedCard): Long
    suspend fun updateOwnedCard(ownedCard: OwnedCard)
    suspend fun quickAddCard(cardId: String): Long
    suspend fun bulkAddCards(cards: List<OwnedCard>): Int
    suspend fun bulkUpdateCards(cards: List<OwnedCard>)
    suspend fun removeOwnedCard(id: Long)
    suspend fun getOwnedCardById(id: Long): OwnedCard?
    suspend fun findOwnedCard(
        cardId: String,
        language: Language,
        edition: Edition,
        condition: Condition
    ): OwnedCard?
    fun getReplacementCards(): Flow<List<OwnedCardWithDetails>>
    fun getOwnedCardsByEdition(edition: Edition): Flow<List<OwnedCardWithDetails>>
    fun getOwnedCardsByLanguage(language: Language): Flow<List<OwnedCardWithDetails>>
    fun getTotalUniqueOwnedCards(): Flow<Int>
    fun getTotalOwnedCardCount(): Flow<Int?>
    fun getOwnedCardCountBySet(setId: String): Flow<Int>
    suspend fun getDamagedCardsInSet(setId: String): List<DamagedCardDetail>
}

/**
 * Detail for a damaged card entry.
 */
data class DamagedCardDetail(
    val cardId: String,
    val name: String,
    val number: String,
    val imageUrl: String?,
    val condition: String,
    val language: String,
    val edition: String
)
