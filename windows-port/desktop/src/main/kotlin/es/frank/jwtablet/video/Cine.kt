package es.frank.jwtablet.video

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.rememberWindowState
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.VideoItem
import es.frank.jwtablet.ui.BackHandler
import es.frank.jwtablet.ui.IconButton
import es.frank.jwtablet.ui.LocalEntorno
import es.frank.jwtablet.ui.NavegacionAtras
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.ui.TextButton
import java.awt.Point
import java.awt.Toolkit
import java.awt.image.BufferedImage
import jw_app_windows.desktop.generated.resources.Res
import jw_app_windows.desktop.generated.resources.ic_adelantar
import jw_app_windows.desktop.generated.resources.ic_atrasar
import jw_app_windows.desktop.generated.resources.ic_cerrar
import jw_app_windows.desktop.generated.resources.ic_pantalla_completa
import jw_app_windows.desktop.generated.resources.ic_pausa
import jw_app_windows.desktop.generated.resources.ic_reproducir
import jw_app_windows.desktop.generated.resources.ic_salir_pantalla_completa
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * El vídeo que se está viendo, por encima de toda la app, y si llena la pantalla del PC.
 */
object Cine {
    internal var abierto by mutableStateOf<VideoItem?>(null)
        private set
    internal var vaPor = 0L
    var pantallaCompleta by mutableStateOf(false)
        internal set

    fun poner(video: VideoItem) {
        vaPor = 0L
        abierto = video
    }

    internal fun cerrar() {
        pantallaCompleta = false
        abierto = null
    }
}

/**
 * Envuelve la app para que los vídeos se vean por encima de todo, barra incluida. A pantalla
 * completa la sala pasa a una ventana suya, que se cierra al salir: hay escritorios (Cinnamon)
 * que no devuelven a su medida una ventana que ha llenado la pantalla.
 */
@Composable
fun ConCine(ventana: WindowState, contenido: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        contenido()
        Cine.abierto?.let { video ->
            key(video) {
                val direccion = remember { video.archivo(calidadParaLaPantalla()) }.orEmpty()
                val pelicula = recordarPelicula(direccion, Cine.vaPor)
                if (Cine.pantallaCompleta) {
                    Box(Modifier.fillMaxSize().background(Color.Black))
                    PantallaCompleta(ventana) { Sala(video, pelicula, onCerrar = Cine::cerrar) }
                } else {
                    Sala(video, pelicula, onCerrar = Cine::cerrar)
                }
            }
        }
    }
}

/** Se abre donde está la app, para llenar ese monitor y no otro. */
@Composable
private fun PantallaCompleta(ventana: WindowState, contenido: @Composable () -> Unit) {
    Window(
        onCloseRequest = { Cine.pantallaCompleta = false },
        state = rememberWindowState(WindowPlacement.Fullscreen, position = ventana.position, size = ventana.size),
        title = "JW App",
        icon = androidx.compose.ui.res.painterResource("icono-jw-app.png"),
        undecorated = true,
        onPreviewKeyEvent = { evento ->
            evento.type == KeyEventType.KeyDown && evento.key == Key.Escape && NavegacionAtras.manejarEscape()
        },
    ) {
        contenido()
    }
}

private const val SALTO = 10_000L
private const val ESCONDER_A_LOS_MS = 3_000L

/**
 * La sala: el vídeo sobre negro y, encima, sus mandos, que se esconden solos con la flecha
 * del ratón y salen al moverlo. Un clic pausa o sigue, y dos lo ponen a pantalla completa.
 * Con teclado: espacio, las flechas para ir atrás o adelante, F para la pantalla completa y
 * Escape para salir de ella o cerrar.
 */
