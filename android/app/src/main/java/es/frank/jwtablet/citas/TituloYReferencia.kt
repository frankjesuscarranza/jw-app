package es.frank.jwtablet.citas

import androidx.compose.ui.platform.LocalContext
import es.frank.jwtablet.data.Api
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import es.frank.jwtablet.ui.Literata

/**
 * Cómo se nombra una publicación en toda la app: en grande su título y debajo, en pequeño,
 * dónde está («lmd lección 3 punto 5»). Sin título, la referencia ocupa su lugar.
 */
@Composable
internal fun TituloYReferencia(titulo: String, referencia: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            titulo.ifBlank { referencia },
            style = MaterialTheme.typography.titleMedium,
            fontFamily = Literata,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (titulo.isNotBlank() && referencia.isNotBlank()) {
            Text(
                referencia,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/**
 * La cita de un texto bíblico como título: con el nombre del libro entero («Lucas 15:20») y,
 * solo si así no cabe en su renglón, como viene escrita («Luc. 15:20»).
 */
@Composable
internal fun TituloDeCita(cita: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    val api = Api.get(LocalContext.current)
    val lector = remember(api) { LectorDeCitas.de(api) }
    var entera by remember(lector, cita) { mutableStateOf(lector.enteraYa(cita)) }
    LaunchedEffect(lector, cita) { if (entera == null) entera = lector.entera(cita) }
    TituloQueQuepa(entera ?: cita, cita, style, color, modifier)
}

/** [entero] si cabe en un renglón; si no, [corto], que puede ocupar dos. */
@Composable
internal fun TituloQueQuepa(entero: String, corto: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    var noCabe by remember(entero) { mutableStateOf(false) }
    val abreviado = noCabe || entero == corto || corto.isEmpty()
    Text(
        if (noCabe && corto.isNotEmpty()) corto else entero,
        style = style,
        color = color,
        maxLines = if (abreviado) 2 else 1,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { if (!abreviado && it.hasVisualOverflow) noCabe = true },
        modifier = modifier,
    )
}
