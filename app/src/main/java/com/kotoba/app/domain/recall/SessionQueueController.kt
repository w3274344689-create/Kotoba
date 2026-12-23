package com.kotoba.app.domain.recall

import com.kotoba.app.domain.fsrs.ReviewRating

/**
 * Pure, deterministic intra-session queue controller powering:
 * 1. Sliding active-new window (max 3 new intros in flight at once — no 12-intro memory overload!)
 * 2. Vocab 3-stage acquisition loop: INTRO (0 DB writes) -> +2..3 R1 (meaning) -> +4..5 R2 (reading/audio) -> commit ONCE to FSRS!
 * 3. Kana Day-0 2-stage acquisition loop: L0 INTRO+TRACE (0 DB writes) -> +2..3 L1 LISTEN -> commit ONCE to FSRS!
 * 4. Honest skip verification ("我早就会了 · 验证跳过"): passes -> EASY (4d), fails -> gentle R1 with zero penalty!
 * 5. Smart spacing on failed reviews: inserts at +3 instead of 0-gap or 20-gap dump (max 2 retries per card).
 */
data class SessionStepOutcome(
    val shouldCommitToFsrs: Boolean,
    val commitItem: RecallItem? = null,
    val commitRating: ReviewRating? = null,
    val bannerMessage: String? = null,
    val insertedCount: Int = 0
)

