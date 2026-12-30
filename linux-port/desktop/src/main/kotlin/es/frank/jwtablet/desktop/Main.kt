package es.frank.jwtablet.desktop

import kotlin.system.exitProcess
import java.awt.Toolkit
import androidx.compose.ui.window.ApplicationScope
import es.frank.jwtablet.ui.azulDeBarra
import es.frank.jwtablet.ui.LocalOscuro
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import es.frank.jwtablet.ui.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import es.frank.jwtablet.ui.IconButton
import androidx.compose.material3.MaterialTheme
import es.frank.jwtablet.ui.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.runtime.LaunchedEffect
import es.frank.jwtablet.citas.ConBurbuja
import es.frank.jwtablet.data.Actualizador
import java.awt.Dimension
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.crossfade
import es.frank.jwtablet.bible.BibleScreen
import es.frank.jwtablet.bible.BibleViewModel
import es.frank.jwtablet.biblioteca.BibliotecaScreen
import es.frank.jwtablet.biblioteca.BibliotecaViewModel
import es.frank.jwtablet.inicio.InicioScreen
import es.frank.jwtablet.inicio.InicioViewModel
import es.frank.jwtablet.navegacion.EnBiblia
import es.frank.jwtablet.navegacion.EnBiblioteca
import es.frank.jwtablet.navegacion.EnReuniones
import es.frank.jwtablet.navegacion.EnTextoDiario
import es.frank.jwtablet.navegacion.Historial
import es.frank.jwtablet.perfil.PerfilScreen
import es.frank.jwtablet.plataforma.EntornoPlataforma
import es.frank.jwtablet.plataforma.crearEntornoLinux
import es.frank.jwtablet.pruebas.PruebasScreen
import es.frank.jwtablet.pruebas.PruebasViewModel
import es.frank.jwtablet.reuniones.ReunionesScreen
import es.frank.jwtablet.reuniones.ReunionesViewModel
import es.frank.jwtablet.ui.BackHandler
import es.frank.jwtablet.ui.ConVisor
import es.frank.jwtablet.ui.JwTheme
import es.frank.jwtablet.ui.LocalEntorno
import es.frank.jwtablet.ui.AtajoDeBuscar
import es.frank.jwtablet.ui.NavegacionAtras
import es.frank.jwtablet.ui.PorDesarrollar
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.reuniones.DiasDeReunion
import es.frank.jwtablet.ui.Apariencia
import es.frank.jwtablet.ui.enOscuro
import es.frank.jwtablet.ui.fondoDe
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import es.frank.jwtablet.video.ConCine
import jw_app_linux.desktop.generated.resources.Res
import jw_app_linux.desktop.generated.resources.ic_ajustes
import jw_app_linux.desktop.generated.resources.ic_atras
import jw_app_linux.desktop.generated.resources.ic_biblioteca
import jw_app_linux.desktop.generated.resources.ic_cerrar
import jw_app_linux.desktop.generated.resources.ic_descargar
import jw_app_linux.desktop.generated.resources.ic_estudio
import jw_app_linux.desktop.generated.resources.ic_inicio
import jw_app_linux.desktop.generated.resources.ic_libro
import jw_app_linux.desktop.generated.resources.ic_reuniones
import okio.Path.Companion.toOkioPath
import org.jetbrains.compose.resources.painterResource

fun main() {
    application(exitProcessOnExit = false) { Aplicacion() }
    vaciarAvisosDeVentana()
    exitProcess(0)
}

/**
 * Al cerrar la ventana, el sistema (X11) aún puede avisar de algo suyo. Si Java se apaga
 * mientras atiende ese aviso, la biblioteca gráfica espera para siempre un candado que ya nadie
 * suelta, y la app se queda sin ventana pero ocupando memoria. Por eso se atienden antes de
 * salir: `sync` recoge los pendientes, y la pausa da tiempo a los que provoquen esos.
 */
private fun vaciarAvisosDeVentana() {
    repeat(3) {
        Toolkit.getDefaultToolkit().sync()
        Thread.sleep(40)
    }
}

