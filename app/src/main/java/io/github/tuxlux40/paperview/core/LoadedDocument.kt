package io.github.tuxlux40.paperview.core

import android.net.Uri

data class LoadedDocument(
    val uri: Uri?,
    val fileName: String,
    val mimeType: String?,
    val sizeBytes: Long,
    val charsetName: String,
    val rawText: String,
    val lineCount: Int,
    val format: DocumentFormat,
    val truncated: Boolean = false,
    val isInlineText: Boolean = false
) {
    fun formattedSize(): String = formatByteSize(sizeBytes)
}

fun formatByteSize(bytes: Long): String {
    if (bytes < 0L) return "—"
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format("%.1f KB", bytes / 1024.0)
        else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
