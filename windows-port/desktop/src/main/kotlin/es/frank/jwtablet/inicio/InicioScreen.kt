package es.frank.jwtablet.inicio

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.heightIn
import es.frank.jwtablet.citas.TituloDeCita
import es.frank.jwtablet.ui.ALTO_DE_BARRA
import es.frank.jwtablet.ui.BarraAzul
import es.frank.jwtablet.ui.ventanaDe
import es.frank.jwtablet.ui.seccion
import es.frank.jwtablet.ui.recordarSeccion
import es.frank.jwtablet.ui.recordarCentrador
import es.frank.jwtablet.ui.LocalCentrador
import androidx.compose.runtime.CompositionLocalProvider
import es.frank.jwtablet.citas.LoCitado
import es.frank.jwtablet.citas.Portada
import es.frank.jwtablet.citas.TituloYReferencia
import es.frank.jwtablet.citas.TextoConBurbuja
import es.frank.jwtablet.data.TextosDeReunion
import es.frank.jwtablet.ui.asentarEn
import androidx.compose.material3.ButtonDefaults
import kotlinx.coroutines.delay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.ui.ConLetraElegida
import es.frank.jwtablet.ui.anunciaPlegado
import es.frank.jwtablet.citas.conNumerosDiscretos
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.graphics.painter.Painter
import es.frank.jwtablet.ui.Plegable
import es.frank.jwtablet.ui.giroAlPlegar
import jw_app_windows.desktop.generated.resources.ic_libro
import jw_app_windows.desktop.generated.resources.ic_revista
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.VerticalDivider
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.layout.PaddingValues
import es.frank.jwtablet.data.DailyText
import es.frank.jwtablet.data.plainCitation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import es.frank.jwtablet.ui.Literata
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.BorderStroke
import es.frank.jwtablet.ui.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import es.frank.jwtablet.ui.Button
import androidx.compose.material3.Icon
import es.frank.jwtablet.ui.IconButton
import androidx.compose.material3.MaterialTheme
import es.frank.jwtablet.ui.Surface
import androidx.compose.material3.Text
import es.frank.jwtablet.ui.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import es.frank.jwtablet.ui.htmlAAnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jw_app_windows.desktop.generated.resources.Res
import jw_app_windows.desktop.generated.resources.ic_anterior
import jw_app_windows.desktop.generated.resources.ic_cerrar
import jw_app_windows.desktop.generated.resources.ic_descargar
import jw_app_windows.desktop.generated.resources.ic_desplegar
import jw_app_windows.desktop.generated.resources.ic_lista
import jw_app_windows.desktop.generated.resources.ic_siguiente
import es.frank.jwtablet.ui.Esqueleto
import es.frank.jwtablet.ui.ParrafoEsqueleto
import es.frank.jwtablet.ui.rememberPulso
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.Publicaciones
import es.frank.jwtablet.data.Scripture
import es.frank.jwtablet.data.Source
import kotlinx.coroutines.launch

