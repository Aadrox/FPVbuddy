package com.dronecompanion.data

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * Idioma elegido dentro de la app. "" = automático (el del móvil), "es" = español, "en" = inglés.
 * Se aplica en MainActivity.attachBaseContext y, al cambiarlo, se recrea la pantalla.
 */
object LocaleHelper {

    fun wrap(base: Context): Context {
        val tag = Store(base).language()
        if (tag.isEmpty()) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
