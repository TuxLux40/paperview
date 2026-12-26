package io.github.tuxlux40.paperview.renderers.json

/** One visible row of the flattened JSON tree. */
data class JsonRow(
    val id: String,
    val depth: Int,
    val keyLabel: String?,
    val value: JsonValue,
    val container: Boolean,
    val expanded: Boolean,
    val childCount: Int,
    val closing: Boolean = false,
    val matched: Boolean = false
)

object JsonTree {
    const val DEFAULT_EXPAND_DEPTH = 1

    fun containerIds(root: JsonValue): Set<String> {
        val out = LinkedHashSet<String>()
        fun walk(v: JsonValue, id: String) {
            when (v) {
                is JsonValue.Obj -> {
                    out.add(id)
                    v.members.forEachIndexed { i, (_, child) -> walk(child, "$id/$i") }
                }
                is JsonValue.Arr -> {
                    out.add(id)
                    v.items.forEachIndexed { i, child -> walk(child, "$id/$i") }
                }
                else -> Unit
            }
        }
        walk(root, "$")
        return out
    }

    fun defaultExpanded(root: JsonValue): Set<String> {
        val out = LinkedHashSet<String>()
        fun walk(v: JsonValue, id: String, depth: Int) {
            val children: List<JsonValue> = when (v) {
                is JsonValue.Obj -> v.members.map { it.second }
                is JsonValue.Arr -> v.items
                else -> return
            }
            if (depth <= DEFAULT_EXPAND_DEPTH) out.add(id)
            children.forEachIndexed { i, child -> walk(child, "$id/$i", depth + 1) }
        }
        walk(root, "$", 0)
        return out
    }

    /**
     * Flattens [root] into visible rows.
     * When [query] is not blank, only branches whose key or scalar value matches stay visible,
     * and ancestor containers of a match stay visible and expanded.
     */
    fun flatten(
        root: JsonValue,
        expanded: Set<String>,
        query: String,
        rootLabel: String? = null
    ): List<JsonRow> {
        val q = query.trim()
        val rows = ArrayList<JsonRow>()
        append(rows, root, "$", 0, rootLabel, expanded, q)
        return rows
    }

    fun countMatches(root: JsonValue, query: String): Int {
        val q = query.trim()
        if (q.isEmpty()) return 0
        var count = 0
        fun walk(v: JsonValue, key: String?) {
            if (selfMatches(v, key, q)) count++
            when (v) {
                is JsonValue.Obj -> v.members.forEach { (k, child) -> walk(child, k) }
                is JsonValue.Arr -> v.items.forEach { walk(it, null) }
                else -> Unit
            }
        }
        walk(root, null)
        return count
    }

    private fun append(
        rows: MutableList<JsonRow>,
        value: JsonValue,
        id: String,
        depth: Int,
        keyLabel: String?,
        expanded: Set<String>,
        query: String
    ) {
        val filtering = query.isNotEmpty()
        if (filtering && !subtreeMatches(value, keyLabel, query)) return

        val container = value is JsonValue.Obj || value is JsonValue.Arr
        val childCount = when (value) {
            is JsonValue.Obj -> value.members.size
            is JsonValue.Arr -> value.items.size
            else -> 0
        }
        val selfMatch = filtering && selfMatches(value, keyLabel, query)
        val isExpanded = container && childCount > 0 && (filtering || id in expanded)

        rows.add(
            JsonRow(
                id = id,
                depth = depth,
                keyLabel = keyLabel,
                value = value,
                container = container,
                expanded = isExpanded,
                childCount = childCount,
                matched = selfMatch
            )
        )
        if (!isExpanded) return

        when (value) {
            is JsonValue.Obj -> value.members.forEachIndexed { i, (k, child) ->
                // If this container matched by its own key, keep the full subtree visible.
                val childQuery = if (selfMatch) "" else query
                append(rows, child, "$id/$i", depth + 1, k, expanded, childQuery)
            }
            is JsonValue.Arr -> value.items.forEachIndexed { i, child ->
                val childQuery = if (selfMatch) "" else query
                append(rows, child, "$id/$i", depth + 1, i.toString(), expanded, childQuery)
            }
            else -> Unit
        }
        rows.add(
            JsonRow(
                id = "$id#close",
                depth = depth,
                keyLabel = null,
                value = value,
                container = true,
                expanded = true,
                childCount = childCount,
                closing = true
            )
        )
    }

    private fun subtreeMatches(value: JsonValue, key: String?, query: String): Boolean {
        if (selfMatches(value, key, query)) return true
        return when (value) {
            is JsonValue.Obj -> value.members.any { (k, child) -> subtreeMatches(child, k, query) }
            is JsonValue.Arr -> value.items.any { subtreeMatches(it, null, query) }
            else -> false
        }
    }

    private fun selfMatches(value: JsonValue, key: String?, query: String): Boolean {
        if (key != null && key.contains(query, ignoreCase = true)) return true
        val scalar = scalarText(value) ?: return false
        return scalar.contains(query, ignoreCase = true)
    }

    fun scalarText(value: JsonValue): String? = when (value) {
        is JsonValue.Str -> value.value
        is JsonValue.Num -> value.raw
        is JsonValue.Bool -> if (value.value) "true" else "false"
        JsonValue.Null -> "null"
        else -> null
    }

    fun summary(value: JsonValue): String = when (value) {
        is JsonValue.Obj -> "{${value.members.size}}"
        is JsonValue.Arr -> "[${value.items.size}]"
        else -> scalarText(value).orEmpty()
    }
}
