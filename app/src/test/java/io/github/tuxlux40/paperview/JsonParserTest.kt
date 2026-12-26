package io.github.tuxlux40.paperview

import io.github.tuxlux40.paperview.renderers.json.JsonParseResult
import io.github.tuxlux40.paperview.renderers.json.JsonParser
import io.github.tuxlux40.paperview.renderers.json.JsonTree
import io.github.tuxlux40.paperview.renderers.json.JsonValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonParserTest {
    @Test
    fun parsesObjectAndPrettyPrints() {
        val result = JsonParser.parseDocument("""{"name":"PaperView","n":2,"ok":true,"x":null}""")
        assertTrue(result is JsonParseResult.Ok)
        val ok = result as JsonParseResult.Ok
        assertFalse(ok.jsonLines)
        val pretty = JsonParser.pretty(ok.value)
        assertTrue(pretty.contains("\"name\": \"PaperView\""))
        assertTrue(pretty.contains("\"n\": 2"))
    }

    @Test
    fun parsesJsonLines() {
        val result = JsonParser.parseDocument("""{"a":1}
{"a":2}
""")
        assertTrue(result is JsonParseResult.Ok)
        val ok = result as JsonParseResult.Ok
        assertTrue(ok.jsonLines)
        val arr = ok.value as JsonValue.Arr
        assertEquals(2, arr.items.size)
    }

    @Test
    fun reportsMalformedPosition() {
        val result = JsonParser.parseDocument("""{
  "a": 
}""")
        assertTrue(result is JsonParseResult.Err)
        val err = (result as JsonParseResult.Err).error
        assertEquals(3, err.line)
        assertTrue(err.column >= 1)
    }

    @Test
    fun sniffRequiresValidJsonObjectOrArray() {
        assertTrue(JsonParser.looksLikeJson("  {\"a\": 1}"))
        assertFalse(JsonParser.looksLikeJson("hello world"))
        assertFalse(JsonParser.looksLikeJson("{not json"))
    }

    @Test
    fun filterKeepsAncestorsOfMatchingValue() {
        val parsed = JsonParser.parseDocument(
            """{"user":{"name":"Oliver","city":"Berlin"},"count":3}"""
        ) as JsonParseResult.Ok
        val rows = JsonTree.flatten(parsed.value, JsonTree.containerIds(parsed.value), "oliver")
        val labels = rows.mapNotNull { it.keyLabel }
        assertTrue(labels.contains("user"))
        assertTrue(labels.contains("name"))
        assertFalse(labels.contains("city"))
        assertFalse(labels.contains("count"))
        assertEquals(1, JsonTree.countMatches(parsed.value, "oliver"))
    }

    @Test
    fun unicodeEscapeAndNumbers() {
        val parsed = JsonParser.parseDocument("""{"u":"\u00e4","f":-1.5e2}""") as JsonParseResult.Ok
        val obj = parsed.value as JsonValue.Obj
        assertEquals("ä", (obj.members[0].second as JsonValue.Str).value)
        assertEquals("-1.5e2", (obj.members[1].second as JsonValue.Num).raw)
    }
}
