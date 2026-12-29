package es.frank.jwtablet.video

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import es.frank.jwtablet.data.VideoItem
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.ui.clickable
import jw_app_windows.desktop.generated.resources.Res
import jw_app_windows.desktop.generated.resources.ic_reproducir
import org.jetbrains.compose.resources.painterResource

private val SOMBRA = Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.78f))

/**
 * La vista previa de un vídeo: su foto, el título y lo que dura. Un toque lo pone. Ocupa lo
 * mismo antes de llegar los datos, así que nada se mueve al cargar; sin conexión, un toque
 * lo intenta otra vez.
 */
@Composable
internal fun TarjetaDeVideo(
    clave: String,
    yaListo: (String) -> VideoItem?,
    traer: suspend (String) -> VideoItem?,
    modifier: Modifier = Modifier,
) {
    var video by remember(clave) { mutableStateOf(yaListo(clave)) }
    var fallo by remember(clave) { mutableStateOf(false) }
    var intento by remember(clave) { mutableIntStateOf(0) }
    LaunchedEffect(clave, intento) {
        if (video != null) return@LaunchedEffect
        fallo = false
        video = traer(clave)
        fallo = video == null
    }
    val listo = video
    Box(
        modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(enabled = listo != null || fallo, onClickLabel = T.reproducir) {
                if (listo != null) Cine.poner(listo) else intento++
            },
        contentAlignment = Alignment.Center,
    ) {
        if (listo == null) {
            if (fallo) {
                Text(
                    "${T.videoNoCargado}\n${T.reintentar}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp),
                )
            }
            return@Box
        }
        AsyncImage(
            model = listo.miniatura,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(SOMBRA))
        Box(
            Modifier.size(64.dp).background(Color.Black.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(Res.drawable.ic_reproducir),
                contentDescription = T.reproducir,
                tint = Color.White,
                modifier = Modifier.size(36.dp),
            )
        }
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                listo.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            Text(listo.tiempo, style = MaterialTheme.typography.labelLarge, color = Color.White)
        }
    }
}
