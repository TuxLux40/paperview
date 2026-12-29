package io.github.tuxlux40.paperview.renderers

/**
 * Compact, zero-dependency, offline GFM Markdown -> HTML renderer.
 * Supports: headings (#..######), fenced code blocks, inline code, bold/italic/strikethrough,
 * blockquotes, ordered/unordered lists, task checkboxes, pipe tables, horizontal rules, and safe links.
 * Raw HTML tags in Markdown are escaped to prevent unintended markup injection.
 */
object MarkdownParser {

    fun toStyledHtml(markdown: String, isDark: Boolean, imageFallback: String = "Image", htmlLang: String = "en"): String {
        val bodyHtml = convert(markdown, imageFallback)
        val css = buildCss(isDark)
        return "<!DOCTYPE html>\n" +
            "<html lang=\"$htmlLang\"><head>\n" +
            "<meta charset=\"UTF-8\">\n" +
            "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0, maximum-scale=3.0\">\n" +
            "<style>" + css + "</style></head>\n" +
            "<body><article class=\"doc\">" + bodyHtml + "</article></body></html>"
    }

    private fun convert(raw: String, imageFallback: String): String {
        val lines = raw.replace("\r\n", "\n").replace("\r", "\n").split('\n')
        val out = StringBuilder(raw.length + 512)
        var i = 0
        var inParagraph = false
        val paraBuf = StringBuilder()

        fun flushParagraph() {
            if (inParagraph && paraBuf.isNotEmpty()) {
                out.append("<p>").append(formatInline(paraBuf.toString().trim(), imageFallback)).append("</p>\n")
                paraBuf.clear()
            }
            inParagraph = false
        }

        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trim()

            // Fenced code block
            if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
                flushParagraph()
                val fence = trimmed.take(3)
                val lang = trimmed.substring(3).trim().take(24)
                val codeLines = StringBuilder()
                i++
                while (i < lines.size && !lines[i].trim().startsWith(fence)) {
                    codeLines.append(escapeHtml(lines[i])).append('\n')
                    i++
                }
                i++
                val langBadge = if (lang.isNotEmpty()) {
                    "<div class=\"code-lang\">${escapeHtml(lang.uppercase())}</div>"
                } else ""
                out.append("<div class=\"code-wrap\">$langBadge<pre><code>$codeLines</code></pre></div>\n")
                continue
            }

            if (trimmed.isEmpty()) {
                flushParagraph()
                i++
                continue
            }

            if (HR_REGEX.matches(trimmed)) {
                flushParagraph()
                out.append("<hr>\n")
                i++
                continue
            }

            val headingMatch = HEADING_REGEX.matchEntire(trimmed)
            if (headingMatch != null) {
                flushParagraph()
                val level = headingMatch.groupValues[1].length.coerceIn(1, 6)
                val text = headingMatch.groupValues[2].trim().trimEnd('#').trim()
                out.append("<h$level>").append(formatInline(text, imageFallback)).append("</h$level>\n")
                i++
                continue
            }

            if (trimmed.startsWith(">")) {
                flushParagraph()
                val quoteLines = mutableListOf<String>()
                while (i < lines.size && lines[i].trim().startsWith(">")) {
                    quoteLines.add(lines[i].trim().removePrefix(">").removePrefix(" "))
                    i++
                }
                out.append("<blockquote>").append(convert(quoteLines.joinToString("\n"), imageFallback)).append("</blockquote>\n")
                continue
            }

            if (trimmed.contains('|') && i + 1 < lines.size && TABLE_SEP_REGEX.matches(lines[i + 1].trim())) {
                flushParagraph()
                val headers = splitTableRow(trimmed)
                val alignments = splitTableRow(lines[i + 1].trim()).map { sep ->
                    val s = sep.trim()
                    when {
                        s.startsWith(':') && s.endsWith(':') -> "center"
                        s.endsWith(':') -> "right"
                        else -> "left"
                    }
                }
                i += 2
                out.append("<div class=\"table-wrap\"><table><thead><tr>")
                headers.forEachIndexed { idx, cell ->
                    val align = alignments.getOrElse(idx) { "left" }
                    out.append("<th style=\"text-align:$align\">").append(formatInline(cell, imageFallback)).append("</th>")
                }
                out.append("</tr></thead><tbody>\n")
                while (i < lines.size && lines[i].trim().contains('|') && lines[i].trim().isNotEmpty()) {
                    val cells = splitTableRow(lines[i].trim())
                    out.append("<tr>")
                    for (c in headers.indices) {
                        val align = alignments.getOrElse(c) { "left" }
                        val cellText = cells.getOrElse(c) { "" }
                        out.append("<td style=\"text-align:$align\">").append(formatInline(cellText, imageFallback)).append("</td>")
                    }
                    out.append("</tr>\n")
                    i++
                }
                out.append("</tbody></table></div>\n")
                continue
            }

