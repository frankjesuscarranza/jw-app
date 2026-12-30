package es.frank.jwtablet.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos

/**
 * Cuántas piezas de [total] toca componer ya. Una página larga compuesta de golpe es un tirón al
 * abrirla: aquí entran primero las que se ven ([primeras]) y el resto, de [cada] en [cada], en
 * los fotogramas siguientes. [deGolpe], todas: para volver a una página que no está arriba.
 */
@Composable
internal fun porTramos(clave: Any?, total: Int, primeras: Int, cada: Int, deGolpe: () -> Boolean = { false }): Int {
    var listas by remember(clave, total) { mutableIntStateOf(if (Snapshot.withoutReadObservation(deGolpe)) total else minOf(primeras, total)) }
    LaunchedEffect(clave, total) {
        while (listas < total) {
            withFrameNanos { }
            listas = minOf(listas + cada, total)
        }
    }
    return listas
}
