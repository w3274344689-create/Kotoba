package com.kotoba.app.data.repository

import com.kotoba.app.data.content.ContentDao
import com.kotoba.app.data.content.JlptCount
import com.kotoba.app.data.content.KanaEntity
import com.kotoba.app.data.content.KeyCount
import com.kotoba.app.data.content.StudyGroupEntity
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.data.content.VocabIndexRow
import com.kotoba.app.data.content.VocabLexiconRow
import com.kotoba.app.data.prefs.DailyScopePreset
import com.kotoba.app.data.prefs.DailyStudyScope
import com.kotoba.app.data.prefs.DarkModeOption
import com.kotoba.app.data.prefs.MemoryPace
import com.kotoba.app.data.prefs.StudyGoal
import com.kotoba.app.data.prefs.UserPreferencesStore
import com.kotoba.app.data.prefs.UserSettings
import com.kotoba.app.data.progress.FsrsCardEntity
import com.kotoba.app.data.progress.ProgressDao
import com.kotoba.app.data.progress.ReviewLogEntity
import com.kotoba.app.domain.audio.AudioPackId
import com.kotoba.app.domain.fsrs.CardLearningState
import com.kotoba.app.domain.fsrs.FsrsCard
import com.kotoba.app.domain.fsrs.FsrsScheduler
import com.kotoba.app.domain.fsrs.ReviewRating
import com.kotoba.app.domain.fsrs.SchedulingOption
import com.kotoba.app.domain.fsrs.WeakWordsSelector
import com.kotoba.app.domain.lyrics.LyricsAnalyzer
import com.kotoba.app.domain.lyrics.VocabLexiconLite
import com.kotoba.app.domain.recall.ActiveRecallEngine
import com.kotoba.app.domain.recall.DailyQueueMixer
import com.kotoba.app.domain.recall.DecodableMiniWordBank
import com.kotoba.app.domain.recall.KanaMasterySnapshot
import com.kotoba.app.domain.recall.KanaPacingPlan
import com.kotoba.app.domain.recall.KanaPacingPlanner
import com.kotoba.app.domain.recall.KanaWeakBias
import com.kotoba.app.domain.recall.KanjiFamilyResolver
import com.kotoba.app.domain.recall.RecallItem
import com.kotoba.app.domain.recall.RecallMode
import com.kotoba.app.ui.theme.KotobaThemeSeed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class BackupImportResult(
    val cardsRestored: Int,
    val logsRestored: Int,
    val bookmarksRestored: Int
)

data class ReviewRecordReceipt(
    val cardId: String,
    val previousEntity: FsrsCardEntity?,
    val insertedLogId: Long,
    val option: SchedulingOption
)

/**
 * Lightweight zero-pressure card for the 60-second Bedtime Recap ("睡前回味 60 秒").
 */
data class BedtimeRecapItem(
    val cardId: String,
    val title: String,
    val reading: String,
    val meaning: String,
    val hint: String,
    val speakText: String,
    val tag: String
)

