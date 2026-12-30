package es.frank.jwtablet.reuniones

import jw_app_windows.desktop.generated.resources.ic_cerrar
import androidx.compose.runtime.derivedStateOf
import es.frank.jwtablet.ui.porTramos
import es.frank.jwtablet.data.FechaDeEntrada
import androidx.compose.ui.text.style.TextOverflow
import es.frank.jwtablet.ui.ALTO_DE_BARRA
import es.frank.jwtablet.ui.BarraAzul
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import es.frank.jwtablet.ui.ventanaDe
import es.frank.jwtablet.ui.seccion
import es.frank.jwtablet.ui.recordarSeccion
import es.frank.jwtablet.ui.recordarCentrador
import es.frank.jwtablet.ui.LocalCentrador
import es.frank.jwtablet.ui.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import es.frank.jwtablet.citas.ConBurbuja
import es.frank.jwtablet.citas.LoCitado
import es.frank.jwtablet.citas.TextoConBurbuja
import es.frank.jwtablet.citas.burbujaDe
import es.frank.jwtablet.ui.Ampliable
import es.frank.jwtablet.ui.LocalVisor
import androidx.compose.ui.graphics.painter.Painter
import es.frank.jwtablet.data.ListaDeNotas
import es.frank.jwtablet.ui.Plegable
import es.frank.jwtablet.ui.giroAlPlegar
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.delay
import androidx.compose.runtime.saveable.rememberSaveable
import es.frank.jwtablet.ui.clickable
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
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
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
import jw_app_windows.desktop.generated.resources.ic_anadir
import jw_app_windows.desktop.generated.resources.ic_anterior
import jw_app_windows.desktop.generated.resources.ic_atras
import jw_app_windows.desktop.generated.resources.ic_cancionero
import jw_app_windows.desktop.generated.resources.ic_estudio
import jw_app_windows.desktop.generated.resources.ic_gema
import jw_app_windows.desktop.generated.resources.ic_libro
import jw_app_windows.desktop.generated.resources.ic_lista
import jw_app_windows.desktop.generated.resources.ic_ovejas
import jw_app_windows.desktop.generated.resources.ic_papelera
import jw_app_windows.desktop.generated.resources.ic_siguiente
import jw_app_windows.desktop.generated.resources.ic_trigo
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Stable
import es.frank.jwtablet.citas.Portada
import es.frank.jwtablet.data.LibroDeEstudio
import es.frank.jwtablet.data.VideoItem
import es.frank.jwtablet.data.WolEntry
import es.frank.jwtablet.video.TarjetaDeVideo
import es.frank.jwtablet.data.CitasEnTexto
import es.frank.jwtablet.data.MeetingPart
import es.frank.jwtablet.data.MeetingRef
import es.frank.jwtablet.data.MeetingsWeek
import es.frank.jwtablet.data.CitaEnTexto
import es.frank.jwtablet.data.SeccionCitada
import es.frank.jwtablet.data.TextosDeReunion
import es.frank.jwtablet.data.WatchtowerStudy
import es.frank.jwtablet.ui.Esqueleto
import es.frank.jwtablet.ui.Literata
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.ui.ConLetraElegida
import es.frank.jwtablet.ui.LocalOscuro
import es.frank.jwtablet.ui.anunciaPlegado
import androidx.compose.ui.unit.Dp
import es.frank.jwtablet.ui.rememberPulso
import java.time.LocalDate

/** Los tonos de los tres bloques de Vida y Ministerio, como en jw.org pero apagados. */
private val TESOROS @Composable get() = segunElTema(Color(0xFF2F7378), Color(0xFF7CC0C4))
private val MAESTROS @Composable get() = segunElTema(Color(0xFF9A7B23), Color(0xFFD9BC68))
private val VIDA_CRISTIANA @Composable get() = segunElTema(Color(0xFFA14B3C), Color(0xFFE29B8C))
private val GRANATE @Composable get() = segunElTema(Color(0xFF7D5A28), Color(0xFFD9B27A))

@Composable
private fun segunElTema(claro: Color, oscuro: Color) = if (LocalOscuro.current) oscuro else claro

