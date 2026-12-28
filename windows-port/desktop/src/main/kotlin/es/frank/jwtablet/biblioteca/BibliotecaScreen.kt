package es.frank.jwtablet.biblioteca

import es.frank.jwtablet.ui.BackHandler
import es.frank.jwtablet.ui.LocalEntorno
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import jw_app_windows.desktop.generated.resources.Res
import jw_app_windows.desktop.generated.resources.ic_atras
import jw_app_windows.desktop.generated.resources.ic_biblioteca
import jw_app_windows.desktop.generated.resources.ic_cancionero
import jw_app_windows.desktop.generated.resources.ic_folleto
import jw_app_windows.desktop.generated.resources.ic_hecho
import jw_app_windows.desktop.generated.resources.ic_libro
import jw_app_windows.desktop.generated.resources.ic_revista
import es.frank.jwtablet.data.Almacen
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.Biblioteca
import es.frank.jwtablet.ui.Esqueleto
import es.frank.jwtablet.ui.Literata
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.ui.rememberPulso
import kotlinx.coroutines.launch

/**
 * La Biblioteca en dos pasos, como una estantería de verdad: primero las categorías
 * en recuadros (libros, revistas, folletos, cancionero) y, al entrar en una, sus
 * publicaciones con portada. Tocar una publicación descarga su PDF (de jw.org) o,
 * si ya está, la abre en el visor de la tablet; mantenerla pulsada la elimina.
 */
@Composable
fun BibliotecaScreen() {
    val entorno = LocalEntorno.current
    val api = remember(entorno) { Api.get(entorno) }
    var pubs by remember { mutableStateOf<List<Biblioteca.Publicacion>?>(null) }
    var refresco by remember { mutableIntStateOf(0) }
    var abierta by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { pubs = Biblioteca.cargar(api) }
    BackHandler(enabled = abierta != null) { abierta = null }

    val lista = pubs
    val categoria = abierta?.let { nombre -> Biblioteca.Categoria.entries.find { it.name == nombre } }
    when {
        lista == null -> Recuadros(esqueleto = true)
        lista.isEmpty() -> SinRed()
        categoria == null -> Recuadros(lista) { abierta = it.name }
        else -> Column(Modifier.fillMaxSize()) {
            CabeceraCategoria(categoria) { abierta = null }
            Estanteria(lista.filter { it.categoria == categoria }, refresco) { refresco++ }
        }
    }
}

/** Las categorías, un recuadro cada una; con [esqueleto] pinta huecos mientras carga. */
@Composable
private fun Recuadros(
    pubs: List<Biblioteca.Publicacion> = emptyList(),
    esqueleto: Boolean = false,
    onAbrir: (Biblioteca.Categoria) -> Unit = {},
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(330.dp),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (esqueleto) {
            items(List(4) { it }, key = { "hueco$it" }) {
                Esqueleto(Modifier.fillMaxWidth().height(88.dp), rememberPulso(), radio = 16.dp)
            }
            return@LazyVerticalGrid
        }
        val categorias = Biblioteca.Categoria.entries.filter { c -> pubs.any { it.categoria == c } }
        items(categorias, key = { it.name }) { categoria ->
            Recuadro(categoria, pubs.count { it.categoria == categoria }, onAbrir)
        }
    }
}

/** Un recuadro de categoría: icono, nombre y cuántas publicaciones tiene. */
@Composable
private fun Recuadro(
    categoria: Biblioteca.Categoria,
    cuantas: Int,
    onAbrir: (Biblioteca.Categoria) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable { onAbrir(categoria) }
            .padding(horizontal = 22.dp, vertical = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(icono(categoria)),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.width(18.dp))
        Column {
            Text(
                Biblioteca.nombre(categoria),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = Literata,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                T.nPublicaciones(cuantas),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun icono(categoria: Biblioteca.Categoria): DrawableResource = when (categoria) {
    Biblioteca.Categoria.LIBROS -> Res.drawable.ic_libro
    Biblioteca.Categoria.REVISTAS -> Res.drawable.ic_revista
    Biblioteca.Categoria.FOLLETOS -> Res.drawable.ic_folleto
    Biblioteca.Categoria.CANCIONERO -> Res.drawable.ic_cancionero
}

/** La flecha de volver y el nombre de la categoría abierta. */
@Composable
private fun CabeceraCategoria(categoria: Biblioteca.Categoria, onVolver: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp, end = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onVolver) {
            Icon(
                painterResource(Res.drawable.ic_atras),
                contentDescription = T.volverA(T.biblioteca),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            Biblioteca.nombre(categoria),
            style = MaterialTheme.typography.titleLarge,
            fontFamily = Literata,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** La rejilla de publicaciones de una categoría, con su portada. */
@Composable
private fun Estanteria(
    pubs: List<Biblioteca.Publicacion>,
    refresco: Int,
    onCambio: () -> Unit,
) {
    // Una sola lectura del directorio para toda la rejilla (antes, un isFile por tarjeta
    // cada vez que entraba en pantalla) y un solo pulso compartido por los esqueletos.
    val entorno = LocalEntorno.current
    val descargadas = remember(refresco) { Biblioteca.descargadas(entorno.rutas) }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(pubs, key = { it.simbolo }) { pub ->
            TarjetaPublicacion(pub, pub.simbolo in descargadas, onCambio)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TarjetaPublicacion(
    pub: Biblioteca.Publicacion,
    descargada: Boolean,
    onCambio: () -> Unit,
) {
    val entorno = LocalEntorno.current
    val plataforma = LocalPlatformContext.current
    val alcance = rememberCoroutineScope()
    var descargando by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var confirmarBorrado by remember { mutableStateOf(false) }

    Column(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = click@{
                    if (descargando) return@click
                    aviso = null
                    if (descargada) {
                        if (!Biblioteca.abrir(entorno, pub.simbolo)) aviso = T.sinVisorPdf
                        return@click
                    }
                    descargando = true
                    alcance.launch {
                        val bien = Biblioteca.descargar(entorno.rutas, pub)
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
                var cargada by remember(pub.portada) { mutableStateOf(false) }
                if (!cargada) {
                    // Esqueleto pulsante mientras llega; la imagen entra con su fundido.
                    Esqueleto(Modifier.fillMaxSize(), rememberPulso(), radio = 0.dp)
                }
                AsyncImage(
                    model = ImageRequest.Builder(plataforma).data(pub.portada).build(),
                    contentDescription = pub.titulo,
                    contentScale = ContentScale.Crop,
                    onSuccess = { cargada = true },
                    onError = { cargada = true },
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
                    painterResource(Res.drawable.ic_hecho),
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
                    Biblioteca.eliminar(entorno.rutas, pub.simbolo)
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

/** No llegó ni una publicación: casi seguro, sin conexión con el servidor. */
@Composable
private fun SinRed() {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painterResource(Res.drawable.ic_biblioteca),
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
