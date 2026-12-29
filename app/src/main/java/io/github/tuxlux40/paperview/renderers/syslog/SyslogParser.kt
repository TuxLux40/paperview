package io.github.tuxlux40.paperview.renderers.syslog

enum class LogSeverity(val label: String) {
    ERROR("Fehler"),
    WARN("Warnung"),
    INFO("Info"),
    DEBUG("Debug"),
    OTHER("Sonstige")
}

data class LogEntry(
    val lineNumber: Int,
    val timestamp: String?,
    val host: String?,
    val tag: String?,
    val pid: String?,
    val severity: LogSeverity,
    val severityLabel: String?,
    val message: String,
    val rawLine: String,
    val continuation: List<String> = emptyList(),
    /** Thread ID of an Android logcat line. */
    val tid: String? = null,
    /** Header, metadata or buffer divider line (for example "--------- beginning of main"). */
    val isMeta: Boolean = false
) {
    fun searchableText(): String = buildString {
        append(rawLine)
        continuation.forEach { append('\n').append(it) }
    }
}

object SyslogParser {
    private val months = "Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec"

    private val rfc5424 = Regex(
        """^<(\d{1,3})>(\d{1,2})\s+(\S+)\s+(\S+)\s+(\S+)\s+(\S+)\s+(\S+)\s*(.*)$"""
    )
    private val priPrefix = Regex("""^<(\d{1,3})>""")
    private val rfc3164 = Regex(
        """^((?:$months)\s+\d{1,2}\s+\d{2}:\d{2}:\d{2})\s+(\S+)\s+(.*)$"""
    )
    private val isoStart = Regex(
        """^(\d{4}-\d{2}-\d{2}[T ]\d{2}:\d{2}:\d{2}(?:[.,]\d+)?(?:Z|[+-]\d{2}:?\d{2})?)\s*(.*)$"""
    )
    private val tagPid = Regex("""^([^\s:\[]+)(?:\[([^\]]+)\])?:\s?(.*)$""")
    private val bracketLevel = Regex(
        """(?i)\[(EMERG|EMERGENCY|ALERT|CRIT|CRITICAL|FATAL|ERROR|ERR|WARN|WARNING|NOTICE|INFO|DEBUG|TRACE)\]"""
    )
    private val wordLevel = Regex(
        """(?i)(?:^|\s)(EMERG|EMERGENCY|ALERT|CRIT|CRITICAL|FATAL|ERROR|ERR|WARN|WARNING|NOTICE|INFO|DEBUG|TRACE)(?=\s|:|$)"""
    )
    private val kvLevel = Regex(
        """(?i)\b(?:level|severity|lvl)\s*[=:]\s*"?(EMERG|EMERGENCY|ALERT|CRIT|CRITICAL|FATAL|ERROR|ERR|WARN|WARNING|NOTICE|INFO|DEBUG|TRACE)"?"""
    )
    private val continuationStart = Regex("""^(\s+|at\s+|Caused by:|\.\.\.\s|Suppressed:)""")

    // Android logcat, threadtime format: "MM-DD HH:MM:SS.mmm PID TID L TAG: message" (optional year and UID).
    private val logcatThreadtime = Regex(
        """^(?:(\d{4})-)?(\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\.\d{3,6})\s+(?:(\d+)\s+)?(\d+)\s+(\d+)\s+([VDIWEFSA])\s+(.*)$"""
    )
    // Android logcat, time format: "MM-DD HH:MM:SS.mmm L/TAG( PID): message".
    private val logcatTime = Regex(
        """^(?:\d{4}-)?(\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\.\d{3,6})\s+([VDIWEFSA])/(.+)$"""
    )
    // Android logcat, brief format: "L/TAG( PID): message".
    private val logcatBrief = Regex("""^([VDIWEFSA])/(.+?)\(\s*(\d+)\):\s?(.*)$""")
    private val logcatDivider = Regex("""^-{3,}\s*(beginning of|switch to)\b.*$""")
    private val bugreportMeta = Regex("""^(type|osVersion|flags|package|buffers|level|cmdline|build):\s.*$""")
    private val tagSeparator = Regex(""":\s""")

