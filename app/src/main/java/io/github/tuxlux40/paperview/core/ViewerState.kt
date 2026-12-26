package io.github.tuxlux40.paperview.core

/**
 * Ephemeral viewer controls for the active document session.
 */
data class ViewerState(
    val fontScale: Float = 1.0f,
    val showRaw: Boolean = false,
    val wordWrap: Boolean = true,
    val showLineNumbers: Boolean = false,
    val useMonospace: Boolean = true,
    val jsEnabled: Boolean = false,
    val searchVisible: Boolean = false,
    val searchQuery: String = "",
    val activeMatchIndex: Int = 0,
    val matchCount: Int = 0,
    val searchNavigationTick: Int = 0,
    val searchNextDirection: Boolean = true
)
