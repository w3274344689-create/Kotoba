package com.kotoba.app.data.prefs

import android.content.Context
import androidx.compose.runtime.Immutable
import com.kotoba.app.ui.theme.KotobaThemeSeed
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class StudyGoal(val label: String, val shortLabel: String, val jlptLevel: Int?) {
    KANA_AND_N5("五十音 + N5 启蒙", "五十音 · N5", null),
    N5("直奔 JLPT N5", "N5", 5),
    N4("直奔 JLPT N4", "N4", 4),
    N3("直奔 JLPT N3", "N3", 3),
    N2("直奔 JLPT N2", "N2", 2),
    N1("直奔 JLPT N1", "N1", 1)
}

enum class DarkModeOption(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色")
}

enum class MemoryPace(
    val label: String,
    val subtitle: String,
    val recommendedRetention: Double,
    val recommendedDailyLimit: Int,
    val maxInFlightSeion: Int,
    val maxNewKanaPerRound: Int,
    val maxNewVocabPerRound: Int
) {
    GENTLE(
        label = "慢火护脑",
        subtitle = "每次少学精练 · 94% 留存 · 易忘救星",
        recommendedRetention = 0.94,
        recommendedDailyLimit = 8,
        maxInFlightSeion = 5,
        maxNewKanaPerRound = 3,
        maxNewVocabPerRound = 4
    ),
    STANDARD(
        label = "均衡推进",
        subtitle = "节奏适中 · 90% 留存 · 稳步进阶",
        recommendedRetention = 0.90,
        recommendedDailyLimit = 12,
        maxInFlightSeion = 8,
        maxNewKanaPerRound = 5,
        maxNewVocabPerRound = 6
    )
}

enum class DailyScopePreset(
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val isKanaScope: Boolean = false,
    val useKatakana: Boolean = false,
    val kanaCategory: String? = null,
    val jlptLevel: Int? = null
) {
    AUTO("智能自动推进（推荐）", "智能推进", "按 104 平假名 → N5 自动排期 + 到期复习"),
    HIRA_SEION("平假名 · 50音清音", "平假名清音", "专攻 46 清音（可细分勾选具体行）", isKanaScope = true, kanaCategory = "SEION"),
    HIRA_DAKUON("平假名 · 浊/半浊音", "平假名浊音", "专攻 25 浊音与半浊音", isKanaScope = true, kanaCategory = "DAKUON"),
    HIRA_YOUON("平假名 · 拗音", "平假名拗音", "专攻 33 拗音拼读", isKanaScope = true, kanaCategory = "YOUON"),
    HIRA_ALL("平假名 · 全部 104 字", "全部平假名", "清音 + 浊音 + 拗音综合回炉", isKanaScope = true, kanaCategory = null),
    KATA_SEION("片假名 · 50音清音", "片假名清音", "专攻 46 片假名清音（可细分勾选行）", isKanaScope = true, useKatakana = true, kanaCategory = "SEION"),
    KATA_ALL("片假名 · 全部 104 字", "全部片假名", "全量片假名综合听读默写", isKanaScope = true, useKatakana = true, kanaCategory = null),
    DUE_ONLY("仅清到期复习", "仅清到期", "今天暂不加新字新词，专心把到期复习清完"),
    WEAK_ONLY("薄弱错题回炉", "错题回炉", "专攻易忘假名与高频错词，集中扫盲"),
    VOCAB_N5("JLPT N5 核心词", "N5 核心词", "专注练习 N5 生存核心词汇", jlptLevel = 5),
    VOCAB_N4("JLPT N4 词汇", "N4 词汇", "专注练习 N4 生活场景词汇", jlptLevel = 4),
    VOCAB_N3("JLPT N3 词汇", "N3 词汇", "专注练习 N3 跃升核心词汇", jlptLevel = 3),
    VOCAB_N2("JLPT N2 词汇", "N2 词汇", "专注练习 N2 商务进阶词汇", jlptLevel = 2),
    VOCAB_N1("JLPT N1 词汇", "N1 词汇", "专注练习 N1 高阶精进词汇", jlptLevel = 1)
}

