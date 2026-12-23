package com.kotoba.app.domain.audio

import androidx.compose.runtime.Immutable
import java.io.File
import java.security.MessageDigest
import java.util.Locale

enum class AudioPackId(
    val packKey: String,
    val title: String,
    val estimateLabel: String,
    val jlptLevel: Int?
) {
    KANA("kana", "五十音 104 假名", "约 0.5 MB", null),
    N5("n5", "JLPT N5 核心词", "约 3.5 MB", 5),
    N4("n4", "JLPT N4 生活词", "约 3.5 MB", 4),
    N3("n3", "JLPT N3 进阶词", "约 9 MB", 3),
    N2("n2", "JLPT N2 商务词", "约 9 MB", 2),
    N1("n1", "JLPT N1 高阶词", "约 16 MB", 1)
}

@Immutable
data class OfflineStorageStats(
    val packClipCount: Int = 0,
    val packSizeBytes: Long = 0L,
    val autoCacheClipCount: Int = 0,
    val autoCacheSizeBytes: Long = 0L,
    val packManifestCounts: Map<String, Int> = emptyMap()
) {
    val totalClipCount: Int get() = packClipCount + autoCacheClipCount
    val totalSizeBytes: Long get() = packSizeBytes + autoCacheSizeBytes
}

@Immutable
data class PackDownloadProgress(
    val packKey: String,
    val label: String,
    val completed: Int,
    val total: Int,
    val failed: Int = 0,
    val isRunning: Boolean = true
) {
    val fraction: Float
        get() = if (total > 0) (completed.toFloat() / total).coerceIn(0f, 1f) else 0f
}

/**
 * Two-tier content-addressed offline Japanese audio storage:
 * - Tier 1 ([offlinePacksDir]): persistent user-downloaded packs & song caches, deduplicated by
 *   SHA-256 hash and tracked by per-pack manifest files so uninstalling a pack cleanly GC's only
 *   unreferenced clips.
 * - Tier 2 ([autoCacheDir]): casual on-demand listens with a strict LRU hard cap (default 30 MB).
 */
