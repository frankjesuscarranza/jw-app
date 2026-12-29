package es.frank.jwtablet.video

import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import es.frank.jwtablet.R
import es.frank.jwtablet.data.VideoItem
import es.frank.jwtablet.ui.T
import kotlinx.coroutines.delay

/**
 * El vídeo que se está viendo, por encima de toda la app. Vive fuera de la pantalla para
 * que girar la tablet no lo cierre: sigue por donde iba.
 */
object Cine {
    internal var abierto by mutableStateOf<VideoItem?>(null)
        private set
    internal var vaPor = 0L

    fun poner(video: VideoItem) {
        vaPor = 0L
        abierto = video
    }

    internal fun cerrar() {
        abierto = null
    }
}

/** Envuelve la app para que los vídeos se vean por encima de todo, barra incluida. */
@Composable
fun ConCine(contenido: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        contenido()
        Cine.abierto?.let { video -> key(video) { Sala(video, onCerrar = Cine::cerrar) } }
    }
}

private const val SALTO = 10_000L
private const val ESCONDER_A_LOS_MS = 3_000L

/**
 * La sala: el vídeo sobre negro y, encima, sus mandos, que se esconden solos. Con el dedo,
 * un toque los enseña o los quita; con el ratón salen al moverlo y un clic pausa o sigue.
 * Con teclado: espacio, y las flechas para ir atrás o adelante.
 */
@Composable
private fun Sala(video: VideoItem, onCerrar: () -> Unit) {
    val calidad = calidadParaLaPantalla()
    val direccion = remember(video) { video.archivo(calidad) }.orEmpty()
    val pelicula = recordarPelicula(direccion, Cine.vaPor)
    BackHandler(onBack = onCerrar)
    AmbienteDeCine(pelicula.reproduciendo)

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
            .focusRequester(foco)
            .focusable()
            .onPreviewKeyEvent { evento ->
                val accion: (() -> Unit)? = when (evento.key) {
                    Key.Spacebar -> pelicula::alternar
                    Key.DirectionLeft -> ({ pelicula.irA(pelicula.posicion - SALTO) })
                    Key.DirectionRight -> ({ pelicula.irA(pelicula.posicion + SALTO) })
                    else -> null
                }
                if (accion != null && evento.type == KeyEventType.KeyDown) conMandos(accion)
                accion != null
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val evento = awaitPointerEvent(PointerEventPass.Initial)
                        if (evento.type == PointerEventType.Move && evento.changes.any { it.type == PointerType.Mouse }) {
                            conMandos {}
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val toque = awaitFirstDown()
                    if (waitForUpOrCancellation() == null) return@awaitEachGesture
                    if (toque.type == PointerType.Mouse) conMandos(pelicula::alternar) else mandos = !mandos
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        PantallaDeVideo(pelicula, Modifier.aspectRatio(16f / 9f))
        if (pelicula.cargando && !pelicula.fallo) CircularProgressIndicator(color = Color.White)

        AnimatedVisibility(mandos || pelicula.fallo, enter = fadeIn(tween(160)), exit = fadeOut(tween(260))) {
            Mandos(video, pelicula, conMandos, onCerrar)
        }
    }
}

private val DE_ARRIBA = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent))
private val DE_ABAJO = Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f)))

@Composable
private fun Mandos(video: VideoItem, pelicula: Pelicula, conMandos: (() -> Unit) -> Unit, onCerrar: () -> Unit) {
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
            Mando(R.drawable.ic_cerrar, T.cerrar, onClick = onCerrar)
        }

        if (pelicula.fallo) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(T.videoNoCargado, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                TextButton(onClick = pelicula::reintentar) { Text(T.reintentar, color = Color.White) }
            }
            return@Box
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(36.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.align(Alignment.Center),
        ) {
            Mando(R.drawable.ic_atrasar, T.atrasar10, 56) { conMandos { pelicula.irA(pelicula.posicion - SALTO) } }
            // Mientras carga, su sitio lo ocupa la rueda.
            if (pelicula.cargando) {
                Box(Modifier.size(76.dp))
            } else {
                val icono = if (pelicula.reproduciendo) R.drawable.ic_pausa else R.drawable.ic_reproducir
                Mando(icono, if (pelicula.reproduciendo) T.pausar else T.reproducir, 76) { conMandos(pelicula::alternar) }
            }
            Mando(R.drawable.ic_adelantar, T.adelantar10, 56) { conMandos { pelicula.irA(pelicula.posicion + SALTO) } }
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
private fun Mando(icono: Int, descripcion: String, lado: Int = 48, onClick: () -> Unit) {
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
