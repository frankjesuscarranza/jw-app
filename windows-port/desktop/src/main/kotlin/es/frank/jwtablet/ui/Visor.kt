package es.frank.jwtablet.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import coil3.compose.AsyncImage
import jw_app_windows.desktop.generated.resources.Res
import jw_app_windows.desktop.generated.resources.ic_cerrar
import org.jetbrains.compose.resources.painterResource
import kotlinx.coroutines.launch

/** Una ilustración de la página que se puede ampliar: qué es, cómo está pintada y dónde. */
@Stable
class Ampliable(val imagen: String, val pie: String) {
    /** Lo que ya está pintado en la página: con esto el visor arranca sin esperar a nada. */
    internal var pintada: Painter? = null
    internal var lugar: LayoutCoordinates? = null

    internal fun rectangulo(): Rect? = lugar?.rectangulo()
}

private fun LayoutCoordinates.rectangulo(): Rect? =
    if (!isAttached || size.width == 0) null
    else Rect(positionInRoot(), Size(size.width.toFloat(), size.height.toFloat()))

/** Qué ilustración está ampliada ahora mismo, si hay alguna. */
@Stable
class Visor {
    internal var abierta by mutableStateOf<Ampliable?>(null)

    fun abrir(ilustracion: Ampliable) {
        val medida = ilustracion.pintada?.intrinsicSize ?: return
        if (medida.isSpecified && medida.width > 0f && medida.height > 0f) abierta = ilustracion
    }

    /** Mientras la ilustración está en el visor, su hueco de la página se queda vacío. */
    fun esLaAbierta(ilustracion: Ampliable) = abierta === ilustracion
}

val LocalVisor = staticCompositionLocalOf { Visor() }

/** Envuelve la app para que las ilustraciones se amplíen por encima de todo, barra incluida. */
@Composable
fun ConVisor(contenido: @Composable () -> Unit) {
    val visor = remember { Visor() }
    CompositionLocalProvider(LocalVisor provides visor) {
        Box(Modifier.fillMaxSize()) {
            contenido()
            CapaDelVisor(visor)
        }
    }
}

@Composable
private fun CapaDelVisor(visor: Visor) {
    val ilustracion = visor.abierta ?: return
    key(ilustracion) { VisorDeIlustracion(ilustracion) { visor.abierta = null } }
}

/**
 * La ilustración crece desde su sitio en la página hasta llenar la pantalla, y al cerrar
 * vuelve a él. Es la misma imagen ya pintada, movida y escalada solo en fase de dibujo:
 * ni ventana nueva, ni recarga, ni maquetación por fotograma. La versión a más
 * resolución se funde encima cuando llega. Se cierra tocando en cualquier parte.
 */
@Composable
private fun VisorDeIlustracion(ilustracion: Ampliable, onCerrada: () -> Unit) {
    val avance = remember { Animatable(0f) }
    val alcance = rememberCoroutineScope()
    var cerrando by remember { mutableStateOf(false) }
    val cerrar: () -> Unit = {
        if (!cerrando) {
            cerrando = true
            // Si aún se estaba abriendo, da la vuelta desde donde vaya.
            alcance.launch {
                avance.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
                onCerrada()
            }
        }
    }
    // La versión grande se pide al llegar: descifrarla y subirla a la pantalla a mitad
    // de camino robaba fotogramas a la animación.
    var haLlegado by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        avance.animateTo(1f, tween(340, easing = Llegada))
        haLlegado = true
    }
    BackHandler(onBack = cerrar)

    val pintada = ilustracion.pintada ?: return
    val medida = pintada.intrinsicSize
    var destino by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // El pie y la cruz entran cuando la imagen ya va llegando.
    val alfaDetalles = { ((avance.value - 0.5f) / 0.5f).coerceIn(0f, 1f) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Color.Black, alpha = 0.94f * avance.value) }
            .pointerInput(Unit) { detectTapGestures { cerrar() } }
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        // En apaisado la imagen llega arriba del todo: se deja a los lados el hueco de la cruz.
        val lados = if (maxWidth > maxHeight) 56.dp else 20.dp
        Column(
            Modifier.padding(horizontal = lados, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .weight(1f, fill = false)
                    .aspectRatio(medida.width / medida.height)
                    .onPlaced { destino = it }
                    .graphicsLayer {
                        val fin = destino?.rectangulo()
                        if (fin == null) {
                            alpha = 0f
                            return@graphicsLayer
                        }
                        val p = avance.value
                        val inicio = ilustracion.rectangulo()
                        transformOrigin = TransformOrigin(0f, 0f)
                        val escala: Float
                        if (inicio != null) {
                            escala = lerp(inicio.width / fin.width, 1f, p)
                            translationX = lerp(inicio.left - fin.left, 0f, p)
                            translationY = lerp(inicio.top - fin.top, 0f, p)
                        } else {
                            // La página ya no la tiene a la vista: un fundido basta.
                            escala = 1f
                            alpha = p
                        }
                        scaleX = escala
                        scaleY = escala
                        shape = RoundedCornerShape(lerp(12.dp.toPx(), 16.dp.toPx(), p) / escala)
                        clip = true
                    },
            ) {
                Image(pintada, contentDescription = ilustracion.pie.ifEmpty { null }, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                if (haLlegado) {
                    AsyncImage(
                        model = ilustracion.imagen,
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            if (ilustracion.pie.isNotEmpty()) {
                Text(
                    ilustracion.pie,
                    style = MaterialTheme.typography.bodyLarge,
                    fontStyle = FontStyle.Italic,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 14.dp).graphicsLayer { alpha = alfaDetalles() },
                )
            }
        }
        IconButton(
            onClick = cerrar,
            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(48.dp).graphicsLayer { alpha = alfaDetalles() },
        ) {
            Icon(
                painterResource(Res.drawable.ic_cerrar),
                contentDescription = T.cerrar,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Sale con decisión y se posa despacio. */
private val Llegada = CubicBezierEasing(0.2f, 0f, 0f, 1f)
