package com.brautecno.brmusic

import android.app.Application
import android.content.Intent
import android.os.Process
import com.brautecno.brmusic.data.ErrorLog
import com.brautecno.brmusic.ui.ErrorActivity

class BrMusicApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // El proceso :error (pantalla de error) no instala el manejador para no hacer bucles.
        if (getProcessName() != packageName) return

        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val text = ErrorLog.fullText(this, throwable)
                ErrorLog.save(this, text)
                startActivity(
                    Intent(this, ErrorActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        .putExtra(ErrorActivity.EXTRA_ERROR, text)
                )
            }
            previous?.uncaughtException(thread, throwable)
            Process.killProcess(Process.myPid())
        }
    }
}
