package com.kotoba.app.domain.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Lightweight on-demand Japanese -> Simplified Chinese lyric line translator.
 * Uses batched HTTPS requests (12 lines/batch) with 1:1 line alignment; results are
 * persisted into the song's local file so subsequent reads are 100% offline.
 */
object LyricsTranslator {

    private val resultBlockRegex = Regex("""<ul\s+id=["']translateResult["'][^>]*>(.*?)</ul>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val liRegex = Regex("""<li[^>]*>(.*?)</li>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

    suspend fun translateSongLines(lines: List<LyricLine>): List<LyricLine>? = withContext(Dispatchers.IO) {
        if (lines.isEmpty()) return@withContext emptyList()
        val updated = lines.toMutableList()
        val pendingIndices = lines.indices.filter { lines[it].translation.isBlank() && lines[it].japanese.isNotBlank() }
        if (pendingIndices.isEmpty()) return@withContext lines

        var anySuccess = false
        for (chunk in pendingIndices.chunked(12)) {
            val batchTexts = chunk.map { lines[it].japanese }
            val translated = translateBatch(batchTexts)
            if (translated != null && translated.isNotEmpty()) {
                anySuccess = true
                chunk.forEachIndexed { offset, lineIdx ->
                    val zh = translated.getOrNull(offset)?.trim().orEmpty()
                    if (zh.isNotEmpty()) {
                        updated[lineIdx] = updated[lineIdx].copy(translation = zh)
                    }
                }
            }
        }
        if (anySuccess) updated else null
    }

    /**
     * Reconstructs clean bilingual LRC / text format so translations are persisted permanently offline.
     */
    fun serializeBilingualLyrics(lines: List<LyricLine>): String {
        val sb = StringBuilder()
        for (line in lines) {
            val tag = line.timestampMs?.let { formatLrcTag(it) }.orEmpty()
            sb.append(tag).append(line.japanese).append('\n')
            if (line.translation.isNotBlank()) {
                sb.append(tag).append(line.translation).append('\n')
            }
        }
        return sb.toString().trimEnd()
    }

    private fun translateBatch(jaLines: List<String>): List<String>? {
        val joined = jaLines.joinToString("\n")
        val body = "inputtext=${URLEncoder.encode(joined, "UTF-8")}&type=JA2ZH_CN"
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL("https://m.youdao.com/translate").openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 9000
                requestMethod = "POST"
                doOutput = true
                instanceFollowRedirects = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36"
                )
            }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode != 200) return null
            val html = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val ulMatch = resultBlockRegex.find(html)?.groupValues?.getOrNull(1) ?: return null
            val rawParts = liRegex.findAll(ulMatch)
                .map { unescapeHtml(it.groupValues[1]) }
                .flatMap { it.split("\n").asSequence() }
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toList()
            if (rawParts.isEmpty()) null else rawParts
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun unescapeHtml(raw: String): String {
        return raw
            .replace(Regex("<[^>]+>"), "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
    }

    private fun formatLrcTag(ms: Long): String {
        val min = ms / 60_000L
        val sec = (ms % 60_000L) / 1000L
        val cs = (ms % 1000L) / 10L
        return "[%02d:%02d.%02d]".format(min, sec, cs)
    }
}