    fun parse(text: String): List<LogEntry> {
        if (text.isEmpty()) return emptyList()
        val lines = text.split('\n')
        val entries = ArrayList<LogEntry>()
        var pending: LogEntry? = null
        val cont = ArrayList<String>()

        fun flush() {
            val current = pending ?: return
            entries.add(if (cont.isEmpty()) current else current.copy(continuation = cont.toList()))
            cont.clear()
            pending = null
        }

        lines.forEachIndexed { index, line ->
            val lineNumber = index + 1
            if (line.isBlank()) {
                if (pending != null) cont.add(line) else {
                    // keep blank lines as their own neutral rows only when no entry is open
                }
                return@forEachIndexed
            }
            if (isMetaLine(line)) {
                flush()
                entries.add(
                    LogEntry(
                        lineNumber = lineNumber,
                        timestamp = null,
                        host = null,
                        tag = null,
                        pid = null,
                        severity = LogSeverity.OTHER,
                        severityLabel = null,
                        message = line.trim(),
                        rawLine = line,
                        isMeta = true
                    )
                )
                return@forEachIndexed
            }
            val parsed = parseLine(line, lineNumber)
            if (parsed != null) {
                flush()
                pending = parsed
            } else if (pending != null && isContinuation(line)) {
                cont.add(line)
            } else if (pending != null && !looksLikeNewRecord(line)) {
                cont.add(line)
            } else {
                flush()
                pending = LogEntry(
                    lineNumber = lineNumber,
                    timestamp = null,
                    host = null,
                    tag = null,
                    pid = null,
                    severity = detectSeverity(line).first,
                    severityLabel = detectSeverity(line).second,
                    message = line,
                    rawLine = line
                )
            }
        }
        flush()
        return entries
    }

    fun looksLikeSyslog(text: String): Boolean {
        if (looksLikeLogcat(text)) return true
        val sample = text.lineSequence().filter { it.isNotBlank() }.take(12).toList()
        if (sample.isEmpty()) return false
        val hits = sample.count { parseLine(it, 1) != null }
        return hits >= 1 && hits * 2 >= sample.size
    }

    /**
     * Detects Android logcat dumps, including bugreport-style headers such as "type: logcat"
     * and buffer dividers such as "--------- beginning of main", even when the file ends in .txt.
     */
    fun looksLikeLogcat(text: String): Boolean {
        val sample = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.take(60).toList()
        if (sample.isEmpty()) return false
        if (sample.any { it.equals("type: logcat", ignoreCase = true) }) return true
        val logcatLines = sample.count { isLogcatLine(it) }
        if (sample.any { logcatDivider.matches(it) } && logcatLines >= 1) return true
        val content = sample.count { !isMetaLine(it) }
        return logcatLines >= 2 && logcatLines * 2 >= content
    }

    fun isLogcatLine(line: String): Boolean {
        val t = line.trimEnd()
        return logcatThreadtime.matches(t) || logcatTime.matches(t) || logcatBrief.matches(t)
    }

    private fun isMetaLine(line: String): Boolean {
        val t = line.trim()
        return logcatDivider.matches(t) || bugreportMeta.matches(t)
    }

    fun isLogFileName(fileName: String?): Boolean {
        if (fileName.isNullOrBlank()) return false
        val name = fileName.substringAfterLast('/').lowercase()
        if (name == "syslog" || name == "messages" || name == "dmesg" || name == "kern.log" || name == "auth.log") return true
        if (name.endsWith(".log") || name.endsWith(".syslog")) return true
        // Rotated logs: auth.log.1, syslog.2, messages.1
        if (Regex("""^(syslog|messages|dmesg|kern\.log|auth\.log)(\.\d+)?$""").matches(name)) return true
        if (Regex("""\.log\.\d+$""").containsMatchIn(name)) return true
        if (Regex("""^(syslog|messages)\.\d+$""").matches(name)) return true
        return false
    }

    private fun isContinuation(line: String): Boolean = continuationStart.containsMatchIn(line)

    private fun looksLikeNewRecord(line: String): Boolean = parseLine(line, 1) != null