/** Página de inicio: el texto diario, empezando por el de hoy. */
@Composable
fun InicioScreen(
    onAbrirVersiculo: (libro: Int, capitulo: Int, versiculo: Int) -> Unit,
    vm: InicioViewModel,
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.alVolver() }

    val texto = ui.texto
    var abriendoArticulo by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    // La página vuelve a la altura donde se dejó (al cambiar de pestaña o con «Volver a…»).
    val scrollPagina = rememberScrollState(vm.scroll)
    LaunchedEffect(scrollPagina) { snapshotFlow { scrollPagina.value }.collect { vm.scroll = it } }

    // Al cambiar de día la página sube al principio y entra con un fundido y un empujoncito
    // hacia el lado del cambio; al llegar el texto, con un fundido. Solo toca la fase de dibujo.
    val aparicion = remember { Animatable(1f) }
    var empuje by remember { mutableFloatStateOf(0f) }
    var fechaVista by remember { mutableStateOf(ui.fecha) }
    LaunchedEffect(ui.fecha, texto == null) {
        val salto = ui.fecha.compareTo(fechaVista)
        fechaVista = ui.fecha
        if (salto != 0) {
            // Cambio de día: lo nuevo entra deslizándose un poco desde el lado del gesto.
            scrollPagina.scrollTo(0)
            empuje = salto.coerceIn(-1, 1).toFloat()
            aparicion.snapTo(0f)
            aparicion.animateTo(1f, tween(280, easing = LinearOutSlowInEasing))
        } else if (texto != null) {
            // El texto sustituye al esqueleto del mismo día: solo un fundido, sin saltos.
            empuje = 0f
            aparicion.snapTo(0.35f)
            aparicion.animateTo(1f, tween(320, easing = LinearOutSlowInEasing))
        }
    }

    // En horizontal, la cita tocada se resalta en la columna derecha.
    var citaResaltada by remember(ui.fecha) { mutableStateOf(-1 to 0) }
    val estadoCitas = rememberLazyListState()

    val verArticulo: (Source) -> Unit = { abierta ->
        if (!abriendoArticulo) {
            scope.launch {
                abriendoArticulo = true
                val url = vm.enlaceFuente(abierta)
                abriendoArticulo = false
                if (url != null) runCatching { uriHandler.openUri(url) }
            }
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            // Deslizar en horizontal cambia de día, como en la lectura de la Biblia.
            .pointerInput(Unit) {
                val umbral = 64.dp.toPx()
                var arrastre = 0f
                detectHorizontalDragGestures(
                    onDragStart = { arrastre = 0f },
                    onDragEnd = {
                        if (arrastre <= -umbral) vm.siguiente()
                        else if (arrastre >= umbral) vm.anterior()
                    },
                ) { _, cuanto -> arrastre += cuanto }
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        val horizontal = maxWidth > maxHeight
        // El panel de textos citados acompaña al texto en las dos orientaciones; se puede
        // recoger para leer a toda pantalla y volver a abrirse desde la cabecera.
        var panelAbierto by rememberSaveable { mutableStateOf(true) }
        // Las citas se pueden plegar desde su rótulo; entran desplegadas.
        var citasDesplegadas by rememberSaveable { mutableStateOf(true) }
        val tramoCitas = with(LocalDensity.current) { 160.dp.toPx() }

        // Tocar una cita del texto la resalta y desliza el panel hasta ella (abriéndolo si
        // estaba recogido); si no tenemos su texto a mano, a la Biblia.
        val alTocarCita: (Int, Int, Int, Int?) -> Unit = { libro, capitulo, versiculo, indice ->
            val valida = indice?.let { texto?.scriptures?.getOrNull(it) }?.takeIf { it.text.isNotBlank() }
            if (valida != null && indice != null) {
                val estabaCerrado = !panelAbierto || !citasDesplegadas
                panelAbierto = true
                citasDesplegadas = true
                citaResaltada = indice to (citaResaltada.second + 1)
                scope.launch {
                    // Si el panel o las citas estaban recogidos, que terminen de abrirse antes de deslizar.
                    if (estabaCerrado) delay(320)
                    // Un solo gesto suave hasta la cita, también cuando queda hacia arriba.
                    estadoCitas.asentarEn(indice, 0, tramoCitas)
                }
            } else {
                onAbrirVersiculo(libro, capitulo, versiculo)
            }
        }

        // El texto del día y el panel de textos citados: lado a lado en horizontal,
        // texto arriba y panel abajo en vertical, que queda más a mano.
        // En un móvil, un alto fijo dejaría a la vista un solo renglón del texto.
        val altoPanel = minOf(400.dp, maxHeight * 0.42f)
        val columnaTexto: @Composable () -> Unit = {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            BarraAzul {
                Box(contentAlignment = Alignment.Center) {
                    Cabecera(
                        ui,
                        onAnterior = vm::anterior,
                        onSiguiente = vm::siguiente,
                        onHoy = vm::irAHoy,
                        onPanel = if (panelAbierto) null else ({ panelAbierto = true }),
                        conNombre = this@BoxWithConstraints.maxWidth >= 600.dp,
                        modifier = Modifier.widthIn(max = 760.dp).padding(start = 26.dp, end = 14.dp),
                    )
                }
            }
            Column(
                Modifier
                    .widthIn(max = 760.dp)
                    .verticalScroll(scrollPagina)
                    .padding(start = 26.dp, end = 26.dp, top = 10.dp, bottom = 24.dp),
            ) {
                Column(
                    Modifier.graphicsLayer {
                        alpha = aparicion.value
                        translationX = empuje * (1f - aparicion.value) * 24.dp.toPx()
                    }
                ) {
                    ConLetraElegida { ContenidoDelDia(texto, ui.error, vm::reintentar, alTocarCita, onFuente = null) }
                }
                Spacer(Modifier.height(24.dp))
                if (!panelAbierto) {
                    // Con el panel recogido, el libro del año vuelve al pie del texto.
                    LibroDelAnio(ui, onDescargar = vm::descargar, onBorrar = vm::borrar)
                    Spacer(Modifier.height(24.dp))
                }
            }
            }
        }
        val panelCitas: @Composable (Modifier) -> Unit = { modificadorPanel ->
            Column(modificadorPanel) {
                // La etiqueta queda fija: al cambiar de día solo se funde la lista.
                BarraAzul { Row(
                    verticalAlignment = Alignment.CenterVertically,
                    // 28 = los 18 del panel más los 10 internos de las tarjetas: así el rótulo
                    // queda en la misma vertical que las citas y que EXTRACTO DE.
                    modifier = Modifier
                        .clickable {
                            citasDesplegadas = !citasDesplegadas
                            // Se abren por encima de lo que se esté viendo: la lista vuelve al principio.
                            if (citasDesplegadas) scope.launch { estadoCitas.animateScrollToItem(0) }
                        }
                        .anunciaPlegado(citasDesplegadas)
                        // Al lado del texto, a la par con la barra del día.
                        .heightIn(min = if (horizontal) ALTO_DE_BARRA else 48.dp)
                        .padding(start = 28.dp, end = 12.dp),
                ) {
                    RotuloDePanel(T.textosCitados, painterResource(Res.drawable.ic_libro))
                    Icon(
                        painter = painterResource(Res.drawable.ic_desplegar),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .size(18.dp)
                            .giroAlPlegar(citasDesplegadas),
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { panelAbierto = false }) {
                        Icon(
                            painterResource(Res.drawable.ic_cerrar),
                            contentDescription = T.cerrar,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } }
                val centrador = recordarCentrador(estadoCitas)
                CompositionLocalProvider(LocalCentrador provides centrador) { ConLetraElegida { LazyColumn(
                    state = estadoCitas,
                    contentPadding = PaddingValues(start = 18.dp, end = 20.dp, top = 0.dp, bottom = 20.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .ventanaDe(centrador)
                        .graphicsLayer {
                            alpha = aparicion.value
                            translationX = empuje * (1f - aparicion.value) * 24.dp.toPx()
                        },
                ) {
                    if (texto == null && ui.error == null) {
                        item { CitasEsqueleto() }
                    }
                    // Plegadas, las citas siguen en la lista con alto cero: así se animan
                    // y sus posiciones no cambian.
                    val citas = texto?.scriptures.orEmpty()
                    // Con clave: al cambiar de día la lista es otra y el estado por ítem
                    // (pulso, plegado) no debe heredarse del día anterior.
                    itemsIndexed(citas, key = { i, s -> "cita:$i:${s.citation}" }) { i, s ->
                        Plegable(citasDesplegadas) {
                            if (i > 0) SeparadorDeTextos()
                            CitaDelDia(
                                cita = s,
                                seleccionada = citaResaltada.first == i,
                                pulsoTick = if (citaResaltada.first == i) citaResaltada.second else 0,
                                onAbrir = { onAbrirVersiculo(s.book, s.chapter, s.verse) },
                                modifier = Modifier.padding(top = if (i == 0) 10.dp else 0.dp),
                            )
                            if (i == citas.lastIndex) Spacer(Modifier.height(18.dp))
                        }
                    }
                    itemsIndexed(texto?.sources.orEmpty(), key = { i, o -> "fuente:$i:${o.reference}" }) { i, origen ->
                        Column {
                            if (i > 0) SeparadorDeTextos()
                            ExtractoCompleto(
                                fuente = origen,
                                abriendo = abriendoArticulo,
                                onVerArticulo = { verArticulo(origen) },
                                modifier = Modifier.padding(top = if (i == 0) 12.dp else 0.dp),
                            )
                        }
                    }
                    item {
                        Spacer(Modifier.height(30.dp))
                        LibroDelAnio(ui, onDescargar = vm::descargar, onBorrar = vm::borrar)
                    }
                } } }
            }
        }

        if (horizontal) {
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                    columnaTexto()
                }
                AnimatedVisibility(
                    visible = panelAbierto,
                    enter = expandHorizontally(tween(260, easing = FastOutSlowInEasing), expandFrom = Alignment.Start) + fadeIn(tween(200)),
                    exit = shrinkHorizontally(tween(220, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Start) + fadeOut(tween(140)),
                ) {
                    Row {
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        panelCitas(Modifier.width(420.dp).fillMaxHeight())
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    columnaTexto()
                }
                AnimatedVisibility(
                    visible = panelAbierto,
                    enter = expandVertically(tween(260, easing = FastOutSlowInEasing), expandFrom = Alignment.Top) + fadeIn(tween(200)),
                    exit = shrinkVertically(tween(220, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top) + fadeOut(tween(140)),
                ) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        panelCitas(Modifier.fillMaxWidth().height(altoPanel))
                    }
                }
            }
        }
    }
}

/** El día en sí: tema, comentario y extractos; o el error; o un esqueleto mientras llega. */
@Composable
private fun ContenidoDelDia(
    texto: DailyText?,
    error: String?,
    onReintentar: () -> Unit,
    onCita: (Int, Int, Int, Int?) -> Unit,
    /** Sin esto (horizontal) los extractos no se pintan aquí: van en la columna derecha. */
    onFuente: ((Source) -> Unit)?,
) {
    when {
        texto != null -> {
            val tema = remember(texto) { partirTema(texto.theme) }
            TextoHtml(
                html = tema?.first ?: texto.theme,
                style = TextStyle(
                    fontFamily = Literata,
                    fontStyle = FontStyle.Italic,
                    fontSize = 21.sp,
                    lineHeight = 30.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                ),
                onCita = onCita,
                modifier = Modifier.padding(top = 10.dp),
                escrituras = texto.scriptures,
            )
            if (tema != null) {
                // La cita del tema en su propia línea, presentada: «Basado en 1 Cor. 6:18».
                TextoHtml(
                    html = T.basadoEn + tema.second,
                    style = TextStyle(
                        fontFamily = Literata,
                        fontSize = 17.sp,
                        lineHeight = 24.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    ),
                    onCita = onCita,
                    modifier = Modifier.padding(top = 8.dp),
                    escrituras = texto.scriptures,
                )
            }
            TextoHtml(
                html = texto.body,
                style = TextStyle(
                    fontFamily = Literata,
                    fontSize = 19.sp,
                    lineHeight = 30.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Justify,
                    hyphens = Hyphens.Auto,
                    lineBreak = LineBreak.Paragraph,
                    // El guionado, en el idioma del contenido: en inglés o catalán las
                    // reglas del español parten las palabras por sílabas que no existen.
                    localeList = LocaleList(Api.etiquetaLocale(Api.SIMBOLO)),
                ),
                onCita = onCita,
                modifier = Modifier.padding(top = 12.dp),
                escrituras = texto.scriptures,
            )
            if (onFuente != null) {
                texto.sources.forEach { origen ->
                    ExtractoDe(
                        fuente = origen,
                        onClick = { onFuente(origen) },
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
        }

        error != null -> Column(Modifier.padding(top = 32.dp)) {
            Text(T.noCargaDia, style = MaterialTheme.typography.titleMedium)
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
            )
            Button(onClick = onReintentar) { Text(T.reintentar) }
        }

        // Mientras llega: el tema y el comentario como bloques del mismo tamaño.
        else -> Column(Modifier.padding(top = 14.dp)) {
            val pulso = rememberPulso()
            ParrafoEsqueleto(2, pulso, alto = 18.dp, interlineado = 12.dp)
            Spacer(Modifier.height(22.dp))
            ParrafoEsqueleto(8, pulso, alto = 15.dp, interlineado = 14.dp)
            Spacer(Modifier.height(18.dp))
            Esqueleto(Modifier.width(260.dp).height(12.dp), pulso)
        }
    }
}

/** Una cita de la columna derecha: la referencia y su texto; al tocarla se abre en la Biblia. */
@Composable
private fun CitaDelDia(
    cita: Scripture,
    seleccionada: Boolean,
    pulsoTick: Int,
    onAbrir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val realce = MaterialTheme.colorScheme.primary
    val pulso = remember { Animatable(0f) }
    LaunchedEffect(pulsoTick) {
        if (pulsoTick > 0) {
            pulso.snapTo(1f)
            pulso.animateTo(0f, tween(2400, easing = LinearOutSlowInEasing))
        }
    }
    // La cita elegida conserva un realce suave; el pulso de llegada se le suma y se apaga.
    val base = if (seleccionada) 0.06f else 0f
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onAbrir)
            .drawBehind {
                drawRoundRect(
                    color = realce,
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                    alpha = base + 0.10f * pulso.value,
                )
            }
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        TituloDeCita(cita.citation.plainCitation(), style = MaterialTheme.typography.labelLarge, color = realce)
        TextoHtml(
            html = cita.text,
            style = TextStyle(
                fontFamily = Literata,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                color = MaterialTheme.colorScheme.onBackground,
            ),
            onCita = { _, _, _, _ -> },
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** Rótulo de sección del panel («TEXTOS CITADOS», «EXTRACTO DE»): azul y en negrita,
 *  como el FICHA de la Biblia, con un iconito delante. */
@Composable
private fun RotuloDePanel(texto: String, icono: Painter, modifier: Modifier = Modifier) {
    val azul = MaterialTheme.colorScheme.primary
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icono, contentDescription = null, tint = azul, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp, letterSpacing = 1.5.sp),
            fontWeight = FontWeight.Bold,
            color = azul,
        )
    }
}

/** Un extracto en la columna derecha, plegado: al tocarlo se abre con sus párrafos. */
@Composable
private fun ExtractoCompleto(
    fuente: Source,
    abriendo: Boolean,
    onVerArticulo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var abierto by rememberSaveable(fuente.reference) { mutableStateOf(false) }
    val seccion = recordarSeccion()
    Column(
        modifier
            .fillMaxWidth()
            .seccion(seccion)
            .clip(RoundedCornerShape(12.dp))
            .clickable { abierto = !abierto }
            .anunciaPlegado(abierto)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                RotuloDePanel(T.extractoDe, painterResource(Res.drawable.ic_revista))
                val referencia = remember(fuente.reference) { Publicaciones.describir(fuente.reference).texto }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Portada(fuente.reference, modifier = Modifier.padding(end = 12.dp))
                    TituloYReferencia(fuente.title, referencia)
                }
            }
            Icon(
                painter = painterResource(Res.drawable.ic_desplegar),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp).giroAlPlegar(abierto),
            )
        }
        Plegable(abierto, seccion = seccion) {
            TextoHtml(
                html = fuente.text,
                style = TextStyle(
                    fontFamily = Literata,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                ),
                onCita = { _, _, _, _ -> },
                modifier = Modifier.padding(top = 8.dp),
            )
            TextButton(onClick = onVerArticulo, enabled = !abriendo) {
                Text(if (abriendo) T.abriendo else T.verArticulo)
            }
        }
    }
}

