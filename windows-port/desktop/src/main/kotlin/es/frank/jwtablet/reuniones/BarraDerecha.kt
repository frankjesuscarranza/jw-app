package es.frank.jwtablet.reuniones

import androidx.compose.runtime.DisposableEffect
import es.frank.jwtablet.citas.TituloDeCita
import es.frank.jwtablet.ui.BarraAzul
import es.frank.jwtablet.ui.ventanaDe
import es.frank.jwtablet.ui.seccion
import es.frank.jwtablet.ui.recordarSeccion
import es.frank.jwtablet.ui.recordarCentrador
import es.frank.jwtablet.ui.LocalCentrador
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import es.frank.jwtablet.ui.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import es.frank.jwtablet.ui.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import es.frank.jwtablet.ui.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jw_app_windows.desktop.generated.resources.Res
import jw_app_windows.desktop.generated.resources.ic_cerrar
import jw_app_windows.desktop.generated.resources.ic_desplegar
import jw_app_windows.desktop.generated.resources.ic_libro
import jw_app_windows.desktop.generated.resources.ic_siguiente
import es.frank.jwtablet.citas.LoCitado
import es.frank.jwtablet.citas.Portada
import es.frank.jwtablet.citas.TituloYReferencia
import es.frank.jwtablet.citas.burbujaDe
import es.frank.jwtablet.citas.escribirPasaje
import es.frank.jwtablet.data.MeetingRef
import es.frank.jwtablet.data.SeccionCitada
import es.frank.jwtablet.data.TextoCitado
import es.frank.jwtablet.ui.Literata
import es.frank.jwtablet.ui.ParrafoEsqueleto
import es.frank.jwtablet.ui.Plegable
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.ui.ConLetraElegida
import es.frank.jwtablet.ui.anunciaPlegado
import kotlinx.coroutines.launch
import es.frank.jwtablet.ui.asentarEn
import es.frank.jwtablet.ui.giroAlPlegar
import es.frank.jwtablet.ui.rememberPulso
import kotlinx.coroutines.withTimeoutOrNull

/** El ancho de lectura de siempre, cuando la barra no lo limita. */
private val ANCHO_DE_LECTURA = 840.dp

/** Lo que ocupa el título de una sección, fijo arriba de la lista. */
private val ALTO_DE_CABECERA = 62.dp

/**
 * Desde aquí la barra va al lado y su título es el botón de la barra de arriba, que la abre y
 * la cierra: con el suyo propio, «Textos y referencias» saldría dos veces, uno sobre otro.
 */
internal val ANCHO_CON_BARRA_AL_LADO = 920.dp

/** El margen del programa a cada lado. */
private val MARGEN = 28.dp

/**
 * El contenido de Reuniones con su barra derecha, «Textos y referencias». En pantalla
 * estrecha, donde no cabe al lado, la barra sale por abajo, como en Inicio.
 *
 * El programa es largo y volver a medirlo en cada fotograma se notaría: por eso tiene
 * desde el principio el ancho que le quedará con la barra abierta, y al abrirla solo se
 * corre hacia la izquierda. Programa y barra se mueven en fase de dibujo.
 */
