package io.github.tuxlux40.paperview.core

import io.github.tuxlux40.paperview.renderers.HtmlRenderer
import io.github.tuxlux40.paperview.renderers.JsonRenderer
import io.github.tuxlux40.paperview.renderers.MarkdownRenderer
import io.github.tuxlux40.paperview.renderers.SyslogRenderer
import io.github.tuxlux40.paperview.renderers.TextRenderer

/**
 * Central registry mapping [DocumentFormat] descriptors to their [DocumentRenderer] implementations.
 * Keeps format discovery, capabilities, and UI listing decoupled from the viewer screen.
 */
object RendererRegistry {
    private val renderers = mutableListOf<DocumentRenderer>()

    init {
        // Order determines sniff precedence: structured formats before generic fallback.
        register(HtmlRenderer())
        register(MarkdownRenderer())
        register(JsonRenderer())
        register(SyslogRenderer())
        register(TextRenderer())
    }

    fun register(renderer: DocumentRenderer) {
        renderers.removeAll { it.format.id == renderer.format.id }
        renderers.add(renderer)
    }

    fun allRenderers(): List<DocumentRenderer> = renderers.toList()

    fun allFormats(): List<DocumentFormat> = renderers.map { it.format }

    fun displayOrderedFormats(): List<DocumentFormat> =
        listOfNotNull(
            findById("txt")?.format,
            findById("md")?.format,
            findById("html")?.format,
            findById("json")?.format,
            findById("syslog")?.format
        ) + renderers.map { it.format }.filterNot { it.id in setOf("txt", "md", "html", "json", "syslog") }

    fun findById(id: String): DocumentRenderer? =
        renderers.firstOrNull { it.format.id.equals(id, ignoreCase = true) }

    fun findByExtension(extension: String): DocumentRenderer? {
        val ext = extension.lowercase().trimStart('.')
        if (ext.isEmpty()) return null
        return renderers.firstOrNull { ext in it.format.extensions }
    }

    fun findByMimeType(mimeType: String?): DocumentRenderer? {
        val clean = mimeType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
        if (clean.isEmpty() || clean == "application/octet-stream" || clean == "*/*") return null
        return renderers.firstOrNull { clean in it.format.mimeTypes }
    }

    fun fallback(): DocumentRenderer =
        findById("txt") ?: renderers.first()
}
