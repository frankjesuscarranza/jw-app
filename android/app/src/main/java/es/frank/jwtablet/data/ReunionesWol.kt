package es.frank.jwtablet.data

/**
 * Parser del programa de reuniones de la Biblioteca en línea (wol.jw.org).
 *
 * La página semanal de reuniones enseña dos documentos: la Guía de actividades
 * (pub `mwb`, la reunión Vida y Ministerio) y el artículo de estudio de La
 * Atalaya. De esa página salen los dos identificadores y los títulos de las
 * secciones ya en el idioma de la app; de cada documento, su contenido.
 *
 * Todo son funciones puras sobre el HTML, sin red: lo que llega se parsea aquí
 * y se prueba con HTML real guardado en los tests.
 */
object ReunionesWol {

    // En la página semanal, cada documento va en un bloque con su docId en la clase.
    private val DOC_MWB = Regex("pub-mwb docId-(\\d+)")
    private val DOC_W = Regex("pub-w docId-(\\d+)")
    private val TITULO_SECCION = Regex("<h2>([^<]+)</h2>")

    // Dentro de un documento: la cabecera, y los títulos h2/h3 del cuerpo.
    private val CABECERA = Regex("<header>[\\s\\S]*?</header>")
    private val LECTURA = Regex("<h2[^>]*>([\\s\\S]*?)</h2>")
    private val ELEMENTO = Regex("<h([23])([^>]*)>([\\s\\S]*?)</h\\1>")
    private val DURACION = Regex("\\(([^()]*\\d+[^()]*min[^()]*)\\)\\s*$")
    private val DURACION_SUELTA = Regex("\\(([^()]*\\d+[^()]*min[^()]*)\\)")
    private val TEMA = Regex("<p[^>]*class=\"[^\"]*themeScrp[^\"]*\"[^>]*>([\\s\\S]*?)</p>")
    private val PARRAFO = Regex("<p[^>]*>([\\s\\S]*?)</p>")
    private val CANCION = Regex("(?iu)^(canci[oó]n|song|can[çc][oó]) ?\\d+") // (?u): que la Ó mayúscula también cuente
    private val ETIQUETAS = Regex("<[^>]+>")
    private val ESPACIOS = Regex("[\\s\\u00a0]+")

    private fun limpiar(html: String): String =
        ESPACIOS.replace(ETIQUETAS.replace(html, ""), " ").trim()

    /** Los docId de la semana en la página de reuniones: Guía de actividades y Atalaya. */
    fun docIds(paginaSemanal: String): Pair<String, String>? {
        val mwb = DOC_MWB.find(paginaSemanal)?.groupValues?.get(1) ?: return null
        val w = DOC_W.find(paginaSemanal)?.groupValues?.get(1) ?: return null
        return mwb to w
    }

    /** Los títulos de las dos secciones, en el idioma de la página («Vida y Ministerio», «Estudio de La Atalaya»). */
    fun titulosDeSecciones(paginaSemanal: String): Pair<String, String>? {
        val titulos = TITULO_SECCION.findAll(paginaSemanal).map { limpiar(it.groupValues[1]) }.toList()
        return if (titulos.size >= 2) titulos[0] to titulos[1] else null
    }

    /** La lectura bíblica de la semana («EZEQUIEL 7, 8»), del encabezado de la Guía de actividades. */
    fun lectura(contenidoMwb: String): String {
        val cabecera = CABECERA.find(contenidoMwb)?.value ?: return ""
        return limpiar(LECTURA.find(cabecera)?.groupValues?.get(1) ?: "")
    }

    /**
     * El programa de la reunión Vida y Ministerio, en orden: los bloques
     * («TESOROS DE LA BIBLIA»…), sus puntos numerados con la duración aparte,
     * y las canciones.
     */
    fun programa(contenidoMwb: String): List<MeetingPart> {
        val cuerpo = CABECERA.replace(contenidoMwb, "")
        val partes = mutableListOf<MeetingPart>()
        val elementos = ELEMENTO.findAll(cuerpo).toList()
        for ((i, m) in elementos.withIndex()) {
            val (nivel, atributos, interior) = m.destructured
            val texto = limpiar(interior)
            if (texto.isEmpty()) continue
            val tipo = when {
                nivel == "2" -> "seccion"
                atributos.contains("dc-icon--music") -> "cancion"
                else -> "punto"
            }
            if (tipo == "seccion") {
                partes += MeetingPart(tipo, texto)
            } else {
                var (limpio, duracion) = sinDuracion(texto)
                if (duracion.isEmpty()) {
                    // La duración suele venir justo después del título, en el bloque
                    // que sigue: «(10 mins.)». Solo vale si aparece ahí al principio.
                    val hasta = if (i + 1 < elementos.size) elementos[i + 1].range.first else cuerpo.length
                    val resto = limpiar(cuerpo.substring(m.range.last + 1, hasta))
                    DURACION_SUELTA.find(resto)?.takeIf { it.range.first < 20 }?.let {
                        duracion = it.groupValues[1].trim()
                    }
                }
                partes += MeetingPart(tipo, limpio, duracion)
            }
        }
        return partes
    }

    /** La ficha del estudio de La Atalaya: título, tema (su texto base) y canción. */
    fun atalaya(contenidoW: String, titulo: String): WatchtowerStudy {
        val cabecera = CABECERA.find(contenidoW)?.value ?: ""
        val cancion = PARRAFO.findAll(cabecera)
            .map { limpiar(it.groupValues[1]) }
            .firstOrNull { CANCION.containsMatchIn(it) } ?: ""
        val tema = TEMA.find(contenidoW)?.let { limpiar(it.groupValues[1]) } ?: ""
        return WatchtowerStudy(title = limpiar(titulo), theme = tema, song = cancion)
    }

    /** «Lectura de la Biblia (4 mins.)» → el texto sin la duración, y la duración aparte. */
    private fun sinDuracion(texto: String): Pair<String, String> {
        val m = DURACION.find(texto) ?: return texto to ""
        return texto.removeRange(m.range).trim() to m.groupValues[1].trim()
    }
}
