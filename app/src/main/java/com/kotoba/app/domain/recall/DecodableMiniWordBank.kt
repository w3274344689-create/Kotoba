package com.kotoba.app.domain.recall

import com.kotoba.app.domain.fsrs.FsrsCard
import kotlin.random.Random

/**
 * Curated bank of real, joyful pure-Hiragana Japanese words that beginners can immediately read
 * using ONLY the kana they have already learned.
 *
 * IMPORTANT PEDAGOGICAL RULE:
 * Beginners learning 50-on have NOT studied vocabulary meanings yet!
 * Therefore Mini-Word cards ALWAYS give the Chinese meaning for free as a fun reward, and ONLY
 * test 50-on KANA DECODING:
 *   - Direction A (看词拼读音): Show `のみもの` + free meaning `(饮料)` -> pick `no · mi · mo · no` from 1-kana-off distractors!
 *   - Direction B (拼读选假名): Play audio + show `no · mi · mo · no (饮料)` -> pick `のみもの` from confusable-kana spellings!
 */
object DecodableMiniWordBank {

    data class MiniWord(
        val hiragana: String,
        val romaji: String,
        val meaningZh: String,
        val kanjiNote: String
    )

    private val kanaToRomaji: Map<String, String> = mapOf(
        "あ" to "a", "い" to "i", "う" to "u", "え" to "e", "お" to "o",
        "か" to "ka", "き" to "ki", "く" to "ku", "け" to "ke", "こ" to "ko",
        "さ" to "sa", "し" to "shi", "す" to "su", "せ" to "se", "そ" to "so",
        "た" to "ta", "ち" to "chi", "つ" to "tsu", "て" to "te", "と" to "to",
        "な" to "na", "に" to "ni", "ぬ" to "nu", "ね" to "ne", "の" to "no",
        "は" to "ha", "ひ" to "hi", "ふ" to "fu", "へ" to "he", "ほ" to "ho",
        "ま" to "ma", "み" to "mi", "む" to "mu", "め" to "me", "も" to "mo",
        "や" to "ya", "ゆ" to "yu", "よ" to "yo",
        "ら" to "ra", "り" to "ri", "る" to "ru", "れ" to "re", "ろ" to "ro",
        "わ" to "wa", "を" to "wo", "ん" to "n",
        "が" to "ga", "ぎ" to "gi", "ぐ" to "gu", "げ" to "ge", "ご" to "go",
        "ざ" to "za", "じ" to "ji", "ず" to "zu", "ぜ" to "ze", "ぞ" to "zo",
        "だ" to "da", "ぢ" to "ji", "づ" to "zu", "で" to "de", "ど" to "do",
        "ば" to "ba", "び" to "bi", "ぶ" to "bu", "べ" to "be", "ぼ" to "bo",
        "ぱ" to "pa", "ぴ" to "pi", "ぷ" to "pu", "ぺ" to "pe", "ぽ" to "po",
        "きゃ" to "kya", "きゅ" to "kyu", "きょ" to "kyo",
        "しゃ" to "sha", "しゅ" to "shu", "しょ" to "sho",
        "ちゃ" to "cha", "ちゅ" to "chu", "ちょ" to "cho",
        "にゃ" to "nya", "にゅ" to "nyu", "にょ" to "nyo",
        "ひゃ" to "hya", "ひゅ" to "hyu", "ひょ" to "hyo",
        "みゃ" to "mya", "みゅ" to "myu", "みょ" to "myo",
        "りゃ" to "rya", "りゅ" to "ryu", "りょ" to "ryo",
        "ぎゃ" to "gya", "ぎゅ" to "gyu", "ぎょ" to "gyo",
        "じゃ" to "ja", "じゅ" to "ju", "じょ" to "jo",
        "びゃ" to "bya", "びゅ" to "byu", "びょ" to "byo",
        "ぴゃ" to "pya", "ぴゅ" to "pyu", "ぴょ" to "pyo"
    )

