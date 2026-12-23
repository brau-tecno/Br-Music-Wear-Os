package com.brautecno.brmusic.data

import android.content.Context
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Registro local de errores, con rotación y sin envío automático a ninguna parte. */
object ErrorLog {
    private const val MAX_BYTES = 200_000L

    private fun file(context: Context) = File(context.filesDir, "logs/errores.log")
    private fun oldFile(context: Context) = File(context.filesDir, "logs/errores.old.log")

    fun fullText(context: Context, throwable: Throwable): String = buildString {
        val version = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "?"
        appendLine("Br Music $version")
        appendLine(SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))
        appendLine("Android ${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT} · ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("${throwable::class.java.name}: ${throwable.message}")
        appendLine(throwable.stackTraceToString())
    }

    fun save(context: Context, text: String) {
        runCatching {
            val target = file(context)
            target.parentFile?.mkdirs()
            if (target.exists() && target.length() > MAX_BYTES) {
                oldFile(context).delete()
                target.renameTo(oldFile(context))
            }
            target.appendText(text + "\n")
        }
    }

    fun read(context: Context): String = runCatching {
        listOf(oldFile(context), file(context))
            .filter { it.exists() }
            .joinToString("") { it.readText() }
    }.getOrDefault("")

    fun clear(context: Context) {
        runCatching { file(context).delete() }
        runCatching { oldFile(context).delete() }
    }
}
