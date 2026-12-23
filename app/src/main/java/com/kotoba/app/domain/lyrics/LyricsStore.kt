package com.kotoba.app.domain.lyrics

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Lightweight local JSON persistence for user-imported Japanese songs & lyrics.
 * Zero Room migration risk, zero extra libraries, pre-seeded with 2 copyright-free demo pieces.
 */
class LyricsStore(context: Context) {

    private val file = File(context.applicationContext.filesDir, "kotoba_lyrics_songs.json")
    private val _songs = MutableStateFlow(loadOrSeed())
    val songs: StateFlow<List<SavedSong>> = _songs.asStateFlow()

    private fun loadOrSeed(): List<SavedSong> {
        if (file.exists()) {
            val loaded = runCatching {
                val arr = JSONArray(file.readText(Charsets.UTF_8))
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val id = o.optString("id")
                        val title = o.optString("title")
                        val rawLyrics = o.optString("rawLyrics")
                        if (id.isNotBlank() && title.isNotBlank() && rawLyrics.isNotBlank()) {
                            add(
                                SavedSong(
                                    id = id,
                                    title = title,
                                    artist = o.optString("artist", ""),
                                    rawLyrics = rawLyrics,
                                    audioUri = o.optString("audioUri", "").ifBlank { null },
                                    createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                                )
                            )
                        }
                    }
                }
            }.getOrNull()
            if (loaded != null) return loaded
        }
        val seeds = defaultSeedSongs()
        persist(seeds)
        return seeds
    }

    fun addOrUpdateSong(
        title: String,
        artist: String,
        rawLyrics: String,
        audioUri: String? = null,
        existingId: String? = null
    ): SavedSong {
        val current = _songs.value.toMutableList()
        val song = SavedSong(
            id = existingId ?: UUID.randomUUID().toString(),
            title = title.trim().ifBlank { "未命名日文歌" },
            artist = artist.trim(),
            rawLyrics = rawLyrics.trim(),
            audioUri = audioUri,
            createdAtMs = System.currentTimeMillis()
        )
        val idx = current.indexOfFirst { it.id == song.id }
        if (idx >= 0) {
            current[idx] = song
        } else {
            current.add(0, song)
        }
        persist(current)
        _songs.value = current
        return song
    }

    fun updateAudioUri(songId: String, audioUri: String?) {
        val updated = _songs.value.map {
            if (it.id == songId) it.copy(audioUri = audioUri) else it
        }
        persist(updated)
        _songs.value = updated
    }

    fun updateRawLyrics(songId: String, newRawLyrics: String) {
        val updated = _songs.value.map {
            if (it.id == songId) it.copy(rawLyrics = newRawLyrics) else it
        }
        persist(updated)
        _songs.value = updated
    }

    fun deleteSong(songId: String) {
        val updated = _songs.value.filterNot { it.id == songId }
        persist(updated)
        _songs.value = updated
    }

    private fun persist(list: List<SavedSong>) {
        runCatching {
            val arr = JSONArray()
            list.forEach { s ->
                arr.put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("title", s.title)
                        put("artist", s.artist)
                        put("rawLyrics", s.rawLyrics)
                        put("audioUri", s.audioUri ?: "")
                        put("createdAtMs", s.createdAtMs)
                    }
                )
            }
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(arr.toString(2), Charsets.UTF_8)
            if (file.exists()) file.delete()
            if (!tmp.renameTo(file)) {
                file.writeText(arr.toString(2), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    private fun defaultSeedSongs(): List<SavedSong> = listOf(
        SavedSong(
            id = "demo_yokaze",
            title = "夜風と電車のうた（示例歌词）",
            artist = "言叶 · 原创和风练习曲",
            rawLyrics = """
                [00:00.00]青い空の下を歩いて帰る
                [00:00.00]在蓝天之下步行归家
                [00:06.00]駅のホームで静かな夜風を待つ
                [00:06.00]在车站站台静候清凉夜风
                [00:12.50]忘れないよ あの夏の約束を
                [00:12.50]不会忘记啊 那个夏天的约定
                [00:19.00]遠くの街の明かりが美しく光る
                [00:19.00]远处城市的灯火美丽地闪耀
                [00:25.50]また明日 会えるといいねと笑った
                [00:25.50]笑着说 明天还能再见就好了呢
                [00:32.00]心の中に優しい思い出が残る
                [00:32.00]心中留存着温柔的回忆
            """.trimIndent(),
            audioUri = null,
            createdAtMs = 1_730_000_002_000L
        ),
        SavedSong(
            id = "demo_sakura",
            title = "さくら さくら（日本传统古谣）",
            artist = "日本民谣 · 公版",
            rawLyrics = """
                さくら さくら
                樱花呀 樱花呀
                野山も里も 見渡す限り
                漫山遍野 极目所望之处
                かすみか雲か 朝日に匂う
                是春霞还是白云 在朝阳下芬芳绽放
                さくら さくら 花ざかり
                樱花呀 樱花呀 百花盛开
                いざや いざや 見にゆかん
                走吧 走吧 一起去赏花吧
            """.trimIndent(),
            audioUri = null,
            createdAtMs = 1_730_000_001_000L
        )
    )
}
