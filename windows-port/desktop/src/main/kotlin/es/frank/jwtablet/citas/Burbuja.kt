package es.frank.jwtablet.citas

import es.frank.jwtablet.ui.BarraAzul
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawWithContent
import jw_app_windows.desktop.generated.resources.ic_compartir
import jw_app_windows.desktop.generated.resources.ic_copiar
import jw_app_windows.desktop.generated.resources.ic_cerrar
import jw_app_windows.desktop.generated.resources.Res
import org.jetbrains.compose.resources.painterResource
import es.frank.jwtablet.ui.BackHandler
import es.frank.jwtablet.ui.recordarSalidaDeTexto
import androidx.compose.material3.TextButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import es.frank.jwtablet.ui.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import es.frank.jwtablet.ui.LocalEntorno
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import es.frank.jwtablet.ui.htmlAAnnotatedString
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.TextoDeCita
import es.frank.jwtablet.ui.Literata
import es.frank.jwtablet.ui.ParrafoEsqueleto
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.ui.ConLetraElegida
import es.frank.jwtablet.ui.rememberPulso
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * La burbuja de las citas: al mantener pulsado un texto bíblico o una publicación citada,
 * en cualquier pantalla, sale encima lo que dice y se queda fija al soltar, también si se
 * desplaza la lectura; se cierra con su X, con atrás o tocando fuera. Con ratón basta con
 * dejar el puntero sobre la cita, y entonces se va al apartarlo de la cita y de la burbuja.
 * Un toque normal sigue haciendo lo de siempre.
 */
class Burbuja internal constructor(
    private val lector: LectorDeCitas,
    private val alcance: CoroutineScope,
    private val vibrar: () -> Unit,
) {
    internal class Abierta(val cita: LoCitado, val ancla: Rect, val conDedo: Boolean)

    internal var abierta by mutableStateOf<Abierta?>(null)
    internal var visible by mutableStateOf(false)

    /** Se ha abierto a propósito, manteniendo pulsado: se queda hasta que se cierre. */
    internal var fija by mutableStateOf(false)
        private set

    /** Hay un dedo puesto en una cita: mientras, mantener pulsado no selecciona texto. */
    internal var dedoEnCita = false
    private var espera: Job? = null

    internal fun preparar(cita: LoCitado) {
        lector.preparar(cita)
    }

    internal fun yaListo(cita: LoCitado) = lector.yaListo(cita)
    internal suspend fun traer(cita: LoCitado) = lector.traer(cita)

    internal fun abrir(cita: LoCitado, ancla: Rect, conDedo: Boolean) {
        espera?.cancel()
        // Con el ratón puede estar ya abierta: mantener pulsado solo la deja fija.
        if (visible && abierta?.cita == cita && abierta?.ancla?.top == ancla.top) return
        if (conDedo) vibrar()
        abierta = Abierta(cita, ancla, conDedo)
        visible = true
    }

    /** Con el ratón: solo si se queda un momento, para que cruzar un texto no abra nada. */
    internal fun abrirAlRato(cita: LoCitado, ancla: Rect) {
        if (fija) return
        espera?.cancel()
        espera = alcance.launch {
            delay(ESPERA_DEL_RATON_MS / 2)
            // La de antes aguanta un poco: el puntero puede ir hacia ella cruzando otra cita.
            if (abierta?.cita != cita) visible = false
            preparar(cita)
            delay(ESPERA_DEL_RATON_MS / 2)
            abrir(cita, ancla, conDedo = false)
        }
    }

    internal fun fijar() {
        fija = true
    }

    internal fun cerrar() {
        espera?.cancel()
        fija = false
        visible = false
    }

    /** Cierra la del ratón; la que se dejó fija se queda. */
    internal fun cerrarSiSuelta() {
        if (!fija) cerrar()
    }

    /** El puntero se aparta: da tiempo a que llegue a la burbuja, donde están sus botones. */
    internal fun cerrarAlRato() {
        if (fija) return
        espera?.cancel()
        espera = alcance.launch {
            delay(ESPERA_DEL_RATON_MS / 2)
            cerrar()
        }
    }

    /** El puntero ha entrado en la burbuja: no se va mientras siga dentro. */
    internal fun quedarse() {
        espera?.cancel()
    }

    private companion object {
        const val ESPERA_DEL_RATON_MS = 400L
    }
}

