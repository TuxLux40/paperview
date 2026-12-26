package io.github.tuxlux40.paperview.renderers

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tuxlux40.paperview.core.DocumentFormat
import io.github.tuxlux40.paperview.core.DocumentRenderer
import io.github.tuxlux40.paperview.core.LoadedDocument
import io.github.tuxlux40.paperview.core.ViewerState
import io.github.tuxlux40.paperview.renderers.syslog.LogEntry
import io.github.tuxlux40.paperview.renderers.syslog.LogSeverity
import io.github.tuxlux40.paperview.renderers.syslog.SyslogFilter
import io.github.tuxlux40.paperview.renderers.syslog.SyslogParser
import io.github.tuxlux40.paperview.ui.theme.PaperAccent
import io.github.tuxlux40.paperview.ui.theme.PaperBlue
import io.github.tuxlux40.paperview.ui.theme.PaperPink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale

class SyslogRenderer : DocumentRenderer {
    override val format: DocumentFormat = DocumentFormat.Syslog

    override fun sniff(content: String): Boolean = SyslogParser.looksLikeSyslog(content)

    @Composable
    override fun Content(
        document: LoadedDocument,
        state: ViewerState,
        isDark: Boolean,
        onMatchCountChanged: (Int) -> Unit,
        onJsToggleRequest: () -> Unit,
        modifier: Modifier
    ) {
        if (state.showRaw) {
            RawSourceView(document, state, isDark, onMatchCountChanged, modifier)
            return
        }
        val entries by produceState<List<LogEntry>?>(null, document.rawText) {
            value = withContext(Dispatchers.Default) { SyslogParser.parse(document.rawText) }
        }
        val loaded = entries
        if (loaded == null) {
            Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Log wird gelesen…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return
        }
        SyslogView(loaded, state, isDark, onMatchCountChanged, modifier)
    }
}

@Composable
private fun SyslogView(
    entries: List<LogEntry>,
    state: ViewerState,
    isDark: Boolean,
    onMatchCountChanged: (Int) -> Unit,
    modifier: Modifier
) {
    var selectedSeverities by remember { mutableStateOf(emptySet<LogSeverity>()) }
    var selectedTags by remember { mutableStateOf(emptySet<String>()) }
    var filter by remember { mutableStateOf("") }
    var compact by remember { mutableStateOf(true) }
    var newestFirst by remember { mutableStateOf(false) }

    val searchQuery = if (state.searchVisible && state.searchQuery.isNotBlank()) state.searchQuery else filter
    val visible = remember(entries, selectedSeverities, selectedTags, searchQuery, newestFirst) {
        SyslogFilter.apply(entries, selectedSeverities, selectedTags, searchQuery, newestFirst)
    }
    val severityCounts = remember(entries) { SyslogFilter.severityCounts(entries) }
    val tagCounts = remember(entries) { SyslogFilter.tagCounts(entries) }
    val number = remember { NumberFormat.getIntegerInstance(Locale.GERMANY) }

    LaunchedEffect(visible.size, searchQuery) {
        onMatchCountChanged(if (searchQuery.isBlank()) 0 else visible.size)
    }

    Column(modifier.fillMaxSize()) {
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                SeverityChip("All", entries.size, selectedSeverities.isEmpty(), MaterialTheme.colorScheme.onSurface, number) {
                    selectedSeverities = emptySet()
                }
            }
            item {
                SeverityChip("Error", severityCounts[LogSeverity.ERROR] ?: 0, LogSeverity.ERROR in selectedSeverities, PaperPink, number) {
                    selectedSeverities = toggle(selectedSeverities, LogSeverity.ERROR)
                }
            }
            item {
                SeverityChip("Warn", severityCounts[LogSeverity.WARN] ?: 0, LogSeverity.WARN in selectedSeverities, PaperAccent, number) {
                    selectedSeverities = toggle(selectedSeverities, LogSeverity.WARN)
                }
            }
            item {
                SeverityChip("Info", severityCounts[LogSeverity.INFO] ?: 0, LogSeverity.INFO in selectedSeverities, PaperBlue, number) {
                    selectedSeverities = toggle(selectedSeverities, LogSeverity.INFO)
                }
            }
            item {
                val muted = if (isDark) Color(0xFF8E8E93) else Color(0xFF6B7280)
                SeverityChip("Debug", severityCounts[LogSeverity.DEBUG] ?: 0, LogSeverity.DEBUG in selectedSeverities, muted, number) {
                    selectedSeverities = toggle(selectedSeverities, LogSeverity.DEBUG)
                }
            }
        }

        if (tagCounts.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(tagCounts, key = { it.first }) { (tag, count) ->
                    ModeChip("$tag ${number.format(count)}", tag in selectedTags) {
                        selectedTags = if (tag in selectedTags) selectedTags - tag else selectedTags + tag
                    }
                }
            }
        }

        FilterField(
            value = filter,
            placeholder = "Logzeilen filtern…",
            counter = "${number.format(visible.size)} / ${number.format(entries.size)}",
            onValueChange = { filter = it }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ModeChip(if (compact) "Kompakt" else "Voll", compact) { compact = !compact }
            ModeChip(if (newestFirst) "Neueste zuerst" else "Älteste zuerst", newestFirst) { newestFirst = !newestFirst }
        }

        val gutterDigits = remember(entries.size) {
            (entries.maxOfOrNull { it.lineNumber } ?: 1).toString().length.coerceAtLeast(2)
        }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(visible, key = { it.lineNumber }) { entry ->
                LogRow(entry, state, isDark, compact, gutterDigits)
            }
            item { Spacer(Modifier.height(28.dp)) }
        }
    }
}