@Composable
internal fun ConBarraDerecha(
    vm: ReunionesViewModel,
    /** Solo la pantalla de Vida y Ministerio tiene barra. */
    activa: Boolean,
    onAbrirVersiculo: (libro: Int, capitulo: Int, versiculo: Int) -> Unit,
    contenido: @Composable (anchoDeLectura: Dp) -> Unit,
) {
    BoxWithConstraints(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).clipToBounds(),
    ) {
        // Por el ancho y no por la orientación: con el teclado fuera, una tablet en vertical
        // se queda más ancha que alta y la barra saltaría de sitio a media frase.
        // Con menos de 920 dp (una tablet en vertical) al programa le quedaría media pantalla,
        // también con la barra cerrada: ahí sale por abajo, como en Inicio.
        val conTitulo = maxWidth < ANCHO_CON_BARRA_AL_LADO
        val alLado = !conTitulo || (maxWidth >= 640.dp && maxHeight < 480.dp)
        val anchoBarra = (maxWidth * 0.34f).coerceIn(340.dp, 420.dp)
        val altoBarra = (maxHeight * 0.5f).coerceAtMost(420.dp)
        // En una pantalla apaisada muy pequeña no caben los dos: la barra va por encima.
        val libre = maxWidth - anchoBarra - MARGEN * 2
        val cabe = libre >= 400.dp
        val anchoDeLectura = if (activa && alLado && cabe) libre.coerceAtMost(ANCHO_DE_LECTURA) else ANCHO_DE_LECTURA

        val panel = vm.panel.collectAsStateWithLifecycle()
        val abierta by remember(activa) { derivedStateOf { activa && panel.value.abierto } }
        val paso = remember { Animatable(if (abierta) 1f else 0f) }
        LaunchedEffect(abierta) {
            paso.animateTo(
                if (abierta) 1f else 0f,
                tween(if (abierta) 260 else 220, easing = FastOutSlowInEasing),
            )
        }
        val montada by remember { derivedStateOf { abierta || paso.value > 0f } }
        val asentada by remember { derivedStateOf { abierta && paso.value == 1f } }

        val densidad = LocalDensity.current
        val corrimiento = with(densidad) { if (alLado && cabe) anchoBarra.toPx() / 2f else 0f }
        Box(
            Modifier
                .fillMaxSize()
                .padding(bottom = if (!alLado && asentada) altoBarra else 0.dp)
                .graphicsLayer { translationX = -corrimiento * paso.value },
        ) { contenido(anchoDeLectura) }

        if (montada) {
            val recorrido = with(densidad) { (if (alLado) anchoBarra else altoBarra).toPx() }
            val fondo = Modifier.background(MaterialTheme.colorScheme.background)
            if (alLado) {
                Row(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .width(anchoBarra)
                        .fillMaxHeight()
                        .graphicsLayer { translationX = recorrido * (1f - paso.value) }
                        .then(fondo),
                ) {
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BarraDeTextos(vm, conTitulo, onAbrirVersiculo)
                }
            } else {
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(altoBarra)
                        .graphicsLayer { translationY = recorrido * (1f - paso.value) }
                        .then(fondo),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BarraDeTextos(vm, conTitulo, onAbrirVersiculo)
                }
            }
        }
    }
}

/** Cada fila de la barra: así la lista solo compone lo que se ve. */
private sealed interface Fila {
    val clave: String

    data class Cabecera(val seccion: SeccionCitada, val abierta: Boolean) : Fila {
        override val clave get() = "seccion:${seccion.indice}"
    }

    data class Rotulo(override val clave: String, val deTextos: Boolean) : Fila
    data class Texto(override val clave: String, val texto: TextoCitado) : Fila
    data class Referencia(override val clave: String, val ref: MeetingRef) : Fila
}

private fun filasDe(secciones: List<SeccionCitada>, plegadas: Set<Int>): List<Fila> = buildList {
    for (seccion in secciones) {
        val abierta = seccion.indice !in plegadas
        add(Fila.Cabecera(seccion, abierta))
        if (!abierta) continue
        if (seccion.textos.isNotEmpty()) {
            add(Fila.Rotulo("rotulo-t:${seccion.indice}", deTextos = true))
            seccion.textos.forEach { add(Fila.Texto(claveDe(seccion.indice, it), it)) }
        }
        if (seccion.referencias.isNotEmpty()) {
            add(Fila.Rotulo("rotulo-r:${seccion.indice}", deTextos = false))
            seccion.referencias.forEach { add(Fila.Referencia(claveDe(seccion.indice, it), it)) }
        }
    }
}

