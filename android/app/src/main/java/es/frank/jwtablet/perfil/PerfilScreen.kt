package es.frank.jwtablet.perfil

import es.frank.jwtablet.ui.ALTO_DE_BARRA
import es.frank.jwtablet.ui.BarraAzul
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.collectAsState
import es.frank.jwtablet.data.DescargadorBiblia
import androidx.compose.material3.LinearProgressIndicator
import es.frank.jwtablet.R
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.reuniones.DiasDeReunion
import es.frank.jwtablet.reuniones.Reunion
import es.frank.jwtablet.ui.Apariencia
import es.frank.jwtablet.ui.SelectorDeLetra
import es.frank.jwtablet.ui.Tema
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.semantics.Role
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.frank.jwtablet.data.Actualizador
import es.frank.jwtablet.data.Almacen
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.inicio.InicioViewModel
import es.frank.jwtablet.navegacion.Historial
import es.frank.jwtablet.ui.Literata
import java.time.DayOfWeek
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ajustes de la aplicación: perfil, avisos, idioma, descargas y servidor. */
@Composable
fun PerfilScreen(inicio: InicioViewModel, onPruebas: () -> Unit = {}) {
    val contexto = LocalContext.current
    val api = remember(contexto) { Api.get(contexto) }
    val ui by inicio.ui.collectAsStateWithLifecycle()
    val tenue = MaterialTheme.colorScheme.onSurfaceVariant
    // Lo que se ha pedido eliminar, mientras se pregunta: volver a bajar una Biblia cuesta un rato.
    var porEliminar by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    porEliminar?.let { (nombre, eliminar) ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text(T.eliminarDescarga, style = MaterialTheme.typography.titleLarge) },
            text = { Text(nombre, style = MaterialTheme.typography.bodyLarge) },
            confirmButton = { TextButton(onClick = { porEliminar = null; eliminar() }) { Text(T.eliminar) } },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text(T.cancelar) } },
        )
    }

    Column(Modifier.fillMaxSize()) {
    BarraAzul {
        Box(contentAlignment = Alignment.Center) {
            Row(
                Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .heightIn(min = ALTO_DE_BARRA)
                    .padding(horizontal = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = T.ajustes,
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = Literata,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.weight(1f))
                // La versión instalada, discreta, arriba a la derecha.
                val version = remember {
                    runCatching {
                        contexto.packageManager.getPackageInfo(contexto.packageName, 0).versionName
                    }.getOrNull()
                }
                version?.let {
                    Text(
                        text = "v$it",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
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
            Etiqueta(T.lectura)
            Tarjeta {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(T.tamanoLetra, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    SelectorDeLetra()
                }
                Text(
                    text = T.letraExplica,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tenue,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Text(
                    text = T.letraMuestra,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = Apariencia.letra.sp,
                        lineHeight = (Apariencia.letra * 1.5f).sp,
                    ),
                    modifier = Modifier.padding(top = 12.dp, bottom = 10.dp),
                )
                Separador()
                Text(T.tema, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 12.dp, bottom = 2.dp))
                Tema.entries.forEach { tema ->
                    FilaElegible(nombre = T.tema(tema), elegido = Apariencia.tema == tema) { Apariencia.elegirTema(tema) }
                }
            }

            Etiqueta(T.reuniones, Modifier.padding(top = 28.dp))
            Tarjeta {
                Text(
                    text = T.diasExplica,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tenue,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                FilaDeDia(T.vidaYMinisterio, Reunion.VIDA_Y_MINISTERIO)
                Separador()
                FilaDeDia(T.estudioAtalaya, Reunion.ATALAYA)
            }

            Etiqueta(T.idiomaDeLaApp, Modifier.padding(top = 28.dp))
            Tarjeta {
                Text(
                    text = T.idiomaExplica,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tenue,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                Api.IDIOMAS.forEach { (simbolo, codigo, nombre) ->
                    FilaElegible(nombre = nombre, elegido = api.simbolo == simbolo) {
                        api.cambiarIdioma(simbolo, codigo)
                        Historial.vaciar()
                        // Todo el contenido cambia: la forma limpia es empezar de cero.
                        (contexto as? ComponentActivity)?.let {
                            it.viewModelStore.clear()
                            it.recreate()
                        }
                    }
                }
            }

            Etiqueta(T.idiomaBiblia, Modifier.padding(top = 28.dp))
            // Los pesos y estados de descarga se refrescan con este contador compartido
            // entre la tarjeta del idioma y la de Descargas.
            var refresco by remember { mutableIntStateOf(0) }
            val alcance = rememberCoroutineScope()
            val progresoBiblia by DescargadorBiblia.progreso.collectAsState()
            Tarjeta {
                Text(
                    text = T.idiomaBibliaExplica,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tenue,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
                val descargando = progresoBiblia?.let { it.error == null && !it.terminada } == true
                // La marca se mira en disco: fuera del hilo de interfaz, como los pesos.
                val completa by produceState(false, api.bibliaSimbolo, refresco, progresoBiblia?.terminada) {
                    value = withContext(Dispatchers.IO) {
                        DescargadorBiblia.marcaCompleta(contexto, api.bibliaSimbolo).isFile
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    var abierto by remember { mutableStateOf(false) }
                    Box {
                        TextButton(
                            onClick = { abierto = true },
                            contentPadding = PaddingValues(horizontal = 6.dp),
                        ) {
                            val elegido = Api.IDIOMAS_BIBLIA.firstOrNull { it.first == api.bibliaSimbolo }
                            Text(
                                (elegido?.second ?: api.bibliaSimbolo) +
                                    if (api.bibliaSimbolo == api.simbolo) T.porDefectoSufijo else ""
                            )
                            Icon(
                                painterResource(R.drawable.ic_desplegar),
                                contentDescription = null,
                                modifier = Modifier.padding(start = 4.dp).size(18.dp),
                            )
                        }
                        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
                            Api.IDIOMAS_BIBLIA.forEach { (simbolo, nombre) ->
                                val esElDeLaApp = simbolo == api.simbolo
                                DropdownMenuItem(
                                    text = { Text(if (esElDeLaApp) nombre + T.porDefectoSufijo else nombre) },
                                    trailingIcon = if (api.bibliaSimbolo == simbolo) {
                                        {
                                            Icon(
                                                painterResource(R.drawable.ic_hecho),
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        abierto = false
                                        if (api.bibliaSimbolo != simbolo) {
                                            api.cambiarIdiomaBiblia(if (esElDeLaApp) null else simbolo)
                                            // El contenido de la Biblia cambia de idioma: se empieza de cero.
                                            (contexto as? ComponentActivity)?.let {
                                                it.viewModelStore.clear()
                                                it.recreate()
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (!descargando) {
                        if (completa) {
                            TextButton(onClick = {
                                val simbolo = api.bibliaSimbolo
                                val nombre = Api.IDIOMAS_BIBLIA.firstOrNull { it.first == simbolo }?.second ?: simbolo
                                porEliminar = T.bibliaEn(nombre) to {
                                    DescargadorBiblia.despedir()
                                    alcance.launch {
                                        Almacen.borrarBiblia(contexto, simbolo)
                                        refresco++
                                    }
                                }
                            }) { Text(T.eliminar) }
                        } else {
                            TextButton(onClick = {
                                DescargadorBiblia.despedir()
                                DescargadorBiblia.descargar(contexto, api.bibliaSimbolo)
                            }) {
                                Icon(
                                    painterResource(R.drawable.ic_descargar),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(T.descargar)
                            }
                        }
                    }
                }
                val enMarcha = progresoBiblia
                when {
                    enMarcha == null -> {}
                    enMarcha.error != null -> Text(
                        text = enMarcha.error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    enMarcha.terminada -> Text(
                        text = T.descargaTerminada,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tenue,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    else -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = T.descargandoBiblia(enMarcha.hechos, enMarcha.total),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tenue,
                            )
                            LinearProgressIndicator(
                                progress = {
                                    if (enMarcha.total == 0) 0f
                                    else enMarcha.hechos.toFloat() / enMarcha.total
                                },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            )
                        }
                        TextButton(onClick = { DescargadorBiblia.cancelar() }) { Text(T.cancelar) }
                    }
                }
            }

            Etiqueta(T.descargas, Modifier.padding(top = 28.dp))
            // Los pesos se miran fuera del hilo de interfaz y se repiten al descargar,
            // eliminar o mover algo.
            val pesos by produceState<Triple<String, List<Almacen.BibliaDescargada>, String>?>(null, ui.libroGuardado, ui.descargando, refresco, progresoBiblia?.terminada) {
                value = withContext(Dispatchers.IO) {
                    runCatching {
                        Triple(
                            Almacen.humano(Almacen.pesoTextoDiario(contexto)),
                            Almacen.bibliasDescargadas(contexto).filter { it.completa },
                            Almacen.humano(Almacen.libre(Almacen.carpetaTextoDiario(contexto).parentFile!!)),
                        )
                    }.getOrNull()
                }
            }
            Tarjeta {
                if (ui.libroGuardado) {
                    FilaDescarga(
                        nombre = T.textoDiarioNombre(ui.fecha.year),
                        peso = pesos?.first ?: "…",
                        onEliminar = { porEliminar = T.textoDiarioNombre(ui.fecha.year) to inicio::borrar },
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                            Text(T.textoDiarioNombre(ui.fecha.year), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = ui.errorDescarga ?: T.libroNoGuardado,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (ui.errorDescarga != null) MaterialTheme.colorScheme.error else tenue,
                            )
                        }
                        TextButton(onClick = inicio::descargar, enabled = !ui.descargando) {
                            Text(if (ui.descargando) T.descargandoApk else T.descargar)
                        }
                    }
                }
                pesos?.second.orEmpty().forEach { biblia ->
                    Separador()
                    val nombre = Api.IDIOMAS_BIBLIA.firstOrNull { it.first == biblia.simbolo }?.second ?: biblia.simbolo
                    FilaDescarga(
                        nombre = T.bibliaEn(nombre),
                        peso = Almacen.humano(biblia.peso),
                        onEliminar = {
                            porEliminar = T.bibliaEn(nombre) to {
                                alcance.launch { Almacen.borrarBiblia(contexto, biblia.simbolo); refresco++ }
                            }
                        },
                    )
                }
                pesos?.third?.let {
                    Separador()
                    Text(
                        text = T.libreDispositivo(it),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tenue,
                        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                    )
                }
                // Solo si el dispositivo tiene almacenamiento adicional (tarjeta SD o USB).
                // Preguntarlo es una llamada al sistema (y puede crear carpetas): fuera
                // del hilo de interfaz, junto con dónde se guarda y el espacio libre.
                val adicional by produceState<java.io.File?>(null) {
                    value = withContext(Dispatchers.IO) { Almacen.adicional(contexto) }
                }
                adicional?.let { carpetaAdicional ->
                    var enAdicional by remember { mutableStateOf(false) }
                    LaunchedEffect(carpetaAdicional) {
                        enAdicional = withContext(Dispatchers.IO) { Almacen.enAdicional(contexto) }
                    }
                    var moviendo by remember { mutableStateOf(false) }
                    var errorMover by remember { mutableStateOf<String?>(null) }
                    Text(
                        text = T.dondeGuardar,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
                    )
                    val libreAdicional by produceState("…", refresco, carpetaAdicional) {
                        value = withContext(Dispatchers.IO) { Almacen.humano(Almacen.libre(carpetaAdicional)) }
                    }
                    listOf(
                        false to T.almacenInterno,
                        true to T.almacenAdicional(libreAdicional),
                    ).forEach { (externo, nombre) ->
                        FilaElegible(nombre = nombre, elegido = enAdicional == externo, activa = !moviendo) {
                            alcance.launch {
                                moviendo = true
                                errorMover = Almacen.mover(contexto, externo)
                                enAdicional = Almacen.enAdicional(contexto)
                                moviendo = false
                                refresco++
                            }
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
            }

            Etiqueta(T.servidor, Modifier.padding(top = 28.dp))
            Tarjeta {
                Text(
                    text = T.servidorExplica,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tenue,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                // De serie, el modo integrado (directo de jw.org); el servidor se elige a mano.
                var personalizado by remember { mutableStateOf(!api.modoIntegrado) }
                var url by remember { mutableStateOf(api.baseUrl) }
                FilaElegible(nombre = T.servidorIntegrado, elegido = !personalizado) {
                    personalizado = false
                    api.modoIntegrado = true
                }
                FilaElegible(nombre = T.servidorPersonalizado, elegido = personalizado) {
                    personalizado = true
                    api.modoIntegrado = false
                }
                if (personalizado) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 6.dp),
                    ) {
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
                    }
                    // Herramienta para comprobar el servidor propio, fuera de la vista normal.
                    TextButton(onClick = onPruebas, modifier = Modifier.padding(top = 2.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_pruebas),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(T.pruebasDeLaApi)
                    }
                }
            }
            Etiqueta(T.actualizaciones, Modifier.padding(top = 28.dp))
            val actualizador by Actualizador.estado.collectAsState()
            // Al abrir Ajustes se comprueba sola, como mucho una vez cada seis horas.
            LaunchedEffect(Unit) { Actualizador.comprobar(contexto) }
            Tarjeta {
                Text(
                    text = T.actualizacionesExplica,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tenue,
                )
                if (actualizador.nueva.isNotEmpty()) {
                    Text(
                        text = T.hayVersionNueva(actualizador.nueva),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                    TextButton(
                        onClick = { Actualizador.descargarEInstalar(contexto) },
                        enabled = !actualizador.descargando,
                    ) { Text(if (actualizador.descargando) T.descargandoApk else T.descargarEInstalar) }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { Actualizador.comprobar(contexto, aMano = true) },
                            enabled = !actualizador.comprobando,
                        ) { Text(if (actualizador.comprobando) T.comprobando else T.buscarActualizacion) }
                        if (actualizador.alDia) {
                            Text(
                                text = T.estasAlDia,
                                style = MaterialTheme.typography.bodyMedium,
                                color = tenue,
                            )
                        }
                    }
                }
                actualizador.error?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
    }
}

/** Tarjeta suave que agrupa los ajustes de una sección. */
@Composable
private fun Tarjeta(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), content = content)
    }
}

/** Línea fina entre filas de la misma tarjeta. */
@Composable
private fun Separador() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        modifier = Modifier.padding(vertical = 2.dp),
    )
}

/** Una descarga: nombre con su peso debajo y el botón de eliminarla. */
@Composable
private fun FilaDescarga(nombre: String, peso: String, onEliminar: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(text = nombre, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = peso,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onEliminar) { Text(T.eliminar) }
    }
}

/** Fila con botón de radio, como las de elegir idioma o almacenamiento. */
@Composable
private fun FilaElegible(nombre: String, elegido: Boolean, activa: Boolean = true, onElegir: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .selectable(selected = elegido, enabled = activa, role = Role.RadioButton) { if (!elegido) onElegir() }
            // Alto de sobra para el dedo.
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        RadioButton(selected = elegido, onClick = null)
        Text(
            text = nombre,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 10.dp),
        )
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

/** Una reunión y, a la derecha, el día de la semana en que se tiene. */
@Composable
private fun FilaDeDia(nombre: String, reunion: Reunion) {
    var abierto by remember { mutableStateOf(false) }
    val elegido = DiasDeReunion.de(reunion)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(nombre, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Box {
            TextButton(onClick = { abierto = true }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text(elegido?.let(T::dia) ?: T.sinElegir)
                Icon(
                    painterResource(R.drawable.ic_desplegar),
                    contentDescription = null,
                    modifier = Modifier.padding(start = 4.dp).size(18.dp),
                )
            }
            DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
                (listOf<DayOfWeek?>(null) + DayOfWeek.entries).forEach { dia ->
                    DropdownMenuItem(
                        text = { Text(dia?.let(T::dia) ?: T.sinElegir) },
                        trailingIcon = if (dia == elegido) {
                            {
                                Icon(
                                    painterResource(R.drawable.ic_hecho),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else null,
                        onClick = {
                            abierto = false
                            DiasDeReunion.elegir(reunion, dia)
                        },
                    )
                }
            }
        }
    }
}