            if (UL_ITEM_REGEX.matches(line)) {
                flushParagraph()
                out.append("<ul>\n")
                while (i < lines.size) {
                    val m = UL_ITEM_REGEX.matchEntire(lines[i]) ?: break
                    val content = m.groupValues[2]
                    val taskMatch = TASK_REGEX.matchEntire(content)
                    if (taskMatch != null) {
                        val checked = taskMatch.groupValues[1].equals("x", ignoreCase = true)
                        val body = taskMatch.groupValues[2]
                        val cls = if (checked) "task done" else "task"
                        val mark = if (checked) "✓" else ""
                        out.append("<li class=\"$cls\"><span class=\"box\">$mark</span><span>")
                            .append(formatInline(body, imageFallback))
                            .append("</span></li>\n")
                    } else {
                        out.append("<li>").append(formatInline(content, imageFallback)).append("</li>\n")
                    }
                    i++
                }
                out.append("</ul>\n")
                continue
            }

            if (OL_ITEM_REGEX.matches(line)) {
                flushParagraph()
                out.append("<ol>\n")
                while (i < lines.size) {
                    val m = OL_ITEM_REGEX.matchEntire(lines[i]) ?: break
                    out.append("<li>").append(formatInline(m.groupValues[2], imageFallback)).append("</li>\n")
                    i++
                }
                out.append("</ol>\n")
                continue
            }

