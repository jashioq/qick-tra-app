package com.jan.quicktra.data.database

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TranslationDao {
    @Query("SELECT * FROM translations ORDER BY id DESC")
    fun observeAll(): Flow<List<TranslationEntity>>

    /** Null if there is none with this [id]. */
    @Query("SELECT * FROM translations WHERE id = :id")
    fun observe(id: Long): Flow<TranslationEntity?>

    /** Returns the id of the new row. */
    @Insert
    suspend fun insert(translation: TranslationEntity): Long

    @Query("DELETE FROM translations WHERE id = :id")
    suspend fun delete(id: Long)
}