    val allMiniWords: List<MiniWord> = listOf(
        // あ行 only
        MiniWord("あい", "ai", "爱", "愛"),
        MiniWord("いえ", "ie", "家 / 房子", "家"),
        MiniWord("うえ", "ue", "上面", "上"),
        MiniWord("あお", "ao", "蓝色", "青"),
        // あ + か行
        MiniWord("あか", "aka", "红色", "赤"),
        MiniWord("いか", "ika", "乌贼", "烏賊"),
        MiniWord("いけ", "ike", "池塘", "池"),
        MiniWord("かお", "kao", "脸", "顔"),
        MiniWord("こえ", "koe", "声音", "声"),
        MiniWord("えき", "eki", "车站", "駅"),
        MiniWord("あき", "aki", "秋天", "秋"),
        MiniWord("かき", "kaki", "柿子 / 牡蛎", "柿"),
        // + さ行
        MiniWord("すし", "sushi", "寿司", "寿司"),
        MiniWord("あさ", "asa", "早上", "朝"),
        MiniWord("かさ", "kasa", "雨伞", "傘"),
        MiniWord("いす", "isu", "椅子", "椅子"),
        MiniWord("うし", "ushi", "牛", "牛"),
        MiniWord("おかし", "okashi", "点心 / 零食", "お菓子"),
        MiniWord("せかい", "sekai", "世界", "世界"),
        // + た行
        MiniWord("うた", "uta", "歌", "歌"),
        MiniWord("くつ", "kutsu", "鞋子", "靴"),
        MiniWord("きた", "kita", "北方", "北"),
        MiniWord("あした", "ashita", "明天", "明日"),
        MiniWord("ちかい", "chikai", "很近", "近い"),
        MiniWord("くち", "kuchi", "嘴巴", "口"),
        // + な行
        MiniWord("いぬ", "inu", "小狗", "犬"),
        MiniWord("ねこ", "neko", "小猫", "猫"),
        MiniWord("にく", "niku", "肉", "肉"),
        MiniWord("なつ", "natsu", "夏天", "夏"),
        MiniWord("おかね", "okane", "钱", "お金"),
        MiniWord("さかな", "sakana", "鱼", "魚"),
        MiniWord("あに", "ani", "哥哥", "兄"),
        // + は行
        MiniWord("はな", "hana", "花朵 / 鼻子", "花"),
        MiniWord("ほし", "hoshi", "星星", "星"),
        MiniWord("ふね", "fune", "船", "船"),
        MiniWord("ひと", "hito", "人", "人"),
        MiniWord("ふく", "fuku", "衣服", "服"),
        MiniWord("はし", "hashi", "筷子 / 桥", "箸"),
        // + ま行
        MiniWord("うみ", "umi", "大海", "海"),
        MiniWord("やま", "yama", "山", "山"),
        MiniWord("あめ", "ame", "雨 / 糖果", "雨"),
        MiniWord("みみ", "mimi", "耳朵", "耳"),
        MiniWord("くも", "kumo", "云朵", "雲"),
        MiniWord("のみもの", "nomimono", "饮料", "飲み物"),
        // + や・ら・わ・ん行
        MiniWord("ゆき", "yuki", "雪", "雪"),
        MiniWord("ゆめ", "yume", "梦", "夢"),
        MiniWord("よる", "yoru", "夜晚", "夜"),
        MiniWord("そら", "sora", "天空", "空"),
        MiniWord("さくら", "sakura", "樱花", "桜"),
        MiniWord("かわ", "kawa", "河流", "川"),
        MiniWord("ほん", "hon", "书", "本"),
        MiniWord("にほん", "nihon", "日本", "日本"),
        MiniWord("おんせん", "onsen", "温泉", "温泉"),
        // 浊音 / 半浊音
        MiniWord("みず", "mizu", "水", "水"),
        MiniWord("かぜ", "kaze", "风 / 感冒", "風"),
        MiniWord("たまご", "tamago", "鸡蛋", "卵"),
        MiniWord("めがね", "megane", "眼镜", "眼鏡"),
        MiniWord("りんご", "ringo", "苹果", "林檎"),
        MiniWord("かばん", "kaban", "书包", "鞄"),
        MiniWord("えんぴつ", "enpitsu", "铅笔", "鉛筆"),
        // 拗音
        MiniWord("きょう", "kyou", "今天", "今日"),
        MiniWord("しゃしん", "shashin", "照片", "写真"),
        MiniWord("でんしゃ", "densha", "电车", "電車"),
        MiniWord("りょこう", "ryokou", "旅行", "旅行"),
        MiniWord("ぎゅうにゅう", "gyuunyuu", "牛奶", "牛乳"),
        MiniWord("じゅぎょう", "jugyou", "上课 / 课程", "授業")
    )