            if (inParagraph) {
                val prev = lines.getOrNull(i - 1) ?: ""
                if (prev.endsWith("  ")) paraBuf.append("\n") else paraBuf.append(' ')
            }
            paraBuf.append(trimmed)
            inParagraph = true
            i++
        }

        flushParagraph()
        return out.toString()
    }

    private fun splitTableRow(line: String): List<String> {
        val clean = line.trim().removePrefix("|").removeSuffix("|")
        return clean.split('|').map { it.trim() }
    }

    private fun formatInline(text: String, imageFallback: String): String {
        val codePlaceholders = mutableListOf<String>()
        var s = INLINE_CODE_REGEX.replace(text) { m ->
            val token = "\u0000CODE${codePlaceholders.size}\u0000"
            codePlaceholders.add("<code>${escapeHtml(m.groupValues[1])}</code>")
            token
        }

        s = escapeHtml(s)

        s = IMAGE_REGEX.replace(s) { m ->
            val alt = m.groupValues[1].ifBlank { imageFallback }
            "<span class=\"img-stub\">▣ $alt</span>"
        }

        s = LINK_REGEX.replace(s) { m ->
            val label = m.groupValues[1]
            val href = m.groupValues[2].trim()
            val safeHref = if (
                href.startsWith("http://") ||
                href.startsWith("https://") ||
                href.startsWith("#") ||
                href.startsWith("mailto:")
            ) href else "#"
            "<a href=\"$safeHref\">$label</a>"
        }

        s = BOLD_ITALIC_REGEX.replace(s) { "<strong><em>${it.groupValues[1]}</em></strong>" }
        s = BOLD_REGEX.replace(s) { "<strong>${it.groupValues[1]}${it.groupValues[2]}</strong>" }
        s = ITALIC_REGEX.replace(s) { "<em>${it.groupValues[1]}${it.groupValues[2]}</em>" }
        s = STRIKE_REGEX.replace(s) { "<del>${it.groupValues[1]}</del>" }
        s = s.replace("\n", "<br>")

        codePlaceholders.forEachIndexed { idx, html ->
            s = s.replace("\u0000CODE$idx\u0000", html)
        }
        return s
    }

    private fun escapeHtml(input: String): String =
        input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

    private fun buildCss(isDark: Boolean): String {
        val bg = if (isDark) "#000000" else "#F7F8FA"
        val fg = if (isDark) "#E6EAF2" else "#1A1A1A"
        val muted = if (isDark) "#9CA3AF" else "#64748B"
        val card = if (isDark) "#111318" else "#FFFFFF"
        val border = if (isDark) "#232936" else "#E5E9F0"
        val codeBg = if (isDark) "#181C24" else "#EEF1F6"
        val accent = if (isDark) "#60A5FA" else "#2563EB"
        val accentSoft = if (isDark) "rgba(96,165,250,0.16)" else "rgba(37,99,235,0.09)"
        val teal = if (isDark) "#34D399" else "#10B981"

        return buildString {
            append("* { box-sizing: border-box; } ")
            append("html, body { margin:0; padding:0; background:$bg; color:$fg; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif; font-size:16px; line-height:1.65; } ")
            append(".doc { max-width:780px; margin:0 auto; padding:20px 20px 64px; word-wrap:break-word; } ")
            append("h1,h2,h3,h4,h5,h6 { font-weight:800; line-height:1.25; letter-spacing:-0.02em; margin:1.4em 0 0.55em; color:$fg; } ")
            append("h1 { font-size:1.85em; margin-top:0.2em; padding-bottom:0.35em; border-bottom:1.5px solid $border; } ")
            append("h2 { font-size:1.4em; padding-bottom:0.25em; border-bottom:1px solid $border; } ")
            append("h3 { font-size:1.15em; } h4,h5,h6 { font-size:1em; color:$muted; } ")
            append("p { margin:0.7em 0; } a { color:$accent; text-decoration:none; border-bottom:1px solid $accentSoft; } ")
            append("strong { font-weight:700; } hr { border:0; height:1px; background:$border; margin:1.6em 0; } ")
            append("blockquote { margin:1em 0; padding:10px 16px; border-left:3px solid $accent; background:$accentSoft; border-radius:0 12px 12px 0; color:$muted; } ")
            append("blockquote p { margin:0.3em 0; } ul,ol { margin:0.7em 0; padding-left:1.4em; } li { margin:0.3em 0; } ")
            append("li.task { list-style:none; margin-left:-1.4em; display:flex; align-items:flex-start; gap:10px; } ")
            append("li.task .box { flex:0 0 18px; width:18px; height:18px; margin-top:4px; border-radius:5px; border:1.5px solid $border; display:inline-flex; align-items:center; justify-content:center; font-size:12px; font-weight:800; color:#000; } ")
            append("li.task.done .box { background:$teal; border-color:$teal; } ")
            append("li.task.done > span:last-child { color:$muted; text-decoration:line-through; } ")
            append("code { font-family:ui-monospace,SFMono-Regular,Menlo,Consolas,monospace; font-size:0.87em; padding:2px 6px; border-radius:6px; background:$codeBg; color:$fg; } ")
            append(".code-wrap { margin:1em 0; border-radius:16px; overflow:hidden; border:1px solid $border; background:$card; } ")
            append(".code-lang { font-size:10px; font-weight:800; letter-spacing:0.08em; color:$accent; padding:7px 14px; border-bottom:1px solid $border; background:$codeBg; } ")
            append("pre { margin:0; padding:14px; overflow-x:auto; background:$card; } ")
            append("pre code { padding:0; background:transparent; font-size:0.84em; line-height:1.55; } ")
            append(".table-wrap { margin:1em 0; overflow-x:auto; border-radius:14px; border:1px solid $border; background:$card; } ")
            append("table { width:100%; border-collapse:collapse; font-size:0.9em; } ")
            append("th,td { padding:9px 12px; border-bottom:1px solid $border; vertical-align:top; } ")
            append("th { font-weight:700; background:$codeBg; font-size:0.82em; text-transform:uppercase; letter-spacing:0.03em; color:$muted; } ")
            append("tr:last-child td { border-bottom:none; } ")
            append(".img-stub { display:inline-block; font-size:0.82em; color:$muted; background:$codeBg; border:1px solid $border; border-radius:8px; padding:2px 8px; }")
        }
    }

    private val HEADING_REGEX = Regex("^(#{1,6})\\s+(.+)$")
    private val HR_REGEX = Regex("^(-{3,}|\\*{3,}|_{3,})$")
    private val TABLE_SEP_REGEX = Regex("^\\|?\\s*:?-{3,}:?\\s*(\\|\\s*:?-{3,}:?\\s*)*\\|?$")
    private val UL_ITEM_REGEX = Regex("^(\\s*)[-*+]\\s+(.+)$")
    private val OL_ITEM_REGEX = Regex("^(\\s*)\\d+\\.\\s+(.+)$")
    private val TASK_REGEX = Regex("^\\[([ xX])\\]\\s+(.+)$")
    private val INLINE_CODE_REGEX = Regex("`([^`]+)`")
    private val IMAGE_REGEX = Regex("!\\[([^\\]]*)\\]\\([^)]+\\)")
    private val LINK_REGEX = Regex("\\[([^\\]]+)\\]\\(([^)\\s]+)[^)]*\\)")
    private val BOLD_ITALIC_REGEX = Regex("\\*\\*\\*(.+?)\\*\\*\\*")
    private val BOLD_REGEX = Regex("\\*\\*(.+?)\\*\\*|__(.+?)__")
    private val ITALIC_REGEX = Regex("(?<!\\*)\\*([^*\\n]+)\\*(?!\\*)|(?<!_)_([^_\\n]+)_(?!_)")
    private val STRIKE_REGEX = Regex("~~(.+?)~~")
}
