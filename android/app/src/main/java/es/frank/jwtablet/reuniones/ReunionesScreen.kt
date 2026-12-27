package es.frank.jwtablet.reuniones

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.frank.jwtablet.R
import es.frank.jwtablet.data.MeetingPart
import es.frank.jwtablet.data.MeetingsWeek
import es.frank.jwtablet.data.WatchtowerStudy
import es.frank.jwtablet.ui.Esqueleto
import es.frank.jwtablet.ui.Literata
import es.frank.jwtablet.ui.T
import es.frank.jwtablet.ui.rememberPulso

/** Los tonos de los tres bloques de Vida y Ministerio, como en jw.org pero apagados. */
private val TESOROS = Color(0xFF2F7378)
private val MAESTROS = Color(0xFF9A7B23)
private val VIDA_CRISTIANA = Color(0xFFA14B3C)
private val GRANATE = Color(0xFF7D5A28)

/**
 * La pestaña Reuniones. La portada enseña la semana (de lunes a domingo, con
 * flechas) y dos tarjetas, Vida y Ministerio arriba y el estudio de La Atalaya
 * abajo; cada una abre su propia pantalla con el contenido completo.
 */
@Composable
fun ReunionesScreen(vm: ReunionesViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    BackHandler(enabled = ui.pantalla != null) { vm.volver() }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 880.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 6.dp),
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

                semana == null -> SemanaEsqueleto()

                ui.pantalla == ReunionesViewModel.VIDA_Y_MINISTERIO ->
                    PantallaVidaYMinisterio(semana, onVolver = vm::volver)

                ui.pantalla == ReunionesViewModel.ATALAYA ->
                    PantallaAtalaya(semana, onVolver = vm::volver)

                else -> Portada(
                    semana = semana,
                    onVidaYMinisterio = { vm.abrir(ReunionesViewModel.VIDA_Y_MINISTERIO) },
                    onAtalaya = { vm.abrir(ReunionesViewModel.ATALAYA) },
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

// ───────────────────────── La portada ─────────────────────────

@Composable
private fun Portada(semana: MeetingsWeek, onVidaYMinisterio: () -> Unit, onAtalaya: () -> Unit) {
    TarjetaPortada(onClick = onVidaYMinisterio) {
        TituloApartado(semana.vmTitle, TESOROS)
        if (semana.reading.isNotEmpty()) {
            FilaConIcono(R.drawable.ic_libro, semana.reading, negrita = true)
        }
        semana.vm.firstOrNull { it.type == "cancion" }?.let {
            FilaConIcono(R.drawable.ic_cancionero, it.text)
        }
    }
    TarjetaPortada(onClick = onAtalaya) {
        TituloApartado(semana.wtTitle, GRANATE)
        val estudio = semana.wt
        if (estudio == null) {
            Text(
                T.semanaNoDisponible,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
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
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun TarjetaPortada(onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.weight(1f).padding(start = 22.dp, top = 18.dp, bottom = 18.dp),
                content = content,
            )
            Icon(
                painterResource(R.drawable.ic_siguiente),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp).size(20.dp),
            )
        }
    }
}

@Composable
private fun TituloApartado(texto: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
        Box(Modifier.size(13.dp).background(color, RoundedCornerShape(3.dp)))
        Spacer(Modifier.width(9.dp))
        Text(
            texto.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = color,
        )
    }
}