internal val LocalBurbuja = staticCompositionLocalOf<Burbuja?> { null }

/** Da a [contenido] su burbuja. Una en la raíz, y otra en cada diálogo, que es otra ventana. */
@Composable
fun ConBurbuja(contenido: @Composable () -> Unit) {
    val api = Api.get(LocalEntorno.current)
    val alcance = rememberCoroutineScope()
    val tacto by rememberUpdatedState(LocalHapticFeedback.current)
    val burbuja = remember(api) {
        Burbuja(LectorDeCitas.de(api), alcance) { tacto.performHapticFeedback(HapticFeedbackType.LongPress) }
    }
    val base = LocalViewConfiguration.current
    val configuracion = remember(base, burbuja) {
        object : ViewConfiguration by base {
            override val longPressTimeoutMillis: Long
                get() = if (burbuja.dedoEnCita) Int.MAX_VALUE.toLong() else base.longPressTimeoutMillis
        }
    }
    CompositionLocalProvider(LocalBurbuja provides burbuja, LocalViewConfiguration provides configuracion) {
        Box(Modifier.pointerInput(burbuja) { alTocarFuera(burbuja) }, propagateMinConstraints = true) { contenido() }
        BurbujaAbierta(burbuja)
    }
}

/** Con la burbuja fija, un toque fuera la cierra (y hace lo suyo); desplazar la lectura, no. */
private suspend fun PointerInputScope.alTocarFuera(burbuja: Burbuja) = awaitEachGesture {
    val toque = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
    if (!burbuja.fija) return@awaitEachGesture
    val deAntes = burbuja.abierta
    while (true) {
        val cambio = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == toque.id }
            ?: return@awaitEachGesture
        if ((cambio.position - toque.position).getDistance() > viewConfiguration.touchSlop) return@awaitEachGesture
        if (cambio.pressed) continue
        // Mantener pulsada otra cita abre la suya: ese gesto no es tocar fuera.
        val corto = cambio.uptimeMillis - toque.uptimeMillis < TOQUE_CORTO_MS
        if (corto && burbuja.abierta === deAntes) burbuja.cerrar()
        return@awaitEachGesture
    }
}

private const val TOQUE_CORTO_MS = 400L

// ───────────────────────── Dónde se pulsa ─────────────────────────

/** Lo citado bajo el dedo, y su renglón dentro del elemento. */
private class Hallazgo(val cita: LoCitado, val renglon: Rect)

/**
 * Un texto con enlaces: al mantener pulsado uno, la burbuja enseña lo que [citaDe] diga de
 * él (null, nada). El toque sigue siendo el del propio enlace.
 */
@Composable
internal fun TextoConBurbuja(
    texto: AnnotatedString,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    citaDe: (enlace: LinkAnnotation, escrito: String) -> LoCitado?,
) {
    val burbuja = LocalBurbuja.current
    if (burbuja == null || !texto.hasLinkAnnotations(0, texto.length)) {
        Text(texto, style = style, color = color, fontWeight = fontWeight, modifier = modifier)
        return
    }
    // En una caja y no en un estado: solo se mira al pulsar, no hace falta recomponer.
    val trazado = remember { arrayOfNulls<TextLayoutResult>(1) }
    val buscar = rememberUpdatedState { punto: Offset ->
        trazado[0]?.let { t ->
            enlaceEn(t, texto, punto)?.let { (enlace, renglon) ->
                citaDe(enlace.item, texto.text.substring(enlace.start, enlace.end))?.let { Hallazgo(it, renglon) }
            }
        }
    }
    Text(
        texto,
        style = style,
        color = color,
        fontWeight = fontWeight,
        onTextLayout = { trazado[0] = it },
        modifier = modifier.alMantener(burbuja, buscar),
    )
}

