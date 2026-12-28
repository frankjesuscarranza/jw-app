package es.frank.jwtablet.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import kotlin.math.roundToInt

/** Frena con suavidad al final: el gesto se siente natural, no mecánico. */
internal val FrenadaSuave = CubicBezierEasing(0.35f, 0f, 0.15f, 1f)

/**
 * Lleva la lista hasta [indice] (dejándolo a [tope] píxeles del borde de arriba)
 * siempre en un solo gesto corto: si el destino está lejos, se coloca sin animación a un
 * [tramo] de él y recorre solo lo último. Así dura lo mismo esté donde esté, en las dos
 * direcciones, y no hay recorridos largos ni frenazos intermedios.
 */
internal suspend fun LazyListState.asentarEn(indice: Int, tope: Int, tramo: Float) {
    val suave = tween<Float>(500, easing = FrenadaSuave)
    val aLaVista = layoutInfo.visibleItemsInfo.firstOrNull { it.index == indice }
    if (aLaVista != null) {
        animateScrollBy((aLaVista.offset - tope).toFloat(), suave)
        return
    }
    val adelante = indice >= firstVisibleItemIndex
    val previo = if (adelante) tramo else -tramo
    scrollToItem(indice, (-(tope + previo)).roundToInt())
    val colocado = layoutInfo.visibleItemsInfo.firstOrNull { it.index == indice }
    var restante = if (colocado != null) (colocado.offset - tope).toFloat() else previo
    // En los bordes de la lista no queda recorrido hacia el destino: se retrocede un tramo
    // sin animación y el asentamiento se hace igualmente, hasta donde la lista llegue.
    if (restante > 0f && !canScrollForward) {
        scrollBy(-tramo)
        restante = tramo
    } else if (restante < 0f && !canScrollBackward) {
        scrollBy(tramo)
        restante = -tramo
    }
    animateScrollBy(restante, suave)
}
