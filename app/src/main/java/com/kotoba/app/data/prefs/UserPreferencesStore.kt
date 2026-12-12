package com.kotoba.app.data.prefs

import android.content.Context
import androidx.compose.runtime.Immutable
import com.kotoba.app.ui.theme.KotobaThemeSeed
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class StudyGoal(val label: String, val shortLabel: String, val jlptLevel: Int?) {
    KANA_AND_N5("五十音 + N5 启蒙", "50音起", null),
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

@Immutable
data class UserSettings(
    val themeSeed: KotobaThemeSeed = KotobaThemeSeed.WASHI_BAMBOO,
    val targetRetention: Double = 0.90,
    val dailyNewLimit: Int = 12,
    val studyGoal: StudyGoal = StudyGoal.KANA_AND_N5,
    val darkMode: DarkModeOption = DarkModeOption.SYSTEM,
    val autoSpeak: Boolean = true,
    val slowSpeechDefault: Boolean = false,
    val preferOnlineAudio: Boolean = false
)

class UserPreferencesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("kotoba_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    private val _bookmarks = MutableStateFlow(loadBookmarks())
    val bookmarks: StateFlow<Set<String>> = _bookmarks.asStateFlow()

    private fun loadSettings(): UserSettings {
        val seedName = prefs.getString(KEY_SEED, KotobaThemeSeed.WASHI_BAMBOO.name)
        val seed = KotobaThemeSeed.entries.firstOrNull { it.name == seedName } ?: KotobaThemeSeed.WASHI_BAMBOO
        val retention = prefs.getFloat(KEY_RETENTION, 0.90f).toDouble().coerceIn(0.80, 0.96)
        val dailyNew = prefs.getInt(KEY_DAILY_NEW, 12).coerceIn(5, 40)
        val goalName = prefs.getString(KEY_STUDY_GOAL, StudyGoal.KANA_AND_N5.name)
        val goal = StudyGoal.entries.firstOrNull { it.name == goalName } ?: StudyGoal.KANA_AND_N5
        val darkName = prefs.getString(KEY_DARK_MODE, DarkModeOption.SYSTEM.name)
        val dark = DarkModeOption.entries.firstOrNull { it.name == darkName } ?: DarkModeOption.SYSTEM
        val autoSpeak = prefs.getBoolean(KEY_AUTO_SPEAK, true)
        val slowSpeech = prefs.getBoolean(KEY_SLOW_SPEECH, false)
        val preferOnline = prefs.getBoolean(KEY_PREFER_ONLINE_AUDIO, false)
        return UserSettings(
            themeSeed = seed,
            targetRetention = retention,
            dailyNewLimit = dailyNew,
            studyGoal = goal,
            darkMode = dark,
            autoSpeak = autoSpeak,
            slowSpeechDefault = slowSpeech,
            preferOnlineAudio = preferOnline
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
        prefs.edit().putString(KEY_STUDY_GOAL, goal.name).apply()
        _settings.value = _settings.value.copy(studyGoal = goal)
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
    }
}
