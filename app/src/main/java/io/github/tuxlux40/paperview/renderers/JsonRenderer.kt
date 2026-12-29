package io.github.tuxlux40.paperview.renderers

import androidx.compose.ui.res.stringResource
import io.github.tuxlux40.paperview.R

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tuxlux40.paperview.core.DocumentFormat
import io.github.tuxlux40.paperview.core.DocumentRenderer
import io.github.tuxlux40.paperview.core.LoadedDocument
import io.github.tuxlux40.paperview.core.SearchUtils
import io.github.tuxlux40.paperview.core.ViewerState
import io.github.tuxlux40.paperview.renderers.json.JsonParseResult
import io.github.tuxlux40.paperview.renderers.json.JsonErrorKind
import io.github.tuxlux40.paperview.renderers.json.JsonParseError
import io.github.tuxlux40.paperview.renderers.json.JsonParser
import io.github.tuxlux40.paperview.renderers.json.JsonRow
import io.github.tuxlux40.paperview.renderers.json.JsonTree
import io.github.tuxlux40.paperview.renderers.json.JsonValue
import io.github.tuxlux40.paperview.ui.theme.PvAmber
import io.github.tuxlux40.paperview.ui.theme.PvEmerald
import io.github.tuxlux40.paperview.ui.theme.PvPrimaryBright
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class JsonMode { TREE, PRETTY }

private data class ParsedJson(
    val result: JsonParseResult,
    val pretty: String
)

class JsonRenderer : DocumentRenderer {
    override val format: DocumentFormat = DocumentFormat.Json

    override fun sniff(content: String): Boolean = JsonParser.looksLikeJson(content)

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

        val parsed by produceState<ParsedJson?>(initialValue = null, document.rawText) {
            value = withContext(Dispatchers.Default) {
                when (val result = JsonParser.parseDocument(document.rawText)) {
                    is JsonParseResult.Ok -> ParsedJson(result, JsonParser.pretty(result.value))
                    is JsonParseResult.Err -> ParsedJson(result, document.rawText)
                }
            }
        }

        val current = parsed
        if (current == null) {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.json_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return
        }

