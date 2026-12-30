package es.frank.jwtablet.biblioteca

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.frank.jwtablet.ui.T
import kotlinx.coroutines.delay

/**
 * Las letras de una lista alfabética, en columna a su derecha: al tocar una, o al deslizar por
 * ellas, la lista salta a sus entradas, que se realzan un momento. La que se está viendo va marcada.
 */
@Composable
internal fun IndiceDeLetras(
    /** Cada letra y la posición de su primera entrada. */
    letras: List<Pair<String, Int>>,
    rejilla: LazyGridState,
    /** Lo que va en la rejilla antes de las entradas. */
    delante: Int,
    /** La letra a la que se ha saltado; null cuando su realce debe apagarse. */
    onDestacar: (String?) -> Unit,
) {
    val esquema = MaterialTheme.colorScheme
    val tacto = LocalHapticFeedback.current
    val destacar by rememberUpdatedState(onDestacar)
    // La posición en [letras] de la elegida, y un aviso por salto para repetirla.
    var elegida by remember(letras) { mutableIntStateOf(-1) }
    var salto by remember(letras) { mutableIntStateOf(0) }
    var pulsando by remember { mutableStateOf(false) }
    val aLaVista by remember(letras, delante) {
        derivedStateOf {
            val primera = rejilla.firstVisibleItemIndex - delante
            letras.indexOfLast { it.second <= primera }.coerceAtLeast(0)
        }
    }
    val irA = { i: Int ->
        elegida = i
        salto++
        rejilla.requestScrollToItem(letras[i].second + delante)
        destacar(letras[i].first)
    }
    LaunchedEffect(salto, pulsando) {
        if (salto > 0 && !pulsando) {
            delay(1300)
            elegida = -1
            destacar(null)
        }
    }

    BoxWithConstraints(Modifier.width(40.dp).fillMaxHeight().padding(vertical = 8.dp), contentAlignment = Alignment.TopCenter) {
        val alto = (maxHeight / letras.size).coerceAtMost(34.dp)
        // En una pantalla tan baja que no se podría acertar, mejor no estorbar.
        if (alto < 13.dp) return@BoxWithConstraints
        Column(
            Modifier
                .fillMaxWidth()
                .pointerHoverIcon(PointerIcon.Hand)
                .pointerInput(letras, delante) {
                    awaitEachGesture {
                        val toque = awaitFirstDown()
                        toque.consume()
                        pulsando = true
                        var ultima = -1
                        var y = toque.position.y
                        while (true) {
                            val i = (y / size.height * letras.size).toInt().coerceIn(letras.indices)
                            if (i != ultima) {
                                if (ultima >= 0) tacto.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                ultima = i
                                irA(i)
                            }
                            val cambio = awaitPointerEvent().changes.firstOrNull { it.id == toque.id } ?: break
                            cambio.consume()
                            if (!cambio.pressed) break
                            y = cambio.position.y
                        }
                        pulsando = false
                    }
                },
        ) {
            letras.forEachIndexed { i, (letra, _) ->
                val marcada = i == if (elegida >= 0) elegida else aLaVista
                Box(
                    Modifier.fillMaxWidth().height(alto).semantics {
                        contentDescription = T.irALaLetra(letra)
                        onClick { irA(i); true }
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        letra,
                        fontSize = if (alto < 20.dp) 10.sp else 14.sp,
                        fontWeight = if (marcada) FontWeight.Bold else FontWeight.Medium,
                        color = if (marcada) esquema.primary else esquema.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
