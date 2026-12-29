package io.github.tuxlux40.paperview.core

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import io.github.tuxlux40.paperview.R
import org.json.JSONArray
import org.json.JSONObject

enum class ThemeMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.theme_system),
    LIGHT(R.string.theme_light),
    DARK(R.string.theme_dark);

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

data class RecentDocument(
    val uriString: String,
    val fileName: String,
    val formatId: String,
    val sizeBytes: Long,
    val openedAtMillis: Long
) {
    val uri: Uri get() = Uri.parse(uriString)
}

/**
 * Lightweight zero-dependency local storage using private SharedPreferences.
 */
class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = ThemeMode.fromName(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name))
        set(value) = prefs.edit().putString(KEY_THEME, value.name).apply()

    var appLanguage: AppLanguage
        get() = AppLanguage.fromName(prefs.getString(KEY_LANGUAGE, AppLanguage.DEFAULT.name))
        set(value) = prefs.edit().putString(KEY_LANGUAGE, value.name).apply()

    var fontScale: Float
        get() = prefs.getFloat(KEY_FONT_SCALE, 1.0f).coerceIn(0.75f, 1.8f)
        set(value) = prefs.edit().putFloat(KEY_FONT_SCALE, value.coerceIn(0.75f, 1.8f)).apply()

    var wordWrap: Boolean
        get() = prefs.getBoolean(KEY_WORD_WRAP, true)
        set(value) = prefs.edit().putBoolean(KEY_WORD_WRAP, value).apply()

    var showLineNumbers: Boolean
        get() = prefs.getBoolean(KEY_LINE_NUMBERS, false)
        set(value) = prefs.edit().putBoolean(KEY_LINE_NUMBERS, value).apply()

    var useMonospaceForText: Boolean
        get() = prefs.getBoolean(KEY_MONO_TEXT, true)
        set(value) = prefs.edit().putBoolean(KEY_MONO_TEXT, value).apply()

    fun getRecentDocuments(): List<RecentDocument> {
        val raw = prefs.getString(KEY_RECENTS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val uriStr = obj.optString("uri")
                    if (uriStr.isNotBlank()) {
                        add(
                            RecentDocument(
                                uriString = uriStr,
                                fileName = obj.optString("name", ""),
                                formatId = obj.optString("format", "txt"),
                                sizeBytes = obj.optLong("size", -1L),
                                openedAtMillis = obj.optLong("at", 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun recordRecent(doc: LoadedDocument) {
        val uri = doc.uri ?: return
        val existing = getRecentDocuments().filterNot { it.uriString == uri.toString() }
        val updated = listOf(
            RecentDocument(
                uriString = uri.toString(),
                fileName = doc.fileName,
                formatId = doc.format.id,
                sizeBytes = doc.sizeBytes,
                openedAtMillis = System.currentTimeMillis()
            )
        ) + existing
        saveRecents(updated.take(MAX_RECENTS))
    }

    fun removeRecent(uriString: String) {
        saveRecents(getRecentDocuments().filterNot { it.uriString == uriString })
    }

    fun clearRecents() {
        prefs.edit().remove(KEY_RECENTS).apply()
    }

    private fun saveRecents(items: List<RecentDocument>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("uri", item.uriString)
                    put("name", item.fileName)
                    put("format", item.formatId)
                    put("size", item.sizeBytes)
                    put("at", item.openedAtMillis)
                }
            )
        }
        prefs.edit().putString(KEY_RECENTS, array.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "paperview_prefs"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_FONT_SCALE = "font_scale"
        private const val KEY_WORD_WRAP = "word_wrap"
        private const val KEY_LINE_NUMBERS = "line_numbers"
        private const val KEY_MONO_TEXT = "mono_text"
        private const val KEY_RECENTS = "recent_docs"
        const val MAX_RECENTS = 10
    }
}
