package es.frank.jwtablet.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Pulso suave de los esqueletos de carga. Uno por pantalla basta: todos los bloques lo leen
 * al dibujar, así que no recomponen nada mientras late.
 */
@Composable
fun rememberPulso(): State<Float> =
    rememberInfiniteTransition(label = "pulso").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulso",
    )

/** Bloque gris redondeado que ocupa el sitio de algo que aún no ha llegado. */
@Composable
fun Esqueleto(modifier: Modifier, pulso: State<Float>, radio: Dp = 6.dp) {
    val color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    Box(
        modifier.drawBehind {
            drawRoundRect(
                color = color.copy(alpha = color.alpha * pulso.value),
                cornerRadius = CornerRadius(radio.toPx()),
            )
        }
    )
}

/** Varias líneas de texto falsas, con la última más corta, como un párrafo. */
@Composable
fun ParrafoEsqueleto(
    lineas: Int,
    pulso: State<Float>,
    modifier: Modifier = Modifier,
    alto: Dp = 14.dp,
    interlineado: Dp = 12.dp,
) {
    Column(modifier) {
        repeat(lineas) { i ->
            val ancho = when {
                i == lineas - 1 -> 0.55f
                i % 3 == 1 -> 0.94f
                i % 3 == 2 -> 0.97f
                else -> 1f
            }
            Esqueleto(
                Modifier
                    .padding(top = if (i == 0) 0.dp else interlineado)
                    .fillMaxWidth(ancho)
                    .height(alto),
                pulso,
            )
        }
    }
}
