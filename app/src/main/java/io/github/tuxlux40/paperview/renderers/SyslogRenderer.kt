package io.github.tuxlux40.paperview.renderers

import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.tuxlux40.paperview.R

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
import io.github.tuxlux40.paperview.ui.theme.PvAmber
import io.github.tuxlux40.paperview.ui.theme.PvEmerald
import io.github.tuxlux40.paperview.ui.theme.PvCoral
import io.github.tuxlux40.paperview.ui.theme.PvPrimaryLight
import io.github.tuxlux40.paperview.ui.theme.PvSlate
import io.github.tuxlux40.paperview.ui.theme.PvSlateLight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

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
                Text(stringResource(R.string.log_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    val severityCounts = remember(entries) { SyslogFilter.severityCounts(entries.filterNot { it.isMeta }) }
    val tagCounts = remember(entries) { SyslogFilter.tagCounts(entries) }
    val totalEntries = remember(entries) { entries.count { !it.isMeta } }
    val locale = LocalConfiguration.current.locales[0]
    val number = remember(locale) { NumberFormat.getIntegerInstance(locale) }

    LaunchedEffect(visible.size, searchQuery) {
        onMatchCountChanged(if (searchQuery.isBlank()) 0 else visible.count { !it.isMeta })
    }

    Column(modifier.fillMaxSize()) {
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                ModeChip(stringResource(R.string.log_chip_count, stringResource(R.string.log_chip_all), number.format(totalEntries)), selectedSeverities.isEmpty()) {
                    selectedSeverities = emptySet()
                }
            }
            item {
                ModeChip(stringResource(R.string.log_chip_count, stringResource(R.string.severity_error), number.format(severityCounts[LogSeverity.ERROR] ?: 0)), LogSeverity.ERROR in selectedSeverities) {
                    selectedSeverities = toggle(selectedSeverities, LogSeverity.ERROR)
                }
            }
            item {
                ModeChip(stringResource(R.string.log_chip_count, stringResource(R.string.severity_warn), number.format(severityCounts[LogSeverity.WARN] ?: 0)), LogSeverity.WARN in selectedSeverities) {
                    selectedSeverities = toggle(selectedSeverities, LogSeverity.WARN)
                }
            }
            item {
                ModeChip(stringResource(R.string.log_chip_count, stringResource(R.string.severity_info), number.format(severityCounts[LogSeverity.INFO] ?: 0)), LogSeverity.INFO in selectedSeverities) {
                    selectedSeverities = toggle(selectedSeverities, LogSeverity.INFO)
                }
            }
            item {
                ModeChip(stringResource(R.string.log_chip_count, stringResource(R.string.severity_debug), number.format(severityCounts[LogSeverity.DEBUG] ?: 0)), LogSeverity.DEBUG in selectedSeverities) {
                    selectedSeverities = toggle(selectedSeverities, LogSeverity.DEBUG)
                }
            }
        }

        if (tagCounts.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    Text(
                        text = stringResource(R.string.log_services),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 2.dp)
                    )
                }
                items(tagCounts, key = { it.first }) { (tag, count) ->
                    ModeChip("$tag ${number.format(count)}", tag in selectedTags) {
                        selectedTags = if (tag in selectedTags) selectedTags - tag else selectedTags + tag
                    }
                }
            }
        }

        FilterField(
            value = filter,
            placeholder = stringResource(R.string.log_filter_placeholder),
            counter = "${number.format(visible.count { !it.isMeta })} / ${number.format(totalEntries)}",
            onValueChange = { filter = it }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ModeChip(if (compact) stringResource(R.string.log_compact) else stringResource(R.string.log_full), compact) { compact = !compact }
            ModeChip(if (newestFirst) stringResource(R.string.log_newest_first) else stringResource(R.string.log_oldest_first), newestFirst) { newestFirst = !newestFirst }
        }

        val gutterDigits = remember(entries.size) {
            (entries.maxOfOrNull { it.lineNumber } ?: 1).toString().length.coerceAtLeast(2)
        }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            itemsIndexed(visible, key = { _, entry -> entry.lineNumber }) { index, entry ->
                if (entry.isMeta) {
                    MetaRow(entry, state, isDark, index)
                } else {
                    LogRow(entry, state, isDark, compact, gutterDigits, index)
                }
            }
            item { Spacer(Modifier.height(28.dp)) }
        }
    }
}

private fun toggle(current: Set<LogSeverity>, value: LogSeverity): Set<LogSeverity> =
    if (value in current) current - value else current + value

private fun severityColor(severity: LogSeverity, isDark: Boolean): Color = when (severity) {
    LogSeverity.ERROR -> if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
    LogSeverity.WARN -> if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
    LogSeverity.INFO -> if (isDark) Color(0xFF34D399) else Color(0xFF047857)
    LogSeverity.DEBUG -> if (isDark) PvPrimaryLight else Color(0xFF2563EB)
    LogSeverity.OTHER -> if (isDark) PvSlateLight else PvSlate
}

private fun accentBarColor(severity: LogSeverity, isDark: Boolean): Color = when (severity) {
    LogSeverity.ERROR -> PvCoral
    LogSeverity.WARN -> PvAmber
    LogSeverity.INFO -> PvEmerald
    LogSeverity.DEBUG -> PvPrimaryLight
    LogSeverity.OTHER -> if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
}

@Composable
private fun severityBadge(severity: LogSeverity): String = stringResource(
    when (severity) {
        LogSeverity.ERROR -> R.string.severity_badge_error
        LogSeverity.WARN -> R.string.severity_badge_warn
        LogSeverity.INFO -> R.string.severity_badge_info
        LogSeverity.DEBUG -> R.string.severity_badge_debug
        LogSeverity.OTHER -> R.string.severity_badge_other
    }
)

