package io.github.tuxlux40.paperview.renderers

import androidx.compose.runtime.Composable
import io.github.tuxlux40.paperview.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.github.tuxlux40.paperview.core.DocumentFormat
import io.github.tuxlux40.paperview.core.DocumentRenderer
import io.github.tuxlux40.paperview.core.LoadedDocument
import io.github.tuxlux40.paperview.core.ViewerState

class MarkdownRenderer : DocumentRenderer {
    override val format: DocumentFormat = DocumentFormat.Markdown

    override fun sniff(content: String): Boolean {
        val lines = content.lineSequence().take(30).toList()
        var score = 0
        if (lines.any { it.startsWith("# ") || it.startsWith("## ") }) score += 2
        if (lines.any { it.trim().startsWith("- [ ]") || it.trim().startsWith("- [x]") }) score += 2
        if (lines.any { it.trim().startsWith("```") }) score += 1
        if (content.contains("](")) score += 1
        return score >= 2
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
        } else {
            val imageFallback = stringResource(R.string.markdown_image_fallback)
            val htmlLang = LocalConfiguration.current.locales[0].language
            val html = remember(document.rawText, isDark, imageFallback, htmlLang) {
                MarkdownParser.toStyledHtml(
                markdown = document.rawText,
                isDark = isDark,
                imageFallback = imageFallback,
                htmlLang = htmlLang
            )
            }
            val textZoom = (100 * state.fontScale).toInt().coerceIn(70, 200)
            SandboxedWebView(
                html = html,
                isDark = isDark,
                jsEnabled = false,
                textZoomPercent = textZoom,
                searchQuery = if (state.searchVisible) state.searchQuery else "",
                searchNavigationTick = state.searchNavigationTick,
                searchNextDirection = state.searchNextDirection,
                onMatchCountChanged = onMatchCountChanged,
                modifier = modifier
            )
        }
    }
}
