package es.frank.jwtablet.estudio

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.frank.jwtablet.ui.T
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Ajustes → Notificaciones: cada aviso del estudio con su interruptor y su hora. */
@Composable
fun AjustesAvisos() {
    val contexto = LocalContext.current
    val almacen = remember(contexto) { AlmacenEstudios.get(contexto) }
    val cuaderno by almacen.cuaderno.collectAsStateWithLifecycle()
    var permitido by remember { mutableStateOf(Avisador.permitido(contexto)) }
    // Al volver de los ajustes del sistema puede haber cambiado.
    LifecycleResumeEffect(Unit) {
        permitido = Avisador.permitido(contexto)
        onPauseOrDispose { }
    }
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permitido = Avisador.permitido(contexto)
    }
    var eligiendoHora by rememberSaveable { mutableStateOf<TipoAviso?>(null) }

    TipoAviso.entries.forEachIndexed { i, tipo ->
        if (i > 0) Linea()
        val ajuste = cuaderno.ajusteDe(tipo)
        FilaAviso(
            nombre = when (tipo) {
                TipoAviso.ELEGIR_TEMA -> T.ajusteElegir
                TipoAviso.DIA_DE_ESTUDIO -> T.ajusteDia
                TipoAviso.PENDIENTE -> T.ajustePendiente
            },
            explica = when (tipo) {
                TipoAviso.ELEGIR_TEMA -> T.ajusteElegirExplica
                TipoAviso.DIA_DE_ESTUDIO -> T.ajusteDiaExplica(cuaderno.dia)
                TipoAviso.PENDIENTE -> T.ajustePendienteExplica
            },
            ajuste = ajuste,
            onActivo = { activo ->
                almacen.cambiar { it.ajustarAviso(tipo) { a -> a.copy(activo = activo) } }
                if (activo && !permitido && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onHora = { eligiendoHora = tipo },
        )
    }
    if (!permitido && cuaderno.avisos.values.any { it.activo }) {
        Text(
            text = T.avisosBloqueados,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 8.dp),
        )
        TextButton(onClick = {
            contexto.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, contexto.packageName)
            )
        }) { Text(T.abrirPermisos) }
    }

    eligiendoHora?.let { tipo ->
        ElegirHora(
            ajuste = cuaderno.ajusteDe(tipo),
            onCerrar = { eligiendoHora = null },
            onElegir = { hora, minuto ->
                almacen.cambiar { it.ajustarAviso(tipo) { a -> a.copy(hora = hora, minuto = minuto) } }
                eligiendoHora = null
            },
        )
    }
}

@Composable
private fun FilaAviso(nombre: String, explica: String, ajuste: AjusteAviso, onActivo: (Boolean) -> Unit, onHora: () -> Unit) {
    val contexto = LocalContext.current
    Column(Modifier.padding(vertical = 6.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(value = ajuste.activo, role = Role.Switch, onValueChange = onActivo)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(nombre, style = MaterialTheme.typography.bodyLarge)
                Text(explica, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = ajuste.activo, onCheckedChange = null)
        }
        if (ajuste.activo) {
            val patron = if (DateFormat.is24HourFormat(contexto)) "H:mm" else "h:mm a"
            TextButton(onClick = onHora) {
                Text(T.aLas(LocalTime.of(ajuste.hora, ajuste.minuto).format(DateTimeFormatter.ofPattern(patron))))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ElegirHora(ajuste: AjusteAviso, onCerrar: () -> Unit, onElegir: (Int, Int) -> Unit) {
    val reloj = rememberTimePickerState(ajuste.hora, ajuste.minuto, DateFormat.is24HourFormat(LocalContext.current))
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(T.horaDelAviso) },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) { TimePicker(reloj) } },
        confirmButton = { TextButton(onClick = { onElegir(reloj.hour, reloj.minute) }) { Text(T.guardar) } },
        dismissButton = { TextButton(onClick = onCerrar) { Text(T.cancelar) } },
    )
}
