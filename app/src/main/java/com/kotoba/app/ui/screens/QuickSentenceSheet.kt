package com.kotoba.app.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kotoba.app.data.content.VocabEntity
import com.kotoba.app.data.repository.KotobaRepository
import com.kotoba.app.domain.lyrics.LyricToken
import com.kotoba.app.domain.lyrics.LyricsAnalyzer
import com.kotoba.app.ui.components.KotobaIcons
import com.kotoba.app.ui.components.PitchAccentText
import com.kotoba.app.ui.theme.LocalKotobaAtmosphere
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val QuickSamples = listOf(
    "明日は晴れたら海へ行って写真を撮りたいです。",
    "駅まで走ったけれど、電車に間に合わなかった。"
)

/**
 * Instant offline Japanese sentence annotator & lookup sheet ("随手贴一句").
 * Reuses the bundled 8,154-word JLPT lexicon + inflection de-inflector without saving a song.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickSentenceSheet(
    repository: KotobaRepository,
    bookmarkedIds: Set<String>,
    onToggleBookmark: (String) -> Unit,
    onBatchBookmark: (List<String>) -> Unit,
    onSpeak: (text: String, slow: Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val atmosphere = LocalKotobaAtmosphere.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var inputText by remember { mutableStateOf("") }
    var analyzer by remember { mutableStateOf<LyricsAnalyzer?>(null) }
    var tokens by remember { mutableStateOf<List<LyricToken>>(emptyList()) }
    var inspectedVocab by remember { mutableStateOf<VocabEntity?>(null) }

    LaunchedEffect(Unit) {
        analyzer = repository.getLyricsAnalyzer()
    }

    LaunchedEffect(inputText, analyzer) {
        val engine = analyzer
        if (engine == null || inputText.isBlank()) {
            tokens = emptyList()
            return@LaunchedEffect
        }
        tokens = withContext(Dispatchers.Default) {
            engine.tokenizeLine(inputText.trim())
        }
    }

    val matchedIds = remember(tokens) {
        tokens.filterIsInstance<LyricToken.Matched>().map { it.vocab.stableId }.distinct()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "随手贴一句 · 离线标假名",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "粘贴漫画、新闻或游戏台词，秒级离线注音并还原动词变形",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                    }
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "关闭")
                }
            }

            // Input Box
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4,
                placeholder = { Text("输入或粘贴任意一句日文…") },
                trailingIcon = {
                    if (inputText.isNotEmpty()) {
                        IconButton(onClick = { inputText = ""; inspectedVocab = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "清空")
                        }
                    }
                },
                shape = RoundedCornerShape(18.dp)
            )

            // Quick Actions: Paste clipboard + sample buttons
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
                        if (clip.isNotBlank()) {
                            inputText = clip
                        } else {
                            onShowMessage("剪贴板暂无文字")
                        }
                    },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(KotobaIcons.Copy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("粘贴剪贴板", style = MaterialTheme.typography.labelMedium)
                }
                QuickSamples.forEachIndexed { idx, sample ->
                    AssistChip(
                        onClick = { inputText = sample },
                        label = { Text("试句 ${idx + 1}", maxLines = 1) }
                    )
                }
            }

            // Annotated Ruby Result Card
            if (tokens.isNotEmpty()) {
                Card(
                    shape = atmosphere.cardShape,
                    border = atmosphere.cardBorder(scheme),
                    colors = CardDefaults.cardColors(containerColor = atmosphere.cardSurface(scheme)),
                    modifier = Modifier.fillMaxWidth()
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
                            Text(
                                text = "点高亮词查声调与释义（命中 ${matchedIds.size} 词）",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(
                                onClick = { onSpeak(inputText.trim(), false) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    KotobaIcons.VolumeUp,
                                    contentDescription = "朗读全句",
                                    tint = scheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tokens.forEach { tok ->
                                when (tok) {
                                    is LyricToken.Plain -> {
                                        Box(
                                            modifier = Modifier.padding(top = 14.dp, bottom = 2.dp),
                                            contentAlignment = Alignment.BottomStart
                                        ) {
                                            Text(
                                                text = tok.surface,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = scheme.onSurface
                                            )
                                        }
                                    }
                                    is LyricToken.Matched -> {
                                        val isSelected = inspectedVocab?.stableId == tok.vocab.stableId
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSelected) scheme.primaryContainer else scheme.secondaryContainer.copy(alpha = 0.65f),
                                            border = if (isSelected) BorderStroke(1.dp, scheme.primary) else null,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    onSpeak(tok.vocab.reading, false)
                                                    scope.launch {
                                                        inspectedVocab = repository.getVocabById(tok.vocab.stableId)
                                                    }
                                                }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = tok.furigana ?: " ",
                                                    fontSize = 10.sp,
                                                    lineHeight = 12.sp,
                                                    color = scheme.primary,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = tok.surface,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isSelected) scheme.onPrimaryContainer else scheme.onSecondaryContainer,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSpeak(inputText.trim(), true) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Icon(KotobaIcons.SlowSpeed, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("慢速跟读", maxLines = 1, softWrap = false)
                            }
                            if (matchedIds.isNotEmpty()) {
                                Button(
                                    onClick = {
                                        onBatchBookmark(matchedIds)
                                        onShowMessage("已将本句 ${matchedIds.size} 个词加入生词本")
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(KotobaIcons.StarFilled, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("全句收生词", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }

            // Inline Inspected Vocab Detail Card
            inspectedVocab?.let { v ->
                val isStarred = v.stableId in bookmarkedIds
                Card(
                    shape = atmosphere.cardShape,
                    colors = CardDefaults.cardColors(containerColor = scheme.primaryContainer.copy(alpha = 0.42f)),
                    border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = v.kanji.ifBlank { v.reading },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                PitchAccentText(
                                    reading = v.reading,
                                    pitchAccent = v.pitchAccent,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textColor = scheme.primary
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onSpeak(v.reading, false) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(KotobaIcons.VolumeUp, contentDescription = "朗读", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onToggleBookmark(v.stableId) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        if (isStarred) KotobaIcons.StarFilled else KotobaIcons.StarOutline,
                                        contentDescription = "收藏",
                                        tint = if (isStarred) scheme.primary else scheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "JLPT N${v.jlptLevel} · ${v.posLabel} · ${v.displayMeaning}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        if (v.conjugationsPipe.isNotBlank()) {
                            Text(
                                text = v.conjugationsPipe.replace("|", "  ·  "),
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        if (v.exampleJa.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "例：${v.exampleJa}",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurface
                            )
                            if (v.exampleZh.isNotBlank()) {
                                Text(
                                    text = v.exampleZh,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
