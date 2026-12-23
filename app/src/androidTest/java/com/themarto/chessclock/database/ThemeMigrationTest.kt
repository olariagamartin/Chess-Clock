package com.themarto.chessclock.database

import android.content.Context
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ThemeMigrationTest {
    @Test fun upgradePreservesClocksAndSupportsThemes() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = "migration-${System.nanoTime()}.db"
        try {
            context.openOrCreateDatabase(file, Context.MODE_PRIVATE, null).use {
                it.execSQL("""CREATE TABLE chess_clock (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, firstPlayerTime INTEGER NOT NULL,
                    secondPlayerTime INTEGER NOT NULL, gameType INTEGER NOT NULL, increment INTEGER NOT NULL)""")
                it.execSQL("INSERT INTO chess_clock VALUES (42, 120000, 60000, 2, 3000)")
                it.version = 1
            }
            val db = Room.databaseBuilder(context, ChessClockDatabase::class.java, file)
                .addMigrations(ChessClockDatabase.MIGRATION_1_2).build()
            try {
                db.openHelper.writableDatabase.query("SELECT * FROM chess_clock").use {
                    assertEquals(1, it.count)
                    assertTrue(it.moveToFirst())
                    assertEquals(listOf(42L, 120000L, 60000L, 2L, 3000L), (0..4).map(it::getLong))
                }
                runBlocking {
                    val dao = db.customThemeDao
                    assertTrue(dao.observe().first().isEmpty())
                    val row = CustomTheme(name = "Test", topColor = -1, bottomColor = -1)
                    val id = dao.insert(row)
                    assertEquals(row.copy(id = id), dao.find(id))
                    assertEquals(listOf(dao.insert(row), id), dao.observe().first().map { it.id })
                    assertEquals(1, dao.update(row.copy(id = id, name = "Changed")))
                    assertEquals("Changed", dao.find(id)?.name)
                    assertEquals(1, dao.delete(id))
                    assertEquals(0, dao.delete(id))
                    assertEquals(0, dao.update(row.copy(id = id)))
                    assertNull(dao.find(id))
                }
            } finally {
                db.close()
            }
        } finally {
            context.deleteDatabase(file)
        }
    }
}
