package es.frank.jwtablet.reuniones

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.frank.jwtablet.R
import es.frank.jwtablet.data.MeetingPart
import es.frank.jwtablet.data.MeetingsWeek
import es.frank.jwtablet.data.WatchtowerStudy
import es.frank.jwtablet.ui.Esqueleto
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.ui.Literata
import es.frank.jwtablet.ui.rememberPulso

/**
 * La pestaña Reuniones: arriba la semana (de lunes a domingo) con sus flechas, y
 * debajo los dos apartados de la semana: la reunión Vida y Ministerio (el programa
 * de la Guía de actividades) y el estudio de La Atalaya. En pantallas anchas van
 * lado a lado; en estrechas, uno debajo del otro.
 */
@Composable
fun ReunionesScreen(vm: ReunionesViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()

    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val dosColumnas = maxWidth >= 920.dp
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = ui.semana?.week ?: T.reuniones,
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = Literata,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (!ui.esEstaSemana) {
                    TextButton(onClick = vm::estaSemana) { Text(T.estaSemana) }
                }
                IconButton(onClick = vm::anterior) {
                    Icon(painterResource(R.drawable.ic_anterior), contentDescription = T.semanaAnterior)
                }
                IconButton(onClick = vm::siguiente) {
                    Icon(painterResource(R.drawable.ic_siguiente), contentDescription = T.semanaSiguiente)
                }
            }

            val semana = ui.semana
            when {
                ui.error != null -> Column(
                    Modifier.fillMaxWidth().padding(top = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        ui.error.orEmpty(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = vm::reintentar, Modifier.padding(top = 8.dp)) { Text(T.reintentar) }
                }

                semana == null -> SemanaEsqueleto(dosColumnas)

                dosColumnas -> Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column(Modifier.weight(1f)) { SeccionVidaYMinisterio(semana) }
                    Column(Modifier.weight(1f)) { SeccionAtalaya(semana.wtTitle, semana.wt) }
                }

                else -> {
                    SeccionVidaYMinisterio(semana)
                    SeccionAtalaya(semana.wtTitle, semana.wt)
                }
            }
            Spacer(Modifier.padding(bottom = 24.dp))
        }
    }
}

@Composable
private fun SeccionVidaYMinisterio(semana: MeetingsWeek) {
    TituloSeccion(semana.vmTitle)
    Tarjeta {
        if (semana.reading.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
                Icon(
                    painterResource(R.drawable.ic_libro),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    semana.reading,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        semana.vm.forEach { Parte(it) }
    }
}

@Composable
private fun Parte(parte: MeetingPart) {
    when (parte.type) {
        "seccion" -> Text(
            parte.text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 14.dp, bottom = 2.dp),
        )

        "cancion" -> Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 4.dp),
        ) {
            Icon(
                painterResource(R.drawable.ic_cancionero),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                parte.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Duracion(parte.detail)
        }

        else -> Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(vertical = 4.dp)) {
            Text(
                parte.text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Duracion(parte.detail)
        }
    }
}

@Composable
private fun Duracion(detalle: String) {
    if (detalle.isEmpty()) return
    Spacer(Modifier.width(12.dp))
    Text(
        detalle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SeccionAtalaya(titulo: String, estudio: WatchtowerStudy?) {
    TituloSeccion(titulo)
    Tarjeta {
        if (estudio == null) {
            Text(
                T.semanaNoDisponible,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Tarjeta
        }
        if (estudio.song.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                Icon(
                    painterResource(R.drawable.ic_cancionero),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    estudio.song,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            estudio.title,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = Literata,
            fontWeight = FontWeight.SemiBold,
        )
        if (estudio.theme.isNotEmpty()) {
            Text(
                estudio.theme,
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun TituloSeccion(texto: String) {
    Text(
        texto.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 16.dp),
    )
}

@Composable
private fun Tarjeta(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), content = content)
    }
}

@Composable
private fun SemanaEsqueleto(dosColumnas: Boolean) {
    val pulso = rememberPulso()
    val bloque: @Composable (Modifier) -> Unit = { m ->
        Column(m) {
            Esqueleto(Modifier.padding(top = 16.dp).size(width = 180.dp, height = 14.dp), pulso)
            Esqueleto(Modifier.padding(top = 10.dp).fillMaxWidth().height(320.dp), pulso, radio = 18.dp)
        }
    }
    if (dosColumnas) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            bloque(Modifier.weight(1f))
            bloque(Modifier.weight(1f))
        }
    } else {
        bloque(Modifier)
        bloque(Modifier)
    }
}
