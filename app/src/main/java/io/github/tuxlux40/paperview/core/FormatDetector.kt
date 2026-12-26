package io.github.tuxlux40.paperview.core

import io.github.tuxlux40.paperview.renderers.json.JsonParser
import io.github.tuxlux40.paperview.renderers.syslog.SyslogParser

/**
 * Resolves the right [DocumentRenderer] using a predictable priority chain:
 * 1. Explicit non-generic file extension, including extensionless log names and rotated logs
 * 2. Specific MIME type (excluding generic octet-stream, star-slash-star and text/plain)
 * 3. Content sniffing, also for generic .txt files
 * 4. Fallback plain text renderer
 */
object FormatDetector {
    private val genericTextExtensions = setOf("txt", "text")

    fun detect(
        fileName: String?,
        mimeType: String?,
        sampleContent: String? = null
    ): DocumentRenderer {
        val baseName = fileName?.substringAfterLast('/')?.substringAfterLast('\\').orEmpty()
        if (SyslogParser.isLogFileName(baseName)) {
            RendererRegistry.findById("syslog")?.let { return it }
        }

        val ext = extensionOf(baseName)
        val genericExtension = ext == null || ext in genericTextExtensions

        if (!genericExtension && ext != null) {
            RendererRegistry.findByExtension(ext)?.let { return it }
        }

        val mime = mimeType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
        if (mime.isNotEmpty() && mime != "text/plain") {
            RendererRegistry.findByMimeType(mime)?.let { return it }
        }

        if (!sampleContent.isNullOrBlank()) {
            val snippet = sampleContent.take(64 * 1024)
            if (JsonParser.looksLikeJson(snippet) || (sampleContent.length > snippet.length && startsLikeJson(snippet) && JsonParser.looksLikeJson(sampleContent))) {
                RendererRegistry.findById("json")?.let { return it }
            }
            if (startsLikeJson(snippet) && sampleContent.length <= snippet.length && JsonParser.looksLikeJson(sampleContent)) {
                RendererRegistry.findById("json")?.let { return it }
            }
            if (SyslogParser.looksLikeSyslog(sampleContent.take(8192))) {
                RendererRegistry.findById("syslog")?.let { return it }
            }
            RendererRegistry.allRenderers()
                .firstOrNull { it.format.id != "json" && it.format.id != "syslog" && it.sniff(snippet.take(4096)) }
                ?.let { return it }
        }

        if (ext != null) {
            RendererRegistry.findByExtension(ext)?.let { return it }
        }
        if (mime == "text/plain") {
            RendererRegistry.findByMimeType(mime)?.let { return it }
        }
        return RendererRegistry.fallback()
    }

    private fun extensionOf(baseName: String): String? {
        if (baseName.isBlank() || !baseName.contains('.')) return null
        return baseName.substringAfterLast('.').lowercase().takeIf { it.isNotBlank() && it.length <= 12 }
    }

    private fun startsLikeJson(text: String): Boolean {
        val trimmed = text.trimStart().removePrefix("\uFEFF").trimStart()
        return trimmed.startsWith("{") || trimmed.startsWith("[")
    }
}
