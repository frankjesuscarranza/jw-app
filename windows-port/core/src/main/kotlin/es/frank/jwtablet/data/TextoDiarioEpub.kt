package es.frank.jwtablet.data

import java.time.LocalDate

/*
 * Texto diario sin servidor: lectura del EPUB de «Examinemos las Escrituras todos los días».
 *
 * Es el mismo trabajo que hacen las rutas propias del servidor de casa
 * (servidor/extra/server/utils/dailyTextParser.ts), portado a Kotlin función a función
 * para que el JSON resultante sea idéntico. El EPUB trae una página XHTML por día:
 *
 *   <h2>Sábado 26 de diciembre</h2>
 *   <p class="themeScrp">…(<a epub:type="noteref" href="#citation1">Mat. 6:33</a>)…</p>
 *   <div class="bodyTxt"><p>…comentario… <a href="X-extractedN.xhtml#pcitation1">w24.07 25…</a></p></div>
 *   <div class="groupExt">… notas con el texto de cada cita: «^ (Mat. 6:33) …» …</div>
 *
 * Solo funciones puras (sin red), para poder probarlas sueltas.
 */

/** Una cita bíblica del día, con el texto de sus versículos en HTML. */
data class CitaDiaria(
    val book: Int,
    val chapter: Int,
    val citation: String,
    val text: String,
    val verse: Int,
)

/** Publicación de la que sale el comentario del día. */
data class FuenteDiaria(
    /** Referencia tal como viene impresa, p. ej. «w24.07 25 párrs. 18, 19». */
    val reference: String,
    /** Párrafos citados, en HTML. */
    val text: String,
    /** Título del artículo citado. */
    val title: String,
)

/** La página de un día del libro, ya entendida. */
data class PaginaDiaria(
    /** Comentario en HTML; las citas son enlaces `bible://libro/capítulo/versículo#n`. */
    val body: String,
    val scriptures: List<CitaDiaria>,
    val sources: List<FuenteDiaria>,
    /** Texto bíblico del día en HTML, con su cita enlazada. */
    val theme: String,
    /** P. ej. «Sábado 26 de diciembre». */
    val title: String,
)

/** Un libro de la Biblia con sus nombres y abreviaturas, para entender las citas. */
data class LibroParaCitas(val chapters: Int, val names: List<String>, val number: Int)

object TextoDiarioEpub {

    // Todos los regex compilados una sola vez: estas funciones corren 365 veces por año.
    private val ETIQUETAS = Regex("<[^>]+>")
    private val ESPACIOS = Regex("\\s+")
    private val ENTIDAD_NBSP = Regex("&nbsp;|&#160;|&#xa0;", RegexOption.IGNORE_CASE)
    private val CITA_ESCRITA = Regex("^(\\d?\\s?\\D+?)\\s+(\\d+)(?::(\\d+))?")
    private val ITEM_OPF = Regex("<item\\b[^>]*>")
    private val ID_OPF = Regex("\\bid=\"([^\"]+)\"")
    private val HREF_OPF = Regex("\\bhref=\"([^\"]+)\"")
    private val ITEMREF_OPF = Regex("<itemref\\b[^>]*\\bidref=\"([^\"]+)\"")
    private val ANCLA_EXTRACTO = Regex("href=\"([^\"#]+)#pcitation\\d+\"")
    private val SOLO_PARRAFOS = Regex("<(?!/?(?:strong|sup|em)>)[^>]+>")
    private val PARRAFO_TEMA = Regex("<p\\b[^>]*class=\"themeScrp\"[^>]*>([\\s\\S]*?)</p>")
    private val ENCABEZADO = Regex("<h2\\b[^>]*>([\\s\\S]*?)</h2>")
    private val ABRE_CUERPO = Regex("<div class=\"bodyTxt\">")
    private val CIERRA_CUERPO = Regex("<div class=\"groupExt\">|</body>")
    private val ANCLA_DE_FUENTE = Regex("href=\"([^\"#]+)#pcitation(\\d+)\"")
    // Compilada una vez con el número como grupo: construirla por ancla y por día
    // suponía recompilarla cientos de veces al parsear el año entero.
    private val EXTRACTO_DE_FUENTE = Regex(
        "<span id=\"pcitation(\\d+)\"></span><strong>\\*\\*\\*([\\s\\S]*?)\\*\\*\\*</strong></a>([\\s\\S]*?)</div>"
    )
    private val TITULO_TRAS_PAGS = Regex("\\spágs?\\.\\s[\\d,\\s-]+\\s(.+)$")
    private val NOTA_DEL_FINAL = Regex(
        "id=\"citation(\\d+)\">\\s*<p class=\"extScrpCiteTxt\">\\s*<a href=\"#citationsource\\d+\">\\^\\s*<strong>\\(([\\s\\S]*?)\\)</strong></a>([\\s\\S]*?)</div>"
    )
    private val PARRAFO_VACIO = Regex("<p>\\s*</p>")
    private val ABRE_PARRAFO = Regex("<p\\b[^>]*>")
    private val ANCLA_INVISIBLE = Regex("<span id=\"p?citationsource\\d+\"></span>")
    private val ENLACE = Regex("<a\\b([^>]*)>([\\s\\S]*?)</a>")
    private val HREF_DE_ENLACE = Regex("\\bhref=\"([^\"]*)\"")
    private val CITA_INTERNA = Regex("^#citation(\\d+)$")
    private val HTTP = Regex("^https?:")
    private val ATRIBUTOS_SOBRANTES = Regex("\\s(?:id|data-pid|class)=\"[^\"]*\"")
    private val DIVS = Regex("</?div>")
    private val ESPACIO_ANTES_DE_CIERRE = Regex("\\s+</p>")

