package es.frank.jwtablet.biblioteca

import androidx.compose.runtime.DisposableEffect
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.Portadas
import es.frank.jwtablet.citas.PortadaDe
import es.frank.jwtablet.ui.ALTO_DE_BARRA
import es.frank.jwtablet.ui.BarraAzul
import es.frank.jwtablet.data.FiltroDeBiblioteca
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.animation.core.animateFloatAsState
import es.frank.jwtablet.ui.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import es.frank.jwtablet.ui.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import es.frank.jwtablet.ui.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import es.frank.jwtablet.ui.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import jw_app_windows.desktop.generated.resources.Res
import jw_app_windows.desktop.generated.resources.ic_atras
import jw_app_windows.desktop.generated.resources.ic_descargar
import jw_app_windows.desktop.generated.resources.ic_pub_articulos
import jw_app_windows.desktop.generated.resources.ic_pub_atalaya
import jw_app_windows.desktop.generated.resources.ic_pub_despertad
import jw_app_windows.desktop.generated.resources.ic_pub_folletos
import jw_app_windows.desktop.generated.resources.ic_pub_guia
import jw_app_windows.desktop.generated.resources.ic_pub_indices
import jw_app_windows.desktop.generated.resources.ic_pub_libros
import jw_app_windows.desktop.generated.resources.ic_pub_ministerio
import jw_app_windows.desktop.generated.resources.ic_pub_pautas
import jw_app_windows.desktop.generated.resources.ic_pub_programas
import jw_app_windows.desktop.generated.resources.ic_pub_tratados
import jw_app_windows.desktop.generated.resources.ic_siguiente
import es.frank.jwtablet.data.Grupo
import es.frank.jwtablet.data.Orden
import es.frank.jwtablet.data.WolEntry
import es.frank.jwtablet.data.WolIndex
import es.frank.jwtablet.reuniones.ContextoDeCitas
import es.frank.jwtablet.reuniones.DialogoCita
import es.frank.jwtablet.reuniones.LocalContextoDeCitas
import es.frank.jwtablet.ui.Esqueleto
import es.frank.jwtablet.ui.Literata
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.frank.jwtablet.navegacion.Historial
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.ui.rememberPulso

/**
 * La Biblioteca en línea entera, por estanterías: libros, revistas, folletos, Perspicacia…
 * Se entra hasta una publicación, se elige un capítulo y se lee aquí mismo. Los PDF para
 * descargar tienen su propio recuadro.
 */
@Composable
fun BibliotecaScreen(
    vm: BibliotecaViewModel,
    onAbrirVersiculo: (libro: Int, capitulo: Int, versiculo: Int) -> Unit = { _, _, _ -> },
) {
    LaunchedEffect(Unit) { vm.alEntrar() }
    if (vm.enPdf) {
        EstanteriaPdf(onVolver = { vm.enPdf = false })
        return
    }
    val pagina = vm.pila.lastOrNull() ?: return
    val hayVuelta by Historial.pila.collectAsStateWithLifecycle()
    // De un libro abierto desde Reuniones, atrás vuelve a Reuniones (lo hace la app).
    BackHandler(enabled = vm.pila.size > 1 && !(pagina.deVisita && hayVuelta.isNotEmpty())) { vm.volver() }

    AnimatedContent(
        targetState = pagina,
        transitionSpec = { (fadeIn(tween(170)) togetherWith ExitTransition.None).using(null) },
        label = "biblioteca",
    ) { actual ->
        DisposableEffect(actual) { onDispose(actual::soltar) }
        if (actual.esCapitulo) {
            LecturaDeCapitulo(vm, actual, onAbrirVersiculo)
        } else {
            PantallaDeIndice(vm, actual)
        }
    }

    vm.cita?.let { cita ->
        CompositionLocalProvider(LocalContextoDeCitas provides remember(vm.libros, onAbrirVersiculo) { ContextoDeCitas(vm.libros, onAbrirVersiculo) }) {
            DialogoCita(cita, onCerrar = vm::cerrarCita, onReintentar = { vm.abrirCita(cita.ref) })
        }
    }
}