/** Un elemento entero que cita algo: una fila, una ficha… */
@Composable
internal fun Modifier.burbujaDe(cita: LoCitado?): Modifier {
    val burbuja = LocalBurbuja.current
    if (burbuja == null || cita == null) return this
    val buscar = rememberUpdatedState { _: Offset -> Hallazgo(cita, Rect.Zero) }
    return alMantener(burbuja, buscar)
}

private fun enlaceEn(
    trazado: TextLayoutResult,
    texto: AnnotatedString,
    punto: Offset,
): Pair<AnnotatedString.Range<LinkAnnotation>, Rect>? {
    // La posición más cercana puede ser el hueco de después de la letra tocada.
    val cerca = trazado.getOffsetForPosition(punto)
    for (i in intArrayOf(cerca, cerca - 1)) {
        if (i !in texto.indices) continue
        val enlace = texto.getLinkAnnotations(i, i + 1).firstOrNull() ?: continue
        val linea = trazado.getLineForOffset(i)
        val renglon = Rect(punto.x, trazado.getLineTop(linea), punto.x, trazado.getLineBottom(linea))
        // Pulsar en el blanco que queda tras el final de una línea no es pulsar la cita.
        val enElTexto = punto.x in trazado.getLineLeft(linea)..trazado.getLineRight(linea)
        if (enElTexto && punto.y in renglon.top..renglon.bottom) return enlace to renglon
    }
    return null
}

@Composable
private fun Modifier.alMantener(burbuja: Burbuja, buscar: State<(Offset) -> Hallazgo?>): Modifier {
    val sitio = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val ancla = remember {
        { h: Hallazgo, punto: Offset ->
            val donde = sitio[0]?.takeIf { it.isAttached }
            if (donde == null) {
                null
            } else {
                val alto = h.renglon.takeIf { it.height > 0f } ?: Rect(punto.x, 0f, punto.x, donde.size.height.toFloat())
                val arriba = donde.localToWindow(Offset(punto.x, alto.top))
                Rect(arriba.x, arriba.y, arriba.x, arriba.y + alto.height)
            }
        }
    }
    // Dos detectores y no uno que lance los dos: así ya escuchan cuando llega el primer toque.
    return onPlaced { sitio[0] = it }
        .pointerInput(burbuja) { alMantenerPulsado(burbuja, buscar, ancla) }
        .pointerInput(burbuja) { alPasarElRaton(burbuja, buscar, ancla) }
}

/**
 * Mantener pulsado, con el dedo o con el botón del ratón. Se mira en la pasada inicial, antes
 * que el enlace y que el scroll: una vez abierta la burbuja, se queda con el gesto y soltar
 * no abre el enlace, solo la deja fija.
 */
private suspend fun PointerInputScope.alMantenerPulsado(
    burbuja: Burbuja,
    buscar: State<(Offset) -> Hallazgo?>,
    ancla: (Hallazgo, Offset) -> Rect?,
) = awaitEachGesture {
    val toque = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
    val hallazgo = buscar.value(toque.position) ?: return@awaitEachGesture
    val conDedo = toque.type != PointerType.Mouse
    val plazo = viewConfiguration.longPressTimeoutMillis
    burbuja.dedoEnCita = conDedo
    // Se adelanta la petición: cuando salga la burbuja, lo normal es que ya esté escrita.
    burbuja.preparar(hallazgo.cita)
    var fijada = false
    try {
        val seFue = withTimeoutOrNull(plazo) {
            var sigue = true
            while (sigue) {
                val evento = awaitPointerEvent(PointerEventPass.Final)
                val cambio = evento.changes.firstOrNull { it.id == toque.id }
                // Soltar, desplazar la lista, moverse o poner otro dedo: no es mantener. El primer
                // aviso es el del propio toque, que el enlace siempre se queda: ese no cuenta.
                val seLoQuedaOtro = cambio != null && cambio.previousPressed && cambio.isConsumed
                sigue = cambio != null && cambio.pressed && !seLoQuedaOtro && evento.changes.size == 1 &&
                    (cambio.position - toque.position).getDistance() <= viewConfiguration.touchSlop
            }
        }
        if (seFue != null) return@awaitEachGesture
        ancla(hallazgo, toque.position)?.let {
            burbuja.abrir(hallazgo.cita, it, conDedo)
            burbuja.fijar()
            fijada = true
        }
        do {
            val evento = awaitPointerEvent(PointerEventPass.Initial)
            evento.changes.forEach { it.consume() }
        } while (evento.changes.any { it.pressed })
    } finally {
        burbuja.dedoEnCita = false
        // Con un clic corto se va a la cita: la que hubiera sacado el puntero sobra.
        if (!fijada) burbuja.cerrarSiSuelta()
    }
}

