package es.frank.jwtablet.estudio

import android.content.ActivityNotFoundException
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.frank.jwtablet.R
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.ui.desenfocado
import java.time.LocalDate

/** Un estudio por dentro: fuente, preguntas, notas, textos y qué hacer con lo aprendido. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DetalleEstudio(e: Estudio, hoy: LocalDate, vm: EstudioViewModel) = key(e.id) {
    val cuaderno by vm.cuaderno.collectAsStateWithLifecycle()
    val navegador = LocalUriHandler.current
    val tenue = MaterialTheme.colorScheme.onSurfaceVariant
    var confirmar by rememberSaveable { mutableStateOf(false) }
    fun editar(cambio: (Estudio) -> Estudio) = vm.editar(e.id, cambio)

    val enfoque = remember { Enfoque() }
    val scroll = rememberScrollState()
    val arrastrando by scroll.interactionSource.collectIsDraggedAsState()
    val teclado = WindowInsets.isImeVisible
    // Desplazarse o cerrar el teclado es querer leer: todo vuelve a verse nítido hasta que
    // se siga escribiendo.
    LaunchedEffect(arrastrando, teclado) { if (arrastrando || !teclado) enfoque.bloque = null }

    Pagina(scroll = scroll) {
        Seccion(enfoque, Bloque.CABECERA) {
            TextButton(onClick = vm::cerrar) {
                Icon(painterResource(R.drawable.ic_atras), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(T.volver)
            }
            Titulo(e.tema, Modifier.tituloViajero(e.id, vm.vista))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(e.tipo.icono), contentDescription = null, tint = e.tipo.color, modifier = Modifier.size(20.dp))
                Text(
                    text = e.tipo.nombre + " · " + fechaDe(e, cuaderno),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tenue,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            if (e.enlace.isNotBlank()) {
                OutlinedButton(onClick = { navegador.abrir(e.enlace) }) { Text(T.abrirEn(sitioDe(e.enlace))) }
            }
        }

        Seccion(enfoque, Bloque.PREGUNTAS) {
            Subtitulo(T.preguntasPorInvestigar)
            Column {
                e.preguntas.forEachIndexed { i, p ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier
                                .weight(1f)
                                .toggleable(value = p.resuelta, role = Role.Checkbox) {
                                    editar { it.copy(preguntas = it.preguntas.mapIndexed { j, q -> if (j == i) q.copy(resuelta = !q.resuelta) else q }) }
                                }
                                .heightIn(min = 52.dp)
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(p.texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(
                                text = if (p.resuelta) T.resuelta else T.abierta,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (p.resuelta) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        }
                        BotonQuitar { editar { it.copy(preguntas = it.preguntas.filterIndexed { j, _ -> j != i }) } }
                    }
                    Linea()
                }
            }
            CampoAnadir(T.preguntaPista, enfoque.campo(Bloque.PREGUNTAS)) { nueva -> editar { it.copy(preguntas = it.preguntas + Pregunta(nueva)) } }
        }

        Seccion(enfoque, Bloque.TEXTOS) {
            Subtitulo(T.textosBiblicos)
            if (e.textos.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    e.textos.forEachIndexed { i, cita ->
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { navegador.abrir(enlaceDeTexto(cita, T.en)) }) { Text(cita) }
                                BotonQuitar { editar { it.copy(textos = it.textos.filterIndexed { j, _ -> j != i }) } }
                            }
                        }
                    }
                }
            }
            CampoAnadir(T.textoPista, enfoque.campo(Bloque.TEXTOS)) { nuevo -> editar { it.copy(textos = it.textos + nuevo) } }
        }

        Seccion(enfoque, Bloque.NOTAS) {
            Subtitulo(T.misNotas)
            CampoLargo(e.notas, T.notasPista, lineas = 8, enfoque.campo(Bloque.NOTAS)) { v -> editar { it.copy(notas = v) } }
        }

        Seccion(enfoque, Bloque.APLICAR) {
            Tarjeta {
                Text(T.queVoyAHacer, style = MaterialTheme.typography.titleLarge)
                CampoLargo(e.aplicar, T.aplicarPista, lineas = 3, enfoque.campo(Bloque.APLICAR)) { v -> editar { it.copy(aplicar = v) } }
            }
        }

        Seccion(enfoque, Bloque.FINAL) {
            BotonPrincipal(if (e.terminado) T.reabrirEstudio else T.terminarEstudio) {
                vm.cambiar { it.alternarTerminado(e.id, hoy) }
            }
            TextButton(onClick = { confirmar = true }) {
                Text(T.eliminarEstudio, color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (confirmar) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text(T.eliminarEstudio) },
            text = { Text(T.eliminarEstudioAviso) },
            confirmButton = {
                TextButton(onClick = {
                    vm.cerrar()
                    vm.cambiar { it.quitar(e.id) }
                }) { Text(T.eliminar, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmar = false }) { Text(T.cancelar) } },
        )
    }
}

private enum class Bloque { CABECERA, PREGUNTAS, TEXTOS, NOTAS, APLICAR, FINAL }

/** El bloque en el que se está escribiendo; los demás se desenfocan. Null: todo nítido. */
private class Enfoque {
    var bloque by mutableStateOf<Bloque?>(null)