private fun toggle(current: Set<LogSeverity>, value: LogSeverity): Set<LogSeverity> =
    if (value in current) current - value else current + value

@Composable
private fun SeverityChip(
    label: String,
    count: Int,
    selected: Boolean,
    accent: Color,
    number: NumberFormat,
    onClick: () -> Unit
) {
    ModeChip("$label ${number.format(count)}", selected, onClick)
}

@Composable
private fun LogRow(
    entry: LogEntry,
    state: ViewerState,
    isDark: Boolean,
    compact: Boolean,
    gutterDigits: Int
) {
    val sevColor = when (entry.severity) {
        LogSeverity.ERROR -> PaperPink
        LogSeverity.WARN -> PaperAccent
        LogSeverity.INFO -> PaperBlue
        LogSeverity.DEBUG -> if (isDark) Color(0xFF8E8E93) else Color(0xFF6B7280)
        LogSeverity.OTHER -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val fontSize = (12.5f * state.fontScale).sp
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (state.showLineNumbers) {
            Text(
                text = entry.lineNumber.toString().padStart(gutterDigits, ' '),
                color = muted,
                fontFamily = FontFamily.Monospace,
                fontSize = (11.5f * state.fontScale).sp,
                modifier = Modifier.width((gutterDigits * 8 + 8).dp)
            )
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = (entry.severityLabel ?: entry.severity.label).uppercase().take(5).padEnd(5, ' '),
                    color = sevColor,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSize,
                    modifier = Modifier.width(46.dp)
                )
                Column(Modifier.weight(1f)) {
                    val meta = buildString {
                        entry.timestamp?.let { append(it) }
                        if (!compact) {
                            entry.host?.let {
                                if (isNotEmpty()) append("  ")
                                append(it)
                            }
                        }
                        entry.tag?.let {
                            if (isNotEmpty()) append("  ")
                            append(it)
                        }
                        if (!compact) {
                            entry.pid?.let { append('[').append(it).append(']') }
                        }
                    }
                    if (meta.isNotEmpty()) {
                        Text(
                            text = meta,
                            color = muted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = (11f * state.fontScale).sp,
                            softWrap = state.wordWrap,
                            maxLines = if (state.wordWrap) 3 else 1
                        )
                    }
                    Text(
                        text = entry.message.ifBlank { entry.rawLine },
                        color = MaterialTheme.colorScheme.onBackground,
                        fontFamily = FontFamily.Monospace,
                        fontSize = fontSize,
                        softWrap = state.wordWrap
                    )
                    entry.continuation.forEach { cont ->
                        Text(
                            text = cont,
                            color = muted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = fontSize,
                            softWrap = state.wordWrap
                        )
                    }
                }
            }
        }
    }
}
