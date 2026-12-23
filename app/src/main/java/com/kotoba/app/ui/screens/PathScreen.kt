package com.kotoba.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.app.data.content.KanaEntity
import com.kotoba.app.data.prefs.StudyGoal
import com.kotoba.app.data.progress.FsrsCardEntity
import com.kotoba.app.domain.recall.KanaConfusableRegistry
import com.kotoba.app.domain.recall.KanaPacingPlanner
import com.kotoba.app.domain.recall.KanaStrokeRegistry
import com.kotoba.app.ui.components.DrawingPadMode
import com.kotoba.app.ui.components.KanaDrawingPad
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.theme.LocalKotobaAtmosphere
import com.kotoba.app.ui.theme.m3ExpressivePress
import com.kotoba.app.ui.theme.m3HorizontalSegmentedShape
import com.kotoba.app.ui.theme.performConfirmHaptic
import com.kotoba.app.ui.theme.performLightTickHaptic
import com.kotoba.app.ui.theme.rememberM3HorizontalMorphingShape
import com.kotoba.app.ui.theme.rememberM3MorphingShape
import com.kotoba.app.ui.theme.rememberNativeAndroidFlingBehavior

private val PathPillShape = RoundedCornerShape(50)
private val PathBadgeShape = RoundedCornerShape(11.dp)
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
    currentStudyGoal: StudyGoal = StudyGoal.KANA_AND_N5,
    fsrsMap: Map<String, FsrsCardEntity>,
    memoryNotes: Map<String, String> = emptyMap(),
    onSpeak: (String, Boolean) -> Unit,
    onSaveMemoryNote: (cardId: String, note: String) -> Unit = { _, _ -> },
    onToggleKanaMaster: (stableId: String, useKatakana: Boolean) -> Unit,
    onStartKanaQuiz: (category: String, useKatakana: Boolean) -> Unit,
    onStartConfusableTriplet: (stableId: String, useKatakana: Boolean) -> Unit = { _, _ -> },
    onStartSingleKanaWriteVerify: (stableId: String, useKatakana: Boolean) -> Unit = { _, _ -> },
    onStartJlptSession: (jlptLevel: Int) -> Unit,
    onOpenKatakanaDojo: () -> Unit,
    onOpenConjugationDojo: () -> Unit
) {
    val listState = rememberLazyListState()
    val view = LocalView.current
    val atmosphere = LocalKotobaAtmosphere.current
    val scheme = MaterialTheme.colorScheme

    var useKatakana by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("SEION") }
    var activeKana by remember { mutableStateOf<KanaEntity?>(null) }
    var editingNoteKana by remember { mutableStateOf<KanaEntity?>(null) }
    var editingNoteDraft by remember { mutableStateOf("") }

    val cols = if (selectedCategory == "YOUON") 3 else 5
    val kanaRows = remember(allKana, selectedCategory, cols) {
        allKana.filter { it.category == selectedCategory }.chunked(cols)
    }
    val masteredHiragana = remember(allKana, fsrsMap) {
        allKana.count { KanaPacingPlanner.isMastered(fsrsMap[it.stableId]?.stability ?: 0.0) }
    }
    val masteredKatakana = remember(allKana, fsrsMap) {
        allKana.count { KanaPacingPlanner.isMastered(fsrsMap[KanaPacingPlanner.kataCardId(it.stableId)]?.stability ?: 0.0) }
    }
    val activeScriptMastered = if (useKatakana) masteredKatakana else masteredHiragana
    val totalMasteredKana = masteredHiragana

    Column(modifier = Modifier.fillMaxSize()) {
        PathScrollAwareHeader(
            listState = listState,
            kanaBadge = if (useKatakana) "片 $masteredKatakana/${allKana.size}" else "平 $masteredHiragana/${allKana.size}"
        )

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
            // 1. Horizontal Stage 0 -> N1 Carousel (highlights user's active studyGoal; borderless M3 Expressive)
            item(key = "stage_carousel", contentType = "carousel") {
                Column(
                    modifier = Modifier.padding(bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "JLPT 全阶段进阶",
                            style = MaterialTheme.typography.titleSmall,
                            color = scheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "左滑浏览 · 点击开练",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "stage_0", contentType = "stage_card") {
                            StageCarouselCard(
                                badge = "Stage 0",
                                title = "五十音筑基",
                                progressText = "$totalMasteredKana / ${allKana.size}",
                                fraction = if (allKana.isNotEmpty()) totalMasteredKana.toFloat() / allKana.size else 0f,
                                highlighted = currentStudyGoal == StudyGoal.KANA_AND_N5,
                                onClick = {
                                    view.performLightTickHaptic()
                                    onStartKanaQuiz(selectedCategory, useKatakana)
                                }
                            )
                        }
                        items(jlptStages, key = { it.level }, contentType = { "stage_card" }) { st ->
                            StageCarouselCard(
                                badge = st.tag,
                                title = st.title,
                                progressText = "${st.mastered} / ${st.total}",
                                fraction = if (st.total > 0) st.mastered.toFloat() / st.total else 0f,
                                highlighted = currentStudyGoal.jlptLevel == st.level,
                                onClick = {
                                    view.performLightTickHaptic()
                                    onStartJlptSession(st.level)
                                }
                            )
                        }
                    }
                }
            }

            // 2. Quick Dojo Entry Strip (Unified M3 Expressive Horizontal Morphing Connected Pills)
            item(key = "dojo_strip", contentType = "dojo_strip") {
                val katakanaInteraction = remember { MutableInteractionSource() }
                val conjInteraction = remember { MutableInteractionSource() }
                val katakanaShape = rememberM3HorizontalMorphingShape(0, 2, katakanaInteraction)
                val conjShape = rememberM3HorizontalMorphingShape(1, 2, conjInteraction)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(horizontal = 18.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Surface(
                        onClick = {
                            view.performLightTickHaptic()
                            onOpenKatakanaDojo()
                        },
                        interactionSource = katakanaInteraction,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .m3ExpressivePress(katakanaInteraction, pressedScale = 0.97f),
                        shape = katakanaShape,
                        color = atmosphere.cardSurface(scheme),
                        contentColor = scheme.onSurface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 13.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Surface(
                                shape = PathBadgeShape,
                                color = scheme.secondaryContainer,
                                contentColor = scheme.onSecondaryContainer,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "ア",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "片假名速配",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "专治 · 易混字形",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            view.performLightTickHaptic()
                            onOpenConjugationDojo()
                        },
                        interactionSource = conjInteraction,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .m3ExpressivePress(conjInteraction, pressedScale = 0.97f),
                        shape = conjShape,
                        color = atmosphere.cardSurface(scheme),
                        contentColor = scheme.onSurface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 13.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Surface(
                                shape = PathBadgeShape,
                                color = scheme.tertiaryContainer,
                                contentColor = scheme.onTertiaryContainer,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        KotobaIcons.Bolt,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "动词活用道场",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "て · ない · た形",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // 3. Interactive 50-on Controls (Borderless M3 Expressive Tonal Connected Switch + Pills)
            item(key = "kana_controls", contentType = "controls") {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "互动五十音表 · 点击听读描红",
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val hiraSelected = !useKatakana
                        Surface(
                            onClick = {
                                view.performLightTickHaptic()
                                useKatakana = false
                            },
                            shape = m3HorizontalSegmentedShape(0, 2, outerCorner = 20.dp, innerCorner = 6.dp),
                            color = if (hiraSelected) scheme.primaryContainer else scheme.surfaceContainerHigh,
                            contentColor = if (hiraSelected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "平假名 $masteredHiragana/${allKana.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (hiraSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                view.performLightTickHaptic()
                                useKatakana = true
                            },
                            shape = m3HorizontalSegmentedShape(1, 2, outerCorner = 20.dp, innerCorner = 6.dp),
                            color = if (!hiraSelected) scheme.primaryContainer else scheme.surfaceContainerHigh,
                            contentColor = if (!hiraSelected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "片假名 $masteredKatakana/${allKana.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (!hiraSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(KanaCategories, key = { it.first }) { (code, label) ->
                            val selected = selectedCategory == code
                            Surface(
                                onClick = {
                                    view.performLightTickHaptic()
                                    selectedCategory = code
                                },
                                shape = PathPillShape,
                                color = if (selected) scheme.secondaryContainer else scheme.surfaceContainerHigh,
                                contentColor = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                                modifier = Modifier.height(34.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Flattened LazyColumn Kana Rows
            items(
                items = kanaRows,
                key = { row -> "${selectedCategory}_${row.first().stableId}" },
                contentType = { if (cols == 3) "kana_row_3" else "kana_row_5" }
            ) { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { kana ->
                        val trackId = if (useKatakana) KanaPacingPlanner.kataCardId(kana.stableId) else kana.stableId
                        val st = fsrsMap[trackId]
                        val skillTier = when {
                            st == null || st.reps == 0 -> 0
                            st.stability < 3.0 -> 1
                            st.stability < 8.0 -> 2
                            else -> 3
                        }
                        val hasLapse = (st?.lapses ?: 0) >= 1 && (st?.stability ?: 0.0) < 8.0
                        KanaTileCell(
                            symbol = if (useKatakana) kana.katakana else kana.hiragana,
                            romaji = kana.romaji,
                            skillTier = skillTier,
                            hasLapse = hasLapse,
                            compact = cols == 3,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                view.performLightTickHaptic()
                                onSpeak(kana.hiragana, false)
                                activeKana = kana
                            }
                        )
                    }
                    repeat(cols - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            item(key = "kana_quiz_cta", contentType = "cta") {
                val ctaInteraction = remember { MutableInteractionSource() }
                val ctaShape = rememberM3MorphingShape(ctaInteraction, baseCorner = 24.dp, pressedCorner = 14.dp)
                Button(
                    onClick = {
                        view.performLightTickHaptic()
                        onStartKanaQuiz(selectedCategory, useKatakana)
                    },
                    interactionSource = ctaInteraction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                        .height(48.dp)
                        .m3ExpressivePress(ctaInteraction, pressedScale = 0.98f),
                    shape = ctaShape
                ) {
                    Text("对当前假名发起听说读写闭环特训", maxLines = 1, softWrap = false)
                }
            }
        }
    }

    // Kana Detail & Handwriting Sheet (Dual-track Hiragana/Katakana + Origin-Kanji + Triplet Drill + Blind-Write Verify!)
    activeKana?.let { kana ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val trackId = if (useKatakana) KanaPacingPlanner.kataCardId(kana.stableId) else kana.stableId
        val isMastered = KanaPacingPlanner.isMastered(fsrsMap[trackId]?.stability ?: 0.0)
        val currentChar = if (useKatakana) kana.katakana else kana.hiragana
        val strokeSpec = if (useKatakana) kana.strokeGuideKatakana else kana.strokeGuideHiragana
        val originKanji = KanaStrokeRegistry.originKanjiFor(currentChar)
        val personalNote = memoryNotes[kana.stableId].orEmpty()
        val hasConfusables = KanaConfusableRegistry.hasVisualConfusables(currentChar, useKatakana)
        val diffHint = KanaConfusableRegistry.diffHintFor(currentChar, useKatakana)
        val categoryKana = remember(allKana, selectedCategory) {
            allKana.filter { it.category == selectedCategory }
        }
        val activeIndex = remember(categoryKana, kana.stableId) {
            categoryKana.indexOfFirst { it.stableId == kana.stableId }
        }
        val prevKana = if (activeIndex > 0) categoryKana[activeIndex - 1] else null
        val nextKana = if (activeIndex >= 0 && activeIndex + 1 < categoryKana.size) categoryKana[activeIndex + 1] else null

        ModalBottomSheet(
            onDismissRequest = { activeKana = null },
            sheetState = sheetState,
            containerColor = scheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${kana.rowGroup} · 罗马音 ${kana.romaji}" +
                                if (activeIndex >= 0) " · ${activeIndex + 1}/${categoryKana.size}" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.primary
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

                // Mnemonic + Confusable Comparison + Custom Sticky Note
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = atmosphere.elevatedIconSurface(scheme),
                    contentColor = scheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(text = "字源：${kana.originMnemonic}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "拼词：${kana.sampleWord}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                        if (diffHint.isNotBlank()) {
                            Text(
                                text = "易混对比：$diffHint",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.tertiary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Surface(
                            onClick = {
                                editingNoteKana = kana
                                editingNoteDraft = personalNote
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (personalNote.isNotBlank()) scheme.tertiaryContainer.copy(alpha = 0.7f) else scheme.surfaceContainerHigh,
                            contentColor = if (personalNote.isNotBlank()) scheme.onTertiaryContainer else scheme.onSurfaceVariant
                        ) {
                            Text(
                                text = if (personalNote.isNotBlank()) "我的记忆梗：$personalNote（点击修改）" else "+ 贴一条我的记忆梗",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                KanaDrawingPad(
                    kanaChar = currentChar,
                    strokeGuideSpec = strokeSpec,
                    mode = DrawingPadMode.FREE_PRACTICE,
                    originKanji = originKanji
                )

                // Quick targeted micro-drills: Blind-Write Verify + 30s Confusable Triplet!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            view.performLightTickHaptic()
                            val targetId = kana.stableId
                            activeKana = null
                            onStartSingleKanaWriteVerify(targetId, useKatakana)
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                    ) {
                        Text("盲写验证掌握", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    if (hasConfusables) {
                        FilledTonalButton(
                            onClick = {
                                view.performLightTickHaptic()
                                val targetId = kana.stableId
                                activeKana = null
                                onStartConfusableTriplet(targetId, useKatakana)
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                        ) {
                            Text("30秒三胞胎快辨", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }

                // Continuous row practice: M3 Expressive 3-part connected action strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            prevKana?.let { p ->
                                view.performLightTickHaptic()
                                activeKana = p
                                onSpeak(p.hiragana, false)
                            }
                        },
                        enabled = prevKana != null,
                        shape = m3HorizontalSegmentedShape(0, 3, outerCorner = 24.dp, innerCorner = 6.dp),
                        color = if (prevKana != null) scheme.surfaceContainerHigh else scheme.surfaceContainer,
                        contentColor = if (prevKana != null) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("‹ 上一个", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                        }
                    }
                    Surface(
                        onClick = {
                            view.performConfirmHaptic()
                            onToggleKanaMaster(kana.stableId, useKatakana)
                            if (nextKana != null && !isMastered) {
                                activeKana = nextKana
                                onSpeak(nextKana.hiragana, false)
                            } else {
                                activeKana = null
                            }
                        },
                        shape = m3HorizontalSegmentedShape(1, 3, outerCorner = 24.dp, innerCorner = 6.dp),
                        color = if (isMastered) scheme.secondaryContainer else scheme.primary,
                        contentColor = if (isMastered) scheme.onSecondaryContainer else scheme.onPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isMastered) "取消掌握" else "直接标已掌握",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            nextKana?.let { n ->
                                view.performLightTickHaptic()
                                activeKana = n
                                onSpeak(n.hiragana, false)
                            }
                        },
                        enabled = nextKana != null,
                        shape = m3HorizontalSegmentedShape(2, 3, outerCorner = 24.dp, innerCorner = 6.dp),
                        color = if (nextKana != null) scheme.surfaceContainerHigh else scheme.surfaceContainer,
                        contentColor = if (nextKana != null) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("下一个 ›", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }

    // Custom Memory Note Editor inside PathScreen
    editingNoteKana?.let { k ->
        AlertDialog(
            onDismissRequest = { editingNoteKana = null },
            title = { Text("给「${k.hiragana} / ${k.katakana}」贴个记忆梗") },
            text = {
                OutlinedTextField(
                    value = editingNoteDraft,
                    onValueChange = { editingNoteDraft = it },
                    placeholder = { Text("写一句最戳你的谐音或画面联想") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        view.performConfirmHaptic()
                        onSaveMemoryNote(k.stableId, editingNoteDraft)
                        editingNoteKana = null
                    }
                ) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { editingNoteKana = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun PathScrollAwareHeader(
    listState: LazyListState,
    kanaBadge: String
) {
    val isScrolled by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 }
    }
    val topBarColorState = animateColorAsState(
        targetValue = if (isScrolled) MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f) else Color.Transparent,
        animationSpec = tween(200),
        label = "pathTopBarColor"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind { drawRect(topBarColorState.value) }
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "学习路线",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Surface(
            shape = PathPillShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.height(30.dp)
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "五十音 $kanaBadge",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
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
    val atmosphere = LocalKotobaAtmosphere.current
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }

    val containerColor = if (highlighted) scheme.primaryContainer else atmosphere.cardSurface(scheme)
    val contentColor = if (highlighted) scheme.onPrimaryContainer else scheme.onSurface

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = Modifier
            .width(156.dp)
            .m3ExpressivePress(interactionSource, pressedScale = 0.97f),
        shape = atmosphere.cardShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = PathPillShape,
                color = if (highlighted) scheme.primary else scheme.secondaryContainer,
                contentColor = if (highlighted) scheme.onPrimary else scheme.onSecondaryContainer
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    maxLines = 1
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            LinearProgressIndicator(
                progress = { fraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(PathPillShape),
                color = scheme.primary,
                trackColor = if (highlighted) {
                    scheme.onPrimaryContainer.copy(alpha = 0.16f)
                } else {
                    scheme.surfaceContainerHighest
                },
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {}
            )
            Text(
                text = progressText,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = if (highlighted) {
                    scheme.onPrimaryContainer.copy(alpha = 0.80f)
                } else {
                    scheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun KanaTileCell(
    symbol: String,
    romaji: String,
    skillTier: Int, // 0=unseen, 1=learning/traced, 2=mastered read/listen, 3=deep/blind-write solid
    hasLapse: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val atmosphere = LocalKotobaAtmosphere.current
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val mastered = skillTier >= 2
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier.m3ExpressivePress(interactionSource, pressedScale = 0.94f),
        shape = atmosphere.tileShape,
        color = if (mastered) scheme.primaryContainer else atmosphere.cardSurface(scheme),
        contentColor = if (mastered) scheme.onPrimaryContainer else scheme.onSurface
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (hasLapse) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(scheme.tertiary)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 9.dp, bottom = 7.dp, start = 6.dp, end = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = symbol,
                    fontSize = if (compact) 21.sp else 23.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Text(
                    text = romaji,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (mastered) scheme.onPrimaryContainer.copy(alpha = 0.78f) else scheme.onSurfaceVariant,
                    maxLines = 1
                )
                // 3-segment mini mastery bar: [初识描红 | 听读过关 | 默写精通]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    repeat(3) { idx ->
                        val lit = idx < skillTier
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    when {
                                        lit && mastered -> scheme.primary
                                        lit -> scheme.tertiary
                                        mastered -> scheme.onPrimaryContainer.copy(alpha = 0.16f)
                                        else -> scheme.outlineVariant.copy(alpha = 0.35f)
                                    }
                                )
                        )
                    }
                }
            }
        }
    }
}
