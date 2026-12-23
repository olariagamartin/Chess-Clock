package com.themarto.chessclock.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_themes")
data class CustomTheme(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val topColor: Int,
    val bottomColor: Int
)
