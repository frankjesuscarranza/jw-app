package es.frank.jwtablet.ui

import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Stable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.ScrollableState
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription

private const val ABRIR = 260
private const val CERRAR = 220

/**
 * El gesto común de plegar y desplegar: crece o encoge desde arriba con un fundido ligero.
 * Con [seccion], al desplegarse la página se desplaza para dejar a la vista lo que se abre.
 */
@Composable
internal fun Plegable(
    visible: Boolean,
    modifier: Modifier = Modifier,
    seccion: Seccion? = null,
    /** Lo que se abre aún está por llegar: cuando llegue y crezca, se vuelve a encuadrar. */
    porLlegar: Boolean = false,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    if (seccion != null) {
        val centrador = LocalCentrador.current
        val antes = remember { booleanArrayOf(visible) }
        LaunchedEffect(visible) {
            val seAbre = visible && !antes[0]
            antes[0] = visible
            if (seAbre) centrador?.centrar(seccion, porLlegar)
        }
    }
    AnimatedVisibility(
        visible = visible,
        modifier = if (seccion == null) modifier else modifier.onPlaced { seccion.hueco = it },
        enter = expandVertically(tween(ABRIR, easing = FastOutSlowInEasing), expandFrom = Alignment.Top) +
            fadeIn(tween(ABRIR)),
        exit = shrinkVertically(tween(CERRAR, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top) +
            fadeOut(tween(CERRAR * 2 / 3)),
    ) {
        Column(
            if (seccion == null) Modifier else Modifier.onSizeChanged { seccion.contenido = it.height },
            content = contenido,
        )
    }
}

/** Lo que mide algo plegable. Solo el alto es estado: el resto se lee al desplegar. */
@Stable
internal class Seccion {
    /** Todo ello: su cabecera y lo que se pliega. */
    internal var tarjeta: LayoutCoordinates? = null
    /** Lo que ocupa ahora mismo lo que se pliega, a medio abrir incluido. */
    internal var hueco: LayoutCoordinates? = null
    /** Lo que ocupará abierto del todo, que se sabe desde el primer fotograma. */
    internal var contenido by mutableIntStateOf(0)
}

@Composable
internal fun recordarSeccion(): Seccion = remember { Seccion() }

/** Lo que debe quedar a la vista al desplegar [seccion]. */
internal fun Modifier.seccion(seccion: Seccion): Modifier = onPlaced { seccion.tarjeta = it }

/**
 * Desplaza una página o una lista para dejar a la vista lo que se despliega en ella. La
 * página se marca con [ventanaDe]; [tapado] es lo que cubre arriba un título fijo.
 */
@Stable
internal class Centrador(private val scroll: ScrollableState, private val tapado: Int = 0) {
    internal var ventana: LayoutCoordinates? = null

    /** En el centro si cabe entero; si no, con su título arriba. Va a la vez que se abre. */
    suspend fun centrar(seccion: Seccion, porLlegar: Boolean = false) {
        // Puede haberse medido ya, así que no se borra lo que hubiera: un fotograma lo pone al día.
        var espera = 0
        do withFrameNanos { } while (seccion.contenido == 0 && espera++ < 10)
        encuadrar(seccion)
        if (!porLlegar) return
        val visto = seccion.contenido
        val sitio = falta(seccion) ?: return
        withTimeoutOrNull(ESPERA_DE_CARGA_MS) { snapshotFlow { seccion.contenido }.first { it != visto } } ?: return
        withFrameNanos { }
        // Si entretanto ha movido la página, se queda donde la ha dejado.
        val seHaMovido = abs((seccion.arriba() ?: return) - sitio.arriba) > 2f
        if (!seHaMovido) encuadrar(seccion)
    }

    private suspend fun encuadrar(seccion: Seccion) {
        // La segunda vez, por si al final de la página aún no había sitio para llegar.
        repeat(2) {
            val cuanto = falta(seccion)?.cuanto ?: return
            val puede = if (cuanto > 0) scroll.canScrollForward else scroll.canScrollBackward
            if (abs(cuanto) < 2f || (it > 0 && !puede)) return
            scroll.animateScrollBy(cuanto, tween(360, easing = FastOutSlowInEasing))
        }
    }

    private class Falta(val cuanto: Float, val arriba: Float)

    private fun Seccion.arriba(): Float? = tarjeta?.takeIf { it.isAttached }?.positionInWindow()?.y

    private fun falta(seccion: Seccion): Falta? {
        val tarjeta = seccion.tarjeta?.takeIf { it.isAttached } ?: return null
        val pagina = ventana?.takeIf { it.isAttached } ?: return null
        val abierto = seccion.hueco?.takeIf { it.isAttached }?.size?.height ?: 0
        val arriba = tarjeta.positionInWindow().y
        val destino = sitioAlDesplegar(
            alto = tarjeta.size.height - abierto + seccion.contenido,
            pagina = pagina.size.height,
            tapado = tapado,
        )
        return Falta(arriba - pagina.positionInWindow().y - destino, arriba)
    }

    private companion object {
        const val ESPERA_DE_CARGA_MS = 10_000L
    }
}

/** A qué altura de la página va algo de [alto] recién desplegado: centrado, o arriba si no cabe. */
internal fun sitioAlDesplegar(alto: Int, pagina: Int, tapado: Int = 0): Float {
    val libre = pagina - tapado
    return tapado + maxOf((libre - alto) / 2f, minOf(28f, libre / 10f))
}

internal val LocalCentrador = staticCompositionLocalOf<Centrador?> { null }

@Composable
internal fun recordarCentrador(scroll: ScrollableState, tapado: Int = 0): Centrador =
    remember(scroll, tapado) { Centrador(scroll, tapado) }

/** Marca la página o la lista que mueve [centrador]. */
internal fun Modifier.ventanaDe(centrador: Centrador): Modifier = onPlaced { centrador.ventana = it }

/** La flecha que gira acompañando a un [Plegable]; el giro solo toca la fase de dibujo. */
@Composable
internal fun Modifier.giroAlPlegar(abierto: Boolean, grados: Float = 180f): Modifier {
    val giro = animateFloatAsState(
        targetValue = if (abierto) grados else 0f,
        animationSpec = tween(ABRIR, easing = FastOutSlowInEasing),
        label = "giro",
    )
    return graphicsLayer { rotationZ = giro.value }
}

/** Para el lector de pantalla: si lo que pliega este control está abierto o cerrado. */
internal fun Modifier.anunciaPlegado(abierto: Boolean): Modifier =
    semantics { stateDescription = if (abierto) T.desplegado else T.plegado }
