package com.pokemonvintage.tracker.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pokemonvintage.tracker.domain.model.Region

@Entity(
    tableName = "sets",
    indices = [Index(value = ["region"])]
)
data class SetEntity(
    @PrimaryKey
    val setId: String,
    val region: String,
    val name: String,
    val logoUrl: String?,
    val symbolUrl: String?,
    val totalCards: Int,
    val sortOrder: Int = 0
)
