package io.github.tuxlux40.paperview.core

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Contract for every pluggable document renderer.
 *
 * To add a new format (e.g. JSON, CSV, YAML, XML):
 * 1. Define a [DocumentFormat] descriptor.
 * 2. Implement [DocumentRenderer].
 * 3. Call [RendererRegistry.register] inside [RendererRegistry.init].
 */
interface DocumentRenderer {
    val format: DocumentFormat

    /**
     * Optional lightweight content sniff when neither file extension nor MIME type is definitive.
     * Return true only when the content clearly belongs to this format.
     */
    fun sniff(content: String): Boolean = false

    @Composable
    fun Content(
        document: LoadedDocument,
        state: ViewerState,
        isDark: Boolean,
        onMatchCountChanged: (Int) -> Unit,
        onJsToggleRequest: () -> Unit,
        modifier: Modifier
    )
}
