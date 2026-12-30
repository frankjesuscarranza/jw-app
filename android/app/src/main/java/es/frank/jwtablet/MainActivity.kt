package es.frank.jwtablet

import es.frank.jwtablet.ui.azulDeBarra
import es.frank.jwtablet.ui.LocalOscuro
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.animation.ExitTransition
import es.frank.jwtablet.citas.ConBurbuja
import es.frank.jwtablet.biblioteca.BibliotecaScreen
import es.frank.jwtablet.biblioteca.BibliotecaViewModel
import es.frank.jwtablet.reuniones.ReunionesScreen
import es.frank.jwtablet.ui.PorDesarrollar
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.reuniones.DiasDeReunion
import es.frank.jwtablet.ui.Apariencia
import es.frank.jwtablet.ui.enOscuro
import es.frank.jwtablet.ui.fondoDe
import android.graphics.drawable.ColorDrawable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import es.frank.jwtablet.data.Api
import androidx.compose.foundation.BorderStroke
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material3.IconButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.frank.jwtablet.inicio.InicioViewModel
import es.frank.jwtablet.navegacion.EnBiblia
import es.frank.jwtablet.navegacion.EnBiblioteca
import es.frank.jwtablet.navegacion.EnReuniones
import es.frank.jwtablet.navegacion.EnTextoDiario
import es.frank.jwtablet.navegacion.Historial
import android.os.Build
import android.os.Bundle
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import es.frank.jwtablet.data.Actualizador
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import es.frank.jwtablet.bible.BibleScreen
import es.frank.jwtablet.bible.BibleViewModel
import es.frank.jwtablet.inicio.InicioScreen
import es.frank.jwtablet.pruebas.PruebasScreen
import es.frank.jwtablet.perfil.PerfilScreen
import es.frank.jwtablet.ui.ConVisor
import es.frank.jwtablet.ui.JwTheme
import es.frank.jwtablet.video.ConCine

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Imágenes: guardadas en disco aunque el servidor diga que caducan (las portadas no
        // cambian), con un fundido corto al llegar (de la memoria salen sin fundido, al
        // instante) y un límite de memoria moderado.
        Coil.setImageLoader(
            ImageLoader.Builder(applicationContext)
                .respectCacheHeaders(false)
                .crossfade(240)
                .memoryCache { MemoryCache.Builder(applicationContext).maxSizePercent(0.15).build() }
                .diskCache {
                    DiskCache.Builder()
                        .directory(cacheDir.resolve("imagenes"))
                        .maxSizeBytes(150L * 1024 * 1024)
                        .build()
                }
                .build()
        )
        Apariencia.preparar(Api.get(this).prefs)
        DiasDeReunion.preparar(Api.get(this).prefs)
        setContent {
            val oscuro = enOscuro()
            // Antes del primer fotograma y en cada cambio de tema.
            remember(oscuro) { vestirVentana(oscuro) }
            JwTheme(oscuro) { ConCine { ConVisor { ConBurbuja { App() } } } }
        }
    }

    /**
     * El fondo de la ventana y los iconos de la barra de abajo del sistema siguen al tema de la
     * app, no al del sistema. Los de arriba van siempre en blanco: tienen debajo el azul.
     */
    private fun vestirVentana(oscuro: Boolean) {
        val transparente = android.graphics.Color.TRANSPARENT
        val deNoche = SystemBarStyle.dark(transparente)
        enableEdgeToEdge(
            statusBarStyle = deNoche,
            navigationBarStyle = if (oscuro) deNoche else SystemBarStyle.light(transparente, transparente),
        )
        // Sin esto algunos sistemas (HyperOS) pintan una franja clara bajo la barra de la app.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        window.setBackgroundDrawable(ColorDrawable(fondoDe(oscuro).toArgb()))
    }
}

