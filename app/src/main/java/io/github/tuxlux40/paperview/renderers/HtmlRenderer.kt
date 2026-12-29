package io.github.tuxlux40.paperview.renderers

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.tuxlux40.paperview.R
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tuxlux40.paperview.core.DocumentFormat
import io.github.tuxlux40.paperview.core.DocumentRenderer
import io.github.tuxlux40.paperview.core.LoadedDocument
import io.github.tuxlux40.paperview.core.ViewerState
import io.github.tuxlux40.paperview.ui.theme.PvEmerald
import io.github.tuxlux40.paperview.ui.theme.PvAmber

class HtmlRenderer : DocumentRenderer {
    override val format: DocumentFormat = DocumentFormat.Html

    override fun sniff(content: String): Boolean {
        val head = content.trimStart().take(256).lowercase()
        return head.startsWith("<!doctype html") ||
            head.startsWith("<html") ||
            (head.contains("<head") && head.contains("<body"))
    }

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
            RawSourceView(
                document = document,
                state = state,
                isDark = isDark,
                onMatchCountChanged = onMatchCountChanged,
                modifier = modifier
            )
            return
        }

        val preparedHtml = remember(document.rawText, isDark) {
            prepareOfflineHtml(document.rawText, isDark)
        }
        val textZoom = (100 * state.fontScale).toInt().coerceIn(70, 200)
        val hasScriptTag = remember(document.rawText) {
            SCRIPT_TAG_REGEX.containsMatchIn(document.rawText)
        }

        Column(modifier = modifier.fillMaxSize()) {
            if (hasScriptTag || state.jsEnabled) {
                val pillBg = if (state.jsEnabled) PvAmber.copy(alpha = 0.14f) else PvEmerald.copy(alpha = 0.12f)
                val pillColor = if (state.jsEnabled) PvAmber else PvEmerald
                val label = if (state.jsEnabled) {
                    stringResource(R.string.js_active_banner)
                } else {
                    stringResource(R.string.js_detected_banner)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(pillBg)
                        .border(1.dp, pillColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label,
                        color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Text(
                        text = if (state.jsEnabled) stringResource(R.string.js_block) else stringResource(R.string.js_allow),
                        color = if (state.jsEnabled) PvAmber else PvAmber,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onJsToggleRequest)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            SandboxedWebView(
                html = preparedHtml,
                isDark = isDark,
                jsEnabled = state.jsEnabled,
                textZoomPercent = textZoom,
                searchQuery = if (state.searchVisible) state.searchQuery else "",
                searchNavigationTick = state.searchNavigationTick,
                searchNextDirection = state.searchNextDirection,
                onMatchCountChanged = onMatchCountChanged,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    private fun prepareOfflineHtml(raw: String, isDark: Boolean): String {
        val lower = raw.lowercase()
        val hasExplicitColors = lower.contains("prefers-color-scheme") || lower.contains("background")
        val fallbackStyle = if (!hasExplicitColors) {
            val bg = if (isDark) "#000000" else "#F7F8FA"
            val fg = if (isDark) "#E6EAF2" else "#1A1A1A"
            val border = if (isDark) "#232936" else "#E5E9F0"
            val codeBg = if (isDark) "#111318" else "#EEF1F6"
            val scheme = if (isDark) "dark" else "light"
            "<style data-paperview>" +
                ":root { color-scheme: $scheme; } " +
                "html, body { background:$bg; color:$fg; font-family:-apple-system,Roboto,sans-serif; line-height:1.6; padding:14px; margin:0 auto; max-width:820px; word-wrap:break-word; } " +
                "a { color:#2563EB; } " +
                "pre, code { background:$codeBg; border-radius:8px; } pre { padding:12px; overflow-x:auto; } " +
                "table { border-collapse:collapse; width:100%; overflow-x:auto; display:block; } " +
                "th, td { border:1px solid $border; padding:6px 10px; }" +
                "</style>"
        } else ""

        val viewportMeta = if (!lower.contains("name=\"viewport\"") && !lower.contains("name='viewport'")) {
            "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">"
        } else ""

        return when {
            lower.contains("<head") -> raw.replaceFirst(HEAD_OPEN_REGEX, "$0$viewportMeta$fallbackStyle")
            lower.contains("<html") -> raw.replaceFirst(HTML_OPEN_REGEX, "$0<head><meta charset=\"UTF-8\">$viewportMeta$fallbackStyle</head>")
            else -> "<!DOCTYPE html><html><head><meta charset=\"UTF-8\">$viewportMeta$fallbackStyle</head><body>$raw</body></html>"
        }
    }

    companion object {
        private val SCRIPT_TAG_REGEX = Regex("<script\\b", RegexOption.IGNORE_CASE)
        private val HEAD_OPEN_REGEX = Regex("<head[^>]*>", RegexOption.IGNORE_CASE)
        private val HTML_OPEN_REGEX = Regex("<html[^>]*>", RegexOption.IGNORE_CASE)
    }
}
