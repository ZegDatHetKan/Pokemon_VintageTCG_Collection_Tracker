package com.pokemonvintage.tracker.di

import com.pokemonvintage.tracker.data.repository.CardRepository
import com.pokemonvintage.tracker.data.repository.CardRepositoryImpl
import com.pokemonvintage.tracker.data.repository.OwnedCardRepository
import com.pokemonvintage.tracker.data.repository.OwnedCardRepositoryImpl
import com.pokemonvintage.tracker.data.repository.SetRepository
import com.pokemonvintage.tracker.data.repository.SetRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindSetRepository(impl: SetRepositoryImpl): SetRepository

    @Binds
    @Singleton
    abstract fun bindCardRepository(impl: CardRepositoryImpl): CardRepository

    @Binds
    @Singleton
    abstract fun bindOwnedCardRepository(impl: OwnedCardRepositoryImpl): OwnedCardRepository
}