/** A partir de cuántas entradas aparecen el filtro y el orden. */
private const val DESDE_CUANTAS_SE_FILTRA = 8

/** Una estantería o el índice de una publicación. La raíz añade el recuadro de los PDF. */
@Composable
private fun PantallaDeIndice(vm: BibliotecaViewModel, pagina: Pagina) {
    val esRaiz = pagina.ruta.isEmpty()
    val indice = pagina.indice
    // Un índice de solo números (el cancionero) va en casillas pequeñas.
    val deNumeros = indice != null && indice.entries.isNotEmpty() && indice.entries.all { it.kind == "numero" }
    val filtro = pagina.filtroDeBiblioteca
    val entradas = remember(filtro, pagina.filtro, pagina.orden, pagina.grupo) {
        filtro?.aplicar(pagina.filtro, pagina.orden, pagina.grupo).orEmpty()
    }
    // En una lista que se ve de un vistazo, el filtro estorba más que ayuda.
    val filtrable = !esRaiz && indice != null && indice.entries.size >= DESDE_CUANTAS_SE_FILTRA
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val holgada = maxWidth >= 700.dp
        Column(Modifier.fillMaxSize()) {
            BarraAzul { Column {
            if (esRaiz) {
                CabeceraDeBiblioteca(T.biblioteca, onVolver = null)
            } else {
                CabeceraDeBiblioteca(indice?.title?.ifEmpty { null } ?: pagina.titulo, vm::volver) {
                    if (filtrable && holgada) {
                        FiltroDeIndice(vm, pagina, entradas, Modifier.width(260.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                }
                if (filtrable && !holgada) {
                    Row(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp)) {
                        FiltroDeIndice(vm, pagina, entradas, Modifier.weight(1f))
                    }
                }
            }
            if (indice != null && indice.tabs.size > 1) {
                Vistas(indice, pagina.ruta) { vm.cambiarVista(pagina, it) }
            } else if (filtrable && filtro != null && filtro.grupos.isNotEmpty()) {
                Grupos(filtro.grupos, pagina.grupo) { vm.verGrupo(pagina, it) }
            }
            } }
            // Solo en los libros que se leen seguidos: en un diccionario o un cancionero no pinta nada.
            val seguir = pagina.ultimoLeido?.takeIf {
                !deNumeros && filtro?.ordenPropio != Orden.ALFABETICO &&
                    pagina.filtro.isBlank() && pagina.orden == null && pagina.grupo == null
            }
            // El índice de letras, a la derecha: solo si la lista se está viendo por orden alfabético.
            val porLetras = !esRaiz && (pagina.orden ?: filtro?.ordenPropio) == Orden.ALFABETICO
            val letras = remember(entradas, porLetras) {
                if (porLetras) FiltroDeBiblioteca.letras(entradas) else emptyList()
            }
            var destacada by remember(entradas) { mutableStateOf<String?>(null) }
            Row(Modifier.weight(1f).fillMaxWidth()) {
            LazyVerticalGrid(
                state = pagina.rejilla,
                columns = GridCells.Adaptive(if (deNumeros) 68.dp else 330.dp),
                contentPadding = PaddingValues(start = 24.dp, end = if (letras.isEmpty()) 24.dp else 6.dp, top = if (esRaiz) 20.dp else 14.dp, bottom = 80.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f).fillMaxHeight().flechasDelTeclado(),
            ) {
                when {
                    pagina.fallo && indice == null -> item(key = "fallo", span = { GridItemSpan(maxLineSpan) }) {
                        NoCarga { vm.reintentar(pagina) }
                    }
                    indice == null -> items(List(12) { it }, key = { "hueco$it" }) {
                        Esqueleto(Modifier.fillMaxWidth().height(76.dp), rememberPulso(), radio = 16.dp)
                    }
                    entradas.isEmpty() && pagina.filtro.isNotBlank() ->
                        item(key = "nada", span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                T.nadaCoincide(pagina.filtro.trim()),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                            )
                        }
                    else -> {
                        if (seguir != null) {
                            item(key = "seguir", span = { GridItemSpan(maxLineSpan) }) {
                                SeguirLeyendo(seguir) { vm.abrirEntrada(seguir) }
                            }
                        }
                        // La clave lleva la posición: un mismo capítulo puede salir en dos grupos.
                        itemsIndexed(
                            entradas,
                            key = { i, e -> "$i${e.path}" },
                            span = { _, e -> GridItemSpan(if (e.kind == "grupo") maxLineSpan else 1) },
                            contentType = { _, e -> e.kind },
                        ) { _, entrada ->
                            when (entrada.kind) {
                                "grupo" -> RotuloDeGrupo(entrada.title)
                                "numero" -> Casilla(entrada) { vm.abrirEntrada(entrada) }
                                else -> FilaDeEntrada(
                                    entrada,
                                    esRaiz,
                                    destacada = destacada != null && FiltroDeBiblioteca.letraDe(entrada) == destacada,
                                ) { vm.abrirEntrada(entrada) }
                            }
                    }
                    }
                }
                if (esRaiz) {
                    item(key = "pdf") {
                        Recuadro(onClick = { vm.enPdf = true }) {
                            IconoDeEntrada(Res.drawable.ic_descargar)
                            Textos(T.pdfParaDescargar, T.pdfParaDescargarDetalle)
                        }
                    }
                }
            }
            if (letras.isNotEmpty()) {
                IndiceDeLetras(letras, pagina.rejilla, delante = if (seguir != null) 1 else 0) { destacada = it }
            }
            }
        }
    }
}