    private fun decodeEntities(text: String): String = text
        .replace(ENTIDAD_NBSP, " ")
        .replace('\u00A0', ' ')
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&lt;", "<")
        .replace("&gt;", ">")

    private fun stripTags(html: String): String =
        decodeEntities(html.replace(ETIQUETAS, "")).replace(ESPACIOS, " ").trim()

    internal fun normalizeBookName(name: String): String =
        decodeEntities(name).replace(".", "").replace(ESPACIOS, " ").trim().lowercase()

    /** Índice de nombres y abreviaturas («mat», «1 cor», «salmos»…) a (número, capítulos). */
    fun indiceDeLibros(libros: List<LibroParaCitas>): Map<String, Pair<Int, Int>> {
        val index = LinkedHashMap<String, Pair<Int, Int>>()
        for (libro in libros) {
            for (nombre in libro.names) {
                val clave = normalizeBookName(nombre)
                if (clave.isNotEmpty() && clave !in index) index[clave] = libro.number to libro.chapters
            }
        }
        return index
    }

    /**
     * Convierte una cita escrita («Mat. 6:33», «Luc. 9:44, 45», «Jud. 20», «Hech. 7:58-8:3»)
     * en libro, capítulo y primer versículo (el campo text queda vacío).
     */
    fun parseCita(label: String, index: Map<String, Pair<Int, Int>>): CitaDiaria? {
        val citation = stripTags(label)
        val m = CITA_ESCRITA.find(citation.replace(".", "")) ?: return null
        val (numero, capitulos) = index[normalizeBookName(m.groupValues[1])] ?: return null
        val primero = m.groupValues[2].toInt()
        val verso = m.groupValues[3]
        return when {
            verso.isNotEmpty() -> CitaDiaria(numero, primero, citation, "", verso.toInt())
            // Sin «capítulo:versículo»: en los libros de un solo capítulo el número es el versículo.
            capitulos == 1 -> CitaDiaria(numero, 1, citation, "", primero)
            else -> CitaDiaria(numero, primero, citation, "", 1)
        }
    }

    /** Devuelve las páginas del EPUB en el orden de lectura (el «spine» del content.opf). */
    fun archivosDelSpine(opf: String): List<String> {
        val manifest = HashMap<String, String>()
        for (item in ITEM_OPF.findAll(opf)) {
            val id = ID_OPF.find(item.value)?.groupValues?.get(1)
            val href = HREF_OPF.find(item.value)?.groupValues?.get(1)
            if (id != null && href != null) manifest[id] = href
        }
        val archivos = ArrayList<String>()
        for (ref in ITEMREF_OPF.findAll(opf)) {
            manifest[ref.groupValues[1]]?.let { archivos.add(it) }
        }
        return archivos
    }

    /** Páginas de «texto extraído» a las que apunta la página de un día. */
    fun archivosDeExtractos(xhtml: String): List<String> =
        ANCLA_EXTRACTO.findAll(xhtml)
            .map { it.groupValues[1] }.distinct().toList()

    private const val ANCLA_FUENTE =
        "<span id=\"pcitationsource\\d+\"></span><a href=\"[^\"#]+#pcitation\\d+\">(?:(?!</a>)[\\s\\S])*</a>"

    private val TANDA_DE_FUENTES = Regex("(?:$ANCLA_FUENTE\\s*)+(?=</p>)")

    /** Deja un trozo de HTML del EPUB solo con párrafos, cursivas y números de párrafo. */
    private fun limpiarParrafos(html: String): List<String> = html
        .split("</p>")
        .map { p ->
            p.replace(SOLO_PARRAFOS, "")
                .replace(ESPACIOS, " ")
                .trim()
        }
        .filter { it.isNotEmpty() }

