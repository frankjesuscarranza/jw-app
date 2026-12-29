package es.frank.jwtablet.data

/**
 * Lector de la Biblioteca en línea (wol.jw.org): sus estanterías, el índice de cada
 * publicación y el texto de cada capítulo.
 *
 * Todo son funciones puras sobre el HTML, sin red, como [ReunionesWol]. El mismo
 * lector está portado al servidor en `servidor/extra/server/utils/wolLibraryParser.ts`: lo
 * que se cambie aquí hay que cambiarlo allí.
 */
object BibliotecaWol {

    private val TITULO_DE_PAGINA = Regex("<a class=\"backNav\"[^>]*>([\\s\\S]*?)</a>")
    private val PORTADA = Regex("id=\"contentThumbnail\" value=\"(/[^\"]*)\"")
    private val ELEMENTO_DE_LISTA = Regex("<li class=\"([^\"]*)\"[^>]*>")
    private val ENLACE = Regex("<a href=\"([^\"]+)\"")
    private val IMAGEN = Regex("<img [^>]*src=\"(/[^\"]+)\"")
    private val ICONO = Regex("jwf-jw-icons-all icon-(\\w+)")
    private val ROTULO = Regex("class=\"title\">([\\s\\S]*?)</(?:span|div)>")
    private val LINEA_1 = Regex("<div class=\"\\s*cardLine1[^\"]*\">([\\s\\S]*?)</div>")
    private val LINEA_2 = Regex("<div class=\"\\s*cardLine2[^\"]*\">([\\s\\S]*?)</div>")
    private val DETALLE = Regex("<div class=\"cardTitleDetail\">([\\s\\S]*?)</div>")
    private val IDIOMA_DE_RUTA = Regex("^/[a-z-]+(?=/wol/d/)")
    private val ETIQUETAS = Regex("<[^>]+>")
    private val ESPACIOS = Regex("\\s+")
    private val ESPACIOS_O_NBSP = Regex("[\\s\\u00a0]+")

    /** Rutas que la app sabe abrir desde una estantería o un índice. */
    private val RUTA_DE_INDICE = Regex("^/[a-z-]+/wol/(?:library|publication)/[^?#]+$")
    private val RUTA_DE_DOCUMENTO = Regex("^/wol/d/[\\w-]+/[\\w-]+/\\d+$")

    /** Enlaces del texto que se conservan: citas bíblicas, de publicaciones y otros capítulos. */
    private val ENLACE_UTIL = Regex("^/wol/(?:bc|pc|tc|d)/[\\w/-]+(?:#h=\\d+[\\d:-]*)?$")

    fun textoPlano(html: String): String =
        ESPACIOS_O_NBSP.replace(sinEntidades(ETIQUETAS.replace(html, "")), " ").trim()

    private fun sinEntidades(s: String): String =
        if ('&' !in s) s else s
            .replace("&nbsp;", " ").replace("&quot;", "\"").replace("&#39;", "'")
            .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")

    // ───────────────────────── Estanterías e índices ─────────────────────────

