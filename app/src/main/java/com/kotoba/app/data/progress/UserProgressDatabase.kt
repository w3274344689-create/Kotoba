package com.kotoba.app.data.progress

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Independent Read-Write User Progress Database.
 * Keyed by stable_id so upgrading kotoba_content_v1.db -> v2.db never wipes FSRS history.
 */
@Database(
    entities = [
        FsrsCardEntity::class,
        ReviewLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class UserProgressDatabase : RoomDatabase() {
    abstract fun progressDao(): ProgressDao

    companion object {
        private const val DB_NAME = "kotoba_user_progress.db"

        fun create(context: Context): UserProgressDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                UserProgressDatabase::class.java,
                DB_NAME
            ).build()
        }
    }
}
