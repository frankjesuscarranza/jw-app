package es.frank.jwtablet.video

import android.app.Activity
import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/**
 * Un vídeo en marcha, sobre el reproductor del propio Android: nada que añadir a la app, y
 * descodifica por hardware en cualquier tablet.
 */
@Stable
internal class Pelicula(private val direccion: String, desde: Long) {
    var reproduciendo by mutableStateOf(false)
        private set
    var cargando by mutableStateOf(true)
        private set
    var fallo by mutableStateOf(false)
        private set
    var duracion by mutableLongStateOf(0L)
        private set

    private var vista: VideoView? = null
    private var motor: MediaPlayer? = null
    /** Dónde va cuando el motor no lo sabe: al empezar, al saltar o al volver a la app. */
    private var apuntada = desde
    private var saltando = false
    private var seQuiereVer = true

    val posicion: Long
        get() = if (motor == null || saltando) apuntada else vista?.currentPosition?.toLong() ?: apuntada

    fun alternar() {
        if (reproduciendo) return pausar()
        seQuiereVer = true
        if (duracion > 0 && posicion >= duracion - 300) irA(0)
        if (motor != null) vista?.start()
        reproduciendo = true
    }

    fun pausar() {
        apuntada = posicion
        seQuiereVer = false
        vista?.pause()
        reproduciendo = false
    }

    fun irA(milisegundos: Long) {
        apuntada = milisegundos.coerceIn(0, duracion.coerceAtLeast(0))
        val listo = motor ?: return
        saltando = true
        listo.seekTo(apuntada, MediaPlayer.SEEK_CLOSEST)
    }

    /** Tras un fallo de red: por donde iba. */
    fun reintentar() {
        fallo = false
        cargando = true
        seQuiereVer = true
        vista?.setVideoURI(Uri.parse(direccion))
    }

    /**
     * Al ocultarse la app Android quita la pantalla del vídeo y con ella el motor. Aquí ya no
     * sabe por dónde iba: lo ha apuntado [pausar], un paso antes.
     */
    fun alOcultarse() {
        motor = null
        cargando = true
    }

    /** Al volver, se prepara otra vez por donde iba. */
    fun alVolver() {
        if (motor == null && !fallo) vista?.setVideoURI(Uri.parse(direccion))
    }

    fun montar(nueva: VideoView): VideoView = nueva.apply {
        vista = this
        setOnPreparedListener { listo ->
            motor = listo
            duracion = listo.duration.coerceAtLeast(0).toLong()
            cargando = false
            listo.setOnSeekCompleteListener { saltando = false }
            if (apuntada > 0) irA(apuntada)
            if (seQuiereVer) start()
            reproduciendo = seQuiereVer
        }
        setOnInfoListener { _, aviso, _ ->
            when (aviso) {
                MediaPlayer.MEDIA_INFO_BUFFERING_START -> cargando = true
                MediaPlayer.MEDIA_INFO_BUFFERING_END, MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START -> cargando = false
            }
            false
        }
        setOnCompletionListener {
            apuntada = duracion
            reproduciendo = false
        }
        setOnErrorListener { _, _, _ ->
            apuntada = posicion
            motor = null
            fallo = true
            cargando = false
            reproduciendo = false
            true
        }
        setVideoURI(Uri.parse(direccion))
    }

    fun soltar() {
        motor = null
        vista?.stopPlayback()
        vista = null
    }
}

@Composable
internal fun recordarPelicula(direccion: String, desde: Long): Pelicula {
    val pelicula = remember(direccion) { Pelicula(direccion, desde) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { pelicula.pausar() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { pelicula.alOcultarse() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { pelicula.alVolver() }
    return pelicula
}

@Composable
internal fun PantallaDeVideo(pelicula: Pelicula, modifier: Modifier) {
    AndroidView(
        factory = { pelicula.montar(VideoView(it)) },
        onRelease = { pelicula.soltar() },
        modifier = modifier,
    )
}

/** Mientras se ve un vídeo la pantalla no se apaga, y las barras del sistema se esconden. */
@Composable
internal fun AmbienteDeCine(reproduciendo: Boolean) {
    val vista = LocalView.current
    DisposableEffect(reproduciendo) {
        vista.keepScreenOn = reproduciendo
        onDispose { vista.keepScreenOn = false }
    }
    DisposableEffect(vista) {
        val barras = (vista.context as? Activity)?.window?.let { WindowCompat.getInsetsController(it, vista) }
        barras?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        barras?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { barras?.show(WindowInsetsCompat.Type.systemBars()) }
    }
}

/** Las líneas de vídeo que merece la pena bajar para esta pantalla. */
@Composable
internal fun calidadParaLaPantalla(): Int {
    val lado = LocalConfiguration.current.smallestScreenWidthDp * LocalDensity.current.density
    return if (lado >= 700) 720 else 480
}
