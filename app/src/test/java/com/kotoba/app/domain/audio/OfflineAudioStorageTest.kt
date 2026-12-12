package com.kotoba.app.domain.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OfflineAudioStorageTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun fakeMp3(size: Int = 1024): ByteArray = ByteArray(size) { (it % 127 + 1).toByte() }

    @Test
    fun tier1OfflinePackTakesPriorityOverTier2AutoCache() {
        val packsDir = tempFolder.newFolder("packs")
        val cacheDir = tempFolder.newFolder("cache")
        val storage = OfflineAudioStorage(packsDir, cacheDir, autoCacheMaxBytes = 4096L)

        val hash = storage.hashKey("おはよう")
        assertTrue(storage.writeAudioBytesAtomically(storage.autoCacheFileForHash(hash), fakeMp3(900)))
        assertTrue(storage.writeAudioBytesAtomically(storage.packFileForHash(hash), fakeMp3(1200)))

        val resolved = storage.findPlayableFile("  おはよう ")
        assertNotNull(resolved)
        assertEquals(packsDir, resolved?.parentFile)
        assertEquals(1200L, resolved?.length())
    }

    @Test
    fun promoteFromAutoCacheCopiesIntoTier1WithoutNetwork() {
        val packsDir = tempFolder.newFolder("packs")
        val cacheDir = tempFolder.newFolder("cache")
        val storage = OfflineAudioStorage(packsDir, cacheDir)

        val hash = storage.hashKey("ありがとう")
        assertTrue(storage.writeAudioBytesAtomically(storage.autoCacheFileForHash(hash), fakeMp3(1024)))
        assertFalse(storage.packFileForHash(hash).exists())

        assertTrue(storage.promoteFromAutoCacheIfPresent(hash))
        assertTrue(storage.packFileForHash(hash).exists())
        assertEquals(1024L, storage.packFileForHash(hash).length())
    }

    @Test
    fun deletePackAndGcPreservesSharedWordsAndRemovesOrphans() {
        val packsDir = tempFolder.newFolder("packs")
        val cacheDir = tempFolder.newFolder("cache")
        val storage = OfflineAudioStorage(packsDir, cacheDir)

        val hShared = storage.hashKey("あい")
        val hOnlyN5 = storage.hashKey("ねこ")
        val hOnlySong = storage.hashKey("うそつき")

        assertTrue(storage.writeAudioBytesAtomically(storage.packFileForHash(hShared), fakeMp3(800)))
        assertTrue(storage.writeAudioBytesAtomically(storage.packFileForHash(hOnlyN5), fakeMp3(800)))
        assertTrue(storage.writeAudioBytesAtomically(storage.packFileForHash(hOnlySong), fakeMp3(800)))

        storage.writePackManifest("n5", listOf(hShared, hOnlyN5))
        storage.writePackManifest("song_1", listOf(hShared, hOnlySong))

        // Delete N5 pack -> hOnlyN5 must be GC'd, hShared & hOnlySong must stay intact!
        storage.deletePackAndGc("n5")

        assertFalse("Orphaned N5 clip should be removed", storage.packFileForHash(hOnlyN5).exists())
        assertTrue("Shared clip referenced by song_1 must survive", storage.packFileForHash(hShared).exists())
        assertTrue("song_1 clip must survive", storage.packFileForHash(hOnlySong).exists())

        val stats = storage.computeStorageStats()
        assertEquals(2, stats.packClipCount)
        assertNull(stats.packManifestCounts["n5"])
        assertEquals(2, stats.packManifestCounts["song_1"])
    }

    @Test
    fun pruneAutoCacheEnforcesLruHardCapWithoutTouchingOfflinePacks() {
        val packsDir = tempFolder.newFolder("packs")
        val cacheDir = tempFolder.newFolder("cache")
        val storage = OfflineAudioStorage(packsDir, cacheDir, autoCacheMaxBytes = 2500L)

        // Put a persistent clip in Tier 1
        val hPack = storage.hashKey("さくら")
        assertTrue(storage.writeAudioBytesAtomically(storage.packFileForHash(hPack), fakeMp3(2000)))
        storage.writePackManifest("kana", listOf(hPack))

        // Put 3 clips (1000 bytes each = 3000 > 2500 cap) in Tier 2 with distinct timestamps
        val hOld = storage.hashKey("old_word")
        val hMid = storage.hashKey("mid_word")
        val hNew = storage.hashKey("new_word")
        val fOld = storage.autoCacheFileForHash(hOld)
        val fMid = storage.autoCacheFileForHash(hMid)
        val fNew = storage.autoCacheFileForHash(hNew)

        assertTrue(storage.writeAudioBytesAtomically(fOld, fakeMp3(1000)))
        assertTrue(storage.writeAudioBytesAtomically(fMid, fakeMp3(1000)))
        assertTrue(storage.writeAudioBytesAtomically(fNew, fakeMp3(1000)))

        fOld.setLastModified(1_000L)
        fMid.setLastModified(2_000L)
        fNew.setLastModified(3_000L)

        storage.pruneAutoCacheIfNeeded()

        assertFalse("Oldest auto-cache clip should be evicted", fOld.exists())
        assertTrue("Newest auto-cache clip should survive", fNew.exists())
        assertTrue("Tier 1 offline pack clip must never be evicted by LRU", storage.packFileForHash(hPack).exists())
    }

    @Test
    fun clearAutoCacheNeverDeletesPersistentOfflinePacks() {
        val packsDir = tempFolder.newFolder("packs")
        val cacheDir = tempFolder.newFolder("cache")
        val storage = OfflineAudioStorage(packsDir, cacheDir)

        val hPack = storage.hashKey("あ")
        val hCache = storage.hashKey("い")
        assertTrue(storage.writeAudioBytesAtomically(storage.packFileForHash(hPack), fakeMp3(900)))
        storage.writePackManifest("kana", listOf(hPack))
        assertTrue(storage.writeAudioBytesAtomically(storage.autoCacheFileForHash(hCache), fakeMp3(900)))

        storage.clearAutoCache()

        assertFalse(storage.autoCacheFileForHash(hCache).exists())
        assertTrue(storage.packFileForHash(hPack).exists())
        assertEquals(1, storage.countAvailableOffline(listOf("あ", "い")))
    }

    @Test
    fun formatMegabytesFormatsKbAndMbCleanly() {
        assertEquals("0 MB", OfflineAudioStorage.formatMegabytes(0L))
        assertEquals("48 KB", OfflineAudioStorage.formatMegabytes(48L * 1024L))
        assertEquals("3.5 MB", OfflineAudioStorage.formatMegabytes((3.5 * 1024 * 1024).toLong()))
    }
}
