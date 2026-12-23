package com.kotoba.app.domain.dojo

import com.kotoba.app.data.content.KanaEntity
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.domain.recall.KanaConfusableRegistry
import kotlin.random.Random

enum class DojoMode(val label: String, val subtitle: String) {
    KATAKANA("片假名速配", "平片互认 · 专治易混字形"),
    CONJUGATION("活用变形冲刺", "动词/形容词 · 口诀快练")
}

enum class KatakanaFilter(val label: String, val categoryCode: String?) {
    ALL("全部假名", null),
    SEION("清音 46", "SEION"),
    DAKUON("浊/半浊 25", "DAKUON"),
    YOUON("拗音 33", "YOUON")
}

enum class ConjugationFilter(val label: String, val posCodes: Set<String>) {
    ALL("全词类", setOf("V5", "V1", "VS", "ADJ_I", "ADJ_NA")),
    V5("五段动词", setOf("V5")),
    V1_VS("一段/する", setOf("V1", "VS")),
    ADJ("形容词", setOf("ADJ_I", "ADJ_NA"))
}

data class DojoQuestion(
    val id: String,
    val badge: String,
    val promptMain: String,
    val promptSub: String,
    val questionHint: String,
    val speakText: String,
    val correctAnswer: String,
    val options: List<String>,
    val ruleFormula: String,
    val detailNote: String
)

/**
 * Pure JVM engine for the two Dojo drills:
 * 1. Katakana Speed Match (with visually confusable distractors like シ/ツ/ソ/ン, ク/ケ/ワ/ウ).
 * 2. Verb & Adjective Conjugation Sprint (parses `conjugations_pipe` and generates plausible
 *    morphological distractors + Japanese grammar rule mnemonics).
 */
object DojoEngine {

    private val confusableKatakanaGroups: List<Set<String>>
        get() = KanaConfusableRegistry.katakanaGroupSets

    fun parseConjugations(conjugationsPipe: String): List<Pair<String, String>> {
        if (conjugationsPipe.isBlank()) return emptyList()
        return conjugationsPipe.split("|").mapNotNull { segment ->
            val idx = segment.indexOf(':').takeIf { it > 0 } ?: segment.indexOf('：')
            if (idx <= 0) return@mapNotNull null
            val formName = segment.substring(0, idx).trim()
            val formValue = segment.substring(idx + 1).trim().removeSuffix("〜")
            if (formName.isEmpty() || formValue.isEmpty()) null else formName to formValue
        }
    }

    fun buildKatakanaQuestions(
        allKana: List<KanaEntity>,
        filter: KatakanaFilter = KatakanaFilter.ALL,
        count: Int = 12,
        random: Random = Random.Default
    ): List<DojoQuestion> {
        val pool = allKana.filter { filter.categoryCode == null || it.category == filter.categoryCode }
        if (pool.size < 4) return emptyList()

        val selected = pool.shuffled(random).take(count.coerceIn(1, pool.size))
        return selected.mapIndexed { idx, target ->
            val modePick = idx % 3
            val askHiraganaToKatakana = modePick != 1
            val askRomajiToKatakana = modePick == 2

            val correct = if (askHiraganaToKatakana) target.katakana else target.hiragana
            val distractors = pickKanaDistractors(
                target = target,
                pool = allKana,
                sameCategoryPool = pool,
                pickKatakana = askHiraganaToKatakana,
                random = random
            )
            val options = (distractors + correct).shuffled(random)

            when {
                askRomajiToKatakana -> DojoQuestion(
                    id = "kata_r_${target.stableId}_$idx",
                    badge = "听音辨片假名",
                    promptMain = target.romaji,
                    promptSub = "${target.rowGroup} · 点击喇叭可重听",
                    questionHint = "选出读音「${target.romaji}」对应的片假名",
                    speakText = target.hiragana,
                    correctAnswer = target.katakana,
                    options = options,
                    ruleFormula = "对应平假名：${target.hiragana}  ⇄  片假名：${target.katakana}（${target.romaji}）",
                    detailNote = target.originMnemonic.ifBlank { target.sampleWord }
                )
                askHiraganaToKatakana -> DojoQuestion(
                    id = "kata_h2k_${target.stableId}_$idx",
                    badge = "平 → 片速配",
                    promptMain = target.hiragana,
                    promptSub = "读音 ${target.romaji} · ${target.rowGroup}",
                    questionHint = "选出对应的片假名",
                    speakText = target.hiragana,
                    correctAnswer = target.katakana,
                    options = options,
                    ruleFormula = "${target.hiragana}（平假名）⇄ ${target.katakana}（片假名）",
                    detailNote = target.originMnemonic.ifBlank { target.sampleWord }
                )
                else -> DojoQuestion(
                    id = "kata_k2h_${target.stableId}_$idx",
                    badge = "片 → 平速配",
                    promptMain = target.katakana,
                    promptSub = "外来语常客 · ${target.rowGroup}",
                    questionHint = "选出对应的平假名",
                    speakText = target.hiragana,
                    correctAnswer = target.hiragana,
                    options = options,
                    ruleFormula = "${target.katakana}（片假名）⇄ ${target.hiragana}（平假名 · ${target.romaji}）",
                    detailNote = target.originMnemonic.ifBlank { target.sampleWord }
                )
            }
        }
    }

