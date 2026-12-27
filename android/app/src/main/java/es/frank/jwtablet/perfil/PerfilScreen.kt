package es.frank.jwtablet.perfil

import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import es.frank.jwtablet.data.Almacen
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.OutlinedTextField
import es.frank.jwtablet.ui.T
import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.inicio.InicioViewModel
import es.frank.jwtablet.navegacion.Historial
import es.frank.jwtablet.ui.Literata

/** Perfil: los ajustes de la aplicación, empezando por el idioma del contenido. */
@Composable
fun PerfilScreen(inicio: InicioViewModel) {
    val contexto = LocalContext.current
    val api = remember(contexto) { Api.get(contexto) }
    val ui by inicio.ui.collectAsStateWithLifecycle()
    val tenue = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(start = 32.dp, end = 32.dp, top = 24.dp, bottom = 32.dp),
        ) {
            Text(
                text = T.ajustes,
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = Literata,
                fontWeight = FontWeight.SemiBold,
            )

            Etiqueta(T.idiomaDeLaApp, Modifier.padding(top = 28.dp))
            Text(
                text = T.idiomaExplica,
                style = MaterialTheme.typography.bodyMedium,
                color = tenue,
                modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
            )
            Api.IDIOMAS.forEach { (simbolo, codigo, nombre) ->
                val elegido = api.simbolo == simbolo
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !elegido) {
                            api.cambiarIdioma(simbolo, codigo)
                            Historial.vaciar()
                            // Todo el contenido cambia: la forma limpia es empezar de cero.
                            (contexto as? ComponentActivity)?.let {
                                it.viewModelStore.clear()
                                it.recreate()
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    RadioButton(selected = elegido, onClick = null)
                    Text(
                        text = nombre,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }

            Etiqueta(T.descargas, Modifier.padding(top = 30.dp))
            // Lo que hay guardado y cuánto ocupa, con su botón para eliminarlo. Los pesos se
            // miran fuera del hilo de interfaz y se repiten al descargar, eliminar o mover.
            var refresco by remember { mutableIntStateOf(0) }
            val alcance = rememberCoroutineScope()
            val pesos by produceState<Triple<String, String, String>?>(null, ui.libroGuardado, ui.descargando, refresco) {
                value = withContext(Dispatchers.IO) {
                    runCatching {
                        Triple(
                            Almacen.humano(Almacen.pesoTextoDiario(contexto)),
                            Almacen.humano(Almacen.pesoBiblia(contexto)).takeIf { Almacen.pesoBiblia(contexto) > 0L } ?: "",
                            Almacen.humano(Almacen.libre(Almacen.carpetaTextoDiario(contexto).parentFile!!)),
                        )
                    }.getOrNull()
                }
            }
            if (ui.libroGuardado) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        text = T.textoDiarioDescarga(ui.fecha.year, pesos?.first ?: "…"),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onClick = inicio::borrar) { Text(T.eliminar) }
                }
            } else {
                Text(
                    text = T.libroNoGuardado(ui.fecha.year),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tenue,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (!pesos?.second.isNullOrEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = T.bibliaDescarga(pesos?.second.orEmpty()),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(
                        onClick = { alcance.launch { Almacen.borrarBiblia(contexto); refresco++ } },
                    ) { Text(T.eliminar) }
                }
            }
            pesos?.third?.let {
                Text(
                    text = T.libreDispositivo(it),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tenue,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            // Solo si el dispositivo tiene un almacenamiento adicional (tarjeta SD o USB).
            val adicional = remember { Almacen.adicional(contexto) }
            if (adicional != null) {
                var enAdicional by remember { mutableStateOf(Almacen.enAdicional(contexto)) }
                var moviendo by remember { mutableStateOf(false) }
                var errorMover by remember { mutableStateOf<String?>(null) }
                Text(
                    text = T.dondeGuardar,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 16.dp, bottom = 6.dp),
                )
                listOf(false to T.almacenInterno, true to T.almacenAdicional(Almacen.humano(Almacen.libre(adicional)))).forEach { (externo, nombre) ->
                    val elegido = enAdicional == externo
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !elegido && !moviendo) {
                                alcance.launch {
                                    moviendo = true
                                    errorMover = Almacen.mover(contexto, externo)
                                    enAdicional = Almacen.enAdicional(contexto)
                                    moviendo = false
                                    refresco++
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        RadioButton(selected = elegido, onClick = null)
                        Text(
                            text = nombre,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
                errorMover?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
            Etiqueta(T.servidor, Modifier.padding(top = 30.dp))
            Text(
                text = T.servidorExplica,
                style = MaterialTheme.typography.bodyMedium,
                color = tenue,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
            )
            var url by remember { mutableStateOf(api.baseUrl) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { api.baseUrl = url; url = api.baseUrl },
                    enabled = url.isNotBlank() && url.trim().trimEnd('/') != api.baseUrl,
                ) { Text(T.guardar) }
                if (api.baseUrl != Api.URL_POR_DEFECTO || url.trim().trimEnd('/') != Api.URL_POR_DEFECTO) {
                    TextButton(onClick = { api.baseUrl = Api.URL_POR_DEFECTO; url = api.baseUrl }) {
                        Text(T.restaurar)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun Etiqueta(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.5.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}