    private fun parseLine(line: String, lineNumber: Int): LogEntry? {
        val trimmed = line.trimEnd()
        parseLogcat(trimmed, line, lineNumber)?.let { return it }
        rfc5424.matchEntire(trimmed)?.let { m ->
            val pri = m.groupValues[1].toIntOrNull()
            val ts = m.groupValues[3].nilDash()
            val host = m.groupValues[4].nilDash()
            val app = m.groupValues[5].nilDash()
            val pid = m.groupValues[6].nilDash()
            var rest = m.groupValues[8]
            rest = stripStructuredData(rest)
            val textLevel = detectSeverity(rest)
            val sev = if (pri != null) severityFromPri(pri) else textLevel
            return LogEntry(
                lineNumber = lineNumber,
                timestamp = ts,
                host = host,
                tag = app,
                pid = pid,
                severity = sev.first,
                severityLabel = sev.second,
                message = rest.trim(),
                rawLine = line
            )
        }

        var body = trimmed
        var pri: Int? = null
        priPrefix.find(body)?.let {
            pri = it.groupValues[1].toIntOrNull()
            body = body.substring(it.range.last + 1)
        }

        rfc3164.matchEntire(body)?.let { m ->
            val ts = m.groupValues[1]
            val host = m.groupValues[2]
            val rest = m.groupValues[3]
            val tagMatch = tagPid.matchEntire(rest)
            val tag = tagMatch?.groupValues?.get(1)
            val pid = tagMatch?.groupValues?.get(2)?.ifBlank { null }
            val message = tagMatch?.groupValues?.get(3) ?: rest
            val textLevel = detectSeverity(message.ifBlank { rest })
            val sev = if (textLevel.first != LogSeverity.OTHER) textLevel
            else if (pri != null) severityFromPri(pri!!) else textLevel
            return LogEntry(lineNumber, ts, host, tag, pid, sev.first, sev.second, message, line)
        }

        isoStart.matchEntire(body)?.let { m ->
            val ts = m.groupValues[1]
            val rest = m.groupValues[2]
            val level = detectSeverity(rest)
            val (tag, pid, message) = splitIsoRest(rest)
            val sev = if (level.first != LogSeverity.OTHER) level
            else if (pri != null) severityFromPri(pri!!) else level
            return LogEntry(lineNumber, ts, null, tag, pid, sev.first, sev.second, message, line)
        }

        // Bare level-prefixed application logs: "INFO starting" or "level=error ..."
        val level = detectSeverity(body)
        if (level.first != LogSeverity.OTHER && (wordLevel.find(body)?.range?.first ?: 99) <= 1 || kvLevel.containsMatchIn(body)) {
            if (level.first != LogSeverity.OTHER) {
                return LogEntry(lineNumber, null, null, null, null, level.first, level.second, body, line)
            }
        }
        return null
    }


    private fun parseLogcat(trimmed: String, raw: String, lineNumber: Int): LogEntry? {
        logcatThreadtime.matchEntire(trimmed)?.let { m ->
            val year = m.groupValues[1]
            val ts = (if (year.isNotEmpty()) "$year-" else "") + m.groupValues[2]
            val uid = m.groupValues[3].ifBlank { null }
            val pid = m.groupValues[4]
            val tid = m.groupValues[5]
            val level = m.groupValues[6]
            val (tag, message) = splitLogcatTag(m.groupValues[7])
            return LogEntry(
                lineNumber = lineNumber,
                timestamp = ts,
                host = uid?.let { "UID $it" },
                tag = tag,
                pid = pid,
                severity = severityFromLogcat(level),
                severityLabel = level,
                message = message,
                rawLine = raw,
                tid = tid
            )
        }
        logcatTime.matchEntire(trimmed)?.let { m ->
            val ts = m.groupValues[1]
            val level = m.groupValues[2]
            val brief = logcatBrief.matchEntire("$level/${m.groupValues[3]}")
            val tag: String?
            val pid: String?
            val message: String
            if (brief != null) {
                tag = brief.groupValues[2].trim().ifBlank { null }
                pid = brief.groupValues[3]
                message = brief.groupValues[4]
            } else {
                val split = splitLogcatTag(m.groupValues[3])
                tag = split.first
                pid = null
                message = split.second
            }
            return LogEntry(lineNumber, ts, null, tag, pid, severityFromLogcat(level), level, message, raw)
        }
        logcatBrief.matchEntire(trimmed)?.let { m ->
            val level = m.groupValues[1]
            return LogEntry(
                lineNumber = lineNumber,
                timestamp = null,
                host = null,
                tag = m.groupValues[2].trim().ifBlank { null },
                pid = m.groupValues[3],
                severity = severityFromLogcat(level),
                severityLabel = level,
                message = m.groupValues[4],
                rawLine = raw
            )
        }
        return null
    }

    /**
     * Splits "TAG     : message" of a threadtime line. Very long tags can push the separator out,
     * for example "OptimoveSDK-r8-map-id-.../cFailed to get ..."; then the first token is the tag.
     */
    private fun splitLogcatTag(rest: String): Pair<String?, String> {
        val sep = tagSeparator.find(rest)
        if (sep != null) {
            val tag = rest.substring(0, sep.range.first).trim().ifBlank { null }
            return tag to rest.substring(sep.range.last + 1)
        }
        if (rest.endsWith(":")) return rest.dropLast(1).trim().ifBlank { null } to ""
        val space = rest.indexOf(' ')
        if (space > 0) return rest.substring(0, space) to rest.substring(space + 1).trimStart()
        return null to rest
    }

    private fun severityFromLogcat(level: String): LogSeverity = when (level) {
        "E", "F", "A" -> LogSeverity.ERROR
        "W" -> LogSeverity.WARN
        "I" -> LogSeverity.INFO
        "D", "V" -> LogSeverity.DEBUG
        else -> LogSeverity.OTHER
    }

