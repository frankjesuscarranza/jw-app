package es.frank.jwtablet.bible

import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.semantics.Role
import es.frank.jwtablet.ui.porTramos
import androidx.compose.ui.graphics.takeOrElse
import es.frank.jwtablet.ui.ALTO_DE_BARRA
import es.frank.jwtablet.ui.EnPapel
import es.frank.jwtablet.ui.BarraAzul
import es.frank.jwtablet.navegacion.Historial
import es.frank.jwtablet.citas.ConBurbuja
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.graphics.painter.Painter
import es.frank.jwtablet.ui.ventanaDe
import es.frank.jwtablet.ui.seccion
import es.frank.jwtablet.ui.recordarSeccion
import es.frank.jwtablet.ui.recordarCentrador
import es.frank.jwtablet.ui.LocalCentrador
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.withFrameNanos
import es.frank.jwtablet.citas.LoCitado
import es.frank.jwtablet.citas.TextoConBurbuja
import es.frank.jwtablet.citas.burbujaDe
import es.frank.jwtablet.data.TextosDeReunion
import es.frank.jwtablet.data.VerseRef
import es.frank.jwtablet.ui.Plegable
import es.frank.jwtablet.ui.giroAlPlegar
import es.frank.jwtablet.ui.asentarEn
import androidx.compose.animation.scaleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.animation.Crossfade
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.foundation.lazy.LazyListScope
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.ui.Apariencia
import es.frank.jwtablet.ui.ConLetraElegida
import es.frank.jwtablet.ui.SelectorDeLetra
import es.frank.jwtablet.ui.Tema
import kotlin.math.abs
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalClipboardManager
import es.frank.jwtablet.ui.clickable
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.MutableFloatState
import androidx.compose.ui.input.pointer.pointerInput
import es.frank.jwtablet.ui.Literata
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.ui.unit.Velocity
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import java.awt.Cursor
import androidx.compose.runtime.snapshotFlow
import androidx.compose.animation.core.FastOutSlowInEasing
import es.frank.jwtablet.ui.BackHandler
import es.frank.jwtablet.ui.Esqueleto
import es.frank.jwtablet.ui.ParrafoEsqueleto
import es.frank.jwtablet.ui.rememberPulso
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import kotlin.math.roundToInt
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.IntrinsicSize
import es.frank.jwtablet.data.BookInfo
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import es.frank.jwtablet.ui.LocalEntorno
import androidx.compose.ui.unit.Dp
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import es.frank.jwtablet.ui.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import es.frank.jwtablet.ui.IconButton
import es.frank.jwtablet.ui.FilledTonalButton
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import es.frank.jwtablet.ui.OutlinedButton
import es.frank.jwtablet.ui.SuggestionChip
import es.frank.jwtablet.ui.Surface
import androidx.compose.material3.Text
import es.frank.jwtablet.ui.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalUriHandler
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import es.frank.jwtablet.ui.htmlAAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import jw_app_linux.desktop.generated.resources.Res
import jw_app_linux.desktop.generated.resources.ic_ajustes
import jw_app_linux.desktop.generated.resources.ic_anterior
import jw_app_linux.desktop.generated.resources.ic_atras
import jw_app_linux.desktop.generated.resources.ic_cerrar
import jw_app_linux.desktop.generated.resources.ic_compartir
import jw_app_linux.desktop.generated.resources.ic_copiar
import jw_app_linux.desktop.generated.resources.ic_descargar
import jw_app_linux.desktop.generated.resources.ic_desplegar
import jw_app_linux.desktop.generated.resources.ic_estrella
import jw_app_linux.desktop.generated.resources.ic_estrella_llena
import jw_app_linux.desktop.generated.resources.ic_hecho
import jw_app_linux.desktop.generated.resources.ic_libro
import jw_app_linux.desktop.generated.resources.ic_lista
import jw_app_linux.desktop.generated.resources.ic_papelera
import jw_app_linux.desktop.generated.resources.ic_siguiente
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import es.frank.jwtablet.data.Almacen
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.Chapter
import es.frank.jwtablet.data.DescargadorBiblia
import es.frank.jwtablet.data.NumberedBook
import es.frank.jwtablet.data.plainCitation
import es.frank.jwtablet.data.thumbnailUrl