    /** Una página de la biblioteca: una sección, una publicación o un tramo de ella. */
    fun indice(pagina: String, host: String = ""): WolIndex {
        val marcas = ELEMENTO_DE_LISTA.findAll(pagina).toList()
        val entradas = ArrayList<WolEntry>()
        val vistas = ArrayList<WolTab>()
        for ((i, m) in marcas.withIndex()) {
            val clases = m.groupValues[1].split(' ')
            val hasta = if (i + 1 < marcas.size) marcas[i + 1].range.first else pagina.length
            val trozo = pagina.substring(m.range.last + 1, hasta)
            when {
                "group" in clases -> {
                    val rotulo = ROTULO.find(trozo)?.let { textoPlano(it.groupValues[1]) }.orEmpty()
                    if (rotulo.isNotEmpty()) entradas += WolEntry(title = rotulo, kind = "grupo")
                }
                "viewPage" in clases -> {
                    val ruta = ruta(trozo) ?: continue
                    val rotulo = ROTULO.find(trozo)?.let { textoPlano(it.groupValues[1]) }.orEmpty()
                    vistas += WolTab(rotulo, ruta, "selected" in clases)
                }
                "gridItem" in clases -> {
                    val ruta = ruta(trozo) ?: continue
                    val rotulo = ROTULO.find(trozo)?.let { textoPlano(it.groupValues[1]) }.orEmpty()
                    entradas += WolEntry(title = rotulo, path = ruta, kind = "numero")
                }
                "card" in clases -> {
                    val ruta = ruta(trozo) ?: continue
                    val icono = ICONO.find(trozo)?.groupValues?.get(1).orEmpty()
                    // Las Biblias tienen su propia pestaña: wol las abre con otro navegador.
                    if (icono == "bi") continue
                    entradas += WolEntry(
                        title = LINEA_1.find(trozo)?.let { textoPlano(it.groupValues[1]) }.orEmpty(),
                        subtitle = LINEA_2.find(trozo)?.let { textoPlano(it.groupValues[1]) }.orEmpty(),
                        detail = DETALLE.find(trozo)?.let { textoPlano(it.groupValues[1]) }.orEmpty(),
                        path = ruta,
                        image = IMAGEN.find(trozo)?.let { host + it.groupValues[1] }.orEmpty(),
                        icon = icono,
                        kind = if (ruta.startsWith("/wol/d/")) "documento" else "indice",
                    )
                }
            }
        }
        // Un grupo sin nada debajo (todo lo suyo se descartó) no se enseña.
        val utiles = entradas.filterIndexed { i, e ->
            e.kind != "grupo" || (i + 1 < entradas.size && entradas[i + 1].kind != "grupo")
        }
        return WolIndex(
            title = TITULO_DE_PAGINA.find(pagina)?.let { textoPlano(it.groupValues[1]) }.orEmpty(),
            image = PORTADA.find(pagina)?.let { host + it.groupValues[1] }.orEmpty(),
            entries = utiles,
            tabs = vistas,
        )
    }

    private fun ruta(trozo: String): String? {
        val cruda = ENLACE.find(trozo)?.groupValues?.get(1)?.let(::sinEntidades) ?: return null
        val limpia = IDIOMA_DE_RUTA.replace(cruda, "")
        return limpia.takeIf { RUTA_DE_DOCUMENTO.matches(it) || RUTA_DE_INDICE.matches(it) }
    }

    // ───────────────────────── Un capítulo ─────────────────────────

    private class Abierta(val etiqueta: String, val clases: Set<String>) {
        var numero = 0
        var marcaUsada = false
    }

    private val DE_BLOQUE = setOf(
        "p", "h1", "h2", "h3", "h4", "h5", "h6", "li", "ul", "ol", "div", "blockquote", "aside", "section",
        "figure", "figcaption", "table", "thead", "tbody", "tfoot", "tr", "td", "th", "header", "dl", "dt", "dd",
    )
    private val DE_LINEA = mapOf("strong" to "b", "b" to "b", "em" to "i", "i" to "i", "sup" to "sup", "sub" to "sub")
    private val SIN_TEXTO = setOf("textarea", "label", "script", "style", "button", "select", "svg", "video", "audio")
    private val SIN_CIERRE = setOf("img", "br", "hr", "input", "source", "meta", "link", "wbr", "col")
    private val SIN_MARCA = setOf("noMarker", "du-listStyleType--none")
    private val DE_CAJA = setOf("boxSupplement", "boxContent")

    private val TODO_EN_NEGRITA = Regex("<b>(?:(?!</b>|<a ).)+</b>(?:[\\s,]*<b>(?:(?!</b>|<a ).)+</b>)*")

    /** Lo que mide una ilustración en la página impresa; las muy pequeñas son adornos. */
    private val ADORNOS = setOf("eighth", "sixteenth", "tenth", "twelfth")
    private val PEQUENAS = setOf("quarter", "third", "half", "fifth", "sixth")