/** De dónde sale el comentario, dicho con palabras; al tocarlo se abre el extracto. */
@Composable
private fun ExtractoDe(fuente: Source, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val referencia = remember(fuente.reference) { Publicaciones.describir(fuente.reference) }
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
    ) {
        RotuloDePanel(T.extractoDe, painterResource(Res.drawable.ic_revista))
        TituloYReferencia(fuente.title, referencia.texto, Modifier.padding(top = 6.dp))
    }
}

/** Fecha del texto y botones para pasar de un día a otro. */
@Composable
private fun Cabecera(
    ui: InicioUi,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
    onHoy: () -> Unit,
    onPanel: (() -> Unit)? = null,
    /** En un móvil el nombre del botón se comería la fecha: solo el icono. */
    conNombre: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth().heightIn(min = ALTO_DE_BARRA), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(vertical = 7.dp)) {
            Text(
                text = if (ui.fecha.year == ui.hoy.year) T.textoDiario else "${T.textoDiario} · ${ui.fecha.year}",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, letterSpacing = 1.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = ui.texto?.title?.ifBlank { null } ?: T.fechaLarga(ui.fecha),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = Literata,
                    fontWeight = FontWeight.SemiBold,
                ),
                // En un móvil la fecha no cabe en un renglón, y cortada no dice el mes.
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!ui.esHoy) {
            TextButton(onClick = onHoy) { Text(T.hoy) }
        }
        IconButton(onClick = onAnterior) {
            Icon(painterResource(Res.drawable.ic_anterior), contentDescription = T.diaAnterior)
        }
        IconButton(onClick = onSiguiente) {
            Icon(painterResource(Res.drawable.ic_siguiente), contentDescription = T.diaSiguiente)
        }
        if (onPanel != null && !conNombre) {
            IconButton(onClick = onPanel) {
                Icon(painterResource(Res.drawable.ic_lista), contentDescription = T.textosYFuentes)
            }
        } else if (onPanel != null) {
            // Con el panel recogido, un botón con nombre: se entiende mejor que un icono suelto.
            TextButton(
                onClick = onPanel,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
            ) {
                Icon(
                    painterResource(Res.drawable.ic_lista),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(T.textosYFuentes, maxLines = 1)
            }
        }
    }
}