@Immutable
data class DailyStudyScope(
    val preset: DailyScopePreset = DailyScopePreset.AUTO,
    val selectedRowGroups: Set<String> = emptySet(),
    val reviewOnlyNoNew: Boolean = false
) {
    val isCustom: Boolean
        get() = preset != DailyScopePreset.AUTO || selectedRowGroups.isNotEmpty() || reviewOnlyNoNew

    fun displayShortLabel(): String {
        val base = when {
            preset == DailyScopePreset.AUTO && reviewOnlyNoNew -> "智能 · 仅巩固不加新"
            preset == DailyScopePreset.AUTO -> "智能推进"
            selectedRowGroups.isNotEmpty() -> {
                val ordered = selectedRowGroups.toList()
                val rowsText = if (ordered.size <= 3) {
                    ordered.joinToString("/")
                } else {
                    "${ordered.take(2).joinToString("/")} 等${ordered.size}行"
                }
                "${preset.shortLabel} · $rowsText"
            }
            else -> preset.shortLabel
        }
        return if (
            reviewOnlyNoNew &&
            preset != DailyScopePreset.AUTO &&
            preset != DailyScopePreset.DUE_ONLY &&
            preset != DailyScopePreset.WEAK_ONLY
        ) {
            "$base（只巩固）"
        } else {
            base
        }
    }
}

@Immutable
data class UserSettings(
    val themeSeed: KotobaThemeSeed = KotobaThemeSeed.DYNAMIC,
    val targetRetention: Double = 0.90,
    val dailyNewLimit: Int = 12,
    val studyGoal: StudyGoal = StudyGoal.KANA_AND_N5,
    val darkMode: DarkModeOption = DarkModeOption.SYSTEM,
    val autoSpeak: Boolean = true,
    val slowSpeechDefault: Boolean = false,
    val preferOnlineAudio: Boolean = false,
    val selectedSealId: String = "kotoba_origin",
    val memoryPace: MemoryPace = MemoryPace.STANDARD,
    val dailyScope: DailyStudyScope = DailyStudyScope()
)

@Immutable
data class MilestoneCounters(
    val dojoCompletedCount: Int = 0,
    val perfectSessionCount: Int = 0,
    val immersionCompletedCount: Int = 0
)

class UserPreferencesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("kotoba_prefs", Context.MODE_PRIVATE)
    private val notesPrefs = context.applicationContext.getSharedPreferences("kotoba_memory_notes", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    private val _bookmarks = MutableStateFlow(loadBookmarks())
    val bookmarks: StateFlow<Set<String>> = _bookmarks.asStateFlow()

    private val _milestones = MutableStateFlow(loadMilestones())
    val milestones: StateFlow<MilestoneCounters> = _milestones.asStateFlow()

    private val _memoryNotes = MutableStateFlow(loadMemoryNotes())
    val memoryNotes: StateFlow<Map<String, String>> = _memoryNotes.asStateFlow()

    private val _seenRuleCards = MutableStateFlow(loadSeenRuleCards())
    val seenRuleCards: StateFlow<Set<String>> = _seenRuleCards.asStateFlow()

    private fun loadSettings(): UserSettings {
        val seedName = prefs.getString(KEY_SEED, KotobaThemeSeed.DYNAMIC.name)
        val seed = KotobaThemeSeed.entries.firstOrNull { it.name == seedName } ?: KotobaThemeSeed.DYNAMIC
        val retention = prefs.getFloat(KEY_RETENTION, 0.90f).toDouble().coerceIn(0.80, 0.96)
        val dailyNew = prefs.getInt(KEY_DAILY_NEW, 12).coerceIn(5, 40)
        val goalName = prefs.getString(KEY_STUDY_GOAL, StudyGoal.KANA_AND_N5.name)
        val goal = StudyGoal.entries.firstOrNull { it.name == goalName } ?: StudyGoal.KANA_AND_N5
        val darkName = prefs.getString(KEY_DARK_MODE, DarkModeOption.SYSTEM.name)
        val dark = DarkModeOption.entries.firstOrNull { it.name == darkName } ?: DarkModeOption.SYSTEM
        val autoSpeak = prefs.getBoolean(KEY_AUTO_SPEAK, true)
        val slowSpeech = prefs.getBoolean(KEY_SLOW_SPEECH, false)
        val preferOnline = prefs.getBoolean(KEY_PREFER_ONLINE_AUDIO, false)
        val selectedSealId = prefs.getString(KEY_SELECTED_SEAL, "kotoba_origin") ?: "kotoba_origin"
        val paceName = prefs.getString(KEY_MEMORY_PACE, MemoryPace.STANDARD.name)
        val pace = MemoryPace.entries.firstOrNull { it.name == paceName } ?: MemoryPace.STANDARD
        val scopePresetName = prefs.getString(KEY_SCOPE_PRESET, DailyScopePreset.AUTO.name)
        val scopePreset = DailyScopePreset.entries.firstOrNull { it.name == scopePresetName } ?: DailyScopePreset.AUTO
        val scopeRows = prefs.getStringSet(KEY_SCOPE_ROWS, emptySet())?.toSet() ?: emptySet()
        val scopeReviewOnly = prefs.getBoolean(KEY_SCOPE_REVIEW_ONLY, false)
        return UserSettings(
            themeSeed = seed,
            targetRetention = retention,
            dailyNewLimit = dailyNew,
            studyGoal = goal,
            darkMode = dark,
            autoSpeak = autoSpeak,
            slowSpeechDefault = slowSpeech,
            preferOnlineAudio = preferOnline,
            selectedSealId = selectedSealId,
            memoryPace = pace,
            dailyScope = DailyStudyScope(
                preset = scopePreset,
                selectedRowGroups = scopeRows,
                reviewOnlyNoNew = scopeReviewOnly
            )
        )
    }

    private fun loadMemoryNotes(): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for ((k, v) in notesPrefs.all) {
            val text = (v as? String)?.trim()
            if (!text.isNullOrEmpty()) out[k] = text
        }
        return out
    }

    private fun loadSeenRuleCards(): Set<String> {
        return prefs.getStringSet(KEY_SEEN_RULE_CARDS, emptySet())?.toSet() ?: emptySet()
    }

    private fun loadMilestones(): MilestoneCounters {
        return MilestoneCounters(
            dojoCompletedCount = prefs.getInt(KEY_DOJO_COMPLETED, 0).coerceAtLeast(0),
            perfectSessionCount = prefs.getInt(KEY_PERFECT_SESSIONS, 0).coerceAtLeast(0),
            immersionCompletedCount = prefs.getInt(KEY_IMMERSION_COMPLETED, 0).coerceAtLeast(0)
        )
    }

    private fun loadBookmarks(): Set<String> {
        return prefs.getStringSet(KEY_BOOKMARKS, emptySet())?.toSet() ?: emptySet()
    }

    fun updateThemeSeed(seed: KotobaThemeSeed) {
        prefs.edit().putString(KEY_SEED, seed.name).apply()
        _settings.value = _settings.value.copy(themeSeed = seed)
    }

    fun updateTargetRetention(retention: Double) {
        val clamped = retention.coerceIn(0.80, 0.96)
        prefs.edit().putFloat(KEY_RETENTION, clamped.toFloat()).apply()
        _settings.value = _settings.value.copy(targetRetention = clamped)
    }

    fun updateDailyNewLimit(limit: Int) {
        val clamped = limit.coerceIn(5, 40)
        prefs.edit().putInt(KEY_DAILY_NEW, clamped).apply()
        _settings.value = _settings.value.copy(dailyNewLimit = clamped)
    }

    fun updateStudyGoal(goal: StudyGoal) {
        // Switching top-level study goal resets any temporary custom daily scope back to default AUTO
        val defaultScope = DailyStudyScope()
        prefs.edit()
            .putString(KEY_STUDY_GOAL, goal.name)
            .putString(KEY_SCOPE_PRESET, defaultScope.preset.name)
            .putStringSet(KEY_SCOPE_ROWS, mutableSetOf())
            .putBoolean(KEY_SCOPE_REVIEW_ONLY, false)
            .apply()
        _settings.value = _settings.value.copy(studyGoal = goal, dailyScope = defaultScope)
    }

    fun updateDarkMode(option: DarkModeOption) {
        prefs.edit().putString(KEY_DARK_MODE, option.name).apply()
        _settings.value = _settings.value.copy(darkMode = option)
    }

    fun updateAutoSpeak(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SPEAK, enabled).apply()
        _settings.value = _settings.value.copy(autoSpeak = enabled)
    }

    fun updateSlowSpeechDefault(slow: Boolean) {
        prefs.edit().putBoolean(KEY_SLOW_SPEECH, slow).apply()
        _settings.value = _settings.value.copy(slowSpeechDefault = slow)
    }

    fun updatePreferOnlineAudio(preferOnline: Boolean) {
        prefs.edit().putBoolean(KEY_PREFER_ONLINE_AUDIO, preferOnline).apply()
        _settings.value = _settings.value.copy(preferOnlineAudio = preferOnline)
    }

    fun updateSelectedSealId(sealId: String) {
        prefs.edit().putString(KEY_SELECTED_SEAL, sealId).apply()
        _settings.value = _settings.value.copy(selectedSealId = sealId)
    }

    fun updateMemoryPace(pace: MemoryPace, applyRecommendedParams: Boolean = true) {
        val nextRetention = if (applyRecommendedParams) pace.recommendedRetention else _settings.value.targetRetention
        val nextDaily = if (applyRecommendedParams) pace.recommendedDailyLimit else _settings.value.dailyNewLimit
        prefs.edit()
            .putString(KEY_MEMORY_PACE, pace.name)
            .putFloat(KEY_RETENTION, nextRetention.toFloat())
            .putInt(KEY_DAILY_NEW, nextDaily)
            .apply()
        _settings.value = _settings.value.copy(
            memoryPace = pace,
            targetRetention = nextRetention,
            dailyNewLimit = nextDaily
        )
    }

    fun updateDailyScope(scope: DailyStudyScope) {
        val cleanRows = if (scope.preset.isKanaScope) scope.selectedRowGroups else emptySet()
        val normalized = scope.copy(selectedRowGroups = cleanRows)
        prefs.edit()
            .putString(KEY_SCOPE_PRESET, normalized.preset.name)
            .putStringSet(KEY_SCOPE_ROWS, normalized.selectedRowGroups.toMutableSet())
            .putBoolean(KEY_SCOPE_REVIEW_ONLY, normalized.reviewOnlyNoNew)
            .apply()
        _settings.value = _settings.value.copy(dailyScope = normalized)
    }

    fun saveMemoryNote(cardId: String, rawNote: String) {
        val trimmed = rawNote.trim()
        val next = _memoryNotes.value.toMutableMap()
        if (trimmed.isEmpty()) {
            notesPrefs.edit().remove(cardId).apply()
            next.remove(cardId)
        } else {
            notesPrefs.edit().putString(cardId, trimmed).apply()
            next[cardId] = trimmed
        }
        _memoryNotes.value = next
    }

    fun replaceMemoryNotes(notes: Map<String, String>) {
        val editor = notesPrefs.edit().clear()
        val clean = LinkedHashMap<String, String>()
        for ((k, v) in notes) {
            val trimmed = v.trim()
            if (k.isNotBlank() && trimmed.isNotEmpty()) {
                editor.putString(k, trimmed)
                clean[k] = trimmed
            }
        }
        editor.apply()
        _memoryNotes.value = clean
    }

    fun markRuleCardSeen(ruleId: String) {
        if (ruleId.isBlank() || ruleId in _seenRuleCards.value) return
        val next = _seenRuleCards.value + ruleId
        prefs.edit().putStringSet(KEY_SEEN_RULE_CARDS, next.toMutableSet()).apply()
        _seenRuleCards.value = next
    }

    fun incrementDojoCompleted() {
        val next = _milestones.value.dojoCompletedCount + 1
        prefs.edit().putInt(KEY_DOJO_COMPLETED, next).apply()
        _milestones.value = _milestones.value.copy(dojoCompletedCount = next)
    }

    fun incrementPerfectSession() {
        val next = _milestones.value.perfectSessionCount + 1
        prefs.edit().putInt(KEY_PERFECT_SESSIONS, next).apply()
        _milestones.value = _milestones.value.copy(perfectSessionCount = next)
    }

    fun incrementImmersionCompleted() {
        val next = _milestones.value.immersionCompletedCount + 1
        prefs.edit().putInt(KEY_IMMERSION_COMPLETED, next).apply()
        _milestones.value = _milestones.value.copy(immersionCompletedCount = next)
    }

    fun toggleBookmark(stableId: String): Boolean {
        val current = _bookmarks.value
        val next = if (stableId in current) current - stableId else current + stableId
        prefs.edit().putStringSet(KEY_BOOKMARKS, next.toMutableSet()).apply()
        _bookmarks.value = next
        return stableId in next
    }

    fun addBookmarks(ids: Collection<String>) {
        if (ids.isEmpty()) return
        val next = _bookmarks.value + ids
        prefs.edit().putStringSet(KEY_BOOKMARKS, next.toMutableSet()).apply()
        _bookmarks.value = next
    }

    fun replaceBookmarks(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_BOOKMARKS, ids.toMutableSet()).apply()
        _bookmarks.value = ids.toSet()
    }

    fun applyImportedSettings(imported: UserSettings) {
        prefs.edit()
            .putString(KEY_SEED, imported.themeSeed.name)
            .putFloat(KEY_RETENTION, imported.targetRetention.toFloat())
            .putInt(KEY_DAILY_NEW, imported.dailyNewLimit)
            .putString(KEY_STUDY_GOAL, imported.studyGoal.name)
            .putString(KEY_DARK_MODE, imported.darkMode.name)
            .putBoolean(KEY_AUTO_SPEAK, imported.autoSpeak)
            .putBoolean(KEY_SLOW_SPEECH, imported.slowSpeechDefault)
            .putBoolean(KEY_PREFER_ONLINE_AUDIO, imported.preferOnlineAudio)
            .putString(KEY_SELECTED_SEAL, imported.selectedSealId)
            .putString(KEY_MEMORY_PACE, imported.memoryPace.name)
            .apply()
        _settings.value = imported
    }

    companion object {
        private const val KEY_SEED = "theme_seed"
        private const val KEY_RETENTION = "target_retention"
        private const val KEY_DAILY_NEW = "daily_new_limit"
        private const val KEY_STUDY_GOAL = "study_goal"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_AUTO_SPEAK = "auto_speak"
        private const val KEY_SLOW_SPEECH = "slow_speech_default"
        private const val KEY_PREFER_ONLINE_AUDIO = "prefer_online_audio"
        private const val KEY_BOOKMARKS = "bookmarked_ids"
        private const val KEY_SELECTED_SEAL = "selected_seal_id"
        private const val KEY_MEMORY_PACE = "memory_pace"
        private const val KEY_SCOPE_PRESET = "daily_scope_preset"
        private const val KEY_SCOPE_ROWS = "daily_scope_rows"
        private const val KEY_SCOPE_REVIEW_ONLY = "daily_scope_review_only"
        private const val KEY_SEEN_RULE_CARDS = "seen_rule_cards"
        private const val KEY_DOJO_COMPLETED = "dojo_completed_count"
        private const val KEY_PERFECT_SESSIONS = "perfect_session_count"
        private const val KEY_IMMERSION_COMPLETED = "immersion_completed_count"
    }
}