private val tagPaletteDark = listOf(
    Color(0xFF60A5FA), // Kobalt
    Color(0xFFA78BFA), // Violett
    Color(0xFF2DD4BF), // Blaugrün
    Color(0xFF22D3EE), // Cyan
    Color(0xFFFBBF24), // Bernsteingold
    Color(0xFFF472B6)  // Rosa
)

private val tagPaletteLight = listOf(
    Color(0xFF1D4ED8),
    Color(0xFF6D28D9),
    Color(0xFF0F766E),
    Color(0xFF0E7490),
    Color(0xFFB45309),
    Color(0xFFBE185D)
)

/** Deterministic, readable color for a tag or service name. */
internal fun tagColor(tag: String, isDark: Boolean): Color {
    val palette = if (isDark) tagPaletteDark else tagPaletteLight
    return palette[abs(tag.hashCode() % palette.size)]
}

private fun zebraColor(index: Int, isDark: Boolean): Color = when {
    index % 2 == 0 && isDark -> Color(0xFF000000)
    index % 2 == 1 && isDark -> Color(0xFF0E1117)
    index % 2 == 0 -> Color(0xFFFFFFFF)
    else -> Color(0xFFF3F6FA)
}

private fun rowBackground(entry: LogEntry, index: Int, isDark: Boolean): Color {
    val base = zebraColor(index, isDark)
    val tint = when (entry.severity) {
        LogSeverity.ERROR -> PvCoral
        LogSeverity.WARN -> PvAmber
        else -> return base
    }
    val alpha = if (isDark) 0.10f else 0.09f
    return blend(base, tint, alpha)
}

private fun blend(base: Color, tint: Color, alpha: Float): Color = Color(
    red = base.red * (1 - alpha) + tint.red * alpha,
    green = base.green * (1 - alpha) + tint.green * alpha,
    blue = base.blue * (1 - alpha) + tint.blue * alpha,
    alpha = 1f
)

@Composable
private fun MetaRow(entry: LogEntry, state: ViewerState, isDark: Boolean, index: Int) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(if (isDark) Color(0xFF141821) else Color(0xFFE8EDF5)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1))
        )
        Text(
            text = entry.message,
            color = muted,
            fontFamily = FontFamily.Monospace,
            fontStyle = FontStyle.Italic,
            fontSize = (11f * state.fontScale).sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SeverityBadge(entry: LogEntry, isDark: Boolean, fontScale: Float) {
    val color = severityColor(entry.severity, isDark)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(color.copy(alpha = if (isDark) 0.18f else 0.14f))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(
            text = severityBadge(entry.severity),
            color = color,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (9.5f * fontScale).sp,
            maxLines = 1
        )
    }
}

@Composable
private fun LogRow(
    entry: LogEntry,
    state: ViewerState,
    isDark: Boolean,
    compact: Boolean,
    gutterDigits: Int,
    index: Int
) {
    val fontSize = (12.5f * state.fontScale).sp
    val metaSize = (10.5f * state.fontScale).sp
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val tagTint = entry.tag?.let { tagColor(it, isDark) } ?: muted

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(rowBackground(entry, index, isDark)),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(accentBarColor(entry.severity, isDark))
        )
        if (state.showLineNumbers) {
            Text(
                text = entry.lineNumber.toString().padStart(gutterDigits, ' '),
                color = muted.copy(alpha = 0.8f),
                fontFamily = FontFamily.Monospace,
                fontSize = (10.5f * state.fontScale).sp,
                modifier = Modifier
                    .padding(top = 5.dp)
                    .width((gutterDigits * 7 + 8).dp)
            )
        }
        Column(
            Modifier
                .weight(1f)
                .padding(start = 8.dp, end = 10.dp, top = 4.dp, bottom = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SeverityBadge(entry, isDark, state.fontScale)
                if (entry.tag != null) {
                    Text(
                        text = entry.tag,
                        color = tagTint,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = (11.5f * state.fontScale).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                val meta = buildString {
                    if (compact) {
                        entry.timestamp?.let { append(shortTimestamp(it)) }
                    } else {
                        entry.timestamp?.let { append(it) }
                        entry.host?.let { if (isNotEmpty()) append("  "); append(it) }
                        if (entry.pid != null || entry.tid != null) {
                            if (isNotEmpty()) append("  ")
                            append(entry.pid ?: "-")
                            entry.tid?.let { append('/').append(it) }
                        } else {
                            entry.pid?.let { if (isNotEmpty()) append("  "); append(it) }
                        }
                    }
                }
                if (meta.isNotEmpty()) {
                    if (entry.tag != null) {
                        Text("·", color = muted.copy(alpha = 0.6f), fontSize = metaSize)
                    }
                    Text(
                        text = meta,
                        color = muted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = metaSize,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            val message = entry.message.ifBlank { if (entry.tag == null) entry.rawLine else "" }
            if (message.isNotEmpty()) {
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontFamily = FontFamily.Monospace,
                    fontSize = fontSize,
                    softWrap = state.wordWrap,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
            entry.continuation.forEach { cont ->
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = muted)) { append(cont) }
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = fontSize,
                    softWrap = state.wordWrap
                )
            }
        }
    }
}

/** Compact mode shows only the time of day, for example "21:23:01.732". */
private fun shortTimestamp(timestamp: String): String {
    val match = Regex("""\d{2}:\d{2}:\d{2}(?:[.,]\d+)?""").find(timestamp)
    return match?.value ?: timestamp
}
