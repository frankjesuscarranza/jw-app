package es.frank.jwtablet.estudio

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.node.Ref
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import es.frank.jwtablet.R
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.ui.fundido
import java.time.LocalDate

/** Organizador del estudio personal: un tema por semana, sus notas y la constancia. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun EstudioScreen(vm: EstudioViewModel = viewModel()) {
    val cuaderno by vm.cuaderno.collectAsStateWithLifecycle()
    val error by vm.errorAlGuardar.collectAsStateWithLifecycle()
    // La app puede quedarse abierta de un día para otro: la fecha se mira al volver a ella.
    var hoy by remember { mutableStateOf(LocalDate.now()) }
    LifecycleResumeEffect(Unit) {
        hoy = LocalDate.now()
        onPauseOrDispose { }
    }

    val abierto = vm.abierto?.let { id -> cuaderno.estudios.find { it.id == id } }
    BackHandler(enabled = vm.eleccion != null) { vm.cerrarEleccion() }
    BackHandler(enabled = abierto != null) { vm.cerrar() }

    // Lo que se va sigue en pantalla mientras se funde: sin esto el teclado se quedaría con él.
    val foco = LocalFocusManager.current
    LaunchedEffect(abierto?.id, vm.vista) { foco.clearFocus() }
    // Al volver de una ficha, las listas siguen donde estaban y el título regresa a su sitio.
    val listas = rememberSaveableStateHolder()

    Column(Modifier.fillMaxSize()) {
        if (error) {
            Text(
                text = T.estudiosNoGuardados,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        SharedTransitionLayout(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
            AnimatedContent(
                targetState = abierto?.id,
                transitionSpec = { fundido() },
                label = "ficha",
            ) { id ->
                CompositionLocalProvider(LocalViaje provides remember(this) { Viaje(this@SharedTransitionLayout, this) }) {
                    if (id != null) {
                        // Un estudio recién eliminado aún se ve mientras su ficha se funde.
                        val ultimo = remember { Ref<Estudio>() }
                        cuaderno.estudios.find { it.id == id }?.let { ultimo.value = it }
                        ultimo.value?.let { DetalleEstudio(it, hoy, vm) }
                    } else {
                        listas.SaveableStateProvider("listas") { Listas(cuaderno, hoy, vm) }
                    }
                }
            }
        }
    }
}

/** Las cuatro vistas, con sus pestañas; al cambiar, una se funde en la otra. */
@Composable
private fun Listas(cuaderno: Cuaderno, hoy: LocalDate, vm: EstudioViewModel) {
    Column(Modifier.fillMaxSize()) {
        Pestanas(vm.vista, vm::ver)
        AnimatedContent(
            targetState = vm.vista,
            transitionSpec = { fundido() },
            label = "vista",
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { vista ->
            when (vista) {
                Vista.SEMANA -> VistaSemana(cuaderno, hoy, vm)
                Vista.PLAN -> VistaPlan(cuaderno, hoy, vm)
                Vista.TEMAS -> VistaTemas(cuaderno, vm)
                Vista.CONSTANCIA -> VistaConstancia(cuaderno, hoy, vm)
            }
        }
    }
}

@Composable
private fun Pestanas(vista: Vista, onVer: (Vista) -> Unit) {
    PrimaryTabRow(selectedTabIndex = vista.ordinal, containerColor = Color.Transparent) {
        Vista.entries.forEach { v ->
            Tab(
                selected = v == vista,
                onClick = { onVer(v) },
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                // Sin los márgenes de serie de la pestaña: en un móvil cortaban «Constancia».
                Text(
                    text = when (v) {
                        Vista.SEMANA -> T.semana
                        Vista.PLAN -> T.plan
                        Vista.TEMAS -> T.temas
                        Vista.CONSTANCIA -> T.constancia
                    },
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = MaterialTheme.typography.labelLarge.fontSize),
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.sp),
                    modifier = Modifier.padding(vertical = 14.dp),
                )
            }
        }
    }
}

// ───────────────────────────── Semana ─────────────────────────────

