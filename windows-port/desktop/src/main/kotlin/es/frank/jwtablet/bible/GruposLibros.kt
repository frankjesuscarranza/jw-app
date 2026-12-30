package es.frank.jwtablet.bible

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import es.frank.jwtablet.ui.LocalOscuro
import es.frank.jwtablet.ui.T

/**
 * Grupo clásico de libros de la Biblia: su rango de números (1 = Génesis … 66 = Apocalipsis),
 * su nombre para la leyenda y su color, claro y oscuro. Cuatro colores bien distintos, los de
 * las secciones de Reuniones, apagados sobre el papel: con un solo azul en varios tonos la
 * leyenda no se podía seguir.
 */
class GrupoDeLibros(val desde: Int, val hasta: Int, val nombre: () -> String, val claro: Color, val oscuro: Color) {
    /** El color de sus celdas. */
    @Composable
    fun color(): Color =
        lerp(MaterialTheme.colorScheme.surfaceContainerHighest, if (LocalOscuro.current) oscuro else claro, 0.2f)
}

private fun dorado(desde: Int, hasta: Int, nombre: () -> String) =
    GrupoDeLibros(desde, hasta, nombre, Color(0xFFB98B2E), Color(0xFFD9B25A))

private fun verde(desde: Int, hasta: Int, nombre: () -> String) =
    GrupoDeLibros(desde, hasta, nombre, Color(0xFF2F8378), Color(0xFF63BDB0))

private fun azul(desde: Int, hasta: Int, nombre: () -> String) =
    GrupoDeLibros(desde, hasta, nombre, Color(0xFF3F66B0), Color(0xFF7FA6EE))

private fun teja(desde: Int, hasta: Int, nombre: () -> String) =
    GrupoDeLibros(desde, hasta, nombre, Color(0xFFB4503E), Color(0xFFE28A78))

val GRUPOS_HEBREAS = listOf(
    dorado(1, 5) { T.grupoLey },
    verde(6, 17) { T.grupoHistoricos },
    azul(18, 22) { T.grupoPoeticos },
    teja(23, 39) { T.grupoProfeticos },
)

val GRUPOS_GRIEGAS = listOf(
    azul(40, 43) { T.grupoEvangelios },
    verde(44, 44) { T.grupoHechos },
    dorado(45, 65) { T.grupoCartas },
    teja(66, 66) { T.grupoRevelacion },
)

private val TODOS_LOS_GRUPOS = GRUPOS_HEBREAS + GRUPOS_GRIEGAS

/** Color del grupo al que pertenece el libro, para pintar su celda. */
@Composable
fun colorDeLibro(numero: Int): Color =
    TODOS_LOS_GRUPOS.firstOrNull { numero in it.desde..it.hasta }?.color() ?: MaterialTheme.colorScheme.surfaceContainerHighest
