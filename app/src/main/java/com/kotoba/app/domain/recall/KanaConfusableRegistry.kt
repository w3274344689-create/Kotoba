package com.kotoba.app.domain.recall

import com.kotoba.app.data.content.KanaEntity
import kotlin.random.Random

/**
 * Shared registry of visually & phonetically confusable Hiragana and Katakana clusters,
 * paired with one-line comparison mnemonics for Chinese native learners.
 * Used by both [ActiveRecallEngine] and [com.kotoba.app.domain.dojo.DojoEngine].
 */
object KanaConfusableRegistry {

    data class ConfusableCluster(
        val members: Set<String>,
        val diffHint: String
    )

    val hiraganaVisualClusters: List<ConfusableCluster> = listOf(
        ConfusableCluster(
            setOf("ぬ", "め", "ね", "の"),
            "ぬ 结尾打圈（源自奴）｜め 不打圈（源自女）｜ね 左侧先一竖再绕圈｜の 一笔圆弧"
        ),
        ConfusableCluster(
            setOf("わ", "れ", "ね"),
            "わ 末笔圆弧内收（和）｜れ 末笔向右外撇（礼）｜ね 末笔内卷打小圈"
        ),
        ConfusableCluster(
            setOf("さ", "き", "ち", "も"),
            "さ 一横右弯｜き 两横右弯｜ち 一横左绕像数字 5｜も 竖钩穿两横"
        ),
        ConfusableCluster(
            setOf("あ", "お", "す", "む"),
            "あ 无右上点（安）｜お 有右上点先竖后绕（於）｜む 竖底上挑带右上点"
        ),
        ConfusableCluster(
            setOf("る", "ろ", "そ", "う", "ら"),
            "る 留尾巴打圈（留）｜ろ 尾巴光秃秃（吕）｜ら 顶一点下绕腹｜う 无竖颈"
        ),
        ConfusableCluster(
            setOf("は", "ほ", "ま", "よ"),
            "は 左竖+一横打圈｜ほ 左竖+两横不出顶｜ま 无左竖、两横穿出竖顶｜よ 一竖一横打圈"
        ),
        ConfusableCluster(
            setOf("い", "り", "こ", "に"),
            "い 左长右短｜り 左短右长下撇｜こ 上下两横｜に 左竖配右こ"
        ),
        ConfusableCluster(
            setOf("た", "な", "に", "け", "せ"),
            "た 左十右こ（ta）｜な 左十右点+小圈｜け 左竖右十｜せ 一横穿两竖"
        ),
        ConfusableCluster(
            setOf("ん", "え", "て", "し", "つ", "く"),
            "ん 像手写 h｜え 顶一点下拖尾｜し 竖弯像吸管｜つ 横卷像海浪"
        )
    )

    val katakanaVisualClusters: List<ConfusableCluster> = listOf(
        ConfusableCluster(
            setOf("シ", "ツ", "ソ", "ン", "ノ"),
            "シ/ン 点横排，末笔左下→右上挑｜ツ/ソ 点竖排，末笔右上→左下撇"
        ),
        ConfusableCluster(
            setOf("ク", "ケ", "タ", "ワ", "ウ", "フ", "ヌ", "ラ"),
            "ク 无点｜タ 中间多一点｜ウ 顶多一短竖｜ワ 左短竖配横撇｜ヌ 交叉捺｜ラ 顶一短横"
        ),
        ConfusableCluster(
            setOf("コ", "ユ", "ヨ", "エ", "ニ", "ロ"),
            "コ 左侧开口｜ユ 底部出头｜ヨ 中间多一横｜ロ 四边封闭｜エ 工字形"
        ),
        ConfusableCluster(
            setOf("ア", "マ", "ム", "ヤ", "ス", "セ"),
            "ア 横撇配竖弯｜マ 横撇配底点｜ム 撇折配点｜ス 横撇配右捺"
        ),
        ConfusableCluster(
            setOf("チ", "テ", "ナ", "メ", "モ", "キ", "サ", "ホ"),
            "チ 顶上是撇（千）｜テ 顶上是横（天）｜サ 草字头｜メ 交叉撇点"
        ),
        ConfusableCluster(
            setOf("ル", "レ", "リ", "イ", "ト", "ハ", "ネ"),
            "ル 两笔外展｜レ 一笔竖提｜リ 左短右长｜イ 撇竖｜ト 竖点"
        )
    )

    // Phonetic / Chinese-learner high-confusion groups (n/r/d, seion/dakuon/handakuon, s/sh/ch/ts)
    val phoneticGroups: List<Set<String>> = listOf(
        setOf("か", "が"), setOf("き", "ぎ"), setOf("く", "ぐ"), setOf("け", "げ"), setOf("こ", "ご"),
        setOf("さ", "ざ"), setOf("し", "じ", "ち", "ぢ"), setOf("す", "ず", "つ", "づ"),
        setOf("せ", "ぜ"), setOf("そ", "ぞ"),
        setOf("た", "だ"), setOf("て", "で"), setOf("と", "ど"),
        setOf("は", "ば", "ぱ"), setOf("ひ", "び", "ぴ"), setOf("ふ", "ぶ", "ぷ"),
        setOf("へ", "べ", "ぺ"), setOf("ほ", "ぼ", "ぽ"),
        setOf("な", "ら", "だ"), setOf("に", "り"), setOf("ぬ", "る"), setOf("ね", "れ", "で"), setOf("の", "ろ", "ど"),
        setOf("しゃ", "ちゃ", "じゃ"), setOf("しゅ", "ちゅ", "じゅ"), setOf("しょ", "ちょ", "じょ"),
        setOf("きゃ", "ぎゃ"), setOf("きゅ", "ぎゅ"), setOf("きょ", "ぎょ"),
        setOf("ひゃ", "びゃ", "ぴゃ"), setOf("ひゅ", "びゅ", "ぴゅ"), setOf("ひょ", "びょ", "ぴょ")
    )

