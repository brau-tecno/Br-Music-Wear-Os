package com.brautecno.brmusic.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Preferencias y datos propios de Br Music (favoritos, carpetas, descargas, ajustes). */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("brmusic", Context.MODE_PRIVATE)

    var favorites: Set<String>
        get() = prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_FAVORITES, value).apply()

    /** uri original -> uri de la copia descargada en la carpeta compartida. */
    var downloadMap: Map<String, String>
        get() = readMap(KEY_DOWNLOADS)
        set(value) = writeMap(KEY_DOWNLOADS, value)

    /** Metadatos (JSON) de pistas online guardadas en favoritos o carpetas. */
    var onlineMeta: Map<String, String>
        get() = readMap(KEY_ONLINE_META)
        set(value) = writeMap(KEY_ONLINE_META, value)

    /** Metadatos (JSON) de archivos descargados desde online, por uri local. */
    var downloadedMeta: Map<String, String>
        get() = readMap(KEY_DOWNLOADED_META)
        set(value) = writeMap(KEY_DOWNLOADED_META, value)

    /** Posición guardada (ms) para seguir escuchando después, por clave de pista. */
    var positions: Map<String, Long>
        get() = readMap(KEY_POSITIONS).mapNotNull { (k, v) -> v.toLongOrNull()?.let { k to it } }.toMap()
        set(value) = writeMap(KEY_POSITIONS, value.mapValues { it.value.toString() })

    /** Pistas que el servidor ya no sirve (retiradas): no se vuelven a mostrar en resultados. */
    var unavailable: Set<String>
        get() = prefs.getStringSet(KEY_UNAVAILABLE, emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_UNAVAILABLE, value).apply()

    /** Orden de los iconos de Inicio (se cambia manteniendo pulsado un icono). */
    var homeOrder: List<String>
        get() {
            val saved = (prefs.getString(KEY_HOME_ORDER, "") ?: "")
                .split(',')
                .filter { it.isNotBlank() }
            if (saved.isEmpty()) return DEFAULT_HOME_ORDER
            // Los iconos nuevos que aún no estén en el orden guardado se añaden al final.
            return saved + DEFAULT_HOME_ORDER.filter { it !in saved }
        }
        set(value) = prefs.edit().putString(KEY_HOME_ORDER, value.joinToString(",")).apply()

    /** Iconos de Inicio ocultos desde Ajustes. */
    var homeHidden: Set<String>
        get() = prefs.getStringSet(KEY_HOME_HIDDEN, emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_HOME_HIDDEN, value).apply()

    private fun readMap(key: String): Map<String, String> = runCatching {
        val json = JSONObject(prefs.getString(key, "{}") ?: "{}")
        json.keys().asSequence().associateWith { json.getString(it) }
    }.getOrDefault(emptyMap())

    private fun writeMap(key: String, value: Map<String, String>) {
        val json = JSONObject()
        value.forEach { (k, v) -> json.put(k, v) }
        prefs.edit().putString(key, json.toString()).apply()
    }

    var folders: List<Folder>
        get() = runCatching {
            val array = JSONArray(prefs.getString(KEY_FOLDERS, "[]"))
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                val tracks = item.optJSONArray("tracks") ?: JSONArray()
                Folder(
                    name = item.getString("name"),
                    tracks = (0 until tracks.length()).map(tracks::getString),
                )
            }
        }.getOrDefault(emptyList())
        set(value) {
            val array = JSONArray()
            value.forEach { folder ->
                array.put(JSONObject().put("name", folder.name).put("tracks", JSONArray(folder.tracks)))
            }
            prefs.edit().putString(KEY_FOLDERS, array.toString()).apply()
        }

    var theme: String
        get() = prefs.getString(KEY_THEME, THEME_DARK) ?: THEME_DARK
        set(value) = prefs.edit().putString(KEY_THEME, value).apply()

    var fontScale: Float
        get() = prefs.getFloat(KEY_FONT_SCALE, 1f)
        set(value) = prefs.edit().putFloat(KEY_FONT_SCALE, value).apply()

    var borderColor: Int
        get() = prefs.getInt(KEY_BORDER_COLOR, DEFAULT_BORDER_COLOR)
        set(value) = prefs.edit().putInt(KEY_BORDER_COLOR, value).apply()

    var buttonColor: Int
        get() = prefs.getInt(KEY_BUTTON_COLOR, DEFAULT_BUTTON_COLOR)
        set(value) = prefs.edit().putInt(KEY_BUTTON_COLOR, value).apply()

    var language: String
        get() = prefs.getString(KEY_LANGUAGE, LANGUAGE_SYSTEM) ?: LANGUAGE_SYSTEM
        set(value) = prefs.edit().putString(KEY_LANGUAGE, value).apply()

    companion object {
        const val THEME_DARK = "dark"
        const val THEME_LIGHT = "light"
        const val THEME_SYSTEM = "system"
        const val LANGUAGE_SYSTEM = "system"
        const val LANGUAGE_ES = "es"
        const val LANGUAGE_EN = "en"
        const val LANGUAGE_DE = "de"

        /** Cian de Br Sport para los bordes. */
        val DEFAULT_BORDER_COLOR = 0xFF00E5FF.toInt()

        /** Naranja oscuro del estilo Br Sport para los botones. */
        val DEFAULT_BUTTON_COLOR = 0xFFFF6D00.toInt()

        private const val KEY_FAVORITES = "favorites"
        private const val KEY_DOWNLOADS = "downloads"
        private const val KEY_FOLDERS = "folders"
        private const val KEY_THEME = "theme"
        private const val KEY_FONT_SCALE = "font_scale"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_BORDER_COLOR = "border_color"
        private const val KEY_BUTTON_COLOR = "button_color"
        private const val KEY_ONLINE_META = "online_meta"
        private const val KEY_DOWNLOADED_META = "downloaded_meta"
        private const val KEY_POSITIONS = "positions"
        private const val KEY_UNAVAILABLE = "unavailable"
        private const val KEY_HOME_ORDER = "home_order"
        private const val KEY_HOME_HIDDEN = "home_hidden"

        /** Orden por defecto de los iconos de Inicio. */
        val DEFAULT_HOME_ORDER = listOf(
            "search", "books", "storage", "favorites", "folders", "downloads",
            "radio", "podcasts", "youtube", "settings",
        )
    }
}
