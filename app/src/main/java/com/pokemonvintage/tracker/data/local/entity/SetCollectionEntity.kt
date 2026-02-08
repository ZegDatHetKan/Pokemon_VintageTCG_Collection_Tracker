package com.pokemonvintage.tracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "set_collections",
    foreignKeys = [
        ForeignKey(
            entity = SetEntity::class,
            parentColumns = ["setId"],
            childColumns = ["setId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["setId", "sortOrder"])
    ]
)
data class SetCollectionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val setId: String,
    val name: String = "Full Set",
    /** Comma-separated Language enum names. Empty = ANY. */
    val languages: String = "",
    /** ProgressEditionFilter enum name. */
    val edition: String = "ANY",
    /** Condition enum name, or empty = ANY. */
    val minCondition: String = "",
    /** Comma-separated CardRarityCategory enum names. Empty = ALL. */
    val cardSubset: String = "",
    val sortOrder: Int = 0,
    val isDefault: Boolean = false
)