/** Estado del libro del año y el botón para guardarlo en la tablet o quitarlo. */
@Composable
private fun LibroDelAnio(ui: InicioUi, onDescargar: () -> Unit, onBorrar: () -> Unit) {
    val anio = ui.fecha.year
    val scheme = MaterialTheme.colorScheme
    val tenue = scheme.onSurfaceVariant
    // Una tarjeta compacta y centrada al pie: visible sin competir con la lectura.
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // Guardado: no hace falta decir nada; la tarjeta es solo la invitación a descargar.
        if (ui.libroGuardado && !ui.descargando) return@Column
        Surface(
            onClick = onDescargar,
            enabled = !ui.descargando,
            shape = RoundedCornerShape(18.dp),
            color = scheme.surface,
            border = BorderStroke(1.dp, scheme.outlineVariant),
            modifier = Modifier.widthIn(max = 520.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceContainerHigh,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painterResource(Res.drawable.ic_descargar),
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
                    when {
                        ui.descargando -> {
                            Text(
                                T.descargando(anio),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            // El servidor compone el libro entero: no hay un porcentaje honesto.
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                trackColor = scheme.surfaceContainerHighest,
                            )
                        }
                        else -> {
                            Text(T.guardarLibro(anio), style = MaterialTheme.typography.titleSmall)
                            Text(
                                T.paraLeerSinConexion,
                                style = MaterialTheme.typography.bodySmall,
                                color = tenue,
                            )
                        }
                    }
                    ui.errorDescarga?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.error,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                if (ui.errorDescarga != null && !ui.descargando) {
                    Text(
                        T.reintentar,
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.primary,
                    )
                }
            }
        }
    }
}

