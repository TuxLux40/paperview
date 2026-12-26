package io.github.tuxlux40.paperview.core

data class MatchRange(val start: Int, val end: Int)

object SearchUtils {
    fun findAllMatches(text: String, query: String, maxMatches: Int = 1000): List<MatchRange> {
        val trimmed = query
        if (trimmed.isEmpty() || text.isEmpty()) return emptyList()
        val matches = ArrayList<MatchRange>()
        var index = 0
        while (index <= text.length - trimmed.length && matches.size < maxMatches) {
            val found = text.indexOf(trimmed, startIndex = index, ignoreCase = true)
            if (found < 0) break
            matches.add(MatchRange(found, found + trimmed.length))
            index = found + trimmed.length.coerceAtLeast(1)
        }
        return matches
    }
}
