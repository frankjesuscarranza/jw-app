package es.frank.jwtablet.pruebas

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.HttpResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import java.time.LocalDate

/** Un botón de la pantalla: nombre visible, grupo y ruta de la API. */
data class Endpoint(val group: String, val name: String, val path: String)

data class Resultado(
    val nombre: String,
    val http: HttpResult,
    val lineas: List<String>,
    val recortado: Boolean,
)

data class PruebasUi(
    val url: String = "",
    val ruta: String = "/api/v1/bible/es/19/23",
    val enCurso: String? = null,
    val resultado: Resultado? = null,
)

private const val MAX_LINEAS = 3000

class PruebasViewModel(app: Application) : AndroidViewModel(app) {

    private val api = Api.get(app)
    private val bonito = Json { prettyPrint = true; prettyPrintIndent = "  " }

    private val _ui = MutableStateFlow(PruebasUi(url = api.baseUrl))
    val ui: StateFlow<PruebasUi> = _ui.asStateFlow()

    private var job: Job? = null

    val endpoints: List<Endpoint> = run {
        val hoy = LocalDate.now()
        val anio = hoy.year
        val mes = hoy.monthValue
        // La Guía de actividades sale cada dos meses: enero, marzo, mayo…
        val mesGuia = if (mes % 2 == 0) mes - 1 else mes
        val s = Api.SIMBOLO
        val c = Api.CODIGO
        listOf(
            Endpoint("Servidor", "Estado del servidor", "/api/health"),
            Endpoint("Biblia", "Libros de la Biblia", "/api/v1/bible/$s/books"),
            Endpoint("Biblia", "Juan 3:16", "/api/v1/bible/$s/43/3/16"),
            Endpoint("Biblia", "Mateo 1 (capítulo)", "/api/v1/bible/$s/40/1"),
            Endpoint("Biblia", "2 Juan (libro entero)", "/api/v1/bible/$s/63"),
            Endpoint("Biblia", "Investigación de Mateo 1", "/api/v1/wol/research?book=40&chapter=1&wtlocale=$c"),
            Endpoint("Textos", "Texto del año $anio", "/api/v1/wol/yeartext?wtlocale=$c&year=$anio"),
            Endpoint("Textos", "Texto diario de hoy", "/api/v1/daily-text?langwritten=$c&date=${java.time.LocalDate.now()}"),
            Endpoint("Textos", "Texto diario (año $anio entero)", "/api/v1/daily-text/year?langwritten=$c&year=$anio"),
            Endpoint("Reuniones", "Reunión de esta semana", "/api/v1/meeting?langwritten=$c"),
            Endpoint("Reuniones", "Programa de la semana", "/api/v1/meeting/schedule?langwritten=$c"),
            Endpoint("Publicaciones", "Guía de actividades", "/api/v1/pub-media/workbook?langwritten=$c&year=$anio&month=$mesGuia"),
            Endpoint("Publicaciones", "La Atalaya", "/api/v1/pub-media/watchtower?langwritten=$c&year=$anio&month=$mes"),
            Endpoint("Publicaciones", "Artículos de La Atalaya", "/api/v1/pub-media/watchtower/articles?langwritten=$c&year=$anio&month=$mes"),
            Endpoint("Publicaciones", "Biblia de estudio (archivos)", "/api/v1/pub-media/publication?pub=nwtsty&langwritten=$c"),
            Endpoint("Multimedia", "Categorías de vídeo", "/api/v1/mediator/categories/$c"),
            Endpoint("Idiomas", "Idiomas (Mediator)", "/api/v1/mediator/languages/$c"),
            Endpoint("Idiomas", "Idiomas de jw.org", "/api/v1/jw/$s/languages"),
        )
    }

    fun setUrl(value: String) = _ui.update { it.copy(url = value) }

    fun setRuta(value: String) = _ui.update { it.copy(ruta = value) }

    /** Guarda la dirección del servidor y comprueba que responde. */
    fun guardarUrl() {
        api.baseUrl = _ui.value.url
        _ui.update { it.copy(url = api.baseUrl) }
        probar("Estado del servidor", "/api/health")
    }

    fun probarRuta() {
        val ruta = _ui.value.ruta.trim()
        if (ruta.isEmpty()) return
        probar("Ruta libre", if (ruta.startsWith("/") || ruta.startsWith("http")) ruta else "/$ruta")
    }

