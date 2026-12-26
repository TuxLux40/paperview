package io.github.tuxlux40.paperview.renderers

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tuxlux40.paperview.core.LoadedDocument
import io.github.tuxlux40.paperview.core.SearchUtils
import io.github.tuxlux40.paperview.core.ViewerState
import io.github.tuxlux40.paperview.ui.theme.PaperPink

private data class LineMatchInfo(
    val lineIndex: Int,
    val startInLine: Int,
    val endInLine: Int
)

/**
 * Reusable high-performance plain-text and raw-source viewer.
 * Used directly by [TextRenderer] and for the "Quelltext" mode in [MarkdownRenderer] / [HtmlRenderer].
 */
@Composable
fun RawSourceView(
    document: LoadedDocument,
    state: ViewerState,
    isDark: Boolean,
    onMatchCountChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val lines = remember(document.rawText) {
        if (document.rawText.isEmpty()) listOf("") else document.rawText.split('\n')
    }

    val query = if (state.searchVisible) state.searchQuery else ""
    val allMatches = remember(lines, query) {
        if (query.isEmpty()) {
            emptyList()
        } else {
            val out = ArrayList<LineMatchInfo>()
            var remaining = 1000
            for (lineIdx in lines.indices) {
                if (remaining <= 0) break
                val lineMatches = SearchUtils.findAllMatches(lines[lineIdx], query, remaining)
                lineMatches.forEach { m ->
                    out.add(LineMatchInfo(lineIdx, m.start, m.end))
                }
                remaining -= lineMatches.size
            }
            out
        }
    }

    val matchesByLine = remember(allMatches) {
        allMatches.withIndex().groupBy(keySelector = { it.value.lineIndex }, valueTransform = { it })
    }

    LaunchedEffect(allMatches.size) {
        onMatchCountChanged(allMatches.size)
    }

    val listState = rememberLazyListState()
    LaunchedEffect(state.activeMatchIndex, state.searchNavigationTick, allMatches) {
        if (allMatches.isNotEmpty()) {
            val idx = state.activeMatchIndex.coerceIn(0, allMatches.lastIndex)
            val targetLine = allMatches[idx].lineIndex
            listState.animateScrollToItem((targetLine - 2).coerceAtLeast(0))
        }
    }

    val textColor = MaterialTheme.colorScheme.onBackground
    val mutedColor = if (isDark) Color(0xFF6B7280) else Color(0xFF94A3B8)
    val gutterBg = if (isDark) Color(0xFF0A0A0A) else Color(0xFFF3F4F6)
    val fontFamily = if (state.useMonospace) FontFamily.Monospace else FontFamily.SansSerif
    val fontSize = (14.5f * state.fontScale).sp
    val lineHeight = (22f * state.fontScale).sp
    val gutterDigits = remember(lines.size) { lines.size.toString().length.coerceAtLeast(2) }
    val activeIdx = if (allMatches.isNotEmpty()) state.activeMatchIndex.coerceIn(0, allMatches.lastIndex) else -1

    val highlightNormalBg = if (isDark) Color(0x66FFD166) else Color(0x99FFD166)
    val highlightActiveBg = PaperPink
    val highlightActiveFg = Color.White
    val highlightNormalFg = if (isDark) Color.White else Color(0xFF1A1A1A)

    val horizScroll = rememberScrollState()

    SelectionContainer(modifier = modifier.fillMaxSize()) {
        val innerModifier = if (state.wordWrap) {
            Modifier.fillMaxSize()
        } else {
            Modifier
                .fillMaxSize()
                .horizontalScroll(horizScroll)
        }

        Box(modifier = innerModifier.background(MaterialTheme.colorScheme.background)) {
            LazyColumn(
                state = listState,
                modifier = if (state.wordWrap) Modifier.fillMaxSize() else Modifier.padding(end = 24.dp)
            ) {
                itemsIndexed(lines, key = { idx, _ -> idx }) { lineIdx, lineText ->
                    val lineMatches = matchesByLine[lineIdx]
                    val annotated = remember(lineText, lineMatches, activeIdx, isDark) {
                        if (lineMatches.isNullOrEmpty()) {
                            AnnotatedString(if (lineText.isEmpty()) " " else lineText)
                        } else {
                            buildAnnotatedString {
                                append(lineText)
                                lineMatches.forEach { indexed ->
                                    val isCurrent = indexed.index == activeIdx
                                    val m = indexed.value
                                    if (m.startInLine in 0..lineText.length && m.endInLine in m.startInLine..lineText.length) {
                                        addStyle(
                                            style = SpanStyle(
                                                background = if (isCurrent) highlightActiveBg else highlightNormalBg,
                                                color = if (isCurrent) highlightActiveFg else highlightNormalFg,
                                                fontWeight = if (isCurrent) FontWeight.Bold else null
                                            ),
                                            start = m.startInLine,
                                            end = m.endInLine
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .then(if (state.wordWrap) Modifier.fillMaxWidth() else Modifier)
                            .padding(
                                top = if (lineIdx == 0) 14.dp else 0.dp,
                                bottom = if (lineIdx == lines.lastIndex) 32.dp else 0.dp
                            )
                    ) {
                        if (state.showLineNumbers) {
                            Text(
                                text = (lineIdx + 1).toString().padStart(gutterDigits, ' '),
                                color = mutedColor,
                                fontFamily = FontFamily.Monospace,
                                fontSize = (12.5f * state.fontScale).sp,
                                lineHeight = lineHeight,
                                textAlign = TextAlign.End,
                                modifier = Modifier
                                    .background(gutterBg)
                                    .padding(horizontal = 10.dp)
                                    .widthIn(min = (gutterDigits * 9 + 8).dp)
                            )
                        }
                        Text(
                            text = annotated,
                            color = textColor,
                            fontFamily = fontFamily,
                            fontSize = fontSize,
                            lineHeight = lineHeight,
                            softWrap = state.wordWrap,
                            modifier = Modifier
                                .padding(
                                    start = if (state.showLineNumbers) 12.dp else 18.dp,
                                    end = 18.dp
                                )
                                .then(if (state.wordWrap) Modifier.fillMaxWidth() else Modifier)
                        )
                    }
                }
            }
        }
    }
}
