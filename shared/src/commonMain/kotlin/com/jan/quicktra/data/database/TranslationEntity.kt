package com.jan.quicktra.data.database

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "translations")
data class TranslationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceText: String,
    val targetLanguage: String,
    val phrase: String,
    val translation: String,
    /** Stored as JSON: words are only ever read together with their translation. */
    val words: List<WordEntity>,
    val explanation: String,
    val createdAtMillis: Long,
)

/** Renaming a property makes rows that are already saved unreadable. */
@Serializable
data class WordEntity(
    val word: String,
    val reading: String,
    val meaning: String,
    val explanation: String,
)
