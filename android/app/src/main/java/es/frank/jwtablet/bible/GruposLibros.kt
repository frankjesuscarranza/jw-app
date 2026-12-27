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

/** Tono del grupo al que pertenece el libro, para pintar su celda. */
fun tinteDeLibro(numero: Int): Float =
    (GRUPOS_HEBREAS + GRUPOS_GRIEGAS).firstOrNull { numero in it.desde..it.hasta }?.tinte ?: 0f

/** Abreviatura oficial del libro, para la rejilla compacta de un solo vistazo. */
fun abreviaturaDeLibro(numero: Int): String =
    (if (T.en) ABREV_EN else ABREV_ES).getOrNull(numero - 1) ?: numero.toString()

private val ABREV_ES = listOf(
    "Gé", "Éx", "Le", "Nú", "Dt", "Jos", "Jue", "Rut", "1Sa", "2Sa",
    "1Re", "2Re", "1Cr", "2Cr", "Esd", "Ne", "Est", "Job", "Sl", "Pr",
    "Ec", "Can", "Is", "Jer", "Lam", "Eze", "Da", "Os", "Joe", "Am",
    "Abd", "Jon", "Miq", "Na", "Hab", "Sof", "Ag", "Zac", "Mal", "Mt",
    "Mr", "Lu", "Jn", "Hch", "Ro", "1Co", "2Co", "Gál", "Ef", "Flp",
    "Col", "1Te", "2Te", "1Ti", "2Ti", "Tit", "Flm", "Heb", "Snt", "1Pe",
    "2Pe", "1Jn", "2Jn", "3Jn", "Jud", "Rev",
)

private val ABREV_EN = listOf(
    "Ge", "Ex", "Le", "Nu", "De", "Jos", "Jg", "Ru", "1Sa", "2Sa",
    "1Ki", "2Ki", "1Ch", "2Ch", "Ezr", "Ne", "Es", "Job", "Ps", "Pr",
    "Ec", "Ca", "Isa", "Jer", "La", "Eze", "Da", "Ho", "Joe", "Am",
    "Ob", "Jon", "Mic", "Na", "Hab", "Zep", "Hag", "Zec", "Mal", "Mt",
    "Mr", "Lu", "Joh", "Ac", "Ro", "1Co", "2Co", "Ga", "Eph", "Php",
    "Col", "1Th", "2Th", "1Ti", "2Ti", "Tit", "Phm", "Heb", "Jas", "1Pe",
    "2Pe", "1Jo", "2Jo", "3Jo", "Jude", "Re",
)
