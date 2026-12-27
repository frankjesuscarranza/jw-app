package es.frank.jwtablet.biblioteca

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import es.frank.jwtablet.R
import es.frank.jwtablet.data.Almacen
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.Biblioteca
import es.frank.jwtablet.ui.Esqueleto
import es.frank.jwtablet.ui.Literata
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.ui.rememberPulso
import kotlinx.coroutines.launch

/**
 * La Biblioteca: estanterías de publicaciones por categoría, con su portada.
 * Tocar una la descarga (PDF de jw.org) o, si ya está, la abre en el visor de
 * la tablet; mantenerla pulsada permite eliminar la descarga.
 */
@Composable
fun BibliotecaScreen() {
    val contexto = LocalContext.current
    val api = remember { Api.get(contexto) }
    var pubs by remember { mutableStateOf<List<Biblioteca.Publicacion>?>(null) }
    var refresco by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) { pubs = Biblioteca.cargar(api) }

    val lista = pubs
    when {
        lista == null -> Estanteria(esqueleto = true)
        lista.isEmpty() -> SinRed()
        else -> Estanteria(lista, refresco) { refresco++ }
    }
}

/** La rejilla; con [esqueleto] pinta huecos del tamaño de las portadas mientras carga. */
@Composable
private fun Estanteria(
    pubs: List<Biblioteca.Publicacion> = emptyList(),
    refresco: Int = 0,
    esqueleto: Boolean = false,
    onCambio: () -> Unit = {},
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (esqueleto) {
            items(List(8) { it }, key = { "hueco$it" }) { HuecoDeCarga() }
            return@LazyVerticalGrid
        }
        for (categoria in Biblioteca.Categoria.entries) {
            val deLaCategoria = pubs.filter { it.categoria == categoria }
            if (deLaCategoria.isEmpty()) continue
            item(key = "cat${categoria.name}", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    Biblioteca.nombre(categoria).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = MaterialTheme.typography.labelMedium.letterSpacing * 2,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            items(deLaCategoria, key = { it.simbolo }) { pub ->
                TarjetaPublicacion(pub, refresco, onCambio)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TarjetaPublicacion(
    pub: Biblioteca.Publicacion,
    refresco: Int,
    onCambio: () -> Unit,
) {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    var descargando by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var confirmarBorrado by remember { mutableStateOf(false) }
    val descargada = remember(refresco, pub.simbolo) {
        Biblioteca.archivo(contexto, pub.simbolo).isFile
    }

    Column(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = click@{
                    if (descargando) return@click
                    aviso = null
                    if (descargada) {
                        if (!Biblioteca.abrir(contexto, pub.simbolo)) aviso = T.sinVisorPdf
                        return@click
                    }
                    descargando = true
                    alcance.launch {
                        val bien = Biblioteca.descargar(contexto, pub)
                        descargando = false
                        if (bien) onCambio() else aviso = T.noSeDescargo
                    }
                },
                onLongClick = { if (descargada) confirmarBorrado = true },
            )
            .padding(6.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            if (pub.portada != null) {
                AsyncImage(
                    model = ImageRequest.Builder(contexto).data(pub.portada).crossfade(false).build(),
                    contentDescription = pub.titulo,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (descargando) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator(Modifier.size(34.dp)) }
            } else if (descargada) {
                Icon(
                    painterResource(R.drawable.ic_hecho),
                    contentDescription = T.descargado,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(50))
                        .padding(4.dp)
                        .size(16.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            pub.titulo,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = Literata,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            aviso ?: if (descargada) T.descargado else Almacen.humano(pub.pdfBytes),
            style = MaterialTheme.typography.bodySmall,
            color = if (aviso != null) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }

    if (confirmarBorrado) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text(pub.titulo) },
            text = { Text(T.eliminarDescarga) },
            confirmButton = {
                TextButton(onClick = {
                    Biblioteca.eliminar(contexto, pub.simbolo)
                    confirmarBorrado = false
                    onCambio()
                }) { Text(T.eliminar) }
            },
            dismissButton = {
                TextButton(onClick = { confirmarBorrado = false }) { Text(T.cancelar) }
            },
        )
    }
}

/** El hueco gris de una tarjeta mientras llega el catálogo. */
@Composable
private fun HuecoDeCarga() {
    val pulso = rememberPulso()
    Column(Modifier.padding(6.dp)) {
        Esqueleto(Modifier.fillMaxWidth().aspectRatio(1f), pulso, radio = 10.dp)
        Spacer(Modifier.height(10.dp))
        Esqueleto(Modifier.fillMaxWidth(0.8f).height(14.dp), pulso, radio = 7.dp)
    }
}

/** No llegó ni una publicación: casi seguro, sin conexión con el servidor. */
@Composable
private fun SinRed() {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_biblioteca),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(18.dp))
        Text(
            T.biblioteca,
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = Literata,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            T.bibliotecaSinRed,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
