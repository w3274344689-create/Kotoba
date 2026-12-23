package com.kotoba.app

import android.app.Application
import android.content.ComponentCallbacks2
import android.database.sqlite.SQLiteDatabase
import com.kotoba.app.data.content.ContentDatabase
import com.kotoba.app.data.prefs.UserPreferencesStore
import com.kotoba.app.data.progress.UserProgressDatabase
import com.kotoba.app.data.repository.KotobaRepository
import com.kotoba.app.domain.lyrics.LyricsStore
import com.kotoba.app.ui.components.GoshuinStampArtwork
import com.kotoba.app.ui.share.SharePosterRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

class KotobaApplication : Application() {
    val contentDatabase: ContentDatabase by lazy { ContentDatabase.create(this) }
    private val progressDatabaseLazy = lazy { UserProgressDatabase.create(this) }
    val progressDatabase: UserProgressDatabase by progressDatabaseLazy
    val preferencesStore: UserPreferencesStore by lazy { UserPreferencesStore(this) }
    val lyricsStore: LyricsStore by lazy { LyricsStore(this) }
    private val repositoryLazy = lazy {
        KotobaRepository(
            contentDao = contentDatabase.contentDao(),
            progressDao = progressDatabase.progressDao()
        )
    }
    val repository: KotobaRepository by repositoryLazy

    private val housekeepingStarted = AtomicBoolean(false)

    /**
     * One-shot foreground-triggered storage housekeeping (zero background services or WorkManager):
     * 1. Removes legacy kotoba_content_v1..v3.db copies from previous installs.
     * 2. Purges stale temporary share poster PNGs older than 10 minutes.
     * 3. Caps review_logs (<= 180 days & <= 5,000 rows) and truncates SQLite WAL journal.
     */
    suspend fun runStartupHousekeeping() {
        if (!housekeepingStarted.compareAndSet(false, true)) return
        withContext(Dispatchers.IO) {
            runCatching { ContentDatabase.deleteLegacyContentDatabases(this@KotobaApplication) }
            runCatching { SharePosterRenderer.pruneStaleSharedPosters(this@KotobaApplication) }
            runCatching { repository.runStorageMaintenance() }
            runCatching { progressDatabase.checkpointWalTruncate() }
        }
    }

    private fun releaseTransientCaches() {
        runCatching { GoshuinStampArtwork.clearMemoryCache() }
        runCatching { SharePosterRenderer.clearMemoryCache() }
        if (repositoryLazy.isInitialized()) {
            runCatching { repository.clearMemoryCaches() }
        }
        runCatching { SQLiteDatabase.releaseMemory() }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Immediately return bitmap caches, lexicon indexes & SQLite page buffers when backgrounded
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            releaseTransientCaches()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onLowMemory() {
        super.onLowMemory()
        releaseTransientCaches()
    }
}
