package com.pokemonvintage.tracker.data.repository

import com.pokemonvintage.tracker.domain.model.PokemonSet
import com.pokemonvintage.tracker.domain.model.Region
import kotlinx.coroutines.flow.Flow

interface SetRepository {
    fun getSetsByRegion(region: Region): Flow<List<PokemonSet>>
    fun getAllSets(): Flow<List<PokemonSet>>
    fun getAllSetsFiltered(acceptableConditions: List<String>): Flow<List<PokemonSet>>
    suspend fun getSetById(setId: String): PokemonSet?
    suspend fun getSetCount(): Int
}