    /**
     * Un capítulo listo para leer: los bloques, sin el título (que la pantalla ya pone
     * arriba). Los libros antiguos no lo marcan como tal: viene repetido en el primer o
     * segundo párrafo, y lo que haya antes («Capítulo 5») es su antetítulo.
     */
    fun capitulo(contenido: String, titulo: String, host: String = "", esCancion: Boolean = false): List<WolBlock> {
        val todos = bloques(contenido, host, esCancion)
        val k = todos.take(4).indexOfFirst { it.type != "imagen" && textoPlano(it.text).equals(titulo, ignoreCase = true) }
        if (k < 0) return todos
        return todos.take(k).map { if (it.type == "imagen") it else it.copy(type = "antetitulo") } + todos.drop(k + 1)
    }

    /**
     * El texto de un documento, en orden y por bloques. El HTML de wol se recorre etiqueta
     * a etiqueta, no con expresiones regulares por párrafo: aquí hay de todo (recuadros,
     * listas dentro de listas, tablas, notas) y hace falta saber dentro de qué se está.
     *
     * El texto de cada bloque sale como HTML mínimo: `b`, `i`, `sup`, `sub`, `br` y los
     * enlaces que la app sabe abrir.
     */
    fun bloques(contenido: String, host: String = "", esCancion: Boolean = false): List<WolBlock> {
        val salida = ArrayList<WolBlock>()
        val pila = ArrayList<Abierta>()
        val linea = ArrayList<Pair<String, String>>() // etiqueta de origen → la que se escribió
        val texto = StringBuilder()
        val marca = StringBuilder()
        var enMarca = 0
        var pid = 0
        var caja = 0
        var cajas = 0
        var celdas: ArrayList<String>? = null
        var filaDeCabecera = false
        var imagen = ""
        var proporcion = 0f
        var descripcion = ""
        var pie = ""

        fun dentro(vararg etiquetas: String) = pila.any { it.etiqueta in etiquetas }

        fun soltar() {
            for (i in linea.indices.reversed()) if (linea[i].second.isNotEmpty() && linea[i].second != MARCA) texto.append("</").append(linea[i].second).append('>')
            linea.clear()
            enMarca = 0
            val html = ESPACIOS.replace(texto, " ").trim()
            texto.setLength(0)
            if (textoPlano(html).isEmpty()) return
            if (dentro("figure")) {
                // El pie y, si lo trae, el crédito de la foto.
                pie = (pie + " " + textoPlano(html)).trim()
                return
            }
            celdas?.takeIf { dentro("td", "th") }?.let { fila ->
                fila[fila.size - 1] = if (fila.last().isEmpty()) html else fila.last() + "<br>" + html
                return
            }
            val propia = pila.lastOrNull { it.etiqueta == "p" || it.etiqueta.length == 2 && it.etiqueta[0] == 'h' }
            val clases = propia?.clases.orEmpty()
            val punto = pila.lastOrNull { it.etiqueta == "li" }
            val nivel = pila.count { it.etiqueta == "li" }
            var rotulo = ""
            val tipo = when {
                dentro("header") && propia?.etiqueta == "h1" -> return // el título va aparte
                propia?.etiqueta == "h1" || propia?.etiqueta == "h2" -> "seccion"
                propia != null && propia.etiqueta != "p" -> "apartado"
                "themeScrp" in clases -> "tema"
                "contextTtl" in clases || "featureTtl" in clases -> "antetitulo"
                "qu" in clases -> "pregunta"
                pila.any { "fn-ref" in it.clases } -> "nota"
                esCancion && propia != null -> "verso"
                punto != null -> "punto"
                dentro("blockquote") -> "cita"
                // Los libros antiguos ponen sus subtítulos como párrafos enteros en negrita.
                html.length < 220 && TODO_EN_NEGRITA.matches(html) -> "apartado"
                else -> "parrafo"
            }
            if (punto != null && !punto.marcaUsada) {
                punto.marcaUsada = true
                val lista = pila.lastOrNull { it.etiqueta == "ol" || it.etiqueta == "ul" }
                rotulo = when {
                    marca.isNotBlank() -> textoPlano(marca.toString())
                    lista == null || lista.clases.any { it in SIN_MARCA } -> ""
                    lista.etiqueta == "ol" -> "${lista.numero}."
                    else -> "•"
                }
            }
            marca.setLength(0)
            salida += WolBlock(type = tipo, text = html, marker = rotulo, level = nivel, box = caja, pid = pid)
        }

        var i = 0
        while (i < contenido.length) {
            val menor = contenido.indexOf('<', i)
            if (menor < 0) { texto.append(contenido, i, contenido.length); break }
            (if (enMarca > 0) marca else texto).append(contenido, i, menor)
            if (contenido.startsWith("<!--", menor)) {
                i = contenido.indexOf("-->", menor).let { if (it < 0) contenido.length else it + 3 }
                continue
            }
            val mayor = finDeEtiqueta(contenido, menor)
            val cierra = contenido.getOrNull(menor + 1) == '/'
            var j = menor + if (cierra) 2 else 1
            val desde = j
            while (j < mayor && contenido[j].isLetterOrDigit()) j++
            val etiqueta = contenido.substring(desde, j).lowercase()
            val atributos = if (cierra) "" else contenido.substring(j, mayor)
            i = minOf(mayor + 1, contenido.length)

            if (cierra) {
                when (etiqueta) {
                    in DE_BLOQUE -> {
                        soltar()
                        val k = pila.indexOfLast { it.etiqueta == etiqueta }
                        if (k >= 0) while (pila.size > k) pila.removeAt(pila.size - 1)
                        when (etiqueta) {
                            "figure" -> if (imagen.isNotEmpty()) {
                                val medidas = pila.flatMap { it.clases }
                                if (medidas.none { it in ADORNOS }) {
                                    salida += WolBlock(
                                        type = "imagen", image = imagen, caption = pie, alt = descripcion,
                                        ratio = proporcion, small = medidas.any { it in PEQUENAS },
                                        box = caja, pid = pid,
                                    )
                                }
                                imagen = ""
                            }
                            "tr" -> {
                                val fila = celdas
                                if (fila != null && fila.any { it.isNotEmpty() }) {
                                    salida += WolBlock(
                                        type = if (filaDeCabecera) "cabecera" else "fila",
                                        cells = fila, box = caja, pid = pid,
                                    )
                                }
                                celdas = null
                            }
                        }
                        if (caja > 0 && pila.none(::esCaja)) caja = 0
                    }
                    "span" -> {
                        val k = linea.indexOfLast { it.first == "span" }
                        if (k >= 0) {
                            if (linea[k].second == MARCA) enMarca--
                            linea.removeAt(k)
                        }
                    }
                    else -> {
                        val k = linea.indexOfLast { it.first == etiqueta }
                        if (k >= 0) {
                            val escrita = linea.removeAt(k).second
                            if (escrita.isNotEmpty() && enMarca == 0) texto.append("</").append(escrita).append('>')
                        }
                    }
                }
                continue
            }

            val clases = atributo(atributos, "class")?.split(' ')?.filterTo(HashSet()) { it.isNotEmpty() }.orEmpty()
            if (etiqueta in SIN_TEXTO || "gen-field" in clases) {
                i = trasElCierre(contenido, i, etiqueta)
                continue
            }
            when (etiqueta) {
                "br" -> texto.append("<br>")
                "img" -> if (dentro("figure")) {
                    atributo(atributos, "src")?.let { src ->
                        val ancho = atributo(atributos, "width")?.toFloatOrNull() ?: 0f
                        val alto = atributo(atributos, "height")?.toFloatOrNull() ?: 0f
                        imagen = if (src.startsWith("/")) host + src else src
                        proporcion = if (ancho > 0f && alto > 0f) ancho / alto else 0f
                        descripcion = textoPlano(atributo(atributos, "alt").orEmpty())
                        pie = ""
                    }
                }
                in DE_BLOQUE -> {
                    soltar()
                    if (etiqueta == "li") pila.lastOrNull { it.etiqueta == "ol" || it.etiqueta == "ul" }?.let { it.numero++ }
                    val abierta = Abierta(etiqueta, clases)
                    pila += abierta
                    if (caja == 0 && esCaja(abierta)) { cajas++; caja = cajas }
                    atributo(atributos, "data-pid")?.toIntOrNull()?.let { pid = it }
                    when (etiqueta) {
                        "tr" -> { celdas = ArrayList(); filaDeCabecera = false }
                        "td", "th" -> {
                            celdas?.add("")
                            if (etiqueta == "th" && dentro("thead")) filaDeCabecera = true
                        }
                    }
                }
                in DE_LINEA -> {
                    val nueva = DE_LINEA.getValue(etiqueta)
                    linea += etiqueta to nueva
                    if (enMarca == 0) texto.append('<').append(nueva).append('>')
                }
                "a" -> {
                    val destino = atributo(atributos, "href")?.let(::sinEntidades).orEmpty()
                    val util = ENLACE_UTIL.matches(destino)
                    // La llamada de una nota («a») va como índice, sin enlace: la nota está al final.
                    val nota = "fn" in clases || "fn-symbol" in clases
                    linea += "a" to when { util -> "a"; nota -> "sup"; else -> "" }
                    if (util) texto.append("<a href=\"").append(destino).append("\">") else if (nota) texto.append("<sup>")
                }
                "span" -> {
                    val esMarca = "txtSrcBullet" in clases && dentro("li")
                    linea += "span" to if (esMarca) MARCA else ""
                    if (esMarca) enMarca++
                }
                else -> if (etiqueta !in SIN_CIERRE) linea += etiqueta to ""
            }
        }
        soltar()
        return salida
    }