    private fun tokenizeKana(word: String): List<String> {
        val tokens = mutableListOf<String>()
        var i = 0
        while (i < word.length) {
            if (i + 1 < word.length && word[i + 1] in setOf('ゃ', 'ゅ', 'ょ')) {
                tokens += word.substring(i, i + 2)
                i += 2
            } else {
                tokens += word.substring(i, i + 1)
                i += 1
            }
        }
        return tokens
    }

    private fun fallbackSimilarKana(token: String, pool: Set<String>): List<String> {
        val visual = KanaConfusableRegistry.visualNeighbors(token, useKatakana = false)
        val phonetic = KanaConfusableRegistry.phoneticNeighbors(token)
        val sameLenPool = pool.filter { it != token && it.length == token.length && it in kanaToRomaji }
        val preferred = (visual + phonetic).filter { it != token && it in kanaToRomaji }
        return (preferred + sameLenPool).distinct()
    }

    /**
     * Generates 3 fair 1-kana-substituted Romaji distractors (e.g. `no · mi · mo · no` -> `me · mi · mo · no`).
     */
    private fun buildRomajiDistractors(tokens: List<String>, knownPool: Set<String>, random: Random): List<String> {
        val correctRomajiTokens = tokens.map { kanaToRomaji[it] ?: it }
        val correctJoined = correctRomajiTokens.joinToString(" · ")
        val distractors = LinkedHashSet<String>()

        val indices = tokens.indices.shuffled(random)
        var attempts = 0
        while (distractors.size < 3 && attempts < 24) {
            attempts++
            val pos = indices[attempts % indices.size]
            val orig = tokens[pos]
            val origRomaji = correctRomajiTokens[pos]
            val alts = fallbackSimilarKana(orig, knownPool)
                .mapNotNull { kanaToRomaji[it] }
                .filter { it != origRomaji }
                .distinct()
            if (alts.isEmpty()) continue
            val replacement = alts[random.nextInt(alts.size)]
            val mutated = correctRomajiTokens.toMutableList()
            mutated[pos] = replacement
            val candidate = mutated.joinToString(" · ")
            if (candidate != correctJoined) distractors += candidate
        }

        // Safe fallback if knownPool was tiny
        val backupSyllables = listOf("ka", "sa", "ta", "na", "ha", "ma", "ra", "ki", "shi", "no", "me")
        while (distractors.size < 3) {
            val pos = random.nextInt(correctRomajiTokens.size)
            val rep = backupSyllables[random.nextInt(backupSyllables.size)]
            if (rep == correctRomajiTokens[pos]) continue
            val mutated = correctRomajiTokens.toMutableList()
            mutated[pos] = rep
            val candidate = mutated.joinToString(" · ")
            if (candidate != correctJoined) distractors += candidate
        }
        return distractors.toList().take(3)
    }

    /**
     * Generates 3 fair 1-kana-substituted Hiragana spelling distractors (e.g. `のみもの` -> `めみもの`, `ぬみもの`).
     */
    private fun buildKanaSpellingDistractors(tokens: List<String>, knownPool: Set<String>, random: Random): List<String> {
        val correctWord = tokens.joinToString("")
        val distractors = LinkedHashSet<String>()
        val indices = tokens.indices.shuffled(random)
        var attempts = 0
        while (distractors.size < 3 && attempts < 24) {
            attempts++
            val pos = indices[attempts % indices.size]
            val orig = tokens[pos]
            val alts = fallbackSimilarKana(orig, knownPool)
            if (alts.isEmpty()) continue
            val replacement = alts[random.nextInt(alts.size)]
            val mutated = tokens.toMutableList()
            mutated[pos] = replacement
            val candidate = mutated.joinToString("")
            if (candidate != correctWord) distractors += candidate
        }
        val backupKana = listOf("あ", "い", "か", "き", "さ", "た", "な", "の", "め", "ぬ", "ま", "る")
        while (distractors.size < 3) {
            val pos = random.nextInt(tokens.size)
            val rep = backupKana[random.nextInt(backupKana.size)]
            if (rep == tokens[pos]) continue
            val mutated = tokens.toMutableList()
            mutated[pos] = rep
            val candidate = mutated.joinToString("")
            if (candidate != correctWord) distractors += candidate
        }
        return distractors.toList().take(3)
    }

