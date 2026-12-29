package io.github.tuxlux40.paperview.core

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import io.github.tuxlux40.paperview.R
import java.util.Locale

/**
 * In-app language choice. PaperView starts in English by default, even on a German device.
 * [SYSTEM] follows the device language (or the Android 13+ per-app language).
 */
enum class AppLanguage(@StringRes val labelRes: Int, @StringRes val codeRes: Int) {
    ENGLISH(R.string.language_english, R.string.language_code_en),
    GERMAN(R.string.language_german, R.string.language_code_de),
    SYSTEM(R.string.language_system, R.string.language_code_system);

    companion object {
        val DEFAULT = ENGLISH

        fun fromName(name: String?): AppLanguage =
            entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

object AppLocale {
    /** Device locale captured from the unwrapped base context before any override is applied. */
    @Volatile
    var systemLocale: Locale = Locale.getDefault()

    fun captureSystemLocale(base: Context) {
        val locales = base.resources.configuration.locales
        if (!locales.isEmpty) systemLocale = locales[0]
    }

    fun resolve(language: AppLanguage): Locale = when (language) {
        AppLanguage.ENGLISH -> Locale.ENGLISH
        AppLanguage.GERMAN -> Locale.GERMAN
        AppLanguage.SYSTEM -> systemLocale
    }

    /** Returns a context whose resources resolve strings for [language]. */
    fun wrap(base: Context, language: AppLanguage): Context {
        val locale = resolve(language)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
