package es.frank.jwtablet.ui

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

/** El gesto común de plegar y desplegar: crece o encoge desde arriba con un fundido ligero. */
@Composable
internal fun Plegable(
    visible: Boolean,
    modifier: Modifier = Modifier,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = expandVertically(tween(ABRIR, easing = FastOutSlowInEasing), expandFrom = Alignment.Top) +
            fadeIn(tween(ABRIR)),
        exit = shrinkVertically(tween(CERRAR, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top) +
            fadeOut(tween(CERRAR * 2 / 3)),
    ) {
        Column(content = contenido)
    }
}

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
