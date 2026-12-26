package io.github.tuxlux40.paperview.renderers.json

/**
 * Pure-Kotlin JSON model and recursive-descent parser.
 * No Android dependencies, so JVM unit tests can run without Robolectric.
 * Supports one JSON document and JSON Lines / NDJSON (one value per non-empty line).
 */
sealed class JsonValue {
    data class Obj(val members: List<Pair<String, JsonValue>>) : JsonValue()
    data class Arr(val items: List<JsonValue>) : JsonValue()
    data class Str(val value: String) : JsonValue()
    data class Num(val raw: String) : JsonValue()
    data class Bool(val value: Boolean) : JsonValue()
    data object Null : JsonValue()
}

data class JsonParseError(
    val message: String,
    val line: Int,
    val column: Int,
    val offset: Int
)

sealed class JsonParseResult {
    data class Ok(val value: JsonValue, val jsonLines: Boolean) : JsonParseResult()
    data class Err(val error: JsonParseError) : JsonParseResult()
}

object JsonParser {
    private const val MAX_DEPTH = 256

    fun parseDocument(text: String): JsonParseResult {
        val source = text.removePrefix("\uFEFF")
        if (source.isBlank()) {
            return JsonParseResult.Err(JsonParseError("Leeres Dokument", 1, 1, 0))
        }
        val single = Parser(source)
        val singleResult = single.parseValueSafe()
        if (singleResult is JsonParseResult.Ok) {
            single.skipWs()
            if (single.eof()) return singleResult.copy(jsonLines = false)
        }

        val lines = parseJsonLines(source)
        if (lines != null) return lines

        return when (singleResult) {
            is JsonParseResult.Err -> singleResult
            is JsonParseResult.Ok -> JsonParseResult.Err(single.errorHere("Unerwartete Zeichen nach dem JSON-Wert"))
        }
    }

    /** True when [text] is a complete JSON document or valid JSON Lines. */
    fun looksLikeJson(text: String): Boolean {
        val trimmed = text.trimStart().removePrefix("\uFEFF").trimStart()
        if (trimmed.isEmpty()) return false
        val c = trimmed[0]
        if (c != '{' && c != '[') return false
        return parseDocument(text) is JsonParseResult.Ok
    }

    fun pretty(value: JsonValue, indent: Int = 2): String {
        val sb = StringBuilder()
        writePretty(sb, value, 0, indent)
        return sb.toString()
    }

    fun compact(value: JsonValue): String {
        val sb = StringBuilder()
        writeCompact(sb, value)
        return sb.toString()
    }

    private fun parseJsonLines(source: String): JsonParseResult.Ok? {
        val items = ArrayList<JsonValue>()
        var lineNo = 0
        var offset = 0
        var sawContent = false
        while (offset <= source.length) {
            val nl = source.indexOf('\n', offset)
            val end = if (nl < 0) source.length else nl
            val line = source.substring(offset, end)
            lineNo++
            if (line.isNotBlank()) {
                sawContent = true
                val parser = Parser(line, baseLine = lineNo, baseOffset = offset)
                val parsed = parser.parseValueSafe()
                if (parsed !is JsonParseResult.Ok) return null
                parser.skipWs()
                if (!parser.eof()) return null
                items.add(parsed.value)
            }
            if (nl < 0) break
            offset = nl + 1
        }
        if (!sawContent || items.size < 2) return null
        return JsonParseResult.Ok(JsonValue.Arr(items), jsonLines = true)
    }

    private fun writePretty(sb: StringBuilder, value: JsonValue, depth: Int, indent: Int) {
        when (value) {
            is JsonValue.Obj -> {
                if (value.members.isEmpty()) {
                    sb.append("{}")
                    return
                }
                sb.append("{\n")
                value.members.forEachIndexed { i, (k, v) ->
                    pad(sb, depth + 1, indent)
                    sb.append(quote(k)).append(": ")
                    writePretty(sb, v, depth + 1, indent)
                    if (i != value.members.lastIndex) sb.append(',')
                    sb.append('\n')
                }
                pad(sb, depth, indent)
                sb.append('}')
            }
            is JsonValue.Arr -> {
                if (value.items.isEmpty()) {
                    sb.append("[]")
                    return
                }
                sb.append("[\n")
                value.items.forEachIndexed { i, v ->
                    pad(sb, depth + 1, indent)
                    writePretty(sb, v, depth + 1, indent)
                    if (i != value.items.lastIndex) sb.append(',')
                    sb.append('\n')
                }
                pad(sb, depth, indent)
                sb.append(']')
            }
            else -> writeCompact(sb, value)
        }
    }

    private fun writeCompact(sb: StringBuilder, value: JsonValue) {
        when (value) {
            is JsonValue.Obj -> {
                sb.append('{')
                value.members.forEachIndexed { i, (k, v) ->
                    if (i > 0) sb.append(',')
                    sb.append(quote(k)).append(':')
                    writeCompact(sb, v)
                }
                sb.append('}')
            }
            is JsonValue.Arr -> {
                sb.append('[')
                value.items.forEachIndexed { i, v ->
                    if (i > 0) sb.append(',')
                    writeCompact(sb, v)
                }
                sb.append(']')
            }
            is JsonValue.Str -> sb.append(quote(value.value))
            is JsonValue.Num -> sb.append(value.raw)
            is JsonValue.Bool -> sb.append(if (value.value) "true" else "false")
            JsonValue.Null -> sb.append("null")
        }
    }

    private fun pad(sb: StringBuilder, depth: Int, indent: Int) {
        repeat(depth * indent) { sb.append(' ') }
    }

