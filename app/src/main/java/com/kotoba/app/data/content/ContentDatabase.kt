package com.kotoba.app.data.content

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        KanaEntity::class,
        VocabEntity::class,
        StudyGroupEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class ContentDatabase : RoomDatabase() {
    abstract fun contentDao(): ContentDao

    companion object {
        private const val DB_NAME = "kotoba_content_v4.db"

        fun create(context: Context): ContentDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                ContentDatabase::class.java,
                DB_NAME
            )
                .createFromAsset("databases/$DB_NAME")
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        }

        /**
         * Removes superseded read-only content DB copies (v1..v3 + WAL/SHM) left over from older installs.
         */
        fun deleteLegacyContentDatabases(context: Context) {
            val appCtx = context.applicationContext
            listOf("kotoba_content_v1.db", "kotoba_content_v2.db", "kotoba_content_v3.db").forEach { legacy ->
                runCatching {
                    val dbFile = appCtx.getDatabasePath(legacy)
                    if (dbFile.exists()) appCtx.deleteDatabase(legacy)
                    listOf("-wal", "-shm", "-journal").forEach { suffix ->
                        val aux = java.io.File("${dbFile.absolutePath}$suffix")
                        if (aux.exists()) aux.delete()
                    }
                }
            }
        }
    }
}
