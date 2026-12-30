package es.frank.jwtablet.biblioteca

import androidx.compose.foundation.background
import es.frank.jwtablet.ui.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import es.frank.jwtablet.ui.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import es.frank.jwtablet.ui.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onPlaced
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import es.frank.jwtablet.citas.LoCitado
import es.frank.jwtablet.citas.TextoConBurbuja
import jw_app_windows.desktop.generated.resources.Res
import jw_app_windows.desktop.generated.resources.ic_anterior
import jw_app_windows.desktop.generated.resources.ic_siguiente
import es.frank.jwtablet.data.WolBlock
import es.frank.jwtablet.ui.Ampliable
import es.frank.jwtablet.ui.Literata
import es.frank.jwtablet.ui.ConLetraElegida
import es.frank.jwtablet.ui.LocalVisor
import es.frank.jwtablet.ui.ParrafoEsqueleto
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.ui.rememberPulso

private val ANCHO_DE_LECTURA = 760.dp
private val MARGEN = 28.dp
private val ANCHO_DE_COLUMNA = 118.dp

/** Un capítulo o artículo de la Biblioteca en línea, para leerlo de corrido. */
@Composable
internal fun LecturaDeCapitulo(
    vm: BibliotecaViewModel,
    pagina: Pagina,
    onAbrirVersiculo: (libro: Int, capitulo: Int, versiculo: Int) -> Unit,
) {
    val capitulo = pagina.capitulo
    val anterior = remember(capitulo) { vm.vecino(pagina, -1) }
    val siguiente = remember(capitulo) { vm.vecino(pagina, 1) }

    Column(Modifier.fillMaxSize()) {
        // De qué publicación es, en grande, y su referencia encima, en pequeño.
        val publicacion = remember(pagina) {
            vm.pila.getOrNull(vm.pila.indexOf(pagina) - 1)?.takeIf { !it.esCapitulo }?.let { it.indice?.title?.ifEmpty { null } ?: it.titulo }
        }
        CabeceraDeBiblioteca(
            publicacion ?: capitulo?.title?.ifEmpty { null } ?: pagina.titulo,
            vm::volver,
            referencia = capitulo?.location.orEmpty(),
        ) {
            if (anterior != null || siguiente != null) {
                IconButton(onClick = { anterior?.let { vm.irA(pagina, it) } }, enabled = anterior != null) {
                    Icon(painterResource(Res.drawable.ic_anterior), contentDescription = T.capAnterior)
                }
                IconButton(onClick = { siguiente?.let { vm.irA(pagina, it) } }, enabled = siguiente != null) {
                    Icon(painterResource(Res.drawable.ic_siguiente), contentDescription = T.capSiguiente)
                }
            }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            val ancho = minOf(maxWidth - MARGEN * 2, ANCHO_DE_LECTURA)
            when {
                pagina.fallo && capitulo == null -> NoCarga { vm.reintentar(pagina) }
                capitulo == null -> CapituloEsqueleto(Modifier.width(ancho))
                else -> {
                    val alTocar = rememberUpdatedState(onAbrirVersiculo)
                    val bloques = capitulo.blocks
                    val enlaces = remember(vm, pagina) {
                        Enlaces(
                            abrir = { url, texto -> vm.abrirEnlace(pagina, url, texto) { l, c, v -> alTocar.value(l, c, v) } },
                            citado = vm::citadoEn,
                        )
                    }
                    // Un enlace a un párrafo de este capítulo (o de uno recién abierto).
                    val pendiente = pagina.parrafoPendiente
                    LaunchedEffect(pendiente, capitulo) {
                        if (pendiente <= 0) return@LaunchedEffect
                        val i = bloques.indexOfFirst { it.pid >= pendiente }
                        if (i >= 0) pagina.lista.scrollToItem(i + 1)
                        pagina.parrafoPendiente = 0
                    }
                    ConLetraElegida { SelectionContainer {
                        LazyColumn(
                            state = pagina.lista,
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            contentPadding = PaddingValues(start = MARGEN, end = MARGEN, top = 14.dp, bottom = 80.dp),
                        ) {
                            item(key = "titulo", contentType = "titulo") {
                                Text(
                                    capitulo.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontFamily = Literata,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.width(ancho).padding(bottom = 6.dp),
                                )
                            }
                            itemsIndexed(bloques, key = { i, _ -> i }, contentType = { _, b -> b.type }) { i, bloque ->
                                Box(Modifier.width(ancho).recuadro(bloques, i)) {
                                    Bloque(pagina, i, bloque, ancho, enlaces)
                                }
                            }
                            if (siguiente != null) {
                                item(key = "siguiente") {
                                    Box(Modifier.width(ancho).padding(top = 28.dp), Alignment.CenterEnd) {
                                        TextButton(onClick = { vm.irA(pagina, siguiente) }) {
                                            Text(
                                                siguiente.subtitle.ifEmpty { siguiente.title },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.widthIn(max = 460.dp),
                                            )
                                            Icon(
                                                painterResource(Res.drawable.ic_siguiente),
                                                contentDescription = null,
                                                modifier = Modifier.padding(start = 8.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } }
                }
            }
        }
    }
}

/** El fondo de los recuadros: sus bloques van seguidos y solo se redondean los extremos. */
@Composable
private fun Modifier.recuadro(bloques: List<WolBlock>, i: Int): Modifier {
    val caja = bloques[i].box
    if (caja == 0) return this
    val primero = bloques.getOrNull(i - 1)?.box != caja
    val ultimo = bloques.getOrNull(i + 1)?.box != caja
    val arriba = if (primero) 14.dp else 0.dp
    val abajo = if (ultimo) 14.dp else 0.dp
    return this
        .padding(top = if (primero) 18.dp else 0.dp, bottom = if (ultimo) 8.dp else 0.dp)
        .clip(RoundedCornerShape(topStart = arriba, topEnd = arriba, bottomStart = abajo, bottomEnd = abajo))
        .background(MaterialTheme.colorScheme.surfaceContainerLow)
        .padding(start = 18.dp, end = 18.dp, top = if (primero) 6.dp else 0.dp, bottom = if (ultimo) 16.dp else 0.dp)
}

/** Qué hacer con los enlaces del texto: abrirlos al tocarlos y saber qué citan. */
private class Enlaces(
    val abrir: (url: String, texto: String) -> Unit,
    val citado: (url: String, texto: String) -> LoCitado?,
)

@Composable
private fun Bloque(
    pagina: Pagina,
    i: Int,
    bloque: WolBlock,
    ancho: Dp,
    enlaces: Enlaces,
) {
    val tipo = MaterialTheme.typography
    val scheme = MaterialTheme.colorScheme
    @Composable
    fun texto(style: TextStyle, modifier: Modifier = Modifier) =
        TextoConBurbuja(textoDe(pagina, "$i", bloque.text, enlaces.abrir), style, modifier) { enlace, escrito ->
            (enlace as? LinkAnnotation.Url)?.let { enlaces.citado(it.url, escrito) }
        }

    when (bloque.type) {
        "seccion" -> texto(
            tipo.titleLarge.copy(fontFamily = Literata, fontWeight = FontWeight.SemiBold, color = scheme.primary),
            Modifier.padding(top = 26.dp, bottom = 2.dp),
        )
        "apartado" -> texto(
            tipo.titleMedium.copy(fontFamily = Literata, fontWeight = FontWeight.SemiBold),
            Modifier.padding(top = 20.dp),
        )
        "antetitulo" -> texto(tipo.labelLarge.copy(color = scheme.onSurfaceVariant), Modifier.padding(bottom = 4.dp))
        "tema" -> texto(tipo.bodyLarge.copy(fontStyle = FontStyle.Italic), Modifier.padding(top = 10.dp))
        "pregunta" -> texto(tipo.bodyMedium.copy(color = scheme.onSurfaceVariant), Modifier.padding(top = 18.dp))
        "nota" -> texto(
            tipo.bodyMedium.copy(color = scheme.onSurfaceVariant),
            Modifier.padding(top = 12.dp),
        )
        "cita" -> texto(
            tipo.bodyLarge,
            Modifier
                .padding(top = 12.dp)
                .drawBehind {
                    drawLine(scheme.outlineVariant, Offset(0f, 0f), Offset(0f, size.height), 3.dp.toPx())
                }
                .padding(start = 18.dp),
        )
        "verso" -> Row(Modifier.padding(top = if (abreEstrofa(bloque)) 20.dp else 2.dp)) {
            Text(bloque.marker, style = tipo.bodyLarge, color = scheme.primary, modifier = Modifier.width(30.dp))
            texto(tipo.bodyLarge)
        }
        "punto" -> Row(Modifier.padding(start = 20.dp * (bloque.level - 1).coerceIn(0, 4), top = 8.dp)) {
            Text(
                bloque.marker,
                style = tipo.bodyLarge,
                color = scheme.primary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.widthIn(min = 26.dp).padding(end = 6.dp),
            )
            texto(tipo.bodyLarge)
        }
        "imagen" -> Ilustracion(bloque)
        "fila", "cabecera" -> Fila(pagina, i, bloque, ancho, enlaces)
        else -> texto(tipo.bodyLarge, Modifier.padding(top = 12.dp))
    }
}

/** Empieza estrofa el verso numerado y el rótulo del estribillo. */
private fun abreEstrofa(verso: WolBlock) =
    verso.marker.isNotEmpty() || verso.text.startsWith("(") || verso.text.take(2).let { it.length == 2 && it[0].isDigit() }

/** Una fila de tabla; si las columnas no caben, todas las filas se desplazan a la vez. */
@Composable
private fun Fila(
    pagina: Pagina,
    i: Int,
    bloque: WolBlock,
    ancho: Dp,
    enlaces: Enlaces,
) {
    val columnas = bloque.cells.size
    val dentro = if (bloque.box == 0) ancho else ancho - 36.dp
    val celda = maxOf(dentro / columnas, ANCHO_DE_COLUMNA)
    val borde = MaterialTheme.colorScheme.outlineVariant
    val esCabecera = bloque.type == "cabecera"
    Row(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                drawLine(borde, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
            }
            .horizontalScroll(pagina.lateral(columnas)),
    ) {
        bloque.cells.forEachIndexed { c, html ->
            TextoConBurbuja(
                textoDe(pagina, "$i/$c", html, enlaces.abrir),
                style = if (esCabecera) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium,
                color = if (esCabecera) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.width(celda).padding(end = 10.dp, top = 8.dp, bottom = 8.dp),
            ) { enlace, escrito -> (enlace as? LinkAnnotation.Url)?.let { enlaces.citado(it.url, escrito) } }
        }
    }
}

@Composable
private fun Ilustracion(bloque: WolBlock) {
    val visor = LocalVisor.current
    val ampliable = remember(bloque) { Ampliable(bloque.image, bloque.caption) }
    // Las verticales no se estiran: ocuparían más de una pantalla.
    val parte = when {
        bloque.small -> 0.45f
        bloque.ratio > 0f && bloque.ratio < 1.1f -> 0.6f
        else -> 1f
    }
    Column(
        Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AsyncImage(
            model = bloque.image,
            contentDescription = bloque.alt.ifEmpty { bloque.caption }.ifEmpty { null },
            contentScale = ContentScale.FillWidth,
            onSuccess = { ampliable.pintada = it.painter },
            modifier = Modifier
                .fillMaxWidth(parte)
                .then(if (bloque.ratio > 0f) Modifier.aspectRatio(bloque.ratio) else Modifier)
                .onPlaced { ampliable.lugar = it }
                .graphicsLayer { alpha = if (visor.esLaAbierta(ampliable)) 0f else 1f }
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable { visor.abrir(ampliable) },
        )
        if (bloque.caption.isNotEmpty()) {
            Text(
                bloque.caption,
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(parte).padding(top = 6.dp),
            )
        }
    }
}

/** El HTML de un bloque ya convertido, con sus enlaces; se guarda en la página. */
@Composable
private fun textoDe(
    pagina: Pagina,
    clave: String,
    html: String,
    onEnlace: (url: String, texto: String) -> Unit,
): AnnotatedString {
    val color = MaterialTheme.colorScheme.primary
    val tocar by rememberUpdatedState(onEnlace)
    return remember(pagina, clave, color) {
        val guardado = pagina.textos.getOrPut("${color.value}|$clave") {
            htmlAAnnotatedString(html, TextLinkStyles(SpanStyle(color = color)))
                .let { it.subSequence(0, it.text.trimEnd().length) }
        }
        conOyente(guardado) { url, texto -> tocar(url, texto) }
    }
}

/** Engancha el toque a los enlaces: lo caro (el parseo) se guarda; el oyente es de cada pantalla. */
private fun conOyente(texto: AnnotatedString, onEnlace: (String, String) -> Unit): AnnotatedString =
    texto.mapAnnotations { tramo ->
        val enlace = tramo.item as? LinkAnnotation.Url ?: return@mapAnnotations tramo
        val escrito = texto.text.substring(tramo.start, tramo.end)
        AnnotatedString.Range(
            LinkAnnotation.Url(enlace.url, enlace.styles, LinkInteractionListener { onEnlace(enlace.url, escrito) }),
            tramo.start, tramo.end, tramo.tag,
        )
    }

@Composable
private fun CapituloEsqueleto(modifier: Modifier = Modifier) {
    val pulso = rememberPulso()
    Column(modifier.padding(top = 22.dp), verticalArrangement = Arrangement.spacedBy(28.dp)) {
        ParrafoEsqueleto(1, pulso, Modifier.fillMaxWidth(0.6f), alto = 26.dp)
        repeat(4) { ParrafoEsqueleto(4, pulso, Modifier.fillMaxWidth().height(100.dp)) }
    }
}
