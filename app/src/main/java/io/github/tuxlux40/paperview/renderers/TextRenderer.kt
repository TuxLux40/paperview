package io.github.tuxlux40.paperview.renderers

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.tuxlux40.paperview.core.DocumentFormat
import io.github.tuxlux40.paperview.core.DocumentRenderer
import io.github.tuxlux40.paperview.core.LoadedDocument
import io.github.tuxlux40.paperview.core.ViewerState

class TextRenderer : DocumentRenderer {
    override val format: DocumentFormat = DocumentFormat.PlainText

    @Composable
    override fun Content(
        document: LoadedDocument,
        state: ViewerState,
        isDark: Boolean,
        onMatchCountChanged: (Int) -> Unit,
        onJsToggleRequest: () -> Unit,
        modifier: Modifier
    ) {
        RawSourceView(
            document = document,
            state = state,
            isDark = isDark,
            onMatchCountChanged = onMatchCountChanged,
            modifier = modifier
        )
    }
}