/** El puntero parado sobre la cita, sin pulsar nada. */
private suspend fun PointerInputScope.alPasarElRaton(
    burbuja: Burbuja,
    buscar: State<(Offset) -> Hallazgo?>,
    ancla: (Hallazgo, Offset) -> Rect?,
) = awaitPointerEventScope {
    var actual: LoCitado? = null
    try {
        while (true) {
            val evento = awaitPointerEvent(PointerEventPass.Initial)
            val cambio = evento.changes.firstOrNull() ?: continue
            if (cambio.type != PointerType.Mouse || cambio.pressed) continue
            when (evento.type) {
                PointerEventType.Enter, PointerEventType.Move -> {
                    val hallazgo = buscar.value(cambio.position)
                    if (hallazgo?.cita == actual) continue
                    actual = hallazgo?.cita
                    val donde = hallazgo?.let { ancla(it, cambio.position) }
                    if (donde == null) burbuja.cerrarAlRato() else burbuja.abrirAlRato(hallazgo.cita, donde)
                }

                PointerEventType.Exit -> if (actual != null) {
                    actual = null
                    burbuja.cerrarAlRato()
                }

                PointerEventType.Scroll -> if (actual != null) {
                    actual = null
                    burbuja.cerrarSiSuelta()
                }
            }
        }
    } finally {
        if (actual != null) burbuja.cerrarSiSuelta()
    }
}

// ───────────────────────── La burbuja en sí ─────────────────────────

private val ESTILO = TextStyle(fontFamily = Literata, fontSize = 17.sp, lineHeight = 26.sp)

@Composable
private fun BurbujaAbierta(burbuja: Burbuja) {
    val abierta = burbuja.abierta ?: return
    val paso = remember { Animatable(0f) }
    LaunchedEffect(burbuja.visible, abierta) {
        if (burbuja.visible) {
            paso.animateTo(1f, tween(170, easing = LinearOutSlowInEasing))
        } else {
            paso.animateTo(0f, tween(130, easing = FastOutLinearInEasing))
            burbuja.abierta = null
        }
    }

    val densidad = LocalDensity.current
    val altoDeVentana = LocalWindowInfo.current.containerSize.height
    val hueco = with(densidad) { (if (abierta.conDedo) 14.dp else 6.dp).roundToPx() }
    // Por debajo la taparía la mano: si no cabe encima, se aparta más.
    val huecoAbajo = with(densidad) { (if (abierta.conDedo) 40.dp else 6.dp).roundToPx() }
    val margen = with(densidad) { 10.dp.roundToPx() }
    val libreArriba = abierta.ancla.top - hueco - margen
    val libreAbajo = altoDeVentana - abierta.ancla.bottom - huecoAbajo - margen
    val encima = libreArriba >= with(densidad) { 340.dp.toPx() } || libreArriba >= libreAbajo
    val altoMaximo = with(densidad) { (if (encima) libreArriba else libreAbajo).toDp() }.coerceIn(180.dp, 440.dp)
    val posicion = remember(abierta, encima) { JuntoALaCita(abierta.ancla, encima, if (encima) hueco else huecoAbajo, margen) }

    BackHandler(enabled = burbuja.fija) { burbuja.cerrar() }

    Popup(
        popupPositionProvider = posicion,
        // Sin foco: la pantalla de debajo se sigue pudiendo tocar y desplazar.
        properties = PopupProperties(focusable = false, dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 8.dp,
            modifier = Modifier
                .pointerInput(burbuja) { conElPunteroDentro(burbuja) }
                .graphicsLayer {
                    // Nace del renglón de la cita.
                    transformOrigin = TransformOrigin(0.5f, if (encima) 1f else 0f)
                    scaleX = 0.9f + 0.1f * paso.value
                    scaleY = scaleX
                    alpha = paso.value
                }
                .padding(8.dp)
                .widthIn(min = 260.dp, max = 460.dp)
                .heightIn(max = altoMaximo),
        ) { ConLetraElegida { ContenidoDeBurbuja(burbuja, abierta.cita) } }
    }
}

