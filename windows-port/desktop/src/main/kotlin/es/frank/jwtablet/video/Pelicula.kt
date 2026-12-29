package es.frank.jwtablet.video

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import io.github.kdroidfilter.composemediaplayer.VideoPlayerState
import io.github.kdroidfilter.composemediaplayer.VideoPlayerSurface
import io.github.kdroidfilter.composemediaplayer.createVideoPlayerState
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** La pieza nativa del reproductor: si no carga aquí, luego fallaría sin avisar. */
private const val PIEZA_NATIVA = "io.github.kdroidfilter.composemediaplayer.windows.WindowsNativeBridge"
private const val PACIENCIA_MS = 25_000L

/**
 * Un vídeo en marcha. Lo descodifica el propio sistema (Media Foundation), así que la app
 * apenas engorda. Si faltara, como en las ediciones «N», [queFalta] lo dice y queda la web.
 */
@Stable
internal class Pelicula(private val direccion: String, desde: Long, private val ambito: CoroutineScope) {
    /** El nombre de lo que habría que instalar para ver vídeos, o null si no falta nada. */
    val queFalta: String? = PiezasDeVideo.queFalta()

    private val motor: VideoPlayerState? = if (queFalta != null) null else try {
        Class.forName(PIEZA_NATIVA)
        createVideoPlayerState()
    } catch (_: Exception) {
        null
    } catch (_: LinkageError) {
        null
    }

    var duracion by mutableLongStateOf(0L)
        private set
    var fallo by mutableStateOf(motor == null)
        private set
    val reproduciendo: Boolean get() = motor?.isPlaying == true
    val cargando: Boolean get() = !fallo && (duracion == 0L || motor?.isLoading == true)

    /** Adónde se ha pedido ir, hasta que el motor llega. */
    private var destino: Long? = desde.takeIf { it > 0 }

    val posicion: Long get() = destino ?: enElMotor()

    private fun enElMotor() = ((motor?.currentTime ?: 0.0) * 1000).toLong()

    fun alternar() {
        val motor = motor ?: return
        when {
            motor.isPlaying -> motor.pause()
            duracion > 0 && posicion >= duracion - 700 -> ambito.launch {
                irA(0)
                // Primero volver y luego seguir: si no, el motor se cree aún en el final.
                delay(300)
                motor.play()
            }
            else -> motor.play()
        }
    }

    fun irA(milisegundos: Long) {
        if (duracion <= 0) return
        val sitio = milisegundos.coerceIn(0, duracion)
        destino = sitio
        motor?.seekTo(sitio * 1000f / duracion)
        ambito.launch {
            delay(1_500)
            if (destino == sitio) destino = null
        }
    }

    /** Tras un fallo de red: por donde iba. */
    fun reintentar() {
        val motor = motor ?: return
        destino = posicion.takeIf { it > 0 }
        duracion = 0
        fallo = false
        motor.openUri(direccion)
    }

    /** Lo abre y lo sigue mientras esté en pantalla: el motor no avisa, hay que mirarlo. */
    suspend fun seguir() {
        val motor = motor ?: return
        motor.openUri(direccion)
        var esperando = 0L
        while (true) {
            delay(200)
            if (duracion == 0L && !fallo) {
                val total = (motor.duration * 1000).toLong()
                esperando += 200
                if (total > 0) {
                    duracion = total
                    destino?.let(::irA)
                } else if (motor.error != null || esperando > PACIENCIA_MS) {
                    fallo = true
                }
            } else {
                esperando = 0
            }
            destino?.let { if (reproduciendo && abs(enElMotor() - it) < 400) destino = null }
        }
    }

    @Composable
    fun Imagen(modifier: Modifier) {
        if (motor != null) VideoPlayerSurface(motor, modifier, ContentScale.Fit)
    }

    fun soltar() {
        motor?.dispose()
    }
}

@Composable
internal fun recordarPelicula(direccion: String, desde: Long): Pelicula {
    val ambito = rememberCoroutineScope()
    val pelicula = remember(direccion) { Pelicula(direccion, desde, ambito) }
    LaunchedEffect(pelicula) { pelicula.seguir() }
    DisposableEffect(pelicula) { onDispose(pelicula::soltar) }
    return pelicula
}

@Composable
internal fun PantallaDeVideo(pelicula: Pelicula, modifier: Modifier) = pelicula.Imagen(modifier)

/** Las líneas de vídeo que se bajan: un PC puede con la mejor de jw.org. */
internal fun calidadParaLaPantalla(): Int = 720
