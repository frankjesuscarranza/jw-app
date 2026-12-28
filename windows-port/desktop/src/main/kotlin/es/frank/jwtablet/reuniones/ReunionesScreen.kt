package es.frank.jwtablet.reuniones

import es.frank.jwtablet.ui.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.painter.Painter
import es.frank.jwtablet.data.ListaDeNotas
import es.frank.jwtablet.ui.Plegable
import es.frank.jwtablet.ui.giroAlPlegar
import jw_app_windows.desktop.generated.resources.ic_anadir
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.saveable.rememberSaveable
import jw_app_windows.desktop.generated.resources.ic_estudio
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import es.frank.jwtablet.ui.clickable
import jw_app_windows.desktop.generated.resources.ic_cerrar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import es.frank.jwtablet.ui.IconButton
import androidx.compose.material3.MaterialTheme
import es.frank.jwtablet.ui.Surface
import androidx.compose.material3.Text
import es.frank.jwtablet.ui.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import jw_app_windows.desktop.generated.resources.Res
import jw_app_windows.desktop.generated.resources.ic_anterior
import jw_app_windows.desktop.generated.resources.ic_atras
import jw_app_windows.desktop.generated.resources.ic_cancionero
import jw_app_windows.desktop.generated.resources.ic_gema
import jw_app_windows.desktop.generated.resources.ic_libro
import jw_app_windows.desktop.generated.resources.ic_ovejas
import jw_app_windows.desktop.generated.resources.ic_siguiente
import jw_app_windows.desktop.generated.resources.ic_trigo
import es.frank.jwtablet.data.CitasEnTexto
import es.frank.jwtablet.data.MeetingPart
import es.frank.jwtablet.data.MeetingRef
import es.frank.jwtablet.data.MeetingsWeek
import es.frank.jwtablet.data.WatchtowerStudy
import es.frank.jwtablet.ui.Esqueleto
import es.frank.jwtablet.ui.Literata
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.ui.rememberPulso

/** Los tonos de los tres bloques de Vida y Ministerio, como en jw.org pero apagados. */
private val TESOROS = Color(0xFF2F7378)
private val MAESTROS = Color(0xFF9A7B23)
private val VIDA_CRISTIANA = Color(0xFFA14B3C)
private val GRANATE = Color(0xFF7D5A28)

/**
 * La pestaña Reuniones. La portada enseña la semana (de lunes a domingo, con
 * flechas) y dos tarjetas, Vida y Ministerio arriba y el estudio de La Atalaya
 * abajo; cada una abre su propia pantalla con el contenido completo, organizado
 * en secciones plegables y con las citas de publicación abribles al toque.
 */