@Composable
private fun Sala(video: VideoItem, pelicula: Pelicula, onCerrar: () -> Unit) {
    val alternarPantalla = remember { { Cine.pantallaCompleta = !Cine.pantallaCompleta } }
    val atras = remember { { if (Cine.pantallaCompleta) Cine.pantallaCompleta = false else onCerrar() } }
    BackHandler(onBack = atras)

    var mandos by remember { mutableStateOf(true) }
    // Sube con cada gesto: la cuenta para esconder los mandos empieza de nuevo.
    var gestos by remember { mutableIntStateOf(0) }
    val conMandos: (() -> Unit) -> Unit = { accion ->
        accion()
        mandos = true
        gestos++
    }
    LaunchedEffect(gestos, pelicula.reproduciendo, mandos) {
        if (mandos && pelicula.reproduciendo) {
            delay(ESCONDER_A_LOS_MS)
            mandos = false
        }
    }
    LaunchedEffect(pelicula) {
        while (true) {
            Cine.vaPor = pelicula.posicion
            delay(500)
        }
    }
    val foco = remember { FocusRequester() }
    // También al esconderse los mandos: si el foco se fuera con ellos, el teclado dejaría de ir.
    LaunchedEffect(mandos, pelicula.cargando) { foco.requestFocus() }
    val entrada = remember { Animatable(0f) }
    LaunchedEffect(Unit) { entrada.animateTo(1f, tween(220)) }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = entrada.value }
            .background(Color.Black)
            .pointerHoverIcon(if (mandos || pelicula.fallo) PointerIcon.Default else SIN_FLECHA)
            .focusRequester(foco)
            .focusable()
            .onPreviewKeyEvent { evento ->
                val accion: (() -> Unit)? = when (evento.key) {
                    Key.Spacebar -> pelicula::alternar
                    Key.DirectionLeft -> ({ pelicula.irA(pelicula.posicion - SALTO) })
                    Key.DirectionRight -> ({ pelicula.irA(pelicula.posicion + SALTO) })
                    Key.F -> alternarPantalla
                    else -> null
                }
                if (accion != null && evento.type == KeyEventType.KeyDown) conMandos(accion)
                accion != null
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val evento = awaitPointerEvent(PointerEventPass.Initial)
                        // Compose repite el último movimiento al cambiar lo que hay debajo: ese no cuenta.
                        val seMueve = evento.changes.any { it.positionChange() != Offset.Zero }
                        if (evento.type == PointerEventType.Move && seMueve) conMandos {}
                    }
                }
            }
            .pointerInput(Unit) {
                var anterior = 0L
                awaitEachGesture {
                    awaitFirstDown()
                    val clic = waitForUpOrCancellation() ?: return@awaitEachGesture
                    // El segundo clic deshace la pausa del primero: solo cambia la pantalla.
                    conMandos(pelicula::alternar)
                    val doble = clic.uptimeMillis - anterior < viewConfiguration.doubleTapTimeoutMillis
                    if (doble) alternarPantalla()
                    anterior = if (doble) 0L else clic.uptimeMillis
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        PantallaDeVideo(pelicula, Modifier.aspectRatio(16f / 9f))
        if (pelicula.cargando && !pelicula.fallo) CircularProgressIndicator(color = Color.White)

        AnimatedVisibility(mandos || pelicula.fallo, enter = fadeIn(tween(160)), exit = fadeOut(tween(260))) {
            Mandos(video, pelicula, conMandos, alternarPantalla, onCerrar)
        }
    }
}

private val DE_ARRIBA = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent))
private val DE_ABAJO = Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f)))

/** Mientras se ve el vídeo, la flecha del ratón no estorba. */
private val SIN_FLECHA = PointerIcon(
    Toolkit.getDefaultToolkit()
        .createCustomCursor(BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB), Point(0, 0), "sin flecha"),
)

