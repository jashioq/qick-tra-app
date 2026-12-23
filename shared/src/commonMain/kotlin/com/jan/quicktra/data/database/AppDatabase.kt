package com.jan.quicktra.data.database

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.ColumnTypeConverter
import androidx.room3.ColumnTypeConverters
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.serialization.json.Json

internal const val DATABASE_FILE_NAME = "app.db"

@Database(entities = [TranslationEntity::class], version = 1)
@ColumnTypeConverters(WordsConverter::class)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun translationDao(): TranslationDao
}

// Room generates the actual implementations.
@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

class WordsConverter {
    @ColumnTypeConverter
    fun toJson(words: List<WordEntity>): String = Json.encodeToString(words)

    @ColumnTypeConverter
    fun fromJson(json: String): List<WordEntity> = Json.decodeFromString(json)
}

/** Only one instance may exist per file, so create it only from the Koin `platformModule`. */
internal fun createDatabase(builder: RoomDatabase.Builder<AppDatabase>): AppDatabase =
    builder.setDriver(BundledSQLiteDriver()).build()