@Composable
private fun App() {
    var seccion by rememberSaveable { mutableIntStateOf(INICIO) }
    // La misma Biblia para toda la app: así una cita del texto diario puede abrirla.
    val biblia: BibleViewModel = viewModel()
    val inicio: InicioViewModel = viewModel()
    val biblioteca: BibliotecaViewModel = viewModel()

    // Saltos hechos al abrir citas o referencias: el aviso «Volver a…» y el botón atrás vuelven.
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
    // Las pruebas de la API viven bajo Ajustes: atrás vuelve allí.
    BackHandler(enabled = seccion == PRUEBAS) { seccion = PERFIL }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().imePadding()) {
            // La franja de la hora y la batería sigue el azul de la barra de cada pantalla.
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.safeDrawing)
                    .background(azulDeBarra(LocalOscuro.current)),
            )
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                    ),
            ) {
                // Cambiar de sección es un fundido rápido.
                AnimatedContent(
                    targetState = seccion,
                    // Solo funde la pantalla entrante: la saliente se suelta al instante
                    // y no se compone ni pinta en paralelo durante el cambio.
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
                        PERFIL -> PerfilScreen(inicio, onPruebas = { seccion = PRUEBAS })
                        BIBLIOTECA -> BibliotecaScreen(
                            vm = biblioteca,
                            onAbrirVersiculo = { libro, capitulo, versiculo ->
                                Historial.apilar(EnBiblioteca(T.volverA(biblioteca.nombreDeLoAbierto())))
                                biblia.open(libro, capitulo, versiculo)
                                seccion = BIBLIA
                            },
                        )
                        // Secciones libres: cada fork desarrolla aquí su versión.
                        ESTUDIO -> PorDesarrollar(T.estudio, R.drawable.ic_estudio)
                        REUNIONES -> ReunionesScreen(
                            vm = viewModel(),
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
                        else -> PruebasScreen()
                    }
                }

                // «Volver a…»: abajo, sobre el contenido, mientras haya un sitio al que volver.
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
                AvisoActualizacion(Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 14.dp))
            }
            BarraInferior(
                seccion = seccion,
                onSeccion = {
                    // Entrar en «Biblia» (o volver a pulsarla) lleva a la lista de todos los
                    // libros: la pestaña siempre empieza por su raíz.
                    if (it == BIBLIA) biblia.requestBooks()
                    // En la Biblioteca se conserva lo que se estaba leyendo; pulsarla
                    // estando ya en ella vuelve a las estanterías.
                    if (it == BIBLIOTECA && seccion == BIBLIOTECA) biblioteca.irALaRaiz()
                    // Al cambiar de sección a mano ya no hay vuelta pendiente: fuera el aviso.
                    if (it != seccion) Historial.vaciar()
                    seccion = it
                },
            )
        }
    }
}

/**
 * Avisito de «Actualización disponible»: aparece arriba a la derecha al arrancar
 * si hay versión nueva en GitHub y se queda hasta que se cierre con su cruz; al
 * tocarlo, descarga el APK y abre el instalador del sistema.
 */
@Composable
private fun AvisoActualizacion(modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    val estado by Actualizador.estado.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { Actualizador.comprobar(contexto) }

    var oculto by rememberSaveable { mutableStateOf(false) }
    var descargo by remember { mutableStateOf(false) }
    LaunchedEffect(estado.descargando) {
        when {
            estado.descargando -> descargo = true
            // Tras la descarga se abre el instalador: el aviso ya hizo su trabajo.
            // Si falló, el aviso se queda, que es el único sitio donde reintentar.
            descargo && estado.error == null -> oculto = true
        }
    }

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
                        .clickable(enabled = !estado.descargando) { Actualizador.descargarEInstalar(contexto) }
                        .padding(start = 16.dp, end = 12.dp, top = 11.dp, bottom = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_descargar),
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (estado.descargando) T.descargandoApk else T.actualizacionDisponible(estado.nueva),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }
                Box(Modifier.width(1.dp).height(20.dp).background(scheme.outlineVariant))
                IconButton(onClick = { oculto = true }, modifier = Modifier.size(44.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_cerrar),
                        contentDescription = T.cerrar,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/** El aviso «Volver a…» entra subiendo un poco y sale igual. */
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

/** Píldora clara, a juego con el papel, con «Volver a …» y una cruz para olvidar los saltos. */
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
                    painterResource(R.drawable.ic_atras),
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
                    painterResource(R.drawable.ic_cerrar),
                    contentDescription = T.olvidar,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * Barra de secciones: baja y con el nombre al lado del icono, para no quitar sitio al texto.
 * En pantallas estrechas (móvil) no caben así: el nombre va debajo del icono.
 */
@Composable
private fun BarraInferior(seccion: Int, onSeccion: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(color = scheme.surfaceContainer) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                ),
        ) {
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
                        selected = actual,
                        onClick = { onSeccion(id) },
                        shape = RoundedCornerShape(if (estrecha) 14.dp else 50.dp),
                        color = if (actual) azulDeBarra(LocalOscuro.current) else Color.Transparent,
                        contentColor = if (actual) Color.White else scheme.onSurfaceVariant,
                        modifier = (if (estrecha) Modifier.weight(1f) else Modifier).semantics { role = Role.Tab },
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
                            // En vertical caben las seis pestañas solo a su ancho natural;
                            // el mínimo ancho es para que se vean parejas cuando sobra sitio.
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
// Pruebas no está en la barra: se llega desde Ajustes → Servidor personalizado.
private const val PRUEBAS = 2
private const val PERFIL = 3
private const val REUNIONES = 4
private const val ESTUDIO = 5
private const val BIBLIOTECA = 6

private val SECCIONES get() = listOf(
    Triple(INICIO, T.inicio, R.drawable.ic_inicio),
    Triple(BIBLIA, T.biblia, R.drawable.ic_libro),
    Triple(BIBLIOTECA, T.biblioteca, R.drawable.ic_biblioteca),
    Triple(ESTUDIO, T.estudio, R.drawable.ic_estudio),
    Triple(REUNIONES, T.reuniones, R.drawable.ic_reuniones),
    Triple(PERFIL, T.ajustes, R.drawable.ic_ajustes),
)
