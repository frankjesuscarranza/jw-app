package es.frank.jwtablet.biblioteca

import es.frank.jwtablet.ui.BackHandler
import es.frank.jwtablet.ui.LocalEntorno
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
import es.frank.jwtablet.ui.TextButton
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
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import jw_app_windows.desktop.generated.resources.Res
import jw_app_windows.desktop.generated.resources.ic_biblioteca
import jw_app_windows.desktop.generated.resources.ic_hecho
import es.frank.jwtablet.data.Almacen
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.Biblioteca
import es.frank.jwtablet.ui.Esqueleto
import es.frank.jwtablet.ui.Literata
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.ui.rememberPulso
import kotlinx.coroutines.launch

/**
 * Las publicaciones con PDF, por categorías y con su portada. Tocar una descarga su PDF
 * (de jw.org) o, si ya está, la abre en el visor de la tablet; mantenerla pulsada la
 * elimina. Es un apartado de la Biblioteca: lo demás se lee dentro de la app.
 */
@Composable
internal fun EstanteriaPdf(onVolver: () -> Unit) {
    val entorno = LocalEntorno.current
    val api = remember(entorno) { Api.get(entorno) }
    var pubs by remember { mutableStateOf(Biblioteca.yaCargadas(Api.CODIGO)) }
    var refresco by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) { pubs = Biblioteca.cargar(api) }
    BackHandler(onBack = onVolver)

    Column(Modifier.fillMaxSize()) {
        CabeceraDeBiblioteca(T.pdfParaDescargar, onVolver)
        val lista = pubs
        when {
            lista == null -> EstanteriaEsqueleto()
            lista.isEmpty() -> SinRed()
            else -> Estanteria(lista, refresco) { refresco++ }
        }
    }
}

/** La rejilla de publicaciones, con su portada y un rótulo por categoría. */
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
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        for (categoria in Biblioteca.Categoria.entries) {
            val suyas = pubs.filter { it.categoria == categoria }
            if (suyas.isEmpty()) continue
            item(key = categoria.name, span = { GridItemSpan(maxLineSpan) }) {
                RotuloDeGrupo(Biblioteca.nombre(categoria))
            }
            items(suyas, key = { it.simbolo }) { pub ->
                TarjetaPublicacion(pub, pub.simbolo in descargadas, onCambio)
            }
        }
    }
}

@Composable
private fun EstanteriaEsqueleto() {
    val pulso = rememberPulso()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(List(12) { it }, key = { it }) {
            Esqueleto(Modifier.fillMaxWidth().aspectRatio(1f), pulso, radio = 10.dp)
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
                // La medida de un libro: cuadradas, a las portadas les faltaban el título o los pies.
                .aspectRatio(0.7f)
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
