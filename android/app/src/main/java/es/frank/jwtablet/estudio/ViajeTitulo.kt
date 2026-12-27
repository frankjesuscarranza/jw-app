package es.frank.jwtablet.estudio

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale

/** Lo que hace falta para que un título viaje entre una lista y la ficha del estudio. */
@OptIn(ExperimentalSharedTransitionApi::class)
internal class Viaje(val compartido: SharedTransitionScope, val visibilidad: AnimatedVisibilityScope)

internal val LocalViaje = staticCompositionLocalOf<Viaje?> { null }

/** La vista entra en la clave: durante un fundido, dos vistas pueden enseñar el mismo estudio. */
private data class ClaveTitulo(val id: Long, val vista: Vista)

/**
 * El título del estudio [id] viaja y cambia de tamaño entre [vista] y la ficha. Debe ir en
 * un texto que ocupe solo su ancho, no toda la fila, o la escala no cuadraría.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun Modifier.tituloViajero(id: Long, vista: Vista): Modifier {
    val viaje = LocalViaje.current ?: return this
    return with(viaje.compartido) {
        this@tituloViajero.sharedBounds(
            sharedContentState = rememberSharedContentState(ClaveTitulo(id, vista)),
            animatedVisibilityScope = viaje.visibilidad,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(120)),
            boundsTransform = { _, _ -> tween(600, easing = FastOutSlowInEasing) },
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth, Alignment.TopStart),
        )
    }
}