class SessionQueueController(
    initialItems: List<RecallItem>,
    val maxActiveNew: Int = 3
) {
    private val activeQueue = ArrayList<RecallItem>()
    private val deferredNewBuffer = ArrayDeque<RecallItem>()
    private val activeNewCardIds = LinkedHashSet<String>()
    private val acquisitionErrorCounts = HashMap<String, Int>()
    private val reviewRequeueCounts = HashMap<String, Int>()

    var currentIndex: Int = 0
        private set

    init {
        val initialRuleCards = initialItems.filter { it.mode == RecallMode.KANA_RULE_MICRO_CARD }
        val miniWordCards = initialItems.filter { it.mode == RecallMode.KANA_MINI_WORD_DECODE }
        val mainCards = initialItems.filter {
            it.mode != RecallMode.KANA_RULE_MICRO_CARD && it.mode != RecallMode.KANA_MINI_WORD_DECODE
        }

        // Rule micro-cards go at the very front (5-second orientation)
        activeQueue.addAll(initialRuleCards)

        // Enforce sliding active-new window so we never dump >3 brand-new intros into active queue at once
        for (item in mainCards) {
            if (item.mode.isIntroStage && !item.isEphemeralCard) {
                if (activeNewCardIds.size < maxActiveNew) {
                    activeNewCardIds.add(item.cardId)
                    activeQueue.add(item)
                } else {
                    deferredNewBuffer.addLast(item)
                }
            } else {
                activeQueue.add(item)
            }
        }

        // Celebratory decodable mini-words go cleanly at the end of the session
        activeQueue.addAll(miniWordCards)
    }

    fun snapshotQueue(): List<RecallItem> = activeQueue.toList()

    fun currentItem(): RecallItem? = activeQueue.getOrNull(currentIndex)

    fun totalStepsEstimate(): Int = activeQueue.size + deferredNewBuffer.size

    fun completedSteps(): Int = currentIndex

    fun isFinished(): Boolean = currentIndex >= activeQueue.size && deferredNewBuffer.isEmpty()

    fun totalRequeues(): Int = reviewRequeueCounts.values.sum() + acquisitionErrorCounts.values.sum()

    /**
     * Replaces the current item in-place (used when user taps "单手切选择题" on a blind-write kana card).
     */
    fun replaceCurrentWithFallback(): RecallItem? {
        val current = currentItem() ?: return null
        val fallback = current.oneHandFallbackItem ?: return null
        activeQueue[currentIndex] = fallback
        return fallback
    }

    /**
     * Handles an ephemeral card (Rule micro-card or Decodable Mini-Word) — advances with zero DB write.
     */
    fun completeEphemeral(): SessionStepOutcome {
        currentIndex += 1
        drainDeferredNewIfRoom()
        return SessionStepOutcome(shouldCommitToFsrs = false)
    }

    /**
     * Handles Stage 0 Intro ("记一下，等会考我 →" or "写好了，稍后考我 →").
     * Does NOT write to FSRS yet! Schedules R1 at +2..3 cards ahead.
     */
    fun completeIntroAndScheduleR1(item: RecallItem): SessionStepOutcome {
        val r1 = item.followUpR1
        var inserted = 0
        if (r1 != null) {
            insertAtOffset(r1, offset = 2)
            inserted = 1
        }
        currentIndex += 1
        val label = item.kanji.ifBlank { item.kanaHiragana.ifBlank { item.reading } }
        return SessionStepOutcome(
            shouldCommitToFsrs = false,
            bannerMessage = if (r1 != null) "「$label」已记下，2 题后来个小检验！" else null,
            insertedCount = inserted
        )
    }

    /**
     * Handles "我早就会了 · 验证跳过" from Stage 0 Intro: inserts immediate 1-shot verification gate.
     */
    fun triggerSkipVerification(item: RecallItem): SessionStepOutcome {
        val gate = item.skipVerifyItem
        if (gate != null) {
            insertAtOffset(gate, offset = 1)
            currentIndex += 1
            return SessionStepOutcome(
                shouldCommitToFsrs = false,
                bannerMessage = "来个 1 秒无提示小验真，答对直接 4 天后再见！",
                insertedCount = 1
            )
        }
        // Fallback if no verification item was built
        activeNewCardIds.remove(item.cardId)
        currentIndex += 1
        drainDeferredNewIfRoom()
        return SessionStepOutcome(
            shouldCommitToFsrs = true,
            commitItem = item,
            commitRating = ReviewRating.EASY
        )
    }

    /**
     * Handles an intra-session acquisition quiz step (R1, R2, or Skip-Verification Gate).
     * Never writes to DB until final graduation!
     */
    fun completeAcquisitionQuiz(item: RecallItem, answeredCorrectly: Boolean): SessionStepOutcome {
        val label = item.kanji.ifBlank { item.kanaHiragana.ifBlank { item.reading } }

        // Skip verification gate (stage 99)
        if (item.acquisitionStage == 99) {
            currentIndex += 1
            return if (answeredCorrectly) {
                activeNewCardIds.remove(item.cardId)
                drainDeferredNewIfRoom()
                SessionStepOutcome(
                    shouldCommitToFsrs = true,
                    commitItem = item,
                    commitRating = ReviewRating.EASY,
                    bannerMessage = "验真通过！「$label」4 天后再复习"
                )
            } else {
                // Gentle route into R1 — zero punishment, never marks as weak word!
                val r1 = item.followUpR1
                var inserted = 0
                if (r1 != null) {
                    insertAtOffset(r1, offset = 2)
                    inserted = 1
                }
                SessionStepOutcome(
                    shouldCommitToFsrs = false,
                    bannerMessage = "差一点点！已温柔排回本轮练习，不记入错题",
                    insertedCount = inserted
                )
            }
        }

        if (!answeredCorrectly) {
            val errs = (acquisitionErrorCounts[item.cardId] ?: 0) + 1
            acquisitionErrorCounts[item.cardId] = errs
            currentIndex += 1

            // Safety valve: after 3 intra-session acquisition errors, gently commit AGAIN (10m) so user isn't trapped
            if (errs >= 3) {
                activeNewCardIds.remove(item.cardId)
                drainDeferredNewIfRoom()
                return SessionStepOutcome(
                    shouldCommitToFsrs = true,
                    commitItem = item,
                    commitRating = ReviewRating.AGAIN,
                    bannerMessage = "「$label」有点拗口，已加入重点巩固清单，稍后慢练"
                )
            }

            // Re-insert the same acquisition stage at +2 cards ahead
            insertAtOffset(item, offset = 2)
            return SessionStepOutcome(
                shouldCommitToFsrs = false,
                bannerMessage = "没关系！「$label」2 题后再巩固一次",
                insertedCount = 1
            )
        }

        // Answered correctly!
        if (item.acquisitionStage == 1 && item.followUpR2 != null) {
            // Vocab R1 passed -> schedule R2 (reading/blind audio) at +4 cards ahead (expanding retrieval!)
            insertAtOffset(item.followUpR2, offset = 4)
            currentIndex += 1
            return SessionStepOutcome(
                shouldCommitToFsrs = false,
                bannerMessage = "词义过关！几题后再验一次读音，彻底锁牢",
                insertedCount = 1
            )
        }

        // Final acquisition stage passed (Vocab R2 or Kana R1) -> graduate ONCE to FSRS!
        val totalErrors = acquisitionErrorCounts[item.cardId] ?: 0
        val gradRating = if (totalErrors == 0) ReviewRating.GOOD else ReviewRating.HARD
        activeNewCardIds.remove(item.cardId)
        currentIndex += 1
        drainDeferredNewIfRoom()
        val gradBanner = if (gradRating == ReviewRating.GOOD) {
            "「$label」初学通关！明天隔夜巩固一次即正式掌握"
        } else {
            "「$label」本轮过关！12 小时后再轻量回温一次"
        }
        return SessionStepOutcome(
            shouldCommitToFsrs = true,
            commitItem = item,
            commitRating = gradRating,
            bannerMessage = gradBanner
        )
    }

    /**
     * Handles a regular FSRS review card rating (GOOD / HARD / EASY / AGAIN).
     */
    fun completeReviewCard(
        item: RecallItem,
        rating: ReviewRating,
        updatedCardAfterReview: com.kotoba.app.domain.fsrs.FsrsCard
    ): SessionStepOutcome {
        var inserted = 0
        var banner: String? = null
        if (rating == ReviewRating.AGAIN) {
            val count = reviewRequeueCounts[item.cardId] ?: 0
            if (count < 2) {
                reviewRequeueCounts[item.cardId] = count + 1
                // Insert +3 cards ahead for effective short-term spacing instead of 0-gap or end-of-deck dump
                insertAtOffset(item.copy(fsrsCard = updatedCardAfterReview), offset = 3)
                val label = item.kanji.ifBlank { item.kanaHiragana.ifBlank { item.reading } }
                banner = "「$label」将在 3 题后回炉巩固"
                inserted = 1
            }
        }
        currentIndex += 1
        drainDeferredNewIfRoom()
        return SessionStepOutcome(
            shouldCommitToFsrs = true,
            commitItem = item,
            commitRating = rating,
            bannerMessage = banner,
            insertedCount = inserted
        )
    }

    private fun insertAtOffset(item: RecallItem, offset: Int) {
        // Keep trailing celebratory mini-words at the very end
        val miniWordStart = activeQueue.indexOfFirst { it.mode == RecallMode.KANA_MINI_WORD_DECODE }
            .let { if (it < 0) activeQueue.size else it }
        val desired = (currentIndex + offset).coerceIn(currentIndex + 1, miniWordStart)
        activeQueue.add(desired, item)
    }

    private fun drainDeferredNewIfRoom() {
        while (activeNewCardIds.size < maxActiveNew && deferredNewBuffer.isNotEmpty()) {
            val nextNew = deferredNewBuffer.removeFirst()
            activeNewCardIds.add(nextNew.cardId)
            insertAtOffset(nextNew, offset = 2)
        }
    }
}