class KotobaRepository(
    private val contentDao: ContentDao,
    private val progressDao: ProgressDao,
    val fsrsScheduler: FsrsScheduler = FsrsScheduler(),
    val recallEngine: ActiveRecallEngine = ActiveRecallEngine()
) {
    fun observeAllKana(): Flow<List<KanaEntity>> = contentDao.observeAllKana()
    fun observeTotalVocabCount(): Flow<Int> = contentDao.observeTotalVocabCount()
    fun observeJlptCounts(): Flow<List<JlptCount>> = contentDao.observeJlptCounts()
    fun observeContextCounts(): Flow<List<KeyCount>> = contentDao.observeContextCounts()
    fun observePosCounts(): Flow<List<KeyCount>> = contentDao.observePosCounts()
    fun observeVocabIndex(): Flow<List<VocabIndexRow>> = contentDao.observeVocabIndex()
    fun observeGroups(dimension: String): Flow<List<StudyGroupEntity>> =
        contentDao.observeGroupsByDimension(dimension)

    fun observeAllFsrsStates(): Flow<List<FsrsCardEntity>> = progressDao.observeAllStates()

    fun observeTodayReviewCount(): Flow<Int> =
        progressDao.observeReviewCountSince(startOfTodayEpochMs())

    fun observeRecentLogs(days: Int = 35): Flow<List<ReviewLogEntity>> =
        progressDao.observeLogsSince(startOfTodayEpochMs() - days.toLong() * 86_400_000L)

    @Volatile
    private var cachedKanjiIndex: Map<Char, List<VocabLexiconRow>>? = null

    fun clearMemoryCaches() {
        cachedKanjiIndex = null
        cachedLyricsAnalyzer = null
    }

    /**
     * Bounds review_logs growth permanently: keeps up to 180 days & at most 5,000 rows
     * (preserving all 30-day heatmaps, streaks, 7-day analytics, and full JSON backup history).
     */
    suspend fun runStorageMaintenance(nowEpochMs: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        runCatching {
            val cutoff = nowEpochMs - 180L * 86_400_000L
            progressDao.pruneLogsOlderThan(cutoff)
            progressDao.pruneLogsExceedingLimit(MAX_RETAINED_REVIEW_LOGS)
        }
    }

    private suspend fun getKanjiFamilyIndex(): Map<Char, List<VocabLexiconRow>> {
        cachedKanjiIndex?.let { return it }
        val rows = contentDao.getAllVocabLexiconRows()
        return KanjiFamilyResolver.buildIndex(rows).also { cachedKanjiIndex = it }
    }

    suspend fun getVocabForGroup(dimension: String, groupCode: String): List<VocabEntity> =
        withContext(Dispatchers.IO) {
            if (dimension == "CONTEXT") contentDao.getVocabByContext(groupCode)
            else contentDao.getVocabByPos(groupCode)
        }

    suspend fun getVocabForJlptLevel(level: Int): List<VocabEntity> =
        withContext(Dispatchers.IO) { contentDao.getVocabByJlptLevel(level) }

    suspend fun getTextsForAudioPack(packId: AudioPackId): List<String> =
        withContext(Dispatchers.IO) {
            when (packId) {
                AudioPackId.KANA -> contentDao.getAllKana()
                    .map { it.hiragana.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                else -> contentDao.getVocabByJlptLevel(packId.jlptLevel ?: 5)
                    .map { it.reading.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
            }
        }

    suspend fun getBookmarkedVocab(bookmarkedIds: Set<String>): List<VocabEntity> =
        withContext(Dispatchers.IO) {
            if (bookmarkedIds.isEmpty()) emptyList()
            else contentDao.getVocabByIds(bookmarkedIds.toList()).sortedByDescending { it.jlptLevel }
        }

    suspend fun getWeakVocab(): List<VocabEntity> = withContext(Dispatchers.IO) {
        val weakIds = WeakWordsSelector.selectWeakVocabIds(progressDao.getAllStates())
        if (weakIds.isEmpty()) return@withContext emptyList()
        val byId = contentDao.getVocabByIds(weakIds).associateBy { it.stableId }
        weakIds.mapNotNull { byId[it] }
    }

    suspend fun buildWeakWordsSession(maxItems: Int = 20): List<RecallItem> =
        withContext(Dispatchers.IO) {
            val allStates = progressDao.getAllStates()
            val weakIds = WeakWordsSelector.selectWeakVocabIds(allStates)
            if (weakIds.isEmpty()) return@withContext emptyList()
            val statesMap = allStates.associateBy { it.cardId }
            val byId = contentDao.getVocabByIds(weakIds).associateBy { it.stableId }
            val pool = weakIds.mapNotNull { byId[it] }
            buildVocabSessionFromPool(pool, statesMap, maxItems)
        }

    suspend fun searchVocab(query: String): List<VocabEntity> =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) emptyList() else contentDao.searchVocab(query.trim())
        }

    suspend fun getWordOfTheDay(seedOffset: Int = 0, jlptLevel: Int? = null): VocabEntity? =
        withContext(Dispatchers.IO) {
            val daySeed = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            if (jlptLevel != null) {
                val total = contentDao.countExampleVocabByLevel(jlptLevel)
                if (total > 0) {
                    val offset = ((daySeed * 17 + seedOffset * 23) % total + total) % total
                    contentDao.getExampleVocabByLevelAt(jlptLevel, offset)?.let { return@withContext it }
                }
            }
            val offset = ((daySeed * 17 + seedOffset * 23) % 600 + 600) % 600
            contentDao.getCuratedWordAt(offset) ?: contentDao.getCuratedWordAt(0)
        }

    /**
     * Computes the 6-phase Kana mastery snapshot across independent Hiragana (`stableId`) and
     * Katakana (`kata_<stableId>`) FSRS tracks.
     */
    fun computeKanaMasterySnapshot(
        allKana: List<KanaEntity>,
        statesMap: Map<String, FsrsCardEntity>
    ): KanaMasterySnapshot {
        val seion = allKana.filter { it.category == "SEION" }
        val dakuon = allKana.filter { it.category == "DAKUON" }
        val youon = allKana.filter { it.category == "YOUON" }
        val ext = allKana.filter { it.category != "SEION" }

        val hiraSeionMastered = seion.count { KanaPacingPlanner.isMastered(statesMap[it.stableId]?.stability ?: 0.0) }
        val hiraDakuonMastered = dakuon.count { KanaPacingPlanner.isMastered(statesMap[it.stableId]?.stability ?: 0.0) }
        val hiraYouonMastered = youon.count { KanaPacingPlanner.isMastered(statesMap[it.stableId]?.stability ?: 0.0) }
        val hiraInFlight = allKana.count {
            val st = statesMap[it.stableId]
            st != null && !KanaPacingPlanner.isMastered(st.stability)
        }

        val kataSeionMastered = seion.count {
            KanaPacingPlanner.isMastered(statesMap[KanaPacingPlanner.kataCardId(it.stableId)]?.stability ?: 0.0)
        }
        val kataExtMastered = ext.count {
            KanaPacingPlanner.isMastered(statesMap[KanaPacingPlanner.kataCardId(it.stableId)]?.stability ?: 0.0)
        }
        val kataInFlight = allKana.count {
            val st = statesMap[KanaPacingPlanner.kataCardId(it.stableId)]
            st != null && !KanaPacingPlanner.isMastered(st.stability)
        }

        return KanaMasterySnapshot(
            hiraSeionTotal = seion.size,
            hiraSeionMastered = hiraSeionMastered,
            hiraDakuonTotal = dakuon.size,
            hiraDakuonMastered = hiraDakuonMastered,
            hiraYouonTotal = youon.size,
            hiraYouonMastered = hiraYouonMastered,
            hiraInFlight = hiraInFlight,
            kataSeionTotal = seion.size,
            kataSeionMastered = kataSeionMastered,
            kataExtTotal = ext.size,
            kataExtMastered = kataExtMastered,
            kataInFlight = kataInFlight
        )
    }

    /**
     * Computes Reading vs Writing weak bias per Kana card from recent 5 review logs (zero DB migration!).
     */
    private suspend fun buildKanaWeakBiasMap(): Map<String, KanaWeakBias> {
        val logs = progressDao.getRecentReviewLogs()
        val grouped = HashMap<String, MutableList<ReviewLogEntity>>()
        for (log in logs) {
            if (log.cardType != "KANA" && log.cardType != "KANA_KATA") continue
            val list = grouped.getOrPut(log.cardId) { ArrayList(5) }
            if (list.size < 5) list.add(log)
        }
        val biasMap = HashMap<String, KanaWeakBias>(grouped.size)
        for ((cardId, recent) in grouped) {
            val lastFailure = recent.firstOrNull { it.rating == ReviewRating.AGAIN.value } ?: continue
            // Only apply bias if the failure hasn't already been resolved by a later GOOD/EASY in that same mode
            val resolvedLater = recent.takeWhile { it !== lastFailure }
                .any { it.recallMode == lastFailure.recallMode && it.rating >= ReviewRating.GOOD.value }
            if (resolvedLater) continue
            when (lastFailure.recallMode) {
                RecallMode.L1_KANA_READING_CHOICE.name -> biasMap[cardId] = KanaWeakBias.READ_WEAK
                RecallMode.L3_KANA_BLIND_WRITE.name -> biasMap[cardId] = KanaWeakBias.WRITE_WEAK
            }
        }
        return biasMap
    }

    /**
     * Fast on-demand daily session builder respecting:
     * - User's custom [dailyScope] (50-on category/row overrides, review-only mode, weak/due focus, JLPT level)
     * - 6-phase 104-Hiragana-first curriculum gate + independent Katakana track (when scope is AUTO)
     * - Gentle/Standard memory pace
     * - Reading-Writing weak-bias auto-correction
     * - Kanji family network hints & celebratory Decodable Mini-Words
     */
    suspend fun buildDailySession(
        studyGoal: StudyGoal = StudyGoal.KANA_AND_N5,
        maxItems: Int = 12,
        dueOnly: Boolean = false,
        memoryPace: MemoryPace = MemoryPace.STANDARD,
        dailyScope: DailyStudyScope = DailyStudyScope(),
        seenRuleCards: Set<String> = emptySet(),
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<RecallItem> = withContext(Dispatchers.IO) {
        val allKana = contentDao.getAllKana()
        val statesMap = progressDao.getAllStates().associateBy { it.cardId }
        val kanaById = allKana.associateBy { it.stableId }
        val weakBiasMap = buildKanaWeakBiasMap()
        val kanjiIndex = getKanjiFamilyIndex()

        val distractorPool = HashMap<String, List<VocabEntity>>()
        suspend fun distractorsFor(vocab: VocabEntity): List<VocabEntity> {
            val pool = distractorPool.getOrPut(vocab.posCode) {
                contentDao.getRandomDistractorsByPos(vocab.posCode, 40)
            }
            return pool.filter { it.stableId != vocab.stableId }.shuffled().take(12)
        }

        // ==================== CUSTOM SCOPE BRANCHES ====================
        val preset = dailyScope.preset

        // Custom Branch A: Specific Kana Category & Optional Row Groups (e.g. "平假名清音 · あ/か/さ行")
        if (preset.isKanaScope) {
            val isKata = preset.useKatakana
            val cat = preset.kanaCategory
            val rows = dailyScope.selectedRowGroups
            val scopedPool = allKana
                .filter { k ->
                    (cat == null || k.category == cat) &&
                        (rows.isEmpty() || k.rowGroup in rows)
                }
                .sortedWith(compareBy({ KanaPacingPlanner.categoryRank(it.category) }, { it.sortOrder }))

            if (scopedPool.isEmpty()) return@withContext emptyList()

            fun trackId(k: KanaEntity): String = if (isKata) KanaPacingPlanner.kataCardId(k.stableId) else k.stableId
            val cardType = if (isKata) "KANA_KATA" else "KANA"

            val dueInScope = scopedPool
                .filter { k -> (statesMap[trackId(k)]?.dueEpochMs ?: 0L) in 1..nowEpochMs }
                .sortedBy { statesMap[trackId(it)]?.dueEpochMs ?: Long.MAX_VALUE }
            val seenNotDueInScope = scopedPool
                .filter { k ->
                    val st = statesMap[trackId(k)]
                    st != null && st.dueEpochMs !in 1..nowEpochMs
                }
                .sortedWith(
                    compareByDescending<KanaEntity> { statesMap[trackId(it)]?.lapses ?: 0 }
                        .thenBy { statesMap[trackId(it)]?.stability ?: 0.0 }
                        .thenBy { it.sortOrder }
                )
            val unseenInScope = scopedPool.filter { trackId(it) !in statesMap }

            val pickedReviews = mutableListOf<RecallItem>()
            val pickedNews = mutableListOf<RecallItem>()
            val newCap = if (dueOnly || dailyScope.reviewOnlyNoNew) 0 else if (memoryPace == MemoryPace.GENTLE) 3 else 5

            // When daily target is already met and user is clearing remaining due cards in this scope,
            // serve ONLY due cards in scope so finishing them immediately hits 100%!
            if (dueOnly && dueInScope.isNotEmpty()) {
                return@withContext dueInScope.take(maxItems).map { kana ->
                    val cid = trackId(kana)
                    val domainCard = statesMap[cid]?.toDomain() ?: FsrsCard(cardId = cid, cardType = cardType)
                    recallEngine.buildKanaQuestion(
                        target = kana,
                        allKana = allKana,
                        fsrsCard = domainCard,
                        useKatakana = isKata,
                        weakBias = weakBiasMap[cid] ?: KanaWeakBias.NONE
                    )
                }
            }

            // If user explicitly picked "只巩固不加新" and has seen items, ONLY review/consolidate them!
            val reviewCandidates = dueInScope + seenNotDueInScope
            val reviewCap = if (newCap == 0 || unseenInScope.isEmpty()) {
                maxItems
            } else {
                DailyQueueMixer.computeReviewCap(maxItems, hasAvailableNewCards = true)
            }

            // When re-drilling already-seen kana from a custom scope, ensure rich variety across L1/L2/L3/L4!
            reviewCandidates.take(reviewCap).forEachIndexed { idx, kana ->
                val cid = trackId(kana)
                val domainCard = statesMap[cid]?.toDomain() ?: FsrsCard(cardId = cid, cardType = cardType)
                val bias = weakBiasMap[cid] ?: KanaWeakBias.NONE
                val forced = if (bias == KanaWeakBias.NONE && domainCard.reps >= 1 && dailyScope.reviewOnlyNoNew) {
                    when (idx % 4) {
                        0 -> RecallMode.L1_KANA_CHOICE
                        1 -> RecallMode.L1_KANA_READING_CHOICE
                        2 -> RecallMode.L3_KANA_BLIND_WRITE
                        else -> RecallMode.L4_KANA_CONFUSABLE_DRILL
                    }
                } else null
                pickedReviews += recallEngine.buildKanaQuestion(
                    target = kana,
                    allKana = allKana,
                    fsrsCard = domainCard,
                    useKatakana = isKata,
                    forcedMode = forced,
                    weakBias = bias
                )
            }

            var remaining = (maxItems - pickedReviews.size).coerceAtLeast(0)
            // Graceful fallback: if user selected a completely unseen scope with reviewOnlyNoNew, introduce from it rather than empty screen
            val effectiveNewCap = if (pickedReviews.isEmpty() && unseenInScope.isNotEmpty()) {
                minOf(remaining, if (memoryPace == MemoryPace.GENTLE) 3 else 5)
            } else {
                minOf(remaining, newCap)
            }
            for (kana in unseenInScope.take(effectiveNewCap)) {
                val cid = trackId(kana)
                val fresh = FsrsCard(cardId = cid, cardType = cardType)
                pickedNews += recallEngine.buildKanaQuestion(
                    target = kana,
                    allKana = allKana,
                    fsrsCard = fresh,
                    useKatakana = isKata
                )
                remaining--
            }

            // Top up with remaining reviewCandidates if slots remain
            if (remaining > 0) {
                val usedIds = (pickedReviews.map { it.cardId } + pickedNews.map { it.cardId }).toHashSet()
                for (kana in reviewCandidates.filter { trackId(it) !in usedIds }.take(remaining)) {
                    val cid = trackId(kana)
                    val domainCard = statesMap[cid]?.toDomain() ?: continue
                    pickedReviews += recallEngine.buildKanaQuestion(
                        target = kana,
                        allKana = allKana,
                        fsrsCard = domainCard,
                        useKatakana = isKata,
                        weakBias = weakBiasMap[cid] ?: KanaWeakBias.NONE
                    )
                }
            }

            val result = DailyQueueMixer.interleave(pickedReviews, pickedNews).toMutableList()
            if (!isKata) {
                val knownHira = (allKana.filter { it.stableId in statesMap } + scopedPool).map { it.hiragana }.toHashSet()
                val focusChars = scopedPool.map { it.hiragana }.toHashSet()
                result += DecodableMiniWordBank.buildMiniWordItems(knownHira, focusChars, limit = 2)
            }
            return@withContext result
        }

        // Custom Branch B: Strictly DUE_ONLY (clear overdue reviews with zero new cards)
        if (preset == DailyScopePreset.DUE_ONLY) {
            val dueStates = statesMap.values
                .filter { it.dueEpochMs in 1..nowEpochMs }
                .sortedBy { it.dueEpochMs }
                .take(maxItems)
            if (dueStates.isEmpty()) return@withContext emptyList()

            val dueVocabIds = dueStates.filter { it.cardType == "VOCAB" }.map { it.cardId }
            val dueVocabMap = if (dueVocabIds.isNotEmpty()) {
                contentDao.getVocabByIds(dueVocabIds).associateBy { it.stableId }
            } else emptyMap()

            val out = mutableListOf<RecallItem>()
            for (st in dueStates) {
                val card = st.toDomain()
                if (st.cardType == "KANA" || st.cardType == "KANA_KATA") {
                    val isKata = st.cardType == "KANA_KATA" || KanaPacingPlanner.isKatakanaCardId(st.cardId)
                    val kana = kanaById[KanaPacingPlanner.baseKanaId(st.cardId)] ?: continue
                    out += recallEngine.buildKanaQuestion(kana, allKana, card, useKatakana = isKata, weakBias = weakBiasMap[st.cardId] ?: KanaWeakBias.NONE)
                } else {
                    val vocab = dueVocabMap[st.cardId] ?: continue
                    out += recallEngine.buildVocabQuestion(vocab, distractorsFor(vocab), card, kanjiFamilyHints = KanjiFamilyResolver.resolveHints(vocab, kanjiIndex))
                }
            }
            return@withContext out
        }

        // Custom Branch C: WEAK_ONLY (weak/lapsed Kana + weak Vocab)
        if (preset == DailyScopePreset.WEAK_ONLY) {
            val weakKanaStates = statesMap.values
                .filter { (it.cardType == "KANA" || it.cardType == "KANA_KATA") && (it.lapses >= 1 || (it.reps >= 1 && it.stability < 3.0)) }
                .sortedWith(compareByDescending<FsrsCardEntity> { it.lapses }.thenBy { it.stability })
            val weakVocabIds = WeakWordsSelector.selectWeakVocabIds(statesMap.values.toList())
            val weakVocabMap = if (weakVocabIds.isNotEmpty()) {
                contentDao.getVocabByIds(weakVocabIds.take(maxItems)).associateBy { it.stableId }
            } else emptyMap()

            val items = mutableListOf<RecallItem>()
            for (st in weakKanaStates) {
                if (items.size >= maxItems) break
                val isKata = st.cardType == "KANA_KATA" || KanaPacingPlanner.isKatakanaCardId(st.cardId)
                val kana = kanaById[KanaPacingPlanner.baseKanaId(st.cardId)] ?: continue
                items += recallEngine.buildKanaQuestion(
                    target = kana,
                    allKana = allKana,
                    fsrsCard = st.toDomain(),
                    useKatakana = isKata,
                    weakBias = weakBiasMap[st.cardId] ?: KanaWeakBias.NONE
                )
            }
            for (vid in weakVocabIds) {
                if (items.size >= maxItems) break
                val vocab = weakVocabMap[vid] ?: continue
                val card = statesMap[vid]?.toDomain() ?: continue
                items += recallEngine.buildVocabQuestion(
                    target = vocab,
                    allVocab = distractorsFor(vocab),
                    fsrsCard = card,
                    kanjiFamilyHints = KanjiFamilyResolver.resolveHints(vocab, kanjiIndex)
                )
            }
            return@withContext items
        }

        // Custom Branch D: Direct JLPT Level Vocab (N5..N1)
        if (preset.jlptLevel != null) {
            val levelVocab = contentDao.getVocabByJlptLevel(preset.jlptLevel)
            if (levelVocab.isEmpty()) return@withContext emptyList()
            val dueVocab = levelVocab
                .filter { (statesMap[it.stableId]?.dueEpochMs ?: 0L) in 1..nowEpochMs }
                .sortedBy { statesMap[it.stableId]?.dueEpochMs ?: Long.MAX_VALUE }
            val seenWeakVocab = levelVocab
                .filter {
                    val st = statesMap[it.stableId]
                    st != null && st.dueEpochMs !in 1..nowEpochMs
                }
                .sortedBy { statesMap[it.stableId]?.stability ?: 0.0 }
            val unseenVocab = levelVocab.filter { it.stableId !in statesMap }

            if (dueOnly && dueVocab.isNotEmpty()) {
                return@withContext dueVocab.take(maxItems).mapNotNull { vocab ->
                    val card = statesMap[vocab.stableId]?.toDomain() ?: return@mapNotNull null
                    recallEngine.buildVocabQuestion(vocab, distractorsFor(vocab), card, kanjiFamilyHints = KanjiFamilyResolver.resolveHints(vocab, kanjiIndex))
                }
            }

            val newCap = if (dailyScope.reviewOnlyNoNew) 0 else if (memoryPace == MemoryPace.GENTLE) memoryPace.maxNewVocabPerRound else maxItems
            val reviewPool = dueVocab + if (dailyScope.reviewOnlyNoNew) seenWeakVocab else emptyList()
            val reviewCap = if (newCap == 0 || unseenVocab.isEmpty()) maxItems else DailyQueueMixer.computeReviewCap(maxItems, hasAvailableNewCards = true)

            val reviews = reviewPool.take(reviewCap).mapNotNull { vocab ->
                val card = statesMap[vocab.stableId]?.toDomain() ?: return@mapNotNull null
                recallEngine.buildVocabQuestion(vocab, distractorsFor(vocab), card, kanjiFamilyHints = KanjiFamilyResolver.resolveHints(vocab, kanjiIndex))
            }
            val remaining = (maxItems - reviews.size).coerceAtLeast(0)
            val effectiveNew = if (reviews.isEmpty() && unseenVocab.isNotEmpty()) minOf(remaining, 4) else minOf(remaining, newCap)
            val news = unseenVocab.take(effectiveNew).map { vocab ->
                recallEngine.buildVocabQuestion(
                    target = vocab,
                    allVocab = distractorsFor(vocab),
                    fsrsCard = FsrsCard(cardId = vocab.stableId, cardType = "VOCAB"),
                    forcedMode = RecallMode.VOCAB_INTRO,
                    kanjiFamilyHints = KanjiFamilyResolver.resolveHints(vocab, kanjiIndex)
                )
            }
            return@withContext DailyQueueMixer.interleave(reviews, news)
        }

        // ==================== DEFAULT AUTO CURRICULUM BRANCH ====================
        val targetJlpt = studyGoal.jlptLevel ?: 5
        val levelVocabCandidates = contentDao.getVocabByJlptLevel(targetJlpt).ifEmpty {
            contentDao.getStarterVocab(limit = 400)
        }

        val kanaPlan: KanaPacingPlan? = if (studyGoal == StudyGoal.KANA_AND_N5) {
            val snapshot = computeKanaMasterySnapshot(allKana, statesMap)
            KanaPacingPlanner.plan(snapshot, gentlePace = memoryPace == MemoryPace.GENTLE)
        } else null

        val allowKatakanaVocab = kanaPlan?.allowKatakanaVocab ?: true
        val unseenVocabCandidates = if (dailyScope.reviewOnlyNoNew) {
            emptyList()
        } else {
            levelVocabCandidates.filter { vocab ->
                vocab.stableId !in statesMap &&
                    (allowKatakanaVocab || (!KanaPacingPlanner.containsKatakana(vocab.kanji) && !KanaPacingPlanner.containsKatakana(vocab.reading)))
            }
        }

        // Strictly respect the current phase category so Dakuon/Youon NEVER leak prematurely during SEION!
        val unseenKanaCandidates: List<Pair<KanaEntity, Boolean>> = if (!dailyScope.reviewOnlyNoNew && kanaPlan != null && kanaPlan.newKanaQuota > 0) {
            val isKata = kanaPlan.targetKatakana
            val allowedCategory = kanaPlan.targetKanaCategory
            allKana
                .filter { kana ->
                    val targetId = if (isKata) KanaPacingPlanner.kataCardId(kana.stableId) else kana.stableId
                    targetId !in statesMap &&
                        (allowedCategory == null || kana.category == allowedCategory) &&
                        (!isKata || allowedCategory != null || kana.category != "SEION")
                }
                .sortedWith(compareBy({ KanaPacingPlanner.categoryRank(it.category) }, { it.sortOrder }))
                .take(kanaPlan.newKanaQuota)
                .map { it to isKata }
        } else emptyList()

        val isPureHiraganaFocus = kanaPlan?.isPureHiraganaPhase == true
        val newVocabQuota = when {
            dailyScope.reviewOnlyNoNew -> 0
            kanaPlan != null -> kanaPlan.newVocabQuota
            memoryPace == MemoryPace.GENTLE -> memoryPace.maxNewVocabPerRound
            else -> Int.MAX_VALUE
        }
        val hasAvailableNewCards = unseenKanaCandidates.isNotEmpty() ||
            (newVocabQuota > 0 && unseenVocabCandidates.isNotEmpty())

        // 0. Optional 5-second rule micro-card once at phase transition
        val ruleCard: RecallItem? = if (!dueOnly && kanaPlan != null) {
            val ruleId = when (kanaPlan.phase) {
                KanaPacingPlan.Phase.HIRA_DAKUON -> "DAKUON_RULE"
                KanaPacingPlan.Phase.HIRA_YOUON -> "YOUON_RULE"
                KanaPacingPlan.Phase.VOCAB_AND_KATA_SEION -> "SOKUON_CHOON_RULE"
                else -> null
            }
            if (ruleId != null && ruleId !in seenRuleCards) recallEngine.buildRuleMicroCard(ruleId) else null
        } else null

        // 1. Due reviews first — ALWAYS include ALL due cards (KANA, KANA_KATA, and existing VOCAB)
        // so overdue cards can never be starved or stuck at 99%!
        val reviewCap = if (dueOnly) maxItems else DailyQueueMixer.computeReviewCap(maxItems, hasAvailableNewCards)
        val allDueStates = statesMap.values
            .filter { it.dueEpochMs in 1..nowEpochMs }
            .sortedBy { it.dueEpochMs }

        val dueVocabIds = allDueStates.filter { it.cardType == "VOCAB" }.map { it.cardId }
        val dueVocabMap = if (dueVocabIds.isNotEmpty()) {
            contentDao.getVocabByIds(dueVocabIds).associateBy { it.stableId }
        } else emptyMap()

        val reviewItems = mutableListOf<RecallItem>()
        for (state in allDueStates) {
            if (reviewItems.size >= reviewCap) break
            val domainCard = state.toDomain()
            if (state.cardType == "KANA" || state.cardType == "KANA_KATA") {
                val isKata = state.cardType == "KANA_KATA" || KanaPacingPlanner.isKatakanaCardId(state.cardId)
                val kana = kanaById[KanaPacingPlanner.baseKanaId(state.cardId)] ?: continue
                reviewItems += recallEngine.buildKanaQuestion(
                    target = kana,
                    allKana = allKana,
                    fsrsCard = domainCard,
                    useKatakana = isKata,
                    weakBias = weakBiasMap[state.cardId] ?: KanaWeakBias.NONE
                )
            } else {
                val vocab = dueVocabMap[state.cardId] ?: continue
                reviewItems += recallEngine.buildVocabQuestion(
                    target = vocab,
                    allVocab = distractorsFor(vocab),
                    fsrsCard = domainCard,
                    kanjiFamilyHints = KanjiFamilyResolver.resolveHints(vocab, kanjiIndex)
                )
            }
        }

        if (dueOnly && reviewItems.isNotEmpty()) {
            return@withContext reviewItems
        }

        // 2. Fill remaining slots with new kana & new vocab (respecting pace caps)
        val newItems = mutableListOf<RecallItem>()
        var remaining = (maxItems - reviewItems.size).coerceAtLeast(0)

        for ((kana, isKata) in unseenKanaCandidates) {
            if (remaining <= 0) break
            val cardId = if (isKata) KanaPacingPlanner.kataCardId(kana.stableId) else kana.stableId
            val cardType = if (isKata) "KANA_KATA" else "KANA"
            val freshCard = FsrsCard(cardId = cardId, cardType = cardType)
            newItems += recallEngine.buildKanaQuestion(
                target = kana,
                allKana = allKana,
                fsrsCard = freshCard,
                useKatakana = isKata
            )
            remaining--
        }

        // Review-ahead during pure Hiragana phase if queue is still thin (prioritize weakest active-category Hiragana)
        if (isPureHiraganaFocus && remaining > 0) {
            val queuedIds = (reviewItems.map { it.cardId } + newItems.map { it.cardId }).toHashSet()
            val targetCat = kanaPlan?.targetKanaCategory
            val refreshKana = allKana
                .filter {
                    it.stableId in statesMap &&
                        it.stableId !in queuedIds &&
                        (targetCat == null || KanaPacingPlanner.categoryRank(it.category) <= KanaPacingPlanner.categoryRank(targetCat))
                }
                .sortedWith(
                    compareBy<KanaEntity>({ statesMap[it.stableId]?.stability ?: 0.0 }, { KanaPacingPlanner.categoryRank(it.category) })
                )
                .take(remaining)
            for (kana in refreshKana) {
                val card = statesMap[kana.stableId]?.toDomain() ?: continue
                reviewItems += recallEngine.buildKanaQuestion(
                    target = kana,
                    allKana = allKana,
                    fsrsCard = card,
                    useKatakana = false,
                    weakBias = weakBiasMap[kana.stableId] ?: KanaWeakBias.NONE
                )
                remaining--
            }
        }

        if (remaining > 0 && newVocabQuota > 0) {
            val vocabCap = minOf(remaining, newVocabQuota)
            val pickedVocab = unseenVocabCandidates.take(vocabCap)
            for (vocab in pickedVocab) {
                val freshCard = FsrsCard(cardId = vocab.stableId, cardType = "VOCAB")
                newItems += recallEngine.buildVocabQuestion(
                    target = vocab,
                    allVocab = distractorsFor(vocab),
                    fsrsCard = freshCard,
                    forcedMode = RecallMode.VOCAB_INTRO,
                    kanjiFamilyHints = KanjiFamilyResolver.resolveHints(vocab, kanjiIndex)
                )
                remaining--
            }
        }

        // Top up remaining slots with additional overdue reviews if available
        if (remaining > 0) {
            val queuedIds = (reviewItems.map { it.cardId } + newItems.map { it.cardId }).toHashSet()
            val extraDue = allDueStates
                .filter { it.cardId !in queuedIds }
                .take(remaining)
            for (state in extraDue) {
                val domainCard = state.toDomain()
                if (state.cardType == "KANA" || state.cardType == "KANA_KATA") {
                    val isKata = state.cardType == "KANA_KATA" || KanaPacingPlanner.isKatakanaCardId(state.cardId)
                    val kana = kanaById[KanaPacingPlanner.baseKanaId(state.cardId)] ?: continue
                    reviewItems += recallEngine.buildKanaQuestion(
                        target = kana,
                        allKana = allKana,
                        fsrsCard = domainCard,
                        useKatakana = isKata,
                        weakBias = weakBiasMap[state.cardId] ?: KanaWeakBias.NONE
                    )
                } else {
                    val vocab = dueVocabMap[state.cardId] ?: continue
                    reviewItems += recallEngine.buildVocabQuestion(
                        target = vocab,
                        allVocab = distractorsFor(vocab),
                        fsrsCard = domainCard,
                        kanjiFamilyHints = KanjiFamilyResolver.resolveHints(vocab, kanjiIndex)
                    )
                }
                remaining--
            }
        }

        // If user enabled "仅巩固不加新" in AUTO mode and queue still has slots, pull weakest already-studied cards
        if (dailyScope.reviewOnlyNoNew && remaining > 0) {
            val queuedIds = (reviewItems.map { it.cardId } + newItems.map { it.cardId }).toHashSet()
            val weakestStudied = statesMap.values
                .filter { it.cardId !in queuedIds && it.reps > 0 }
                .sortedWith(compareByDescending<FsrsCardEntity> { it.lapses }.thenBy { it.stability })
                .take(remaining)
            val weakVocabIds = weakestStudied.filter { it.cardType == "VOCAB" }.map { it.cardId }
            val weakVocabMap = if (weakVocabIds.isNotEmpty()) {
                contentDao.getVocabByIds(weakVocabIds).associateBy { it.stableId }
            } else emptyMap()
            for (st in weakestStudied) {
                val card = st.toDomain()
                if (st.cardType == "KANA" || st.cardType == "KANA_KATA") {
                    val isKata = st.cardType == "KANA_KATA" || KanaPacingPlanner.isKatakanaCardId(st.cardId)
                    val kana = kanaById[KanaPacingPlanner.baseKanaId(st.cardId)] ?: continue
                    reviewItems += recallEngine.buildKanaQuestion(
                        target = kana,
                        allKana = allKana,
                        fsrsCard = card,
                        useKatakana = isKata,
                        weakBias = weakBiasMap[st.cardId] ?: KanaWeakBias.NONE
                    )
                } else {
                    val vocab = weakVocabMap[st.cardId] ?: continue
                    reviewItems += recallEngine.buildVocabQuestion(
                        target = vocab,
                        allVocab = distractorsFor(vocab),
                        fsrsCard = card,
                        kanjiFamilyHints = KanjiFamilyResolver.resolveHints(vocab, kanjiIndex)
                    )
                }
            }
        }

        val mixed = DailyQueueMixer.interleave(reviewItems, newItems).toMutableList()
        if (ruleCard != null) {
            mixed.add(0, ruleCard)
        }

        // 3. Append 1–2 joyful Decodable Mini-Words when learning Hiragana (real reading wins!)
        if (isPureHiraganaFocus) {
            val knownHira = allKana
                .filter { it.stableId in statesMap || unseenKanaCandidates.any { u -> !u.second && u.first.stableId == it.stableId } }
                .map { it.hiragana }
                .toHashSet()
            val focusChars = (
                unseenKanaCandidates.filter { !it.second }.map { it.first.hiragana } +
                    reviewItems.filter { it.cardType == "KANA" }.map { it.kanaHiragana }
                ).filter { it.isNotEmpty() }.toHashSet()
            mixed += DecodableMiniWordBank.buildMiniWordItems(knownHira, focusChars, limit = 2)
        }

        mixed
    }

    private var cachedLyricsAnalyzer: LyricsAnalyzer? = null

    suspend fun getLyricsAnalyzer(): LyricsAnalyzer = withContext(Dispatchers.Default) {
        cachedLyricsAnalyzer?.let { return@withContext it }
        val rows = withContext(Dispatchers.IO) { contentDao.getAllVocabLexiconRows() }
        val lite = rows.map {
            VocabLexiconLite(
                stableId = it.stableId,
                kanji = it.kanji,
                reading = it.reading,
                meaningZh = it.meaningZh,
                meaningEn = it.meaningEn,
                posCode = it.posCode,
                posLabel = it.posLabel,
                jlptLevel = it.jlptLevel,
                pitchAccent = it.pitchAccent
            )
        }
        LyricsAnalyzer(lite).also { cachedLyricsAnalyzer = it }
    }

    suspend fun getVocabById(stableId: String): VocabEntity? =
        withContext(Dispatchers.IO) { contentDao.getVocabById(stableId) }

    suspend fun getVocabByIds(ids: List<String>): List<VocabEntity> =
        withContext(Dispatchers.IO) {
            if (ids.isEmpty()) emptyList() else contentDao.getVocabByIds(ids)
        }

    suspend fun buildVocabIdsSession(
        vocabIds: List<String>,
        maxItems: Int = 20
    ): List<RecallItem> = withContext(Dispatchers.IO) {
        if (vocabIds.isEmpty()) return@withContext emptyList()
        val statesMap = progressDao.getAllStates().associateBy { it.cardId }
        val pool = contentDao.getVocabByIds(vocabIds)
            .sortedBy { statesMap[it.stableId]?.stability ?: -1.0 }
        buildVocabSessionFromPool(pool, statesMap, maxItems)
    }

    suspend fun buildBookmarkSession(
        bookmarkedIds: Set<String>,
        maxItems: Int = 20
    ): List<RecallItem> = withContext(Dispatchers.IO) {
        if (bookmarkedIds.isEmpty()) return@withContext emptyList()
        val statesMap = progressDao.getAllStates().associateBy { it.cardId }
        val pool = contentDao.getVocabByIds(bookmarkedIds.toList())
            .sortedBy { statesMap[it.stableId]?.stability ?: -1.0 }
        buildVocabSessionFromPool(pool, statesMap, maxItems)
    }

    suspend fun buildKanaQuizSession(
        category: String,
        useKatakana: Boolean,
        maxItems: Int = 8
    ): List<RecallItem> = withContext(Dispatchers.IO) {
        val allKana = contentDao.getAllKana()
        val statesMap = progressDao.getAllStates().associateBy { it.cardId }
        val weakBiasMap = buildKanaWeakBiasMap()
        val pool = allKana.filter { it.category == category }.ifEmpty { allKana }

        val picked = pool
            .sortedBy {
                val id = if (useKatakana) KanaPacingPlanner.kataCardId(it.stableId) else it.stableId
                statesMap[id]?.stability ?: -1.0
            }
            .take(maxItems)

        val items = picked.map { kana ->
            val cardId = if (useKatakana) KanaPacingPlanner.kataCardId(kana.stableId) else kana.stableId
            val cardType = if (useKatakana) "KANA_KATA" else "KANA"
            val card = statesMap[cardId]?.toDomain() ?: FsrsCard(cardId = cardId, cardType = cardType)
            recallEngine.buildKanaQuestion(
                target = kana,
                allKana = allKana,
                fsrsCard = card,
                useKatakana = useKatakana,
                weakBias = weakBiasMap[cardId] ?: KanaWeakBias.NONE
            )
        }.toMutableList()

        if (!useKatakana) {
            val knownHira = (allKana.filter { it.stableId in statesMap } + picked).map { it.hiragana }.toHashSet()
            val focusChars = picked.map { it.hiragana }.toHashSet()
            items += DecodableMiniWordBank.buildMiniWordItems(knownHira, focusChars, limit = 2)
        }
        items
    }

    /**
     * Builds a 30-second 6-card Confusable Triplet drill (e.g. ぬ/め/ね or シ/ツ/ソ).
     */
    suspend fun buildConfusableTripletSession(
        targetStableId: String,
        useKatakana: Boolean
    ): List<RecallItem> = withContext(Dispatchers.IO) {
        val allKana = contentDao.getAllKana()
        val target = allKana.firstOrNull { it.stableId == targetStableId } ?: return@withContext emptyList()
        recallEngine.buildConfusableTripletItems(target, allKana, useKatakana)
    }

    /**
     * Builds a 1-card blind-write verification session for a specific kana from PathScreen!
     */
    suspend fun buildSingleKanaWriteVerifySession(
        targetStableId: String,
        useKatakana: Boolean
    ): List<RecallItem> = withContext(Dispatchers.IO) {
        val allKana = contentDao.getAllKana()
        val target = allKana.firstOrNull { it.stableId == targetStableId } ?: return@withContext emptyList()
        val cardId = if (useKatakana) KanaPacingPlanner.kataCardId(target.stableId) else target.stableId
        val cardType = if (useKatakana) "KANA_KATA" else "KANA"
        val card = progressDao.getState(cardId)?.toDomain() ?: FsrsCard(cardId = cardId, cardType = cardType)
        listOf(
            recallEngine.buildKanaQuestion(
                target = target,
                allKana = allKana,
                fsrsCard = card,
                useKatakana = useKatakana,
                forcedMode = RecallMode.L3_KANA_BLIND_WRITE
            )
        )
    }

    suspend fun buildGroupSession(
        dimension: String,
        groupCode: String,
        maxItems: Int = 12
    ): List<RecallItem> = withContext(Dispatchers.IO) {
        val statesMap = progressDao.getAllStates().associateBy { it.cardId }
        val targetList = if (dimension == "CONTEXT") {
            contentDao.getVocabByContext(groupCode)
        } else {
            contentDao.getVocabByPos(groupCode)
        }.sortedBy { statesMap[it.stableId]?.stability ?: -1.0 }

        buildVocabSessionFromPool(targetList, statesMap, maxItems)
    }

    suspend fun buildJlptLevelSession(
        jlptLevel: Int,
        maxItems: Int = 12
    ): List<RecallItem> = withContext(Dispatchers.IO) {
        val statesMap = progressDao.getAllStates().associateBy { it.cardId }
        val levelList = contentDao.getVocabByJlptLevel(jlptLevel)
            .sortedBy { statesMap[it.stableId]?.stability ?: -1.0 }

        buildVocabSessionFromPool(levelList, statesMap, maxItems)
    }

    private suspend fun buildVocabSessionFromPool(
        pool: List<VocabEntity>,
        statesMap: Map<String, FsrsCardEntity>,
        maxItems: Int
    ): List<RecallItem> {
        val kanjiIndex = getKanjiFamilyIndex()
        val distractorCache = HashMap<String, List<VocabEntity>>()
        suspend fun distractorsFor(vocab: VocabEntity): List<VocabEntity> {
            return if (pool.size >= 12) {
                pool.filter { it.stableId != vocab.stableId }.shuffled().take(15)
            } else {
                distractorCache.getOrPut(vocab.posCode) {
                    contentDao.getRandomDistractorsByPos(vocab.posCode, 30)
                }.filter { it.stableId != vocab.stableId }.shuffled().take(12)
            }
        }
        return pool.take(maxItems).map { vocab ->
            val card = statesMap[vocab.stableId]?.toDomain()
                ?: FsrsCard(cardId = vocab.stableId, cardType = "VOCAB")
            val forced = if (card.state == CardLearningState.NEW || card.reps == 0) {
                RecallMode.VOCAB_INTRO
            } else {
                null
            }
            recallEngine.buildVocabQuestion(
                target = vocab,
                allVocab = distractorsFor(vocab),
                fsrsCard = card,
                forcedMode = forced,
                kanjiFamilyHints = KanjiFamilyResolver.resolveHints(vocab, kanjiIndex)
            )
        }
    }

    /**
     * Returns today's studied items (both Kana and Vocab, up to 10) for the 60-second Bedtime Recap.
     * Falls back to recent weak/learning cards if user hasn't reviewed yet today.
     */
    suspend fun getBedtimeRecapItems(limit: Int = 8): List<BedtimeRecapItem> = withContext(Dispatchers.IO) {
        val todayStart = startOfTodayEpochMs()
        val logs = progressDao.getRecentReviewLogs()
        val todayDistinct = logs
            .filter { it.reviewedAtEpochMs >= todayStart }
            .distinctBy { it.cardId }
            .take(limit)

        val targetLogs = if (todayDistinct.isNotEmpty()) {
            todayDistinct
        } else {
            logs.distinctBy { it.cardId }.take(limit)
        }

        val allKana = contentDao.getAllKana().associateBy { it.stableId }
        val vocabIds = targetLogs.filter { it.cardType == "VOCAB" }.map { it.cardId }
        val vocabMap = if (vocabIds.isNotEmpty()) {
            contentDao.getVocabByIds(vocabIds).associateBy { it.stableId }
        } else emptyMap()

        val result = mutableListOf<BedtimeRecapItem>()
        for (log in targetLogs) {
            if (log.cardType == "KANA" || log.cardType == "KANA_KATA") {
                val isKata = log.cardType == "KANA_KATA" || KanaPacingPlanner.isKatakanaCardId(log.cardId)
                val kana = allKana[KanaPacingPlanner.baseKanaId(log.cardId)] ?: continue
                val sym = if (isKata) kana.katakana else kana.hiragana
                result += BedtimeRecapItem(
                    cardId = log.cardId,
                    title = sym,
                    reading = "${kana.romaji} · ${kana.hiragana}/${kana.katakana}",
                    meaning = kana.sampleWord,
                    hint = kana.originMnemonic,
                    speakText = kana.hiragana,
                    tag = if (isKata) "片假名" else "平假名"
                )
            } else {
                val vocab = vocabMap[log.cardId] ?: continue
                result += BedtimeRecapItem(
                    cardId = vocab.stableId,
                    title = vocab.kanji.ifBlank { vocab.reading },
                    reading = vocab.reading,
                    meaning = vocab.displayMeaning,
                    hint = vocab.memoryTip,
                    speakText = vocab.reading,
                    tag = "N${vocab.jlptLevel} · ${vocab.posLabel}"
                )
            }
        }
        result
    }

    /**
     * Targeted "Today New + Weak Words" focus playlist (5–10 items) for low-effort audio brainwashing!
     * During pure-Hiragana phase when no vocab has been studied yet, synthesizes clean audio cards
     * from today's studied/in-flight Kana & their real sample words!
     */
    suspend fun getTodayFocusRadioVocab(limit: Int = 10): List<VocabEntity> = withContext(Dispatchers.IO) {
        val todayStart = startOfTodayEpochMs()
        val logs = progressDao.getRecentReviewLogs()
        val todayVocabIds = logs
            .filter { it.reviewedAtEpochMs >= todayStart && it.cardType == "VOCAB" }
            .map { it.cardId }
            .distinct()
            .take(limit)
        val weakIds = WeakWordsSelector.selectWeakVocabIds(progressDao.getAllStates())
            .filter { it !in todayVocabIds }
            .take((limit - todayVocabIds.size).coerceAtLeast(0))

        val combinedIds = (todayVocabIds + weakIds).distinct().take(limit)
        if (combinedIds.isNotEmpty()) {
            val map = contentDao.getVocabByIds(combinedIds).associateBy { it.stableId }
            return@withContext combinedIds.mapNotNull { map[it] }
        }

        // Beginner fallback: play today's studied Kana + sample words so AudioRadio is immediately helpful!
        val allKana = contentDao.getAllKana()
        val kanaMap = allKana.associateBy { it.stableId }
        val todayKanaIds = logs
            .filter { it.reviewedAtEpochMs >= todayStart && (it.cardType == "KANA" || it.cardType == "KANA_KATA") }
            .map { KanaPacingPlanner.baseKanaId(it.cardId) }
            .distinct()
            .take(limit)
        val focusKana = if (todayKanaIds.isNotEmpty()) {
            todayKanaIds.mapNotNull { kanaMap[it] }
        } else {
            allKana.take(8)
        }
        focusKana.map { k ->
            val sampleSpeak = k.sampleWord.split(" ", "(", "（", "·").firstOrNull()?.trim().orEmpty()
            VocabEntity(
                stableId = k.stableId,
                kanji = "${k.hiragana} / ${k.katakana}",
                reading = k.hiragana,
                romaji = k.romaji,
                meaningZh = "罗马音 ${k.romaji} · ${k.sampleWord}",
                meaningEn = k.romaji,
                posCode = "KANA",
                posLabel = k.rowGroup,
                contextCode = "kana",
                contextLabel = "五十音",
                jlptLevel = 5,
                pitchAccent = null,
                conjugationsPipe = "",
                exampleJa = sampleSpeak.ifBlank { k.hiragana },
                exampleCloze = "",
                exampleZh = k.originMnemonic,
                memoryTip = k.originMnemonic
            )
        }
    }

    suspend fun recordReview(
        item: RecallItem,
        rating: ReviewRating,
        targetRetention: Double,
        nowEpochMs: Long = System.currentTimeMillis()
    ): ReviewRecordReceipt = withContext(Dispatchers.IO) {
        val previousEntity = progressDao.getState(item.cardId)
        val currentState = previousEntity?.toDomain() ?: item.fsrsCard
        val option = fsrsScheduler.schedule(currentState, rating, nowEpochMs, targetRetention)
        progressDao.upsertState(FsrsCardEntity.fromDomain(option.updatedCard))
        val logId = progressDao.insertReviewLog(
            ReviewLogEntity(
                cardId = item.cardId,
                cardType = item.cardType,
                rating = rating.value,
                recallMode = item.mode.name,
                stabilityAfter = option.updatedCard.stability,
                difficultyAfter = option.updatedCard.difficulty,
                reviewedAtEpochMs = nowEpochMs
            )
        )
        ReviewRecordReceipt(
            cardId = item.cardId,
            previousEntity = previousEntity,
            insertedLogId = logId,
            option = option
        )
    }

    suspend fun undoReview(receipt: ReviewRecordReceipt) = withContext(Dispatchers.IO) {
        if (receipt.previousEntity != null) {
            progressDao.upsertState(receipt.previousEntity)
        } else {
            progressDao.deleteState(receipt.cardId)
        }
        if (receipt.insertedLogId > 0L) {
            progressDao.deleteReviewLog(receipt.insertedLogId)
        }
    }

    suspend fun toggleKanaQuickMaster(
        stableId: String,
        useKatakana: Boolean = false,
        nowEpochMs: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        val cardId = if (useKatakana) KanaPacingPlanner.kataCardId(stableId) else stableId
        val cardType = if (useKatakana) "KANA_KATA" else "KANA"
        val existing = progressDao.getState(cardId)?.toDomain()
        val updated = if (existing != null && KanaPacingPlanner.isMastered(existing.stability)) {
            existing.copy(
                state = CardLearningState.RELEARNING,
                stability = 1.0,
                dueEpochMs = nowEpochMs
            )
        } else {
            FsrsCard(
                cardId = cardId,
                cardType = cardType,
                state = CardLearningState.REVIEW,
                stability = 14.0,
                difficulty = 3.5,
                scheduledDays = 14.0,
                reps = (existing?.reps ?: 0) + 1,
                lastReviewEpochMs = nowEpochMs,
                dueEpochMs = nowEpochMs + 14L * 86_400_000L
            )
        }
        progressDao.upsertState(FsrsCardEntity.fromDomain(updated))
    }

    suspend fun exportBackupJson(
        settings: UserSettings,
        bookmarks: Set<String>,
        memoryNotes: Map<String, String> = emptyMap()
    ): String = withContext(Dispatchers.IO) {
        val states = progressDao.getAllStates()
        val logs = progressDao.getRecentReviewLogs()

        val root = JSONObject().apply {
            put("app", "Kotoba")
            put("backupVersion", 2)
            put("exportedAtEpochMs", System.currentTimeMillis())
            put("settings", JSONObject().apply {
                put("themeSeed", settings.themeSeed.name)
                put("targetRetention", settings.targetRetention)
                put("dailyNewLimit", settings.dailyNewLimit)
                put("studyGoal", settings.studyGoal.name)
                put("darkMode", settings.darkMode.name)
                put("autoSpeak", settings.autoSpeak)
                put("slowSpeechDefault", settings.slowSpeechDefault)
                put("preferOnlineAudio", settings.preferOnlineAudio)
                put("selectedSealId", settings.selectedSealId)
                put("memoryPace", settings.memoryPace.name)
            })
            put("bookmarks", JSONArray(bookmarks.toList()))
            put("memoryNotes", JSONObject().apply {
                memoryNotes.forEach { (k, v) -> put(k, v) }
            })
            put("fsrsStates", JSONArray().apply {
                states.forEach { s ->
                    put(JSONObject().apply {
                        put("cardId", s.cardId)
                        put("cardType", s.cardType)
                        put("state", s.state)
                        put("stability", s.stability)
                        put("difficulty", s.difficulty)
                        put("elapsedDays", s.elapsedDays)
                        put("scheduledDays", s.scheduledDays)
                        put("reps", s.reps)
                        put("lapses", s.lapses)
                        put("lastReviewEpochMs", s.lastReviewEpochMs)
                        put("dueEpochMs", s.dueEpochMs)
                    })
                }
            })
            put("reviewLogs", JSONArray().apply {
                logs.forEach { l ->
                    put(JSONObject().apply {
                        put("cardId", l.cardId)
                        put("cardType", l.cardType)
                        put("rating", l.rating)
                        put("recallMode", l.recallMode)
                        put("stabilityAfter", l.stabilityAfter)
                        put("difficultyAfter", l.difficultyAfter)
                        put("reviewedAtEpochMs", l.reviewedAtEpochMs)
                    })
                }
            })
        }
        root.toString(2)
    }

    suspend fun importBackupJson(
        jsonText: String,
        preferencesStore: UserPreferencesStore
    ): BackupImportResult = withContext(Dispatchers.IO) {
        val root = JSONObject(jsonText)

        root.optJSONObject("settings")?.let { s ->
            val current = preferencesStore.settings.value
            val imported = UserSettings(
                themeSeed = KotobaThemeSeed.entries.firstOrNull { it.name == s.optString("themeSeed") } ?: current.themeSeed,
                targetRetention = s.optDouble("targetRetention", current.targetRetention).coerceIn(0.80, 0.96),
                dailyNewLimit = s.optInt("dailyNewLimit", current.dailyNewLimit).coerceIn(5, 40),
                studyGoal = StudyGoal.entries.firstOrNull { it.name == s.optString("studyGoal") } ?: current.studyGoal,
                darkMode = DarkModeOption.entries.firstOrNull { it.name == s.optString("darkMode") } ?: current.darkMode,
                autoSpeak = s.optBoolean("autoSpeak", current.autoSpeak),
                slowSpeechDefault = s.optBoolean("slowSpeechDefault", current.slowSpeechDefault),
                preferOnlineAudio = s.optBoolean("preferOnlineAudio", current.preferOnlineAudio),
                selectedSealId = s.optString("selectedSealId", current.selectedSealId).ifBlank { current.selectedSealId },
                memoryPace = MemoryPace.entries.firstOrNull { it.name == s.optString("memoryPace") } ?: current.memoryPace
            )
            preferencesStore.applyImportedSettings(imported)
        }

        var bookmarksRestored = 0
        root.optJSONArray("bookmarks")?.let { arr ->
            val ids = mutableSetOf<String>()
            for (i in 0 until arr.length()) {
                val id = arr.optString(i)
                if (id.isNotBlank()) ids += id
            }
            preferencesStore.replaceBookmarks(ids)
            bookmarksRestored = ids.size
        }

        root.optJSONObject("memoryNotes")?.let { notesObj ->
            val map = LinkedHashMap<String, String>()
            val keys = notesObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = notesObj.optString(k)
                if (k.isNotBlank() && v.isNotBlank()) map[k] = v
            }
            preferencesStore.replaceMemoryNotes(map)
        }

        val stateEntities = mutableListOf<FsrsCardEntity>()
        root.optJSONArray("fsrsStates")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val cardId = o.optString("cardId")
                if (cardId.isBlank()) continue
                stateEntities += FsrsCardEntity(
                    cardId = cardId,
                    cardType = o.optString("cardType", "VOCAB"),
                    state = o.optInt("state", 0),
                    stability = o.optDouble("stability", 0.0),
                    difficulty = o.optDouble("difficulty", 0.0),
                    elapsedDays = o.optDouble("elapsedDays", 0.0),
                    scheduledDays = o.optDouble("scheduledDays", 0.0),
                    reps = o.optInt("reps", 0),
                    lapses = o.optInt("lapses", 0),
                    lastReviewEpochMs = o.optLong("lastReviewEpochMs", 0L),
                    dueEpochMs = o.optLong("dueEpochMs", 0L)
                )
            }
        }
        if (stateEntities.isNotEmpty()) {
            progressDao.upsertStates(stateEntities)
        }

        val existingLogKeys = progressDao.getRecentReviewLogs()
            .map { "${it.cardId}_${it.reviewedAtEpochMs}" }
            .toHashSet()
        val newLogs = mutableListOf<ReviewLogEntity>()
        root.optJSONArray("reviewLogs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val cardId = o.optString("cardId")
                val ts = o.optLong("reviewedAtEpochMs", 0L)
                if (cardId.isBlank() || ts <= 0L) continue
                if ("${cardId}_$ts" !in existingLogKeys) {
                    newLogs += ReviewLogEntity(
                        cardId = cardId,
                        cardType = o.optString("cardType", "VOCAB"),
                        rating = o.optInt("rating", 3),
                        recallMode = o.optString("recallMode", "L1_WORD_RECOGNITION"),
                        stabilityAfter = o.optDouble("stabilityAfter", 1.0),
                        difficultyAfter = o.optDouble("difficultyAfter", 5.0),
                        reviewedAtEpochMs = ts
                    )
                }
            }
        }
        if (newLogs.isNotEmpty()) {
            progressDao.insertReviewLogs(newLogs)
        }
        runStorageMaintenance()

        BackupImportResult(
            cardsRestored = stateEntities.size,
            logsRestored = newLogs.size,
            bookmarksRestored = bookmarksRestored
        )
    }

    suspend fun getConjugatableVocab(): List<VocabEntity> = withContext(Dispatchers.IO) {
        contentDao.getConjugatableVocab()
    }

    suspend fun getRecentStudiedVocab(limit: Int = 40): List<VocabEntity> = withContext(Dispatchers.IO) {
        val recentIds = progressDao.getRecentReviewLogs()
            .asSequence()
            .filter { it.cardType == "VOCAB" }
            .map { it.cardId }
            .distinct()
            .take(limit)
            .toList()
        if (recentIds.isEmpty()) return@withContext contentDao.getVocabByJlptLevel(5).take(limit)
        val map = contentDao.getVocabByIds(recentIds).associateBy { it.stableId }
        recentIds.mapNotNull { map[it] }
    }

    suspend fun recordFlashcardSwipe(
        vocab: VocabEntity,
        remembered: Boolean,
        targetRetention: Double
    ) = withContext(Dispatchers.IO) {
        val existing = progressDao.getState(vocab.stableId)
        val currentCard = existing?.toDomain() ?: FsrsCard(cardId = vocab.stableId, cardType = "VOCAB")
        val rating = if (remembered) ReviewRating.GOOD else ReviewRating.AGAIN
        val now = System.currentTimeMillis()
        val option = fsrsScheduler.schedule(currentCard, rating, now, targetRetention)
        progressDao.upsertState(FsrsCardEntity.fromDomain(option.updatedCard))
        progressDao.insertReviewLog(
            ReviewLogEntity(
                cardId = vocab.stableId,
                cardType = "VOCAB",
                rating = rating.value,
                recallMode = "FLASHCARD_SWIPE",
                stabilityAfter = option.updatedCard.stability,
                difficultyAfter = option.updatedCard.difficulty,
                reviewedAtEpochMs = now
            )
        )
    }

    private fun startOfTodayEpochMs(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    companion object {
        private const val MAX_RETAINED_REVIEW_LOGS = 5_000
    }
}