@Composable
private fun BarraDeTextos(
    vm: ReunionesViewModel,
    conTitulo: Boolean,
    onAbrirVersiculo: (libro: Int, capitulo: Int, versiculo: Int) -> Unit,
) {
    val panel by vm.panel.collectAsStateWithLifecycle()
    val filas = remember(panel.secciones, panel.plegadas) { filasDe(panel.secciones, panel.plegadas) }
    val tramo = with(LocalDensity.current) { 160.dp.toPx() }
    val tope = with(LocalDensity.current) { ALTO_DE_CABECERA.roundToPx() }

    // Lo tocado en el programa: la lista se asienta en ello, ya con su texto escrito para
    // que no se mueva después, y lo hace latir.
    LaunchedEffect(panel.pulso) {
        if (panel.pulso == vm.pulsoVisto) return@LaunchedEffect
        val i = filas.indexOfFirst { it.clave == panel.elegida }
        if (i >= 0) {
            (filas[i] as? Fila.Texto)?.let { withTimeoutOrNull(600) { vm.versiculos.traer(it.texto) } }
            vm.listaDelPanel.asentarEn(i, tope, tramo)
        }
        vm.pulsoVisto = panel.pulso
    }

    Column(Modifier.fillMaxSize()) {
        if (conTitulo) BarraAzul { Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 24.dp, end = 12.dp),
        ) {
            Text(
                T.textosYReferencias.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp, letterSpacing = 1.5.sp),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = vm::cerrarPanel) {
                Icon(
                    painterResource(Res.drawable.ic_cerrar),
                    contentDescription = T.cerrar,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } }
        val alcance = rememberCoroutineScope()
        // El título de la sección, fijo arriba, tapa el principio de la lista.
        DisposableEffect(vm) { onDispose(vm::soltarPanel) }
        val centrador = recordarCentrador(vm.listaDelPanel, tapado = tope)
        CompositionLocalProvider(LocalCentrador provides centrador) { ConLetraElegida { LazyColumn(
            state = vm.listaDelPanel,
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 24.dp),
            modifier = Modifier.fillMaxSize().ventanaDe(centrador),
        ) {
            filas.forEachIndexed { i, fila ->
                // El título de la sección se queda arriba mientras se recorre lo suyo.
                if (fila is Fila.Cabecera) {
                    stickyHeader(key = fila.clave, contentType = "seccion") {
                        CabeceraDeSeccion(
                            fila.seccion,
                            fila.abierta,
                            onClick = {
                                // Plegada desde arriba, donde está fija, la lista se queda en su título.
                                if (fila.abierta && vm.listaDelPanel.firstVisibleItemIndex > i) {
                                    vm.listaDelPanel.requestScrollToItem(i)
                                }
                                vm.plegarSeccion(fila.seccion.indice)
                                // Al desplegarla sube arriba, con todo lo suyo a la vista.
                                if (!fila.abierta) alcance.launch { vm.listaDelPanel.animateScrollToItem(i) }
                            },
                            Modifier.animateItem(),
                        )
                    }
                } else {
                    item(key = fila.clave, contentType = fila::class) {
                        FilaDeSeccion(fila, panel, vm, onAbrirVersiculo, Modifier.animateItem())
                    }
                }
            }
        } } }
    }
}

@Composable
private fun FilaDeSeccion(
    fila: Fila,
    panel: PanelUi,
    vm: ReunionesViewModel,
    onAbrirVersiculo: (libro: Int, capitulo: Int, versiculo: Int) -> Unit,
    modifier: Modifier,
) {
    when (fila) {
        is Fila.Cabecera -> Unit

        is Fila.Rotulo -> Text(
            if (fila.deTextos) T.textosBiblicos else T.referencias,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(start = 10.dp, top = 10.dp, bottom = 2.dp),
        )

        is Fila.Texto -> Realzado(fila.clave, panel, vm, modifier) {
            TextoDelPasaje(fila.texto, vm, onAbrirVersiculo)
        }

        is Fila.Referencia -> Realzado(fila.clave, panel, vm, modifier) {
            ReferenciaDesplegable(
                ref = fila.ref,
                abierta = fila.clave in panel.desplegadas,
                onAlternar = { vm.desplegarReferencia(fila.clave) },
                vm = vm,
                onAbrirVersiculo = onAbrirVersiculo,
            )
        }
    }
}

