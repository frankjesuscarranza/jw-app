package es.frank.jwtablet.ui

import android.os.Build
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

// Con las animaciones quitadas en los ajustes de Android, Compose salta al final de cada
// una por su cuenta: aquí no hay que comprobarlo.

/** Simétrica: a mitad de camino lo viejo y lo nuevo están los dos al 50 %. */
private val CurvaFundido = CubicBezierEasing(0.37f, 0f, 0.63f, 1f)

/** Fundido completo: lo que se va baja de opacidad mientras sube lo que llega. */
internal fun fundido(ms: Int = 300) = ContentTransform(
    targetContentEnter = fadeIn(tween(ms, easing = CurvaFundido)),
    initialContentExit = fadeOut(tween(ms, easing = CurvaFundido)),
    sizeTransform = null,
)

/** Lo que crece como mucho el icono de la barra que se toca. */
internal const val AUMENTO = 0.7f

/**
 * Desenfoca y atenúa mientras [activo]. Se anima al dibujar, sin recomponer. Antes de
 * Android 12 no hay desenfoque nativo: allí solo se atenúa.
 */
@Composable
internal fun Modifier.desenfocado(activo: Boolean): Modifier {
    val cantidad = animateFloatAsState(if (activo) 1f else 0f, tween(300, easing = CurvaFundido), label = "desenfoque")
    return graphicsLayer {
        val v = cantidad.value
        alpha = 1f - 0.5f * v
        val radio = 6.dp.toPx() * v
        renderEffect = if (radio > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            BlurEffect(radio, radio, TileMode.Decal)
        } else {
            null
        }
    }
}
