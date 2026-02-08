package com.pokemonvintage.tracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "owned_cards",
    foreignKeys = [
        ForeignKey(
            entity = CardEntity::class,
            parentColumns = ["cardId"],
            childColumns = ["cardId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["cardId"]),
        Index(value = ["cardId", "language", "edition", "condition"], unique = true),
        Index(value = ["language"]),
        Index(value = ["edition"]),
        Index(value = ["condition"])
    ]
)
data class OwnedCardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val cardId: String,
    val language: String,
    val edition: String,
    val condition: String,
    val count: Int,
    val isShadowless: Boolean = false,
    val isNoRarity: Boolean = false,
    val isGraded: Boolean = false,
    val gradingCompany: String? = null,
    val grade: Float? = null,
    val updatedAt: Long // Epoch millis
)