/** Pinta el HTML del texto diario y avisa cuando se toca una cita bíblica. */
@Composable
private fun TextoHtml(
    html: String,
    style: TextStyle,
    onCita: (libro: Int, capitulo: Int, versiculo: Int, indice: Int?) -> Unit,
    modifier: Modifier = Modifier,
    /** Los textos citados que ya vienen con el día: la burbuja los enseña sin pedir nada. */
    escrituras: List<Scripture> = emptyList(),
) {
    val uriHandler = LocalUriHandler.current
    val colorEnlace = MaterialTheme.colorScheme.primary
    val alTocar = rememberUpdatedState(onCita)
    val oyente = remember {
        LinkInteractionListener { link ->
            val url = (link as? LinkAnnotation.Url)?.url ?: return@LinkInteractionListener
            val enlace = CITA.matchEntire(url)
            if (enlace != null) {
                val (libro, capitulo, versiculo, indice) = enlace.destructured
                alTocar.value(libro.toInt(), capitulo.toInt(), versiculo.toInt(), indice.toIntOrNull())
            } else if (url.startsWith("http")) {
                runCatching { uriHandler.openUri(url) }
            }
        }
    }
    val tenue = MaterialTheme.colorScheme.onSurfaceVariant
    val texto = remember(html, colorEnlace, tenue) {
        // El parseo (lo caro) se guarda y comparte; cada pantalla solo engancha su oyente.
        val clave = "${colorEnlace.value}|$html"
        val crudo = synchronized(HTML_GUARDADO) { HTML_GUARDADO[clave] } ?: run {
            val parsed = htmlAAnnotatedString(
                html = html,
                linkStyles = TextLinkStyles(style = SpanStyle(color = colorEnlace)),
            )
            val recortado = conNumerosDiscretos(parsed.subSequence(0, parsed.text.trimEnd().length), tenue)
            synchronized(HTML_GUARDADO) { HTML_GUARDADO[clave] = recortado }
            recortado
        }
        crudo.mapAnnotations { intervalo ->
            val anotacion = intervalo.item
            if (anotacion is LinkAnnotation.Url) {
                AnnotatedString.Range(
                    LinkAnnotation.Url(anotacion.url, anotacion.styles, oyente),
                    intervalo.start, intervalo.end, intervalo.tag,
                )
            } else {
                intervalo
            }
        }
    }
    TextoConBurbuja(texto, style, modifier) { enlace, escrito ->
        val destino = (enlace as? LinkAnnotation.Url)?.let { CITA.matchEntire(it.url) } ?: return@TextoConBurbuja null
        val (libro, capitulo, versiculo, indice) = destino.destructured
        val traido = indice.toIntOrNull()?.let(escrituras::getOrNull)?.takeIf { it.text.isNotBlank() }
        if (traido != null) {
            LoCitado.Escrito(traido.citation.plainCitation(), traido.text)
        } else {
            LoCitado.Pasaje(
                TextosDeReunion.citadoEn(escrito, libro.toInt(), capitulo.toInt(), versiculo.toInt()),
            )
        }
    }
}

