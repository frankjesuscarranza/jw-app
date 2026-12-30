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
    private val FIGURA = Regex("<figure[\\s\\S]*?</figure>")
    private val FUENTE_DE_IMAGEN = Regex("src=\"([^\"]+)\"")
    /** Una cita de publicación con su texto: «<a href="/wol/pc/…"><em>lmd</em> lección 1 punto 4</a>». */
    private val CITA_PC = Regex("<a [^>]*href=\"(/wol/pc/[^\"]+)\"[^>]*>([\\s\\S]*?)</a>")
    private val PIE_DE_IMAGEN = Regex("<figcaption[^>]*>([\\s\\S]*?)</figcaption>")
    /** Una llamada de nota al pie («a», «b») dentro del texto del artículo. */
    private val NOTA_AL_PIE = Regex("<a [^>]*class=\"fn[^\"]*\"[^>]*>[\\s\\S]*?</a>")
    private val ATRIBUTO_CLASE = Regex("class=\"([^\"]*)\"")
    private val NUMERO_DE_PARRAFO = Regex("<span [^>]*class=\"[^\"]*parNum[^\"]*\"[^>]*>[\\s\\S]*?</span>")
    private val CAMPO_DE_FORMULARIO = Regex("gen-field|screenReaderText")
    private val CAMPO_DE_RESPUESTA = Regex("\\s*<div class=\"gen-field\"")
    /** El enlace a un vídeo: «…/finder?lank=pub-jwb-115_7_VIDEO&amp;wtlocale=S». */
    private val VIDEO = Regex("href=\"https://www\\.jw\\.org/finder\\?[^\"]*?lank=([\\w-]+_VIDEO)")
    private val BLOQUE_O_PARRAFO = Regex("<(h2|p|figure)([^>]*)>([\\s\\S]*?)</\\1>")
    /** Un recuadro del artículo: va en su `aside`, y lo que sigue ya es otra vez el artículo. */
    private val RECUADRO = Regex("<div [^>]*class=\"[^\"]*boxSupplement[^\"]*\"[^>]*>\\s*<aside[\\s\\S]*?</aside>")
    private val GRUPO_DE_NOTAS = Regex("<div [^>]*class=\"[^\"]*groupFootnote")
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
    fun programa(contenidoMwb: String, host: String = ""): List<MeetingPart> {
        val cuerpo = CABECERA.replace(contenidoMwb, "")
        val partes = mutableListOf<MeetingPart>()
        val elementos = ELEMENTO.findAll(cuerpo).toList()
        // Algunas semanas la ilustración viene entre la cabecera del bloque y su
        // primer punto: se guarda aquí y la hereda el punto siguiente.
        var figuraPendiente = "" to ""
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
                val hasta = if (i + 1 < elementos.size) elementos[i + 1].range.first else cuerpo.length
                figuraPendiente = imagenDe(FIGURA.find(cuerpo.substring(m.range.last + 1, hasta))?.value, host)
                partes += MeetingPart(tipo, texto)
            } else {
                var (limpio, duracion) = sinDuracion(texto)
                val hasta = if (i + 1 < elementos.size) elementos[i + 1].range.first else cuerpo.length
                val trozo = cuerpo.substring(m.range.last + 1, hasta)
                if (duracion.isEmpty()) {
                    // La duración suele venir justo después del título, en el bloque
                    // que sigue: «(10 mins.)». Solo vale si aparece ahí al principio.
                    DURACION_SUELTA.find(limpiar(trozo))?.takeIf { it.range.first < 20 }?.let {
                        duracion = it.groupValues[1].trim()
                    }
                }
                // La ilustración del punto, si la hay (o la heredada de la cabecera
                // de su bloque); su pie deja de contar como párrafo.
                var (imagen, pie) = imagenDe(FIGURA.find(trozo)?.value, host)
                // Solo los puntos la heredan: una canción intermedia no la gasta.
                if (tipo == "punto") {
                    if (imagen.isEmpty() && figuraPendiente.first.isNotEmpty()) {
                        imagen = figuraPendiente.first
                        pie = figuraPendiente.second
                    }
                    figuraPendiente = "" to ""
                }
                // Las citas de publicación del punto (lmd, th, rr…), para abrirlas al
                // toque. En una canción el enlace está en el propio título y lleva a
                // su letra en el cancionero.
                val citas = fusionarCitas(
                    CITA_PC.findAll(if (tipo == "cancion") interior else trozo)
                        .map { MeetingRef(limpiar(it.groupValues[2]), it.groupValues[1]) }
                        .filter { it.label.isNotEmpty() }
                        .distinctBy { it.path }
                        .toList(),
                )
                val parrafos = parrafos(FIGURA.replace(trozo, ""))
                partes += MeetingPart(
                    tipo, limpio, duracion,
                    parrafos.map { it.texto },
                    image = imagen, imageCaption = pie,
                    refs = citas,
                    questions = parrafos.indices.filter { parrafos[it].esPregunta },
                    videos = parrafos.flatMapIndexed { n, p -> p.videos.map { MeetingVideo(it, n) } },
                )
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
        // El enlace de la canción en la cabecera lleva a su letra en el cancionero.
        val refCancion = CITA_PC.findAll(cabecera)
            .map { MeetingRef(limpiar(it.groupValues[2]), it.groupValues[1]) }
            .firstOrNull { CANCION.containsMatchIn(it.label) }
        val tema = TEMA.find(contenidoW)?.let { limpiar(it.groupValues[1]) } ?: ""
        return WatchtowerStudy(title = limpiar(titulo), theme = tema, song = cancion, songRef = refCancion)
    }

    /** Los párrafos de desarrollo de un punto, sin la duración ya extraída ni los campos de respuesta. */
    private fun parrafos(trozo: String): List<Parrafo> =
        PARRAFO.findAll(trozo)
            .filter { !CAMPO_DE_FORMULARIO.containsMatchIn(it.groupValues[0]) }
            .map { m ->
                val entero = limpiar(m.groupValues[1])
                // La duración ya se enseña aparte: fuera también cuando abre el párrafo.
                val texto = DURACION_SUELTA.find(entero)?.takeIf { it.range.first == 0 }
                    ?.let { entero.removeRange(it.range).trim() } ?: entero
                Parrafo(
                    texto,
                    // Las preguntas llevan detrás su campo para responder.
                    esPregunta = CAMPO_DE_RESPUESTA.matchesAt(trozo, m.range.last + 1),
                    videos = VIDEO.findAll(m.groupValues[1]).map { it.groupValues[1] }.distinct().toList(),
                )
            }
            .filter { it.texto.isNotEmpty() && !DURACION_SUELTA.matches(it.texto) }
            .toList()

    private class Parrafo(val texto: String, val esPregunta: Boolean, val videos: List<String>)

    /**
     * El artículo de estudio entero, en orden: subtítulos («seccion»), preguntas
     * («pregunta»), párrafos («parrafo»), ilustraciones («imagen», con la
     * dirección en `image` y el pie en el texto), recuadros («recuadro», con sus
     * párrafos en `body`) y notas al pie («nota»). Fuera el encabezado (tema y
     * canción van aparte) y las referencias de publicación.
     */
    fun articulo(contenidoW: String, host: String = ""): List<MeetingPart> {
        val cuerpo = NUMERO_DE_PARRAFO.replace(CABECERA.replace(contenidoW, ""), "")
        val partes = mutableListOf<MeetingPart>()
        val recuadros = RECUADRO.findAll(cuerpo).map { it.range }.toList()
        val notas = GRUPO_DE_NOTAS.find(cuerpo)?.range?.first ?: cuerpo.length
        var recuadroAbierto: IntRange? = null
        for (m in BLOQUE_O_PARRAFO.findAll(cuerpo)) {
            val (etiqueta, atributos, interior) = m.destructured
            val recuadro = recuadros.firstOrNull { m.range.first in it }
            if (etiqueta == "figure") {
                val (imagen, pie) = imagenDe(m.value, host)
                if (imagen.isNotEmpty()) {
                    partes += MeetingPart("imagen", pie, image = imagen, imageCaption = pie)
                }
                continue
            }
            if (CAMPO_DE_FORMULARIO.containsMatchIn(m.value)) continue
            val clase = ATRIBUTO_CLASE.find(atributos)?.groupValues?.get(1) ?: ""
            if ("themeScrp" in clase || "pubRefs" in clase || "contextTtl" in clase) continue
            val texto = limpiar(NOTA_AL_PIE.replace(interior, ""))
            if (texto.isEmpty()) continue
            if (recuadro != null) {
                // El primer bloque del recuadro es su título; los demás se le van sumando.
                if (recuadro != recuadroAbierto) {
                    recuadroAbierto = recuadro
                    partes += if (etiqueta == "h2") MeetingPart("recuadro", texto)
                    else MeetingPart("recuadro", "", body = listOf(texto))
                } else {
                    val i = partes.indexOfLast { it.type == "recuadro" }
                    partes[i] = partes[i].copy(body = partes[i].body + texto)
                }
                continue
            }
            // Las del repaso final no llevan la clase, pero sí el campo para responder.
            val esPregunta = "qu" in clase.split(" ") || CAMPO_DE_RESPUESTA.matchesAt(cuerpo, m.range.last + 1)
            partes += when {
                etiqueta == "h2" -> MeetingPart("seccion", texto)
                m.range.first > notas -> MeetingPart("nota", texto)
                esPregunta -> MeetingPart("pregunta", texto)
                else -> MeetingPart("parrafo", texto)
            }
        }
        return partes
    }

    /**
     * Una cita partida en varios enlaces seguidos del mismo pasaje («w25.08 31
     * párrs. 1, 2,» + «6») vuelve a ser una sola: etiquetas juntas y las rutas
     * separadas por comas, para pedirlas todas al abrirla.
     */
    private fun fusionarCitas(citas: List<MeetingRef>): List<MeetingRef> {
        val fusionadas = ArrayList<MeetingRef>()
        for (cita in citas) {
            val anterior = fusionadas.lastOrNull()
            val mismoPasaje = anterior != null &&
                anterior.path.substringAfterLast(',').substringBeforeLast('/') ==
                cita.path.substringBeforeLast('/')
            if (anterior != null && mismoPasaje) {
                fusionadas[fusionadas.size - 1] = MeetingRef(
                    label = "${anterior.label} ${cita.label}".replace(ESPACIOS, " ").trim(),
                    path = "${anterior.path},${cita.path}",
                )
            } else {
                fusionadas.add(cita)
            }
        }
        return fusionadas
    }

    /** Dirección absoluta y pie de la ilustración de una figura, si los tiene. */
    private fun imagenDe(figura: String?, host: String): Pair<String, String> {
        if (figura == null) return "" to ""
        val src = FUENTE_DE_IMAGEN.find(figura)?.groupValues?.get(1) ?: return "" to ""
        val absoluta = if (src.startsWith("/")) host + src else src
        val pie = PIE_DE_IMAGEN.find(figura)?.let { limpiar(it.groupValues[1]) } ?: ""
        return absoluta to pie
    }

    /** «Lectura de la Biblia (4 mins.)» → el texto sin la duración, y la duración aparte. */
    private fun sinDuracion(texto: String): Pair<String, String> {
        val m = DURACION.find(texto) ?: return texto to ""
        return texto.removeRange(m.range).trim() to m.groupValues[1].trim()
    }
}
