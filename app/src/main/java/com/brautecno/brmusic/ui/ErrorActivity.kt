package com.brautecno.brmusic.ui

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.brautecno.brmusic.R
import com.brautecno.brmusic.data.Store

/**
 * Pantalla emergente de error con botón «Copiar error».
 * Corre en su propio proceso (:error) para poder mostrarse aunque la app principal caiga.
 */
class ErrorActivity : BrActivity() {
    companion object {
        const val EXTRA_ERROR = "extra_error"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val text = intent.getStringExtra(EXTRA_ERROR).orEmpty()
        setContent {
            val store = remember { Store(this) }
            BrMusicTheme(theme = store.theme, fontScale = store.fontScale, borderColor = store.borderColor, buttonColor = store.buttonColor) {
                BrBackground {
                    var copied by remember { mutableStateOf(false) }
                    BrScreen {
                        header(R.string.error_title)
                        item {
                            BrButton(stringResource(R.string.error_copy)) {
                                copyToClipboard(this@ErrorActivity, "Br Music", text)
                                copied = true
                            }
                        }
                        if (copied) {
                            item {
                                Text(
                                    stringResource(R.string.error_copied),
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        item { BrButton(stringResource(R.string.error_close)) { finish() } }
                        item {
                            BrCard(border = BorderStroke(2.dp, MaterialTheme.colorScheme.error)) {
                                Text(text, style = MaterialTheme.typography.bodyExtraSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
