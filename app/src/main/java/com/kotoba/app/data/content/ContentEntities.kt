package com.kotoba.app.data.content

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(tableName = "kana_items")
data class KanaEntity(
    @PrimaryKey
    @ColumnInfo(name = "stable_id")
    val stableId: String,
    @ColumnInfo(name = "hiragana")
    val hiragana: String,
    @ColumnInfo(name = "katakana")
    val katakana: String,
    @ColumnInfo(name = "romaji")
    val romaji: String,
    @ColumnInfo(name = "category")
    val category: String, // "SEION", "DAKUON", "YOUON"
    @ColumnInfo(name = "row_group")
    val rowGroup: String,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int,
    @ColumnInfo(name = "origin_mnemonic")
    val originMnemonic: String,
    @ColumnInfo(name = "sample_word")
    val sampleWord: String,
    @ColumnInfo(name = "stroke_guide_hiragana")
    val strokeGuideHiragana: String,
    @ColumnInfo(name = "stroke_guide_katakana")
    val strokeGuideKatakana: String
)

@Immutable
@Entity(
    tableName = "vocab_entries",
    indices = [
        Index(value = ["jlpt_level"]),
        Index(value = ["pos_code"]),
        Index(value = ["context_code"]),
        Index(value = ["enrich_status"])
    ]
)
data class VocabEntity(
    @PrimaryKey
    @ColumnInfo(name = "stable_id")
    val stableId: String,
    @ColumnInfo(name = "kanji")
    val kanji: String,
    @ColumnInfo(name = "reading")
    val reading: String,
    @ColumnInfo(name = "romaji")
    val romaji: String,
    @ColumnInfo(name = "meaning_zh")
    val meaningZh: String,
    @ColumnInfo(name = "meaning_en")
    val meaningEn: String = "",
    @ColumnInfo(name = "pos_code")
    val posCode: String, // "V5", "V1", "VS", "ADJ_I", "ADJ_NA", "NOUN", "ONO"
    @ColumnInfo(name = "pos_label")
    val posLabel: String,
    @ColumnInfo(name = "context_code")
    val contextCode: String,
    @ColumnInfo(name = "context_label")
    val contextLabel: String,
    @ColumnInfo(name = "jlpt_level")
    val jlptLevel: Int, // 5..1
    @ColumnInfo(name = "pitch_accent")
    val pitchAccent: Int? = null, // Nullable when unmatched in Kanjium
    @ColumnInfo(name = "conjugations_pipe")
    val conjugationsPipe: String,
    @ColumnInfo(name = "example_ja")
    val exampleJa: String,
    @ColumnInfo(name = "example_cloze")
    val exampleCloze: String,
    @ColumnInfo(name = "example_zh")
    val exampleZh: String,
    @ColumnInfo(name = "memory_tip")
    val memoryTip: String,
    @ColumnInfo(name = "enrich_status")
    val enrichStatus: String = "curated", // "curated" | "pending" | "enriched" | "failed"
    @ColumnInfo(name = "enrich_error")
    val enrichError: String = ""
) {
    val displayMeaning: String
        get() = meaningZh.ifBlank { meaningEn }
}

@Immutable
@Entity(tableName = "study_groups")
data class StudyGroupEntity(
    @PrimaryKey
    @ColumnInfo(name = "group_code")
    val groupCode: String,
    @ColumnInfo(name = "dimension")
    val dimension: String, // "CONTEXT" or "POS"
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "subtitle")
    val subtitle: String,
    @ColumnInfo(name = "stage_tag")
    val stageTag: String,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int
)