    fun probar(nombre: String, path: String) {
        job?.cancel()
        _ui.update { it.copy(enCurso = nombre) }
        job = viewModelScope.launch {
            val r = api.get(path)
            val (lineas, recortado) = withContext(Dispatchers.Default) { formatear(r) }
            _ui.update { it.copy(enCurso = null, resultado = Resultado(nombre, r, lineas, recortado)) }
        }
    }

    private fun formatear(r: HttpResult): Pair<List<String>, Boolean> {
        if (r.error != null) return listOf(r.error) to false
        val texto = runCatching {
            bonito.encodeToString(JsonElement.serializer(), bonito.parseToJsonElement(r.body))
        }.getOrDefault(r.body)
        val lineas = texto.lineSequence().take(MAX_LINEAS + 1).toList()
        return if (lineas.size > MAX_LINEAS) lineas.take(MAX_LINEAS) to true else lineas to false
    }
}

@Composable
fun PruebasScreen(vm: PruebasViewModel = viewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= 840.dp) {
            Row(Modifier.fillMaxSize()) {
                Botonera(ui, vm, Modifier.width(360.dp).fillMaxHeight())
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Respuesta(ui, Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Botonera(ui, vm, Modifier.weight(1f).fillMaxWidth())
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Respuesta(ui, Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

@Composable
private fun Botonera(ui: PruebasUi, vm: PruebasViewModel, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val grupos = vm.endpoints.groupBy { it.group }

    LazyColumn(
        modifier = modifier.background(scheme.surfaceContainerLow),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text("Pruebas de la API", style = MaterialTheme.typography.titleLarge)
            Text(
                "Cada botón hace una petición al servidor y enseña la respuesta.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
        }
        item {
            OutlinedTextField(
                value = ui.url,
                onValueChange = vm::setUrl,
                label = { Text("Dirección del servidor") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { vm.guardarUrl() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Button(onClick = vm::guardarUrl, modifier = Modifier.fillMaxWidth()) {
                Text("Guardar y comprobar conexión")
            }
        }

        grupos.forEach { (grupo, lista) ->
            item(key = "g-$grupo") { Etiqueta(grupo) }
            items(lista, key = { it.path }) { e ->
                FilledTonalButton(
                    onClick = { vm.probar(e.name, e.path) },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(e.name, modifier = Modifier.weight(1f))
                    if (ui.enCurso == e.name) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                }
            }
        }

        item(key = "g-libre") { Etiqueta("Ruta libre") }
        item {
            OutlinedTextField(
                value = ui.ruta,
                onValueChange = vm::setRuta,
                label = { Text("Ruta") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { vm.probarRuta() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            FilledTonalButton(onClick = vm::probarRuta, modifier = Modifier.fillMaxWidth()) {
                Text("Probar esta ruta")
            }
        }
    }
}

@Composable
private fun Etiqueta(texto: String) {
    Text(
        text = texto.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(top = 16.dp, bottom = 2.dp),
    )
}

@Composable
private fun Respuesta(ui: PruebasUi, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val r = ui.resultado

    Column(modifier) {
        if (r == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (ui.enCurso != null) {
                    CircularProgressIndicator()
                } else {
                    Text(
                        "Pulsa un botón para ver la respuesta.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            return@Column
        }

        val bien = r.http.ok
        val verde = Color(0xFF2E7D4F)
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (bien) verde else scheme.error,
                    contentColor = Color.White,
                ) {
                    Text(
                        text = if (r.http.error != null) "SIN CONEXIÓN" else r.http.code.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(r.nombre, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (ui.enCurso != null) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            }
            Text(
                text = "${r.http.ms} ms · ${tamano(r.http.body.length)}",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                text = r.http.url,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = scheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HorizontalDivider(color = scheme.outlineVariant)

        SelectionContainer(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().horizontalScroll(rememberScrollState()),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
            ) {
                items(r.lineas.size) { i ->
                    Text(
                        text = r.lineas[i],
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        softWrap = false,
                        color = scheme.onSurface,
                    )
                }
                if (r.recortado) {
                    item {
                        Text(
                            "… respuesta recortada a $MAX_LINEAS líneas",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp).height(24.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun tamano(caracteres: Int): String = when {
    caracteres >= 1_000_000 -> "%.1f MB".format(caracteres / 1_000_000.0)
    caracteres >= 1_000 -> "%.1f KB".format(caracteres / 1_000.0)
    else -> "$caracteres B"
}