@Composable
private fun VistaSemana(c: Cuaderno, hoy: LocalDate, vm: EstudioViewModel) {
    val lunes = c.semanaQueToca(hoy)
    Pagina(arriba = vm.eleccion) {
        Titulo(T.miEstudioDel(c.fechaDeEstudio(lunes)))
        DiaDeEstudio(c.dia) { dia -> vm.cambiar { it.copy(dia = dia) } }
        PanelEleccion(c, vm)
        // Con el formulario de esta semana abierto, la tarjeta vacía solo repetiría el botón.
        if (vm.eleccion?.lunes != lunes || c.deSemana(lunes) != null) TarjetaSemana(c, lunes, vm)

        Subtitulo(T.proximos(c.dia))
        Column {
            (1L..4L).forEach { FilaSemana(c, lunes.plusWeeks(it), actual = false, Vista.SEMANA, vm) }
        }

        Subtitulo(T.tambienEstaSemana)
        val estaSemana = lunesDe(hoy)
        val hechas = c.tareas[estaSemana.toString()].orEmpty()
        Column {
            T.tareasSemana.forEachIndexed { i, (nombre, duracion) ->
                FilaMarcable(nombre, duracion, marcada = i in hechas) {
                    vm.cambiar { it.alternarTarea(estaSemana, i) }
                }
            }
        }
    }
}

