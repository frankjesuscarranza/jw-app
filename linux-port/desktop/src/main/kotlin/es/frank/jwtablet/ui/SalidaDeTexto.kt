package es.frank.jwtablet.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString

/** Llevarse un texto de la app. En el PC compartir es copiar, así que solo se ofrece copiar. */
@Stable
internal class SalidaDeTexto(val copiar: (String) -> Unit, val compartir: ((String) -> Unit)?)

@Composable
internal fun recordarSalidaDeTexto(): SalidaDeTexto {
    val entorno = LocalEntorno.current
    val portapapeles = LocalClipboardManager.current
    return remember(entorno, portapapeles) {
        SalidaDeTexto(
            copiar = {
                portapapeles.setText(AnnotatedString(it))
                entorno.sistema.copiarTexto(it)
            },
            compartir = null,
        )
    }
}