/** El título de una sección, con el icono y el color de su bloque; al tocarlo se pliega. */
@Composable
private fun CabeceraDeSeccion(
    seccion: SeccionCitada,
    abierta: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = tonoDeBloque(seccion.bloque)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            // Fondo opaco: fija arriba, las entradas pasan por detrás.
            .background(MaterialTheme.colorScheme.background)
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.10f))
            .clickable(onClick = onClick)
            .anunciaPlegado(abierta)
            .heightIn(min = ALTO_DE_CABECERA - 10.dp)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Box(
            Modifier.size(28.dp).background(color, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(iconoDeBloque(seccion.bloque) ?: Res.drawable.ic_libro),
                contentDescription = null,
                tint = sobreElBloque(),
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            seccion.titulo.ifEmpty { T.lecturaDeLaSemana }.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.weight(1f),
        )
        Icon(
            painterResource(Res.drawable.ic_siguiente),
            contentDescription = null,
            tint = color,
            modifier = Modifier.padding(horizontal = 4.dp).size(16.dp).giroAlPlegar(abierta, 90f),
        )
    }
}

/** El fondo de una entrada: la elegida conserva un realce suave y late al llegar a ella. */
@Composable
private fun Realzado(
    clave: String,
    panel: PanelUi,
    vm: ReunionesViewModel,
    modifier: Modifier = Modifier,
    contenido: @Composable () -> Unit,
) {
    val elegida = panel.elegida == clave
    val realce = MaterialTheme.colorScheme.primary
    val latido = remember { Animatable(0f) }
    val pulso = if (elegida) panel.pulso else 0
    LaunchedEffect(pulso) {
        if (pulso > 0 && pulso != vm.pulsoVisto) {
            latido.snapTo(1f)
            latido.animateTo(0f, tween(2400, easing = LinearOutSlowInEasing))
        }
    }
    Column(
        modifier
            .fillMaxWidth()
            .drawBehind {
                drawRoundRect(
                    color = realce,
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    alpha = (if (elegida) 0.06f else 0f) + 0.10f * latido.value,
                )
            }
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) { contenido() }
}

private val ESTILO_DE_PASAJE = TextStyle(fontFamily = Literata, fontSize = 16.sp, lineHeight = 24.sp)