@Composable
fun ReunionesScreen(
    vm: ReunionesViewModel,
    onAbrirVersiculo: (libro: Int, capitulo: Int, versiculo: Int) -> Unit = { _, _, _ -> },
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    BackHandler(enabled = ui.pantalla != null) { vm.volver() }

    CompositionLocalProvider(
        LocalContextoDeCitas provides ContextoDeCitas(ui.indiceCitas, onAbrirVersiculo),
        LocalNotas provides recordarNotas(vm = vm, prefijo = "nota_reu_${ui.lunes}"),
    ) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(vm.scroll)
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 840.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = ui.semana?.week ?: T.reuniones,
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = Literata,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (!ui.esEstaSemana) {
                    TextButton(onClick = vm::estaSemana) { Text(T.estaSemana) }
                }
                IconButton(onClick = vm::anterior) {
                    Icon(painterResource(Res.drawable.ic_anterior), contentDescription = T.semanaAnterior)
                }
                IconButton(onClick = vm::siguiente) {
                    Icon(painterResource(Res.drawable.ic_siguiente), contentDescription = T.semanaSiguiente)
                }
            }

            val semana = ui.semana
            when {
                ui.error != null -> Column(
                    Modifier.fillMaxWidth().padding(top = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        ui.error.orEmpty(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = vm::reintentar, Modifier.padding(top = 8.dp)) { Text(T.reintentar) }
                }

                semana == null -> SemanaEsqueleto()

                ui.pantalla == ReunionesViewModel.VIDA_Y_MINISTERIO ->
                    PantallaVidaYMinisterio(semana, onVolver = vm::volver, onCita = vm::abrirCita)

                ui.pantalla == ReunionesViewModel.ATALAYA ->
                    PantallaAtalaya(semana, onVolver = vm::volver, onCita = vm::abrirCita)

                else -> Portada(
                    semana = semana,
                    onVidaYMinisterio = { vm.abrir(ReunionesViewModel.VIDA_Y_MINISTERIO) },
                    onAtalaya = { vm.abrir(ReunionesViewModel.ATALAYA) },
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    ui.cita?.let { cita ->
        DialogoCita(cita, onCerrar = vm::cerrarCita, onReintentar = { vm.abrirCita(cita.ref) })
    }
    }
}

// ───────────────────────── La portada ─────────────────────────

@Composable
private fun Portada(semana: MeetingsWeek, onVidaYMinisterio: () -> Unit, onAtalaya: () -> Unit) {
    TarjetaPortada(onClick = onVidaYMinisterio) {
        TituloApartado(semana.vmTitle, TESOROS)
        if (semana.reading.isNotEmpty()) {
            FilaConIcono(Res.drawable.ic_libro, semana.reading, negrita = true)
        }
        semana.vm.firstOrNull { it.type == "cancion" }?.let {
            FilaConIcono(Res.drawable.ic_cancionero, it.text)
        }
    }
    TarjetaPortada(onClick = onAtalaya) {
        TituloApartado(semana.wtTitle, GRANATE)
        val estudio = semana.wt
        if (estudio == null) {
            Text(
                T.semanaNoDisponible,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                estudio.title,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = Literata,
                fontWeight = FontWeight.SemiBold,
            )
            if (estudio.theme.isNotEmpty()) {
                Text(
                    estudio.theme,
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun TarjetaPortada(onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.weight(1f).padding(start = 22.dp, top = 18.dp, bottom = 18.dp),
                content = content,
            )
            Icon(
                painterResource(Res.drawable.ic_siguiente),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp).size(20.dp),
            )
        }
    }
}

@Composable
private fun TituloApartado(texto: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
        Box(Modifier.size(13.dp).background(color, RoundedCornerShape(3.dp)))
        Spacer(Modifier.width(9.dp))
        Text(
            texto.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = color,
        )
    }
}

@Composable
private fun FilaConIcono(icono: DrawableResource, texto: String, negrita: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
        Icon(
            painterResource(icono),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            texto,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (negrita) FontWeight.SemiBold else FontWeight.Normal,
            color = if (negrita) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BotonVolver(onVolver: () -> Unit) {
    TextButton(onClick = onVolver, modifier = Modifier.padding(top = 2.dp)) {
        Icon(painterResource(Res.drawable.ic_atras), contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(T.reuniones)
    }
}

// ───────────────────────── Secciones plegables ─────────────────────────

/**
 * Una sección del programa o del artículo: cabecera teñida con icono opcional,
 * contador de entradas y chevron; el contenido se pliega y despliega al toque.
 */
@Composable
private fun SeccionPlegable(
    titulo: String,
    color: Color,
    contador: String,
    icono: DrawableResource? = null,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    var abierta by remember(titulo) { mutableStateOf(true) }
    // La sección entera va encapsulada en una tarjeta con un velo de su color;
    // dentro, la cabecera como en la Guía de actividades impresa: icono
    // cuadrado, título en mayúsculas a la izquierda y una regla del color.
    Surface(
        color = color.copy(alpha = 0.05f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Surface(
                onClick = { abierta = !abierta },
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (icono != null) {
                            Box(
                                Modifier.size(34.dp).background(color, RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painterResource(icono),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                titulo.uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = color,
                            )
                            Text(
                                contador,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            painterResource(Res.drawable.ic_siguiente),
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(18.dp).giroAlPlegar(abierta, 90f),
                        )
                    }
                    HorizontalDivider(
                        color = color,
                        thickness = 2.dp,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
            Plegable(abierta, Modifier.fillMaxWidth(), contenido)
        }
    }
}

/** Agrupa las partes en (sección → sus entradas); lo anterior a la primera sección va con clave null. */
private fun agrupar(partes: List<MeetingPart>): List<Pair<MeetingPart?, List<MeetingPart>>> {
    val grupos = ArrayList<Pair<MeetingPart?, MutableList<MeetingPart>>>()
    var actual: MutableList<MeetingPart> = ArrayList<MeetingPart>().also { grupos.add(null to it) }
    for (parte in partes) {
        if (parte.type == "seccion") {
            actual = ArrayList<MeetingPart>().also { grupos.add(parte to it) }
        } else {
            actual.add(parte)
        }
    }
    return grupos.filter { it.first != null || it.second.isNotEmpty() }.map { it.first to it.second as List<MeetingPart> }
}

// ───────────────────────── Vida y Ministerio ─────────────────────────

@Composable
private fun PantallaVidaYMinisterio(
    semana: MeetingsWeek,
    onVolver: () -> Unit,
    onCita: (MeetingRef) -> Unit,
) {
    BotonVolver(onVolver)
    if (semana.reading.isNotEmpty()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
            Icon(
                painterResource(Res.drawable.ic_libro),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(10.dp))
            TextoConCitas(
                semana.reading,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }

    // Cada bloque tiñe sus puntos: Tesoros en verde azulado, Maestros en dorado,
    // Nuestra Vida Cristiana en rojo, como la Guía de actividades.
    val tonos = listOf(TESOROS, MAESTROS, VIDA_CRISTIANA)
    // El icono de cada bloque, como en la web: gema, espiga y oveja.
    val iconos = listOf(Res.drawable.ic_gema, Res.drawable.ic_trigo, Res.drawable.ic_ovejas)
    var bloque = -1
    agrupar(semana.vm).forEach { (seccion, partes) ->
        if (seccion == null) {
            partes.forEach { parte -> ParteSuelta(parte, MaterialTheme.colorScheme.onSurface, onCita) }
            return@forEach
        }
        bloque += 1
        val color = tonos.getOrElse(bloque) { MaterialTheme.colorScheme.primary }
        SeccionPlegable(
            titulo = seccion.text,
            color = color,
            contador = T.entradasN(partes.size),
            icono = iconos.getOrNull(bloque),
        ) {
            partes.forEach { parte -> ParteSuelta(parte, color, onCita) }
        }
    }
}

/** Un punto o canción del programa, con su duración, párrafos, citas e ilustración. */
@Composable
private fun ParteSuelta(parte: MeetingPart, color: Color, onCita: (MeetingRef) -> Unit) {
    if (parte.type == "cancion") {
        FilaDeCancion(
            texto = if (parte.detail.isEmpty()) parte.text else "${parte.text} (${parte.detail})",
            ref = parte.refs.firstOrNull(),
            onCita = onCita,
        )
        return
    }
    // La ilustración va encima del título, como en el cuaderno; pero en pantalla
    // ancha (tablet horizontal, PC) iría al ancho entero y se comería media
    // pantalla de alto, así que ahí se pone a la derecha del texto, como en una
    // revista. Solo las partes con imagen miden su ancho.
    if (parte.image.isNotEmpty()) {
        BoxWithConstraints {
            if (maxWidth >= 700.dp) {
                // El título cruza todo el ancho; debajo, los párrafos a la izquierda
                // con la ilustración a la derecha; y las referencias al final, otra
                // vez a todo el ancho, para que quepan en una sola línea.
                Column {
                    TituloDeParte(parte, color)
                    Column(Modifier.barraLateral(color)) {
                        Row {
                            Column(Modifier.weight(0.58f)) { CuerpoDeParte(parte) }
                            Spacer(Modifier.width(24.dp))
                            Ilustracion(parte.image, parte.imageCaption, Modifier.weight(0.42f))
                        }
                        ReferenciasDeParte(parte, onCita)
                    }
                }
            } else {
                Column {
                    Ilustracion(parte.image, parte.imageCaption)
                    TituloYCuerpo(parte, color, onCita)
                }
            }
        }
        return
    }
    TituloYCuerpo(parte, color, onCita)
}

/** El título del punto y, recogidos por la barrita, sus párrafos y sus referencias. */
@Composable
private fun TituloYCuerpo(parte: MeetingPart, color: Color, onCita: (MeetingRef) -> Unit) {
    TituloDeParte(parte, color)
    if (parte.body.isEmpty() && parte.refs.isEmpty()) return
    Column(Modifier.barraLateral(color)) {
        CuerpoDeParte(parte)
        ReferenciasDeParte(parte, onCita)
    }
}

/**
 * La barrita del color del bloque que recorre el punto por la izquierda, desde el
 * primer párrafo hasta la última referencia (se pinta en fase de dibujo).
 */
private fun Modifier.barraLateral(color: Color): Modifier = padding(top = 2.dp).drawBehind {
    drawRoundRect(
        color = color.copy(alpha = 0.22f),
        size = Size(3.dp.toPx(), size.height),
        cornerRadius = CornerRadius(1.5.dp.toPx()),
    )
}

/**
 * «1. Título en su color (10 mins.)», como en la Guía impresa: la duración
 * va al final de la misma línea, más pequeña y tenue.
 */
@Composable
private fun TituloDeParte(parte: MeetingPart, color: Color) {
    val tenue = MaterialTheme.colorScheme.onSurfaceVariant
    Text(
        buildAnnotatedString {
            append(parte.text)
            if (parte.detail.isNotEmpty()) {
                withStyle(
                    SpanStyle(
                        color = tenue,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                ) { append(" (${parte.detail})") }
            }
        },
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = color,
        modifier = Modifier.padding(top = 20.dp),
    )
}

/**
 * Los párrafos del punto. En «Busquemos perlas escondidas» cada párrafo es una
 * pregunta: va más separada y lleva debajo su comentario de preparación. La última,
 * «¿Qué perlas espirituales has encontrado…?», admite varios.
 */
@Composable
private fun CuerpoDeParte(parte: MeetingPart) {
    val preguntas = hablaDePerlas(parte.text)
    parte.body.forEachIndexed { i, parrafo ->
        TextoConCitas(
            parrafo,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 14.dp, top = if (preguntas) 16.dp else 8.dp),
        )
        if (preguntas) {
            if (i == parte.body.lastIndex && hablaDePerlas(parrafo)) {
                NotasDePerlas(parrafo)
            } else {
                NotaDePreparacion(parrafo)
            }
        }
    }
}

/** Si el texto menciona las perlas escondidas, en cualquiera de los idiomas del contenido. */
private fun hablaDePerlas(texto: String): Boolean {
    val t = texto.lowercase()
    return "perlas" in t || "gems" in t || "perles" in t
}

/**
 * El comentario personal de preparación bajo una pregunta: si no hay nada aún,
 * un «Añadir comentario» discreto; al tocarlo se abre el campo de texto, y lo
 * guardado queda como un apunte en su tarjetita, que se edita volviéndolo a tocar.
 */
@Composable
private fun NotaDePreparacion(pregunta: String) {
    val notas = LocalNotas.current
    var texto by remember(pregunta, notas) { mutableStateOf(notas.leer(pregunta)) }
    var editando by rememberSaveable(pregunta) { mutableStateOf(false) }
    Column(Modifier.padding(start = 14.dp)) {
        when {
            editando -> CampoDeNota(texto) {
                notas.guardar(pregunta, it)
                texto = it.trim()
                editando = false
            }
            texto.isNotBlank() -> TarjetaDeNota(texto) { editando = true }
            else -> BotonDeNota(painterResource(Res.drawable.ic_estudio)) { editando = true }
        }
    }
}

/**
 * Varios comentarios independientes bajo una misma pregunta: cada uno en su tarjetita
 * y, al final, un «+» que añade otro. Guardar uno vacío lo quita.
 */
@Composable
private fun NotasDePerlas(pregunta: String) {
    val notas = LocalNotas.current
    var lista by remember(pregunta, notas) { mutableStateOf(notas.leerVarias(pregunta)) }
    // La posición que se está editando; la siguiente a la última es un comentario nuevo.
    var editando by rememberSaveable(pregunta) { mutableStateOf<Int?>(null) }
    val guardar: (Int, String) -> Unit = { i, texto ->
        val nueva = lista.toMutableList()
        if (i < nueva.size) nueva[i] = texto.trim() else nueva.add(texto.trim())
        lista = nueva.filter { it.isNotEmpty() }
        notas.guardarVarias(pregunta, lista)
        editando = null
    }
    Column(Modifier.padding(start = 14.dp)) {
        lista.forEachIndexed { i, texto ->
            if (editando == i) {
                CampoDeNota(texto) { guardar(i, it) }
            } else {
                // Con otro campo abierto no se salta, para no perder lo que se está escribiendo.
                TarjetaDeNota(texto) { if (editando == null) editando = i }
            }
        }
        when (editando) {
            null -> BotonDeNota(painterResource(Res.drawable.ic_anadir)) { editando = lista.size }
            lista.size -> CampoDeNota("") { guardar(lista.size, it) }
        }
    }
}

/** El campo donde se escribe un comentario, con su «Guardar» dentro. */
@Composable
private fun CampoDeNota(inicial: String, onGuardar: (String) -> Unit) {
    var texto by rememberSaveable { mutableStateOf(inicial) }
    OutlinedTextField(
        value = texto,
        onValueChange = { texto = it },
        placeholder = { Text(T.comentarioPista) },
        textStyle = MaterialTheme.typography.bodyLarge,
        // Dentro del campo: debajo lo taparía el teclado de la tablet.
        trailingIcon = {
            TextButton(onClick = { onGuardar(texto) }, modifier = Modifier.padding(end = 6.dp)) { Text(T.guardar) }
        },
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
}

/** Un comentario ya guardado; al tocarlo se edita. */
@Composable
private fun TarjetaDeNota(texto: String, onEditar: () -> Unit) {
    Text(
        texto,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))
            .clickable(onClick = onEditar)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

/** El «Añadir comentario» discreto que abre el campo. */
@Composable
private fun BotonDeNota(icono: Painter, onClick: () -> Unit) {
    val tenue = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(end = 10.dp, top = 10.dp, bottom = 10.dp),
    ) {
        Icon(icono, contentDescription = null, tint = tenue, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(7.dp))
        Text(T.anadirComentario, style = MaterialTheme.typography.labelLarge, color = tenue)
    }
}

/** Las publicaciones que cita el punto, al pie de sus párrafos como notas de una revista. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReferenciasDeParte(parte: MeetingPart, onCita: (MeetingRef) -> Unit) {
    if (parte.refs.isEmpty()) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        modifier = Modifier.padding(start = 14.dp, top = 4.dp),
    ) {
        parte.refs.forEach { ref -> Referencia(ref) { onCita(ref) } }
    }
}

/**
 * Una canción del programa. Si trae enlace al cancionero, el «Canción 119» se
 * pinta como enlace y al tocarlo se abre la letra en el diálogo de citas.
 */
@Composable
private fun FilaDeCancion(texto: String, ref: MeetingRef?, onCita: (MeetingRef) -> Unit) {
    Surface(
        onClick = { ref?.let(onCita) },
        enabled = ref != null,
        color = Color.Transparent,
        modifier = Modifier.padding(top = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(Res.drawable.ic_cancionero),
                contentDescription = null,
                tint = if (ref != null) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(10.dp))
            val enlace = MaterialTheme.colorScheme.primary
            Text(
                buildAnnotatedString {
                    val tramo = ref?.label.orEmpty()
                    val donde = if (tramo.isEmpty()) -1 else texto.indexOf(tramo)
                    if (donde < 0) {
                        append(texto)
                    } else {
                        append(texto.substring(0, donde))
                        withStyle(
                            SpanStyle(color = enlace, fontWeight = FontWeight.SemiBold),
                        ) { append(tramo) }
                        append(texto.substring(donde + tramo.length))
                    }
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Una referencia (lmd, th, rr…) escrita como texto: la abreviatura en azul, igual que
 * las citas bíblicas, y el nombre de la publicación en cursiva tenue. Abre el extracto.
 */
@Composable
private fun Referencia(ref: MeetingRef, onClick: () -> Unit) {
    val enlace = MaterialTheme.colorScheme.primary
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = enlace)) { append(ref.label) }
            if (ref.pub.isNotEmpty()) {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append("  ${ref.pub}") }
            }
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
    )
}

/** Lo que necesitan los textos para enlazar sus citas bíblicas con la Biblia. */
private data class ContextoDeCitas(
    val indice: Map<String, Pair<Int, Int>>,
    val onVersiculo: (libro: Int, capitulo: Int, versiculo: Int) -> Unit,
)

/** Lee y guarda los comentarios de preparación (clave: semana y pregunta). */
private class Notas(
    private val leerClave: (String) -> String?,
    private val guardarClave: (String, String?) -> Unit,
) {
    fun leer(pregunta: String): String = leerClave(clave(pregunta)).orEmpty()

    fun guardar(pregunta: String, texto: String) =
        guardarClave(clave(pregunta), texto.trim().ifEmpty { null })

    fun leerVarias(pregunta: String): List<String> =
        ListaDeNotas.leer(guardado = leerClave(claveLista(pregunta)), suelta = leerClave(clave(pregunta)))

    fun guardarVarias(pregunta: String, notas: List<String>) {
        guardarClave(claveLista(pregunta), ListaDeNotas.escribir(notas))
        guardarClave(clave(pregunta), null)
    }

    private fun clave(pregunta: String) = "${pregunta.hashCode()}"
    private fun claveLista(pregunta: String) = "${clave(pregunta)}_lista"
}

private val LocalNotas = compositionLocalOf { Notas({ null }, { _, _ -> }) }

@Composable
private fun recordarNotas(vm: ReunionesViewModel, prefijo: String): Notas = remember(prefijo) {
    val prefs = vm.entorno.preferencias
    Notas(
        leerClave = { clave -> prefs.leerTexto("${prefijo}_$clave") },
        guardarClave = { clave, texto -> prefs.guardarTexto("${prefijo}_$clave", texto) },
    )
}

private val LocalContextoDeCitas = compositionLocalOf { ContextoDeCitas(emptyMap()) { _, _, _ -> } }

/**
 * Un texto cuyas citas bíblicas escritas («Eze 9:4») salen en el color primario
 * y al tocarlas abren el pasaje en la pestaña Biblia, como en el texto diario.
 */
@Composable
private fun TextoConCitas(
    texto: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
) {
    val contexto = LocalContextoDeCitas.current
    val tramos = remember(texto, contexto.indice) { CitasEnTexto.detectar(texto, contexto.indice) }
    if (tramos.isEmpty()) {
        Text(texto, style = style, color = color, fontWeight = fontWeight, modifier = modifier)
        return
    }
    val alTocar = rememberUpdatedState(contexto.onVersiculo)
    val enlace = MaterialTheme.colorScheme.primary
    val anotado = remember(texto, tramos, enlace) {
        buildAnnotatedString {
            append(texto)
            for (t in tramos) {
                addLink(
                    LinkAnnotation.Clickable(
                        tag = "cita",
                        styles = TextLinkStyles(style = SpanStyle(color = enlace)),
                        linkInteractionListener = { alTocar.value(t.libro, t.capitulo, t.versiculo) },
                    ),
                    t.inicio,
                    t.fin,
                )
            }
        }
    }
    Text(anotado, style = style, color = color, fontWeight = fontWeight, modifier = modifier)
}

/** El número del cántico si la cita es una canción («Canción 119» → 119). */
private fun numeroDeCancion(etiqueta: String): String? =
    Regex("(?iu)^(canci[oó]n|song|can[çc][oó])\\s*(\\d+)").find(etiqueta)?.groupValues?.get(2)

/**
 * El diálogo con el extracto de la cita. Para un cántico, la maqueta del
 * cancionero: número y título centrados, el nombre del cancionero en
 * mayúsculas pequeñas, un filete y la letra centrada verso a verso.
 */
@Composable
private fun DialogoCita(cita: CitaAbierta, onCerrar: () -> Unit, onReintentar: () -> Unit) {
    val numero = numeroDeCancion(cita.ref.label)
    val titulo = cita.extracto?.title?.ifEmpty { cita.ref.label } ?: cita.ref.label
    // Mientras no hay extracto el título es la propia etiqueta («Canción 162»):
    // anteponerle el número lo duplicaría.
    val tituloConNumero = numero != null && !titulo.equals(cita.ref.label, ignoreCase = true)
    val pub = cita.extracto?.pub.orEmpty().ifEmpty { cita.ref.pub }
    AlertDialog(
        onDismissRequest = onCerrar,
        confirmButton = { TextButton(onClick = onCerrar) { Text(T.cerrar) } },
        dismissButton = if (cita.error != null) {
            { TextButton(onClick = onReintentar) { Text(T.reintentar) } }
        } else {
            null
        },
        title = {
            if (numero == null) {
                Column {
                    Text(
                        titulo,
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = Literata,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (pub.isNotEmpty()) {
                        Text(
                            pub,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        painterResource(Res.drawable.ic_cancionero),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    if (pub.isNotEmpty()) {
                        Text(
                            pub.uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    // «119 · Necesitamos una fe fuerte», con el número en el color primario.
                    val primario = MaterialTheme.colorScheme.primary
                    Text(
                        buildAnnotatedString {
                            if (tituloConNumero) {
                                withStyle(SpanStyle(color = primario)) { append(numero) }
                                append("  ")
                            }
                            append(titulo)
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = Literata,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Box(
                        Modifier
                            .padding(top = 12.dp)
                            .size(width = 56.dp, height = 2.dp)
                            .background(primario, RoundedCornerShape(1.dp)),
                    )
                }
            }
        },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = if (numero == null) Alignment.Start else Alignment.CenterHorizontally,
            ) {
                when {
                    cita.cargando -> Box(
                        Modifier.fillMaxWidth().padding(vertical = 30.dp),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator() }

                    cita.error != null -> Text(
                        cita.error,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    numero == null -> cita.extracto?.paragraphs?.forEach { parrafo ->
                        TextoConCitas(
                            parrafo,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                    }

                    else -> cita.extracto?.paragraphs?.forEach { verso ->
                        val esMarca = Regex("^\\([^)]+\\)\$").matches(verso)
                        val nuevaEstrofa = Regex("^\\d+\\.").containsMatchIn(verso)
                        Text(
                            if (esMarca) verso.trim('(', ')').uppercase() else verso,
                            style = if (esMarca) {
                                MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp)
                            } else {
                                MaterialTheme.typography.bodyLarge
                            },
                            color = if (esMarca) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = if (esMarca || nuevaEstrofa) 16.dp else 3.dp),
                        )
                    }
                }
            }
        },
        modifier = Modifier.widthIn(max = 680.dp),
    )
}

// ───────────────────────── El estudio de La Atalaya ─────────────────────────

@Composable
private fun PantallaAtalaya(semana: MeetingsWeek, onVolver: () -> Unit, onCita: (MeetingRef) -> Unit) {
    BotonVolver(onVolver)
    val estudio: WatchtowerStudy? = semana.wt
    if (estudio == null) {
        Text(
            T.semanaNoDisponible,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
        return
    }
    Text(
        estudio.title,
        style = MaterialTheme.typography.headlineMedium,
        fontFamily = Literata,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
    )
    if (estudio.theme.isNotEmpty()) {
        TextoConCitas(
            estudio.theme,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        )
    }
    if (estudio.song.isNotEmpty()) {
        Row(
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        ) {
            FilaDeCancion(texto = estudio.song, ref = estudio.songRef, onCita = onCita)
        }
    }
    agrupar(estudio.body).forEach { (seccion, partes) ->
        if (seccion == null) {
            partes.forEach { parte -> ParteDeArticulo(parte) }
            return@forEach
        }
        SeccionPlegable(
            titulo = seccion.text,
            color = GRANATE,
            contador = T.entradasN(partes.count { it.type != "pregunta" }),
        ) {
            partes.forEach { parte -> ParteDeArticulo(parte) }
        }
    }
}

@Composable
private fun ParteDeArticulo(parte: MeetingPart) {
    when (parte.type) {
        "pregunta" -> TextoConCitas(
            parte.text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = GRANATE,
            modifier = Modifier.padding(top = 16.dp),
        )

        "imagen" -> Ilustracion(parte.image, parte.imageCaption)

        else -> TextoConCitas(
            parte.text,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** Una ilustración al ancho de la columna, con su pie; al tocarla se amplía. */
@Composable
private fun Ilustracion(imagen: String, pie: String, modifier: Modifier = Modifier) {
    var ampliada by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth().padding(top = 16.dp)) {
        AsyncImage(
            model = imagen,
            contentDescription = pie.ifEmpty { null },
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { ampliada = true },
        )
        if (pie.isNotEmpty()) {
            Text(
                pie,
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }

    if (ampliada) {
        VisorDeIlustracion(imagen, pie) { ampliada = false }
    }
}

/**
 * Visor de ilustración a pantalla completa: fondo oscurecido, la imagen entera
 * con su pie y una cruz; entra y sale con un fundido suave. Se cierra tocando
 * en cualquier parte.
 */
@Composable
private fun VisorDeIlustracion(imagen: String, pie: String, onCerrar: () -> Unit) {
    // El fundido se lleva a mano: visible pasa a true nada más abrirse y a false
    // al cerrar, esperando a que acabe la animación antes de quitar el diálogo.
    var visible by remember { mutableStateOf(false) }
    val alcance = rememberCoroutineScope()
    val cerrar: () -> Unit = {
        visible = false
        alcance.launch {
            delay(150)
            onCerrar()
        }
    }
    LaunchedEffect(Unit) { visible = true }
    Dialog(onDismissRequest = cerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(170)) + scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.9f),
            exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.94f),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .pointerInput(Unit) { detectTapGestures { cerrar() } }
                    .padding(28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AsyncImage(
                        model = imagen,
                        contentDescription = pie.ifEmpty { null },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.weight(1f, fill = false).fillMaxWidth().clip(RoundedCornerShape(16.dp)),
                    )
                    if (pie.isNotEmpty()) {
                        Text(
                            pie,
                            style = MaterialTheme.typography.bodyLarge,
                            fontStyle = FontStyle.Italic,
                            color = Color.White.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 14.dp),
                        )
                    }
                }
                IconButton(
                    onClick = cerrar,
                    modifier = Modifier.align(Alignment.TopEnd).size(44.dp),
                ) {
                    Icon(
                        painterResource(Res.drawable.ic_cerrar),
                        contentDescription = T.cerrar,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

// ───────────────────────── El esqueleto ─────────────────────────

@Composable
private fun SemanaEsqueleto() {
    val pulso = rememberPulso()
    Esqueleto(Modifier.padding(top = 14.dp).fillMaxWidth().height(150.dp), pulso, radio = 18.dp)
    Esqueleto(Modifier.padding(top = 14.dp).fillMaxWidth().height(150.dp), pulso, radio = 18.dp)
}