class OfflineAudioStorage(
    val offlinePacksDir: File,
    val autoCacheDir: File,
    private val autoCacheMaxBytes: Long = DEFAULT_AUTO_CACHE_MAX_BYTES
) {
    init {
        offlinePacksDir.mkdirs()
        autoCacheDir.mkdirs()
    }

    fun hashKey(text: String): String {
        val cleaned = text.trim()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(cleaned.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(24)
        for (i in 0 until 12) {
            sb.append(String.format(Locale.US, "%02x", digest[i]))
        }
        return sb.toString()
    }

    fun packFileForHash(hash: String): File = File(offlinePacksDir, "$hash.mp3")

    fun autoCacheFileForHash(hash: String): File = File(autoCacheDir, "$hash.mp3")

    fun autoCacheFileForText(text: String): File = autoCacheFileForHash(hashKey(text))

    fun manifestFile(packKey: String): File = File(offlinePacksDir, "manifest_${sanitizeKey(packKey)}.idx")

    /**
     * Looks up a valid local MP3 in Tier 1 (persistent offline packs) first,
     * then Tier 2 (LRU auto-cache). Returns null if network download is required.
     */
    fun findPlayableFile(text: String): File? {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return null
        val hash = hashKey(cleaned)
        val packFile = packFileForHash(hash)
        if (packFile.exists() && packFile.length() > MIN_AUDIO_BYTES) {
            return packFile
        }
        val cacheFile = autoCacheFileForHash(hash)
        if (cacheFile.exists() && cacheFile.length() > MIN_AUDIO_BYTES) {
            cacheFile.setLastModified(System.currentTimeMillis())
            return cacheFile
        }
        return null
    }

    /**
     * Ensures [hash] exists in [offlinePacksDir] by copying from [autoCacheDir] if available,
     * avoiding redundant network downloads. Returns true if already ready in Tier 1.
     */
    fun promoteFromAutoCacheIfPresent(hash: String): Boolean {
        val packFile = packFileForHash(hash)
        if (packFile.exists() && packFile.length() > MIN_AUDIO_BYTES) return true
        val cacheFile = autoCacheFileForHash(hash)
        if (cacheFile.exists() && cacheFile.length() > MIN_AUDIO_BYTES) {
            val tmp = File(offlinePacksDir, "$hash.mp3.tmp")
            return runCatching {
                cacheFile.copyTo(tmp, overwrite = true)
                if (packFile.exists()) packFile.delete()
                tmp.renameTo(packFile) && packFile.length() > MIN_AUDIO_BYTES
            }.getOrElse {
                tmp.delete()
                false
            }
        }
        return false
    }

    fun writeAudioBytesAtomically(targetFile: File, bytes: ByteArray): Boolean {
        if (bytes.size <= MIN_AUDIO_BYTES) return false
        targetFile.parentFile?.mkdirs()
        val tmp = File(targetFile.parentFile, "${targetFile.name}.tmp")
        return runCatching {
            tmp.writeBytes(bytes)
            if (targetFile.exists()) targetFile.delete()
            val renamed = tmp.renameTo(targetFile)
            renamed && targetFile.exists() && targetFile.length() > MIN_AUDIO_BYTES
        }.getOrElse {
            tmp.delete()
            false
        }
    }

    fun writePackManifest(packKey: String, hashes: Collection<String>) {
        val file = manifestFile(packKey)
        val tmp = File(offlinePacksDir, "${file.name}.tmp")
        val unique = hashes.asSequence().filter { it.isNotBlank() }.distinct().toList()
        runCatching {
            tmp.writeText(unique.joinToString("\n"), Charsets.UTF_8)
            if (file.exists()) file.delete()
            tmp.renameTo(file)
        }.onFailure {
            tmp.delete()
        }
    }

    fun readPackManifest(packKey: String): Set<String> {
        val file = manifestFile(packKey)
        if (!file.exists()) return emptySet()
        return runCatching {
            file.readLines(Charsets.UTF_8)
                .asSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
        }.getOrDefault(emptySet())
    }

    /**
     * Deletes a single offline pack manifest and garbage-collects all MP3 files in Tier 1
     * that are no longer referenced by any remaining pack or song manifest.
     */
    fun deletePackAndGc(packKey: String) {
        manifestFile(packKey).delete()
        val remainingReferenced = HashSet<String>()
        offlinePacksDir.listFiles()?.forEach { f ->
            if (f.isFile && f.name.startsWith("manifest_") && f.name.endsWith(".idx")) {
                runCatching {
                    f.readLines(Charsets.UTF_8).forEach { line ->
                        val h = line.trim()
                        if (h.isNotEmpty()) remainingReferenced.add(h)
                    }
                }
            }
        }
        offlinePacksDir.listFiles()?.forEach { f ->
            if (f.isFile && f.name.endsWith(".mp3")) {
                val hash = f.name.removeSuffix(".mp3")
                if (hash !in remainingReferenced) {
                    f.delete()
                }
            } else if (f.isFile && f.name.endsWith(".tmp")) {
                f.delete()
            }
        }
    }

    fun clearAutoCache() {
        autoCacheDir.listFiles()?.forEach { it.delete() }
    }

    fun clearAllOfflinePacks() {
        offlinePacksDir.listFiles()?.forEach { it.delete() }
    }

    /**
     * Enforces strict LRU size cap on Tier 2 auto-cache (never touches Tier 1 offline packs).
     */
    fun pruneAutoCacheIfNeeded() {
        val files = autoCacheDir.listFiles()?.filter { it.isFile && it.name.endsWith(".mp3") } ?: return
        var total = files.sumOf { it.length() }
        if (total <= autoCacheMaxBytes) return
        val targetBytes = (autoCacheMaxBytes * 8L) / 10L
        for (f in files.sortedBy { it.lastModified() }) {
            if (total <= targetBytes) break
            total -= f.length()
            f.delete()
        }
    }

    /**
     * Sweeps interrupted .tmp files, corrupted tiny clips, enforces the 20 MB Tier-2 LRU cap,
     * and garbage-collects unreferenced orphan Tier-1 clips when no download is running.
     */
    fun runStorageHousekeeping(gcOrphanPackClips: Boolean = false) {
        autoCacheDir.listFiles()?.forEach { f ->
            if (!f.isFile) return@forEach
            if (f.name.endsWith(".tmp") || (f.name.endsWith(".mp3") && f.length() <= MIN_AUDIO_BYTES)) {
                f.delete()
            }
        }
        pruneAutoCacheIfNeeded()

        if (gcOrphanPackClips) {
            val referenced = HashSet<String>()
            offlinePacksDir.listFiles()?.forEach { f ->
                if (f.isFile && f.name.startsWith("manifest_") && f.name.endsWith(".idx")) {
                    runCatching {
                        f.readLines(Charsets.UTF_8).forEach { line ->
                            val h = line.trim()
                            if (h.isNotEmpty()) referenced.add(h)
                        }
                    }
                }
            }
            offlinePacksDir.listFiles()?.forEach { f ->
                if (!f.isFile) return@forEach
                when {
                    f.name.endsWith(".tmp") -> f.delete()
                    f.name.endsWith(".mp3") -> {
                        val hash = f.name.removeSuffix(".mp3")
                        if (f.length() <= MIN_AUDIO_BYTES || hash !in referenced) {
                            f.delete()
                        }
                    }
                }
            }
        }
    }

    fun countAvailableOffline(texts: List<String>): Int {
        if (texts.isEmpty()) return 0
        val packFiles = offlinePacksDir.listFiles()?.asSequence()
            ?.filter { it.isFile && it.name.endsWith(".mp3") && it.length() > MIN_AUDIO_BYTES }
            ?.map { it.name.removeSuffix(".mp3") }
            ?.toHashSet()
            ?: emptySet()
        val cacheFiles = autoCacheDir.listFiles()?.asSequence()
            ?.filter { it.isFile && it.name.endsWith(".mp3") && it.length() > MIN_AUDIO_BYTES }
            ?.map { it.name.removeSuffix(".mp3") }
            ?.toHashSet()
            ?: emptySet()
        var hits = 0
        for (raw in texts) {
            val cleaned = raw.trim()
            if (cleaned.isEmpty()) continue
            val h = hashKey(cleaned)
            if (h in packFiles || h in cacheFiles) hits++
        }
        return hits
    }

    fun computeStorageStats(): OfflineStorageStats {
        val validPackHashes = HashSet<String>()
        var packBytes = 0L
        val manifestFiles = mutableListOf<File>()

        offlinePacksDir.listFiles()?.forEach { f ->
            if (!f.isFile) return@forEach
            when {
                f.name.endsWith(".mp3") && f.length() > MIN_AUDIO_BYTES -> {
                    validPackHashes.add(f.name.removeSuffix(".mp3"))
                    packBytes += f.length()
                }
                f.name.startsWith("manifest_") && f.name.endsWith(".idx") -> {
                    manifestFiles.add(f)
                }
            }
        }

        val manifestCounts = LinkedHashMap<String, Int>()
        for (mf in manifestFiles) {
            val key = mf.name.removePrefix("manifest_").removeSuffix(".idx")
            val validInManifest = runCatching {
                mf.readLines(Charsets.UTF_8).count { line ->
                    val h = line.trim()
                    h.isNotEmpty() && h in validPackHashes
                }
            }.getOrDefault(0)
            if (validInManifest > 0) {
                manifestCounts[key] = validInManifest
            }
        }

        var autoCount = 0
        var autoBytes = 0L
        autoCacheDir.listFiles()?.forEach { f ->
            if (f.isFile && f.name.endsWith(".mp3") && f.length() > MIN_AUDIO_BYTES) {
                autoCount++
                autoBytes += f.length()
            }
        }

        return OfflineStorageStats(
            packClipCount = validPackHashes.size,
            packSizeBytes = packBytes,
            autoCacheClipCount = autoCount,
            autoCacheSizeBytes = autoBytes,
            packManifestCounts = manifestCounts
        )
    }

    private fun sanitizeKey(packKey: String): String =
        packKey.replace(Regex("[^a-zA-Z0-9_-]"), "_")

    companion object {
        const val MIN_AUDIO_BYTES = 400L
        const val DEFAULT_AUTO_CACHE_MAX_BYTES = 20L * 1024L * 1024L

        fun formatMegabytes(bytes: Long): String {
            if (bytes <= 0L) return "0 MB"
            val mb = bytes / (1024.0 * 1024.0)
            return if (mb < 0.1) {
                "${(bytes / 1024L).coerceAtLeast(1L)} KB"
            } else {
                String.format(Locale.US, "%.1f MB", mb)
            }
        }
    }
}