/** El icono sobre el cuadrado del color del bloque, que en el tema oscuro es claro. */
@Composable
internal fun sobreElBloque(): Color = if (LocalOscuro.current) MaterialTheme.colorScheme.background else Color.White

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
    onAbrirLibro: (capitulos: List<WolEntry>, elegido: Int) -> Unit = { _, _ -> },
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    BackHandler(enabled = ui.pantalla != null) { vm.atras() }
    val abrirVersiculo by rememberUpdatedState(onAbrirVersiculo)
    // Recordado: si cambiara en cada recomposición, todos los textos con citas se repetirían.
    val contextoDeCitas = remember(ui.indiceCitas) {
        ContextoDeCitas(ui.indiceCitas, { libro, capitulo, versiculo -> abrirVersiculo(libro, capitulo, versiculo) })
    }

    val centrador = recordarCentrador(vm.scroll)
    val abrirLibro by rememberUpdatedState(onAbrirLibro)

    CompositionLocalProvider(
        LocalContextoDeCitas provides contextoDeCitas,
        LocalNotas provides recordarNotas(vm = vm, prefijo = "nota_reu_${ui.lunes}"),
        LocalCentrador provides centrador,
    ) {
    Column(Modifier.fillMaxSize()) {
    BarraDeReuniones(ui, vm)
    ConBarraDerecha(
        vm = vm,
        activa = ui.pantalla == ReunionesViewModel.VIDA_Y_MINISTERIO,
        onAbrirVersiculo = contextoDeCitas.onVersiculo,
    ) { anchoDeLectura ->
    Column(
        Modifier
            .fillMaxSize()
            .ventanaDe(centrador)
            .verticalScroll(vm.scroll)
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // La portada no es para leer de corrido: aprovecha el ancho para sus dos tarjetas.
        Column(Modifier.widthIn(max = if (ui.pantalla == null) ANCHO_DE_PORTADA else anchoDeLectura)) {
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

                semana == null -> SemanaEsqueleto(enPortada = ui.pantalla == null)

                ui.pantalla == ReunionesViewModel.VIDA_Y_MINISTERIO -> ConLetraElegida {
                    Column { PantallaVidaYMinisterio(semana, vm, onAbrirLibro = { libros, i -> abrirLibro(libros, i) }) }
                }

                ui.pantalla == ReunionesViewModel.ATALAYA -> ConLetraElegida {
                    Column { PantallaAtalaya(semana, deGolpe = { vm.scroll.value > 0 }, onCita = vm::abrirCita) }
                }

                else -> Portada(
                    semana = semana,
                    lunes = ui.lunes,
                    onVidaYMinisterio = { vm.abrir(ReunionesViewModel.VIDA_Y_MINISTERIO) },
                    onAtalaya = { vm.abrir(ReunionesViewModel.ATALAYA) },
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }
    }
    }

    ui.cita?.let { cita ->
        DialogoCita(cita, onCerrar = vm::cerrarCita, onReintentar = { vm.abrirCita(cita.ref) })
    }
    }
}

/** La semana, las flechas para cambiarla y, dentro de una reunión, cómo se vuelve. */
@Composable
private fun BarraDeReuniones(ui: ReunionesUi, vm: ReunionesViewModel) {
    val enPrograma = ui.pantalla == ReunionesViewModel.VIDA_Y_MINISTERIO
    val panel = vm.panel.collectAsStateWithLifecycle()
    val panelAbierto by remember { derivedStateOf { panel.value.abierto } }
    BarraAzul {
        BoxWithConstraints(contentAlignment = Alignment.Center) {
            val holgada = maxWidth >= ANCHO_CON_BARRA_AL_LADO
            val estrecha = maxWidth < 600.dp
            Row(
                Modifier
                    .widthIn(max = ANCHO_DE_PORTADA + 56.dp)
                    .fillMaxWidth()
                    .heightIn(min = ALTO_DE_BARRA)
                    .padding(start = if (ui.pantalla == null) 28.dp else 8.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (ui.pantalla != null) {
                    IconButton(onClick = vm::volver) {
                        Icon(painterResource(Res.drawable.ic_atras), contentDescription = T.volverA(T.reuniones))
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Column(Modifier.weight(1f).padding(vertical = 7.dp)) {
                    // En grande, lo que se está viendo; en pequeño, de cuándo es: el día de la
                    // reunión si se ha elegido en Ajustes, y si no la semana. En la portada lo que
                    // se está viendo es eso mismo.
                    val vistas = when {
                        enPrograma -> listOf(Reunion.VIDA_Y_MINISTERIO)
                        ui.pantalla != null -> listOf(Reunion.ATALAYA)
                        else -> Reunion.entries
                    }
                    val semana = T.diasDeReunion(vistas.mapNotNull { DiasDeReunion.fecha(it, ui.lunes) }, corta = estrecha)
                        ?: ui.semana?.week?.let(FechaDeEntrada::sinAnio)
                    val reunion = (if (enPrograma) ui.semana?.vmTitle else if (ui.pantalla != null) ui.semana?.wtTitle else null)
                        ?.ifEmpty { null }
                    if (semana != null) {
                        Text(
                            if (reunion != null) semana else T.reuniones,
                            // En un móvil, más junto: «28 de diciembre a 3 de enero» tiene que caber.
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = if (estrecha) 12.5.sp else 14.sp,
                                letterSpacing = if (estrecha) 0.sp else 1.5.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = reunion ?: semana ?: T.reuniones,
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = Literata,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (enPrograma && holgada) {
                    TextButton(onClick = vm::alternarPanel) {
                        // Con la barra abierta, este es su título y aquí mismo se cierra.
                        Icon(
                            painterResource(if (panelAbierto) Res.drawable.ic_cerrar else Res.drawable.ic_lista),
                            contentDescription = if (panelAbierto) T.cerrar else null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(T.textosYReferencias)
                    }
                } else if (enPrograma) {
                    IconButton(onClick = vm::alternarPanel) {
                        Icon(painterResource(Res.drawable.ic_lista), contentDescription = T.textosYReferencias)
                    }
                }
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
        }
    }
}

// ───────────────────────── La portada ─────────────────────────

/** Lo más ancha que se pone la portada, con sus dos tarjetas lado a lado. */
private val ANCHO_DE_PORTADA = 1120.dp

/**
 * Las dos tarjetas: lado a lado en horizontal, una sobre otra en vertical. Las imágenes toman
 * el alto que deja libre lo demás, para que la semana entera se vea sin desplazar.
 */
@Composable
private fun TarjetasDePortada(tarjeta: @Composable (deLaAtalaya: Boolean, altoImagen: Dp, modifier: Modifier) -> Unit) {
    val ventana = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.let { it.width.toDp() to it.height.toDp() } }
    val (ancho, alto) = ventana
    if (ancho > alto && ancho >= 640.dp) {
        val altoImagen = minOf((minOf(ancho - 56.dp, ANCHO_DE_PORTADA) - 16.dp) / 2 * PROPORCION, alto - 420.dp).coerceAtLeast(110.dp)
        Row(
            Modifier.fillMaxWidth().padding(top = 14.dp).height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            tarjeta(false, altoImagen, Modifier.weight(1f).fillMaxHeight())
            tarjeta(true, altoImagen, Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        val altoImagen = minOf((ancho - 56.dp) * PROPORCION, (alto - 590.dp) / 2).coerceAtLeast(140.dp)
        tarjeta(false, altoImagen, Modifier.fillMaxWidth().padding(top = 14.dp))
        tarjeta(true, altoImagen, Modifier.fillMaxWidth().padding(top = 14.dp))
    }
}

private const val PROPORCION = 9f / 16f

@Composable
private fun Portada(
    semana: MeetingsWeek,
    lunes: LocalDate,
    onVidaYMinisterio: () -> Unit,
    onAtalaya: () -> Unit,
) {
    TarjetasDePortada { deLaAtalaya, altoImagen, modifier ->
        if (deLaAtalaya) {
            val estudio = semana.wt
            val imagen = remember(estudio) { estudio?.body?.firstOrNull { it.type == "imagen" }?.image.orEmpty() }
            TarjetaPortada(imagen, altoImagen, GRANATE, onAtalaya, modifier) {
                TituloApartado(semana.wtTitle, GRANATE)
                DiaDePortada(Reunion.ATALAYA, lunes)
                if (estudio == null) {
                    Text(
                        T.semanaNoDisponible,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    TituloDePortada(estudio.title)
                    if (estudio.theme.isNotEmpty()) LineaDePortada(estudio.theme, FontStyle.Italic)
                }
            }
        } else {
            // La imagen es del primer discurso de Tesoros: su título la acompaña.
            val discurso = remember(semana) { semana.vm.firstOrNull { it.type == "punto" } }
            val imagen = remember(semana) { semana.vm.firstOrNull { it.image.isNotEmpty() }?.image.orEmpty() }
            TarjetaPortada(imagen, altoImagen, TESOROS, onVidaYMinisterio, modifier) {
                TituloApartado(semana.vmTitle, TESOROS)
                DiaDePortada(Reunion.VIDA_Y_MINISTERIO, lunes)
                if (semana.reading.isNotEmpty()) TituloDePortada(semana.reading)
                discurso?.let { LineaDePortada(it.text.replace(NUMERO_DE_PUNTO, "")) }
                semana.vm.firstOrNull { it.type == "cancion" }?.let { FilaConIcono(Res.drawable.ic_cancionero, it.text) }
            }
        }
    }
}

private val NUMERO_DE_PUNTO = Regex("^\\d+\\. ")

/** «Martes 29 de diciembre», si se ha elegido en Ajustes el día de esa reunión. */
@Composable
private fun DiaDePortada(reunion: Reunion, lunes: LocalDate) {
    val fecha = DiasDeReunion.fecha(reunion, lunes) ?: return
    Text(
        T.fechaLarga(fecha),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 6.dp),
    )
}

@Composable
private fun TituloDePortada(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
        fontFamily = Literata,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun LineaDePortada(texto: String, estilo: FontStyle = FontStyle.Normal) {
    Text(
        texto,
        style = MaterialTheme.typography.bodyMedium,
        fontStyle = estilo,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp),
    )
}

@Composable
private fun TarjetaPortada(
    imagen: String,
    altoImagen: Dp,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Sin conexión, o si esa semana no trae ninguna, la tarjeta se queda en su texto.
    var fallo by remember(imagen) { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier,
    ) {
        Column {
            if (imagen.isNotEmpty() && !fallo) {
                AsyncImage(
                    model = imagen,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onError = { fallo = true },
                    modifier = Modifier.fillMaxWidth().height(altoImagen).background(color.copy(alpha = 0.10f)),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.weight(1f).padding(start = 22.dp, top = 16.dp, bottom = 18.dp),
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
    val seccion = recordarSeccion()
    // La sección entera va encapsulada en una tarjeta con un velo de su color;
    // dentro, la cabecera como en la Guía de actividades impresa: icono
    // cuadrado, título en mayúsculas a la izquierda y una regla del color.
    Surface(
        color = color.copy(alpha = 0.05f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 18.dp).seccion(seccion),
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Surface(
                onClick = { abierta = !abierta },
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth().anunciaPlegado(abierta),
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
                                    tint = sobreElBloque(),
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
            Plegable(abierta, Modifier.fillMaxWidth(), seccion, contenido = contenido)
        }
    }
}

// ───────────────────────── Vida y Ministerio ─────────────────────────

@Composable
private fun PantallaVidaYMinisterio(
    semana: MeetingsWeek,
    vm: ReunionesViewModel,
    onAbrirLibro: (capitulos: List<WolEntry>, elegido: Int) -> Unit,
) {
    val onCita: (MeetingRef) -> Unit = vm::abrirCita
    val abrirLibro by rememberUpdatedState(onAbrirLibro)
    val acciones = remember(vm) { AccionesDelPrograma(vm) { libros, i -> abrirLibro(libros, i) } }
    if (semana.reading.isNotEmpty()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
            Icon(
                painterResource(Res.drawable.ic_libro),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(10.dp))
            CitasDeSeccion(vm, SeccionCitada.LECTURA) {
                TextoConCitas(
                    semana.reading,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    var bloque = -1
    // Agrupar recorre todas las partes y aloca listas: una vez por semana, no por recomposición.
    val grupos = remember(semana) { TextosDeReunion.agrupar(semana.vm) }
    val listas = porTramos(semana, semana.vm.size, primeras = 3, cada = 1) { vm.scroll.value > 0 }
    var antes = 0
    grupos.forEachIndexed { i, (seccion, partes) ->
        val visibles = (listas - antes).coerceIn(0, partes.size)
        antes += partes.size + if (seccion == null) 0 else 1
        if (seccion == null) {
            val onReferencia = remember(vm) { { ref: MeetingRef -> vm.verReferencia(SeccionCitada.LECTURA, ref) } }
            CitasDeSeccion(vm, SeccionCitada.LECTURA) {
                repeat(visibles) {
                    ParteSuelta(partes[it], MaterialTheme.colorScheme.onSurface, onCita, onReferencia, acciones)
                }
            }
            return@forEachIndexed
        }
        bloque += 1
        if (visibles == 0 && partes.isNotEmpty()) return@forEachIndexed
        val color = tonoDeBloque(bloque)
        val onReferencia = remember(vm, i) { { ref: MeetingRef -> vm.verReferencia(i, ref) } }
        SeccionPlegable(
            titulo = seccion.text,
            color = color,
            contador = T.entradasN(partes.size),
            icono = iconoDeBloque(bloque),
        ) {
            CitasDeSeccion(vm, i) {
                repeat(visibles) { ParteSuelta(partes[it], color, onCita, onReferencia, acciones) }
            }
        }
    }
}

/** Dentro, tocar un texto bíblico abre la barra derecha por la sección [indice], no la Biblia. */
@Composable
private fun CitasDeSeccion(vm: ReunionesViewModel, indice: Int, contenido: @Composable () -> Unit) {
    val base = LocalContextoDeCitas.current
    val propio = remember(base, vm, indice) {
        base.copy(onTexto = { cita, etiqueta -> vm.verTexto(indice, cita, etiqueta) })
    }
    CompositionLocalProvider(LocalContextoDeCitas provides propio, content = contenido)
}

/**
 * Cada bloque tiñe sus puntos: Tesoros en verde azulado, Maestros en dorado y
 * Nuestra Vida Cristiana en rojo, como la Guía de actividades.
 */
@Composable
internal fun tonoDeBloque(bloque: Int): Color = when (bloque) {
    0 -> TESOROS
    1 -> MAESTROS
    2 -> VIDA_CRISTIANA
    else -> MaterialTheme.colorScheme.primary
}

/** El icono de cada bloque, como en la web: gema, espiga y oveja. */
internal fun iconoDeBloque(bloque: Int): DrawableResource? = when (bloque) {
    0 -> Res.drawable.ic_gema
    1 -> Res.drawable.ic_trigo
    2 -> Res.drawable.ic_ovejas
    else -> null
}

/** Un punto o canción del programa, con su duración, párrafos, citas e ilustración. */
@Composable
private fun ParteSuelta(
    parte: MeetingPart,
    color: Color,
    onCita: (MeetingRef) -> Unit,
    onReferencia: (MeetingRef) -> Unit,
    acciones: AccionesDelPrograma,
) {
    if (parte.type == "cancion") {
        FilaDeCancion(
            texto = if (parte.detail.isEmpty()) parte.text else "${parte.text} (${parte.detail})",
            ref = parte.refs.firstOrNull(),
            onCita = onCita,
        )
        return
    }
    val libro = remember(parte) { LibroDeEstudio.de(parte) }
    if (libro != null) {
        TituloDeParte(parte, color)
        Column(Modifier.barraLateral(color)) { TarjetaDeLibro(libro, onCita, acciones) }
        return
    }
    // La ilustración va encima del título, como en el cuaderno; pero en pantalla
    // ancha (tablet horizontal, PC) iría al ancho entero y se comería media
    // pantalla de alto, así que ahí se pone a la derecha del texto, como en una
    // revista. Solo las partes con imagen miden su ancho.
    if (parte.image.isNotEmpty()) {
        BoxWithConstraints {
            if (maxWidth >= 640.dp) {
                // El título cruza todo el ancho; debajo, los párrafos a la izquierda
                // con la ilustración a la derecha; y las referencias al final, otra
                // vez a todo el ancho, para que quepan en una sola línea.
                Column {
                    TituloDeParte(parte, color)
                    Column(Modifier.barraLateral(color)) {
                        Row {
                            Column(Modifier.weight(0.58f)) { CuerpoDeParte(parte, color, onReferencia, acciones) }
                            Spacer(Modifier.width(24.dp))
                            Ilustracion(parte.image, parte.imageCaption, Modifier.weight(0.42f))
                        }
                        ReferenciasDeParte(parte, onReferencia)
                    }
                }
            } else {
                Column {
                    Ilustracion(parte.image, parte.imageCaption)
                    TituloYCuerpo(parte, color, onReferencia, acciones)
                }
            }
        }
        return
    }
    TituloYCuerpo(parte, color, onReferencia, acciones)
}

/** El título del punto y, recogidos por la barrita, sus párrafos y sus referencias. */
@Composable
private fun TituloYCuerpo(
    parte: MeetingPart,
    color: Color,
    onCita: (MeetingRef) -> Unit,
    acciones: AccionesDelPrograma,
) {
    TituloDeParte(parte, color)
    if (parte.body.isEmpty() && parte.refs.isEmpty()) return
    Column(Modifier.barraLateral(color)) {
        CuerpoDeParte(parte, color, onCita, acciones)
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

/** Lo que se puede hacer desde un punto del programa además de abrir sus citas. */
@Stable
private class AccionesDelPrograma(
    private val vm: ReunionesViewModel,
    val abrirLibro: (capitulos: List<WolEntry>, elegido: Int) -> Unit,
) {
    val videoListo: (String) -> VideoItem? = vm::videoListo
    val traerVideo: suspend (String) -> VideoItem? = vm::video
}

/**
 * Los párrafos del punto, con cada vídeo debajo del que lo pide. Las preguntas se separan
 * del resto: su marca del color del bloque, la letra más firme y debajo su comentario de
 * preparación. «¿Qué perlas espirituales has encontrado…?» admite varios comentarios.
 */
@Composable
private fun CuerpoDeParte(
    parte: MeetingPart,
    color: Color,
    onReferencia: (MeetingRef) -> Unit,
    acciones: AccionesDelPrograma,
) {
    // Un servidor sin actualizar no dice cuáles son preguntas: en las perlas lo son todas.
    val sonPerlas = hablaDePerlas(parte.text)
    parte.body.forEachIndexed { i, parrafo ->
        val esPregunta = i in parte.questions || (parte.questions.isEmpty() && sonPerlas)
        if (esPregunta) {
            Row(Modifier.padding(start = 14.dp, top = 18.dp)) {
                Box(Modifier.padding(top = 9.dp, end = 12.dp).size(8.dp).background(color, CircleShape))
                TextoConCitas(
                    parrafo,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    referencias = parte.refs,
                    onReferencia = onReferencia,
                )
            }
            Column(Modifier.padding(start = 20.dp)) {
                if (sonPerlas && i == parte.body.lastIndex && hablaDePerlas(parrafo)) {
                    NotasDePerlas(parrafo)
                } else {
                    NotaDePreparacion(parrafo)
                }
            }
        } else {
            TextoConCitas(
                parrafo,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(start = 14.dp, top = 8.dp),
                referencias = parte.refs,
                onReferencia = onReferencia,
            )
        }
        parte.videos.forEach { video ->
            if (video.at == i) {
                TarjetaDeVideo(
                    video.key,
                    acciones.videoListo,
                    acciones.traerVideo,
                    Modifier.padding(start = 14.dp, top = 12.dp, bottom = 4.dp),
                )
            }
        }
    }
}

/**
 * El libro que se estudia: su portada, su nombre y el capítulo que toca, que se abre en la
 * Biblioteca al tocarlo. Si tocan varios, cada uno en su línea.
 */
@Composable
private fun TarjetaDeLibro(libro: LibroDeEstudio, onCita: (MeetingRef) -> Unit, acciones: AccionesDelPrograma) {
    val entradas = remember(libro) { libro.capitulos.map { WolEntry(it.nombre, path = it.ref.doc) } }
    // Un servidor sin actualizar no dice qué documento es: se abre el extracto, como antes.
    val abrir: (Int) -> Unit = { i ->
        if (entradas.all { it.path.isNotEmpty() }) acciones.abrirLibro(entradas, i) else onCita(libro.capitulos[i].ref)
    }
    val unico = libro.capitulos.singleOrNull()
    val forma = RoundedCornerShape(14.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(start = 14.dp, top = 10.dp)
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .clip(forma)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .then(if (unico != null) Modifier.clickable { abrir(0) } else Modifier)
            .padding(12.dp),
    ) {
        Portada(libro.etiqueta, libro.titulo, Modifier.size(width = 57.dp, height = 75.dp))
        Column(Modifier.weight(1f).padding(start = 16.dp)) {
            Text(
                libro.titulo,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = Literata,
                fontWeight = FontWeight.SemiBold,
            )
            libro.capitulos.forEachIndexed { i, capitulo ->
                Text(
                    capitulo.nombre,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(top = if (unico != null) 2.dp else 0.dp)
                        .then(
                            if (unico != null) Modifier
                            else Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { abrir(i) }
                                .padding(vertical = 10.dp),
                        ),
                )
            }
        }
        if (unico != null) {
            Icon(
                painterResource(Res.drawable.ic_siguiente),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp).size(20.dp),
            )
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
 * guardado queda en su tarjeta, que se edita tocándola y se elimina con la papelera.
 */
@Composable
private fun NotaDePreparacion(pregunta: String, sangria: Dp = 14.dp) {
    val notas = LocalNotas.current
    var texto by remember(pregunta, notas) { mutableStateOf(notas.leer(pregunta)) }
    var editando by rememberSaveable(pregunta) { mutableStateOf(false) }
    val borrador = rememberSaveable(pregunta) { mutableStateOf("") }
    var eliminado by remember(pregunta, notas) { mutableStateOf<String?>(null) }
    val guardar: (String) -> Unit = {
        notas.guardar(pregunta, it)
        texto = it.trim()
        editando = false
        eliminado = null
    }
    val editar = {
        borrador.value = texto
        editando = true
    }
    AlSalir { if (editando) guardar(borrador.value.ifBlank { texto }) }
    Column(Modifier.padding(start = sangria)) {
        val quitado = eliminado
        when {
            editando -> CampoDeNota(borrador, texto, guardar)
            texto.isNotBlank() -> TarjetaDeNota(
                texto,
                onEditar = editar,
                onEliminar = {
                    val antes = texto
                    guardar("")
                    eliminado = antes
                },
            )
            quitado != null -> AvisoDeEliminado(onDeshacer = { guardar(quitado) }, onOlvidar = { eliminado = null })
            else -> BotonDeNota(painterResource(Res.drawable.ic_estudio), editar)
        }
    }
}

/**
 * Varios comentarios independientes bajo una misma pregunta: cada uno en su tarjeta
 * y, al final, un «+» que añade otro.
 */
@Composable
private fun NotasDePerlas(pregunta: String) {
    val notas = LocalNotas.current
    var lista by remember(pregunta, notas) { mutableStateOf(notas.leerVarias(pregunta)) }
    // La posición que se está editando; la siguiente a la última es un comentario nuevo.
    var editando by rememberSaveable(pregunta) { mutableStateOf<Int?>(null) }
    val borrador = rememberSaveable(pregunta) { mutableStateOf("") }
    // El último eliminado y el sitio que ocupaba, por si se deshace.
    var eliminado by remember(pregunta, notas) { mutableStateOf<Pair<Int, String>?>(null) }
    val poner: (List<String>) -> Unit = { nueva ->
        lista = nueva.map { it.trim() }.filter { it.isNotEmpty() }
        notas.guardarVarias(pregunta, lista)
        eliminado = null
    }
    val guardar: (Int, String) -> Unit = { i, texto ->
        poner(lista.toMutableList().apply { if (i < size) set(i, texto) else add(texto) })
        editando = null
    }
    val editar: (Int) -> Unit = { i ->
        borrador.value = lista.getOrElse(i) { "" }
        editando = i
    }
    AlSalir { editando?.let { i -> guardar(i, borrador.value.ifBlank { lista.getOrElse(i) { "" } }) } }
    Column(Modifier.padding(start = 14.dp)) {
        lista.forEachIndexed { i, texto ->
            if (editando == i) {
                CampoDeNota(borrador, texto) { guardar(i, it) }
            } else {
                TarjetaDeNota(
                    texto,
                    // Con otro campo abierto no se salta, para no perder lo que se está escribiendo.
                    onEditar = { if (editando == null) editar(i) },
                    onEliminar = {
                        poner(lista.filterIndexed { otro, _ -> otro != i })
                        eliminado = i to texto
                        // El campo abierto más abajo sube un puesto con los demás.
                        editando = editando?.let { if (it > i) it - 1 else it }
                    },
                )
            }
        }
        eliminado?.let { (i, texto) ->
            AvisoDeEliminado(
                onDeshacer = {
                    val sitio = i.coerceAtMost(lista.size)
                    editando = editando?.let { if (it >= sitio) it + 1 else it }
                    poner(lista.toMutableList().apply { add(sitio, texto) })
                },
                onOlvidar = { eliminado = null },
            )
        }
        when (editando) {
            null -> BotonDeNota(painterResource(Res.drawable.ic_anadir)) { editar(lista.size) }
            lista.size -> CampoDeNota(borrador, "") { guardar(lista.size, it) }
        }
    }
}

/** Al cambiar de pestaña, de semana o plegar la sección con un comentario a medias, se guarda. */
@Composable
private fun AlSalir(accion: () -> Unit) {
    val actual by rememberUpdatedState(accion)
    DisposableEffect(Unit) { onDispose { actual() } }
}

private val FORMA_DE_NOTA = RoundedCornerShape(12.dp)

/**
 * El campo donde se escribe un comentario, con su «Guardar» dentro. Se abre ya listo
 * para escribir; con atrás se cierra guardando lo escrito, para no perder nada.
 */
@Composable
private fun CampoDeNota(borrador: MutableState<String>, inicial: String, onGuardar: (String) -> Unit) {
    var texto by borrador
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { foco.requestFocus() }
    BackHandler { onGuardar(texto.ifBlank { inicial }) }
    OutlinedTextField(
        value = texto,
        onValueChange = { texto = it },
        placeholder = { Text(T.comentarioPista) },
        textStyle = MaterialTheme.typography.bodyLarge,
        // Dentro del campo: debajo lo taparía el teclado de la tablet.
        trailingIcon = {
            TextButton(onClick = { onGuardar(texto) }, modifier = Modifier.padding(end = 6.dp)) { Text(T.guardar) }
        },
        shape = FORMA_DE_NOTA,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .focusRequester(foco)
            // Intro hace un salto de línea; Ctrl+Intro guarda. Escape también guarda y cierra.
            .onPreviewKeyEvent { evento ->
                val guardar = evento.isCtrlPressed && (evento.key == Key.Enter || evento.key == Key.NumPadEnter)
                if (guardar && evento.type == KeyEventType.KeyDown) onGuardar(texto)
                guardar
            },
    )
}

/** Un comentario guardado, en su tarjeta con contorno: al tocarlo se edita y la papelera lo elimina. */
@Composable
private fun TarjetaDeNota(texto: String, onEditar: () -> Unit, onEliminar: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(FORMA_DE_NOTA)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(1.dp, MaterialTheme.colorScheme.outline, FORMA_DE_NOTA)
            .clickable(onClick = onEditar),
    ) {
        Text(
            texto,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
        )
        IconButton(onClick = onEliminar) {
            Icon(
                painterResource(Res.drawable.ic_papelera),
                contentDescription = T.eliminarComentario,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** «Comentario eliminado · Deshacer», unos segundos en el sitio del comentario. */
@Composable
private fun AvisoDeEliminado(onDeshacer: () -> Unit, onOlvidar: () -> Unit) {
    val olvidar by rememberUpdatedState(onOlvidar)
    LaunchedEffect(Unit) {
        delay(8_000)
        olvidar()
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
        Text(
            T.comentarioEliminado,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onDeshacer) { Text(T.deshacer) }
    }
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
        modifier = Modifier.padding(top = 14.dp).burbujaDe(remember(ref) { ref?.let(LoCitado::Publicacion) }),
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
 * Una referencia (lmd, th, rr…) escrita como texto: el nombre de la publicación y, más
 * pequeña y en azul como las citas bíblicas, la abreviatura. Abre el extracto.
 */
@Composable
private fun Referencia(ref: MeetingRef, onClick: () -> Unit) {
    val enlace = MaterialTheme.colorScheme.primary
    Text(
        buildAnnotatedString {
            if (ref.pub.isNotEmpty()) append("${ref.pub}  ")
            withStyle(SpanStyle(color = enlace, fontSize = 13.sp)) { append(ref.label) }
        },
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .burbujaDe(remember(ref) { LoCitado.Publicacion(ref) })
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
    )
}

/** Lo que necesitan los textos para enlazar sus citas bíblicas con la Biblia. */
internal data class ContextoDeCitas(
    val indice: Map<String, Pair<Int, Int>>,
    val onVersiculo: (libro: Int, capitulo: Int, versiculo: Int) -> Unit,
    /** Si está, las citas de los textos se enseñan aquí mismo en vez de ir a la Biblia. */
    val onTexto: ((cita: CitaEnTexto, etiqueta: String) -> Unit)? = null,
) {
    val deUnCapitulo: Set<Int> by lazy { TextosDeReunion.librosDeUnCapitulo(indice) }
}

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

internal val LocalContextoDeCitas = compositionLocalOf { ContextoDeCitas(emptyMap(), { _, _, _ -> }) }

/**
 * Un texto cuyas citas bíblicas escritas («Eze 9:4») salen en el color primario
 * y al tocarlas abren el pasaje: en la barra derecha si la hay, y si no en la Biblia.
 * Al mantenerlas pulsadas lo enseña la burbuja.
 */
@Composable
internal fun TextoConCitas(
    texto: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    /** Las publicaciones que cita el punto: las que el texto nombra («rr 173 párr. 6») se enlazan. */
    referencias: List<MeetingRef> = emptyList(),
    onReferencia: (MeetingRef) -> Unit = {},
) {
    val contexto = LocalContextoDeCitas.current
    val tramos = remember(texto, contexto.indice) { CitasEnTexto.detectar(texto, contexto.indice) }
    val nombradas = remember(texto, tramos, referencias) { TextosDeReunion.nombradas(texto, referencias, tramos) }
    if (tramos.isEmpty() && nombradas.isEmpty()) {
        Text(texto, style = style, color = color, fontWeight = fontWeight, modifier = modifier)
        return
    }
    val alTocar = rememberUpdatedState(contexto)
    val alTocarReferencia = rememberUpdatedState(onReferencia)
    val enlace = MaterialTheme.colorScheme.primary
    val anotado = remember(texto, tramos, nombradas, enlace) {
        buildAnnotatedString {
            append(texto)
            tramos.forEachIndexed { i, t ->
                addLink(
                    LinkAnnotation.Clickable(
                        tag = "$i",
                        styles = TextLinkStyles(style = SpanStyle(color = enlace)),
                        linkInteractionListener = {
                            val enSuSitio = alTocar.value.onTexto
                            if (enSuSitio != null) {
                                enSuSitio(t, texto.substring(t.inicio, t.fin))
                            } else {
                                alTocar.value.onVersiculo(t.libro, t.capitulo, t.versiculo)
                            }
                        },
                    ),
                    t.inicio,
                    t.fin,
                )
            }
            nombradas.forEachIndexed { i, (donde, ref) ->
                addLink(
                    LinkAnnotation.Clickable(
                        tag = "r$i",
                        styles = TextLinkStyles(style = SpanStyle(color = enlace)),
                        linkInteractionListener = { alTocarReferencia.value(ref) },
                    ),
                    donde.first,
                    donde.last + 1,
                )
            }
        }
    }
    TextoConBurbuja(anotado, style = style, color = color, fontWeight = fontWeight, modifier = modifier) { cita, escrito ->
        val marca = (cita as? LinkAnnotation.Clickable)?.tag.orEmpty()
        if (marca.startsWith("r")) {
            nombradas.getOrNull(marca.drop(1).toInt())?.let { LoCitado.Publicacion(it.second) }
        } else {
            marca.toIntOrNull()?.let(tramos::getOrNull)
                ?.let { LoCitado.Pasaje(TextosDeReunion.citado(escrito, it, contexto.deUnCapitulo)) }
        }
    }
}

// Compiladas una vez: se usan por verso y por recomposición del diálogo del cántico.
private val PATRON_CANCION = Regex("(?iu)^(canci[oó]n|song|can[çc][oó])\\s*(\\d+)")
private val MARCA_DE_VERSO = Regex("^\\([^)]+\\)\$")
private val NUEVA_ESTROFA = Regex("^\\d+\\.")

/** El número del cántico si la cita es una canción («Canción 119» → 119). */
private fun numeroDeCancion(etiqueta: String): String? =
    PATRON_CANCION.find(etiqueta)?.groupValues?.get(2)

/**
 * El diálogo con el extracto de la cita. Para un cántico, la maqueta del
 * cancionero: número y título centrados, el nombre del cancionero en
 * mayúsculas pequeñas, un filete y la letra centrada verso a verso.
 */
@Composable
internal fun DialogoCita(cita: CitaAbierta, onCerrar: () -> Unit, onReintentar: () -> Unit) {
    // Escape cierra la cita, no la pantalla que hay debajo.
    BackHandler(onBack = onCerrar)
    val numero = numeroDeCancion(cita.ref.label)
    val pub = cita.extracto?.pub.orEmpty().ifEmpty { cita.ref.pub }
    val propio = cita.extracto?.title.orEmpty()
    // Arriba siempre un título; la referencia («lmd lección 3»), debajo y en pequeño.
    val titulo = propio.ifEmpty { if (numero == null) pub else "" }.ifEmpty { cita.ref.label }
    val debajo = if (propio.isEmpty() && titulo != cita.ref.label) cita.ref.label else pub.takeIf { it != titulo }.orEmpty()
    // Mientras no hay extracto el título es la propia etiqueta («Canción 162»):
    // anteponerle el número lo duplicaría.
    val tituloConNumero = numero != null && !titulo.equals(cita.ref.label, ignoreCase = true)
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
                    if (debajo.isNotEmpty()) {
                        Text(
                            debajo,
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
            // Un diálogo es otra ventana: sus citas necesitan su propia burbuja.
            ConBurbuja { ConLetraElegida { Column(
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
                        val esMarca = MARCA_DE_VERSO.matches(verso)
                        val nuevaEstrofa = NUEVA_ESTROFA.containsMatchIn(verso)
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
            } } }
        },
        modifier = Modifier.widthIn(max = 680.dp),
    )
}

// ───────────────────────── El estudio de La Atalaya ─────────────────────────

@Composable
private fun PantallaAtalaya(semana: MeetingsWeek, deGolpe: () -> Boolean, onCita: (MeetingRef) -> Unit) {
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
    val (alPie, articulo) = remember(estudio) { estudio.body.partition { it.type == "nota" } }
    val grupos = remember(articulo) { TextosDeReunion.agrupar(articulo) }
    val listas = porTramos(estudio, articulo.size, primeras = 10, cada = 2, deGolpe)
    var antes = 0
    grupos.forEach { (seccion, partes) ->
        val visibles = (listas - antes).coerceIn(0, partes.size)
        antes += partes.size + if (seccion == null) 0 else 1
        if (seccion == null) {
            repeat(visibles) { ParteDeArticulo(partes[it]) }
            return@forEach
        }
        if (visibles == 0 && partes.isNotEmpty()) return@forEach
        SeccionPlegable(
            titulo = seccion.text,
            color = GRANATE,
            contador = partes.count { it.type == "pregunta" }
                .let { if (it > 0) T.preguntasN(it) else T.entradasN(partes.size) },
        ) {
            repeat(visibles) { ParteDeArticulo(partes[it]) }
        }
    }
    if (alPie.isNotEmpty() && listas == articulo.size) {
        HorizontalDivider(Modifier.padding(top = 28.dp, bottom = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
        alPie.forEach { nota ->
            TextoConCitas(
                nota.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

@Composable
private fun ParteDeArticulo(parte: MeetingPart) {
    when (parte.type) {
        "pregunta" -> {
            TextoConCitas(
                parte.text,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = GRANATE,
                modifier = Modifier.padding(top = 20.dp),
            )
            NotaDePreparacion(parte.text, sangria = 0.dp)
        }

        "recuadro" -> Recuadro(parte)

        "imagen" -> Ilustracion(parte.image, parte.imageCaption)

        else -> TextoConCitas(
            parte.text,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** Un recuadro del artículo: aparte del texto corrido, con su título y sus párrafos. */
@Composable
private fun Recuadro(parte: MeetingPart) {
    val esquema = MaterialTheme.colorScheme
    // Va sobre el velo de su sección: en cada tema, el tono que se distingue de él.
    val fondo = if (LocalOscuro.current) esquema.surfaceContainerHigh else esquema.surfaceContainerLow
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 4.dp)
            .background(fondo, RoundedCornerShape(14.dp))
            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 18.dp),
    ) {
        if (parte.text.isNotEmpty()) {
            TextoConCitas(
                parte.text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = GRANATE,
            )
        }
        parte.body.forEach { parrafo ->
            TextoConCitas(
                parrafo,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

/** Una ilustración al ancho de la columna, con su pie; al tocarla crece hasta llenar la pantalla. */
@Composable
private fun Ilustracion(imagen: String, pie: String, modifier: Modifier = Modifier) {
    val visor = LocalVisor.current
    val ampliable = remember(imagen, pie) { Ampliable(imagen, pie) }
    Column(modifier.fillMaxWidth().padding(top = 16.dp)) {
        AsyncImage(
            model = imagen,
            contentDescription = pie.ifEmpty { null },
            contentScale = ContentScale.FillWidth,
            onSuccess = { ampliable.pintada = it.painter },
            modifier = Modifier
                .fillMaxWidth()
                .onPlaced { ampliable.lugar = it }
                .graphicsLayer { alpha = if (visor.esLaAbierta(ampliable)) 0f else 1f }
                .clip(RoundedCornerShape(12.dp))
                .clickable { visor.abrir(ampliable) },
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
}

// ───────────────────────── El esqueleto ─────────────────────────

@Composable
private fun SemanaEsqueleto(enPortada: Boolean) {
    val pulso = rememberPulso()
    if (enPortada) {
        TarjetasDePortada { _, altoImagen, modifier -> Esqueleto(modifier.height(altoImagen + 150.dp), pulso, radio = 18.dp) }
    } else {
        repeat(2) { Esqueleto(Modifier.padding(top = 14.dp).fillMaxWidth().height(150.dp), pulso, radio = 18.dp) }
    }
}