@Composable
private fun FilaConIcono(icono: Int, texto: String, negrita: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
        Icon(
            painterResource(icono),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            texto,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (negrita) FontWeight.SemiBold else FontWeight.Normal,
            color = if (negrita) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BotonVolver(onVolver: () -> Unit) {
    TextButton(onClick = onVolver, modifier = Modifier.padding(top = 2.dp)) {
        Icon(painterResource(R.drawable.ic_atras), contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(T.reuniones)
    }
}

// ───────────────────────── Vida y Ministerio ─────────────────────────

@Composable
private fun PantallaVidaYMinisterio(semana: MeetingsWeek, onVolver: () -> Unit) {
    BotonVolver(onVolver)
    if (semana.reading.isNotEmpty()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
            Icon(
                painterResource(R.drawable.ic_libro),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(semana.reading, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
    }

    // Cada bloque tiñe sus puntos: Tesoros en verde azulado, Maestros en dorado,
    // Nuestra Vida Cristiana en rojo, como la Guía de actividades.
    val tonos = listOf(TESOROS, MAESTROS, VIDA_CRISTIANA)
    // El icono de cada bloque, como en la web: gema, espiga y oveja.
    val iconos = listOf(R.drawable.ic_gema, R.drawable.ic_trigo, R.drawable.ic_ovejas)
    var bloque = -1
    semana.vm.forEach { parte ->
        when (parte.type) {
            "seccion" -> {
                bloque += 1
                val color = tonos.getOrElse(bloque) { MaterialTheme.colorScheme.primary }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 26.dp, bottom = 2.dp),
                ) {
                    Box(
                        Modifier.size(24.dp).background(color, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        iconos.getOrNull(bloque)?.let { icono ->
                            Icon(
                                painterResource(icono),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        parte.text,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = color,
                    )
                }
            }

            "cancion" -> FilaConIcono(
                R.drawable.ic_cancionero,
                if (parte.detail.isEmpty()) parte.text else "${parte.text} (${parte.detail})",
            )

            else -> {
                val color = tonos.getOrElse(bloque) { MaterialTheme.colorScheme.onSurface }
                Text(
                    parte.text,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = color,
                    modifier = Modifier.padding(top = 16.dp),
                )
                if (parte.detail.isNotEmpty()) {
                    Text(
                        "(${parte.detail})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 14.dp, top = 2.dp),
                    )
                }
                parte.body.forEach { parrafo ->
                    Text(
                        parrafo,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 14.dp, top = 6.dp),
                    )
                }
                if (parte.image.isNotEmpty()) {
                    Ilustracion(parte.image, parte.imageCaption, Modifier.padding(start = 14.dp))
                }
            }
        }
    }
}

// ───────────────────────── El estudio de La Atalaya ─────────────────────────

@Composable
private fun PantallaAtalaya(semana: MeetingsWeek, onVolver: () -> Unit) {
    BotonVolver(onVolver)
    val estudio: WatchtowerStudy? = semana.wt
    if (estudio == null) {
        Text(
            T.semanaNoDisponible,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
        return
    }
    if (estudio.song.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        FilaConIcono(R.drawable.ic_cancionero, estudio.song)
    }
    Text(
        estudio.title,
        style = MaterialTheme.typography.headlineSmall,
        fontFamily = Literata,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 8.dp),
    )
    if (estudio.theme.isNotEmpty()) {
        Text(
            estudio.theme,
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = FontStyle.Italic,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
    estudio.body.forEach { parte ->
        when (parte.type) {
            "seccion" -> Text(
                parte.text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = GRANATE,
                modifier = Modifier.padding(top = 24.dp),
            )

            "pregunta" -> Text(
                parte.text,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 14.dp),
            )

            "imagen" -> Ilustracion(parte.image, parte.imageCaption)

            else -> Text(
                parte.text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

/** Una ilustración del programa o del artículo, con su pie debajo. */
@Composable
private fun Ilustracion(imagen: String, pie: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(top = 14.dp)) {
        AsyncImage(
            model = imagen,
            contentDescription = pie.ifEmpty { null },
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp)),
        )
        if (pie.isNotEmpty()) {
            Text(
                pie,
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

// ───────────────────────── El esqueleto ─────────────────────────

@Composable
private fun SemanaEsqueleto() {
    val pulso = rememberPulso()
    Esqueleto(Modifier.padding(top = 14.dp).fillMaxWidth().height(150.dp), pulso, radio = 18.dp)
    Esqueleto(Modifier.padding(top = 14.dp).fillMaxWidth().height(150.dp), pulso, radio = 18.dp)
}
