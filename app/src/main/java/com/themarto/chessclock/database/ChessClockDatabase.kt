package com.themarto.chessclock.database

import android.content.Context
import androidx.room.migration.Migration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.themarto.chessclock.utils.DataUtil
import com.themarto.chessclock.utils.DataUtil.Companion.getDefaultClocks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Database(entities = [ChessClock::class, CustomTheme::class], version = 2, exportSchema = false)
abstract class ChessClockDatabase : RoomDatabase() {
    abstract val customThemeDao: CustomThemeDao
    abstract val chessClockDao: ChessClockDao

    private class ChessDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {

        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch {
                    val chessClockDao = database.chessClockDao
                    if (chessClockDao.count() == 0) {
                        prePopulateDatabase(chessClockDao)
                    }
                }
            }
        }

        private suspend fun prePopulateDatabase (chessClockDao: ChessClockDao) {
            chessClockDao.insertAll(DataUtil.getDefaultClocks())
        }
    }

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE custom_themes (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    topColor INTEGER NOT NULL,
                    bottomColor INTEGER NOT NULL
                )""")
            }
        }

        private var INSTANCE: ChessClockDatabase? = null

        fun getInstance(context: Context, coroutineScope: CoroutineScope): ChessClockDatabase {
            synchronized(this) {
                var instance = INSTANCE
                if (instance == null){
                    instance = Room.databaseBuilder(context.applicationContext,
                        ChessClockDatabase::class.java, "chess_clock_list")
                        .addMigrations(MIGRATION_1_2)
                        .addCallback(ChessDatabaseCallback(coroutineScope))
                        .build()
                    INSTANCE = instance
                }
                return instance
            }
        }
    }
}