    val katakanaGroupSets: List<Set<String>> = katakanaVisualClusters.map { it.members }

    fun visualNeighbors(symbol: String, useKatakana: Boolean): Set<String> {
        val clusters = if (useKatakana) katakanaVisualClusters else hiraganaVisualClusters
        return clusters
            .filter { symbol in it.members }
            .flatMap { it.members }
            .filter { it != symbol }
            .toSet()
    }

    fun phoneticNeighbors(hiragana: String): Set<String> {
        return phoneticGroups
            .filter { hiragana in it }
            .flatMap { it }
            .filter { it != hiragana }
            .toSet()
    }

    fun diffHintFor(symbol: String, useKatakana: Boolean): String {
        val clusters = if (useKatakana) katakanaVisualClusters else hiraganaVisualClusters
        clusters.firstOrNull { symbol in it.members }?.let { return it.diffHint }
        // Check phonetic twin hint for dakuon / handakuon
        return when {
            symbol in setOf("が", "ぎ", "ぐ", "げ", "ご", "ガ", "ギ", "グ", "ゲ", "ゴ") ->
                "清音加两点「゛」变浊音：k → g"
            symbol in setOf("ざ", "じ", "ず", "ぜ", "ぞ", "ザ", "ジ", "ズ", "ゼ", "ゾ") ->
                "清音加两点「゛」变浊音：s → z（し→じ读 ji）"
            symbol in setOf("だ", "ぢ", "づ", "で", "ど", "ダ", "ヂ", "ヅ", "デ", "ド") ->
                "清音加两点「゛」变浊音：t → d（ち→ぢ、つ→づ）"
            symbol in setOf("ば", "び", "ぶ", "べ", "ぼ", "バ", "ビ", "ブ", "ベ", "ボ") ->
                "は行加两点「゛」变浊音：h → b"
            symbol in setOf("ぱ", "ぴ", "ぷ", "ぺ", "ぽ", "パ", "ピ", "プ", "ペ", "ポ") ->
                "は行加小圆圈「゜」变半浊音：h → p"
            else -> ""
        }
    }

    fun hasVisualConfusables(symbol: String, useKatakana: Boolean): Boolean =
        visualNeighbors(symbol, useKatakana).isNotEmpty()

    /**
     * Picks up to [count] high-value distractor [KanaEntity] items prioritizing visual look-alikes
     * first, then phonetic neighbors, then same-row / same-category items.
     */
    fun pickConfusableKana(
        target: KanaEntity,
        allKana: List<KanaEntity>,
        useKatakana: Boolean,
        count: Int = 3,
        uniqueRomaji: Boolean = false,
        strictConfusableOnly: Boolean = false,
        random: Random = Random.Default
    ): List<KanaEntity> {
        val targetSymbol = if (useKatakana) target.katakana else target.hiragana
        val visual = visualNeighbors(targetSymbol, useKatakana)
        val phonetic = phoneticNeighbors(target.hiragana)

        val candidates = allKana.filter { cand ->
            cand.stableId != target.stableId &&
                (!uniqueRomaji || cand.romaji != target.romaji)
        }

        val visualPicks = candidates
            .filter { (if (useKatakana) it.katakana else it.hiragana) in visual }
            .shuffled(random)
        val phoneticPicks = candidates
            .filter { it.hiragana in phonetic && it !in visualPicks }
            .shuffled(random)
        val sameRowPicks = candidates
            .filter { it.category == target.category && it.rowGroup == target.rowGroup && it !in visualPicks && it !in phoneticPicks }
            .shuffled(random)
        val sameCatPicks = candidates
            .filter { it.category == target.category && it !in visualPicks && it !in phoneticPicks && it !in sameRowPicks }
            .shuffled(random)
        val fallbackPicks = candidates.shuffled(random)

        val ordered = if (strictConfusableOnly) {
            visualPicks + phoneticPicks + sameRowPicks + sameCatPicks + fallbackPicks
        } else {
            // Mix up to 2 confusables + 1 same-row/same-category so early learners build contrast without overwhelm
            visualPicks.take(2) + phoneticPicks.take(1) + sameRowPicks.take(1) + sameCatPicks + fallbackPicks
        }

        val result = mutableListOf<KanaEntity>()
        val seenSymbols = hashSetOf(targetSymbol)
        val seenRomaji = hashSetOf(target.romaji)
        for (cand in ordered) {
            if (result.size >= count) break
            val sym = if (useKatakana) cand.katakana else cand.hiragana
            if (sym in seenSymbols) continue
            if (uniqueRomaji && cand.romaji in seenRomaji) continue
            result += cand
            seenSymbols += sym
            seenRomaji += cand.romaji
        }
        return result
    }

    /**
     * Picks the 3-character confusable triplet (target + 2 closest twins) for the
     * "30秒三胞胎专项快辨" micro-drill!
     */
    fun pickConfusableTriplet(
        target: KanaEntity,
        allKana: List<KanaEntity>,
        useKatakana: Boolean
    ): List<KanaEntity> {
        val twins = pickConfusableKana(
            target = target,
            allKana = allKana,
            useKatakana = useKatakana,
            count = 2,
            uniqueRomaji = true,
            strictConfusableOnly = true
        )
        return (listOf(target) + twins).distinctBy { it.stableId }
    }
}
