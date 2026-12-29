package es.frank.jwtablet.data

/** Un tramo seguido de versículos de un capítulo; [FINAL] en [hasta] es «hasta acabarlo». */
data class Tramo(val capitulo: Int, val desde: Int, val hasta: Int) {
    companion object {
        const val FINAL = Int.MAX_VALUE
    }
}

/** Un pasaje citado en un texto: cómo está escrito y qué versículos abarca. */
data class TextoCitado(val etiqueta: String, val libro: Int, val tramos: List<Tramo>) {
    /** Cita capítulos enteros («Ezequiel 9, 10»): se enseña solo el principio. */
    val esDeCapitulos: Boolean get() = tramos.all { it.desde == 1 && it.hasta == Tramo.FINAL }
}

/** Lo que cita una sección del programa: sus textos bíblicos y sus publicaciones, sin repetir. */
data class SeccionCitada(
    /** La posición de la sección entre los grupos del programa, o [LECTURA]. */
    val indice: Int,
    val titulo: String,
    /** Qué bloque es (0 Tesoros, 1 Maestros, 2 Vida Cristiana), para su color; -1, ninguno. */
    val bloque: Int,
    val textos: List<TextoCitado>,
    val referencias: List<MeetingRef>,
) {
    companion object {
        /** La lectura de la semana y lo que va antes de la primera sección. */
        const val LECTURA = -1
    }
}

/** Un versículo ya sin etiquetas ni llamadas de nota. */
data class VersoPlano(val numero: Int, val texto: String)

/** Los versículos de una cita; [sigue] si se ha recortado y el pasaje continúa. */
data class TextoDeCita(val versos: List<VersoPlano>, val sigue: Boolean)

/**
 * Reparte por secciones lo que cita el programa de una reunión, para la barra
 * derecha de Reuniones. Todo puro: ni red ni pantalla.
 */
object TextosDeReunion {

    /** Agrupa las partes en (sección → sus entradas); lo anterior a la primera sección va con clave null. */
    fun agrupar(partes: List<MeetingPart>): List<Pair<MeetingPart?, List<MeetingPart>>> {
        val grupos = ArrayList<Pair<MeetingPart?, MutableList<MeetingPart>>>()
        var actual: MutableList<MeetingPart> = ArrayList<MeetingPart>().also { grupos.add(null to it) }
        for (parte in partes) {
            if (parte.type == "seccion") {
                actual = ArrayList<MeetingPart>().also { grupos.add(parte to it) }
            } else {
                actual.add(parte)
            }
        }
        return grupos.filter { it.first != null || it.second.isNotEmpty() }
    }

    /** Las secciones de Vida y Ministerio que citan algo, en el orden del programa. */
    fun secciones(semana: MeetingsWeek, indice: Map<String, Pair<Int, Int>>): List<SeccionCitada> {
        val deUnCapitulo = librosDeUnCapitulo(indice)
        val inicio = ArrayList<String>().apply { if (semana.reading.isNotEmpty()) add(semana.reading) }
        val refsDeInicio = ArrayList<MeetingRef>()
        val secciones = ArrayList<SeccionCitada>()
        var bloque = -1
        agrupar(semana.vm).forEachIndexed { i, (seccion, partes) ->
            // Las canciones no son referencias: abren su letra, no un extracto.
            val refs = partes.filter { it.type != "cancion" }.flatMap { it.refs }
            val parrafos = partes.flatMap { it.body }
            if (seccion == null) {
                inicio += parrafos
                refsDeInicio += refs
            } else {
                bloque += 1
                secciones += SeccionCitada(
                    i, seccion.text, bloque, textosDe(parrafos, indice, deUnCapitulo), refs.distinctBy { it.path },
                )
            }
        }
        val lectura = SeccionCitada(
            SeccionCitada.LECTURA, "", -1, textosDe(inicio, indice, deUnCapitulo), refsDeInicio.distinctBy { it.path },
        )
        return (listOf(lectura) + secciones).filter { it.textos.isNotEmpty() || it.referencias.isNotEmpty() }
    }

    private fun textosDe(
        parrafos: List<String>,
        indice: Map<String, Pair<Int, Int>>,
        deUnCapitulo: Set<Int>,
    ): List<TextoCitado> = parrafos.flatMap { parrafo ->
        CitasEnTexto.detectar(parrafo, indice).map { cita ->
            citado(parrafo.substring(cita.inicio, cita.fin), cita, deUnCapitulo)
        }
    }.distinctBy { it.libro to it.tramos }