@Composable
private fun DiaDeEstudio(dia: Int, onDia: (Int) -> Unit) {
    var desplegado by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(T.miDiaDeEstudio, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.width(12.dp))
        Box {
            OutlinedButton(onClick = { desplegado = true }) {
                Text(T.diaSemana(dia).replaceFirstChar { it.uppercase() })
                Spacer(Modifier.width(6.dp))
                Icon(painterResource(R.drawable.ic_desplegar), contentDescription = null, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(expanded = desplegado, onDismissRequest = { desplegado = false }) {
                (1..7).forEach { d ->
                    DropdownMenuItem(
                        text = { Text(T.diaSemana(d).replaceFirstChar { it.uppercase() }) },
                        onClick = { desplegado = false; onDia(d) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaSemana(c: Cuaderno, lunes: LocalDate, vm: EstudioViewModel) {
    val e = c.deSemana(lunes)
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (e == null) {
                Text(T.semanaSinOrganizar, style = MaterialTheme.typography.headlineSmall)
                BotonPrincipal(T.elegirTema) { vm.elegir(lunes) }
                return@Column
            }
            Column {
                Text(e.tipo.nombre, style = MaterialTheme.typography.labelLarge)
                Text(
                    text = e.tema,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.tituloViajero(e.id, Vista.SEMANA),
                )
            }
            BotonPrincipal(if (e.terminado) T.verEstudio else T.empezarEstudio(e.notas.isNotBlank())) { vm.abrir(e.id) }
            Pasos(e)
            if (!e.terminado) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (c.puedeMoverse) {
                        TextButton(onClick = { vm.cambiar { it.alternarMovida(lunes) } }) {
                            Text(if (c.movida(lunes)) T.volverAlDia(c.dia) else T.hoyNoPuedo(c.dia + 1), color = scheme.onPrimaryContainer)
                        }
                    }
                    TextButton(onClick = { vm.elegir(lunes) }) { Text(T.cambiarTema, color = scheme.onPrimaryContainer) }
                }
                if (c.puedeMoverse) Text(T.moverExplica, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Los cuatro pasos, de dos en dos; el siguiente que toca va resaltado. */
@Composable
private fun Pasos(e: Estudio) {
    val hechos = e.pasosHechos()
    val siguiente = Paso.entries.firstOrNull { it !in hechos }
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Paso.entries.chunked(2).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                fila.forEach { paso ->
                    val (nombre, sub) = when (paso) {
                        Paso.ELEGIR -> T.pasoElegir to T.pasoElegirSub
                        Paso.PREPARAR -> T.pasoPreparar to T.pasoPrepararSub
                        Paso.ESTUDIAR -> T.pasoEstudiar to T.pasoEstudiarSub
                        Paso.APLICAR -> T.pasoAplicar to T.pasoAplicarSub
                    }
                    Surface(
                        color = if (paso == siguiente) scheme.primary else scheme.surface,
                        contentColor = if (paso == siguiente) scheme.onPrimary else scheme.onSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(Modifier.heightIn(min = 84.dp).padding(12.dp)) {
                            Text(nombre, style = MaterialTheme.typography.titleMedium)
                            Text(if (paso in hechos) T.hecho else sub, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

// ───────────────────────────── Plan ─────────────────────────────

@Composable
private fun VistaPlan(c: Cuaderno, hoy: LocalDate, vm: EstudioViewModel) {
    val lunes = lunesDe(hoy)
    Pagina(arriba = vm.eleccion) {
        Titulo(T.temaCadaSemana(c.dia))
        PanelEleccion(c, vm)
        Column {
            (0L..9L).forEach { FilaSemana(c, lunes.plusWeeks(it), actual = it == 0L, Vista.PLAN, vm) }
        }
        Subtitulo(T.ideasGuardadas)
        val ideas = c.ideas.filter { !it.terminado }
        Text(
            text = if (ideas.isEmpty()) T.sinIdeas else T.ideasExplica,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column {
            ideas.forEach { e -> FilaEstudio(e, detalle = null) { vm.cambiar { it.poner(e.id, it.primeraLibre(lunes)) } } }
        }
        OutlinedButton(onClick = { vm.elegir(null) }) { Text(T.guardarIdea) }
    }
}

/** Una semana del plan: su fecha y su tema, o la invitación a elegirlo. */
@Composable
private fun FilaSemana(c: Cuaderno, lunes: LocalDate, actual: Boolean, vista: Vista, vm: EstudioViewModel) {
    val e = c.deSemana(lunes)
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = { if (e != null) vm.abrir(e.id) else vm.elegir(lunes) },
        color = if (actual) scheme.secondaryContainer else Color.Transparent,
        contentColor = if (actual) scheme.onSecondaryContainer else scheme.onSurface,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(T.fechaCorta(c.fechaDeEstudio(lunes)), style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(62.dp))
            Box(Modifier.weight(1f)) {
                Text(
                    text = e?.tema ?: T.sinOrganizar,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (e != null) Color.Unspecified else scheme.onSurfaceVariant,
                    modifier = if (e != null) Modifier.tituloViajero(e.id, vista) else Modifier,
                )
            }
            if (e == null) {
                Text(
                    text = T.elegirTema,
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.primary,
                    modifier = Modifier.padding(start = 10.dp),
                )
            } else if (e.terminado) {
                Icon(painterResource(R.drawable.ic_hecho), contentDescription = T.estadoTerminado, tint = scheme.tertiary)
            }
        }
    }
    Linea()
}

/** Formulario para poner tema a una semana (con una idea o uno nuevo) o guardar una idea. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PanelEleccion(c: Cuaderno, vm: EstudioViewModel) {
    val eleccion = vm.eleccion ?: return
    val lunes = eleccion.lunes
    var tema by rememberSaveable(eleccion) { mutableStateOf("") }
    var enlace by rememberSaveable(eleccion) { mutableStateOf("") }
    var tipo by rememberSaveable(eleccion) { mutableStateOf(Tipo.INVESTIGACION) }
    val enlaceMalo = enlace.isNotBlank() && limpiarEnlace(enlace).isEmpty()

    Tarjeta {
        Subtitulo(if (lunes == null) T.guardarIdea else T.temaParaEl(c.fechaDeEstudio(lunes)))
        val ideas = c.ideas.filter { !it.terminado }
        if (lunes != null && ideas.isNotEmpty()) {
            Text(T.eligeIdea, style = MaterialTheme.typography.bodyMedium)
            Column {
                ideas.forEach { e ->
                    FilaEstudio(e, detalle = null) {
                        vm.cambiar { it.poner(e.id, lunes) }
                        vm.cerrarEleccion()
                    }
                }
            }
            Text(T.oEscribeNuevo, style = MaterialTheme.typography.bodyMedium)
        }
        OutlinedTextField(
            value = tema,
            onValueChange = { tema = it },
            label = { Text(T.tema) },
            placeholder = { Text(T.temaPista) },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = enlace,
            onValueChange = { enlace = it },
            label = { Text(T.enlace) },
            placeholder = { Text(T.enlacePista) },
            isError = enlaceMalo,
            supportingText = if (enlaceMalo) ({ Text(T.enlaceNoValido) }) else null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tipo.entries.forEach { t ->
                FilterChip(
                    selected = t == tipo,
                    onClick = { tipo = t },
                    label = { Text(t.nombre) },
                    leadingIcon = { Icon(painterResource(t.icono), contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = vm::cerrarEleccion) { Text(T.cancelar) }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    vm.cambiar { it.anadir(tema, enlace, tipo, lunes) }
                    vm.cerrarEleccion()
                },
                enabled = tema.isNotBlank() && !enlaceMalo,
            ) { Text(if (lunes == null) T.guardar else T.ponerTema) }
        }
    }
}

// ───────────────────────────── Temas ─────────────────────────────

@Composable
private fun VistaTemas(c: Cuaderno, vm: EstudioViewModel) {
    var busca by rememberSaveable { mutableStateOf("") }
    var tipo by rememberSaveable { mutableStateOf<Tipo?>(null) }
    var abiertas by rememberSaveable { mutableStateOf(false) }
    val lista = remember(c.estudios, busca, tipo, abiertas) { c.buscar(busca, tipo, abiertas) }

    LazyColumn(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
    ) {
        item {
            Column(Modifier.widthIn(max = ANCHO).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Titulo(T.todosLosEstudios)
                OutlinedTextField(
                    value = busca,
                    onValueChange = { busca = it },
                    placeholder = { Text(T.buscarEstudios) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_investigacion), contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(tipo == null && !abiertas, { tipo = null; abiertas = false }, { Text(T.todos) })
                    Tipo.entries.forEach { t ->
                        FilterChip(tipo == t, { tipo = t; abiertas = false }, { Text(t.nombre) })
                    }
                    FilterChip(abiertas, { abiertas = true; tipo = null }, { Text(T.conPreguntasAbiertas) })
                }
                if (lista.isEmpty()) {
                    Tarjeta { Text(if (c.estudios.isEmpty()) T.aunSinEstudios else T.ningunEstudio) }
                }
            }
        }
        items(lista, key = { it.id }) { e ->
            Column(Modifier.widthIn(max = ANCHO)) {
                FilaEstudio(e, detalle = detalleDe(e, c), titulo = Modifier.tituloViajero(e.id, Vista.TEMAS)) { vm.abrir(e.id) }
            }
        }
    }
}

/** «28 de diciembre · En curso · 1 pregunta abierta» */
private fun detalleDe(e: Estudio, c: Cuaderno): String = listOfNotNull(
    fechaDe(e, c),
    when {
        e.terminado -> T.estadoTerminado
        e.notas.isNotBlank() -> T.estadoEnCurso
        else -> T.estadoPorEmpezar
    },
    e.preguntasAbiertas.takeIf { it > 0 }?.let(T::nPreguntasAbiertas),
).joinToString(" · ")

internal fun fechaDe(e: Estudio, c: Cuaderno): String =
    e.semana?.let { T.fechaSinAnio(c.fechaDeEstudio(LocalDate.parse(it))) } ?: T.ideaSinFecha

// ───────────────────────────── Constancia ─────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VistaConstancia(c: Cuaderno, hoy: LocalDate, vm: EstudioViewModel) {
    val scheme = MaterialTheme.colorScheme
    Pagina {
        Titulo(T.semanasDeEstudio(remember(c, hoy) { c.constancia(hoy) }))
        Text(T.constanciaExplica, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        val mapa = remember(c, hoy) { c.mapa(hoy) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            mapa.chunked(3).forEach { fila ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    fila.forEach { (lunes, estado) ->
                        Surface(
                            color = when (estado) {
                                EstadoSemana.ESTUDIADA -> scheme.tertiary
                                EstadoSemana.ACTUAL -> scheme.primaryContainer
                                EstadoSemana.PAUSA -> scheme.surfaceContainerHigh
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(Modifier.heightIn(min = 84.dp).padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                Text(T.fechaCorta(c.fechaDeEstudio(lunes)), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = when (estado) {
                                        EstadoSemana.ESTUDIADA -> T.semanaEstudiada
                                        EstadoSemana.ACTUAL -> T.semanaActual
                                        EstadoSemana.PAUSA -> T.semanaEnPausa
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                    repeat(3 - fila.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        Subtitulo(T.loQueMePropuse)
        val propuestos = c.estudios.filter { it.aplicar.isNotBlank() }.sortedByDescending { it.semana }
        if (propuestos.isEmpty()) {
            Text(T.nadaPropuesto, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        }
        Column {
            propuestos.forEach { e ->
                FilaMarcable(e.aplicar.trim(), null, e.aplicado, debajo = T.delEstudio(e.tema)) {
                    vm.editar(e.id) { it.copy(aplicado = !it.aplicado) }
                }
            }
        }

        Subtitulo(T.temasPorTipo)
        val cuenta = Tipo.entries.associateWith { t -> c.estudios.count { it.tipo == t } }
        val maximo = cuenta.values.max().coerceAtLeast(1)
        cuenta.forEach { (t, n) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t.nombre, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(132.dp))
                Box(Modifier.weight(1f)) {
                    Surface(
                        color = t.color,
                        shape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp),
                        modifier = Modifier.fillMaxWidth((n.toFloat() / maximo).coerceAtLeast(0.02f)).height(28.dp),
                    ) {}
                }
                Text("$n", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 12.dp).widthIn(min = 24.dp))
            }
        }
    }
}

// ───────────────────────────── Piezas comunes ─────────────────────────────

internal val ANCHO = 760.dp

internal val Tipo.nombre: String
    get() = when (this) {
        Tipo.INVESTIGACION -> T.investigacion
        Tipo.DISCURSO -> T.discurso
        Tipo.NOTICIAS -> T.noticias
    }

internal val Tipo.icono: Int
    get() = when (this) {
        Tipo.INVESTIGACION -> R.drawable.ic_investigacion
        Tipo.DISCURSO -> R.drawable.ic_discurso
        Tipo.NOTICIAS -> R.drawable.ic_noticias
    }

internal val Tipo.color: Color
    @Composable get() = when (this) {
        Tipo.INVESTIGACION -> MaterialTheme.colorScheme.secondary
        Tipo.DISCURSO -> MaterialTheme.colorScheme.primary
        Tipo.NOTICIAS -> MaterialTheme.colorScheme.tertiary
    }

/** Página con desplazamiento, centrada y con ancho de lectura. Si cambia [arriba], sube al inicio. */
@Composable
internal fun Pagina(
    arriba: Any? = null,
    scroll: ScrollState = rememberScrollState(),
    contenido: @Composable ColumnScope.() -> Unit,
) {
    LaunchedEffect(arriba) { if (arriba != null) scroll.animateScrollTo(0) }
    Column(
        Modifier.fillMaxSize().verticalScroll(scroll),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.widthIn(max = ANCHO).fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = contenido,
        )
    }
}

@Composable
internal fun Titulo(texto: String, modifier: Modifier = Modifier) =
    Text(texto, style = MaterialTheme.typography.headlineMedium, modifier = modifier.semantics { heading() })

@Composable
internal fun Subtitulo(texto: String) = Text(
    text = texto,
    style = MaterialTheme.typography.titleLarge,
    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
)

@Composable
internal fun BotonPrincipal(texto: String, onClick: () -> Unit) =
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(texto) }

@Composable
internal fun Linea() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

@Composable
internal fun Tarjeta(contenido: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = contenido)
    }
}

/** Un estudio en una lista: icono de su tipo, tema y, si hace falta, un detalle debajo. */
@Composable
private fun FilaEstudio(e: Estudio, detalle: String?, titulo: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(e.tipo.icono), contentDescription = e.tipo.nombre, tint = e.tipo.color)
        Column(Modifier.padding(start = 14.dp)) {
            Text(e.tema, style = MaterialTheme.typography.titleSmall, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = titulo)
            detalle?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    Linea()
}

/** Fila con círculo que se marca al pulsarla. */
@Composable
private fun FilaMarcable(texto: String, aLado: String?, marcada: Boolean, debajo: String? = null, onCambiar: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .toggleable(value = marcada, role = Role.Checkbox) { onCambiar() }
            .heightIn(min = 52.dp)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = if (marcada) scheme.tertiary else Color.Transparent,
            contentColor = scheme.onTertiary,
            border = BorderStroke(2.dp, if (marcada) scheme.tertiary else scheme.outline),
            modifier = Modifier.size(26.dp),
        ) {
            if (marcada) Icon(painterResource(R.drawable.ic_hecho), contentDescription = null, modifier = Modifier.padding(3.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(texto, style = MaterialTheme.typography.bodyMedium)
            debajo?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant) }
        }
        aLado?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant) }
    }
    Linea()
}
