package com.pokemonvintage.tracker.data.repository

import com.pokemonvintage.tracker.data.local.dao.OwnedCardDao
import com.pokemonvintage.tracker.data.local.dao.OwnedCardWithDetails
import com.pokemonvintage.tracker.data.local.entity.OwnedCardEntity
import com.pokemonvintage.tracker.domain.model.Condition
import com.pokemonvintage.tracker.domain.model.Edition
import com.pokemonvintage.tracker.domain.model.GradingCompany
import com.pokemonvintage.tracker.domain.model.Language
import com.pokemonvintage.tracker.domain.model.OwnedCard
import android.util.Log
import com.pokemonvintage.tracker.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject

class OwnedCardRepositoryImpl @Inject constructor(
    private val ownedCardDao: OwnedCardDao
) : OwnedCardRepository {

    companion object {
        val DEFAULT_LANGUAGE = Language.ENGLISH
        val DEFAULT_EDITION = Edition.UNLIMITED
        val DEFAULT_CONDITION = Condition.LIGHT_PLAYED
    }

    override fun getOwnedCardsByCardId(cardId: String): Flow<List<OwnedCard>> {
        return ownedCardDao.getOwnedCardsByCardId(cardId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun addOrUpdateOwnedCard(ownedCard: OwnedCard): Long {
        validateOwnedCard(ownedCard)

        val existingCard = ownedCardDao.findOwnedCard(
            cardId = ownedCard.cardId,
            language = ownedCard.language.name,
            edition = ownedCard.edition.name,
            condition = ownedCard.condition.name
        )

        val entity = if (existingCard != null) {
            existingCard.copy(
                count = ownedCard.count,
                isShadowless = ownedCard.isShadowless,
                isNoRarity = ownedCard.isNoRarity,
                isGraded = ownedCard.isGraded,
                gradingCompany = ownedCard.gradingCompany?.name,
                grade = ownedCard.grade,
                updatedAt = Instant.now().toEpochMilli()
            )
        } else {
            OwnedCardEntity(
                id = ownedCard.id,
                cardId = ownedCard.cardId,
                language = ownedCard.language.name,
                edition = ownedCard.edition.name,
                condition = ownedCard.condition.name,
                count = ownedCard.count,
                isShadowless = ownedCard.isShadowless,
                isNoRarity = ownedCard.isNoRarity,
                isGraded = ownedCard.isGraded,
                gradingCompany = ownedCard.gradingCompany?.name,
                grade = ownedCard.grade,
                updatedAt = Instant.now().toEpochMilli()
            )
        }

        return ownedCardDao.insertOwnedCard(entity)
    }

    override suspend fun quickAddCard(cardId: String): Long {
        ownedCardDao.quickAddCardAtomic(
            cardId = cardId,
            language = DEFAULT_LANGUAGE.name,
            edition = DEFAULT_EDITION.name,
            condition = DEFAULT_CONDITION.name,
            updatedAt = Instant.now().toEpochMilli()
        )
        // Return 0 as the atomic operation doesn't return the ID
        // The ID is not needed for the quick-add use case (double-tap to add)
        return 0L
    }

    override suspend fun bulkAddCards(cards: List<OwnedCard>): Int {
        cards.forEach { validateOwnedCard(it) }
        val now = Instant.now().toEpochMilli()
        val entities = cards.map { card ->
            OwnedCardEntity(
                id = 0, // Auto-generate ID
                cardId = card.cardId,
                language = card.language.name,
                edition = card.edition.name,
                condition = card.condition.name,
                count = card.count,
                isShadowless = card.isShadowless,
                isNoRarity = card.isNoRarity,
                isGraded = card.isGraded,
                gradingCompany = card.gradingCompany?.name,
                grade = card.grade,
                updatedAt = now
            )
        }
        // Insert with IGNORE conflict strategy - skips duplicates
        val insertedIds = ownedCardDao.insertOwnedCardsIgnoreDuplicates(entities)
        // Count how many were actually inserted (non -1 IDs)
        return insertedIds.count { it != -1L }
    }

    override suspend fun updateOwnedCard(ownedCard: OwnedCard) {
        validateOwnedCard(ownedCard)

        val entity = OwnedCardEntity(
            id = ownedCard.id,
            cardId = ownedCard.cardId,
            language = ownedCard.language.name,
            edition = ownedCard.edition.name,
            condition = ownedCard.condition.name,
            count = ownedCard.count,
            isShadowless = ownedCard.isShadowless,
            isNoRarity = ownedCard.isNoRarity,
            isGraded = ownedCard.isGraded,
            gradingCompany = ownedCard.gradingCompany?.name,
            grade = ownedCard.grade,
            updatedAt = Instant.now().toEpochMilli()
        )
        ownedCardDao.updateOwnedCard(entity)
    }

    override suspend fun bulkUpdateCards(cards: List<OwnedCard>) {
        cards.forEach { validateOwnedCard(it) }
        val now = Instant.now().toEpochMilli()
        val entities = cards.map { card ->
            OwnedCardEntity(
                id = card.id,
                cardId = card.cardId,
                language = card.language.name,
                edition = card.edition.name,
                condition = card.condition.name,
                count = card.count,
                isShadowless = card.isShadowless,
                isNoRarity = card.isNoRarity,
                isGraded = card.isGraded,
                gradingCompany = card.gradingCompany?.name,
                grade = card.grade,
                updatedAt = now
            )
        }
        ownedCardDao.updateOwnedCards(entities)
    }

    override suspend fun removeOwnedCard(id: Long) {
        ownedCardDao.deleteOwnedCard(id)
    }

    override suspend fun getOwnedCardById(id: Long): OwnedCard? {
        return ownedCardDao.getOwnedCardById(id)?.toDomain()
    }

    override suspend fun findOwnedCard(
        cardId: String,
        language: Language,
        edition: Edition,
        condition: Condition
    ): OwnedCard? {
        return ownedCardDao.findOwnedCard(
            cardId = cardId,
            language = language.name,
            edition = edition.name,
            condition = condition.name
        )?.toDomain()
    }

    override fun getReplacementCards(): Flow<List<OwnedCardWithDetails>> {
        return ownedCardDao.getReplacementCards().distinctUntilChanged()
    }

    override fun getOwnedCardsByEdition(edition: Edition): Flow<List<OwnedCardWithDetails>> {
        return ownedCardDao.getOwnedCardsByEdition(edition.name).distinctUntilChanged()
    }

    override fun getOwnedCardsByLanguage(language: Language): Flow<List<OwnedCardWithDetails>> {
        return ownedCardDao.getOwnedCardsByLanguage(language.name)
    }

    override fun getTotalUniqueOwnedCards(): Flow<Int> {
        return ownedCardDao.getTotalUniqueOwnedCards().distinctUntilChanged()
    }

    override fun getTotalOwnedCardCount(): Flow<Int?> {
        return ownedCardDao.getTotalOwnedCardCount().distinctUntilChanged()
    }

    override fun getOwnedCardCountBySet(setId: String): Flow<Int> {
        return ownedCardDao.getOwnedCardCountBySet(setId)
    }

    override suspend fun getDamagedCardsInSet(setId: String): List<DamagedCardDetail> {
        return ownedCardDao.getDamagedCardsInSet(setId).map { card ->
            DamagedCardDetail(
                cardId = card.cardId,
                name = card.cardName,
                number = card.cardNumber,
                imageUrl = card.imageUrl,
                condition = card.condition,
                language = card.language,
                edition = card.edition
            )
        }
    }

    /**
     * Validate basic data integrity before persisting.
     * Throws [IllegalArgumentException] on invalid data to prevent DB corruption.
     */
    private fun validateOwnedCard(ownedCard: OwnedCard) {
        require(ownedCard.cardId.isNotBlank()) { "cardId must not be blank" }
        require(ownedCard.count > 0) { "count must be positive, was ${ownedCard.count}" }
        if (ownedCard.isGraded) {
            requireNotNull(ownedCard.gradingCompany) { "gradingCompany required when isGraded=true" }
            requireNotNull(ownedCard.grade) { "grade required when isGraded=true" }
        }
    }

    private fun OwnedCardEntity.toDomain(): OwnedCard {
        val parsedLanguage = safeValueOf<Language>(language)
        val parsedEdition = safeValueOf<Edition>(edition)
        val parsedCondition = safeValueOf<Condition>(condition)
        val parsedGradingCompany = gradingCompany?.let { safeValueOf<GradingCompany>(it) }

        val isLegacy = parsedLanguage == null || parsedEdition == null || parsedCondition == null
        if (isLegacy) {
            if (BuildConfig.DEBUG) Log.w("OwnedCardRepo", "Legacy/invalid DB row id=$id: language=$language, edition=$edition, condition=$condition")
        }

        return OwnedCard(
            id = id,
            cardId = cardId,
            language = parsedLanguage ?: DEFAULT_LANGUAGE,
            edition = parsedEdition ?: DEFAULT_EDITION,
            condition = parsedCondition ?: DEFAULT_CONDITION,
            count = count,
            isShadowless = isShadowless,
            isNoRarity = isNoRarity,
            isGraded = isGraded,
            gradingCompany = parsedGradingCompany,
            grade = grade,
            updatedAt = Instant.ofEpochMilli(updatedAt),
            isLegacyInvalid = isLegacy
        )
    }

    private inline fun <reified T : Enum<T>> safeValueOf(name: String): T? {
        return try {
            enumValueOf<T>(name)
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
