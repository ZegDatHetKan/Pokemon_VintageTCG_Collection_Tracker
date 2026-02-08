package com.pokemonvintage.tracker.data.repository

import com.pokemonvintage.tracker.data.local.dao.SetDao
import com.pokemonvintage.tracker.data.local.dao.SetWithCompletion
import com.pokemonvintage.tracker.domain.model.PokemonSet
import com.pokemonvintage.tracker.domain.model.Region
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class SetRepositoryImpl @Inject constructor(
    private val setDao: SetDao
) : SetRepository {

    override fun getSetsByRegion(region: Region): Flow<List<PokemonSet>> {
        return setDao.getSetsByRegion(region.name).map { sets ->
            sets.map { it.toDomain() }
        }
    }

    override fun getAllSets(): Flow<List<PokemonSet>> {
        return setDao.getAllSetsWithCompletion().map { sets ->
            sets.map { it.toDomain() }
        }.distinctUntilChanged()
    }

    override fun getAllSetsFiltered(acceptableConditions: List<String>): Flow<List<PokemonSet>> {
        return setDao.getAllSetsWithCompletionFiltered(acceptableConditions).map { sets ->
            sets.map { it.toDomain() }
        }
    }

    override suspend fun getSetById(setId: String): PokemonSet? {
        return setDao.getSetById(setId)?.let { entity ->
            PokemonSet(
                setId = entity.setId,
                region = Region.valueOf(entity.region),
                name = entity.name,
                logoUrl = entity.logoUrl,
                symbolUrl = entity.symbolUrl,
                totalCards = entity.totalCards
            )
        }
    }

    override suspend fun getSetCount(): Int {
        return setDao.getSetCount()
    }

    private fun SetWithCompletion.toDomain(): PokemonSet {
        return PokemonSet(
            setId = setId,
            region = Region.valueOf(region),
            name = name,
            logoUrl = logoUrl,
            symbolUrl = symbolUrl,
            totalCards = totalCards,
            ownedCards = ownedCards,
            sortOrder = sortOrder
        )
    }
}
