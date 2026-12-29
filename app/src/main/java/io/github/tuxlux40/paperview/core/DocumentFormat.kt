package io.github.tuxlux40.paperview.core

import androidx.compose.ui.graphics.Color

/**
 * Capability flags describing which viewer controls a format renderer supports.
 * Future renderers (JSON, CSV, XML, YAML, LOG, ...) opt into only the controls they need.
 */
data class FormatCapabilities(
    val supportsRawToggle: Boolean = false,
    val supportsWrapToggle: Boolean = true,
    val supportsLineNumbers: Boolean = true,
    val supportsFontFamilyToggle: Boolean = true,
    val supportsJsToggle: Boolean = false,
    val supportsSearch: Boolean = true
)

/**
 * Declarative descriptor for a supported document format.
 * Adding a new file type only requires adding a DocumentFormat entry and registering a DocumentRenderer.
 */
data class DocumentFormat(
    val id: String,
    val displayName: String,
    val badge: String,
    val description: String,
    val extensions: Set<String>,
    val mimeTypes: Set<String>,
    val accentColor: Color,
    val capabilities: FormatCapabilities = FormatCapabilities()
) {
    companion object {
        val PlainText = DocumentFormat(
            id = "txt",
            displayName = "Textdatei",
            badge = "TXT",
            description = "Reiner Text mit Zeilenumbruch & Zeilennummern",
            extensions = setOf("txt", "text", "ini", "cfg", "conf"),
            mimeTypes = setOf("text/plain"),
            accentColor = Color(0xFF64748B),
            capabilities = FormatCapabilities(
                supportsRawToggle = false,
                supportsWrapToggle = true,
                supportsLineNumbers = true,
                supportsFontFamilyToggle = true,
                supportsJsToggle = false,
                supportsSearch = true
            )
        )

        val Markdown = DocumentFormat(
            id = "md",
            displayName = "Markdown",
            badge = "MD",
            description = "Formatierte Vorschau mit Tabellen, Code & Checklisten",
            extensions = setOf("md", "markdown", "mdown", "mkd"),
            mimeTypes = setOf("text/markdown", "text/x-markdown"),
            accentColor = Color(0xFF8B5CF6),
            capabilities = FormatCapabilities(
                supportsRawToggle = true,
                supportsWrapToggle = true,
                supportsLineNumbers = true,
                supportsFontFamilyToggle = true,
                supportsJsToggle = false,
                supportsSearch = true
            )
        )

        val Html = DocumentFormat(
            id = "html",
            displayName = "HTML",
            badge = "HTML",
            description = "Isolierte Offline-Vorschau (JavaScript standardmäßig aus)",
            extensions = setOf("html", "htm", "xhtml"),
            mimeTypes = setOf("text/html", "application/xhtml+xml"),
            accentColor = Color(0xFF2563EB),
            capabilities = FormatCapabilities(
                supportsRawToggle = true,
                supportsWrapToggle = true,
                supportsLineNumbers = true,
                supportsFontFamilyToggle = true,
                supportsJsToggle = true,
                supportsSearch = true
            )
        )

        val Json = DocumentFormat(
            id = "json",
            displayName = "JSON",
            badge = "JSON",
            description = "Baumansicht, formatierte Ansicht, Filter und Quelltext",
            extensions = setOf("json", "jsonl", "ndjson"),
            mimeTypes = setOf("application/json", "text/json", "application/x-ndjson", "application/jsonlines"),
            accentColor = Color(0xFFD97706),
            capabilities = FormatCapabilities(
                supportsRawToggle = true,
                supportsWrapToggle = true,
                supportsLineNumbers = true,
                supportsFontFamilyToggle = false,
                supportsJsToggle = false,
                supportsSearch = true
            )
        )

        val Syslog = DocumentFormat(
            id = "syslog",
            displayName = "Protokolle",
            badge = "LOG",
            description = "Syslog und Android-Logcat mit Schweregrad-, Dienst- und Textfilter",
            extensions = setOf("log", "syslog", "out", "err"),
            mimeTypes = setOf("text/x-log", "application/x-syslog"),
            accentColor = Color(0xFF059669),
            capabilities = FormatCapabilities(
                supportsRawToggle = true,
                supportsWrapToggle = true,
                supportsLineNumbers = true,
                supportsFontFamilyToggle = false,
                supportsJsToggle = false,
                supportsSearch = true
            )
        )
    }
}