/** La flecha de volver y el título de lo que se está viendo. */
@Composable
internal fun CabeceraDeBiblioteca(
    titulo: String,
    /** null en la primera pantalla, que no tiene a dónde volver. */
    onVolver: (() -> Unit)?,
    /** Dónde se está dentro de la publicación: «be págs. 1-2». */
    referencia: String = "",
    acciones: @Composable RowScope.() -> Unit = {},
) {
    BarraAzul { Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = ALTO_DE_BARRA)
            .padding(start = if (onVolver == null) 24.dp else 12.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onVolver != null) {
            IconButton(onClick = onVolver) {
                Icon(
                    painterResource(Res.drawable.ic_atras),
                    contentDescription = T.volverA(T.biblioteca),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(6.dp))
        }
        Column(Modifier.weight(1f)) {
            if (referencia.isNotEmpty()) {
                Text(
                    referencia,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                titulo,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = Literata,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        acciones()
    } }
}

/** Las otras vistas del índice («SECCIÓN 2», «POR TÍTULO», las letras de un glosario). */
@Composable
private fun Vistas(indice: WolIndex, ruta: String, onVista: (String) -> Unit) {
    // Al entrar, la ruta es la de la publicación y no coincide con ninguna: manda la marcada.
    val elegida = indice.tabs.find { it.path == ruta } ?: indice.tabs.find { it.selected }
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (vista in indice.tabs) Pastilla(vista.title, vista === elegida) { onVista(vista.path) }
    }
}

/** Los botones para ver solo una década o un tipo de artículo; tocar el marcado lo quita. */
@Composable
private fun Grupos(grupos: List<Grupo>, elegido: Grupo?, onGrupo: (Grupo?) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Pastilla(T.todo, elegido == null) { onGrupo(null) }
        for (grupo in grupos) {
            val nombre = when (grupo) {
                is Grupo.Decada -> if (grupo.desde == grupo.hasta) "${grupo.desde}" else "${grupo.desde}-${grupo.hasta}"
                is Grupo.Tema -> grupo.nombre
                Grupo.Semanas -> T.semanas
            }
            Pastilla(nombre, grupo == elegido) { onGrupo(if (grupo == elegido) null else grupo) }
        }
    }
}

