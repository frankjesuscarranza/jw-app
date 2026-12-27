package es.frank.jwtablet.estudio

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.size.Scale
import es.frank.jwtablet.R
import es.frank.jwtablet.ui.T
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Ajustes → Perfil: nombre, foto y día de estudio. Todo se queda en el dispositivo. */
@Composable
fun AjustesPerfil() {
    val contexto = LocalContext.current
    val almacen = remember(contexto) { AlmacenEstudios.get(contexto) }
    val cuaderno by almacen.cuaderno.collectAsStateWithLifecycle()
    val alcance = rememberCoroutineScope()
    var falloFoto by remember { mutableStateOf(false) }

    fun ponerFoto(nueva: String?) {
        val anterior = almacen.cuaderno.value.foto
        almacen.cambiar { it.copy(foto = nueva) }
        anterior?.let { File(contexto.filesDir, it).delete() }
    }
    // El selector del sistema solo entrega la foto elegida: no hace falta permiso para verlas todas.
    val selector = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) alcance.launch {
            val guardada = guardarFoto(contexto.applicationContext, uri)
            falloFoto = guardada == null
            if (guardada != null) ponerFoto(guardada)
        }
    }
    val elegirFoto = { selector.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        FotoPerfil(
            cuaderno.nombre,
            cuaderno.foto,
            72.dp,
            Modifier.clip(CircleShape).clickable(onClickLabel = T.elegirFoto, role = Role.Button, onClick = elegirFoto),
        )
        Column(Modifier.padding(start = 12.dp)) {
            TextButton(onClick = elegirFoto) { Text(if (cuaderno.foto == null) T.elegirFoto else T.cambiarFoto) }
            if (cuaderno.foto != null) TextButton(onClick = { ponerFoto(null) }) { Text(T.quitarFoto) }
        }
    }
    if (falloFoto) {
        Text(T.fotoNoValida, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
    }
    // Como en las notas: el texto vive aquí para que el cursor no salte al escribir.
    var nombre by remember { mutableStateOf(cuaderno.nombre) }
    OutlinedTextField(
        value = nombre,
        onValueChange = { v ->
            nombre = v
            almacen.cambiar { it.copy(nombre = v.trim()) }
        },
        label = { Text(T.nombre) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
    )
    DiaDeEstudio(cuaderno.dia) { dia -> almacen.cambiar { it.cambiarDia(dia) } }
}

/** La foto de perfil en un círculo; sin foto, la inicial del nombre o una silueta. */
@Composable
internal fun FotoPerfil(nombre: String, foto: String?, lado: Dp, modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.size(lado),
    ) {
        Box(contentAlignment = Alignment.Center) {
            when {
                foto != null -> AsyncImage(
                    model = File(contexto.filesDir, foto),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                nombre.isNotBlank() -> Text(
                    text = nombre.take(1).uppercase(),
                    style = if (lado > 48.dp) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium,
                )
                else -> Icon(painterResource(R.drawable.ic_perfil), contentDescription = null, modifier = Modifier.size(lado / 2))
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

private const val LADO_FOTO = 512

/**
 * Copia la foto elegida, reducida, a los archivos de la app y devuelve su nombre; null si no
 * se pudo leer. Cada foto lleva un nombre distinto para que no se enseñe la anterior.
 */
private suspend fun guardarFoto(contexto: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    try {
        val peticion = ImageRequest.Builder(contexto)
            .data(uri).size(LADO_FOTO).scale(Scale.FILL).allowHardware(false).build()
        val imagen = contexto.imageLoader.execute(peticion).drawable ?: return@withContext null
        val nombre = "perfil-${System.currentTimeMillis()}.jpg"
        File(contexto.filesDir, nombre).outputStream().use {
            imagen.toBitmap().compress(Bitmap.CompressFormat.JPEG, 88, it)
        }
        nombre
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}
