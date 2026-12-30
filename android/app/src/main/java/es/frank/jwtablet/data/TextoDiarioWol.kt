package es.frank.jwtablet.data

/**
 * El texto diario leído de la Biblioteca en línea (wol.jw.org), para los idiomas cuyo
 * libro del año no se publica en EPUB (por ejemplo el catalán). La API `wol/dt` da el
 * día en HTML; las citas bíblicas (`/wol/bc/…`) y el extracto de la fuente (`/wol/pc/…`)
 * se piden aparte y aquí se montan en la misma [PaginaDiaria] que produce el EPUB.
 */
object TextoDiarioWol {

    private val ENCABEZADO = Regex("<h2[^>]*>([\\s\\S]*?)</h2>")
    private val TEMA = Regex("<p[^>]*class=\"themeScrp\"[^>]*>([\\s\\S]*?)</p>")
    private val CUERPO = Regex("<div class=\"bodyTxt\">([\\s\\S]*)</div>")
    private val ENLACE = Regex("<a ([^>]*)>([\\s\\S]*?)</a>")
    private val HREF_DE_ENLACE = Regex("href=\"([^\"]+)\"")
    private val ENLACE_BC = Regex("<a [^>]*href=\"(/wol/bc/[^\"]+)\"[^>]*>")
    private val ENLACE_PC = Regex("<a [^>]*href=\"(/wol/pc/[^\"]+)\"[^>]*>")
    /** La tanda final del comentario: «(<a href="/wol/pc/…">w24.05 29 § 10, 11</a>)». */
    private val TANDA_DE_FUENTE = Regex("\\(\\s*<a [^>]*href=\"/wol/pc/[\\s\\S]*?</a>\\s*\\)")
    private val PARRAFO = Regex("<p [^>]*>([\\s\\S]*?)</p>")
    /** Atributos de clase de un párrafo, para saltar preguntas y demás accesorios. */
    private val CLASE_DE_PARRAFO = Regex("<p [^>]*class=\"([^\"]*)\"")
    private val NUMERO_DE_PARRAFO = Regex("<span[^>]*class=\"parNum\"[^>]*>[\\s\\S]*?</sup></strong></span>\\s*")
    /** El número de versículo: un enlace en la prosa, un span suelto en los poéticos. */
    private val NUMERO_DE_VERSICULO = Regex("<(a|span) [^>]*class=\"[^\"]*\\bvl\\b[^\"]*\"[^>]*>[\\s\\S]*?</\\1>")
    private val CAMPO_DE_FORMULARIO = Regex("<(div|label|textarea)[^>]*class=\"[^\"]*(gen-field|screenReaderText)[^\"]*\"[\\s\\S]*?</\\1>")
    private val ETIQUETAS = Regex("<[^>]+>")
    /** «9» en «los versículos 6 y 9»: corto, pero es una cita y no una llamada de nota. */
    private val CITA_CORTA = Regex("href=\"/wol/(?:bc|pc)/")
    private val SOLO_CIFRAS = Regex("\\d+")
    private val ESPACIOS = Regex("[\\s\u00A0]+")
    private val ESPACIOS_ANTE_CIERRE = Regex("\\s+</p>")
    private val NUMERO_DE_PAGINA = Regex("<span[^>]*class=\"pageNum\"[^>]*></span>")

    private fun decodeEntities(text: String): String = text
        .replace("&nbsp;", " ")
        .replace('\u00A0', ' ')
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&lt;", "<")
        .replace("&gt;", ">")

    private fun stripTags(html: String): String =
        decodeEntities(html.replace(ETIQUETAS, "")).replace(ESPACIOS, " ").trim()

    /** Los enlaces a citas bíblicas del día, en orden y sin repetir. */
    fun enlacesDeCitas(content: String): List<String> =
        ENLACE_BC.findAll(content).map { it.groupValues[1] }.toList().distinct()

    /** El enlace a la publicación de la que sale el comentario (el último, si hay varios). */
    fun enlaceDeFuente(content: String): String? =
        ENLACE_PC.findAll(content).lastOrNull()?.groupValues?.get(1)

    /** La referencia impresa de la fuente: «w24.05 29 § 10, 11». */
    fun referenciaDeFuente(content: String): String =
        TANDA_DE_FUENTE.findAll(content).lastOrNull()?.value
            ?.let { stripTags(it).removeSurrounding("(", ")").trim() }
            .orEmpty()