@Composable
private fun Pastilla(texto: String, actual: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Text(
        texto,
        style = MaterialTheme.typography.labelLarge,
        color = if (actual) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (actual) scheme.primaryContainer else scheme.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

/** El último capítulo que se abrió de esta publicación, a mano arriba del todo. */
@Composable
private fun SeguirLeyendo(entrada: WolEntry, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                T.seguirLeyendo,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
            )
            Text(
                entrada.subtitle.ifEmpty { entrada.title },
                style = MaterialTheme.typography.titleMedium,
                fontFamily = Literata,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            painterResource(Res.drawable.ic_siguiente),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(start = 12.dp).size(18.dp),
        )
    }
}

@Composable
internal fun RotuloDeGrupo(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 14.dp, bottom = 2.dp),
    )
}

@Composable
private fun Casilla(entrada: WolEntry, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .marcaDeFoco(RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(entrada.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
    }
}

@Composable
private fun Recuadro(onClick: () -> Unit, destacado: Boolean = false, contenido: @Composable RowScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val realce = animateFloatAsState(if (destacado) 1f else 0f, tween(if (destacado) 120 else 600), label = "realce")
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .marcaDeFoco(RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .drawBehind { drawRect(lerp(scheme.surfaceContainerLow, scheme.primaryContainer, realce.value)) }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = contenido,
    )
}

@Composable
private fun FilaDeEntrada(
    entrada: WolEntry,
    conIcono: Boolean,
    /** Es de la letra a la que se acaba de saltar. */
    destacada: Boolean,
    onClick: () -> Unit,
) {
    Recuadro(onClick, destacada) {
        if (conIcono) {
            IconoDeEntrada(icono(entrada))
        } else if (entrada.image.isNotEmpty() || (entrada.icon.isNotEmpty() && entrada.kind == "indice")) {
            // Sin portada, el icono ocupa el mismo hueco: los títulos quedan alineados.
            PortadaDe(
                remember(entrada) { Portadas.direcciones(entrada, Api.CODIGO) },
                icono(entrada),
                Modifier.size(56.dp),
                ladoDelIcono = 32.dp,
            )
            Spacer(Modifier.width(14.dp))
        }
        // «LECCIÓN 01» va pequeña y su título, en grande; el año, si lo hay, debajo.
        if (entrada.subtitle.isEmpty()) {
            Textos(entrada.title, entrada.detail)
        } else {
            Textos(entrada.subtitle, entrada.title)
        }
    }
}

@Composable
private fun IconoDeEntrada(icono: DrawableResource) {
    Icon(
        painterResource(icono),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp).size(36.dp),
    )
    Spacer(Modifier.width(16.dp))
}

@Composable
private fun Textos(titulo: String, detalle: String) {
    Column {
        Text(
            titulo,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = Literata,
            fontWeight = FontWeight.Medium,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        if (detalle.isNotEmpty()) {
            Text(
                detalle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** El icono de una estantería o una publicación, según la marca que le pone wol. */
private fun icono(entrada: WolEntry): DrawableResource = when (entrada.icon) {
    "bk", "it", "yb" -> Res.drawable.ic_pub_libros
    "w" -> Res.drawable.ic_pub_atalaya
    "g" -> Res.drawable.ic_pub_despertad
    "km" -> Res.drawable.ic_pub_ministerio
    "mwb" -> Res.drawable.ic_pub_guia
    "trct" -> Res.drawable.ic_pub_tratados
    "pgm" -> Res.drawable.ic_pub_programas
    // Los programas de asamblea vienen marcados como folletos: los distingue su ruta.
    "brch", "bklt" -> if (PROGRAMAS in entrada.path) Res.drawable.ic_pub_programas else Res.drawable.ic_pub_folletos
    "dx", "dict" -> Res.drawable.ic_pub_indices
    "manual" -> Res.drawable.ic_pub_pautas
    "articleseries", "web" -> Res.drawable.ic_pub_articulos
    else -> Res.drawable.ic_pub_libros
}

/** «programas-de-asambleas», «convention-programs», «programes-d'assemblees». */
private const val PROGRAMAS = "program"

@Composable
internal fun NoCarga(onReintentar: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            T.bibliotecaNoCarga,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onReintentar, Modifier.padding(top = 8.dp)) { Text(T.reintentar) }
    }
}
