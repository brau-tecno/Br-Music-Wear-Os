package com.brautecno.brmusic.ui

import android.content.Context
import android.content.res.Configuration
import androidx.activity.ComponentActivity
import java.util.Locale

/**
 * Actividad base que aplica el idioma elegido en Ajustes usando los recursos
 * de Android (values-es / values-en / values-de) sin reiniciar el proceso.
 */
open class BrActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(wrapLanguage(newBase))
    }
}

fun wrapLanguage(base: Context): Context {
    val language = base.getSharedPreferences("brmusic", Context.MODE_PRIVATE)
        .getString("language", "system") ?: "system"
    if (language == "system") return base
    val locale = Locale.forLanguageTag(if (language == "es") "es-ES" else language)
    Locale.setDefault(locale)
    val config = Configuration(base.resources.configuration)
    config.setLocale(locale)
    return base.createConfigurationContext(config)
}

fun Context.findActivity(): android.app.Activity? {
    var current: Context? = this
    while (current is android.content.ContextWrapper) {
        if (current is android.app.Activity) return current
        current = current.baseContext
    }
    return null
}