        when (val result = current.result) {
            is JsonParseResult.Err -> {
                Column(modifier.fillMaxSize()) {
                    ParseErrorBanner(
                        text = stringResource(
                            R.string.json_error_banner,
                            result.error.line,
                            result.error.column,
                            jsonErrorText(result.error)
                        )
                    )
                    RawSourceView(
                        document = document,
                        state = state,
                        isDark = isDark,
                        onMatchCountChanged = onMatchCountChanged,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            is JsonParseResult.Ok -> JsonDocumentView(
                root = result.value,
                jsonLines = result.jsonLines,
                pretty = current.pretty,
                state = state,
                isDark = isDark,
                onMatchCountChanged = onMatchCountChanged,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun ParseErrorBanner(text: String) {
    Text(
        text = text,
        color = Color.White,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .background(PvPrimaryBright)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
private fun JsonDocumentView(
    root: JsonValue,
    jsonLines: Boolean,
    pretty: String,
    state: ViewerState,
    isDark: Boolean,
    onMatchCountChanged: (Int) -> Unit,
    modifier: Modifier
) {
    var mode by remember { mutableStateOf(JsonMode.TREE) }
    var filter by remember { mutableStateOf("") }
    var expanded by remember(root) { mutableStateOf(JsonTree.defaultExpanded(root)) }
    val context = LocalContext.current
    val query = filter.trim()

    val rows = remember(root, expanded, query, mode) {
        if (mode == JsonMode.TREE) JsonTree.flatten(root, expanded, query, if (jsonLines) "JSONL" else null) else emptyList()
    }
    val prettyLines = remember(pretty) { pretty.split('\n') }
    val visiblePretty = remember(prettyLines, query) {
        if (query.isEmpty()) prettyLines else prettyLines.filter { it.contains(query, ignoreCase = true) }
    }
    val matchCount = remember(root, query, mode, visiblePretty) {
        when {
            query.isEmpty() -> 0
            mode == JsonMode.TREE -> JsonTree.countMatches(root, query)
            else -> visiblePretty.size
        }
    }
    LaunchedEffect(matchCount, query) { onMatchCountChanged(matchCount) }

    Column(modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ModeChip(stringResource(R.string.json_mode_tree), mode == JsonMode.TREE) { mode = JsonMode.TREE }
            ModeChip(stringResource(R.string.json_mode_formatted), mode == JsonMode.PRETTY) { mode = JsonMode.PRETTY }
            if (mode == JsonMode.TREE) {
                ModeChip(stringResource(R.string.json_expand_all), false) { expanded = JsonTree.containerIds(root) }
                ModeChip(stringResource(R.string.json_collapse_all), false) { expanded = emptySet() }
            }
            ModeChip(stringResource(R.string.copy), false) {
                copyText(context, "JSON", pretty)
            }
        }
        FilterField(
            value = filter,
            placeholder = stringResource(R.string.json_filter_placeholder),
            counter = if (query.isEmpty()) null else stringResource(R.string.json_matches, matchCount),
            onValueChange = { filter = it }
        )

        if (mode == JsonMode.TREE) {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(rows, key = { it.id }) { row ->
                    JsonTreeRow(
                        row = row,
                        state = state,
                        isDark = isDark,
                        onToggle = {
                            if (row.container && !row.closing) {
                                expanded = if (row.id in expanded) expanded - row.id else expanded + row.id
                            }
                        },
                        onCopy = { copyText(context, "JSON", JsonParser.pretty(row.value)) }
                    )
                }
                item { Spacer(Modifier.height(28.dp)) }
            }
        } else {
            PrettyJsonList(
                lines = visiblePretty,
                state = state,
                isDark = isDark,
                query = query
            )
        }
    }
}

@Composable
private fun JsonTreeRow(
    row: JsonRow,
    state: ViewerState,
    isDark: Boolean,
    onToggle: () -> Unit,
    onCopy: () -> Unit
) {
    val keyColor = PvPrimaryBright
    val muted = if (isDark) Color(0xFF8E8E93) else Color(0xFF6B7280)
    val fontSize = (13.5f * state.fontScale).sp
    val indent = (row.depth * 14).dp
    Row(
        modifier = Modifier
            .then(if (state.wordWrap) Modifier.fillMaxWidth() else Modifier)
            .clickable(onClick = onToggle)
            .padding(start = 10.dp + indent, end = 10.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.Top
    ) {
        val marker = when {
            row.closing -> " "
            row.container && row.childCount > 0 -> if (row.expanded) "▾" else "▸"
            else -> " "
        }
        Text(marker, color = muted, fontFamily = FontFamily.Monospace, fontSize = fontSize, modifier = Modifier.width(14.dp))
        val text = buildAnnotatedString {
            if (row.closing) {
                append(if (row.value is JsonValue.Arr) "]" else "}")
                return@buildAnnotatedString
            }
            if (row.keyLabel != null) {
                withStyle(SpanStyle(color = keyColor, fontWeight = FontWeight.SemiBold)) {
                    append(row.keyLabel)
                }
                append(": ")
            }
            if (row.container) {
                val summary = JsonTree.summary(row.value)
                withStyle(SpanStyle(color = muted, fontWeight = FontWeight.Bold)) { append(summary) }
                if (row.expanded) {
                    append(if (row.value is JsonValue.Arr) " [" else " {")
                }
            } else {
                appendScalar(row.value, isDark)
            }
        }
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontSize = fontSize,
            softWrap = state.wordWrap,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .weight(1f, fill = false)
                .clickable(onClick = onCopy)
        )
    }
}

private fun AnnotatedString.Builder.appendScalar(value: JsonValue, isDark: Boolean) {
    when (value) {
        is JsonValue.Str -> withStyle(SpanStyle(color = PvEmerald)) { append(JsonParser.quote(value.value)) }
        is JsonValue.Num -> withStyle(SpanStyle(color = PvAmber)) { append(value.raw) }
        is JsonValue.Bool -> withStyle(SpanStyle(color = if (isDark) Color(0xFFC4B5FD) else Color(0xFF6D28D9))) {
            append(if (value.value) "true" else "false")
        }
        JsonValue.Null -> withStyle(SpanStyle(color = if (isDark) Color(0xFF8E8E93) else Color(0xFF94A3B8))) { append("null") }
        else -> Unit
    }
}

@Composable
private fun PrettyJsonList(
    lines: List<String>,
    state: ViewerState,
    isDark: Boolean,
    query: String
) {
    val horiz = rememberScrollState()
    SelectionContainer {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .then(if (state.wordWrap) Modifier else Modifier.horizontalScroll(horiz))
        ) {
            items(lines.size) { idx ->
                val line = lines[idx]
                Row(Modifier.padding(horizontal = 12.dp, vertical = 1.dp)) {
                    if (state.showLineNumbers) {
                        Text(
                            text = (idx + 1).toString(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = FontFamily.Monospace,
                            fontSize = (12f * state.fontScale).sp,
                            modifier = Modifier.width(36.dp)
                        )
                    }
                    Text(
                        text = highlightJsonLine(line, isDark, query),
                        fontFamily = FontFamily.Monospace,
                        fontSize = (13.5f * state.fontScale).sp,
                        softWrap = state.wordWrap,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            item { Spacer(Modifier.height(28.dp)) }
        }
    }
}

private fun highlightJsonLine(line: String, isDark: Boolean, query: String): AnnotatedString {
    val colored = buildAnnotatedString {
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (c == '"') {
                val start = i
                i++
                while (i < line.length) {
                    if (line[i] == '\\') {
                        i += 2
                        continue
                    }
                    if (line[i] == '"') {
                        i++
                        break
                    }
                    i++
                }
                val token = line.substring(start, i.coerceAtMost(line.length))
                var j = i
                while (j < line.length && line[j] == ' ') j++
                val isKey = j < line.length && line[j] == ':'
                withStyle(SpanStyle(color = if (isKey) PvPrimaryBright else PvEmerald)) { append(token) }
            } else if (c == '-' || c.isDigit()) {
                val start = i
                i++
                while (i < line.length && (line[i].isDigit() || line[i] in ".eE+-")) i++
                withStyle(SpanStyle(color = PvAmber)) { append(line.substring(start, i)) }
            } else if (line.startsWith("true", i) || line.startsWith("false", i) || line.startsWith("null", i)) {
                val word = when {
                    line.startsWith("true", i) -> "true"
                    line.startsWith("false", i) -> "false"
                    else -> "null"
                }
                val color = if (word == "null") {
                    if (isDark) Color(0xFF8E8E93) else Color(0xFF94A3B8)
                } else {
                    if (isDark) Color(0xFFC4B5FD) else Color(0xFF6D28D9)
                }
                withStyle(SpanStyle(color = color)) { append(word) }
                i += word.length
            } else {
                append(c)
                i++
            }
        }
    }
    if (query.isEmpty()) return colored
    return buildAnnotatedString {
        append(colored)
        SearchUtils.findAllMatches(line, query, 50).forEach { m ->
            addStyle(SpanStyle(background = PvAmber.copy(alpha = 0.45f)), m.start, m.end)
        }
    }
}

@Composable
internal fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) PvPrimaryBright else MaterialTheme.colorScheme.surface
    val fg = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, if (selected) PvPrimaryBright else MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun FilterField(
    value: String,
    placeholder: String,
    counter: String?,
    onValueChange: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontSize = 13.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp),
                cursorBrush = SolidColor(PvPrimaryBright),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (counter != null) {
            Text(counter, color = PvPrimaryBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

internal fun copyText(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

@Composable
private fun jsonErrorText(error: JsonParseError): String = when (error.kind) {
    JsonErrorKind.EMPTY_DOCUMENT -> stringResource(R.string.json_err_empty)
    JsonErrorKind.TRAILING_CHARACTERS -> stringResource(R.string.json_err_trailing)
    JsonErrorKind.NESTING_TOO_DEEP -> stringResource(R.string.json_err_depth)
    JsonErrorKind.UNEXPECTED_END -> stringResource(R.string.json_err_unexpected_end)
    JsonErrorKind.UNEXPECTED_CHARACTER -> stringResource(R.string.json_err_unexpected_char, error.detail.orEmpty())
    JsonErrorKind.KEY_MUST_BE_STRING -> stringResource(R.string.json_err_key_string)
    JsonErrorKind.COLON_EXPECTED -> stringResource(R.string.json_err_colon)
    JsonErrorKind.TRAILING_COMMA -> stringResource(R.string.json_err_trailing_comma)
    JsonErrorKind.COMMA_OR_BRACE_EXPECTED -> stringResource(R.string.json_err_comma_or_brace)
    JsonErrorKind.COMMA_OR_BRACKET_EXPECTED -> stringResource(R.string.json_err_comma_or_bracket)
    JsonErrorKind.INCOMPLETE_ESCAPE -> stringResource(R.string.json_err_escape_incomplete)
    JsonErrorKind.INCOMPLETE_UNICODE_ESCAPE -> stringResource(R.string.json_err_unicode_incomplete)
    JsonErrorKind.INVALID_UNICODE_ESCAPE -> stringResource(R.string.json_err_unicode_invalid)
    JsonErrorKind.INVALID_ESCAPE -> stringResource(R.string.json_err_escape_invalid)
    JsonErrorKind.CONTROL_CHARACTER -> stringResource(R.string.json_err_control_char)
    JsonErrorKind.UNCLOSED_STRING -> stringResource(R.string.json_err_unterminated_string)
    JsonErrorKind.INCOMPLETE_NUMBER -> stringResource(R.string.json_err_number_incomplete)
    JsonErrorKind.INVALID_NUMBER -> stringResource(R.string.json_err_number_invalid)
    JsonErrorKind.DIGIT_AFTER_DECIMAL_EXPECTED -> stringResource(R.string.json_err_fraction_digit)
    JsonErrorKind.EXPONENT_EXPECTED -> stringResource(R.string.json_err_exponent)
    JsonErrorKind.INVALID_LITERAL -> stringResource(R.string.json_err_literal)
}
