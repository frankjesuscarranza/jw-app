package es.frank.jwtablet.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import es.frank.jwtablet.data.Almacen
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.Book
import es.frank.jwtablet.data.Envelope
import es.frank.jwtablet.desktop.ui.JwDesktopTheme
import es.frank.jwtablet.plataforma.EntornoPlataforma
import es.frank.jwtablet.plataforma.RutasLinux
import es.frank.jwtablet.plataforma.crearEntornoLinux
import es.frank.jwtablet.ui.T
import kotlinx.coroutines.launch

fun main() = application {
    val entorno = remember { crearEntornoLinux() }
    val api = remember { Api.get(entorno) }
    Window(
        onCloseRequest = ::exitApplication,
        title = "JW App — Linux",
        icon = painterResource("icono-jw-app.png"),
        state = rememberWindowState(size = DpSize(1180.dp, 780.dp)),
    ) {
        JwDesktopTheme {
            PantallaArranqueLinux(entorno, api)
        }
    }
}

@Composable
private fun PantallaArranqueLinux(entorno: EntornoPlataforma, api: Api) {
    // Suscripción reactiva al idioma: recomponer sin Activity.recreate()
    val idiomaActivo by entorno.preferencias.idiomaObservado.collectAsState()
    val alcance = rememberCoroutineScope()
    var estadoPrueba by remember { mutableStateOf<String?>(null) }
    var probando by remember { mutableStateOf(false) }

    val rutasLinux = entorno.rutas as? RutasLinux
    val libreTexto = remember(idiomaActivo) {
        Almacen.humano(Almacen.libre(entorno.rutas, entorno.rutas.carpetaDatos))
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "JW App · Port Linux (${idiomaActivo.uppercase()})",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "${T.inicio} · ${T.biblia} · ${T.biblioteca} · ${T.reuniones} · ${T.ajustes}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(T.idiomaDeLaApp, style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Api.IDIOMAS.forEach { (simbolo, codigo, nombre) ->
                                FilterChip(
                                    selected = idiomaActivo == simbolo,
                                    onClick = { api.cambiarIdioma(simbolo, codigo) },
                                    label = { Text(nombre) },
                                )
                            }
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("Directorios XDG Linux", style = MaterialTheme.typography.titleSmall)
                        rutasLinux?.let {
                            Text("Config: ${it.carpetaConfig.absolutePath}", style = MaterialTheme.typography.bodyMedium)
                        }
                        Text("Datos: ${entorno.rutas.carpetaDatos.absolutePath}", style = MaterialTheme.typography.bodyMedium)
                        Text("Caché: ${entorno.rutas.carpetaCache.absolutePath}", style = MaterialTheme.typography.bodyMedium)
                        Text(T.libreDispositivo(libreTexto), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Verificación del motor integrado (FuentesDirectas)", style = MaterialTheme.typography.titleSmall)
                        Button(
                            enabled = !probando,
                            onClick = {
                                probando = true
                                estadoPrueba = "Consultando índice de libros (${api.bibliaSimbolo})…"
                                alcance.launch {
                                    val r = api.getCached("/api/v1/bible/${api.bibliaSimbolo}/books", 30 * Api.DIA)
                                    estadoPrueba = if (r.ok) {
                                        val total = runCatching {
                                            api.json.decodeFromString<Envelope<Map<String, Book>>>(r.body).data.orEmpty().size
                                        }.getOrDefault(0)
                                        "OK (${r.ms} ms) — $total libros bíblicos cargados y cacheados en XDG_CACHE_HOME."
                                    } else {
                                        api.describe(r)
                                    }
                                    probando = false
                                }
                            },
                        ) {
                            Text(if (probando) T.comprobando else "Probar carga de libros de la Biblia")
                        }
                        estadoPrueba?.let {
                            Spacer(Modifier.height(2.dp))
                            Text(it, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
