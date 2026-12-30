package es.frank.jwtablet.ui

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString

/** Llevarse un texto de la app: al portapapeles, o a otra app si el sistema sabe compartir. */
@Stable
internal class SalidaDeTexto(val copiar: (String) -> Unit, val compartir: ((String) -> Unit)?)

@Composable
internal fun recordarSalidaDeTexto(): SalidaDeTexto {
    val contexto = LocalContext.current
    val portapapeles = LocalClipboardManager.current
    return remember(contexto, portapapeles) {
        SalidaDeTexto(
            copiar = { portapapeles.setText(AnnotatedString(it)) },
            compartir = {
                val envio = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, it)
                }
                contexto.startActivity(Intent.createChooser(envio, null))
            },
        )
    }
}