@Composable
private fun ApplicationScope.Aplicacion() {
    val entorno = remember { crearEntornoLinux().also {
            Apariencia.preparar(it.preferencias)
            DiasDeReunion.preparar(it.preferencias)
        }
    }
    remember(entorno) {
        SingletonImageLoader.setSafe { context ->
            ImageLoader.Builder(context)
                .crossfade(240)
                .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.15).build() }
                .diskCache {
                    DiskCache.Builder()
                        .directory(entorno.rutas.carpetaCache.resolve("imagenes").toOkioPath())
                        .maxSizeBytes(150L * 1024 * 1024)
                        .build()
                }
                .build()
        }
        true
    }

    val ventana = rememberWindowState(size = DpSize(1240.dp, 820.dp))

    Window(
        onCloseRequest = ::exitApplication,
        title = "JW App",
        icon = androidx.compose.ui.res.painterResource("icono-jw-app.png"),
        state = ventana,
        onPreviewKeyEvent = { evento ->
            when {
                evento.type != KeyEventType.KeyDown -> false
                evento.key == Key.Escape -> NavegacionAtras.manejarEscape()
                evento.key == Key.F && evento.isCtrlPressed -> AtajoDeBuscar.manejar()
                evento.isCtrlPressed && !evento.isAltPressed -> Apariencia.conTecla(evento.key)
                else -> false
            }
        },
    ) {
        // Por debajo de esto la interfaz ya no cabe con dignidad (la barra se
        // aprieta y la Biblia pierde su panel): no se deja encoger más.
        LaunchedEffect(Unit) { window.minimumSize = Dimension(720, 560) }
        val idiomaActivo by entorno.preferencias.idiomaObservado.collectAsState()
        var reinicioTick by remember { mutableIntStateOf(0) }

        CompositionLocalProvider(LocalEntorno provides entorno) {
            val oscuro = enOscuro()
            // Lo que asoma al agrandar la ventana, antes de que se pinte.
            LaunchedEffect(oscuro) { window.background = java.awt.Color(fondoDe(oscuro).toArgb()) }
            JwTheme(oscuro) {
                key(idiomaActivo, reinicioTick) {
                    ConCine(ventana) {
                        ConVisor {
                            ConBurbuja {
                                App(
                                    entorno = entorno,
                                    onReiniciarContenido = { reinicioTick++ },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun App(
    entorno: EntornoPlataforma,
    onReiniciarContenido: () -> Unit,
) {
    var seccion by rememberSaveable { mutableIntStateOf(INICIO) }
    val biblia = remember { BibleViewModel(entorno) }
    val inicio = remember { InicioViewModel(entorno) }
    val reuniones = remember { ReunionesViewModel(entorno) }
    val biblioteca = remember { BibliotecaViewModel(entorno) }
    val pruebas = remember { PruebasViewModel(entorno) }

    val pila by Historial.pila.collectAsStateWithLifecycle()
    val volver: () -> Unit = {
        when (val lugar = Historial.sacar()) {
            is EnTextoDiario -> {
                inicio.irA(lugar.fecha, lugar.scroll)
                seccion = INICIO
            }
            is EnBiblia -> {
                biblia.volverA(lugar)
                seccion = BIBLIA
            }
            is EnReuniones -> {
                // Si se había ido a un libro, la Biblioteca queda como estaba antes.
                biblioteca.cerrarVisita()
                seccion = REUNIONES
            }
            is EnBiblioteca -> seccion = BIBLIOTECA
            null -> Unit
        }
    }
    BackHandler(enabled = pila.isNotEmpty(), onBack = volver)
    BackHandler(enabled = seccion == PRUEBAS) { seccion = PERFIL }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                AnimatedContent(
                    targetState = seccion,
                    transitionSpec = { (fadeIn(tween(170)) togetherWith ExitTransition.None).using(null) },
                    label = "seccion",
                ) { actual ->
                    when (actual) {
                        INICIO -> InicioScreen(
                            onAbrirVersiculo = { libro, capitulo, versiculo ->
                                Historial.apilar(inicio.lugarActual())
                                biblia.open(libro, capitulo, versiculo)
                                seccion = BIBLIA
                            },
                            vm = inicio,
                        )
                        BIBLIA -> BibleScreen(biblia)
                        PERFIL -> PerfilScreen(
                            inicio = inicio,
                            onPruebas = { seccion = PRUEBAS },
                            onReiniciarContenido = onReiniciarContenido,
                        )
                        BIBLIOTECA -> BibliotecaScreen(
                            vm = biblioteca,
                            onAbrirVersiculo = { libro, capitulo, versiculo ->
                                Historial.apilar(EnBiblioteca(T.volverA(biblioteca.nombreDeLoAbierto())))
                                biblia.open(libro, capitulo, versiculo)
                                seccion = BIBLIA
                            },
                        )
                        ESTUDIO -> PorDesarrollar(T.estudio, Res.drawable.ic_estudio)
                        REUNIONES -> ReunionesScreen(
                            vm = reuniones,
                            onAbrirVersiculo = { libro, capitulo, versiculo ->
                                Historial.apilar(EnReuniones(T.volverA(T.reuniones)))
                                biblia.open(libro, capitulo, versiculo)
                                seccion = BIBLIA
                            },
                            onAbrirLibro = { capitulos, elegido ->
                                Historial.apilar(EnReuniones(T.volverA(T.reuniones)))
                                biblioteca.visitar(capitulos, elegido)
                                seccion = BIBLIOTECA
                            },
                        )
                        else -> PruebasScreen(pruebas)
                    }
                }

                // El último texto se guarda en un simple var (no en estado observable):
                // escribir un MutableState en plena composición provoca otra recomposición.
                val guardaAviso = remember { object { var texto = "" } }
                val ultimoAviso = pila.lastOrNull()?.aviso ?: guardaAviso.texto
                guardaAviso.texto = ultimoAviso
                AvisoVolverAnimado(
                    visible = pila.isNotEmpty(),
                    texto = ultimoAviso,
                    onVolver = volver,
                    onCerrar = Historial::vaciar,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp),
                )

                // «Actualización disponible»: unos segundos arriba a la derecha al arrancar.
                AvisoActualizacion(
                    entorno = entorno,
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 14.dp),
                )
            }
            BarraInferior(
                seccion = seccion,
                onSeccion = {
                    if (it == BIBLIA) biblia.requestBooks()
                    // En la Biblioteca se conserva lo que se estaba leyendo; pulsarla
                    // estando ya en ella vuelve a las estanterías.
                    if (it == BIBLIOTECA && seccion == BIBLIOTECA) biblioteca.irALaRaiz()
                    if (it != seccion) Historial.vaciar()
                    seccion = it
                },
            )
        }
    }
}

/**
 * Avisito de «Actualización disponible»: aparece arriba a la derecha al arrancar si
 * hay versión nueva en GitHub y se queda hasta que se cierre con su cruz; al
 * pulsarlo, abre la descarga de la versión nueva en el navegador.
 */
@Composable
private fun AvisoActualizacion(entorno: EntornoPlataforma, modifier: Modifier = Modifier) {
    val estado by Actualizador.estado.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { Actualizador.comprobar(entorno) }

    var oculto by rememberSaveable { mutableStateOf(false) }

    AnimatedVisibility(
        visible = estado.nueva.isNotEmpty() && !oculto,
        enter = fadeIn(tween(200)) + slideInVertically(tween(240, easing = FastOutSlowInEasing)) { -it / 2 },
        exit = fadeOut(tween(160)) + slideOutVertically(tween(200)) { -it / 2 },
        modifier = modifier,
    ) {
        val scheme = MaterialTheme.colorScheme
        Surface(
            shape = RoundedCornerShape(50),
            color = scheme.surface,
            contentColor = scheme.onSurface,
            border = BorderStroke(1.dp, scheme.outlineVariant),
            shadowElevation = 4.dp,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            Actualizador.abrirDescarga(entorno)
                            oculto = true
                        }
                        .padding(start = 16.dp, end = 12.dp, top = 11.dp, bottom = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painterResource(Res.drawable.ic_descargar),
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        T.actualizacionDisponible(estado.nueva),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }
                Box(Modifier.width(1.dp).height(20.dp).background(scheme.outlineVariant))
                IconButton(onClick = { oculto = true }, modifier = Modifier.size(44.dp)) {
                    Icon(
                        painterResource(Res.drawable.ic_cerrar),
                        contentDescription = T.cerrar,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AvisoVolverAnimado(
    visible: Boolean,
    texto: String,
    onVolver: () -> Unit,
    onCerrar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(160)) + slideInVertically(tween(200, easing = FastOutSlowInEasing)) { it / 2 },
        exit = fadeOut(tween(110)) + slideOutVertically(tween(140)) { it / 2 },
        modifier = modifier,
    ) {
        AvisoVolver(texto = texto, onVolver = onVolver, onCerrar = onCerrar)
    }
}

@Composable
private fun AvisoVolver(texto: String, onVolver: () -> Unit, onCerrar: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(50),
        color = scheme.surface,
        contentColor = scheme.onSurface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        shadowElevation = 4.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onVolver)
                    .padding(start = 18.dp, end = 12.dp, top = 11.dp, bottom = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(Res.drawable.ic_atras),
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(texto, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
            Box(Modifier.width(1.dp).height(20.dp).background(scheme.outlineVariant))
            IconButton(onClick = onCerrar, modifier = Modifier.size(44.dp)) {
                Icon(
                    painterResource(Res.drawable.ic_cerrar),
                    contentDescription = T.olvidar,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun BarraInferior(seccion: Int, onSeccion: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(color = scheme.surfaceContainer) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val estrecha = maxWidth < 680.dp
            val holgada = maxWidth >= 1000.dp
            Row(
                Modifier.fillMaxWidth().height(if (estrecha) 58.dp else 48.dp).padding(horizontal = if (estrecha) 6.dp else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(if (estrecha) 0.dp else 8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SECCIONES.forEach { (id, nombre, icono) ->
                    val actual = id == seccion
                    Surface(
                        onClick = { onSeccion(id) },
                        shape = RoundedCornerShape(if (estrecha) 14.dp else 50.dp),
                        color = if (actual) azulDeBarra(LocalOscuro.current) else Color.Transparent,
                        contentColor = if (actual) Color.White else scheme.onSurfaceVariant,
                        modifier = (if (estrecha) Modifier.weight(1f) else Modifier).semantics {
                            role = Role.Tab
                            selected = actual
                        },
                    ) {
                        if (estrecha) {
                            Column(
                                Modifier.padding(vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(painterResource(icono), contentDescription = null, modifier = Modifier.size(22.dp))
                                Text(nombre, style = MaterialTheme.typography.labelSmall, letterSpacing = 0.sp, maxLines = 1, softWrap = false)
                            }
                        } else {
                            Row(
                                Modifier
                                    .widthIn(min = if (holgada) 120.dp else 0.dp)
                                    .padding(horizontal = if (holgada) 18.dp else 12.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(painterResource(icono), contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(nombre, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val INICIO = 0
private const val BIBLIA = 1
private const val PRUEBAS = 2
private const val PERFIL = 3
private const val REUNIONES = 4
private const val ESTUDIO = 5
private const val BIBLIOTECA = 6

private val SECCIONES get() = listOf(
    Triple(INICIO, T.inicio, Res.drawable.ic_inicio),
    Triple(BIBLIA, T.biblia, Res.drawable.ic_libro),
    Triple(BIBLIOTECA, T.biblioteca, Res.drawable.ic_biblioteca),
    Triple(ESTUDIO, T.estudio, Res.drawable.ic_estudio),
    Triple(REUNIONES, T.reuniones, Res.drawable.ic_reuniones),
    Triple(PERFIL, T.ajustes, Res.drawable.ic_ajustes),
)
