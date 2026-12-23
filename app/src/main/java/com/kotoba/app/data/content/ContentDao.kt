package com.kotoba.app.data.content

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class KeyCount(
    @ColumnInfo(name = "k") val key: String,
    @ColumnInfo(name = "cnt") val count: Int
)

data class JlptCount(
    @ColumnInfo(name = "jlpt_level") val jlptLevel: Int,
    @ColumnInfo(name = "cnt") val count: Int
)

data class VocabIndexRow(
    @ColumnInfo(name = "stable_id") val stableId: String,
    @ColumnInfo(name = "jlpt_level") val jlptLevel: Int,
    @ColumnInfo(name = "context_code") val contextCode: String,
    @ColumnInfo(name = "pos_code") val posCode: String
)

data class VocabLexiconRow(
    @ColumnInfo(name = "stable_id") val stableId: String,
    @ColumnInfo(name = "kanji") val kanji: String,
    @ColumnInfo(name = "reading") val reading: String,
    @ColumnInfo(name = "meaning_zh") val meaningZh: String,
    @ColumnInfo(name = "meaning_en") val meaningEn: String,
    @ColumnInfo(name = "pos_code") val posCode: String,
    @ColumnInfo(name = "pos_label") val posLabel: String,
    @ColumnInfo(name = "jlpt_level") val jlptLevel: Int,
    @ColumnInfo(name = "pitch_accent") val pitchAccent: Int?
)

@Dao
interface ContentDao {
    @Query("SELECT * FROM kana_items ORDER BY sort_order ASC")
    fun observeAllKana(): Flow<List<KanaEntity>>

    @Query("SELECT * FROM kana_items ORDER BY sort_order ASC")
    suspend fun getAllKana(): List<KanaEntity>

    @Query("SELECT COUNT(*) FROM vocab_entries")
    fun observeTotalVocabCount(): Flow<Int>

    @Query("SELECT jlpt_level, COUNT(*) AS cnt FROM vocab_entries GROUP BY jlpt_level")
    fun observeJlptCounts(): Flow<List<JlptCount>>

    @Query("SELECT context_code AS k, COUNT(*) AS cnt FROM vocab_entries WHERE context_code != '' GROUP BY context_code")
    fun observeContextCounts(): Flow<List<KeyCount>>

    @Query("SELECT pos_code AS k, COUNT(*) AS cnt FROM vocab_entries GROUP BY pos_code")
    fun observePosCounts(): Flow<List<KeyCount>>

    @Query("SELECT stable_id, jlpt_level, context_code, pos_code FROM vocab_entries")
    fun observeVocabIndex(): Flow<List<VocabIndexRow>>

    @Query("SELECT stable_id, kanji, reading, meaning_zh, meaning_en, pos_code, pos_label, jlpt_level, pitch_accent FROM vocab_entries")
    suspend fun getAllVocabLexiconRows(): List<VocabLexiconRow>

    @Query("SELECT * FROM vocab_entries WHERE stable_id = :id LIMIT 1")
    suspend fun getVocabById(id: String): VocabEntity?

    @Query("SELECT * FROM vocab_entries WHERE stable_id IN (:ids)")
    suspend fun getVocabByIds(ids: List<String>): List<VocabEntity>

    @Query("SELECT * FROM vocab_entries ORDER BY jlpt_level DESC, stable_id ASC LIMIT :limit")
    suspend fun getStarterVocab(limit: Int): List<VocabEntity>

    @Query("SELECT * FROM vocab_entries WHERE context_code = :contextCode ORDER BY jlpt_level DESC, stable_id ASC")
    suspend fun getVocabByContext(contextCode: String): List<VocabEntity>

    @Query("SELECT * FROM vocab_entries WHERE pos_code = :posCode ORDER BY jlpt_level DESC, stable_id ASC")
    suspend fun getVocabByPos(posCode: String): List<VocabEntity>

    @Query("SELECT * FROM vocab_entries WHERE jlpt_level = :jlptLevel ORDER BY stable_id ASC")
    suspend fun getVocabByJlptLevel(jlptLevel: Int): List<VocabEntity>

    @Query("SELECT * FROM vocab_entries WHERE conjugations_pipe != '' ORDER BY jlpt_level DESC, stable_id ASC")
    suspend fun getConjugatableVocab(): List<VocabEntity>

    @Query("SELECT * FROM vocab_entries WHERE pos_code = :posCode ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomDistractorsByPos(posCode: String, limit: Int): List<VocabEntity>

    @Query(
        """
        SELECT * FROM vocab_entries
        WHERE kanji LIKE '%' || :query || '%'
           OR reading LIKE '%' || :query || '%'
           OR romaji LIKE '%' || :query || '%'
           OR meaning_zh LIKE '%' || :query || '%'
           OR meaning_en LIKE '%' || :query || '%'
        ORDER BY jlpt_level DESC
        LIMIT 80
        """
    )
    suspend fun searchVocab(query: String): List<VocabEntity>

    @Query("SELECT * FROM vocab_entries WHERE enrich_status = 'curated' ORDER BY stable_id ASC LIMIT 1 OFFSET :offset")
    suspend fun getCuratedWordAt(offset: Int): VocabEntity?

    @Query("SELECT COUNT(*) FROM vocab_entries WHERE jlpt_level = :level AND example_ja != ''")
    suspend fun countExampleVocabByLevel(level: Int): Int

    @Query("SELECT * FROM vocab_entries WHERE jlpt_level = :level AND example_ja != '' ORDER BY stable_id ASC LIMIT 1 OFFSET :offset")
    suspend fun getExampleVocabByLevelAt(level: Int, offset: Int): VocabEntity?

    @Query("SELECT * FROM study_groups WHERE dimension = :dimension ORDER BY sort_order ASC")
    fun observeGroupsByDimension(dimension: String): Flow<List<StudyGroupEntity>>
}
