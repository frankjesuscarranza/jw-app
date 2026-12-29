package es.frank.jwtablet.bible

import es.frank.jwtablet.ui.T

/**
 * Grupo clásico de libros de la Biblia: su rango de números (1 = Génesis … 66 = Apocalipsis),
 * su nombre para la leyenda y el tono con que se pintan sus celdas (fracción de mezcla del
 * color de acento sobre el fondo, como en la Biblia de estudio de jw.org).
 */
data class GrupoDeLibros(val desde: Int, val hasta: Int, val nombre: () -> String, val tinte: Float)

val GRUPOS_HEBREAS = listOf(
    GrupoDeLibros(1, 5, { T.grupoLey }, 0.06f),
    GrupoDeLibros(6, 17, { T.grupoHistoricos }, 0.18f),
    GrupoDeLibros(18, 22, { T.grupoPoeticos }, 0.34f),
    GrupoDeLibros(23, 39, { T.grupoProfeticos }, 0.10f),
)

val GRUPOS_GRIEGAS = listOf(
    GrupoDeLibros(40, 43, { T.grupoEvangelios }, 0.18f),
    GrupoDeLibros(44, 44, { T.grupoHechos }, 0.34f),
    GrupoDeLibros(45, 65, { T.grupoCartas }, 0.06f),
    GrupoDeLibros(66, 66, { T.grupoRevelacion }, 0.26f),
)

private val TODOS_LOS_GRUPOS = GRUPOS_HEBREAS + GRUPOS_GRIEGAS

/** Tono del grupo al que pertenece el libro, para pintar su celda. */
fun tinteDeLibro(numero: Int): Float =
    TODOS_LOS_GRUPOS.firstOrNull { numero in it.desde..it.hasta }?.tinte ?: 0f
