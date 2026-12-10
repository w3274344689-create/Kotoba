package com.kotoba.app

import android.app.Application
import android.content.ComponentCallbacks2
import android.database.sqlite.SQLiteDatabase
import com.kotoba.app.data.content.ContentDatabase
import com.kotoba.app.data.prefs.UserPreferencesStore
import com.kotoba.app.data.progress.UserProgressDatabase
import com.kotoba.app.data.repository.KotobaRepository
import com.kotoba.app.domain.lyrics.LyricsStore

class KotobaApplication : Application() {
    val contentDatabase: ContentDatabase by lazy { ContentDatabase.create(this) }
    val progressDatabase: UserProgressDatabase by lazy { UserProgressDatabase.create(this) }
    val preferencesStore: UserPreferencesStore by lazy { UserPreferencesStore(this) }
    val lyricsStore: LyricsStore by lazy { LyricsStore(this) }
    val repository: KotobaRepository by lazy {
        KotobaRepository(
            contentDao = contentDatabase.contentDao(),
            progressDao = progressDatabase.progressDao()
        )
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Immediately return cached SQLite page buffers to Android OS when backgrounded
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            runCatching { SQLiteDatabase.releaseMemory() }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onLowMemory() {
        super.onLowMemory()
        runCatching { SQLiteDatabase.releaseMemory() }
    }
}