private val ANCHO_LECTURA = 720.dp
/** A partir de aquí la columna de lectura ya es cómoda y no merece la pena ensancharla. */
private val ANCHO_COMODO = 640.dp
private val MARGEN_LECTURA = 32.dp
/** El panel fijo de anotaciones (pantalla ancha). */
private val ANCHO_PANEL = 380.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleScreen(vm: BibleViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    // Selector de libro y capítulo: ocupa toda la pantalla mientras está abierto.
    // Si se entró por la pestaña, arranca ya en el selector: el lector ni se compone.
    var showPicker by rememberSaveable { mutableStateOf(vm.askBooks.value) }
    // Libro cuyos capítulos se están eligiendo; null = se ven todos los libros.
    var pickerBook by rememberSaveable { mutableStateOf<Int?>(null) }
    // Si el selector se abrió desde el lector se puede cerrar con la X; si se llegó por la
    // pestaña es la raíz de la Biblia y no hay nada anterior a lo que volver.
    var pickerCerrable by rememberSaveable { mutableStateOf(!vm.askBooks.value) }
    val chapter = ui.data
    val selected = ui.selected

    val askBooks by vm.askBooks.collectAsStateWithLifecycle()
    LaunchedEffect(askBooks) {
        if (askBooks) {
            pickerBook = null
            pickerCerrable = false
            showPicker = true
            vm.booksShown()
        }
    }

    // Abrir un capítulo (una cita desde Inicio, un salto del lector) cierra el selector si
    // estaba delante. Se recuerda el último aviso atendido para no cerrarlo al volver a la
    // pestaña sin que haya pasado nada nuevo.
    val verLector by vm.verLector.collectAsStateWithLifecycle()
    var verLectorVisto by rememberSaveable { mutableStateOf(vm.verLector.value) }
    LaunchedEffect(verLector) {
        if (verLector != verLectorVisto) {
            verLectorVisto = verLector
            pickerBook = null
            showPicker = false
        }
    }

    val info by vm.info.collectAsStateWithLifecycle()
    val infoFallida by vm.infoFallida.collectAsStateWithLifecycle()
    LaunchedEffect(ui.book) { vm.loadInfo(ui.book) }
    LaunchedEffect(pickerBook) { pickerBook?.let(vm::loadInfo) }

    BackHandler(enabled = showPicker) {
        if (pickerBook != null) pickerBook = null else showPicker = false
    }

    // Con versículos marcados, atrás los desmarca: salir de la pantalla sería perderlos.
    BackHandler(enabled = !showPicker && ui.marcados.isNotEmpty()) { vm.select(null) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        // En pantalla estrecha las notas tapan la lectura: tocar versículos solo los marca, y
        // se abren desde la barra de la selección. Cerrarlas no toca lo marcado.
        var notasAbiertas by remember(chapter) { mutableStateOf(false) }
        // Cuántas veces se ha pedido la introducción desde la portada (despliega el panel).
        var introPedida by remember { mutableIntStateOf(0) }
        // El panel de anotaciones entra plegado al abrir un libro desde el selector; se abre
        // a mano, al tocar un versículo o al pedir la introducción. Si está abierto cuando se
        // cambia de libro o de capítulo, se queda abierto y quieto: conserva el último
        // capítulo cargado mientras llega el siguiente (nada de desaparecer y volver).
        // Al llegar desde una cita nace ya abierto: no hay nada en pantalla que deslizar.
        var panelAbierto by remember { mutableStateOf(wide && ui.selected != null) }
        var capituloPanel by remember { mutableStateOf(ui.data) }
        LaunchedEffect(ui.data) { if (ui.data != null) capituloPanel = ui.data }
        LaunchedEffect(ui.selected) { if (wide && ui.selected != null) panelAbierto = true }

        // El ancho del panel se ajusta arrastrando su borde, con tope
        // por los dos lados para que ni desaparezca ni se coma la lectura.
        var anchoPanel by rememberSaveable { mutableStateOf(ANCHO_PANEL.value) }
        // El ancho del texto no sigue al panel fotograma a fotograma (justificar y partir
        // palabras de nuevo cada vez es carísimo): si junto al panel cabe una columna
        // cómoda, es siempre esa; si no, cambia una sola vez, al empezar a abrirse.
        val conPanel = maxWidth - (anchoPanel.dp + 9.dp) - MARGEN_LECTURA * 2
        val anchoTexto = when {
            wide && (panelAbierto || conPanel >= ANCHO_COMODO) -> conPanel
            else -> maxWidth - MARGEN_LECTURA * 2
        }.coerceIn(0.dp, ANCHO_LECTURA)

        val reader: @Composable (Modifier) -> Unit = { modifier ->
            Reader(
                anchoTexto = anchoTexto,
                ui = ui,
                info = info[ui.book],
                onIrLibro = { b -> vm.open(b, 1) },
                onIrCapitulo = { n -> vm.open(ui.book, n) },
                onPanel = if (wide) ({ panelAbierto = !panelAbierto }) else null,
                // El enlace «Introducción y esquema» abre la introducción: en pantalla ancha, en
                // el panel; en estrecha, en la hoja de notas.
                onVerse = { vs ->
                    if (vs == null || !vs.endsWith("000")) {
                        vm.select(vs)
                    } else if (wide) {
                        panelAbierto = true
                        introPedida++
                    } else {
                        if (ui.selected != vs) vm.select(vs)
                        notasAbiertas = true
                    }
                },
                onNotas = if (wide) null else ({ notasAbiertas = true }),
                onPrevious = vm::previous,
                onNext = vm::next,
                onRetry = vm::retry,
                posicionInicial = vm.posicionActual,
                scrollAtendido = { vm.scrollAtendido },
                onScrollAtendido = { vm.scrollAtendido = it },
                onPosicion = vm::recordarPosicion,
                onLimpiar = { vm.select(null) },
                onFavoritos = vm::alternarFavoritos,
                modifier = modifier,
            )
        }

        AnimatedContent(
            targetState = showPicker,
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.985f, animationSpec = tween(220, easing = FastOutSlowInEasing))) togetherWith
                    fadeOut(tween(90))
            },
            label = "selector",
        ) { picker ->
        if (picker) {
            Picker(
                ui = ui,
                pickedBook = pickerBook,
                onPickedBook = { pickerBook = it },
                info = info,
                infoFallida = infoFallida,
                onPick = { book, chapterNumber, verse ->
                    panelAbierto = false
                    vm.open(book, chapterNumber, verse)
                    showPicker = false
                },
                onCita = { book, chapterNumber, verse ->
                    panelAbierto = false
                    vm.saltar(book, chapterNumber, verse)
                    showPicker = false
                },
                onRetry = vm::loadBooks,
                onCambiarBiblia = vm::cambiarBiblia,
                onClose = { showPicker = false },
                cerrable = pickerCerrable,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (wide) {
            Row(Modifier.fillMaxSize()) {
                reader(Modifier.weight(1f).fillMaxHeight())
                // Las anotaciones de todo el capítulo viven fijas a la derecha, como los
                // textos del día en Inicio: tocar un versículo en la lectura lleva a las suyas.
                val datos = chapter ?: capituloPanel
                AnimatedVisibility(
                    visible = panelAbierto && datos != null,
                    enter = expandHorizontally(tween(260, easing = FastOutSlowInEasing), expandFrom = Alignment.Start) + fadeIn(tween(200)),
                    exit = shrinkHorizontally(tween(220, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Start) + fadeOut(tween(140)),
                ) {
                    val quieto = remember { mutableStateOf(datos) }
                    if (datos != null) quieto.value = datos
                    val mostrado = quieto.value
                    if (mostrado != null) {
                        val densidad = LocalDensity.current.density
                        Row {
                            Box(
                                Modifier
                                    .width(9.dp)
                                    .fillMaxHeight()
                                    .pointerHoverIcon(PointerIcon(Cursor(Cursor.E_RESIZE_CURSOR)))
                                    .draggable(
                                        state = rememberDraggableState { delta ->
                                            anchoPanel = (anchoPanel - delta / densidad).coerceIn(300f, 560f)
                                        },
                                        orientation = Orientation.Horizontal,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                            ConLetraElegida {
                                PanelAnotaciones(
                                    onCerrar = { panelAbierto = false },
                                    chapter = mostrado,
                                    seleccionado = selected,
                                    introTick = introPedida,
                                    onOpenVerse = vm::openVerse,
                                    onIrVersiculo = vm::destacar,
                                    modifier = Modifier.width(anchoPanel.dp).fillMaxHeight(),
                                )
                            }
                        }
                    }
                }
            }
        } else {
            reader(Modifier.fillMaxSize())
            val desplegados = remember(chapter) { mutableStateListOf<String>() }
            if (chapter != null && selected != null && notasAbiertas) {
                val cerrar = {
                    notasAbiertas = false
                    // La introducción no se marca: al cerrarla no queda nada elegido por ella.
                    if (selected.endsWith("000")) vm.select(selected)
                }
                ModalBottomSheet(onDismissRequest = cerrar, dragHandle = { AsaAzul() }) {
                    // La hoja es otra ventana: con la burbuja de la raíz, saldría por detrás.
                    ConBurbuja { ConLetraElegida {
                        NotesPanel(
                            chapter = chapter,
                            vs = selected,
                            marcados = ui.marcados,
                            desplegados = desplegados,
                            onClose = cerrar,
                            onOpenVerse = {
                                notasAbiertas = false
                                vm.openVerse(it)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } }
                }
            }
        }
        }
    }
}

// ───────────────────────── Lectura ─────────────────────────

@Composable
private fun Reader(
    ui: BibleUi,
    anchoTexto: Dp,
    info: BookInfo?,
    onIrLibro: (Int) -> Unit,
    onIrCapitulo: (Int) -> Unit,
    onPanel: (() -> Unit)?,
    onVerse: (String?) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRetry: () -> Unit,
    posicionInicial: Pair<Int, Int>,
    scrollAtendido: () -> Int,
    onScrollAtendido: (Int) -> Unit,
    onPosicion: (Int, Int) -> Unit,
    onLimpiar: () -> Unit,
    /** Abre las notas de lo marcado; null si ya están en el panel de al lado. */
    onNotas: (() -> Unit)?,
    onFavoritos: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    // Al volver a la pestaña, la lectura sigue donde estaba.
    val inicial = remember { posicionInicial }
    val listState = rememberLazyListState(inicial.first, inicial.second)
    val chapter = ui.data
    // Dirección del último cambio de capítulo: lo que se lee se despide con un fundido breve
    // y el texto nuevo entra empujado desde ese lado. Solo alfa y desplazamiento, al dibujar.
    val empuje = remember { mutableFloatStateOf(0f) }
    val aparicion = remember { Animatable(1f) }
    val alcanceCambios = rememberCoroutineScope()
    val alAnterior: () -> Unit = {
        empuje.floatValue = -1f
        alcanceCambios.launch { aparicion.animateTo(0f, tween(90, easing = FastOutLinearInEasing)); onPrevious() }
    }
    val alSiguiente: () -> Unit = {
        empuje.floatValue = 1f
        alcanceCambios.launch { aparicion.animateTo(0f, tween(90, easing = FastOutLinearInEasing)); onNext() }
    }
    // Los saltos desde los desplegables no tienen dirección ni despedida: como al abrir
    // una cita, el texto nuevo entra con su único fundido (apagar antes hacía parpadear
    // el esqueleto en medio y se veía un flash).
    val alLibro: (Int) -> Unit = { b ->
        empuje.floatValue = 0f
        onIrLibro(b)
    }
    val alCapitulo: (Int) -> Unit = { n ->
        empuje.floatValue = 0f
        onIrCapitulo(n)
    }

    Box(modifier) {
        Box(
            Modifier
                .fillMaxSize()
                // Deslizar en horizontal pasa de capítulo, como las hojas de un libro.
                .pointerInput(Unit) {
                    val umbral = 64.dp.toPx()
                    var arrastre = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { arrastre = 0f },
                        onDragEnd = {
                            if (arrastre <= -umbral) alSiguiente()
                            else if (arrastre >= umbral) alAnterior()
                        },
                    ) { _, cuanto -> arrastre += cuanto }
                },
            contentAlignment = Alignment.Center,
        ) {
            when {
                ui.error != null -> Box(Modifier.padding(top = BARRA_LECTURA)) { ErrorBox(ui.error, onRetry) }
                ui.loading || chapter != null ->
                    ChapterText(
                        ui, info, chapter.takeUnless { ui.loading }, anchoTexto, listState, inicial, onVerse, alAnterior, alSiguiente,
                        scrollAtendido, onScrollAtendido, onPosicion, empuje, aparicion,
                    )
            }
        }
        BarraAzul {
            Row(
                Modifier.fillMaxWidth().height(BARRA_LECTURA).padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                // El nombre del libro y no «Libros»: al bajar, la portada se va y no se sabría cuál es.
                ChipLibro(actual = ui.book, libros = ui.books, onIr = alLibro, Modifier.weight(1f, fill = false))
                // En libros de un solo capítulo no hay nada que elegir: fuera el chip.
                if ((ui.currentBook?.book?.chapters ?: 1) > 1) {
                    Spacer(Modifier.width(8.dp))
                    ChipCapitulo(
                        capitulo = ui.chapter,
                        total = ui.currentBook?.book?.chapters ?: 1,
                        onIr = alCapitulo,
                    )
                }
                Spacer(Modifier.width(10.dp))
                // Las flechas viven pegadas al capítulo, que es lo que cambian.
                BotonRedondo(Res.drawable.ic_anterior, T.capAnterior, alAnterior)
                Spacer(Modifier.width(6.dp))
                BotonRedondo(Res.drawable.ic_siguiente, T.capSiguiente, alSiguiente)
                Spacer(Modifier.width(10.dp))
                }
                if (onPanel != null) {
                    BotonRedondo(Res.drawable.ic_lista, T.anotaciones, onPanel)
                    Spacer(Modifier.width(6.dp))
                }
                AjustesDeLectura()
            }
        }

        val entorno = LocalEntorno.current
        val portapapeles = LocalClipboardManager.current
        val seleccion = {
            val cap = ui.data
            if (cap == null) null
            else textoDeSeleccion(cap, ui.currentBook?.book?.standardName ?: T.libroN(ui.book), ui.chapter, ui.marcados)
        }
        val hayVuelta = Historial.pila.collectAsStateWithLifecycle().value.isNotEmpty()
        BarraSeleccion(
            cuantos = ui.marcados.size,
            favorito = ui.marcados.isNotEmpty() && ui.favoritos.containsAll(ui.marcados),
            onCopiar = {
                seleccion()?.let {
                    portapapeles.setText(AnnotatedString(it))
                    entorno.sistema.copiarTexto(it)
                }
            },
            onCompartir = {
                seleccion()?.let {
                    portapapeles.setText(AnnotatedString(it))
                    entorno.sistema.compartirTexto(it)
                }
            },
            onNotas = onNotas,
            onFavorito = onFavoritos,
            onCerrar = onLimpiar,
            // Por encima de la pastilla de «Volver a…», que va en el mismo sitio.
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = if (hayVuelta) 72.dp else 18.dp),
        )
    }
}

/** Acciones sobre los versículos marcados: copiar, compartir, favorito. */
@Composable
private fun BarraSeleccion(
    cuantos: Int,
    favorito: Boolean,
    onCopiar: () -> Unit,
    onCompartir: () -> Unit,
    onNotas: (() -> Unit)?,
    onFavorito: () -> Unit,
    onCerrar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // En un móvil no caben los nombres de los botones: solo el icono.
    val conNombres = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() } >= 600.dp
    // Recordado para que el texto no cambie durante la animación de salida.
    var ultimos by remember { mutableIntStateOf(1) }
    if (cuantos > 0) ultimos = cuantos
    AnimatedVisibility(
        visible = cuantos > 0,
        enter = fadeIn(tween(160)) + slideInVertically(tween(200)) { it / 2 },
        exit = fadeOut(tween(110)) + slideOutVertically(tween(140)) { it / 2 },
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 18.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            ) {
                Text(
                    text = T.nVersiculos(ultimos),
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(10.dp))
                if (onNotas != null) AccionDeSeleccion(T.notas, painterResource(Res.drawable.ic_lista), conNombres, onNotas)
                AccionDeSeleccion(T.copiar, painterResource(Res.drawable.ic_copiar), conNombres, onCopiar)
                AccionDeSeleccion(T.compartir, painterResource(Res.drawable.ic_compartir), conNombres, onCompartir)
                IconButton(onClick = onFavorito) {
                    Icon(
                        painterResource(if (favorito) Res.drawable.ic_estrella_llena else Res.drawable.ic_estrella),
                        contentDescription = if (favorito) T.quitarFavoritos else T.guardarFavoritos,
                        tint = if (favorito) scheme.primary else scheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onCerrar) {
                    Icon(
                        painterResource(Res.drawable.ic_cerrar),
                        contentDescription = T.cerrarSeleccion,
                        tint = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun AccionDeSeleccion(nombre: String, icono: Painter, conNombre: Boolean, onClick: () -> Unit) {
    if (conNombre) {
        TextButton(onClick = onClick) {
            Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(nombre)
        }
    } else {
        IconButton(onClick = onClick) {
            Icon(icono, contentDescription = nombre, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
    }
}

/** El texto de los versículos marcados, listo para copiar o compartir, con su referencia. */
private fun textoDeSeleccion(cap: Chapter, libro: String, capitulo: Int, vss: List<String>): String? {
    val versos = vss.mapNotNull { id -> cap.verses.firstOrNull { it.vsID == id } }.sortedBy { it.verseNumber }
    if (versos.isEmpty()) return null
    val cuerpo = versos.joinToString(" ") { v ->
        ETIQUETA_HTML.replace(v.content, " ")
            .replace("*", "")
            .replace(VARIOS_ESPACIOS, " ")
            .trim()
            .removePrefix("${v.verseNumber}")
            .trim()
    }
    val numeros = versos.map { it.verseNumber }
    return "$cuerpo\n($libro $capitulo:${compactar(numeros)})"
}

/** Números seguidos se compactan: «5-7, 9». */
private fun compactar(numeros: List<Int>): String {
    val partes = mutableListOf<String>()
    var i = 0
    while (i < numeros.size) {
        var j = i
        while (j + 1 < numeros.size && numeros[j + 1] == numeros[j] + 1) j++
        partes += if (j > i) "${numeros[i]}-${numeros[j]}" else "${numeros[i]}"
        i = j + 1
    }
    return partes.joinToString(", ")
}

/** Alto de la barra de lectura (libro, capítulo, letra, anterior/siguiente). */
private val BARRA_LECTURA = ALTO_DE_BARRA
private val ALTO_PORTADA_LECTURA = BARRA_LECTURA + 204.dp
/** Cuánto del final de la portada de lectura queda bajo el texto, fundiéndose. */
private val SOLAPE_LECTURA = 36.dp

/** Ocupa [cuanto] menos de alto de lo que mide: lo que viene después se monta encima. */
private fun Modifier.solapar(cuanto: Dp) = layout { medible, limites ->
    val colocable = medible.measure(limites)
    layout(colocable.width, (colocable.height - cuanto.roundToPx()).coerceAtLeast(0)) {
        colocable.place(0, 0)
    }
}

/** Lo que el lector tiene en pantalla: libro, ficha, capítulo y sus notas, siempre a la par. */
private class VistaLector(
    val libro: NumberedBook?,
    val info: BookInfo?,
    val capitulo: Chapter,
    val notas: Set<String>,
)

@Composable
private fun ChapterText(
    ui: BibleUi,
    info: BookInfo?,
    /** null mientras se carga: se ve la portada y un esqueleto del texto. */
    chapter: Chapter?,
    anchoTexto: Dp,
    listState: LazyListState,
    posicionInicial: Pair<Int, Int>,
    onVerse: (String?) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    scrollAtendido: () -> Int,
    onScrollAtendido: (Int) -> Unit,
    onPosicion: (Int, Int) -> Unit,
    empuje: MutableFloatState,
    aparicion: Animatable<Float, AnimationVector1D>,
) {
    val scheme = MaterialTheme.colorScheme
    val margenArriba = with(LocalDensity.current) { (BARRA_LECTURA + 20.dp).toPx() }
    val tramoAsentar = with(LocalDensity.current) { 160.dp.toPx() }
    // Siempre la misma lambda hacia los bloques: cada emisión de ui cambiaba su identidad
    // y les quitaba el skipping a todos los bloques visibles.
    val onVerseActual = rememberUpdatedState(onVerse)
    val onVerseFijo = remember { { vs: String? -> onVerseActual.value(vs) } }
    // Todos los números de versículo del mismo color: la nota ya se anuncia por su marca.
    val colors = ReaderColors(
        number = scheme.onSurfaceVariant,
        numberWithNotes = scheme.onSurfaceVariant,
        accent = scheme.primary,
    )
    // Lo último que el lector llegó a mostrar: al cambiar de libro o de capítulo lo anterior
    // sigue en pantalla despidiéndose y el relevo ocurre con el alfa a cero, así nunca hay
    // un fotograma en blanco entre un texto y el siguiente.
    var vista by remember { mutableStateOf<VistaLector?>(null) }
    // La portada solo acompaña al fundido cuando cambia el libro; entre capítulos queda fija.
    val fundirCabecera = remember { mutableStateOf(false) }
    val capMostrado = vista?.capitulo
    val withNotes = vista?.notas ?: emptySet()
    val blocks = remember(capMostrado, colors, Apariencia.letra) { capMostrado?.let { bloquesCacheados(it, withNotes, colors, Apariencia.letra) }.orEmpty() }
    val introId = capMostrado?.indice?.intro

    // Cada salto (otro capítulo, una cita, volver a un sitio) se atiende una sola vez: al volver
    // a la pestaña la lectura sigue donde estaba. Ir a un versículo o volver se ve deslizarse.
    // El cambio de capítulo es un relevo sin blancos: lo mostrado se despide atenuándose
    // mientras carga lo nuevo, el intercambio ocurre con el alfa a cero (ahí también se
    // recoloca el scroll, sin que se vea) y el texto nuevo entra con su fundido.
    LaunchedEffect(chapter, ui.scrollTick) {
        val anterior = vista
        if (chapter == null) {
            if (anterior == null) {
                // Primera carga: solo está la portada y el esqueleto, que entran fundiéndose.
                aparicion.animateTo(1f, tween(200, easing = LinearOutSlowInEasing))
            } else {
                // Mientras llega lo nuevo, lo leído se queda atenuado, nunca en blanco.
                // (Con las flechas ya se despidió hasta 0: no se le vuelve a subir.)
                fundirCabecera.value = anterior.libro?.number != ui.book
                if (aparicion.value > 0.35f) {
                    aparicion.animateTo(0.35f, tween(240, easing = FastOutLinearInEasing))
                }
            }
            return@LaunchedEffect
        }
        val esNuevo = anterior?.capitulo !== chapter
        var notas: Set<String>? = null
        if (esNuevo) {
            // Lo caro (las notas y el troceo en bloques), fuera del hilo principal y en
            // paralelo con la despedida: la composición lo encontrará hecho en la caché,
            // sin tirón en el fotograma del relevo.
            val preparado = async(Dispatchers.Default) {
                val vs = chapter.indice.conNotaDeEstudio
                // Tocar `medidas` fuerza su lazy aquí: su regex es grande y, si no,
                // se evaluaba bloque a bloque en el hilo de UI al entrar en pantalla.
                bloquesCacheados(chapter, vs, colors, Apariencia.letra).forEach { it.medidas }
                vs
            }
            if (anterior != null) {
                fundirCabecera.value = anterior.libro?.number != ui.currentBook?.number
                aparicion.animateTo(0f, tween(90, easing = FastOutLinearInEasing))
            } else {
                aparicion.snapTo(0f)
            }
            notas = preparado.await()
        }
        val atender = ui.scrollTick != scrollAtendido()
        if (atender) onScrollAtendido(ui.scrollTick)
        val volver = ui.restaurar.takeIf { atender }
        val target = ui.scrollTo.takeIf { atender }
        val index =
            if (target != null) {
                bloquesCacheados(chapter, chapter.indice.conNotaDeEstudio, colors, Apariencia.letra)
                    .indexOfFirst { b -> b.ranges.any { it.vs == target } }
            } else {
                -1
            }
        val relevo = esNuevo && anterior != null
        if (esNuevo) {
            // A oscuras el scroll se coloca de golpe donde toque (nadie lo ve) y el texto
            // aparece ya en su sitio con el fundido: nada de viajes al llegar.
            val sitio = when {
                volver != null -> volver
                index >= 0 -> index + 1 to -margenArriba.roundToInt()
                relevo || atender -> 0 to 0
                // De vuelta al lector sin salto pendiente: donde se dejó.
                else -> posicionInicial
            }
            if (volver != null || index >= 0) empuje.floatValue = 0f
            // El capítulo y su posición entran en el mismo fotograma. Por separado, la lista
            // aún no tenía los versículos nuevos y recortaba el salto: se quedaba arriba.
            withFrameNanos {
                vista = VistaLector(ui.currentBook, info, chapter, notas.orEmpty())
                listState.requestScrollToItem(sitio.first, sitio.second)
            }
            aparicion.animateTo(1f, tween(260, easing = LinearOutSlowInEasing))
            return@LaunchedEffect
        }
        when {
            // Un solo gesto suave hasta el destino; el tope deja el versículo bajo la barra.
            volver != null -> {
                empuje.floatValue = 0f
                listState.asentarEn(volver.first, -volver.second, tramoAsentar)
            }
            index >= 0 -> {
                empuje.floatValue = 0f
                listState.asentarEn(index + 1, margenArriba.roundToInt(), tramoAsentar)
            }
            atender -> listState.scrollToItem(0)
        }
    }
    // Dónde está la lectura, para volver a ella. Solo apunta números: no recompone nada.
    LaunchedEffect(listState, chapter) {
        if (chapter == null) return@LaunchedEffect
        snapshotFlow {
            // Antes de que haya texto la posición no significa nada: no pisa la guardada.
            if (vista == null) null
            else listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.collect { if (it != null) onPosicion(it.first, it.second) }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = MARGEN_LECTURA, end = MARGEN_LECTURA, bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "cabecera") {
            val mostrado = vista
            val libro = mostrado?.libro ?: ui.currentBook
            if (libro != null) {
                val tramoTexto = with(LocalDensity.current) { 100.dp.toPx() }
                PortadaLibro(
                    libro = libro,
                    info = if (mostrado != null) mostrado.info else info,
                    alto = ALTO_PORTADA_LECTURA,
                    margenTexto = 32.dp,
                    anchoTexto = ANCHO_LECTURA,
                    arriba = BARRA_LECTURA,
                    abajo = SOLAPE_LECTURA,
                    // El texto de la portada se queda atrás y se disuelve antes de chocar con la barra.
                    subida = {
                        if (listState.firstVisibleItemIndex > 0) tramoTexto
                        else minOf(listState.firstVisibleItemScrollOffset.toFloat(), tramoTexto)
                    },
                    // Al cambiar de libro, la imagen no parpadea: la anterior se queda y la
                    // nueva se funde encima (Coil); solo los textos acompañan al relevo.
                    alfaTexto = { if (fundirCabecera.value) aparicion.value else 1f },
                    // A todo el ancho, desde arriba del todo (bajo la barra) y con el texto
                    // montado sobre su final.
                    modifier = Modifier
                        .fillMaxWidth()
                        .sangrado(32.dp)
                        .solapar(SOLAPE_LECTURA),
                ) {
                    if (introId != null) {
                        TextButton(
                            onClick = { onVerse(introId) },
                            contentPadding = PaddingValues(horizontal = 0.dp),
                        ) { Text(T.introEsquema) }
                    }
                }
            } else {
                Spacer(Modifier.height(BARRA_LECTURA + 12.dp))
            }
        }
        if (capMostrado == null) {
            // Solo en la primera carga: después, lo anterior se queda en pantalla hasta el
            // relevo. Con un pequeño retardo: si el capítulo llega enseguida (de la caché)
            // no se ve ningún esqueleto. Si tarda, aparece fundiéndose.
            if (chapter == null) item(key = "esqueleto") {
                var visible by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { delay(220); visible = true }
                AnimatedVisibility(visible, enter = fadeIn(tween(200))) { TextoEsqueleto(Apariencia.letra) }
            }
            return@LazyColumn
        }
        items(blocks.size) { i ->
            Box(
                Modifier.graphicsLayer {
                    alpha = aparicion.value
                    translationX = empuje.floatValue * (1f - aparicion.value) * 22.dp.toPx()
                },
            ) {
                BlockText(blocks[i], anchoTexto, ui.selected, ui.marcados, ui.favoritos, Apariencia.letra, onVerseFijo)
            }
        }
        item(key = "pie") {
            Row(
                Modifier
                    .widthIn(max = ANCHO_LECTURA)
                    .fillMaxWidth()
                    .padding(top = 40.dp)
                    .graphicsLayer { alpha = aparicion.value },
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                FilledTonalButton(onClick = onPrevious) { Text(T.anterior) }
                FilledTonalButton(onClick = onNext) { Text(T.siguiente) }
            }
        }
    }
}

/** El texto del capítulo mientras llega: párrafos falsos del tamaño de la letra elegida. */

@Composable
private fun TextoEsqueleto(fontSize: Float) {
    val pulso = rememberPulso()
    val alto = (fontSize * 0.75f).dp
    val interlineado = (fontSize * 0.85f).dp
    Column(Modifier.widthIn(max = ANCHO_LECTURA).fillMaxWidth().padding(top = 8.dp)) {
        listOf(6, 4, 7).forEach { lineas ->
            ParrafoEsqueleto(lineas, pulso, alto = alto, interlineado = interlineado)
            Spacer(Modifier.height(fontSize.dp * 1.4f))
        }
    }
}

@Composable
private fun BlockText(
    block: Block,
    ancho: Dp,
    selected: String?,
    marcados: List<String>,
    favoritos: Set<String>,
    fontSize: Float,
    onVerse: (String?) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val onVerseState = rememberUpdatedState(onVerse)
    val cuerpo = block.text.text

    // Selección: un velo cálido muy suave dibujado bajo el texto (nunca un bloque chillón).
    val resaltar = remember(block, selected, marcados) {
        val activos = (marcados + listOfNotNull(selected)).toSet()
        block.ranges.filter { it.vs in activos }
    }
    val aparicionSel = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected != null && resaltar.any { it.vs == selected }) {
            aparicionSel.snapTo(0f)
            aparicionSel.animateTo(1f, tween(280, easing = LinearOutSlowInEasing))
        }
    }

    // Medidas antiguas: subrayadas; al tocarlas, una burbuja sobre la palabra con la conversión.
    val medidas = block.medidas
    var medida by remember(block) { mutableStateOf<Medidas.Medida?>(null) }
    var trazado by remember(block) { mutableStateOf<TextLayoutResult?>(null) }

    val shown = remember(block, favoritos) {
        buildAnnotatedString {
            append(block.text)
            block.ranges.forEach { r ->
                if (r.vs in favoritos) {
                    // El número del versículo, en terracota y negrita: la marca de favorito.
                    val texto = block.text.text
                    var fin = r.start
                    while (fin < r.end && fin < texto.length && texto[fin].isDigit()) fin++
                    if (fin > r.start) {
                        addStyle(SpanStyle(color = scheme.primary, fontWeight = FontWeight.Bold), r.start, fin)
                    }
                }
            }
            medidas.forEach { md ->
                addStyle(SpanStyle(textDecoration = TextDecoration.Underline), md.start, md.end)
            }
        }
    }

    // Como un libro: justificado con guiones en el idioma de la Biblia en uso (que puede
    // cambiar sin recrear la pantalla) y un partidor de líneas de párrafo.
    // Recordado: con cientos de bloques, nada de rehacer estilos en cada recomposición.
    val idioma = Api.etiquetaLocale(Api.BIBLIA_SIMBOLO)
    val style = remember(fontSize, block.kind, scheme, idioma) {
        val base = TextStyle(
            fontFamily = Literata,
            fontSize = fontSize.sp,
            lineHeight = (fontSize * 1.62f).sp,
            color = scheme.onSurface,
            textAlign = TextAlign.Justify,
            hyphens = Hyphens.Auto,
            lineBreak = LineBreak.Paragraph,
            localeList = LocaleList(idioma),
        )
        when (block.kind) {
            BlockKind.HEADING -> base.copy(
                fontStyle = FontStyle.Italic,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            // El verso mantiene su borde derecho natural.
            BlockKind.POETRY, BlockKind.POETRY_INDENT -> base.copy(textAlign = TextAlign.Start)
            else -> base
        }
    }
    val start = when (block.kind) {
        BlockKind.POETRY -> 12.dp
        BlockKind.POETRY_INDENT -> 40.dp
        else -> 0.dp
    }
    val top = when {
        block.gapBefore -> (fontSize * 0.7f).dp
        block.kind == BlockKind.PROSE -> 0.dp
        else -> 2.dp
    }
    Box(
        Modifier
            // Fijo aunque la pantalla se esté estrechando: mismo ancho, mismo trazado.
            .requiredWidth(ancho)
            .padding(start = start, top = top),
    ) {
        val tinte = remember(scheme) { scheme.primary.copy(alpha = 0.17f) }
        val densidad = LocalDensity.current
        // Franjas de altura uniforme ancladas a la línea base, como un subrayador de verdad:
        // ni cajas gigantes en la línea del número de capítulo ni muescas en los voladitos.
        val franjas = remember(resaltar, if (resaltar.isEmpty()) null else trazado, fontSize) {
            if (resaltar.isEmpty()) return@remember emptyList()
            val t = trazado ?: return@remember emptyList()
            with(densidad) {
                val arriba = (fontSize * 1.02f).sp.toPx()
                val abajo = (fontSize * 0.34f).sp.toPx()
                val margen = 3.dp.toPx()
                val texto = t.layoutInput.text.text
                fun esHueco(c: Char) = c == '\u00A0' || c == '\u202F' || c.isWhitespace()
                resaltar.map { r ->
                    val fin = minOf(r.end, texto.length)
                    val rects = mutableListOf<Rect>()
                    if (fin > r.start) {
                        val l0 = t.getLineForOffset(r.start)
                        val l1 = t.getLineForOffset(fin - 1)
                        for (linea in l0..l1) {
                            // Primer y último carácter visible del rango en esta línea: la franja
                            // abraza los glifos reales (voladitos incluidos), nunca los espacios.
                            var ini = maxOf(r.start, t.getLineStart(linea))
                            var cab = minOf(fin, t.getLineEnd(linea, visibleEnd = true))
                            while (ini < cab && esHueco(texto[ini])) ini++
                            while (cab > ini && esHueco(texto[cab - 1])) cab--
                            if (ini >= cab) continue
                            val est = estiradoDeLinea(t, texto, linea, block.kind == BlockKind.PROSE)
                            val comienzo = t.getLineStart(linea)
                            val izq = t.getBoundingBox(ini).left + espaciosEntre(texto, comienzo, ini) * est
                            val der = t.getBoundingBox(cab - 1).right + espaciosEntre(texto, comienzo, cab - 1) * est
                            if (der <= izq) continue
                            val base = t.getLineBaseline(linea)
                            rects += Rect(izq - margen, base - arriba, der + margen, base + abajo)
                        }
                    }
                    Triple(r.vs, rects.toList(), r.vs == selected)
                }
            }
        }
        // Al desmarcar, la franja no se esfuma de golpe: se desvanece en su sitio.
        var salientes by remember(block) { mutableStateOf(emptyList<Rect>()) }
        val fuga = remember(block) { Animatable(0f) }
        var previas by remember(block) { mutableStateOf(emptyList<Triple<String, List<Rect>, Boolean>>()) }
        LaunchedEffect(franjas) {
            val ahora = franjas.map { it.first }.toSet()
            val fuera = previas.filter { it.first !in ahora }.flatMap { it.second }
            previas = franjas
            if (fuera.isNotEmpty()) {
                salientes = fuera
                fuga.snapTo(1f)
                fuga.animateTo(0f, tween(240, easing = LinearOutSlowInEasing))
                salientes = emptyList()
            }
        }
        BasicText(
            text = shown,
            style = style,
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(block) {
                    detectTapGestures { pos ->
                        val t = trazado ?: return@detectTapGestures
                        val n = t.lineCount
                        fun altoDe(i: Int): Float = when {
                            n == 1 -> t.size.height.toFloat()
                            i + 1 < n -> t.getLineTop(i + 1) - t.getLineTop(i)
                            else -> t.getLineTop(n - 1) - t.getLineTop(n - 2)
                        }
                        // Solo getLineBaseline coincide con el texto tal y como se pinta: cuando
                        // el número grande de capítulo sobresale, Android baja el dibujo entero
                        // pero getLineTop y getOffsetForPosition no se enteran. La línea se
                        // decide por baselines y el resto se resuelve en el espacio métrico.
                        var linea = 0
                        var mejor = Float.MAX_VALUE
                        for (i in 0 until n) {
                            val centro = t.getLineBaseline(i) - 0.32f * altoDe(i)
                            val d = abs(centro - pos.y)
                            if (d < mejor) { mejor = d; linea = i }
                        }
                        // Offset dentro de la línea con las cajas de los glifos más la
                        // corrección del justificado: getOffsetForPosition ignora el estirado
                        // de los espacios y devuelve offsets corridos (tocar «arca» marcaba
                        // el versículo siguiente).
                        val a0 = t.getLineStart(linea)
                        val b0 = t.getLineEnd(linea, visibleEnd = true)
                        if (b0 <= a0) return@detectTapGestures
                        val est = estiradoDeLinea(t, cuerpo, linea, block.kind == BlockKind.PROSE)
                        var off = b0 - 1
                        var esp = 0
                        for (o in a0 until b0) {
                            if (cuerpo[o] == ' ') esp++
                            if (t.getBoundingBox(o).right + esp * est >= pos.x) { off = o; break }
                        }
                        val md = medidas.firstOrNull { off >= it.start && off < it.end }
                        if (md != null) medida = md
                        else block.ranges.firstOrNull { off >= it.start && off < it.end }
                            ?.let { onVerseState.value(it.vs) }
                    }
                }
                .drawBehind {
                    val radio = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    franjas.forEach { (_, rects, ultimo) ->
                        val a = if (ultimo) aparicionSel.value else 1f
                        if (a <= 0f) return@forEach
                        rects.forEach { r ->
                            drawRoundRect(tinte, topLeft = r.topLeft, size = r.size, cornerRadius = radio, alpha = a)
                        }
                    }
                    if (fuga.value > 0f) {
                        salientes.forEach { r ->
                            drawRoundRect(tinte, topLeft = r.topLeft, size = r.size, cornerRadius = radio, alpha = fuga.value)
                        }
                    }
                },
            onTextLayout = { trazado = it },
        )
        val m = medida
        val t = if (m != null) trazado else null
        if (m != null && t != null) {
            LaunchedEffect(m) {
                delay(6_000)
                medida = null
            }
            val letraPx = with(LocalDensity.current) { fontSize.sp.toPx() }
            // La caja de la palabra, como se pinta de verdad: horizontal con la corrección del
            // justificado y vertical anclada a la línea base (getPathForRange no cuenta ninguna).
            val palabra = remember(m, t) {
                val linea = t.getLineForOffset(m.start)
                val est = estiradoDeLinea(t, cuerpo, linea, block.kind == BlockKind.PROSE)
                val comienzo = t.getLineStart(linea)
                var ultimo = minOf(m.end, cuerpo.length) - 1
                val cierre = t.getLineEnd(linea, visibleEnd = true) - 1
                if (ultimo > cierre) ultimo = cierre
                val izq = t.getBoundingBox(m.start).left + espaciosEntre(cuerpo, comienzo, m.start) * est
                val der = t.getBoundingBox(ultimo).right + espaciosEntre(cuerpo, comienzo, ultimo) * est
                val base = t.getLineBaseline(linea)
                Rect(izq, base - letraPx * 1.05f, der, base + letraPx * 0.35f)
            }
            val margen = with(LocalDensity.current) { 6.dp.roundToPx() }
            Popup(
                popupPositionProvider = remember(palabra, margen) { SobreLaPalabra(palabra, margen) },
                onDismissRequest = { medida = null },
                properties = PopupProperties(focusable = false),
            ) {
                Surface(
                    onClick = { medida = null },
                    shape = RoundedCornerShape(50),
                    color = scheme.surface,
                    contentColor = scheme.onSurface,
                    border = BorderStroke(1.dp, scheme.outlineVariant),
                    shadowElevation = 4.dp,
                ) {
                    Text(
                        text = m.etiqueta,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    )
                }
            }
        }
    }
}

/** Coloca la burbuja centrada sobre la palabra tocada; si no hay sitio, debajo. */
/**
 * Píxeles que el justificado añade a cada espacio de una línea pintada (0 si no se justifica).
 * Android pinta las líneas justificadas estirando los espacios, pero todas las APIs de medición
 * (getBoundingBox, getOffsetForPosition, getPathForRange…) devuelven posiciones sin justificar.
 */
private fun estiradoDeLinea(t: TextLayoutResult, texto: String, linea: Int, justificado: Boolean): Float {
    if (!justificado || linea >= t.lineCount - 1) return 0f
    val a = t.getLineStart(linea)
    val b = t.getLineEnd(linea, visibleEnd = true)
    if (b <= a) return 0f
    var esp = 0
    for (k in a until b) if (texto[k] == ' ') esp++
    if (esp == 0) return 0f
    val extra = t.size.width - t.getBoundingBox(b - 1).right
    return if (extra > 1f) extra / esp else 0f
}

private fun espaciosEntre(texto: String, desde: Int, hasta: Int): Int {
    var n = 0
    for (k in desde until hasta) if (texto[k] == ' ') n++
    return n
}

private class SobreLaPalabra(
    private val palabra: androidx.compose.ui.geometry.Rect,
    private val margen: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x = (anchorBounds.left + palabra.left.roundToInt() +
            (palabra.width.roundToInt() - popupContentSize.width) / 2)
            .coerceIn(8, (windowSize.width - popupContentSize.width - 8).coerceAtLeast(8))
        val arriba = anchorBounds.top + palabra.top.roundToInt() - popupContentSize.height - margen
        val y = if (arriba < 8) anchorBounds.top + palabra.bottom.roundToInt() + margen else arriba
        return IntOffset(x, y)
    }
}

@Composable
private fun ErrorBox(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.padding(32.dp).widthIn(max = 480.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = T.noCarga,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
        )
        Button(onClick = onRetry) { Text(T.reintentar) }
    }
}

/**
 * El botón del capítulo: despliega los capítulos en una columna con scroll, ya colocada
 * en el actual, y tan larga como capítulos haya hasta un tope. En libros de un solo
 * capítulo no hay nada que elegir y no despliega.
 */
@Composable
private fun ChipCapitulo(capitulo: Int, total: Int, onIr: (Int) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        NavChip(
            text = T.capituloN(capitulo),
            description = T.verCapitulos,
            onClick = { if (total > 1) abierto = true },
        )
        EnPapel {
            DropdownMenu(
                expanded = abierto,
                onDismissRequest = { abierto = false },
                shape = RoundedCornerShape(16.dp),
            ) {
                val scheme = MaterialTheme.colorScheme
                val lista = rememberLazyListState((capitulo - 2).coerceAtLeast(0))
                // El menú necesita un alto dado: el de sus filas de 44 dp y las líneas entre ellas.
                val alto = (44.dp * total + 0.75.dp * (total - 1)).coerceAtMost(312.dp)
                LazyColumn(state = lista, modifier = Modifier.width(76.dp).height(alto)) {
                    items(total) { indice ->
                        val n = indice + 1
                        val actual = n == capitulo
                        if (indice > 0) {
                            HorizontalDivider(
                                thickness = 0.75.dp,
                                color = scheme.outlineVariant.copy(alpha = 0.5f),
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    abierto = false
                                    if (n != capitulo) onIr(n)
                                }
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (actual) scheme.primary else Color.Transparent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = n.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = Literata,
                                    fontWeight = if (actual) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (actual) scheme.onPrimary else scheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * El botón de los libros: despliega sus nombres en una columna con scroll, ya colocada
 * en el libro que se lee, que va resaltado. Tocar otro lo abre por su primer capítulo.
 */
@Composable
private fun ChipLibro(actual: Int, libros: List<NumberedBook>, onIr: (Int) -> Unit, modifier: Modifier = Modifier) {
    var abierto by remember { mutableStateOf(false) }
    Box(modifier) {
        NavChip(
            text = libros.firstOrNull { it.number == actual }?.book?.standardName ?: T.libros,
            description = T.verLibros,
            onClick = { if (libros.isNotEmpty()) abierto = true },
        )
        EnPapel {
            DropdownMenu(
                expanded = abierto,
                onDismissRequest = { abierto = false },
                shape = RoundedCornerShape(16.dp),
            ) {
                val scheme = MaterialTheme.colorScheme
                val indice = libros.indexOfFirst { it.number == actual }
                val lista = rememberLazyListState((indice - 1).coerceAtLeast(0))
                LazyColumn(state = lista, modifier = Modifier.width(248.dp).height(400.dp)) {
                    items(libros.size) { i ->
                        val libro = libros[i]
                        val es = libro.number == actual
                        Column {
                            Text(
                                text = libro.book.standardName,
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = Literata,
                                fontWeight = if (es) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (es) scheme.onPrimary else scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (es) scheme.primary else Color.Transparent)
                                    .clickable {
                                        abierto = false
                                        if (!es) onIr(libro.number)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                            )
                            if (i < libros.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.75.dp,
                                    color = scheme.outlineVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Botón de la barra de lectura que abre el selector de libros o de capítulos. */
@Composable
private fun NavChip(text: String, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            Modifier.padding(start = 14.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = Literata,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(
                painterResource(Res.drawable.ic_desplegar),
                contentDescription = description,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ───────────────────────── Libros y capítulos ─────────────────────────

/**
 * Selector a pantalla completa. Primero todos los libros, con su nombre entero; al elegir uno,
 * sus capítulos, con «Todos los libros» siempre a la vista para volver atrás.
 */
@Composable
private fun Picker(
    ui: BibleUi,
    pickedBook: Int?,
    onPickedBook: (Int?) -> Unit,
    info: Map<Int, BookInfo>,
    infoFallida: Set<Int>,
    onPick: (book: Int, chapter: Int, verse: Int?) -> Unit,
    onCita: (book: Int, chapter: Int, verse: Int) -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    onCambiarBiblia: (String?) -> Unit,
    cerrable: Boolean,
    modifier: Modifier = Modifier,
) {
    val picked = ui.books.firstOrNull { it.number == pickedBook }
    val encogida = remember(pickedBook) { mutableFloatStateOf(0f) }

    Box(modifier.background(MaterialTheme.colorScheme.background)) {
        val cabecera: @Composable () -> Unit = { BarraAzul { Row(
            Modifier
                .fillMaxWidth()
                .height(CABECERA)
                .padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (picked != null) {
                Box(Modifier.weight(1f)) { TextButton(onClick = { onPickedBook(null) }) {
                    Icon(
                        painterResource(Res.drawable.ic_atras),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    // Con la portada encogida, el nombre del libro ocupa el sitio del rótulo.
                    Box(contentAlignment = Alignment.CenterStart) {
                        Text(
                            T.todosLibros,
                            modifier = Modifier.graphicsLayer { alpha = (1f - encogida.floatValue * 2f).coerceIn(0f, 1f) },
                        )
                        Text(
                            picked.book.standardName,
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = Literata,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.graphicsLayer { alpha = (encogida.floatValue * 2f - 1f).coerceIn(0f, 1f) },
                        )
                    }
                } }
            } else {
                Text(
                    text = T.librosBiblia,
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = Literata,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 12.dp).weight(1f),
                )
            }
            if (picked == null) SelectorBiblia(onCambiarBiblia)
            if (picked != null) {
                // Dentro de un libro, la X vuelve a la selección de libros.
                IconButton(onClick = { onPickedBook(null) }) {
                    Icon(painterResource(Res.drawable.ic_cerrar), contentDescription = T.cerrar)
                }
            } else if (cerrable) {
                IconButton(onClick = onClose) {
                    Icon(painterResource(Res.drawable.ic_cerrar), contentDescription = T.cerrar)
                }
            }
        } } }

        when {
            ui.books.isEmpty() && ui.booksError != null ->
                Box(Modifier.fillMaxSize().padding(top = CABECERA), contentAlignment = Alignment.Center) {
                    ErrorBox(ui.booksError, onRetry)
                }

            ui.books.isEmpty() -> LibrosEsqueleto()

            else -> AnimatedContent(
                targetState = picked,
                transitionSpec = {
                    val alLibro = targetState != null
                    (fadeIn(tween(200)) + slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { if (alLibro) it / 24 else -it / 24 }) togetherWith
                        fadeOut(tween(90))
                },
                label = "libros-capitulos",
            ) { libro ->
                if (libro == null) {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                    val apaisado = maxWidth > maxHeight
                    // Al cambiar de Biblia la lista nueva entra con un fundido suave.
                    Crossfade(ui.books, animationSpec = tween(350), label = "cambio-biblia") { libros ->
                    if (apaisado) {
                        LibrosDeUnVistazo(libros, onPick, onPickedBook)
                    } else {
                    val rejilla = rememberLazyGridState()
                    val listos = porTramos(libros, libros.size, primeras = 28, cada = 8) { rejilla.firstVisibleItemIndex > 0 }
                    LazyVerticalGrid(
                        state = rejilla,
                        columns = GridCells.Adaptive(128.dp),
                        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = CABECERA, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val tile: @Composable (NumberedBook) -> Unit = { b ->
                            Tile(
                                // El espacio duro evita que «1 Samuel» se parta entre el 1 y el nombre.
                                label = b.book.standardName.replaceFirst(NUMERO_INICIAL, "$1\u00A0")
                                    .ifBlank { b.number.toString() },
                                onClick = {
                                    if (b.book.chapters <= 1) onPick(b.number, 1, null) else onPickedBook(b.number)
                                },
                                color = colorDeLibro(b.number),
                            )
                        }
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column {
                                SectionLabel(T.hebreas)
                                LeyendaGrupos(GRUPOS_HEBREAS, Modifier.padding(bottom = 6.dp))
                            }
                        }
                        items(libros.take(listos).filter { it.number <= 39 }, key = { it.number }) { tile(it) }
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column {
                                SectionLabel(T.griegas)
                                LeyendaGrupos(GRUPOS_GRIEGAS, Modifier.padding(bottom = 6.dp))
                            }
                        }
                        items(libros.take(listos).filter { it.number >= 40 }, key = { it.number }) { tile(it) }
                    }
                    }
                    }
                    }
                }

                else CapitulosDelLibro(
                    ui = ui,
                    libro = libro,
                    info = info[libro.number],
                    infoFallida = libro.number in infoFallida,
                    encogida = encogida,
                    onPick = onPick,
                    onCita = onCita,
                )
            }
        }
        // Encima de todo, para que la portada pueda subir por detrás.
        cabecera()
    }
}

/** La lista de libros mientras llega: la misma rejilla, con bloques en lugar de nombres. */
@Composable
private fun LibrosEsqueleto() {
    val pulso = rememberPulso()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(128.dp),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = CABECERA, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        userScrollEnabled = false,
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Esqueleto(Modifier.padding(top = 18.dp, bottom = 10.dp).width(220.dp).height(12.dp), pulso)
        }
        items(39) { Esqueleto(Modifier.fillMaxWidth().height(44.dp), pulso, radio = 10.dp) }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Esqueleto(Modifier.padding(top = 18.dp, bottom = 10.dp).width(240.dp).height(12.dp), pulso)
        }
        items(27) { Esqueleto(Modifier.fillMaxWidth().height(44.dp), pulso, radio = 10.dp) }
    }
}

/** Ensancha el elemento [margen] por cada lado, para que ignore el margen de la lista que lo contiene. */
private fun Modifier.sangrado(margen: Dp) = layout { medible, limites ->
    val extra = margen.roundToPx() * 2
    val ancho = limites.maxWidth + extra
    val colocable = medible.measure(limites.copy(minWidth = ancho, maxWidth = ancho))
    layout(limites.maxWidth, colocable.height) { colocable.place(-extra / 2, 0) }
}

/**
 * Portada de un libro: la ilustración panorámica a todo el ancho, fundida con el papel, y
 * encima el grupo, el nombre y la descripción. Sin animaciones: mientras llega la imagen se
 * ve un esqueleto. [arriba] es lo que tapa la cabecera (la imagen sigue por detrás, el texto
 * no) y [abajo] lo que tapa el contenido que se monta sobre su final.
 *
 * En la pantalla de capítulos la portada se encoge al bajar: [encogido] (en píxeles, hasta
 * [rango]) solo se lee al dibujar, así que encogerse no recompone ni vuelve a medir nada.
 */
@Composable
private fun PortadaLibro(
    libro: NumberedBook,
    info: BookInfo?,
    alto: Dp,
    margenTexto: Dp,
    modifier: Modifier = Modifier,
    anchoTexto: Dp = Dp.Infinity,
    capitulos: Boolean = false,
    arriba: Dp = 0.dp,
    abajo: Dp = 0.dp,
    encogido: () -> Float = { 0f },
    rango: Float = 0f,
    /** Píxeles que la portada lleva subidos en el lector: su texto se queda en parallax y se disuelve. */
    subida: () -> Float = { 0f },
    /** Alfa de los textos de la portada: el relevo del lector los funde sin tocar la imagen. */
    alfaTexto: () -> Float = { 1f },
    extra: @Composable ColumnScope.() -> Unit = {},
) {
    val book = libro.book
    val scheme = MaterialTheme.colorScheme
    val fondo = scheme.background
    val linea = scheme.outlineVariant
    // Un halo del color del papel alrededor de las letras: se leen sobre cualquier imagen.
    val halo = Shadow(color = fondo, offset = Offset.Zero, blurRadius = 22f)
    val colapso = { if (rango > 0f) (encogido() / rango).coerceIn(0f, 1f) else 0f }
    // Los textos se desvanecen enseguida al encogerse: el nombre pasa a la cabecera.
    val secundario = { (1f - colapso() * 1.8f).coerceIn(0f, 1f) }

    val ancha = book.imagenAncha()
    // Si la panorámica fallara, se usa la cuadrada que da la API.
    var fallo by remember(ancha) { mutableStateOf(false) }
    val imagen = if (ancha != null && !fallo) ancha else book.imagen("xl")
    var lista by remember(imagen) { mutableStateOf(imagen == null) }
    var cargada by remember(imagen) { mutableStateOf(false) }
    // La última portada que llegó bien: al cambiar de libro se queda de placeholder y la
    // nueva se funde encima, sin que asome el esqueleto entre una y otra.
    var previa by remember { mutableStateOf<String?>(null) }
    // El pulso del esqueleto sigue debajo mientras la imagen se funde, y se va después.
    LaunchedEffect(cargada) {
        if (cargada) {
            delay(300)
            lista = true
        }
    }

    // Box a secas: con BoxWithConstraints, cada fotograma de la animación del panel
    // recomponía la portada entera (imagen y textos). Lo que dependía del ancho se
    // calcula ahora al dibujar, a partir de size.width.
    val zona = alto - arriba - abajo
    val centroTexto = arriba + zona / 2
    Box(modifier.height(alto).clipToBounds()) {
        if (!lista && previa == null) {
            val pulso = rememberPulso()
            Esqueleto(Modifier.matchParentSize(), pulso, radio = 0.dp)
        }
        if (imagen != null) {
            AsyncImage(
                model = ImageRequest.Builder(LocalPlatformContext.current).data(imagen)
                    .placeholderMemoryCacheKey(previa)
                    .build(),
                contentDescription = book.images.firstOrNull()?.caption,
                contentScale = ContentScale.Crop,
                onSuccess = {
                    cargada = true
                    previa = imagen
                },
                onError = { if (imagen == ancha) fallo = true else lista = true },
                // Empieza donde acaba la barra: debajo de ella se perdían las caras.
                modifier = Modifier.matchParentSize().padding(top = arriba),
            )
        }
        // Papel por la izquierda, donde va el texto; fundidos arriba y abajo; y un velo suave en
        // óvalo solo detrás del texto. Todo se pinta en una sola pasada; lo fijo (la medida
        // de la columna y el degradado del papel) se cachea por tamaño con drawWithCache.
        Box(
            Modifier.matchParentSize().drawWithCache {
                val columna = minOf(size.width - margenTexto.toPx() * 2, anchoTexto.toPx())
                val inicioTexto = (size.width - columna) / 2
                val e = ((inicioTexto + columna * 0.5f) / size.width).coerceIn(0f, 1f)
                val claro = (e + 0.16f).coerceAtMost(1f)
                val centroX = inicioTexto + columna * 0.3f
                val radioX = columna * 0.42f
                val papel = Brush.horizontalGradient(
                    0f to fondo.copy(alpha = 0.8f),
                    e to fondo.copy(alpha = 0.45f),
                    claro to Color.Transparent,
                    1f to Color.Transparent,
                )
                // Los otros tres degradados no cambian de forma durante el gesto: se crean
                // una vez aquí y al dibujar solo se traslada o escala el lienzo. Crearlos
                // dentro de onDrawBehind asignaba shaders nuevos en cada fotograma del
                // arrastre de la portada.
                val altoArriba = arriba.toPx() + 44.dp.toPx()
                val fundidoArriba = Brush.verticalGradient(
                    0f to fondo.copy(alpha = if (arriba > 0.dp) 0.94f else 1f),
                    0.55f to fondo.copy(alpha = 0.6f),
                    1f to Color.Transparent,
                    startY = 0f,
                    endY = altoArriba,
                )
                val largoMax = abajo.toPx() + 56.dp.toPx()
                val fundidoAbajo = Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.5f to fondo.copy(alpha = 0.55f),
                    1f to fondo,
                    startY = size.height - largoMax,
                    endY = size.height,
                )
                // Óvalo unitario: el lienzo lo lleva a su tamaño y posición al dibujar.
                val velo = Brush.radialGradient(
                    0f to fondo.copy(alpha = 0.62f),
                    0.6f to fondo.copy(alpha = 0.35f),
                    1f to fondo.copy(alpha = 0f),
                    center = Offset.Zero,
                    radius = 1f,
                )
                onDrawBehind {
                val enc = encogido()
                val c = colapso()
                drawRect(papel)
                // Arriba: bajo la cabecera, que sigue en su sitio aunque la portada suba.
                // La barra azul la corta limpia: solo sin barra se funde también por arriba.
                if (arriba == 0.dp) translate(top = enc) {
                    drawRect(fundidoArriba, size = Size(size.width, altoArriba))
                }
                // Abajo: el final se funde con el papel; encogida, el fundido es más corto.
                val largo = largoMax * (1f - c) + 20.dp.toPx() * c
                scale(scaleX = 1f, scaleY = largo / largoMax, pivot = Offset(0f, size.height)) {
                    drawRect(
                        fundidoAbajo,
                        topLeft = Offset(0f, size.height - largoMax),
                        size = Size(size.width, largoMax),
                    )
                }
                if (zona > 0.dp) {
                    val centro = Offset(centroX, centroTexto.toPx())
                    val ry = zona.toPx() * 0.62f * (1f - 0.45f * c)
                    translate(centro.x, centro.y) {
                        scale(scaleX = radioX, scaleY = ry, pivot = Offset.Zero) {
                            drawCircle(brush = velo, radius = 1f, center = Offset.Zero)
                        }
                    }
                }
                }
            }
        )
        Box(
            Modifier.matchParentSize().padding(start = margenTexto, end = margenTexto, top = arriba, bottom = abajo),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .widthIn(max = anchoTexto)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val sube = subida()
                        if (sube > 0f) {
                            // Parallax: el bloque sube a media velocidad, se encoge un pelín
                            // y se disuelve con curva antes de llegar a la barra.
                            val p = (sube / 100.dp.toPx()).coerceIn(0f, 1f)
                            translationY = sube * 0.6f
                            val resto = 1f - p
                            alpha = resto * resto
                            val e = 1f - 0.05f * p
                            scaleX = e
                            scaleY = e
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                        alpha *= alfaTexto() * secundario()
                    },
            ) {
                Column(Modifier.fillMaxWidth(0.62f)) {
                    // El grupo al que pertenece, en versalitas: «LOS EVANGELIOS».
                    info?.group?.let { grupo ->
                        Text(
                            text = grupo.uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(shadow = halo),
                            color = scheme.primary,
                            letterSpacing = 2.sp,
                            modifier = Modifier.padding(bottom = 2.dp),
                        )
                    }
                    Text(
                        text = book.standardName,
                        style = (if (capitulos) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall)
                            .copy(shadow = halo),
                        fontFamily = Literata,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (capitulos && book.bookDisplayTitle.isNotBlank() && book.bookDisplayTitle != book.standardName) {
                        Text(
                            text = book.bookDisplayTitle,
                            style = MaterialTheme.typography.bodyLarge.copy(shadow = halo),
                            fontFamily = Literata,
                            fontStyle = FontStyle.Italic,
                            color = scheme.onSurface.copy(alpha = 0.9f),
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    if (!capitulos) {
                        // Quién y cuándo, acotado en una cápsula para no cargar la portada.
                        val quien = listOfNotNull(
                            info?.writer?.let { T.escritoPor(it) },
                            info?.completed?.let(::sinCortes),
                        ).joinToString(" · ")
                        if (quien.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = fondo.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, linea),
                                modifier = Modifier.padding(top = 8.dp),
                            ) {
                                Text(
                                    text = quien,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                    extra()
                }
            }
        }
    }
}

/**
 * Un libro elegido: su portada y, debajo, los capítulos a la izquierda y lo que se sabe del
 * libro a la derecha (ficha, de qué trata y datos interesantes). En pantallas estrechas todo
 * va en una columna, con la ficha antes de los capítulos.
 */
@Composable
private fun CapitulosDelLibro(
    ui: BibleUi,
    libro: NumberedBook,
    info: BookInfo?,
    infoFallida: Boolean,
    /** Cuánto se ha encogido la portada, de 0 a 1: la cabecera enseña entonces el nombre. */
    encogida: MutableFloatState,
    onPick: (book: Int, chapter: Int, verse: Int?) -> Unit,
    onCita: (book: Int, chapter: Int, verse: Int) -> Unit,
) {
    val elegir: (Int) -> Unit = { n -> onPick(libro.number, n, null) }
    val alCitar: (Int, Int) -> Unit = { capitulo, versiculo ->
        if (capitulo in 1..libro.book.chapters) onCita(libro.number, capitulo, versiculo)
    }

    // La portada se encoge al desplazar hacia abajo antes de que se mueva el contenido, y vuelve
    // a crecer cuando el contenido ya ha llegado arriba. Así el nombre queda siempre a la vista.
    // Encogerse solo mueve capas (sube la portada y el contenido): no recompone ni vuelve a medir.
    val densidad = LocalDensity.current
    val rango = with(densidad) { (ALTO_PORTADA - CABECERA).toPx() }
    val altoPortada = with(densidad) { ALTO_PORTADA.toPx() }
    val solape = with(densidad) { SOLAPE.toPx() }
    val arribaEncogida = with(densidad) { CABECERA.roundToPx() }
    val encogido = remember(libro.number) { mutableFloatStateOf(0f) }
    LaunchedEffect(encogido, rango) { snapshotFlow { encogido.floatValue / rango }.collect { encogida.floatValue = it } }
    val conexion = remember(rango, encogido) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y >= 0f) return Offset.Zero
                val antes = encogido.floatValue
                val nuevo = (antes - available.y).coerceAtMost(rango)
                encogido.floatValue = nuevo
                return Offset(0f, -(nuevo - antes))
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y <= 0f) return Offset.Zero
                val antes = encogido.floatValue
                val nuevo = (antes - available.y).coerceAtLeast(0f)
                encogido.floatValue = nuevo
                return Offset(0f, antes - nuevo)
            }

            // Si la portada queda a medias al soltar, se asienta sola hacia el borde más cercano.
            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val actual = encogido.floatValue
                if (actual > 0f && actual < rango) {
                    val objetivo = if (actual > rango / 2f) rango else 0f
                    animate(actual, objetivo, animationSpec = tween(180, easing = FastOutSlowInEasing)) { valor, _ ->
                        encogido.floatValue = valor
                    }
                }
                return Velocity.Zero
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        // En pantalla ancha la portada y los capítulos quedan fijos: solo la columna
        // de información se desplaza, sin encoger la portada.
        val anclado = maxWidth >= 840.dp
        Box(Modifier.fillMaxSize().then(if (anclado) Modifier else Modifier.nestedScroll(conexion))) {
            PortadaLibro(
                libro = libro,
                info = info,
                alto = ALTO_PORTADA,
                margenTexto = 24.dp,
                modifier = Modifier.fillMaxWidth().graphicsLayer { translationY = -encogido.floatValue },
                capitulos = true,
                arriba = CABECERA,
                abajo = SOLAPE,
                encogido = { encogido.floatValue },
                rango = rango,
            )
            BoxWithConstraints(
                Modifier.fillMaxSize().layout { medible, limites ->
                    // Mide siempre lo mismo y solo se recoloca. Anclado, la portada nunca se encoge,
                    // así que el contenido ocupa justo lo que queda bajo ella; si no, lo que queda
                    // bajo la barra ya encogida.
                    val alto = if (anclado) {
                        (limites.maxHeight - (altoPortada - solape).roundToInt()).coerceAtLeast(0)
                    } else {
                        (limites.maxHeight - arribaEncogida).coerceAtLeast(0)
                    }
                    val colocable = medible.measure(limites.copy(minHeight = alto, maxHeight = alto))
                    layout(limites.maxWidth, limites.maxHeight) {
                        val enc = encogido.floatValue
                        val c = if (rango > 0f) enc / rango else 0f
                        colocable.place(0, (altoPortada - solape * (1f - c) - enc).roundToInt())
                    }
                }
            ) {
                val margen = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 32.dp)
                if (maxWidth >= 840.dp) {
                    // Cada columna se desplaza por su cuenta: los capítulos se quedan a mano mientras
                    // se lee la información.
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                        Column(
                            Modifier
                                .weight(0.44f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(start = 24.dp, top = 8.dp, bottom = 32.dp),
                        ) {
                            if (libro.book.chapters == 1) {
                                // Un solo capítulo: sin rejilla, un botón que abre la lectura.
                                Button(onClick = { elegir(1) }) { Text(T.leerLibro) }
                            } else {
                                SeccionTitulo(T.nCapitulos(libro.book.chapters))
                                RejillaCapitulos(libro.book.chapters, elegir)
                            }
                        }
                        // El borde superior de la lista queda a la altura de «N CAPÍTULOS». Al
                        // llegar ahí el contenido se desvanece (fundido de alfa de verdad, nada de
                        // velos negros) y el título de la sección activa flota encima, nítido.
                        Box(Modifier.weight(0.56f).fillMaxHeight().padding(top = 12.dp)) {
                            val estadoInfo = rememberLazyListState()
                            val titulos = listOfNotNull(
                                info?.groupSummary?.let { T.sobre(libro.book.standardName) },
                                T.datosInteresantes.takeIf { info?.facts?.isNotEmpty() == true },
                            )
                            val fundido = with(LocalDensity.current) { 52.dp.toPx() }
                            val activo by remember(estadoInfo, titulos) {
                                derivedStateOf {
                                    val visibles = estadoInfo.layoutInfo.visibleItemsInfo
                                        .filter { (it.key as? String)?.startsWith("titulo:") == true }
                                    // El flotante espera a que el fundido haya borrado el
                                    // título de la lista: si salta antes, se ven los dos.
                                    val pegado = visibles.lastOrNull { it.offset <= fundido * 0.1f }
                                    when {
                                        pegado != null -> (pegado.key as String).removePrefix("titulo:")
                                        visibles.isNotEmpty() -> {
                                            val primero = (visibles.first().key as String).removePrefix("titulo:")
                                            titulos.getOrNull(titulos.indexOf(primero) - 1)
                                        }
                                        estadoInfo.firstVisibleItemIndex > 0 -> titulos.lastOrNull()
                                        else -> null
                                    }
                                }
                            }
                            LazyColumn(
                                Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                    .drawWithCache {
                                        // Retenida al principio (la franja del título queda
                                        // limpia, sin renglones fantasma) y continua después,
                                        // sin codos que el ojo perciba como una línea. Creada
                                        // una vez: al scrollear solo se traslada el lienzo (un
                                        // shader nuevo por fotograma asignaba memoria).
                                        val velo = Brush.verticalGradient(
                                            0f to Color.Transparent,
                                            0.35f to Color.Black.copy(alpha = 0.02f),
                                            0.5f to Color.Black.copy(alpha = 0.12f),
                                            0.65f to Color.Black.copy(alpha = 0.35f),
                                            0.8f to Color.Black.copy(alpha = 0.65f),
                                            0.9f to Color.Black.copy(alpha = 0.86f),
                                            1f to Color.Black,
                                            startY = 0f,
                                            endY = fundido,
                                        )
                                        onDrawWithContent {
                                            drawContent()
                                            // Con la lista arriba del todo no hay velo, y así el
                                            // rótulo FICHA se ve entero; al scrollear, el fundido
                                            // entra deslizándose desde arriba hasta su sitio.
                                            val avance =
                                                if (estadoInfo.firstVisibleItemIndex > 0) 1f
                                                else (estadoInfo.firstVisibleItemScrollOffset / (fundido * 0.6f))
                                                    .coerceIn(0f, 1f)
                                            if (avance > 0f) {
                                                val desplaza = fundido * (1f - avance)
                                                translate(top = -desplaza) {
                                                    drawRect(
                                                        brush = velo,
                                                        topLeft = Offset(0f, desplaza),
                                                        size = size,
                                                        blendMode = BlendMode.DstIn,
                                                    )
                                                }
                                            }
                                        }
                                    },
                                state = estadoInfo,
                                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 32.dp),
                            ) {
                                informacionDelLibro(libro, info, infoFallida, alCitar, pegajosos = false)
                            }
                            Crossfade(activo, label = "tituloFlotante") { titulo ->
                                if (titulo != null) TituloFlotante(titulo, Modifier.padding(start = 24.dp))
                            }
                        }
                    }
                } else {
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = margen) {
                        informacionDelLibro(libro, info, infoFallida, alCitar, soloFicha = true)
                        item {
                            Column {
                                if (libro.book.chapters == 1) {
                                    Button(onClick = { elegir(1) }) { Text(T.leerLibro) }
                                } else {
                                    SeccionTitulo(T.nCapitulos(libro.book.chapters))
                                    RejillaCapitulos(libro.book.chapters, elegir)
                                }
                                Spacer(Modifier.height(36.dp))
                            }
                        }
                        informacionDelLibro(libro, info, infoFallida, alCitar, sinFicha = true)
                    }
                }
            }
        }
    }
}

/** Alto de la cabecera del selector («Todos los libros», cerrar), que va sobre la portada. */
private val CABECERA = ALTO_DE_BARRA
private val ALTO_PORTADA = CABECERA + 226.dp
/** Cuánto del final de la portada queda bajo el contenido, fundiéndose. */
private val SOLAPE = 44.dp

/** Lo que ocupa la información del libro mientras llega: la ficha y unos párrafos. */
@Composable
private fun InformacionEsqueleto(soloFicha: Boolean, sinFicha: Boolean) {
    val pulso = rememberPulso()
    Column {
        if (!sinFicha) {
            SeccionTitulo(T.ficha)
            repeat(4) { i ->
                Row(Modifier.fillMaxWidth().padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Esqueleto(Modifier.width(110.dp).height(10.dp), pulso)
                    Spacer(Modifier.width(40.dp))
                    Esqueleto(Modifier.width(if (i % 2 == 0) 150.dp else 190.dp).height(14.dp), pulso)
                }
            }
            Spacer(Modifier.height(30.dp))
        }
        if (!soloFicha) {
            Esqueleto(Modifier.width(140.dp).height(10.dp), pulso)
            Spacer(Modifier.height(22.dp))
            ParrafoEsqueleto(2, pulso, alto = 20.dp, interlineado = 14.dp)
            Spacer(Modifier.height(36.dp))
            Esqueleto(Modifier.width(170.dp).height(10.dp), pulso)
            Spacer(Modifier.height(22.dp))
            ParrafoEsqueleto(6, pulso, alto = 14.dp, interlineado = 14.dp)
        }
    }
}

/** Título de sección: solo versalitas espaciadas; el aire alrededor hace de separador. */
@Composable
private fun SeccionTitulo(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 1.8.sp,
        modifier = modifier.padding(bottom = 16.dp),
    )
}

/** Botón circular pequeño, de la misma familia que los NavChip. */
@Composable
private fun BotonRedondo(icono: DrawableResource, descripcion: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.size(36.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painterResource(icono),
                contentDescription = descripcion,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Engranaje con los ajustes de lectura: el tamaño de la letra y el tema. */
@Composable
private fun AjustesDeLectura() {
    var abierto by remember { mutableStateOf(false) }
    Box {
        BotonRedondo(Res.drawable.ic_ajustes, T.ajustesLectura) { abierto = true }
        EnPapel {
            DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
                RotuloDeAjuste(T.tamanoLetra)
                SelectorDeLetra(Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                RotuloDeAjuste(T.tema)
                Tema.entries.forEach { tema ->
                    DropdownMenuItem(
                        text = { Text(T.tema(tema)) },
                        trailingIcon = if (tema == Apariencia.tema) {
                            { Icon(painterResource(Res.drawable.ic_hecho), contentDescription = null, modifier = Modifier.size(18.dp)) }
                        } else null,
                        onClick = { Apariencia.elegirTema(tema) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RotuloDeAjuste(texto: String) {
    Text(
        text = texto.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp),
    )
}

/** Números de capítulo en rejilla, tantas columnas como quepan. Sin resaltar ninguno:
 *  marcar el último visitado confunde (parece una selección pendiente). */
@Composable
private fun RejillaCapitulos(total: Int, onElegir: (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val hueco = 6.dp
        val columnas = ((maxWidth + hueco) / (60.dp + hueco)).toInt().coerceAtLeast(1)
        Column(verticalArrangement = Arrangement.spacedBy(hueco)) {
            val filas = remember(total, columnas) { (1..total).chunked(columnas) }
            repeat(porTramos(filas, filas.size, primeras = 5, cada = 2)) {
                val fila = filas[it]
                Row(horizontalArrangement = Arrangement.spacedBy(hueco)) {
                    fila.forEach { n ->
                        Box(Modifier.weight(1f)) {
                            Tile(label = n.toString(), onClick = { onElegir(n) })
                        }
                    }
                    repeat(columnas - fila.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/**
 * Lo que se sabe del libro, por secciones: la ficha (escritor, dónde, cuándo, tiempo que
 * abarca), de qué tratan los libros de su grupo y los «Datos interesantes», con sus citas del
 * libro tocables. Los títulos de sección se quedan pegados arriba mientras se lee la suya.
 */
@OptIn(ExperimentalFoundationApi::class)
private fun LazyListScope.informacionDelLibro(
    libro: NumberedBook,
    info: BookInfo?,
    fallida: Boolean,
    onCita: (capitulo: Int, versiculo: Int) -> Unit,
    soloFicha: Boolean = false,
    sinFicha: Boolean = false,
    pegajosos: Boolean = true,
) {
    if (info == null) {
        if (!fallida) item { InformacionEsqueleto(soloFicha = soloFicha, sinFicha = sinFicha) }
        return
    }
    if (!sinFicha) {
        val ficha = listOfNotNull(
            info.writer?.let { T.escritor to it },
            info.place?.let { T.dondeEscribio to it },
            info.completed?.let { T.seCompleto to T.era(it) },
            info.timeCovered?.let { T.tiempoAbarca to T.era(it, abarca = true) },
        )
        if (ficha.isNotEmpty()) {
            item { TarjetaFicha(ficha, Modifier.padding(top = 10.dp, bottom = 34.dp)) }
        }
    }
    if (soloFicha) return

    info.groupSummary?.let { resumen ->
        val tituloSobre = T.sobre(libro.book.standardName)
        if (pegajosos) {
            stickyHeader { SeccionPegada(tituloSobre) }
        } else {
            item(key = "titulo:" + tituloSobre, contentType = "titulo") { SeccionTitulo(tituloSobre) }
        }
        item {
            val scheme = MaterialTheme.colorScheme
            Row(Modifier.padding(bottom = 36.dp).height(IntrinsicSize.Min)) {
                Box(Modifier.width(3.dp).fillMaxHeight().background(scheme.primary.copy(alpha = 0.55f)))
                Column(Modifier.padding(start = 20.dp)) {
                    info.group?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.primary,
                        )
                    }
                    Text(
                        text = resumen,
                        style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 34.sp),
                        fontFamily = Literata,
                        fontStyle = FontStyle.Italic,
                        color = scheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }

    if (info.facts.isNotEmpty()) {
        val tituloDatos = T.datosInteresantes
        if (pegajosos) {
            stickyHeader { SeccionPegada(tituloDatos) }
        } else {
            item(key = "titulo:" + tituloDatos, contentType = "titulo") { SeccionTitulo(tituloDatos) }
        }
        itemsIndexed(info.facts) { i, dato ->
            val scheme = MaterialTheme.colorScheme
            Row(Modifier.padding(bottom = 16.dp)) {
                Text(
                    text = "%02d".format(i + 1),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = Literata,
                    color = scheme.primary,
                    modifier = Modifier.width(44.dp).alignByBaseline(),
                )
                TextoConBurbuja(
                    texto = remember(dato, scheme.primary) { datoConCitas(dato, scheme.primary, onCita) },
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp, fontFamily = Literata),
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f).alignByBaseline(),
                ) { _, escrito ->
                    CITA_DEL_LIBRO.find(escrito)?.let {
                        val (capitulo, versiculo) = it.destructured
                        LoCitado.Pasaje(
                            TextosDeReunion.citadoEn(escrito, libro.number, capitulo.toInt(), versiculo.toInt()),
                        )
                    }
                }
            }
        }
    }

    info.infoUrl?.let { url ->
        item {
            val uri = LocalUriHandler.current
            TextButton(
                onClick = { runCatching { uri.openUri(url) } },
                contentPadding = PaddingValues(horizontal = 0.dp),
            ) { Text(T.infoJw) }
        }
    }
}

/** La ficha del libro: tarjeta con el rótulo dentro y los datos a dos columnas. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaFicha(filas: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val forma = RoundedCornerShape(16.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(forma)
            .background(scheme.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant, forma)
            .padding(horizontal = 24.dp, vertical = 18.dp),
    ) {
        Text(
            text = T.ficha.uppercase(),
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.2.sp,
            ),
            color = scheme.primary,
        )
        FlowRow(maxItemsInEachRow = 2, modifier = Modifier.fillMaxWidth()) {
            filas.forEach { (etiqueta, valor) ->
                Column(Modifier.weight(1f).padding(top = 12.dp, end = 12.dp)) {
                    Text(
                        text = etiqueta.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        letterSpacing = 1.2.sp,
                    )
                    Text(
                        text = sinCortes(valor),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
                        fontFamily = Literata,
                        color = scheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            if (filas.size % 2 == 1) Spacer(Modifier.weight(1f))
        }
    }
}

/** El título de la sección activa, flotando sobre la lista ancha: con un halo del color del
 *  fondo en vez de recuadro, porque lo que pasa por detrás ya llega desvanecido. */
@Composable
private fun TituloFlotante(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(
            letterSpacing = 1.8.sp,
            shadow = Shadow(MaterialTheme.colorScheme.background, blurRadius = 16f),
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** Título de sección que se queda pegado arriba al deslizar la información del libro.
 *  El fondo se funde por arriba y rebasa los márgenes laterales: nada de bordes duros. */
@Composable
private fun SeccionPegada(texto: String) {
    val fondo = MaterialTheme.colorScheme.background
    val posicion = remember { mutableFloatStateOf(Float.MAX_VALUE) }
    SeccionTitulo(
        texto,
        Modifier
            .fillMaxWidth()
            .onGloballyPositioned { posicion.floatValue = it.positionInParent().y }
            .drawWithCache {
                // El velo es constante (solo su alfa varía): creado una vez, no un shader
                // nuevo en cada fotograma de scroll de la lista.
                val sangrado = 36.dp.toPx()
                val velo = Brush.verticalGradient(
                    0f to fondo.copy(alpha = 0f),
                    0.8f to fondo,
                    1f to fondo,
                    startY = -sangrado,
                    endY = 0f,
                )
                onDrawBehind {
                    // Suelto es transparente, como cualquier otro título; el velo solo aparece
                    // cuando el título llega arriba y el contenido va a pasarle por detrás.
                    val cerca = 16.dp.toPx()
                    val lejos = 56.dp.toPx()
                    val visibilidad = (1f - (posicion.floatValue - cerca) / (lejos - cerca)).coerceIn(0f, 1f)
                    if (visibilidad <= 0f) return@onDrawBehind
                    // El velo empieza por encima del propio título: lo que pasa por detrás se
                    // desvanece antes de llegar, y el título queda siempre sobre fondo opaco.
                    val extra = 24.dp.toPx()
                    drawRect(
                        brush = velo,
                        topLeft = Offset(-extra, -sangrado),
                        size = Size(size.width + extra * 2, size.height + sangrado),
                        alpha = visibilidad,
                    )
                }
            },
    )
}

private val HUECO_ANTE_ERA = Regex("""(?<=\d) (?=[aen]\. |B\.C|C\.E)""")
private val SIGLA_DE_ERA = Regex("""\b([a-en]|aprox)\. (?=\d|[aecn]\.)""")

/** Evita que «a. e. c.» o «c. 41» se partan entre dos líneas. */
private fun sinCortes(texto: String): String =
    texto
        .replace(HUECO_ANTE_ERA, "\u00A0")
        .replace(SIGLA_DE_ERA, "$1.\u00A0")

private val VARIOS_ESPACIOS = Regex("\\s+")
private val NUMERO_INICIAL = Regex("^(\\d) ")
private val PARENTESIS = Regex("""\(([^()]*)\)""")
private val CITA_DEL_LIBRO = Regex("""^\s*(\d{1,3}):(\d{1,3})""")

/**
 * Convierte en enlaces las citas del propio libro que van entre paréntesis: «(9:9-13; 12:7)».
 * Las que nombran otro libro («Hch 18:1») se dejan como texto.
 */
private fun datoConCitas(texto: String, color: Color, onCita: (Int, Int) -> Unit): AnnotatedString =
    buildAnnotatedString {
        append(texto)
        PARENTESIS.findAll(texto).forEach { grupo ->
            var pos = grupo.range.first + 1
            grupo.groupValues[1].split(';').forEach { parte ->
                CITA_DEL_LIBRO.find(parte)?.let { cita ->
                    val inicio = pos + parte.indexOfFirst { !it.isWhitespace() }
                    val fin = pos + parte.trimEnd().length
                    val capitulo = cita.groupValues[1].toInt()
                    val versiculo = cita.groupValues[2].toInt()
                    addLink(
                        LinkAnnotation.Clickable(
                            tag = "cita",
                            styles = TextLinkStyles(style = SpanStyle(color = color)),
                            linkInteractionListener = { onCita(capitulo, versiculo) },
                        ),
                        inicio,
                        fin,
                    )
                }
                pos += parte.length + 1
            }
        }
    }

/** Celda de un libro, con su nombre completo, para la rejilla de un solo vistazo. */
@Composable
private fun CeldaLibro(nombre: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) =
    Casilla(nombre, color, 14.sp, onClick, modifier)

/** Qué significa cada tono: los grupos clásicos de libros, con su color al lado. */
@Composable
private fun LeyendaGrupos(grupos: List<GrupoDeLibros>, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        grupos.forEach { g ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(12.dp)
                        .background(g.color(), RoundedCornerShape(4.dp)),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = g.nombre(),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Todos los libros a la vista (horizontal): abreviaturas en rejilla fija por testamento,
 * sin scroll, con la leyenda de cada grupo junto al rótulo de su sección.
 */
private const val COLUMNAS_VISTAZO = 9

@Composable
private fun LibrosDeUnVistazo(
    libros: List<NumberedBook>,
    onPick: (Int, Int, Int?) -> Unit,
    onPickedBook: (Int?) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(top = CABECERA)
            .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
    ) {
        @Composable
        fun seccion(titulo: String, grupos: List<GrupoDeLibros>, delGrupo: List<NumberedBook>, pesoFilas: Float, listas: Int) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(titulo)
                Spacer(Modifier.weight(1f))
                LeyendaGrupos(grupos)
            }
            Spacer(Modifier.height(6.dp))
            Column(
                Modifier.fillMaxWidth().weight(pesoFilas),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                delGrupo.chunked(COLUMNAS_VISTAZO).forEachIndexed { i, fila ->
                    if (i >= listas) {
                        Spacer(Modifier.weight(1f))
                        return@forEachIndexed
                    }
                    Row(
                        Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        fila.forEach { b ->
                            CeldaLibro(
                                // El espacio duro evita que «1 Samuel» se parta tras el número.
                                nombre = b.book.standardName.replaceFirst(NUMERO_INICIAL, "$1\u00A0")
                                    .ifBlank { b.number.toString() },
                                color = colorDeLibro(b.number),
                                onClick = {
                                    if (b.book.chapters <= 1) onPick(b.number, 1, null) else onPickedBook(b.number)
                                },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                        repeat(COLUMNAS_VISTAZO - fila.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        // Ocho filas: cinco de un lado y tres del otro.
        val listas = porTramos(libros, 8, primeras = 3, cada = 1)
        seccion(T.hebreas, GRUPOS_HEBREAS, libros.filter { it.number <= 39 }, 5f, listas)
        Spacer(Modifier.height(10.dp))
        seccion(T.griegas, GRUPOS_GRIEGAS, libros.filter { it.number >= 40 }, 3f, listas - 5)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
    )
}

@Composable
private fun Tile(label: String, onClick: () -> Unit, color: Color = Color.Unspecified) = Casilla(
    label, color.takeOrElse { MaterialTheme.colorScheme.surfaceContainerHighest }, 15.sp, onClick,
    Modifier.fillMaxWidth().height(52.dp),
)

private val FORMA_DE_CASILLA = RoundedCornerShape(10.dp)

/**
 * La casilla de un libro o de un capítulo. Se ven hasta 150 a la vez: una caja y un texto, sin
 * las capas de un `Surface`, que por separado no pesan y juntas eran un tirón al abrir.
 */
@Composable
private fun Casilla(texto: String, color: Color, letra: TextUnit, onClick: () -> Unit, modifier: Modifier) {
    val base = MaterialTheme.typography.labelLarge
    val tinta = MaterialTheme.colorScheme.onSurface
    val estilo = remember(base, tinta, letra) {
        base.copy(color = tinta, fontSize = letra, lineHeight = (letra.value + 2).sp, textAlign = TextAlign.Center)
    }
    Box(
        modifier.clip(FORMA_DE_CASILLA).background(color).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(texto, style = estilo, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

// ───────────────────────── Notas del versículo ─────────────────────────

private val VERSE_LINK = Regex("#v(\\d{7,8})")
private val PARRAFO_PEGADO = Regex("</p>\\s*<p")

/** Una entrada del esquema del capítulo: «Título (1-7)» con su nivel de sangría. */
private data class EntradaEsquema(val nivel: Int, val titulo: String, val rango: String?, val vs: String?)

private val ITEM_ESQUEMA = Regex("<p[^>]*class=\"([^\"]*)\"[^>]*>(.*?)</p>", RegexOption.DOT_MATCHES_ALL)
private val ETIQUETA_HTML = Regex("<[^>]+>")
private val TITULO_Y_RANGO = Regex("^(.*?)\\s*\\(([^()]+)\\)$")

/** Convierte el HTML del esquema (párrafos «se» de sección y «s5» de entrada) en un índice. */
private fun parseEsquema(html: String): List<EntradaEsquema> =
    ITEM_ESQUEMA.findAll(html).map { m ->
        val cuerpo = m.groupValues[2]
        val plano = ETIQUETA_HTML.replace(cuerpo, " ").replace(VARIOS_ESPACIOS, " ").trim()
        val partes = TITULO_Y_RANGO.find(plano)
        EntradaEsquema(
            nivel = if ("se" in m.groupValues[1].split(' ')) 1 else 2,
            titulo = partes?.groupValues?.get(1) ?: plano,
            rango = partes?.groupValues?.get(2),
            vs = VERSE_LINK.find(cuerpo)?.groupValues?.get(1),
        )
    }.toList()

@Composable
private fun NotesPanel(
    chapter: Chapter,
    vs: String,
    marcados: List<String>,
    desplegados: MutableList<String>,
    onClose: () -> Unit,
    onOpenVerse: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isIntro = vs.endsWith("000")
    // Con varios versículos marcados, el panel los acumula todos, plegados.
    val lista = remember(chapter, vs, marcados) {
        if (isIntro || marcados.size <= 1) listOf(vs)
        else marcados.sortedBy { it.toLongOrNull() ?: 0L }
    }
    // El último versículo marcado llega desplegado; los demás conservan su estado.
    LaunchedEffect(vs) { if (vs !in desplegados) desplegados.add(vs) }

    val title = when {
        isIntro -> T.introduccion
        lista.size > 1 -> {
            val base = chapter.verses.firstOrNull { it.vsID == lista.first() }?.standardCitation?.plainCitation()
            val numeros = lista.mapNotNull { v -> chapter.verses.firstOrNull { it.vsID == v }?.verseNumber }
            if (base != null && numeros.isNotEmpty()) base.substringBeforeLast(':') + ":" + compactar(numeros)
            else T.versiculo
        }
        else -> chapter.verses.firstOrNull { it.vsID == vs }?.standardCitation?.plainCitation() ?: T.versiculo
    }
    val body = MaterialTheme.typography.bodyLarge.copy(
        fontFamily = Literata,
        fontSize = 17.5.sp,
        lineHeight = 28.sp,
        color = scheme.onSurface,
    )

    Column(modifier.background(scheme.surfaceContainerLow)) {
        BarraAzul { Row(
            Modifier.fillMaxWidth().height(52.dp).padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                fontFamily = Literata,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onClose) {
                Icon(painterResource(Res.drawable.ic_cerrar), contentDescription = T.cerrarNotas)
            }
        } }

        val estado = rememberLazyListState()
        val centrador = recordarCentrador(estado)
        CompositionLocalProvider(LocalCentrador provides centrador) { LazyColumn(
            state = estado,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.ventanaDe(centrador),
        ) {
            if (lista.size == 1) {
                item { SeccionesDeNotas(chapter, lista.first(), body, onOpenVerse) }
            } else {
                lista.forEach { v ->
                    val abiertoEste = v in desplegados
                    item(key = "cab$v") {
                        val numero = chapter.verses.firstOrNull { it.vsID == v }?.verseNumber ?: 0
                        val seccion = recordarSeccion()
                        Column(Modifier.seccion(seccion)) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { if (abiertoEste) desplegados.remove(v) else desplegados.add(v) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = T.versiculoN(numero),
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
                                    fontFamily = Literata,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (abiertoEste) scheme.primary else scheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    painter = painterResource(Res.drawable.ic_desplegar),
                                    contentDescription = null,
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.giroAlPlegar(abiertoEste),
                                )
                            }
                            Plegable(abiertoEste, seccion = seccion) {
                                Spacer(Modifier.height(12.dp))
                                SeccionesDeNotas(chapter, v, body, onOpenVerse)
                            }
                        }
                    }
                    item(key = "div$v") {
                        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f))
                    }
                }
            }
        } }
    }
}

/**
 * El panel fijo de la derecha en pantalla ancha: la introducción del capítulo plegada
 * al principio y, debajo, las anotaciones de todos los versículos de golpe, como la
 * columna de textos del día en Inicio. Funciona en los dos sentidos: tocar un versículo
 * en la lectura desplaza la lista hasta las suyas, y tocar una cabecera del panel lleva
 * la lectura a ese versículo y lo realza un instante.
 */
@Composable
private fun PanelAnotaciones(
    onCerrar: () -> Unit,
    chapter: Chapter,
    seleccionado: String?,
    introTick: Int,
    onOpenVerse: (String) -> Unit,
    onIrVersiculo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val grupos = chapter.indice.anotados
    val introVs = chapter.indice.intro
    var introAbierta by remember(chapter) { mutableStateOf(false) }
    // Los grupos de versículos van detrás de la introducción (si la hay) y del aviso de que no hay notas.
    val delante = (if (introVs != null) 1 else 0) + 1
    // Al abrirse con un versículo elegido nace ya colocado en sus notas: recorrer la lista
    // hasta ellas obligaba a componer las de todos los versículos del camino.
    val estado = rememberLazyListState(
        remember { grupos.indexOf(seleccionado).let { if (it >= 0) it + delante else 0 } },
    )
    val tramo = with(LocalDensity.current) { 160.dp.toPx() }
    // El enlace «Introducción y esquema» de la portada despliega la introducción.
    LaunchedEffect(introTick) {
        if (introTick > 0 && introVs != null) {
            introAbierta = true
            estado.animateScrollToItem(0)
        }
    }
    // Al cambiar de capítulo con el panel abierto, la lista vuelve arriba sin animación.
    LaunchedEffect(chapter) { if (seleccionado == null) estado.scrollToItem(0) }
    // Un tick por selección: mueve la lista y enciende el pulso aunque se repita el versículo.
    var tick by remember(chapter) { mutableIntStateOf(0) }
    LaunchedEffect(seleccionado, grupos) {
        val indice = grupos.indexOf(seleccionado)
        if (indice >= 0) {
            tick++
            estado.asentarEn(indice + delante, 0, tramo)
        }
    }
    val body = MaterialTheme.typography.bodyLarge.copy(
        fontFamily = Literata,
        fontSize = 17.5.sp,
        lineHeight = 28.sp,
        color = scheme.onSurface,
    )
    val titulo = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp)
    val centrador = recordarCentrador(estado)
    Column(modifier.background(scheme.surfaceContainerLow)) {
    BarraAzul {
        Row(
            Modifier.fillMaxWidth().height(BARRA_LECTURA).padding(start = 22.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = T.anotaciones,
                style = titulo,
                fontFamily = Literata,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onCerrar) {
                Icon(painterResource(Res.drawable.ic_cerrar), contentDescription = T.cerrarNotas)
            }
        }
    }
    CompositionLocalProvider(LocalCentrador provides centrador) { LazyColumn(
        state = estado,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 32.dp),
        modifier = Modifier.fillMaxSize().ventanaDe(centrador),
    ) {
        if (introVs != null) {
            item(key = "intro") {
                val seccion = recordarSeccion()
                Column(Modifier.seccion(seccion)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { introAbierta = !introAbierta }
                            .padding(horizontal = 10.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = T.introduccion,
                            style = titulo,
                            fontFamily = Literata,
                            fontWeight = FontWeight.SemiBold,
                            color = if (introAbierta) scheme.primary else scheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            painter = painterResource(Res.drawable.ic_desplegar),
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.giroAlPlegar(introAbierta),
                        )
                    }
                    Plegable(introAbierta, seccion = seccion) {
                        Box(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            SeccionesDeNotas(chapter, introVs, body, onOpenVerse)
                        }
                    }
                    HorizontalDivider(
                        color = scheme.outlineVariant.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                }
            }
        }
        item(key = "sin notas") {
            if (grupos.isEmpty()) {
                Text(
                    T.sinNotas,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }
        itemsIndexed(grupos, key = { _, v -> v }) { indice, v ->
            GrupoDeAnotaciones(
                chapter = chapter,
                vs = v,
                body = body,
                seleccionado = v == seleccionado,
                pulsoTick = if (v == seleccionado) tick else 0,
                ultimo = indice == grupos.lastIndex,
                onOpenVerse = onOpenVerse,
                onIrVersiculo = onIrVersiculo,
            )
        }
    } }
    }
}

/** El asa de la hoja de notas, del mismo azul que su título. */
@Composable
private fun AsaAzul() {
    BarraAzul {
        Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(width = 32.dp, height = 4.dp)
                    .background(MaterialTheme.colorScheme.outline, CircleShape),
            )
        }
    }
}

/** Las anotaciones de un versículo en el panel fijo: cabecera y secciones, con realce al llegar. */
@Composable
private fun GrupoDeAnotaciones(
    chapter: Chapter,
    vs: String,
    body: TextStyle,
    seleccionado: Boolean,
    pulsoTick: Int,
    ultimo: Boolean,
    onOpenVerse: (String) -> Unit,
    onIrVersiculo: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val realce = scheme.primary
    val pulso = remember { Animatable(0f) }
    LaunchedEffect(pulsoTick) {
        if (pulsoTick > 0) {
            pulso.snapTo(1f)
            pulso.animateTo(0f, tween(2400, easing = LinearOutSlowInEasing))
        }
    }
    // El grupo elegido conserva un realce suave; el pulso de llegada se le suma y se apaga.
    val base = if (seleccionado) 0.06f else 0f
    Column {
        Column(
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRoundRect(
                        color = realce,
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                        alpha = base + 0.10f * pulso.value,
                    )
                }
                .padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            // La cabecera lleva la lectura a su versículo (el panel funciona en los dos sentidos).
            Text(
                text = T.versiculoN(chapter.verses.firstOrNull { it.vsID == vs }?.verseNumber ?: 0),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
                fontFamily = Literata,
                fontWeight = FontWeight.SemiBold,
                color = if (seleccionado) realce else scheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onIrVersiculo(vs) }
                    .padding(bottom = 8.dp),
            )
            SeccionesDeNotas(chapter, vs, body, onOpenVerse)
        }
        if (!ultimo) {
            HorizontalDivider(
                color = scheme.outlineVariant.copy(alpha = 0.6f),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }
    }
}

/** Las secciones de notas de UN versículo: estudio, pies, referencias, multimedia, esquema. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SeccionesDeNotas(
    chapter: Chapter,
    vs: String,
    body: TextStyle,
    onOpenVerse: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val anotaciones = chapter.indice.de(vs)
    val (notes, footnotes, targets, media, pubs) = anotaciones
    val outlines = remember(chapter, vs) {
        if (vs.endsWith("000")) chapter.chapterOutlines.filter { !it.content.isNullOrBlank() } else emptyList()
    }
    val empty = anotaciones.vacias && outlines.isEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (empty) {
            Text(
                T.sinNotas,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
        }

        if (notes.isNotEmpty()) {
            PanelLabel(T.notasEstudio)
            notes.forEach { note ->
                Column {
                    val label = note.label?.plainCitation().orEmpty()
                    if (label.isNotBlank()) {
                        Text(label, style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                    }
                    HtmlText(note.content.orEmpty(), body, onOpenVerse)
                }
            }
        }

        if (footnotes.isNotEmpty()) {
            PanelLabel(T.notasPie)
            footnotes.forEach { f -> HtmlText(f.content.orEmpty(), body, onOpenVerse) }
        }

        if (targets.isNotEmpty()) {
            PanelLabel(T.referencias)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                targets.forEach { t ->
                    SuggestionChip(
                        onClick = { onOpenVerse(t.vs) },
                        modifier = Modifier.burbujaDe(
                            remember(t) { pasajeDe(t.vs, t.abbreviatedCitation.plainCitation()) },
                        ),
                        label = {
                            Text(
                                t.abbreviatedCitation.plainCitation(),
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                            )
                        },
                    )
                }
            }
        }

        if (media.isNotEmpty() || pubs.isNotEmpty()) {
            PanelLabel(T.multimedia)
            media.forEach { m ->
                MediaRow(
                    thumbnail = thumbnailUrl(m.thumbnail),
                    text = m.label?.plainCitation().orEmpty(),
                    video = m.type == "video",
                )
            }
            pubs.forEach { p ->
                MediaRow(
                    thumbnail = thumbnailUrl(p.thumbnail),
                    text = p.content?.plainCitation().orEmpty(),
                    video = p.type == "video",
                )
            }
        }

        outlines.forEach { o ->
            Column {
                PanelLabel(o.title?.plainCitation()?.ifBlank { null } ?: T.esquema)
                val entradas = remember(o) { parseEsquema(o.content.orEmpty()) }
                if (entradas.isEmpty()) {
                    HtmlText(o.content.orEmpty(), body, onOpenVerse, Modifier.padding(top = 8.dp))
                } else {
                    // Índice de libro: versículos en columna, título al lado, fila tocable.
                    Column(Modifier.padding(top = 6.dp)) {
                        entradas.forEach { e ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .then(
                                        if (e.vs != null) Modifier.clickable { onOpenVerse(e.vs) }
                                        else Modifier
                                    )
                                    .padding(
                                        start = ((e.nivel - 1) * 18).dp,
                                        top = if (e.nivel == 1) 16.dp else 7.dp,
                                        bottom = 7.dp,
                                    ),
                            ) {
                                Text(
                                    text = e.rango.orEmpty(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = scheme.primary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.width(64.dp).padding(top = 2.dp),
                                )
                                Text(
                                    text = e.titulo,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = Literata,
                                        fontSize = 17.sp,
                                        lineHeight = 25.sp,
                                        fontWeight = if (e.nivel == 1) FontWeight.SemiBold else null,
                                    ),
                                    modifier = Modifier.weight(1f).padding(start = 12.dp),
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
private fun PanelLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun MediaRow(thumbnail: String?, text: String, video: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (thumbnail != null) {
            AsyncImage(
                model = thumbnail,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
        }
        Column(Modifier.padding(start = if (thumbnail != null) 12.dp else 0.dp)) {
            if (video) {
                Text(
                    T.video,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Pinta el HTML de notas y esquemas; los enlaces a versículos se abren dentro de la app. */
@Composable
private fun HtmlText(
    html: String,
    style: TextStyle,
    onOpenVerse: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    val linkColor = MaterialTheme.colorScheme.primary
    val open = rememberUpdatedState(onOpenVerse)
    val text = remember(html, linkColor) {
        val parsed = htmlAAnnotatedString(
            // Un respiro entre párrafos: el HTML llega con los <p> pegados.
            html = PARRAFO_PEGADO.replace(html.replace("\r\n", "\n").trim(), "</p><br><p"),
            linkStyles = TextLinkStyles(style = SpanStyle(color = linkColor)),
            linkInteractionListener = LinkInteractionListener { link ->
                val url = (link as? LinkAnnotation.Url)?.url ?: return@LinkInteractionListener
                val verse = VERSE_LINK.find(url)
                if (verse != null) {
                    open.value(verse.groupValues[1])
                } else {
                    runCatching {
                        uriHandler.openUri(if (url.startsWith("/")) "https://www.jw.org$url" else url)
                    }
                }
            },
        )
        parsed.subSequence(0, parsed.text.trimEnd().length)
    }
    TextoConBurbuja(text, style, modifier) { enlace, escrito ->
        val versiculo = (enlace as? LinkAnnotation.Url)?.let { VERSE_LINK.find(it.url) }
        versiculo?.let { pasajeDe(it.groupValues[1], escrito) }
    }
}

/** El pasaje de una referencia de la Biblia de estudio («42012058»), para la burbuja. */
private fun pasajeDe(vs: String, etiqueta: String): LoCitado? = VerseRef.parse(vs)?.let {
    LoCitado.Pasaje(TextosDeReunion.citadoEn(etiqueta, it.book, it.chapter, it.verse))
}

/** El botón de la cabecera de «Libros de la Biblia»: enseña la Biblia en uso y
 *  despliega las disponibles, cada una con su botoncito de descargar o eliminar. */
@Composable
private fun SelectorBiblia(onCambiar: (String?) -> Unit) {
    val entorno = LocalEntorno.current
    val api = remember(entorno) { Api.get(entorno) }
    val alcance = rememberCoroutineScope()
    var abierto by remember { mutableStateOf(false) }
    // La Biblia elegida, como estado propio: el cambio ya no reinicia la pantalla.
    var elegida by remember { mutableStateOf(api.bibliaSimbolo) }
    // Cambia al borrar una descarga, para releer el estado de los botoncitos.
    var refresco by remember { mutableIntStateOf(0) }
    val progreso by DescargadorBiblia.progreso.collectAsStateWithLifecycle()
    // El menú se abre con el mismo ancho que el botón.
    var anchoBoton by remember { mutableIntStateOf(0) }

    Box(Modifier.padding(end = 12.dp)) {
        OutlinedButton(
            onClick = { abierto = true },
            contentPadding = PaddingValues(horizontal = 14.dp),
            modifier = Modifier.onSizeChanged { anchoBoton = it.width },
        ) {
            Icon(
                painterResource(Res.drawable.ic_libro),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(Api.IDIOMAS_BIBLIA.firstOrNull { it.first == elegida }?.second ?: elegida)
            Icon(
                painterResource(Res.drawable.ic_desplegar),
                contentDescription = null,
                modifier = Modifier.padding(start = 4.dp).size(18.dp),
            )
        }
        EnPapel {
            DropdownMenu(
                expanded = abierto,
                onDismissRequest = { abierto = false },
                // Al menos tan ancho como el botón; si un nombre necesita más, crece.
                modifier = Modifier.widthIn(min = with(LocalDensity.current) { anchoBoton.toDp() }),
            ) {
                Api.IDIOMAS_BIBLIA.forEach { (simbolo, nombre) ->
                    val actual = simbolo == elegida
                    val bajando = progreso?.let { it.simbolo == simbolo && it.error == null && !it.terminada } == true
                    val completa = remember(refresco, progreso?.terminada) {
                        DescargadorBiblia.marcaCompleta(entorno.rutas, simbolo).isFile
                    }
                    DropdownMenuItem(
                        text = { Text(nombre, maxLines = 1, fontWeight = if (actual) FontWeight.SemiBold else FontWeight.Normal) },
                        leadingIcon = {
                            if (actual) {
                                Icon(
                                    painterResource(Res.drawable.ic_hecho),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Spacer(Modifier.size(18.dp))
                            }
                        },
                        trailingIcon = {
                            if (bajando) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                IconButton(
                                    onClick = {
                                        DescargadorBiblia.despedir()
                                        if (completa) {
                                            alcance.launch {
                                                Almacen.borrarBiblia(entorno.rutas, simbolo)
                                                refresco++
                                            }
                                        } else {
                                            DescargadorBiblia.descargar(entorno, simbolo)
                                        }
                                    },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        painterResource(if (completa) Res.drawable.ic_papelera else Res.drawable.ic_descargar),
                                        contentDescription = if (completa) T.eliminar else T.descargar,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        },
                        onClick = {
                            abierto = false
                            if (!actual) {
                                elegida = simbolo
                                onCambiar(if (simbolo == api.simbolo) null else simbolo)
                            }
                        },
                    )
                }
            }
        }
    }
}