    /** Los libros sin capítulos (Judas, Filemón…): en ellos «Jud. 20» es un versículo. */
    fun librosDeUnCapitulo(indice: Map<String, Pair<Int, Int>>): Set<Int> =
        indice.values.mapNotNullTo(HashSet()) { (libro, capitulos) -> libro.takeIf { capitulos == 1 } }

    /** La cita [cita], escrita como [etiqueta], con los versículos que abarca. */
    fun citado(etiqueta: String, cita: CitaEnTexto, deUnCapitulo: Set<Int>): TextoCitado {
        val tramos = tramos(etiqueta, cita.libro in deUnCapitulo)
            .ifEmpty { listOf(Tramo(cita.capitulo, cita.versiculo, cita.versiculo)) }
        return TextoCitado(etiqueta, cita.libro, tramos)
    }

    /**
     * La cita [etiqueta] de un enlace que se sabe a dónde lleva. Sirve también cuando está
     * abreviada: «40, 41» o «versículo 21» son versículos del capítulo [capitulo].
     */
    fun citadoEn(etiqueta: String, libro: Int, capitulo: Int, versiculo: Int): TextoCitado {
        fun empiezaAhi(t: List<Tramo>) = t.firstOrNull()?.let { it.capitulo == capitulo && it.desde == versiculo } == true
        val completa = if (':' in etiqueta) tramos(etiqueta, false) else emptyList()
        val abreviada = if (':' in etiqueta) emptyList() else tramos(etiqueta, true).map { it.copy(capitulo = capitulo) }
        val tramos = when {
            empiezaAhi(completa) -> completa
            empiezaAhi(abreviada) -> abreviada
            else -> listOf(Tramo(capitulo, versiculo, versiculo))
        }
        return TextoCitado(etiqueta, libro, tramos)
    }

    /** El pasaje escrito entero, «Hechos 2:40, 41», para las citas abreviadas. */
    fun nombrar(texto: TextoCitado, indice: Map<String, Pair<Int, Int>>): String? {
        val libro = indice.entries.filter { it.value.first == texto.libro }.maxByOrNull { it.key.length }?.key ?: return null
        val nombre = libro.split(' ').joinToString(" ") { p -> if (p.length > 3) p.replaceFirstChar(Char::uppercase) else p }
        var capitulo = -1
        val pasajes = StringBuilder()
        for (t in texto.tramos) {
            if (pasajes.isNotEmpty()) pasajes.append(if (t.capitulo == capitulo) ", " else "; ")
            if (t.capitulo != capitulo) pasajes.append(t.capitulo)
            if (t.desde != 1 || t.hasta != Tramo.FINAL) {
                if (t.capitulo != capitulo) pasajes.append(':')
                pasajes.append(t.desde)
                if (t.hasta == t.desde + 1) pasajes.append(", ${t.hasta}")
                else if (t.hasta != t.desde && t.hasta != Tramo.FINAL) pasajes.append("-${t.hasta}")
            }
            capitulo = t.capitulo
        }
        return "$nombre $pasajes"
    }

    /** Dónde nombra [texto] cada una de [referencias], sin pisar las citas bíblicas [citas]. */
    fun nombradas(
        texto: String,
        referencias: List<MeetingRef>,
        citas: List<CitaEnTexto>,
    ): List<Pair<IntRange, MeetingRef>> = referencias.mapNotNull { ref ->
        val etiqueta = ref.label.trimEnd(';', ' ', '.')
        val i = if (etiqueta.length < 3) -1 else texto.indexOf(etiqueta)
        val donde = i until i + etiqueta.length
        (donde to ref).takeIf { i >= 0 && citas.none { it.inicio <= donde.last && it.fin > donde.first } }
    }.distinctBy { it.first.first }.sortedBy { it.first.first }

    private val NUMEROS = Regex("([-–—,]?)\\s?(\\d{1,3})(?::(\\d{1,3}))?")

    /** De un salto a otro capítulo («Hech. 7:58-8:3») se enseñan como mucho estos. */
    private const val MAXIMO_DE_CAPITULOS = 6

