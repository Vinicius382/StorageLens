package com.example.domain.util

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList

enum class AppLanguage(val languageTag: String?) {
    SYSTEM(null),
    PORTUGUESE("pt-BR"),
    ENGLISH("en")
}

object AppLanguageManager {

    fun getCurrentLanguage(context: Context): AppLanguage {
        val localeManager = context.getSystemService(LocaleManager::class.java) ?: return AppLanguage.SYSTEM
        val locales = localeManager.applicationLocales
        if (locales.isEmpty) return AppLanguage.SYSTEM
        val primary = locales[0]?.language?.lowercase()
        return when (primary) {
            "pt" -> AppLanguage.PORTUGUESE
            "en" -> AppLanguage.ENGLISH
            else -> AppLanguage.SYSTEM
        }
    }

    fun setLanguage(context: Context, language: AppLanguage) {
        val localeManager = context.getSystemService(LocaleManager::class.java) ?: return
        val newLocales = if (language.languageTag == null) {
            LocaleList.getEmptyLocaleList()
        } else {
            LocaleList.forLanguageTags(language.languageTag)
        }
        localeManager.applicationLocales = newLocales
    }
}