private class JuntoALaCita(
    private val ancla: Rect,
    private val encima: Boolean,
    private val hueco: Int,
    private val margen: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x = (ancla.left.roundToInt() - popupContentSize.width / 2)
            .coerceIn(margen, (windowSize.width - popupContentSize.width - margen).coerceAtLeast(margen))
        val y = if (encima) {
            (ancla.top.roundToInt() - hueco - popupContentSize.height).coerceAtLeast(margen)
        } else {
            (ancla.bottom.roundToInt() + hueco)
                .coerceAtMost(windowSize.height - popupContentSize.height - margen).coerceAtLeast(margen)
        }
        return IntOffset(x, y)
    }
}

private suspend fun PointerInputScope.conElPunteroDentro(burbuja: Burbuja) = awaitPointerEventScope {
    while (true) {
        val evento = awaitPointerEvent(PointerEventPass.Initial)
        if (evento.changes.firstOrNull()?.type != PointerType.Mouse) continue
        when (evento.type) {
            PointerEventType.Enter, PointerEventType.Move -> burbuja.quedarse()
            PointerEventType.Exit -> burbuja.cerrarAlRato()
        }
    }
}

@Composable
private fun ContenidoDeBurbuja(burbuja: Burbuja, cita: LoCitado) {
    var contenido by remember(cita) { mutableStateOf(burbuja.yaListo(cita)) }
    var fallo by remember(cita) { mutableStateOf(false) }
    LaunchedEffect(cita) {
        if (contenido == null) {
            contenido = burbuja.traer(cita)
            fallo = contenido == null
        }
    }
    val esquema = MaterialTheme.colorScheme
    val listo = contenido
    Column {
        BarraAzul { Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 18.dp, end = 4.dp),
        ) {
            if (listo != null && listo.publicacion.isNotEmpty()) {
                Portada(listo.publicacion, listo.subtitulo, Modifier.padding(end = 12.dp, top = 8.dp, bottom = 8.dp))
            }
            Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                TituloQueQuepa(
                    listo?.titulo.orEmpty(),
                    listo?.tituloCorto.orEmpty(),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (listo != null && listo.subtitulo.isNotEmpty() && listo.subtitulo != listo.titulo) {
                    Text(
                        listo.subtitulo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = burbuja::cerrar) {
                Icon(
                    painterResource(Res.drawable.ic_cerrar),
                    contentDescription = T.cerrar,
                    modifier = Modifier.size(20.dp),
                )
            }
        } }
        Column(Modifier.padding(start = 18.dp, end = 8.dp, top = 10.dp, bottom = if (listo?.esDeLaBiblia == true) 4.dp else 14.dp)) { when {
            listo != null -> {
                val texto = remember(listo, esquema) {
                    listo.pasaje?.let { escribirPasaje(it, esquema.onSurfaceVariant) }
                        ?: htmlAAnnotatedString(listo.html).let {
                            conNumerosDiscretos(it.subSequence(0, it.text.trimEnd().length), esquema.onSurfaceVariant)
                        }
                }
                val scroll = rememberScrollState()
                val papel = esquema.surfaceContainerLowest
                Text(
                    texto,
                    style = ESTILO,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .drawWithContent {
                            drawContent()
                            // Se funde por abajo mientras quede texto: así se ve que hay más.
                            if (scroll.canScrollForward) {
                                val alto = 28.dp.toPx()
                                drawRect(
                                    Brush.verticalGradient(listOf(Color.Transparent, papel), size.height - alto, size.height),
                                    topLeft = Offset(0f, size.height - alto),
                                )
                            }
                        }
                        .verticalScroll(scroll)
                        .padding(end = 10.dp),
                )
                if (listo.esDeLaBiblia) CopiarYCompartir(remember(listo, texto) { paraCopiar(listo.titulo, texto) })
            }

            fallo -> Text(
                T.textoNoCargado,
                style = MaterialTheme.typography.bodyMedium,
                color = esquema.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp),
            )

            else -> ParrafoEsqueleto(3, rememberPulso(), Modifier.widthIn(max = 320.dp).padding(end = 10.dp, bottom = 6.dp))
        } }
    }
}

