package com.kotoba.app.domain.goshuin

import androidx.compose.runtime.Immutable

@Immutable
data class GoshuinSeal(
    val id: String,
    val stampChars: String, // Exactly 2 chars for authentic square Hanko seal
    val title: String,
    val subtitle: String,
    val conditionHint: String,
    val current: Int,
    val target: Int,
    val unlocked: Boolean
) {
    val progressFraction: Float
        get() = if (target <= 0) 1f else (current.toFloat() / target).coerceIn(0f, 1f)
}

data class GoshuinStatsInput(
    val masteredKana: Int,
    val totalKana: Int,
    val masteredVocab: Int,
    val totalReviews: Int,
    val streakDays: Int,
    val savedSongsCount: Int,
    val bookmarkCount: Int,
    val dojoCompletedCount: Int,
    val perfectSessionCount: Int,
    val immersionCompletedCount: Int,
    val n5Mastered: Int,
    val n5Total: Int
)

/**
 * Pure JVM registry for Kotoba's 12 traditional Japanese Goshuin (和风朱印) milestone seals.
 * Unlocked seals can be stamped directly onto the 1080x1440 Ex-Libris Share Poster.
 */
object GoshuinRegistry {

    const val DEFAULT_SEAL_ID = "kotoba_origin"

    fun evaluate(stats: GoshuinStatsInput): List<GoshuinSeal> {
        val seionTarget = 46
        val kanaTarget = stats.totalKana.coerceAtLeast(104)
        val n5Target = stats.n5Total.coerceAtLeast(1)

        return listOf(
            GoshuinSeal(
                id = DEFAULT_SEAL_ID,
                stampChars = "言叶",
                title = "言叶初心",
                subtitle = "日语之旅由此启程",
                conditionHint = "默认解锁",
                current = 1,
                target = 1,
                unlocked = true
            ),
            GoshuinSeal(
                id = "first_sound",
                stampChars = "初音",
                title = "清音初通",
                subtitle = "掌握 46 个清音假名",
                conditionHint = "掌握 46 个假名",
                current = stats.masteredKana.coerceAtMost(seionTarget),
                target = seionTarget,
                unlocked = stats.masteredKana >= seionTarget
            ),
            GoshuinSeal(
                id = "kana_complete",
                stampChars = "假名",
                title = "百音圆融",
                subtitle = "通关全部 104 假名",
                conditionHint = "掌握全部 $kanaTarget 假名",
                current = stats.masteredKana.coerceAtMost(kanaTarget),
                target = kanaTarget,
                unlocked = stats.masteredKana >= kanaTarget
            ),
            GoshuinSeal(
                id = "streak_3",
                stampChars = "三日",
                title = "三日不辍",
                subtitle = "连续学习打卡 3 天",
                conditionHint = "连续打卡 3 天",
                current = stats.streakDays.coerceAtMost(3),
                target = 3,
                unlocked = stats.streakDays >= 3
            ),
            GoshuinSeal(
                id = "streak_7",
                stampChars = "七曜",
                title = "七曜成习",
                subtitle = "连续学习打卡 7 天",
                conditionHint = "连续打卡 7 天",
                current = stats.streakDays.coerceAtMost(7),
                target = 7,
                unlocked = stats.streakDays >= 7
            ),
            GoshuinSeal(
                id = "streak_30",
                stampChars = "月华",
                title = "月华常明",
                subtitle = "连续学习打卡 30 天",
                conditionHint = "连续打卡 30 天",
                current = stats.streakDays.coerceAtMost(30),
                target = 30,
                unlocked = stats.streakDays >= 30
            ),
            GoshuinSeal(
                id = "vocab_100",
                stampChars = "百花",
                title = "百词初绽",
                subtitle = "长时掌握 100 个词汇",
                conditionHint = "掌握 100 个单词",
                current = stats.masteredVocab.coerceAtMost(100),
                target = 100,
                unlocked = stats.masteredVocab >= 100
            ),
            GoshuinSeal(
                id = "vocab_500",
                stampChars = "半千",
                title = "五百词境",
                subtitle = "长时掌握 500 个词汇",
                conditionHint = "掌握 500 个单词",
                current = stats.masteredVocab.coerceAtMost(500),
                target = 500,
                unlocked = stats.masteredVocab >= 500
            ),
            GoshuinSeal(
                id = "vocab_1000",
                stampChars = "千词",
                title = "千词大成",
                subtitle = "长时掌握 1,000 个词汇",
                conditionHint = "掌握 1,000 个单词",
                current = stats.masteredVocab.coerceAtMost(1000),
                target = 1000,
                unlocked = stats.masteredVocab >= 1000
            ),
            GoshuinSeal(
                id = "dojo_master",
                stampChars = "道场",
                title = "道场修行",
                subtitle = "完成 3 轮活用/片假名道场",
                conditionHint = "完成 3 轮道场训练",
                current = stats.dojoCompletedCount.coerceAtMost(3),
                target = 3,
                unlocked = stats.dojoCompletedCount >= 3
            ),
            GoshuinSeal(
                id = "lyrics_poet",
                stampChars = "歌韵",
                title = "以歌入道",
                subtitle = "歌词本收录 3 首日语曲目",
                conditionHint = "歌词本达 3 首歌",
                current = stats.savedSongsCount.coerceAtMost(3),
                target = 3,
                unlocked = stats.savedSongsCount >= 3
            ),
            GoshuinSeal(
                id = "n5_conquer",
                stampChars = "极境",
                title = "N5 登堂",
                subtitle = "完整掌握 JLPT N5 词库",
                conditionHint = "掌握全部 N5 词条",
                current = stats.n5Mastered.coerceAtMost(n5Target),
                target = n5Target,
                unlocked = stats.n5Total > 0 && stats.n5Mastered >= stats.n5Total
            )
        )
    }

    fun resolveActiveSeal(seals: List<GoshuinSeal>, preferredId: String): GoshuinSeal {
        return seals.firstOrNull { it.id == preferredId && it.unlocked }
            ?: seals.firstOrNull { it.unlocked }
            ?: seals.first()
    }
}
