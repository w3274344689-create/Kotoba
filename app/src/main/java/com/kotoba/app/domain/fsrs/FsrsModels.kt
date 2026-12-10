package com.kotoba.app.domain.fsrs

enum class CardLearningState(val code: Int) {
    NEW(0),
    LEARNING(1),
    REVIEW(2),
    RELEARNING(3);

    companion object {
        fun fromCode(code: Int): CardLearningState =
            entries.firstOrNull { it.code == code } ?: NEW
    }
}

enum class ReviewRating(val value: Int, val labelZh: String) {
    AGAIN(1, "重来"),
    HARD(2, "困难"),
    GOOD(3, "良好"),
    EASY(4, "简单")
}

data class FsrsCard(
    val cardId: String,
    val cardType: String, // "KANA" or "VOCAB"
    val state: CardLearningState = CardLearningState.NEW,
    val stability: Double = 0.0,
    val difficulty: Double = 0.0,
    val elapsedDays: Double = 0.0,
    val scheduledDays: Double = 0.0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val lastReviewEpochMs: Long = 0L,
    val dueEpochMs: Long = 0L
)

data class FsrsParameters(
    val requestRetention: Double = 0.90,
    val maximumIntervalDays: Double = 365.0,
    // FSRS-5 default 19 weights
    val w: DoubleArray = doubleArrayOf(
        0.40255, 1.18385, 3.173, 15.69105,
        7.1949, 0.5345, 1.4604, 0.0046,
        1.54575, 0.1192, 1.01925, 1.9395,
        0.11, 0.29605, 2.2698, 0.2315,
        2.9898, 0.51655, 0.6621
    )
)

data class SchedulingOption(
    val rating: ReviewRating,
    val updatedCard: FsrsCard,
    val intervalLabel: String
)
