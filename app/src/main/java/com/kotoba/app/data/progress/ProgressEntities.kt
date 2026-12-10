package com.kotoba.app.data.progress

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.kotoba.app.domain.fsrs.CardLearningState
import com.kotoba.app.domain.fsrs.FsrsCard

@Immutable
@Entity(tableName = "fsrs_card_states")
data class FsrsCardEntity(
    @PrimaryKey
    @ColumnInfo(name = "card_id")
    val cardId: String,
    @ColumnInfo(name = "card_type")
    val cardType: String,
    @ColumnInfo(name = "state")
    val state: Int,
    @ColumnInfo(name = "stability")
    val stability: Double,
    @ColumnInfo(name = "difficulty")
    val difficulty: Double,
    @ColumnInfo(name = "elapsed_days")
    val elapsedDays: Double,
    @ColumnInfo(name = "scheduled_days")
    val scheduledDays: Double,
    @ColumnInfo(name = "reps")
    val reps: Int,
    @ColumnInfo(name = "lapses")
    val lapses: Int,
    @ColumnInfo(name = "last_review_epoch_ms")
    val lastReviewEpochMs: Long,
    @ColumnInfo(name = "due_epoch_ms")
    val dueEpochMs: Long
) {
    fun toDomain(): FsrsCard = FsrsCard(
        cardId = cardId,
        cardType = cardType,
        state = CardLearningState.fromCode(state),
        stability = stability,
        difficulty = difficulty,
        elapsedDays = elapsedDays,
        scheduledDays = scheduledDays,
        reps = reps,
        lapses = lapses,
        lastReviewEpochMs = lastReviewEpochMs,
        dueEpochMs = dueEpochMs
    )

    companion object {
        fun fromDomain(card: FsrsCard): FsrsCardEntity = FsrsCardEntity(
            cardId = card.cardId,
            cardType = card.cardType,
            state = card.state.code,
            stability = card.stability,
            difficulty = card.difficulty,
            elapsedDays = card.elapsedDays,
            scheduledDays = card.scheduledDays,
            reps = card.reps,
            lapses = card.lapses,
            lastReviewEpochMs = card.lastReviewEpochMs,
            dueEpochMs = card.dueEpochMs
        )
    }
}

@Entity(tableName = "review_logs")
data class ReviewLogEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "card_id")
    val cardId: String,
    @ColumnInfo(name = "card_type")
    val cardType: String,
    @ColumnInfo(name = "rating")
    val rating: Int,
    @ColumnInfo(name = "recall_mode")
    val recallMode: String,
    @ColumnInfo(name = "stability_after")
    val stabilityAfter: Double,
    @ColumnInfo(name = "difficulty_after")
    val difficultyAfter: Double,
    @ColumnInfo(name = "reviewed_at_epoch_ms")
    val reviewedAtEpochMs: Long
)
