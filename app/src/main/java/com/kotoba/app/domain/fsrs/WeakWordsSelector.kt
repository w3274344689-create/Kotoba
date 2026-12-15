package com.kotoba.app.domain.fsrs

import com.kotoba.app.data.progress.FsrsCardEntity

/**
 * Pure selector for the automatic Weak Words / Mistake Notebook ("错题本").
 * Aggregates VOCAB cards that the learner has lapsed on at least once, or struggled with
 * early on (low stability + high difficulty), ordered by highest urgency first.
 */
object WeakWordsSelector {

    fun isWeakVocab(state: FsrsCardEntity): Boolean {
        if (state.cardType != "VOCAB") return false
        return state.lapses >= 1 || (state.reps >= 1 && state.stability < 2.0 && state.difficulty >= 6.5)
    }

    fun selectWeakVocabIds(states: List<FsrsCardEntity>): List<String> {
        return states.asSequence()
            .filter(::isWeakVocab)
            .sortedWith(
                compareByDescending<FsrsCardEntity> { it.lapses }
                    .thenBy { it.stability }
                    .thenByDescending { it.difficulty }
            )
            .map { it.cardId }
            .toList()
    }
}