    fun campo(b: Bloque) = CampoEnfocable(
        modificador = Modifier.onFocusChanged {
            if (it.isFocused) bloque = b else if (bloque == b) bloque = null
        },
        alEscribir = { bloque = b },
    )
}

private class CampoEnfocable(val modificador: Modifier, val alEscribir: () -> Unit)

/** Un bloque de la ficha, que se desenfoca mientras se escribe en otro. */
@Composable
private fun Seccion(enfoque: Enfoque, bloque: Bloque, contenido: @Composable ColumnScope.() -> Unit) {
    val enOtro by remember(enfoque, bloque) {
        derivedStateOf { enfoque.bloque.let { it != null && it != bloque } }
    }
    Column(
        Modifier.fillMaxWidth().desenfocado(enOtro),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = contenido,
    )
}

/**
 * Campo de varias líneas que guarda mientras se escribe. El texto vive aquí y no en el
 * estado compartido: si diera la vuelta por él, el cursor saltaría al escribir deprisa.
 */
@Composable
private fun CampoLargo(inicial: String, pista: String, lineas: Int, enfoque: CampoEnfocable, onCambiar: (String) -> Unit) {
    var texto by remember { mutableStateOf(inicial) }
    OutlinedTextField(
        value = texto,
        onValueChange = {
            texto = it
            enfoque.alEscribir()
            onCambiar(it)
        },
        placeholder = { Text(pista) },
        minLines = lineas,
        textStyle = MaterialTheme.typography.bodyLarge,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth().then(enfoque.modificador),
    )
}

@Composable
private fun CampoAnadir(pista: String, enfoque: CampoEnfocable, onAnadir: (String) -> Unit) {
    var texto by rememberSaveable { mutableStateOf("") }
    val anadir = {
        if (texto.isNotBlank()) {
            onAnadir(texto.trim())
            texto = ""
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = texto,
            onValueChange = {
                texto = it
                enfoque.alEscribir()
            },
            placeholder = { Text(pista) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { anadir() }),
            modifier = Modifier.weight(1f).then(enfoque.modificador),
        )
        TextButton(onClick = anadir, enabled = texto.isNotBlank()) { Text(T.anadir) }
    }
}

@Composable
private fun BotonQuitar(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painterResource(R.drawable.ic_cerrar),
            contentDescription = T.quitar,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Sin navegador instalado no se puede abrir nada: mejor no hacer nada que cerrar la app. */
private fun UriHandler.abrir(enlace: String) {
    try {
        openUri(enlace)
    } catch (_: IllegalArgumentException) {
    } catch (_: ActivityNotFoundException) {
    }
}
