package es.frank.jwtablet.citas

import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import es.frank.jwtablet.R
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.Portadas

/**
 * La portada en pequeño de la publicación que se cita como [etiqueta]; si no la hay (las
 * revistas antiguas), el icono de su estantería, para que el sitio no quede vacío.
 */
@Composable
internal fun Portada(etiqueta: String, nombre: String = "", modifier: Modifier = Modifier) {
    val publicacion = remember(etiqueta, nombre) { Portadas.publicacion(etiqueta, nombre) }
    val direcciones = remember(publicacion) { Portadas.direcciones(publicacion, Api.CODIGO) }
    PortadaDe(
        direcciones,
        when (publicacion?.simbolo) {
            "w", "wp" -> R.drawable.ic_pub_atalaya
            "g" -> R.drawable.ic_pub_despertad
            "km" -> R.drawable.ic_pub_ministerio
            "mwb" -> R.drawable.ic_pub_guia
            else -> R.drawable.ic_pub_libros
        },
        modifier.size(width = 38.dp, height = 50.dp),
        ladoDelIcono = 24.dp,
    )
}

/** La primera de [direcciones] que llegue; si no llega ninguna, el [icono]. */
@Composable
internal fun PortadaDe(direcciones: List<String>, icono: Int, modifier: Modifier, ladoDelIcono: Dp) {
    var direccion by remember(direcciones) { mutableStateOf(Portadas.elegir(direcciones)) }
    Box(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        val actual = direccion
        if (actual != null) {
            AsyncImage(
                model = actual,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = {
                    Portadas.haFallado(actual)
                    direccion = Portadas.elegir(direcciones)
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                painterResource(icono),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(ladoDelIcono),
            )
        }
    }
}