    private fun pickKanaDistractors(
        target: KanaEntity,
        pool: List<KanaEntity>,
        sameCategoryPool: List<KanaEntity>,
        pickKatakana: Boolean,
        random: Random
    ): List<String> {
        val correctVal = if (pickKatakana) target.katakana else target.hiragana
        val picked = LinkedHashSet<String>()

        if (pickKatakana) {
            val confusable = confusableKatakanaGroups.firstOrNull { target.katakana in it }
            if (confusable != null) {
                val validConfusable = confusable.filter { cand ->
                    cand != correctVal && pool.any { it.katakana == cand }
                }.shuffled(random)
                for (c in validConfusable) {
                    if (picked.size >= 2) break
                    picked.add(c)
                }
            }
        }

        val sameCategoryVals = sameCategoryPool
            .map { if (pickKatakana) it.katakana else it.hiragana }
            .filter { it != correctVal && it !in picked }
            .shuffled(random)
        for (v in sameCategoryVals) {
            if (picked.size >= 3) break
            picked.add(v)
        }

        if (picked.size < 3) {
            val fallback = pool
                .map { if (pickKatakana) it.katakana else it.hiragana }
                .filter { it != correctVal && it !in picked }
                .shuffled(random)
            for (v in fallback) {
                if (picked.size >= 3) break
                picked.add(v)
            }
        }
        return picked.take(3)
    }

    fun buildConjugationQuestions(
        vocabPool: List<VocabEntity>,
        filter: ConjugationFilter = ConjugationFilter.ALL,
        count: Int = 12,
        random: Random = Random.Default
    ): List<DojoQuestion> {
        val eligible = vocabPool.mapNotNull { v ->
            if (v.posCode !in filter.posCodes) return@mapNotNull null
            val forms = parseConjugations(v.conjugationsPipe)
                .filter { (label, value) -> label != "名词形" && value.isNotBlank() }
            if (forms.isEmpty()) null else v to forms
        }
        if (eligible.isEmpty()) return emptyList()

        val selected = eligible.shuffled(random).take(count.coerceIn(1, eligible.size))
        return selected.mapIndexed { idx, (vocab, forms) ->
            val (formName, correctForm) = forms[random.nextInt(forms.size)]
            val headword = vocab.kanji.ifBlank { vocab.reading }
            val distractors = generateMorphologicalDistractors(
                vocab = vocab,
                headword = headword,
                formName = formName,
                correctForm = correctForm,
                allFormsOfWord = forms,
                random = random
            )
            val options = (distractors + correctForm).shuffled(random)
            val formula = buildRuleFormula(vocab.posCode, headword, vocab.reading, formName)

            DojoQuestion(
                id = "conj_${vocab.stableId}_${formName}_$idx",
                badge = "${vocab.posLabel} · N${vocab.jlptLevel}",
                promptMain = headword,
                promptSub = "${vocab.reading} · ${vocab.displayMeaning}",
                questionHint = "请选出正确的「$formName」",
                speakText = correctForm,
                correctAnswer = correctForm,
                options = options,
                ruleFormula = formula,
                detailNote = forms.joinToString("  ·  ") { "${it.first}: ${it.second}" }
            )
        }
    }

