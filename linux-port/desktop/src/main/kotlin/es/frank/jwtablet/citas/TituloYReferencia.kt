package es.frank.jwtablet.citas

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
