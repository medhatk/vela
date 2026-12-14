package org.medhatk.vela.core

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

data class SupportedLanguage(
    val tag: String,
    val nativeName: String,
)

/**
 * Per-app locale persistence and application across Android 8–12 ([Context.createConfigurationContext])
 * and Android 13+ ([LocaleManager]).
 */
object AppLocaleHelper {

    private const val PREFS_NAME = "vela_locale_cache"
    private const val KEY_TAG = "lang_tag"

    val SUPPORTED_LANGUAGES: List<SupportedLanguage> = listOf(
        SupportedLanguage("", "System default"),
        SupportedLanguage("en", "English"),
        SupportedLanguage("sv", "Svenska"),
        SupportedLanguage("de", "Deutsch"),
        SupportedLanguage("fr", "Français"),
        SupportedLanguage("es", "Español"),
        SupportedLanguage("it", "Italiano"),
        SupportedLanguage("nl", "Nederlands"),
        SupportedLanguage("pt", "Português"),
        SupportedLanguage("ru", "Русский"),
        SupportedLanguage("ja", "日本語"),
    )

    fun saveAndApply(context: Context, languageTag: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TAG, languageTag)
            .apply()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val manager = context.getSystemService(LocaleManager::class.java)
            manager?.applicationLocales = if (languageTag.isBlank()) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(languageTag)
            }
        }
    }

    fun wrapContext(base: Context): Context {
        val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ""
        } else {
            base.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_TAG, "").orEmpty()
        }
        return if (tag.isBlank()) {
            base
        } else {
            val locale = Locale.forLanguageTag(tag)
            Locale.setDefault(locale)
            val config = Configuration(base.resources.configuration).apply {
                setLocale(locale)
                setLayoutDirection(locale)
            }
            base.createConfigurationContext(config)
        }
    }
}