    fun quote(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) {
                    sb.append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private class Parser(
        private val src: String,
        private val baseLine: Int = 1,
        private val baseOffset: Int = 0
    ) {
        private var i = 0

        fun eof(): Boolean = i >= src.length

        fun skipWs() {
            while (i < src.length) {
                val c = src[i]
                if (c == ' ' || c == '\n' || c == '\r' || c == '\t') i++ else break
            }
        }

        fun parseValueSafe(): JsonParseResult {
            return try {
                skipWs()
                val value = parseValue(0)
                JsonParseResult.Ok(value, jsonLines = false)
            } catch (e: ParseFail) {
                JsonParseResult.Err(e.error)
            }
        }

        fun errorHere(message: String): JsonParseError = makeError(message)

        private fun parseValue(depth: Int): JsonValue {
            if (depth > MAX_DEPTH) fail("Verschachtelung ist zu tief")
            skipWs()
            if (eof()) fail("Unerwartetes Ende der Datei")
            return when (val c = src[i]) {
                '{' -> parseObject(depth)
                '[' -> parseArray(depth)
                '"' -> JsonValue.Str(parseString())
                't' -> { literal("true"); JsonValue.Bool(true) }
                'f' -> { literal("false"); JsonValue.Bool(false) }
                'n' -> { literal("null"); JsonValue.Null }
                '-', in '0'..'9' -> parseNumber()
                else -> fail("Unerwartetes Zeichen '$c'")
            }
        }

        private fun parseObject(depth: Int): JsonValue.Obj {
            i++ // {
            skipWs()
            val members = ArrayList<Pair<String, JsonValue>>()
            if (peek() == '}') {
                i++
                return JsonValue.Obj(members)
            }
            while (true) {
                skipWs()
                if (peek() != '"') fail("Schlüssel muss eine Zeichenkette sein")
                val key = parseString()
                skipWs()
                if (peek() != ':') fail("':' nach dem Schlüssel erwartet")
                i++
                val value = parseValue(depth + 1)
                members.add(key to value)
                skipWs()
                when (peek()) {
                    ',' -> {
                        i++
                        skipWs()
                        if (peek() == '}') fail("Nachgestelltes Komma ist nicht erlaubt")
                    }
                    '}' -> {
                        i++
                        return JsonValue.Obj(members)
                    }
                    else -> fail("',' oder '}' erwartet")
                }
            }
        }

        private fun parseArray(depth: Int): JsonValue.Arr {
            i++ // [
            skipWs()
            val items = ArrayList<JsonValue>()
            if (peek() == ']') {
                i++
                return JsonValue.Arr(items)
            }
            while (true) {
                items.add(parseValue(depth + 1))
                skipWs()
                when (peek()) {
                    ',' -> {
                        i++
                        skipWs()
                        if (peek() == ']') fail("Nachgestelltes Komma ist nicht erlaubt")
                    }
                    ']' -> {
                        i++
                        return JsonValue.Arr(items)
                    }
                    else -> fail("',' oder ']' erwartet")
                }
            }
        }

        private fun parseString(): String {
            i++ // opening quote
            val sb = StringBuilder()
            while (i < src.length) {
                val c = src[i++]
                when {
                    c == '"' -> return sb.toString()
                    c == '\\' -> {
                        if (eof()) fail("Unvollständige Escape-Sequenz")
                        when (val e = src[i++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (i + 4 > src.length) fail("Unvollständige Unicode-Escape-Sequenz")
                                val hex = src.substring(i, i + 4)
                                val code = hex.toIntOrNull(16) ?: fail("Ungültige Unicode-Escape-Sequenz")
                                sb.append(code.toChar())
                                i += 4
                            }
                            else -> fail("Ungültige Escape-Sequenz")
                        }
                    }
                    c.code < 0x20 -> fail("Steuerzeichen in Zeichenkette")
                    else -> sb.append(c)
                }
            }
            fail("Nicht geschlossene Zeichenkette")
        }

        private fun parseNumber(): JsonValue.Num {
            val start = i
            if (peek() == '-') i++
            if (eof()) fail("Unvollständige Zahl")
            if (peek() == '0') {
                i++
            } else if (peek() in '1'..'9') {
                while (peek() in '0'..'9') i++
            } else {
                fail("Ungültige Zahl")
            }
            if (peek() == '.') {
                i++
                if (peek() !in '0'..'9') fail("Ziffer nach dem Dezimalpunkt erwartet")
                while (peek() in '0'..'9') i++
            }
            if (peek() == 'e' || peek() == 'E') {
                i++
                if (peek() == '+' || peek() == '-') i++
                if (peek() !in '0'..'9') fail("Exponent erwartet")
                while (peek() in '0'..'9') i++
            }
            return JsonValue.Num(src.substring(start, i))
        }

        private fun literal(word: String) {
            if (!src.startsWith(word, i)) fail("Ungültiges Literal")
            i += word.length
        }

        private fun peek(): Char = if (i < src.length) src[i] else '\u0000'

        private fun fail(message: String): Nothing = throw ParseFail(makeError(message))

        private fun makeError(message: String): JsonParseError {
            var line = baseLine
            var col = 1
            var idx = 0
            val limit = i.coerceAtMost(src.length)
            while (idx < limit) {
                if (src[idx] == '\n') {
                    line++
                    col = 1
                } else {
                    col++
                }
                idx++
            }
            return JsonParseError(message, line, col, baseOffset + i)
        }
    }

    private class ParseFail(val error: JsonParseError) : RuntimeException(error.message)
}