    /**
     * Lee la página de un día. Devuelve null si la página no es un texto diario.
     * @param xhtml La página del día.
     * @param index Los libros de la Biblia, para entender las citas.
     * @param extracts Las páginas de «texto extraído» del EPUB, por nombre de archivo.
     */
    fun parsePagina(
        xhtml: String,
        index: Map<String, Pair<Int, Int>>,
        extracts: Map<String, String> = emptyMap(),
    ): PaginaDiaria? {
        val themeMatch = PARRAFO_TEMA.find(xhtml) ?: return null

        // Con varios encabezados (el día 1 lleva también el del mes), el del día es el último.
        val headings = ENCABEZADO.findAll(xhtml).toList()
        val title = stripTags(headings.lastOrNull()?.groupValues?.get(1) ?: "")

        val afterBody = xhtml.split(ABRE_CUERPO, 2).getOrNull(1) ?: ""
        var bodyRaw = afterBody.split(CIERRA_CUERPO, 2)[0]

        // La referencia a la publicación: las anclas con las que acaba el párrafo del comentario.
        val sources = ArrayList<FuenteDiaria>()
        val sourceRun = TANDA_DE_FUENTES.find(bodyRaw)
        if (sourceRun != null) {
            val parrafos = ArrayList<String>()
            var titulo = ""
            // Los extractos de cada archivo, indexados por número de cita en una pasada.
            val porArchivo = HashMap<String, Map<String, MatchResult>>()
            for (ancla in ANCLA_DE_FUENTE.findAll(sourceRun.value)) {
                val indice = porArchivo.getOrPut(ancla.groupValues[1]) {
                    EXTRACTO_DE_FUENTE.findAll(extracts[ancla.groupValues[1]] ?: "")
                        .associateBy { it.groupValues[1] }
                }
                val extracto = indice[ancla.groupValues[2]] ?: continue
                // Encabezado: «w24 julio pág. 25 Lecciones que aprendemos de los reyes de Israel».
                val cabecera = stripTags(extracto.groupValues[2])
                if (titulo.isEmpty()) {
                    titulo = TITULO_TRAS_PAGS.find(cabecera)?.groupValues?.get(1) ?: cabecera
                }
                for (parrafo in limpiarParrafos(extracto.groupValues[3])) {
                    if (parrafo !in parrafos) parrafos.add(parrafo)
                }
            }
            sources.add(
                FuenteDiaria(
                    reference = stripTags(sourceRun.value),
                    text = parrafos.joinToString("") { "<p>$it</p>" },
                    title = titulo,
                )
            )
            bodyRaw = bodyRaw.replace(sourceRun.value, "")
        }

        // Notas del final: número de cita → cita completa (siempre con el libro) y su texto.
        val notas = HashMap<String, CitaDiaria>()
        for (nota in NOTA_DEL_FINAL.findAll(xhtml)) {
            val cita = parseCita(nota.groupValues[2], index) ?: continue
            // El texto bíblico va hasta el primer párrafo vacío; lo de después son notas al pie.
            val parrafos = (nota.groupValues[3].split(PARRAFO_VACIO, 2)[0])
                .split("</p>")
                .map { p ->
                    p.replace(ABRE_PARRAFO, "")
                        .replace("*", "")
                        .replace(ESPACIOS, " ")
                        .trim()
                }
                .filter { it.isNotEmpty() }
            notas[nota.groupValues[1]] = cita.copy(text = parrafos.joinToString("") { "<p>$it</p>" })
        }

        val scriptures = ArrayList<CitaDiaria>()
        fun reescribir(html: String): String = html
            .replace(ANCLA_INVISIBLE, "")
            .replace(ENLACE) { enlace ->
                val attrs = enlace.groupValues[1]
                val inner = enlace.groupValues[2]
                val href = HREF_DE_ENLACE.find(attrs)?.groupValues?.get(1) ?: ""
                val citation = CITA_INTERNA.find(href)
                when {
                    citation != null -> {
                        val cita = notas[citation.groupValues[1]]
                        if (cita == null) inner else {
                            var posicion = scriptures.indexOfFirst { it.citation == cita.citation }
                            if (posicion < 0) {
                                scriptures.add(cita)
                                posicion = scriptures.size - 1
                            }
                            "<a href=\"bible://${cita.book}/${cita.chapter}/${cita.verse}#$posicion\">$inner</a>"
                        }
                    }
                    HTTP.containsMatchIn(href) -> "<a href=\"$href\">$inner</a>"
                    // Enlace interno del EPUB a otra publicación: se deja como texto.
                    else -> inner
                }
            }
            .replace(ATRIBUTOS_SOBRANTES, "")
            .replace(DIVS, "")
            .replace(ESPACIOS, " ")
            .replace(ESPACIO_ANTES_DE_CIERRE, "</p>")
            .replace("<p></p>", "")
            .trim()

        val theme = reescribir(themeMatch.groupValues[1])
        val body = reescribir(bodyRaw)

        return PaginaDiaria(body = body, scriptures = scriptures, sources = sources, theme = theme, title = title)
    }

    /** Fecha (AAAA-MM-DD) del día número [indice] del año, empezando en 0. */
    fun fechaDelDia(anio: Int, indice: Int): String = LocalDate.ofYearDay(anio, indice + 1).toString()

    fun diasDelAnio(anio: Int): Int = if ((anio % 4 == 0 && anio % 100 != 0) || anio % 400 == 0) 366 else 365
}