@Composable
private fun Mandos(
    video: VideoItem,
    pelicula: Pelicula,
    conMandos: (() -> Unit) -> Unit,
    alternarPantalla: () -> Unit,
    onCerrar: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(DE_ARRIBA)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 24.dp, end = 8.dp, top = 8.dp, bottom = 24.dp),
        ) {
            Text(
                video.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (Cine.pantallaCompleta) {
                Mando(Res.drawable.ic_salir_pantalla_completa, T.salirPantallaCompleta) { conMandos(alternarPantalla) }
            } else {
                Mando(Res.drawable.ic_pantalla_completa, T.pantallaCompleta) { conMandos(alternarPantalla) }
            }
            Box(Modifier.size(8.dp))
            Mando(Res.drawable.ic_cerrar, T.cerrar, onClick = onCerrar)
        }

        if (pelicula.fallo) {
            val entorno = LocalEntorno.current
            val enLaWeb = "https://www.jw.org/finder?lank=${video.languageAgnosticNaturalKey}&wtlocale=${Api.get(entorno).codigo}"
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(pelicula.queFalta?.let(T::faltaParaElVideo) ?: T.videoNoCargado, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                Row {
                    if (pelicula.queFalta == null) {
                        TextButton(onClick = pelicula::reintentar) { Text(T.reintentar, color = Color.White) }
                    }
                    // Si a este PC le faltan las piezas del reproductor, en la web se ve igual.
                    TextButton(onClick = { entorno.sistema.abrirEnlace(enLaWeb) }) {
                        Text(T.abrirEnNavegador, color = Color.White)
                    }
                }
            }
            return@Box
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(36.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.align(Alignment.Center),
        ) {
            Mando(Res.drawable.ic_atrasar, T.atrasar10, 56) { conMandos { pelicula.irA(pelicula.posicion - SALTO) } }
            // Mientras carga, su sitio lo ocupa la rueda.
            if (pelicula.cargando) {
                Box(Modifier.size(76.dp))
            } else {
                val icono = if (pelicula.reproduciendo) Res.drawable.ic_pausa else Res.drawable.ic_reproducir
                Mando(icono, if (pelicula.reproduciendo) T.pausar else T.reproducir, 76) { conMandos(pelicula::alternar) }
            }
            Mando(Res.drawable.ic_adelantar, T.adelantar10, 56) { conMandos { pelicula.irA(pelicula.posicion + SALTO) } }
        }

        BarraDeTiempo(
            pelicula,
            conMandos,
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(DE_ABAJO)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp),
        )
    }
}

@Composable
private fun Mando(icono: DrawableResource, descripcion: String, lado: Int = 48, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(lado.dp).background(Color.Black.copy(alpha = 0.35f), CircleShape),
    ) {
        Icon(
            painterResource(icono),
            contentDescription = descripcion,
            tint = Color.White,
            modifier = Modifier.size((lado * 0.52f).dp),
        )
    }
}

/** Por dónde va y cuánto dura; arrastrando se va a otro momento. Solo ella se repite al avanzar. */
@Composable
private fun BarraDeTiempo(pelicula: Pelicula, conMandos: (() -> Unit) -> Unit, modifier: Modifier) {
    var vaPor by remember { mutableLongStateOf(pelicula.posicion) }
    var arrastrada by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(pelicula) {
        while (true) {
            vaPor = pelicula.posicion
            delay(250)
        }
    }
    val duracion = pelicula.duracion.coerceAtLeast(1)
    val enseñada = arrastrada?.toLong() ?: vaPor
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Text(VideoItem.reloj(enseñada), style = MaterialTheme.typography.labelLarge, color = Color.White)
        Slider(
            value = enseñada.toFloat().coerceIn(0f, duracion.toFloat()),
            onValueChange = { conMandos { arrastrada = it } },
            onValueChangeFinished = {
                arrastrada?.let { sitio ->
                    pelicula.irA(sitio.toLong())
                    vaPor = sitio.toLong()
                }
                arrastrada = null
            },
            valueRange = 0f..duracion.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.3f),
            ),
            modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
        )
        Text(VideoItem.reloj(pelicula.duracion), style = MaterialTheme.typography.labelLarge, color = Color.White)
    }
}