/** Un texto bíblico: su cita, el camino a la Biblia y los versículos. */
@Composable
private fun TextoDelPasaje(
    texto: TextoCitado,
    vm: ReunionesViewModel,
    onAbrirVersiculo: (libro: Int, capitulo: Int, versiculo: Int) -> Unit,
) {
    var pasaje by remember(texto) { mutableStateOf(vm.versiculos.yaListo(texto)) }
    var fallo by remember(texto) { mutableStateOf(false) }
    var intento by remember(texto) { mutableIntStateOf(0) }
    LaunchedEffect(texto, intento) {
        if (pasaje == null) {
            fallo = false
            pasaje = vm.versiculos.traer(texto)
            fallo = pasaje == null
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        TituloDeCita(
            texto.etiqueta,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        Text(
            T.abrirEnLaBiblia,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable {
                    val primero = texto.tramos.first()
                    onAbrirVersiculo(texto.libro, primero.capitulo, primero.desde)
                }
                .padding(horizontal = 8.dp, vertical = 10.dp),
        )
    }
    val listo = pasaje
    when {
        listo != null -> {
            val tenue = MaterialTheme.colorScheme.onSurfaceVariant
            Text(
                remember(listo, tenue) { escribirPasaje(listo, tenue) },
                style = ESTILO_DE_PASAJE,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        fallo -> Column {
            Text(
                T.textoNoCargado,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = { intento++ }) { Text(T.reintentar) }
        }

        else -> ParrafoEsqueleto(2, rememberPulso(), Modifier.padding(vertical = 6.dp))
    }
}

/** Una publicación citada; al tocarla se despliega debajo su extracto. */
@Composable
private fun ReferenciaDesplegable(
    ref: MeetingRef,
    abierta: Boolean,
    onAlternar: () -> Unit,
    vm: ReunionesViewModel,
    onAbrirVersiculo: (libro: Int, capitulo: Int, versiculo: Int) -> Unit,
) {
    val seccion = recordarSeccion()
    Column(Modifier.seccion(seccion)) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .burbujaDe(remember(ref) { LoCitado.Publicacion(ref) })
            .clickable(onClick = onAlternar)
            .anunciaPlegado(abierta)
            .heightIn(min = 44.dp)
            .padding(vertical = 4.dp),
    ) {
        Portada(ref.label, ref.pub, Modifier.padding(end = 12.dp))
        TituloYReferencia(ref.pub, ref.label, Modifier.weight(1f))
        Icon(
            painterResource(Res.drawable.ic_desplegar),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp).size(18.dp).giroAlPlegar(abierta),
        )
    }
    Plegable(abierta, Modifier.fillMaxWidth(), seccion, porLlegar = vm.extractoListo(ref) == null) {
        Extracto(ref, vm, onAbrirVersiculo)
    }
    }
}

/** El extracto de una publicación. Se pide al desplegarlo, no antes. */
@Composable
private fun Extracto(
    ref: MeetingRef,
    vm: ReunionesViewModel,
    onAbrirVersiculo: (libro: Int, capitulo: Int, versiculo: Int) -> Unit,
) {
    var cita by remember(ref) { mutableStateOf(vm.extractoListo(ref) ?: CitaAbierta(ref)) }
    var intento by remember(ref) { mutableIntStateOf(0) }
    LaunchedEffect(ref, intento) {
        if (cita.extracto == null) {
            cita = CitaAbierta(ref)
            cita = vm.extracto(ref)
        }
    }
    val extracto = cita.extracto
    when {
        extracto != null -> Column {
            if (extracto.title.isNotEmpty()) {
                Text(
                    extracto.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = Literata,
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
                )
            }
            extracto.paragraphs.forEach { parrafo -> ParrafoDeExtracto(parrafo, vm, onAbrirVersiculo) }
        }

        cita.error != null -> Column {
            Text(
                cita.error.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = { intento++ }) { Text(T.reintentar) }
        }

        else -> ParrafoEsqueleto(4, rememberPulso(), Modifier.padding(vertical = 8.dp))
    }
}

/** Un párrafo del extracto; sus propios textos bíblicos se abren y se cierran justo debajo. */
@Composable
private fun ParrafoDeExtracto(
    parrafo: String,
    vm: ReunionesViewModel,
    onAbrirVersiculo: (libro: Int, capitulo: Int, versiculo: Int) -> Unit,
) {
    var abierto by remember(parrafo) { mutableStateOf<TextoCitado?>(null) }
    // Se conserva mientras se pliega, para que no desaparezca de golpe.
    var ultimo by remember(parrafo) { mutableStateOf<TextoCitado?>(null) }
    val base = LocalContextoDeCitas.current
    val propio = remember(base, vm) {
        base.copy(onTexto = { cita, etiqueta ->
            val tocado = vm.citado(cita, etiqueta)
            abierto = if (abierto == tocado) null else tocado
            ultimo = tocado
        })
    }
    CompositionLocalProvider(LocalContextoDeCitas provides propio) {
        TextoConCitas(parrafo, style = ESTILO_DE_PASAJE, modifier = Modifier.padding(bottom = 8.dp))
    }
    // Solo el texto que se abre, y no el párrafo entero, que puede ser más alto que la barra.
    val seccion = recordarSeccion()
    Column(Modifier.fillMaxWidth().seccion(seccion)) {
        Plegable(abierto != null, Modifier.fillMaxWidth(), seccion) {
            ultimo?.let { texto ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
                        .padding(start = 12.dp, end = 6.dp, bottom = 10.dp),
                ) { TextoDelPasaje(texto, vm, onAbrirVersiculo) }
            }
        }
    }
}