    fun buildRuleFormula(posCode: String, headword: String, reading: String, formName: String): String {
        val base = headword.ifBlank { reading }
        val lastChar = base.lastOrNull() ?: return "结合词干与活用尾规律记忆"
        return when (posCode) {
            "V5" -> when {
                formName.contains("て") || formName.contains("た") -> {
                    val te = if (formName.contains("た")) "た" else "て"
                    val de = if (formName.contains("た")) "だ" else "で"
                    when {
                        base.endsWith("行く") || reading == "いく" -> "特例口诀：行く → 行っ$te（促音便特例）"
                        lastChar in setOf('う', 'つ', 'る') -> "五段促音便：う / つ / る → っ$te"
                        lastChar in setOf('ぶ', 'む', 'ぬ') -> "五段拨音便：ぶ / む / ぬ → ん$de"
                        lastChar == 'く' -> "五段い音便：く → い$te"
                        lastChar == 'ぐ' -> "五段浊音便：ぐ → い$de"
                        lastChar == 'す' -> "五段す尾：す → し$te"
                        else -> "五段动词词尾按音便规律接 $te / $de"
                    }
                }
                formName.contains("ます") -> "五段ます形：词尾「う段」变「い段」+ ます"
                formName.contains("ない") -> "五段ない形：词尾「う段」变「あ段」+ ない（う尾变 わ）"
                else -> "五段动词遵循あ/い/う/え/お五段变化"
            }
            "V1" -> when {
                formName.contains("て") -> "一段て形：直接去掉词尾「る」+ て"
                formName.contains("た") -> "一段た形：直接去掉词尾「る」+ た"
                formName.contains("ます") -> "一段ます形：直接去掉词尾「る」+ ます"
                formName.contains("ない") -> "一段ない形：直接去掉词尾「る」+ ない"
                else -> "一段动词：去掉词尾「る」直接接续"
            }
            "VS" -> when {
                formName.contains("て") -> "サ变动词：する → して"
                formName.contains("ます") -> "サ变动词：する → します"
                formName.contains("ない") -> "サ变动词：する → しない"
                else -> "サ变动词（する）：し / す / せ 不规则变化"
            }
            "ADJ_I" -> when {
                formName.contains("否定") -> "い形容词否定：去掉词尾「い」+ くない"
                formName.contains("过去") -> "い形容词过去：去掉词尾「い」+ かった"
                formName.contains("副词") -> "い形容词副词化：去掉词尾「い」+ く"
                else -> "い形容词：去掉「い」后接 くない / かった / く"
            }
            "ADJ_NA" -> when {
                formName.contains("修饰") -> "な形容词修饰名词：词干 + な + 名词"
                formName.contains("否定") -> "な形容词否定：词干 + ではない（口语 じゃない）"
                formName.contains("副词") -> "な形容词副词化：词干 + に"
                else -> "な形容词：加 な 修饰名词，加 に 变副词"
            }
            else -> "掌握词尾变化规律，多读例句形成语感"
        }
    }

    private fun generateMorphologicalDistractors(
        vocab: VocabEntity,
        headword: String,
        formName: String,
        correctForm: String,
        allFormsOfWord: List<Pair<String, String>>,
        random: Random
    ): List<String> {
        val stem = if (headword.length > 1) headword.dropLast(1) else headword
        val candidates = LinkedHashSet<String>()

        when (vocab.posCode) {
            "V5" -> {
                when {
                    formName.contains("て") -> candidates.addAll(
                        listOf("${stem}って", "${stem}いて", "${stem}んで", "${stem}して", "${stem}て", "${stem}いで")
                    )
                    formName.contains("た") -> candidates.addAll(
                        listOf("${stem}った", "${stem}いた", "${stem}んだ", "${stem}した", "${stem}た", "${stem}いだ")
                    )
                    formName.contains("ない") -> candidates.addAll(
                        listOf("${stem}ない", "${stem}わない", "${stem}かない", "${stem}らない", "${stem}さない", "${stem}まない")
                    )
                    formName.contains("ます") -> candidates.addAll(
                        listOf("${stem}ます", "${stem}います", "${stem}きます", "${stem}ります", "${stem}します", "${stem}みます")
                    )
                }
            }
            "V1" -> {
                when {
                    formName.contains("て") -> candidates.addAll(
                        listOf("${stem}って", "${stem}いて", "${stem}んで", "${headword}て")
                    )
                    formName.contains("た") -> candidates.addAll(
                        listOf("${stem}った", "${stem}いた", "${stem}んだ", "${headword}た")
                    )
                    formName.contains("ない") -> candidates.addAll(
                        listOf("${stem}らない", "${stem}わない", "${headword}ない", "${stem}さない")
                    )
                    formName.contains("ます") -> candidates.addAll(
                        listOf("${stem}ります", "${stem}います", "${headword}ます", "${stem}します")
                    )
                }
            }
            "VS" -> {
                val vsStem = headword.removeSuffix("する")
                candidates.addAll(
                    listOf("${vsStem}すって", "${vsStem}すない", "${vsStem}すます", "${vsStem}さます", "${vsStem}しって", "${vsStem}さない")
                )
            }
            "ADJ_I" -> {
                candidates.addAll(
                    listOf("${stem}くない", "${stem}かった", "${stem}く", "${headword}ない", "${stem}ではない", "${stem}に", "${stem}くて")
                )
            }
            "ADJ_NA" -> {
                candidates.addAll(
                    listOf("${headword}な", "${headword}の", "${headword}に", "${headword}くない", "${headword}ではない", "${headword}かった")
                )
            }
        }

        // Also include other forms of the same word as fallback distractors
        for ((_, value) in allFormsOfWord) {
            if (value != correctForm) candidates.add(value)
        }
        candidates.remove(correctForm)
        return candidates.filter { it.isNotBlank() }.shuffled(random).take(3)
    }
}