    /**
     * El texto de una cita bíblica tal como lo da `wol/bc`: párrafos limpios, sin números
     * de versículo, llamadas de nota ni enlaces.
     */
    fun textoDeCita(bcContent: String): String =
        PARRAFO.findAll(bcContent)
            .map { p ->
                stripTags(
                    p.groupValues[1]
                        .replace(NUMERO_DE_VERSICULO, "")
                        .replace(ENLACE) { if (it.groupValues[2].length <= 2) "" else it.groupValues[2] }
                ).replace("*", "").trim()
            }
            .filter { it.isNotEmpty() }
            .joinToString("") { "<p>$it</p>" }

    /**
     * Los párrafos citados del artículo (`wol/pc`): fuera preguntas de repaso, campos de
     * formulario y números de párrafo; queda el texto corrido.
     */
    fun extracto(pcContent: String): String {
        val cuerpo = CUERPO.find(pcContent)?.groupValues?.get(1) ?: pcContent
        val limpio = cuerpo.replace(CAMPO_DE_FORMULARIO, "")
        val parrafos = ArrayList<String>()
        for (p in PARRAFO.findAll(limpio)) {
            val clase = CLASE_DE_PARRAFO.find(p.value)?.groupValues?.get(1).orEmpty()
            if ("qu" in clase.split(' ')) continue
            val texto = stripTags(
                p.groupValues[1]
                    .replace(NUMERO_DE_PARRAFO, "")
                    .replace(ENLACE) {
                        val (atributos, interior) = it.destructured
                        val esCita = SOLO_CIFRAS.matches(interior) && CITA_CORTA.containsMatchIn(atributos)
                        if (interior.length <= 2 && !esCita) "" else interior
                    }
            ).replace("*", "").trim()
            if (texto.isNotEmpty() && texto !in parrafos) parrafos.add(texto)
        }
        return parrafos.joinToString("") { "<p>$it</p>" }
    }

    /**
     * Monta la página del día. [citas] da, para cada enlace `/wol/bc/…`, su cita ya
     * resuelta (libro, capítulo, versículo, nombre y texto); [fuente] es el extracto ya
     * pedido a `wol/pc`, si el día lo trae.
     */
    fun parse(content: String, citas: Map<String, CitaDiaria>, fuente: FuenteDiaria?): PaginaDiaria? {
        val tema = TEMA.find(content) ?: return null
        val titulo = ENCABEZADO.findAll(content).toList().lastOrNull()
            ?.groupValues?.get(1)?.replace(NUMERO_DE_PAGINA, "")?.let { stripTags(it) }.orEmpty()
        var cuerpo = CUERPO.find(content)?.groupValues?.get(1).orEmpty()
        cuerpo = cuerpo.replace(TANDA_DE_FUENTE, "")

        // Igual que en el EPUB: cada cita se numera por orden de primera aparición y los
        // enlaces del texto pasan a `bible://libro/capítulo/versículo#n`.
        val scriptures = ArrayList<CitaDiaria>()
        fun reescribir(html: String): String = html
            .replace(ENLACE) { enlace ->
                val href = HREF_DE_ENLACE.find(enlace.groupValues[1])?.groupValues?.get(1) ?: ""
                val inner = enlace.groupValues[2]
                val cita = citas[href]
                if (cita == null) {
                    // Llamadas de nota al pie o marcas de referencia: fuera del texto corrido.
                    val plano = inner.replace(ETIQUETAS, "").trim()
                    if (plano == "*" || plano == "+") "" else inner
                } else {
                    var posicion = scriptures.indexOfFirst { it.citation == cita.citation }
                    if (posicion < 0) {
                        scriptures.add(cita)
                        posicion = scriptures.size - 1
                    }
                    "<a href=\"bible://${cita.book}/${cita.chapter}/${cita.verse}#$posicion\">$inner</a>"
                }
            }
            .replace(NUMERO_DE_PAGINA, "")
            .replace(ETIQUETAS) { etiqueta ->
                when {
                    etiqueta.value.startsWith("<p") -> "<p>"
                    etiqueta.value == "</p>" -> "</p>"
                    etiqueta.value.startsWith("<a href=\"bible://") -> etiqueta.value
                    etiqueta.value == "</a>" -> etiqueta.value
                    etiqueta.value == "<em>" || etiqueta.value == "</em>" -> etiqueta.value
                    etiqueta.value == "<strong>" || etiqueta.value == "</strong>" -> etiqueta.value
                    else -> ""
                }
            }
            .replace(ESPACIOS, " ")
            .replace(ESPACIOS_ANTE_CIERRE, "</p>")
            .replace("<p></p>", "")
            .trim()

        val theme = reescribir("<p>${tema.groupValues[1]}</p>")
        val body = reescribir(cuerpo)
        if (body.isEmpty()) return null

        return PaginaDiaria(
            body = body,
            scriptures = scriptures,
            sources = listOfNotNull(fuente),
            theme = theme,
            title = titulo,
        )
    }
}
