package com.kotoba.app.data.repository

import com.kotoba.app.data.content.ContentDao
import com.kotoba.app.data.content.JlptCount
import com.kotoba.app.data.content.KanaEntity
import com.kotoba.app.data.content.KeyCount
import com.kotoba.app.data.content.StudyGroupEntity
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.data.content.VocabIndexRow
import com.kotoba.app.data.prefs.DarkModeOption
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
import com.kotoba.app.domain.recall.KanaPacingPlan
import com.kotoba.app.domain.recall.KanaPacingPlanner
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
     * Fast on-demand daily session builder respecting the user's [studyGoal] & [maxItems].
     */
    suspend fun buildDailySession(
        studyGoal: StudyGoal = StudyGoal.KANA_AND_N5,
        maxItems: Int = 12,
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<RecallItem> = withContext(Dispatchers.IO) {
        val allKana = contentDao.getAllKana()
        val statesMap = progressDao.getAllStates().associateBy { it.cardId }
        val kanaById = allKana.associateBy { it.stableId }
        val queue = mutableListOf<RecallItem>()

        // Batched distractor prefetch: one SQL query per POS code instead of one per card
        val distractorPool = HashMap<String, List<VocabEntity>>()
        suspend fun distractorsFor(vocab: VocabEntity): List<VocabEntity> {
            val pool = distractorPool.getOrPut(vocab.posCode) {
                contentDao.getRandomDistractorsByPos(vocab.posCode, 40)
            }
            return pool.filter { it.stableId != vocab.stableId }.shuffled().take(10)
        }

        // 1. Due cards first (always prioritized across all studied material)
        val dueStates = statesMap.values
            .filter { it.dueEpochMs in 1..nowEpochMs }
            .sortedBy { it.dueEpochMs }
            .take(maxItems)

        val dueVocabIds = dueStates.filter { it.cardType == "VOCAB" }.map { it.cardId }
        val dueVocabMap = if (dueVocabIds.isNotEmpty()) {
            contentDao.getVocabByIds(dueVocabIds).associateBy { it.stableId }
        } else emptyMap()

        for (state in dueStates) {
            if (queue.size >= maxItems) break
            val domainCard = state.toDomain()
            if (state.cardType == "KANA") {
                val kana = kanaById[state.cardId] ?: continue
                queue += recallEngine.buildKanaQuestion(kana, allKana, domainCard)
            } else {
                val vocab = dueVocabMap[state.cardId] ?: continue
                queue += recallEngine.buildVocabQuestion(vocab, distractorsFor(vocab), domainCard)
            }
        }

        // 2. Beginner pacing: conquer seion row by row first, then blend N5 vocab smoothly
        var newVocabQuota = Int.MAX_VALUE
        if (studyGoal == StudyGoal.KANA_AND_N5) {
            val seion = allKana.filter { it.category == "SEION" }
            val seionMastered = seion.count { (statesMap[it.stableId]?.stability ?: 0.0) >= 3.0 }
            val inFlight = allKana.count {
                val st = statesMap[it.stableId]
                st != null && st.stability < 3.0
            }
            val plan = KanaPacingPlanner.plan(seion.size, seionMastered, inFlight)
            newVocabQuota = plan.newVocabQuota

            if (queue.size < maxItems && plan.newKanaQuota > 0) {
                val newKana = allKana
                    .filter { it.stableId !in statesMap }
                    .sortedWith(compareBy({ KanaPacingPlanner.categoryRank(it.category) }, { it.sortOrder }))
                    .take(plan.newKanaQuota)
                for (kana in newKana) {
                    if (queue.size >= maxItems) break
                    val freshCard = FsrsCard(cardId = kana.stableId, cardType = "KANA")
                    queue += recallEngine.buildKanaQuestion(kana, allKana, freshCard)
                }
            }

            // Review-ahead: if the queue is still thin during seion focus, top up with already-introduced kana
            if (plan.phase == KanaPacingPlan.Phase.SEION_FOCUS && queue.size < maxItems) {
                val queuedIds = queue.map { it.cardId }.toHashSet()
                val refreshKana = allKana
                    .filter { it.stableId in statesMap && it.stableId !in queuedIds }
                    .sortedBy { statesMap[it.stableId]?.stability ?: 0.0 }
                    .take(maxItems - queue.size)
                for (kana in refreshKana) {
                    val card = statesMap[kana.stableId]?.toDomain() ?: continue
                    queue += recallEngine.buildKanaQuestion(kana, allKana, card)
                }
            }
        }

        // 3. Introduce new vocab tailored to the chosen JLPT goal (respecting beginner pacing quota)
        if (queue.size < maxItems) {
            val targetJlpt = studyGoal.jlptLevel
            val candidates = if (targetJlpt != null) {
                contentDao.getVocabByJlptLevel(targetJlpt).ifEmpty {
                    contentDao.getStarterVocab(limit = (maxItems + statesMap.size + 40).coerceAtMost(400))
                }
            } else {
                contentDao.getStarterVocab(limit = (maxItems + statesMap.size + 40).coerceAtMost(400))
            }
            // Never leave the session completely empty
            val effectiveQuota = if (queue.isEmpty()) maxOf(newVocabQuota, 3) else newVocabQuota
            val newVocab = candidates.filter { it.stableId !in statesMap }.take(effectiveQuota.coerceAtLeast(0))
            for ((index, vocab) in newVocab.withIndex()) {
                if (queue.size >= maxItems) break
                val freshCard = FsrsCard(cardId = vocab.stableId, cardType = "VOCAB")
                val forced = when (index % 3) {
                    0 -> RecallMode.L2_CONTEXT_CLOZE
                    1 -> RecallMode.L3_ACTIVE_TYPING
                    else -> RecallMode.L1_WORD_RECOGNITION
                }
                queue += recallEngine.buildVocabQuestion(vocab, distractorsFor(vocab), freshCard, forcedMode = forced)
            }
        }

        queue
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
        maxItems: Int = 10
    ): List<RecallItem> = withContext(Dispatchers.IO) {
        val allKana = contentDao.getAllKana()
        val statesMap = progressDao.getAllStates().associateBy { it.cardId }
        val pool = allKana.filter { it.category == category }.ifEmpty { allKana }

        pool.sortedBy { statesMap[it.stableId]?.stability ?: -1.0 }
            .take(maxItems)
            .map { kana ->
                val card = statesMap[kana.stableId]?.toDomain()
                    ?: FsrsCard(cardId = kana.stableId, cardType = "KANA")
                recallEngine.buildKanaQuestion(kana, allKana, card, useKatakana = useKatakana)
            }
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
        return pool.take(maxItems).mapIndexed { index, vocab ->
            val card = statesMap[vocab.stableId]?.toDomain()
                ?: FsrsCard(cardId = vocab.stableId, cardType = "VOCAB")
            val forced = if (card.state == CardLearningState.NEW) {
                when (index % 3) {
                    0 -> RecallMode.L2_CONTEXT_CLOZE
                    1 -> RecallMode.L3_ACTIVE_TYPING
                    else -> RecallMode.L4_CONFUSABLE_CHOICE
                }
            } else {
                null
            }
            val distractors = if (pool.size >= 12) pool.shuffled().take(15)
            else contentDao.getRandomDistractorsByPos(vocab.posCode, 12)
            recallEngine.buildVocabQuestion(vocab, distractors, card, forcedMode = forced)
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
        nowEpochMs: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        val existing = progressDao.getState(stableId)?.toDomain()
        val updated = if (existing != null && existing.stability >= 7.0) {
            existing.copy(
                state = CardLearningState.RELEARNING,
                stability = 1.0,
                dueEpochMs = nowEpochMs
            )
        } else {
            FsrsCard(
                cardId = stableId,
                cardType = "KANA",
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
        bookmarks: Set<String>
    ): String = withContext(Dispatchers.IO) {
        val states = progressDao.getAllStates()
        val logs = progressDao.getRecentReviewLogs()

        val root = JSONObject().apply {
            put("app", "Kotoba")
            put("backupVersion", 1)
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
            })
            put("bookmarks", JSONArray(bookmarks.toList()))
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
                preferOnlineAudio = s.optBoolean("preferOnlineAudio", current.preferOnlineAudio)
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

        BackupImportResult(
            cardsRestored = stateEntities.size,
            logsRestored = newLogs.size,
            bookmarksRestored = bookmarksRestored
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
}
