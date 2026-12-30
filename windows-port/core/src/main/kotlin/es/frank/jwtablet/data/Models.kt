package es.frank.jwtablet.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Sobre común de todas las respuestas de la API: { success, data, meta }. */
@Serializable
data class Envelope<T>(
    val success: Boolean = false,
    val data: T? = null,
)

/** Respuesta de error de la API: { status, statusText, message }. */
@Serializable
data class ApiError(
    val status: Int = 0,
    val statusText: String = "",
    val message: String = "",
)

@Serializable
data class Book(
    val chapterCount: String = "0",
    val standardName: String = "",
    val bookDisplayTitle: String = "",
    val images: List<BookImage> = emptyList(),
) {
    val chapters: Int get() = chapterCount.toIntOrNull() ?: 0

    /** Ilustración del libro en el tamaño pedido (xs, sm, md, lg, xl) o el que haya. */
    fun imagen(tamano: String = "md"): String? =
        images.firstOrNull()?.sizes?.let { it[tamano] ?: it.values.firstOrNull() }

    /**
     * Versión panorámica (1200×400) de la misma ilustración. La API solo da la cuadrada, pero el
     * servidor de imágenes de jw.org tiene la apaisada con el mismo nombre cambiando el tipo.
     */
    fun imagenAncha(): String? =
        imagen("xl")?.takeIf { "_sqr_xl" in it }?.replace("_sqr_xl", "_pnr_lg")
}

/** Ilustración de un libro de la Biblia. */
@Serializable
data class BookImage(
    val sizes: Map<String, String> = emptyMap(),
    val caption: String? = null,
)

/** Libro con su número (1 = Génesis … 66 = Apocalipsis). */
data class NumberedBook(val number: Int, val book: Book)

@Serializable
data class Chapter(
    val citation: String = "",
    val verses: List<Verse> = emptyList(),
    val commentaries: List<Commentary> = emptyList(),
    val footnotes: List<Footnote> = emptyList(),
    val crossReferences: List<CrossReference> = emptyList(),
    val superscriptions: List<Superscription> = emptyList(),
    val chapterOutlines: List<Outline> = emptyList(),
    val multimedia: List<Media> = emptyList(),
    val pubReferences: List<PubReference> = emptyList(),
) {
    /** Sus anotaciones repartidas por versículo; se calcula una vez (al cargar, en segundo plano). */
    val indice: IndiceDeNotas by lazy { IndiceDeNotas(this) }
}

@Serializable
data class Verse(
    val vsID: String = "",
    val chapterNumber: Int = 0,
    val verseNumber: Int = 0,
    val standardCitation: String = "",
    val content: String = "",
)

/** Nota de estudio. `source` es el versículo (o rango) al que pertenece. */
@Serializable
data class Commentary(
    val content: String? = null,
    val source: String? = null,
    val label: String? = null,
)

@Serializable
data class Footnote(
    val content: String? = null,
    val source: String? = null,
)

@Serializable
data class CrossReference(
    val source: String? = null,
    val targets: List<CrossTarget> = emptyList(),
)

@Serializable
data class CrossTarget(
    val vs: String = "",
    val standardCitation: String = "",
    val abbreviatedCitation: String = "",
)

/** Encabezados de los Salmos y letras hebreas del Salmo 119. */
@Serializable
data class Superscription(
    val content: String? = null,
    val source: String? = null,
)

@Serializable
data class Outline(
    val content: String? = null,
    val title: String? = null,
    val source: String? = null,
)

@Serializable
data class Media(
    val label: String? = null,
    val caption: String? = null,
    val source: String? = null,
    val type: String? = null,
    val thumbnail: JsonElement? = null,
)

@Serializable
data class PubReference(
    val content: String? = null,
    val source: String? = null,
    val url: String? = null,
    val type: String? = null,
    val thumbnail: JsonElement? = null,
)

/**
 * Los versículos que abarca un `source`: un vsID suelto, un rango («40005003-40005005»)
 * o varios separados por comas.
 */
fun tramosDeSource(source: String?): List<LongRange> {
    if (source.isNullOrBlank()) return emptyList()
    return source.split(',').mapNotNull { parte ->
        val extremos = parte.trim().split('-')
        val desde = extremos[0].toLongOrNull() ?: return@mapNotNull null
        desde..(extremos.getOrNull(1)?.toLongOrNull() ?: desde)
    }
}

