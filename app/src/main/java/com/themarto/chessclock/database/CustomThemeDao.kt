package com.themarto.chessclock.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomThemeDao {
    @Query("SELECT * FROM custom_themes ORDER BY id DESC")
    fun observe(): Flow<List<CustomTheme>>

    @Insert
    suspend fun insert(theme: CustomTheme): Long

    @Query("SELECT * FROM custom_themes WHERE id = :id")
    suspend fun find(id: Long): CustomTheme?

    @Update
    suspend fun update(theme: CustomTheme): Int

    @Query("DELETE FROM custom_themes WHERE id = :id")
    suspend fun delete(id: Long): Int
}