/** Parseos de HTML ya hechos: cambiar de pestaña y volver no vuelve a parsear. */
private val HTML_GUARDADO = object : LinkedHashMap<String, AnnotatedString>(32, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AnnotatedString>) = size > 24
}

/** Raya finísima entre textos seguidos del panel, para que respiren. */
@Composable
private fun SeparadorDeTextos() {
    HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f),
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
    )
}

/** Enlace de cita del texto diario: bible://libro/capítulo/versículo#índice. */
private val CITA = Regex("bible://(\\d{1,2})/(\\d{1,3})/(\\d{1,3})(?:#(\\d+))?")

/** Huecos de citas en la columna derecha mientras llega el día. */
@Composable
private fun CitasEsqueleto(modifier: Modifier = Modifier) {
    val pulso = rememberPulso()
    Column(modifier) {
        repeat(3) { i ->
            Column(Modifier.padding(top = if (i == 0) 10.dp else 30.dp, start = 10.dp, end = 10.dp)) {
                Esqueleto(Modifier.width(110.dp).height(13.dp), pulso)
                Spacer(Modifier.height(12.dp))
                ParrafoEsqueleto(3, pulso, alto = 13.dp, interlineado = 11.dp)
            }
        }
    }
}

private val ENLACE_TEMA = Regex("<a href=\"bible://[^\"]+\">[^<]*</a>")
private val SOLO_CIERRES = Regex("^(?:</?em>|[).\\s])*$")
private val COLA_DEL_TEMA = Regex("(?:</?em>|[(\u2014\u2013\u200B\\s])+$")
private val ABRE_EM = Regex("<em>")
private val CIERRA_EM = Regex("</em>")

/**
 * Separa la cita final del tema («... (Mat. 5:37).» o «...—Matt. 5:37.») para
 * pintarla en su propia línea bajo el subtítulo, donde nunca se parte.
 */
private fun partirTema(html: String): Pair<String, String>? {
    val enlace = ENLACE_TEMA.findAll(html).lastOrNull() ?: return null
    val cola = html.substring(enlace.range.last + 1)
    if (!SOLO_CIERRES.matches(cola)) return null
    var frase = html.substring(0, enlace.range.first)
        .replace(COLA_DEL_TEMA, "")
    if (frase.isBlank()) return null
    // Cierra las cursivas que quedaron abiertas para que el trozo sea válido.
    val abiertas = ABRE_EM.findAll(frase).count() - CIERRA_EM.findAll(frase).count()
    repeat(maxOf(0, abiertas)) { frase += "</em>" }
    return frase to enlace.value
}