/** Saca la URL de una miniatura: { src, sizes: { xs, sm, md, lg } }. */
fun thumbnailUrl(thumbnail: JsonElement?): String? {
    val obj = thumbnail as? JsonObject ?: return null
    val sizes = obj["sizes"] as? JsonObject
    for (clave in listOf("md", "sm", "lg", "xs")) {
        val url = (sizes?.get(clave) as? JsonPrimitive)?.takeIf { it.isString }?.content
        if (!url.isNullOrBlank()) return url
    }
    return (obj["src"] as? JsonPrimitive)?.takeIf { it.isString }?.content
}

/** "40001003" → libro 40, capítulo 1, versículo 3. */
data class VerseRef(val book: Int, val chapter: Int, val verse: Int) {
    val id: String get() = (book * 1_000_000L + chapter * 1_000L + verse).toString()

    companion object {
        /** Acepta también rangos («42012058-42012059», Lucas 12:58, 59): abre el primero. */
        fun parse(vs: String): VerseRef? {
            val n = vs.trim().split('-', ',').first().toLongOrNull() ?: return null
            val ref = VerseRef((n / 1_000_000).toInt(), ((n / 1_000) % 1_000).toInt(), (n % 1_000).toInt())
            return ref.takeIf { it.book in 1..66 && it.chapter >= 1 }
        }
    }
}

private val ETIQUETAS_DE_CITA = Regex("<[^>]+>")

/** Las citas llegan con entidades HTML: "Mateo&nbsp;1:1". */
fun String.plainCitation(): String =
    replace("&nbsp;", " ").replace("&amp;", "&").replace(ETIQUETAS_DE_CITA, "").trim()

/** Texto diario de un día. Las citas son enlaces `bible://libro/capítulo/versículo#n`, con n = posición en [scriptures]. */
@Serializable
data class DailyText(
    val date: String = "",
    val title: String = "",
    val theme: String = "",
    val body: String = "",
    val pubName: String = "",
    val scriptures: List<Scripture> = emptyList(),
    val sources: List<Source> = emptyList(),
)

/** Publicación de la que sale el comentario del día, con los párrafos citados en HTML. */
@Serializable
data class Source(
    /** Tal como viene impresa: «w24.07 25 párrs. 18, 19». Ver [Publicaciones.describir]. */
    val reference: String = "",
    val title: String = "",
    val text: String = "",
)

/** Enlace al artículo en la Biblioteca en línea. */
@Serializable
data class SourceLink(val title: String = "", val url: String = "")

/** Una cita del texto diario, con el texto de sus versículos en HTML. */
@Serializable
data class Scripture(
    val book: Int = 0,
    val chapter: Int = 0,
    val verse: Int = 0,
    val citation: String = "",
    val text: String = "",
)

/** El libro «Examinemos las Escrituras todos los días» de un año entero. */
@Serializable
data class DailyTextYear(
    val year: Int = 0,
    val pubName: String = "",
    val days: List<DailyText> = emptyList(),
)

/** Información de un libro de la Biblia (ruta propia /api/v1/bible-info/{idioma}/{libro}). */
@Serializable
data class BookInfo(
    val book: Int,
    val name: String = "",
    val group: String? = null,
    val groupSummary: String? = null,
    val writer: String? = null,
    val place: String? = null,
    val completed: String? = null,
    val timeCovered: String? = null,
    val facts: List<String> = emptyList(),
    val infoUrl: String? = null,
)

/** Una entrada del programa de Vida y Ministerio o del artículo de La Atalaya. */
@Serializable
data class MeetingPart(
    /**
     * «seccion» (TESOROS DE LA BIBLIA…), «punto» o «cancion»; y en el artículo, «pregunta»,
     * «parrafo», «imagen», «recuadro» (con sus párrafos en [body]) o «nota» al pie.
     */
    val type: String,
    val text: String,
    /** La duración tal como viene («10 mins.»), vacía si no hay. */
    val detail: String = "",
    /** Los párrafos de desarrollo del punto, si los hay. */
    val body: List<String> = emptyList(),
    /** La ilustración del punto o del tramo del artículo, y su pie. */
    val image: String = "",
    val imageCaption: String = "",
    /** Las citas de publicación del punto (lmd, th, rr…), tocables. */
    val refs: List<MeetingRef> = emptyList(),
    /** Qué párrafos de [body] son preguntas para responder (su posición). */
    val questions: List<Int> = emptyList(),
    /** Los vídeos que se ponen en el punto. */
    val videos: List<MeetingVideo> = emptyList(),
)

/** Un vídeo del programa: su clave en jw.org («pub-jwb-115_7_VIDEO») y el párrafo de `body` que lo pide. */
@Serializable
data class MeetingVideo(val key: String, val at: Int = 0)