    /** Una marca interna: el texto de ese `span` es el número de la lista, no parte del párrafo. */
    private const val MARCA = "#marca"
    private fun esCaja(a: Abierta) = a.etiqueta == "aside" || a.clases.any { it in DE_CAJA }

    /** Dónde acaba la etiqueta que empieza en [desde]; un «>» entre comillas no la cierra. */
    private fun finDeEtiqueta(s: String, desde: Int): Int {
        var comilla = ' '
        for (i in desde until s.length) {
            val c = s[i]
            when {
                comilla != ' ' -> if (c == comilla) comilla = ' '
                c == '"' || c == '\'' -> comilla = c
                c == '>' -> return i
            }
        }
        return s.length
    }

    /** La posición tras el cierre de la etiqueta ya abierta, contando las iguales de dentro. */
    private fun trasElCierre(s: String, desde: Int, etiqueta: String): Int {
        var hondura = 1
        var i = desde
        while (i < s.length) {
            val menor = s.indexOf('<', i)
            if (menor < 0) return s.length
            val fin = finDeEtiqueta(s, menor)
            if (s.startsWith("</$etiqueta", menor)) hondura-- else if (s.startsWith("<$etiqueta", menor)) hondura++
            i = minOf(fin + 1, s.length)
            if (hondura == 0) return i
        }
        return s.length
    }

    private fun atributo(atributos: String, nombre: String): String? {
        val clave = "$nombre=\""
        var i = atributos.indexOf(clave)
        // Que sea el atributo entero: «src» no debe casar con «data-img-small-src».
        while (i > 0 && !atributos[i - 1].isWhitespace()) i = atributos.indexOf(clave, i + 1)
        if (i < 0) return null
        val desde = i + clave.length
        val hasta = atributos.indexOf('"', desde)
        return if (hasta < 0) null else atributos.substring(desde, hasta)
    }
}