/** Los botones de un texto bíblico, debajo de él. */
@Composable
private fun CopiarYCompartir(texto: String) {
    val salida = recordarSalidaDeTexto()
    var copiado by remember(texto) { mutableStateOf(false) }
    LaunchedEffect(copiado) {
        if (copiado) {
            delay(1800)
            copiado = false
        }
    }
    Row(Modifier.padding(top = 2.dp).offset(x = (-12).dp)) {
        TextButton(onClick = { salida.copiar(texto); copiado = true }) {
            Icon(painterResource(Res.drawable.ic_copiar), contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (copiado) T.copiado else T.copiar)
        }
        salida.compartir?.let { compartir ->
            TextButton(onClick = { compartir(texto) }) {
                Icon(painterResource(Res.drawable.ic_compartir), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(T.compartir)
            }
        }
    }
}

/** Un pasaje como se copia o se comparte: el texto, sin los números de versículo, y de dónde es. */
internal fun paraCopiar(titulo: String, texto: AnnotatedString): String {
    val limpio = StringBuilder(texto.text)
    texto.spanStyles.filter { it.item.baselineShift != null }.sortedByDescending { it.start }
        .forEach { limpio.deleteRange(it.start, minOf(it.end, limpio.length)) }
    return limpio.replace(ESPACIOS, " ").trim() + "\n($titulo)"
}

private val ESPACIOS = Regex("[\\s\u00A0]+")

/** El número de un versículo dentro del texto: pequeño y tenue, para que no corte la lectura. */
private fun numeroDeVersiculo(tenue: Color) = SpanStyle(
    color = tenue,
    fontSize = 11.sp,
    fontWeight = FontWeight.SemiBold,
    baselineShift = BaselineShift(0.25f),
)

/** En los textos que llegan en HTML los números vienen como superíndices a todo tamaño: se dejan igual. */
internal fun conNumerosDiscretos(texto: AnnotatedString, tenue: Color): AnnotatedString =
    texto.mapAnnotations { tramo ->
        val estilo = tramo.item as? SpanStyle
        // Se cambia el estilo en vez de añadir otro: dos elevaciones se sumarían.
        if (estilo?.baselineShift != BaselineShift.Superscript) tramo
        else AnnotatedString.Range(numeroDeVersiculo(tenue), tramo.start, tramo.end, tramo.tag)
    }

/** Los versículos seguidos; el número solo hace falta cuando hay más de uno. */
internal fun escribirPasaje(pasaje: TextoDeCita, tenue: Color) = buildAnnotatedString {
    pasaje.versos.forEachIndexed { i, verso ->
        if (i > 0) append(' ')
        if (pasaje.versos.size > 1) {
            withStyle(numeroDeVersiculo(tenue)) { append("${verso.numero}\u00A0") }
        }
        append(verso.texto)
    }
    if (pasaje.sigue) append(" […]")
}