/**
 * Una cita de publicación de un punto del programa: «lmd lección 1 punto 4»,
 * con el nombre de la publicación («Disfruta de la vida…») para que el botón
 * se entienda sin saberse las abreviaturas.
 */
@Serializable
data class MeetingRef(
    val label: String,
    val path: String,
    val pub: String = "",
    /** El documento citado, para abrirlo en la Biblioteca: «/wol/d/r4/lp-s/1102025923#h=1:0-62:0». */
    val doc: String = "",
)

/** El extracto citado de una publicación, pedido a la Biblioteca en línea. */
@Serializable
data class WolExtract(
    val title: String = "",
    val paragraphs: List<String> = emptyList(),
    /** El nombre de la publicación citada: «La Atalaya (estudio)». */
    val pub: String = "",
)

/** La ficha del estudio de La Atalaya de la semana. */
@Serializable
data class WatchtowerStudy(
    val title: String,
    val theme: String = "",
    val song: String = "",
    /** El enlace a la letra de la canción en el cancionero, si lo hay. */
    val songRef: MeetingRef? = null,
    /** El artículo entero: subtítulos, preguntas y párrafos, en orden. */
    val body: List<MeetingPart> = emptyList(),
)

/** La semana de reuniones (ruta propia /api/v1/meetings). */
@Serializable
data class MeetingsWeek(
    /** «21-27 de diciembre», en el idioma de la app. */
    val week: String,
    /** La lectura bíblica de la semana («EZEQUIEL 7, 8»). */
    val reading: String = "",
    /** Título de cada sección, como los da la Biblioteca en línea. */
    val vmTitle: String,
    val wtTitle: String,
    val vm: List<MeetingPart> = emptyList(),
    val wt: WatchtowerStudy? = null,
)

/** Una entrada de la Biblioteca en línea: una sección, una publicación o un capítulo. */
@Serializable
data class WolEntry(
    val title: String,
    /** Segunda línea: «LECCIÓN 01» arriba y aquí su título. */
    val subtitle: String = "",
    /** El año, si la lista lo da. */
    val detail: String = "",
    val path: String = "",
    val image: String = "",
    /** El icono con que la marca wol: «bk» (libros), «w», «brch»… */
    val icon: String = "",
    /** «indice», «documento», «numero» (casilla pequeña) o «grupo» (rótulo, sin ruta). */
    val kind: String = "indice",
)

/** Otra vista del mismo índice: «SECCIÓN 2», «POR TÍTULO»… */
@Serializable
data class WolTab(val title: String, val path: String, val selected: Boolean = false)

/** Una estantería o el índice de una publicación (ruta propia /api/v1/wol-library). */
@Serializable
data class WolIndex(
    val title: String = "",
    val image: String = "",
    val entries: List<WolEntry> = emptyList(),
    val tabs: List<WolTab> = emptyList(),
)

/** Un trozo del texto de un capítulo: párrafo, título, punto de lista, ilustración, fila… */
@Serializable
data class WolBlock(
    /**
     * «parrafo», «seccion», «apartado», «antetitulo», «tema», «pregunta», «punto», «cita»,
     * «verso», «nota», «imagen», «fila» o «cabecera» (de una tabla).
     */
    val type: String,
    /** HTML mínimo: b, i, sup, sub, br y enlaces `/wol/…`. */
    val text: String = "",
    /** «•», «1.»… delante del primer párrafo de un punto. */
    val marker: String = "",
    /** Cuántas listas hay por encima. */
    val level: Int = 0,
    /** Número del recuadro al que pertenece; 0 si va suelto. */
    val box: Int = 0,
    /** El párrafo de wol, para saltar a él desde un enlace `#h=`. */
    val pid: Int = 0,
    val image: String = "",
    val caption: String = "",
    val alt: String = "",
    /** Ancho entre alto, para reservarle el sitio antes de que llegue; 0 si no se sabe. */
    val ratio: Float = 0f,
    /** Ilustración pequeña en la página impresa: no se estira a todo el ancho. */
    val small: Boolean = false,
    val cells: List<String> = emptyList(),
)

/** Un capítulo o artículo de la Biblioteca en línea (ruta propia /api/v1/wol-document). */
@Serializable
data class WolDocument(
    val title: String = "",
    /** Dónde está: «rs págs. 29-32». */
    val location: String = "",
    val path: String = "",
    val blocks: List<WolBlock> = emptyList(),
)

/** El pasaje al que lleva una cita de la Biblioteca en línea (ruta propia /api/v1/wol-cite). */
@Serializable
data class WolCite(val book: Int = 0, val chapter: Int = 0, val verse: Int = 0)
