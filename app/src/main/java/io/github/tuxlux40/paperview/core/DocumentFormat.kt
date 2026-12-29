package io.github.tuxlux40.paperview.core

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import io.github.tuxlux40.paperview.R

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
    @StringRes val displayNameRes: Int,
    val badge: String,
    @StringRes val descriptionRes: Int,
    val extensions: Set<String>,
    val mimeTypes: Set<String>,
    val accentColor: Color,
    val capabilities: FormatCapabilities = FormatCapabilities()
) {
    companion object {
        val PlainText = DocumentFormat(
            id = "txt",
            displayNameRes = R.string.format_txt_name,
            badge = "TXT",
            descriptionRes = R.string.format_txt_description,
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
            displayNameRes = R.string.format_md_name,
            badge = "MD",
            descriptionRes = R.string.format_md_description,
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
            displayNameRes = R.string.format_html_name,
            badge = "HTML",
            descriptionRes = R.string.format_html_description,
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
            displayNameRes = R.string.format_json_name,
            badge = "JSON",
            descriptionRes = R.string.format_json_description,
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
            displayNameRes = R.string.format_log_name,
            badge = "LOG",
            descriptionRes = R.string.format_log_description,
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
