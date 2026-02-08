package com.pokemonvintage.tracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cards",
    foreignKeys = [
        ForeignKey(
            entity = SetEntity::class,
            parentColumns = ["setId"],
            childColumns = ["setId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["setId", "sortKey"]),
        Index(value = ["setId", "rarity"])
    ]
)
data class CardEntity(
    @PrimaryKey
    val cardId: String,
    val setId: String,
    val number: String,
    val name: String,
    val imageUrl: String?,
    val imageUrlHiRes: String?,
    val rarity: String?,
    val sortKey: Int,
    val promotion: String? = null, // Distribution context for promo cards
    val year: Int? = null, // Year for promo cards (used for in-view grouping)
    val description: String? = null // Extended description for promo cards
)
