package com.kotoba.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.app.data.content.StudyGroupEntity
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.components.PitchAccentText
import com.kotoba.app.ui.theme.KotobaThemeSeed
import kotlin.math.roundToInt

private val PillShape = RoundedCornerShape(50)
private val CardShape20 = RoundedCornerShape(20.dp)
private val CardShape24 = RoundedCornerShape(24.dp)
private val HeroShape30 = RoundedCornerShape(30.dp)
private val BadgeShape14 = RoundedCornerShape(14.dp)

@Immutable
data class TodaySummary(
    val dueCount: Int,
    val reviewedToday: Int,
    val masteredKanaCount: Int,
    val totalKanaCount: Int,
    val masteredVocabCount: Int,
    val totalVocabCount: Int,
    val targetRetention: Double,
    val dailyQueueTarget: Int,
    val studyGoalShortLabel: String
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    summary: TodaySummary,
    currentSeed: KotobaThemeSeed,
    wordOfTheDay: VocabEntity?,
    bookmarkedIds: Set<String>,
    featuredGroups: List<StudyGroupEntity>,
    onCycleTheme: () -> Unit,
    onOpenShare: () -> Unit,
    onRefreshWordOfDay: () -> Unit,
    onToggleBookmark: (String) -> Unit,
    onSpeak: (String, Boolean) -> Unit,
    onStartDailySession: () -> Unit,
    onOpenKanaPath: () -> Unit,
    onStartKanaQuiz: () -> Unit,
    onOpenGroup: (StudyGroupEntity) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showWotdDetail by remember { mutableStateOf(false) }

    val queueCount = summary.dueCount.coerceAtLeast(summary.dailyQueueTarget)
    val dailyGoal = (queueCount + summary.reviewedToday).coerceAtLeast(summary.dailyQueueTarget)
    val rawDailyProgress = (summary.reviewedToday.toFloat() / dailyGoal).coerceIn(0f, 1f)
    val animatedDailyProgressState = animateFloatAsState(
        targetValue = rawDailyProgress,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "dailyProgress"
    )
    val rawKanaProgress = if (summary.totalKanaCount > 0) {
        (summary.masteredKanaCount.toFloat() / summary.totalKanaCount).coerceIn(0f, 1f)
    } else 0f
    val animatedKanaProgressState = animateFloatAsState(
        targetValue = rawKanaProgress,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "kanaProgress"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Compact Editorial Header (zero wasted blank space!)
        item(key = "header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "言叶",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Kotoba",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Text(
                        text = "ことば · 离线全库 ${summary.totalVocabCount} 词",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1-tap Theme Palette Cycler Pill
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCycleTheme()
                        },
                        shape = PillShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(currentSeed.previewHex))
                            )
                            Text(
                                text = currentSeed.shortName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Streak / Reviewed Pill -> Tap to open Share Study Poster!
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenShare()
                        },
                        shape = PillShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(KotobaIcons.Sparkle, contentDescription = null, modifier = Modifier.size(14.dp))
                            Text(
                                text = "${summary.reviewedToday}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Icon(
                                KotobaIcons.Share,
                                contentDescription = "分享今日战报",
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        // Flagship Deep-Tonal Editorial Hero Card with Zen Circle Motif & Ghost Kanji Watermark
        item(key = "hero", contentType = "hero") {
            val heroStart = MaterialTheme.colorScheme.primary
            val heroEnd = heroStart.copy(alpha = 0.86f)
            val heroBrush = remember(heroStart, heroEnd) {
                Brush.linearGradient(colors = listOf(heroStart, heroEnd))
            }
            val heroText = MaterialTheme.colorScheme.onPrimary
            val heroCtaBg = MaterialTheme.colorScheme.surfaceContainerLowest
            val heroCtaFg = MaterialTheme.colorScheme.primary

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(HeroShape30)
                    .background(heroBrush)
            ) {
                // Subtle Japanese concentric wave-circle motif
                Canvas(modifier = Modifier.matchParentSize()) {
                    val arcColor = heroText.copy(alpha = 0.08f)
                    val cx = size.width * 0.90f
                    val cy = size.height * 0.16f
                    drawCircle(color = arcColor, radius = size.minDimension * 0.62f, center = Offset(cx, cy), style = Stroke(width = 1.5.dp.toPx()))
                    drawCircle(color = arcColor, radius = size.minDimension * 0.44f, center = Offset(cx, cy), style = Stroke(width = 1.5.dp.toPx()))
                    drawCircle(color = heroText.copy(alpha = 0.05f), radius = size.minDimension * 0.28f, center = Offset(cx, cy))
                }

                // Giant delicate ghost watermark
                Text(
                    text = "言",
                    fontSize = 116.sp,
                    fontWeight = FontWeight.Bold,
                    color = heroText.copy(alpha = 0.07f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 12.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "FSRS-5 · ${summary.studyGoalShortLabel} · 留存 ${(summary.targetRetention * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = heroText.copy(alpha = 0.82f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "$queueCount",
                                    fontSize = 46.sp,
                                    lineHeight = 48.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = heroText
                                )
                                Text(
                                    text = "词待提取",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = heroText.copy(alpha = 0.92f),
                                    modifier = Modifier.padding(bottom = 7.dp)
                                )
                            }
                        }

                        DailyProgressRing(
                            progressState = animatedDailyProgressState,
                            heroText = heroText
                        )
                    }

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStartDailySession()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = heroCtaBg,
                            contentColor = heroCtaFg
                        )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "开始主动回忆复习",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Borderless Tonal Bento Pair (Warm M3 Expressive Surfaces, Perfectly Aligned Heights)
        item(key = "bento", contentType = "bento") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    onClick = onOpenKanaPath,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "あ",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = "${summary.masteredKanaCount}/${summary.totalKanaCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "五十音筑基",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LinearProgressIndicator(
                                progress = { animatedKanaProgressState.value },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(PillShape),
                                strokeCap = StrokeCap.Round,
                                trackColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.12f)
                            )
                        }
                    }
                }

                Card(
                    onClick = onStartKanaQuiz,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        KotobaIcons.VolumeUp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Text(
                                text = "8 题",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.72f)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "假名听辨速测",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "听音辨形 · 即时开练",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.78f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Editorial "Word of the Day · 今日拾遗" Card (Tap for full details, Refresh, Star, Speak!)
        if (wordOfTheDay != null) {
            item(key = "wotd", contentType = "wotd") {
                val isStarred = wordOfTheDay.stableId in bookmarkedIds
                Card(
                    onClick = { showWotdDetail = true },
                    shape = CardShape24,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(14.dp)
                                        .clip(PillShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Text(
                                    text = "今日拾遗 · JLPT N${wordOfTheDay.jlptLevel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onRefreshWordOfDay()
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        KotobaIcons.Refresh,
                                        contentDescription = "换一词",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleBookmark(wordOfTheDay.stableId)
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        if (isStarred) KotobaIcons.StarFilled else KotobaIcons.StarOutline,
                                        contentDescription = if (isStarred) "移出生词本" else "加入生词本",
                                        tint = if (isStarred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = { onSpeak(wordOfTheDay.reading, false) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        KotobaIcons.VolumeUp,
                                        contentDescription = "朗读今日一词",
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = wordOfTheDay.kanji.ifBlank { wordOfTheDay.reading },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            PitchAccentText(
                                reading = wordOfTheDay.reading,
                                pitchAccent = wordOfTheDay.pitchAccent,
                                style = MaterialTheme.typography.bodyMedium,
                                textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }

                        Text(
                            text = "${wordOfTheDay.posLabel} · ${wordOfTheDay.displayMeaning}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )

                        if (wordOfTheDay.exampleJa.isNotBlank()) {
                            Text(
                                text = wordOfTheDay.exampleJa,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Curated Context Groups (Visible immediately, borderless warm tonal cards)
        item(key = "section_groups", contentType = "section_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "精选语境分组",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "18 场景 × 7 词性",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(
            items = featuredGroups,
            key = { it.groupCode },
            contentType = { "featured_group" }
        ) { group ->
            Card(
                onClick = { onOpenGroup(group) },
                shape = CardShape20,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = BadgeShape14,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = groupEmblem(group.groupCode),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = group.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = group.subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        KotobaIcons.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    // Full Word-of-the-Day Detail BottomSheet
    if (showWotdDetail && wordOfTheDay != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isStarred = wordOfTheDay.stableId in bookmarkedIds
        val conjugations = remember(wordOfTheDay.conjugationsPipe) {
            wordOfTheDay.conjugationsPipe.split("|").map { it.trim() }.filter { it.isNotEmpty() }
        }
        ModalBottomSheet(
            onDismissRequest = { showWotdDetail = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = PillShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(wordOfTheDay.posLabel, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                        if (wordOfTheDay.contextLabel.isNotBlank()) {
                            Surface(shape = PillShape, color = MaterialTheme.colorScheme.tertiaryContainer) {
                                Text(wordOfTheDay.contextLabel, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                        Text("JLPT N${wordOfTheDay.jlptLevel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleBookmark(wordOfTheDay.stableId)
                    }) {
                        Icon(
                            if (isStarred) KotobaIcons.StarFilled else KotobaIcons.StarOutline,
                            contentDescription = "收藏生词",
                            tint = if (isStarred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PitchAccentText(reading = wordOfTheDay.reading, pitchAccent = wordOfTheDay.pitchAccent)
                            wordOfTheDay.pitchAccent?.let { accent ->
                                Text("[${accent}型]", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Text(wordOfTheDay.kanji.ifBlank { wordOfTheDay.reading }, style = MaterialTheme.typography.headlineMedium)
                        Text(wordOfTheDay.displayMeaning, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    FilledTonalIconButton(onClick = { onSpeak(wordOfTheDay.reading, false) }) {
                        Icon(KotobaIcons.VolumeUp, contentDescription = "朗读单词")
                    }
                }

                if (conjugations.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        conjugations.forEach { chip -> AssistChip(onClick = {}, label = { Text(chip) }) }
                    }
                }

                if (wordOfTheDay.exampleJa.isNotBlank()) {
                    Card(
                        shape = CardShape20,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("语境例句", style = MaterialTheme.typography.labelMedium)
                            Text(wordOfTheDay.exampleJa, style = MaterialTheme.typography.titleMedium)
                            if (wordOfTheDay.exampleZh.isNotBlank()) Text(wordOfTheDay.exampleZh, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                if (wordOfTheDay.memoryTip.isNotBlank()) {
                    Text(
                        text = "记忆提示：${wordOfTheDay.memoryTip}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = { onSpeak(wordOfTheDay.exampleJa.ifBlank { wordOfTheDay.reading }, false) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = PillShape
                ) {
                    Icon(KotobaIcons.VolumeUp, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (wordOfTheDay.exampleJa.isNotBlank()) "朗读整句例句" else "朗读单词发音", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun DailyProgressRing(
    progressState: State<Float>,
    heroText: Color
) {
    val value = progressState.value
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(64.dp)
    ) {
        CircularProgressIndicator(
            progress = { value },
            modifier = Modifier.fillMaxSize(),
            strokeWidth = 5.5.dp,
            strokeCap = StrokeCap.Round,
            color = heroText,
            trackColor = heroText.copy(alpha = 0.20f)
        )
        Text(
            text = "${(value * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelLarge,
            color = heroText,
            fontWeight = FontWeight.Bold
        )
    }
}

fun groupEmblem(groupCode: String): String = when (groupCode) {
    "konbini" -> "店"
    "train" -> "駅"
    "food" -> "食"
    "daily" -> "学"
    "weather" -> "季"
    "home" -> "家"
    "travel" -> "旅"
    "emotion" -> "心"
    "shopping" -> "服"
    "work" -> "職"
    "health" -> "健"
    "social" -> "友"
    "society" -> "社"
    "mindset" -> "思"
    "nature_sci" -> "科"
    "nuance_n3" -> "語"
    "business_keigo" -> "敬"
    "literature_n1" -> "文"
    "V5" -> "五"
    "V1" -> "一"
    "VS" -> "為"
    "ADJ_I" -> "い"
    "ADJ_NA" -> "な"
    "NOUN" -> "名"
    "ONO" -> "擬"
    else -> "言"
}