    private fun splitIsoRest(rest: String): Triple<String?, String?, String> {
        var text = rest.trim()
        // Drop a leading bracketed level so the component can be read.
        val bracket = Regex("""^\[(?:[^\]]+)\]\s*""").find(text)
        var levelPrefix = ""
        if (bracket != null && bracketLevel.containsMatchIn(bracket.value)) {
            levelPrefix = bracket.value
            text = text.substring(bracket.range.last + 1)
        } else {
            val word = Regex(
                """(?i)^(EMERG|EMERGENCY|ALERT|CRIT|CRITICAL|FATAL|ERROR|ERR|WARN|WARNING|NOTICE|INFO|DEBUG|TRACE)\b\s*"""
            ).find(text)
            if (word != null) {
                levelPrefix = word.value
                text = text.substring(word.range.last + 1)
            }
        }
        val tagMatch = tagPid.matchEntire(text)
        if (tagMatch != null && tagMatch.groupValues[1].length <= 64 && !tagMatch.groupValues[1].contains('=')) {
            val tag = tagMatch.groupValues[1]
            val pid = tagMatch.groupValues[2].ifBlank { null }
            val msg = (levelPrefix + tagMatch.groupValues[3]).trim()
            return Triple(tag, pid, msg.ifBlank { text })
        }
        return Triple(null, null, (levelPrefix + text).trim().ifBlank { rest })
    }

    private fun stripStructuredData(rest: String): String {
        val s = rest.trimStart()
        if (s.startsWith("-")) return s.drop(1).trimStart()
        if (!s.startsWith("[")) return s
        var depth = 0
        var i = 0
        while (i < s.length) {
            when (s[i]) {
                '[' -> depth++
                ']' -> {
                    depth--
                    if (depth == 0) {
                        var j = i + 1
                        while (j < s.length && s[j] == ' ') j++
                        if (j < s.length && s[j] == '[') {
                            i = j
                            continue
                        }
                        return s.substring(i + 1).trimStart()
                    }
                }
            }
            i++
        }
        return s
    }

    fun detectSeverity(text: String): Pair<LogSeverity, String?> {
        val kv = kvLevel.find(text)
        val bracket = bracketLevel.find(text)
        val word = wordLevel.find(text)
        val token = kv?.groupValues?.get(1) ?: bracket?.groupValues?.get(1) ?: word?.groupValues?.get(1)
        if (token != null) return mapLevel(token) to token.uppercase()
        return LogSeverity.OTHER to null
    }

    private fun mapLevel(token: String): LogSeverity = when (token.uppercase()) {
        "EMERG", "EMERGENCY", "ALERT", "CRIT", "CRITICAL", "FATAL", "ERROR", "ERR" -> LogSeverity.ERROR
        "WARN", "WARNING" -> LogSeverity.WARN
        "NOTICE", "INFO" -> LogSeverity.INFO
        "DEBUG", "TRACE" -> LogSeverity.DEBUG
        else -> LogSeverity.OTHER
    }

    private fun severityFromPri(pri: Int): Pair<LogSeverity, String?> {
        val sev = pri and 7
        return when (sev) {
            0 -> LogSeverity.ERROR to "EMERG"
            1 -> LogSeverity.ERROR to "ALERT"
            2 -> LogSeverity.ERROR to "CRIT"
            3 -> LogSeverity.ERROR to "ERROR"
            4 -> LogSeverity.WARN to "WARN"
            5 -> LogSeverity.INFO to "NOTICE"
            6 -> LogSeverity.INFO to "INFO"
            7 -> LogSeverity.DEBUG to "DEBUG"
            else -> LogSeverity.OTHER to null
        }
    }

    private fun String.nilDash(): String? = if (this == "-" || isBlank()) null else this
}

object SyslogFilter {
    fun apply(
        entries: List<LogEntry>,
        severities: Set<LogSeverity>,
        tags: Set<String>,
        query: String,
        newestFirst: Boolean
    ): List<LogEntry> {
        val q = query.trim()
        val filtered = entries.filter { entry ->
            if (entry.isMeta) return@filter q.isEmpty() || entry.rawLine.contains(q, ignoreCase = true)
            val sevOk = severities.isEmpty() || entry.severity in severities
            val tagOk = tags.isEmpty() || (entry.tag != null && entry.tag in tags)
            val textOk = q.isEmpty() || entry.searchableText().contains(q, ignoreCase = true)
            sevOk && tagOk && textOk
        }
        return if (newestFirst) filtered.asReversed() else filtered
    }

    fun severityCounts(entries: List<LogEntry>): Map<LogSeverity, Int> {
        val counts = LogSeverity.entries.associateWith { 0 }.toMutableMap()
        entries.forEach { counts[it.severity] = (counts[it.severity] ?: 0) + 1 }
        return counts
    }

    fun tagCounts(entries: List<LogEntry>, limit: Int = 12): List<Pair<String, Int>> {
        return entries.mapNotNull { it.tag }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(limit)
            .map { it.key to it.value }
    }
}