    /** Los tramos de una cita escrita: «Eze 9:5, 6» → 9:5-6; «Hech. 7:58–8:3» → 7:58-final y 8:1-3. */
    fun tramos(etiqueta: String, unSoloCapitulo: Boolean): List<Tramo> {
        // Solo lo que va detrás del nombre del libro («1 Cor. 6:18» → «6:18»).
        val numeros = etiqueta.substring(etiqueta.indexOfLast { it.isLetter() } + 1).trimStart('.', ' ', ' ')
        val porVersiculos = unSoloCapitulo || ':' in numeros
        val tramos = ArrayList<Tramo>()
        for (m in NUMEROS.findAll(numeros)) {
            val seguido = m.groupValues[1].let { it.isNotEmpty() && it != "," }
            val primero = m.groupValues[2].toInt()
            val segundo = m.groupValues[3].toIntOrNull()
            val ultimo = tramos.lastOrNull()
            when {
                !porVersiculos ->
                    if (seguido && ultimo != null) {
                        for (c in ultimo.capitulo + 1..primero) tramos += Tramo(c, 1, Tramo.FINAL)
                    } else {
                        tramos += Tramo(primero, 1, Tramo.FINAL)
                    }

                segundo != null ->
                    if (seguido && ultimo != null && primero > ultimo.capitulo) {
                        tramos[tramos.lastIndex] = ultimo.copy(hasta = Tramo.FINAL)
                        for (c in ultimo.capitulo + 1 until primero) tramos += Tramo(c, 1, Tramo.FINAL)
                        tramos += Tramo(primero, 1, segundo)
                    } else {
                        tramos += Tramo(primero, segundo, segundo)
                    }

                // «9:5, 6» y «9:5-7» alargan el tramo; «9:5, 8» empieza otro.
                ultimo != null && (seguido || primero == ultimo.hasta + 1) && primero > ultimo.desde ->
                    tramos[tramos.lastIndex] = ultimo.copy(hasta = primero)

                else -> tramos += Tramo(ultimo?.capitulo ?: 1, primero, primero)
            }
        }
        return tramos.take(MAXIMO_DE_CAPITULOS)
    }

    /** De un capítulo entero solo se enseña el principio: para leerlo está la Biblia. */
    private const val PRINCIPIO_DE_CAPITULO = 3

    /** Tope de versículos por cita, para que una muy larga no llene la barra. */
    private const val MAXIMO_DE_VERSOS = 40

    /** Los capítulos que hacen falta para enseñar [texto]. */
    fun capitulosDe(texto: TextoCitado): List<Int> =
        if (texto.esDeCapitulos) listOf(texto.tramos.first().capitulo) else texto.tramos.map { it.capitulo }.distinct()

    /** Los versículos de [texto], sacados de sus capítulos ya limpios. */
    fun elegir(texto: TextoCitado, capitulos: Map<Int, List<VersoPlano>>): TextoDeCita {
        if (texto.esDeCapitulos) {
            val versos = capitulos[texto.tramos.first().capitulo].orEmpty()
            return TextoDeCita(
                versos.take(PRINCIPIO_DE_CAPITULO),
                versos.size > PRINCIPIO_DE_CAPITULO || texto.tramos.size > 1,
            )
        }
        val versos = texto.tramos.flatMap { t ->
            capitulos[t.capitulo].orEmpty().filter { it.numero in t.desde..t.hasta }
        }
        return TextoDeCita(versos.take(MAXIMO_DE_VERSOS), versos.size > MAXIMO_DE_VERSOS)
    }

    private val NUMERO_DE_VERSO = Regex("<(sup|span) class=\"(?:verseNum|chapterNum)\"[^>]*>[\\s\\S]*?</\\1>")
    private val ETIQUETA = Regex("<[^>]+>")
    private val SALTO = Regex("<span class=\"(?:newblock|parabreak)\"></span>")
    private val ESPACIOS = Regex("[\\s  ]+")

    /** Un versículo sin su número, sus etiquetas ni las llamadas a notas. */
    fun limpiar(verso: Verse): VersoPlano = VersoPlano(
        verso.verseNumber,
        verso.content
            .replace(NUMERO_DE_VERSO, "")
            .replace(SALTO, " ")
            .replace(ETIQUETA, "")
            .replace("&nbsp;", " ").replace("&quot;", "\"").replace("&#39;", "'")
            .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
            .replace(ESPACIOS, " ")
            .trim(),
    )
}