    /**
     * Builds up to [limit] celebratory decodable mini-word items whose every single kana is inside
     * [knownHiragana]. Always reveals the Chinese meaning FOR FREE and ONLY tests 50-on kana decoding!
     */
    fun buildMiniWordItems(
        knownHiragana: Set<String>,
        focusChars: Set<String>,
        limit: Int = 2,
        random: Random = Random.Default
    ): List<RecallItem> {
        if (knownHiragana.size < 4 || limit <= 0) return emptyList()
        val decodable = allMiniWords.filter { word ->
            val tokens = tokenizeKana(word.hiragana)
            tokens.isNotEmpty() && tokens.all { it in knownHiragana }
        }
        if (decodable.isEmpty()) return emptyList()

        // Shuffle first so the same 4-char word (like のみもの) doesn't repeat every single round,
        // then prefer words that hit at least 1 focus kana and favor concise 2-3 kana words!
        val prioritized = decodable
            .shuffled(random)
            .sortedByDescending { word ->
                val tokens = tokenizeKana(word.hiragana)
                val hitsFocus = tokens.any { it in focusChars }
                val shortBonus = if (tokens.size <= 3) 1 else 0
                (if (hitsFocus) 10 else 0) + shortBonus
            }
            .take(limit)

        return prioritized.mapIndexed { idx, target ->
            val tokens = tokenizeKana(target.hiragana)
            val spacedRomaji = tokens.map { kanaToRomaji[it] ?: it }.joinToString(" · ")
            val breakdownLine = tokens.joinToString("  ") { t -> "$t(${kanaToRomaji[t] ?: t})" }
            val askSpellingFromRomaji = idx % 2 == 1

            if (askSpellingFromRomaji) {
                // Direction B: Show Romaji + free Chinese meaning -> pick the exact Hiragana spelling!
                val choices = (buildKanaSpellingDistractors(tokens, knownHiragana, random) + target.hiragana)
                    .distinct()
                    .shuffled(random)
                RecallItem(
                    cardId = "mini_word_spell_${target.hiragana}",
                    cardType = "MINI_WORD",
                    mode = RecallMode.KANA_MINI_WORD_DECODE,
                    promptTitle = "实战拼词！选出对应读音的平假名",
                    promptSubtitle = "顺便认识个真词：${target.meaningZh}（${target.kanjiNote}）",
                    mainDisplay = spacedRomaji,
                    speakText = target.hiragana,
                    expectedAnswer = target.hiragana,
                    acceptedAnswers = listOf(target.hiragana, target.romaji),
                    choices = choices,
                    kanji = "${target.hiragana}（${target.kanjiNote}）",
                    reading = target.hiragana,
                    romaji = spacedRomaji,
                    meaningZh = "${target.meaningZh} · $spacedRomaji",
                    posLabel = "拼读彩蛋",
                    contextLabel = "50音实战",
                    memoryHint = "逐字拆解：$breakdownLine",
                    fsrsCard = FsrsCard(cardId = "mini_word_spell_${target.hiragana}", cardType = "MINI_WORD"),
                    isEphemeralCard = true
                )
            } else {
                // Direction A: Show Hiragana + free Chinese meaning -> decode its Romaji reading!
                val choices = (buildRomajiDistractors(tokens, knownHiragana, random) + spacedRomaji)
                    .distinct()
                    .shuffled(random)
                RecallItem(
                    cardId = "mini_word_read_${target.hiragana}",
                    cardType = "MINI_WORD",
                    mode = RecallMode.KANA_MINI_WORD_DECODE,
                    promptTitle = "实战拼读！用刚学的假名拼出它的读音",
                    promptSubtitle = "词义送你：${target.meaningZh}（${target.kanjiNote}）· 只考假名怎么读！",
                    mainDisplay = target.hiragana,
                    speakText = target.hiragana,
                    expectedAnswer = spacedRomaji,
                    acceptedAnswers = listOf(spacedRomaji, target.romaji, target.hiragana),
                    choices = choices,
                    kanji = "${target.hiragana}（${target.kanjiNote}）",
                    reading = target.hiragana,
                    romaji = spacedRomaji,
                    meaningZh = "${target.meaningZh} · $spacedRomaji",
                    posLabel = "拼读彩蛋",
                    contextLabel = "50音实战",
                    memoryHint = "逐字拆解：$breakdownLine",
                    fsrsCard = FsrsCard(cardId = "mini_word_read_${target.hiragana}", cardType = "MINI_WORD"),
                    isEphemeralCard = true
                )
            }
        }
    }
}
