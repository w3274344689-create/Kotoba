package com.kotoba.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.app.data.content.KanaEntity
import com.kotoba.app.data.progress.FsrsCardEntity
import com.kotoba.app.ui.components.KanaDrawingPad
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.theme.rememberNativeAndroidFlingBehavior

private val KanaTileShape = RoundedCornerShape(16.dp)
private val KanaCategories = listOf(
    "SEION" to "清音 46",
    "DAKUON" to "浊/半浊 25",
    "YOUON" to "拗音 33"
)

@Immutable
data class JlptStageProgress(
    val level: Int,
    val title: String,
    val tag: String,
    val mastered: Int,
    val total: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PathScreen(
    allKana: List<KanaEntity>,
    jlptStages: List<JlptStageProgress>,
    fsrsMap: Map<String, FsrsCardEntity>,
    onSpeak: (String, Boolean) -> Unit,
    onToggleKanaMaster: (String) -> Unit,
    onStartKanaQuiz: (category: String, useKatakana: Boolean) -> Unit,
    onStartJlptSession: (jlptLevel: Int) -> Unit
) {
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current

    var useKatakana by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("SEION") }
    var activeKana by remember { mutableStateOf<KanaEntity?>(null) }

    val cols = if (selectedCategory == "YOUON") 3 else 5
    val kanaRows = remember(allKana, selectedCategory, cols) {
        allKana.filter { it.category == selectedCategory }.chunked(cols)
    }
    val totalMasteredKana = remember(allKana, fsrsMap) {
        allKana.count { (fsrsMap[it.stableId]?.stability ?: 0.0) >= 3.0 }
    }
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 }
    }
    val topBarColor by animateColorAsState(
        targetValue = if (isScrolled) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.background,
        animationSpec = tween(220),
        label = "pathTopBarColor"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Unified compact header sitting snugly right below the status bar (zero wasted void!)
        Surface(
            color = topBarColor,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "学习路线 & 五十音",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "先攻克五十音，再按 N5 → N1 逐级通关",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        val nativeFling = rememberNativeAndroidFlingBehavior()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            flingBehavior = nativeFling,
            contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Compact Horizontal Stage 0 -> N1 Carousel (keeps 50-on table IMMEDIATELY visible above the fold!)
            item(key = "stage_carousel", contentType = "carousel") {
                Column(
                    modifier = Modifier.padding(bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("JLPT 全阶段进阶", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "左右滑动切换 · 点击开练",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "stage_0", contentType = "stage_card") {
                            StageCarouselCard(
                                badge = "Stage 0",
                                title = "五十音筑基",
                                progressText = "$totalMasteredKana / ${allKana.size}",
                                fraction = if (allKana.isNotEmpty()) totalMasteredKana.toFloat() / allKana.size else 0f,
                                highlighted = true,
                                onClick = { onStartKanaQuiz(selectedCategory, useKatakana) }
                            )
                        }
                        items(jlptStages, key = { it.level }, contentType = { "stage_card" }) { st ->
                            StageCarouselCard(
                                badge = st.tag,
                                title = st.title,
                                progressText = "${st.mastered} / ${st.total}",
                                fraction = if (st.total > 0) st.mastered.toFloat() / st.total else 0f,
                                highlighted = false,
                                onClick = { onStartJlptSession(st.level) }
                            )
                        }
                    }
                }
            }

            // Interactive 50-on Section Controls (immediately visible on screen!)
            item(key = "kana_controls", contentType = "controls") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("互动五十音表（点击听读描红）", style = MaterialTheme.typography.titleMedium)

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !useKatakana,
                            onClick = { useKatakana = false },
                            shape = SegmentedButtonDefaults.itemShape(0, 2)
                        ) {
                            Text("平假名 ひらがな", maxLines = 1, softWrap = false)
                        }
                        SegmentedButton(
                            selected = useKatakana,
                            onClick = { useKatakana = true },
                            shape = SegmentedButtonDefaults.itemShape(1, 2)
                        ) {
                            Text("片假名 カタカナ", maxLines = 1, softWrap = false)
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(KanaCategories, key = { it.first }) { (code, label) ->
                            FilterChip(
                                selected = selectedCategory == code,
                                onClick = { selectedCategory = code },
                                label = { Text(label, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
            }

            // Flattened LazyColumn Kana Rows — true item-by-item recycling (ZERO 46-cell burst composition!)
            items(
                items = kanaRows,
                key = { row -> "${selectedCategory}_${row.first().stableId}" },
                contentType = { if (cols == 3) "kana_row_3" else "kana_row_5" }
            ) { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { kana ->
                        val mastered = (fsrsMap[kana.stableId]?.stability ?: 0.0) >= 3.0
                        KanaTileCell(
                            symbol = if (useKatakana) kana.katakana else kana.hiragana,
                            romaji = kana.romaji,
                            mastered = mastered,
                            compact = cols == 3,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSpeak(kana.hiragana, false)
                                activeKana = kana
                            }
                        )
                    }
                    repeat(cols - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            item(key = "kana_quiz_cta", contentType = "cta") {
                Button(
                    onClick = { onStartKanaQuiz(selectedCategory, useKatakana) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .height(50.dp),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("对当前假名发起听音辨形测验", maxLines = 1, softWrap = false)
                }
            }
        }
    }

    // Kana Detail & Handwriting Sheet
    activeKana?.let { kana ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isMastered = (fsrsMap[kana.stableId]?.stability ?: 0.0) >= 7.0
        val currentChar = if (useKatakana) kana.katakana else kana.hiragana
        val strokeSpec = if (useKatakana) kana.strokeGuideKatakana else kana.strokeGuideHiragana

        ModalBottomSheet(
            onDismissRequest = { activeKana = null },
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
                    Column {
                        Text(
                            text = "${kana.rowGroup} · 罗马音 ${kana.romaji}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${kana.hiragana} / ${kana.katakana}",
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(onClick = { onSpeak(kana.hiragana, false) }) {
                            Icon(KotobaIcons.VolumeUp, contentDescription = "常速发音")
                        }
                        FilledTonalIconButton(onClick = { onSpeak(kana.hiragana, true) }) {
                            Icon(KotobaIcons.SlowSpeed, contentDescription = "慢速发音")
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(text = "字源：${kana.originMnemonic}", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "拼词：${kana.sampleWord}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                KanaDrawingPad(kanaChar = currentChar, strokeGuideSpec = strokeSpec)

                Button(
                    onClick = {
                        onToggleKanaMaster(kana.stableId)
                        activeKana = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isMastered) "取消已掌握标记" else "标记为已掌握",
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun StageCarouselCard(
    badge: String,
    title: String,
    progressText: String,
    fraction: Float,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.width(152.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            contentColor = if (highlighted) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (highlighted) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.secondaryContainer,
                contentColor = if (highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    maxLines = 1
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            LinearProgressIndicator(
                progress = { fraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                trackColor = if (highlighted) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round
            )
            Text(
                text = progressText,
                style = MaterialTheme.typography.labelMedium,
                color = if (highlighted) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun KanaTileCell(
    symbol: String,
    romaji: String,
    mastered: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = KanaTileShape,
        color = if (mastered) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (mastered) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = symbol,
                    fontSize = if (compact) 22.sp else 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Text(
                    text = romaji,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
