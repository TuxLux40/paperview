package io.github.tuxlux40.paperview.core

/**
 * Resolves the right [DocumentRenderer] using a predictable priority chain:
 * 1. Explicit file extension (most reliable on Android where MIME can be wrong or octet-stream)
 * 2. Specific MIME type (excluding generic octet-stream / star-slash-star)
 * 3. Lightweight content sniffing via registered renderers
 * 4. Fallback plain text renderer
 */
object FormatDetector {
    fun detect(
        fileName: String?,
        mimeType: String?,
        sampleContent: String? = null
    ): DocumentRenderer {
        val ext = fileName
            ?.substringAfterLast('.', missingDelimiterValue = "")
            ?.takeIf { it.isNotBlank() && it.length <= 12 }
        if (!ext.isNullOrBlank()) {
            RendererRegistry.findByExtension(ext)?.let { return it }
        }

        RendererRegistry.findByMimeType(mimeType)?.let { return it }

        if (!sampleContent.isNullOrBlank()) {
            val snippet = sampleContent.take(4096)
            RendererRegistry.allRenderers()
                .firstOrNull { it.sniff(snippet) }
                ?.let { return it }
        }

        return RendererRegistry.fallback()
    }
}
