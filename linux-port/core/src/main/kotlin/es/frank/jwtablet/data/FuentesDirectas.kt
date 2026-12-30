package es.frank.jwtablet.data

import es.frank.jwtablet.ui.T
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.util.zip.ZipFile

/*
 * El modo integrado: la aplicación saca el contenido directamente de jw.org, sin pasar
 * por un servidor jw-api propio. Hace el mismo trabajo que las rutas del servidor (y las
 * propias de servidor/extra) y produce EL MISMO JSON, de modo que los ViewModels y sus
 * parsers no notan la diferencia. La caché también es la misma: Api.getCached guarda lo
 * que esto resuelve igual que guardaba las respuestas del servidor.
 */
object FuentesDirectas {

    private const val CDN_PUB = "https://b.jw-cdn.org/apis/pub-media/GETPUBMEDIALINKS"
    private const val CDN_VIDEO = "https://b.jw-cdn.org/apis/mediator/v1/media-items"
    private const val AGENTE = "Mozilla/5.0 (compatible; JW-API/1.0)"

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    // Resultados caros que no cambian en toda la sesión, guardados en memoria: la tabla y
    // los grupos del resumen (por símbolo) y el árbol del último año del texto diario. El
    // candado hace que el año se baje y parsee una sola vez aunque lo pidan varios a la vez:
    // los demás esperan y lo encuentran hecho (en memoria o ya en la caché de disco).
    private val candadoAnio = Mutex()
    @Volatile private var resumenEnMemoria: Triple<String, List<FilaDeLaTabla>, List<GrupoDeLibros>>? = null
    @Volatile private var anioEnMemoria: Pair<String, JsonObject>? = null
    /** Idioma-año cuyo libro no se publica en EPUB: el día se pide a WOL y no se reintenta. */
    private val sinEpub = java.util.Collections.synchronizedSet(HashSet<String>())
    /** Las partes de la dirección de WOL de un idioma (host, locale, biblioteca). */
    @Volatile private var wolEnMemoria: Pair<String, Triple<String, String, String>>? = null
    private val UN_NUMERO = Regex("\\d+")
    private val PORTADA_WOL = Regex("^(https://[^/]+)/([^/]+)/wol/h/(.+)$")
    private val PARRAFO_HTML = Regex("<p>([\\s\\S]*?)</p>")
    private val CUALQUIER_ETIQUETA = Regex("<[^>]+>")
    private val CITA_WOL_PC = Regex("href=\"(/wol/pc/[^\"]+)\"")
    private val NUMERO_FINAL = Regex("/\\d+$")

    /**
     * Resuelve una ruta de la API como lo haría el servidor: devuelve `{"data": …}`.
     * Las rutas que la app no necesita (pantalla de pruebas) no están implementadas.
     */
    suspend fun resolver(api: Api, path: String): HttpResult {
        val url = "integrado://$path"
        val inicio = System.currentTimeMillis()
        return try {
            for ((regex, accion) in RUTAS) {
                val m = regex.matchEntire(path) ?: continue
                return HttpResult(url, 200, System.currentTimeMillis() - inicio, accion(api, m))
            }
            HttpResult(url, 404, 0, """{"success":false,"message":"${T.soloConServidor}"}""")
        } catch (e: CancellationException) {
            // La cancelación no es un error: si se convierte en HttpResult, la corrutina
            // cancelada sigue trabajando (lee caché, publica estado) en vez de parar.
            throw e
        } catch (e: Exception) {
            HttpResult(url, 0, System.currentTimeMillis() - inicio, "", error = e.message ?: e.javaClass.simpleName)
        }
    }

    private val RUTAS: List<Pair<Regex, suspend (Api, MatchResult) -> String>> = listOf(
        Regex("^/api/v1/bible/([a-z]{2,3})/books$") to { api, m ->
            libros(api, m.groupValues[1])
        },
        Regex("^/api/v1/bible/([a-z]{2,3})/(\\d+)/(\\d+)$") to { api, m ->
            capitulo(api, m.groupValues[1], m.groupValues[2].toInt(), m.groupValues[3].toInt())
        },
        Regex("^/api/v1/bible-info/([a-z]{2,3})/(\\d+)$") to { api, m ->
            infoLibro(api, m.groupValues[1], m.groupValues[2].toInt())
        },
        Regex("^/api/v1/pub-media/publication\\?pub=([\\w-]+)&langwritten=(\\w+)$") to { _, m ->
            """{"data":${publicacion(m.groupValues[1], m.groupValues[2])}}"""
        },
        Regex("^/api/v1/pub-media/watchtower\\?langwritten=(\\w+)$") to { _, m ->
            atalaya(m.groupValues[1])
        },
        // La v de la ruta sube cuando cambia la forma del JSON: así la caché vieja no estorba.
        Regex("^/api/v1/meetings\\?langwritten=(\\w+)&year=(\\d{4})&week=(\\d{1,2})(?:&v=\\d+)?$") to { _, m ->
            reuniones(m.groupValues[1], m.groupValues[2].toInt(), m.groupValues[3].toInt())
        },
        Regex("^/api/v1/mediator/media-items/(\\w+)/([\\w-]+)$") to { _, m ->
            video(m.groupValues[1], m.groupValues[2])
        },
        Regex("^/api/v1/wol-extract\\?langwritten=(\\w+)&path=([^&]+?)(?:&v=\\d+)?$") to { _, m ->
            extractoDePublicacion(m.groupValues[1], java.net.URLDecoder.decode(m.groupValues[2], "UTF-8"))
        },
        Regex("^/api/v1/wol-library\\?langwritten=(\\w+)&path=([^&]*?)(?:&v=\\d+)?$") to { _, m ->
            estanteria(m.groupValues[1], java.net.URLDecoder.decode(m.groupValues[2], "UTF-8"))
        },
        Regex("^/api/v1/wol-document\\?langwritten=(\\w+)&path=([^&]+?)(?:&v=\\d+)?$") to { _, m ->
            documento(m.groupValues[1], java.net.URLDecoder.decode(m.groupValues[2], "UTF-8"))
        },
        Regex("^/api/v1/wol-cite\\?langwritten=(\\w+)&path=([^&]+?)(?:&v=\\d+)?$") to { _, m ->
            destinoDeCita(m.groupValues[1], java.net.URLDecoder.decode(m.groupValues[2], "UTF-8"))
        },
        Regex("^/api/v1/daily-text\\?langwritten=(\\w+)&date=(\\d{4})-(\\d{2})-(\\d{2})$") to { api, m ->
            textoDelDia(api, m.groupValues[1], "${m.groupValues[2]}-${m.groupValues[3]}-${m.groupValues[4]}")
        },
        Regex("^/api/v1/daily-text/year\\?langwritten=(\\w+)&year=(\\d{4})$") to { api, m ->
            anioDeTextos(api, m.groupValues[1], m.groupValues[2].toInt())
        },
        Regex("^/api/v1/daily-text/source\\?langwritten=(\\w+)&date=(\\d{4})-(\\d{2})-(\\d{2})$") to { _, m ->
            fuenteDelDia(m.groupValues[1], "${m.groupValues[2]}-${m.groupValues[3]}-${m.groupValues[4]}")
        },
    )

    // ───────────────────────── Red ─────────────────────────

    private fun abrir(url: String, json: Boolean): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 90_000
            setRequestProperty("User-Agent", AGENTE)
            if (json) {
                setRequestProperty("Accept", "application/json")
                setRequestProperty("X-Requested-With", "XMLHttpRequest")
            }
        }

    /** Baja una página o un JSON como texto; falla con un mensaje que incluye la dirección. */
    private fun bajar(url: String, json: Boolean = false): String {
        val conexion = abrir(url, json)
        try {
            val codigo = conexion.responseCode
            if (codigo !in 200..299) {
                conexion.errorStream?.close()
                throw IllegalStateException(T.errorN(codigo, url))
            }
            // Leer la respuesta entera y cerrarla deja la conexión libre para reutilizarla.
            return conexion.inputStream.bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            conexion.disconnect()
            throw e
        }
    }

    /** Baja un archivo a disco (el EPUB del texto diario), sin cargarlo entero en memoria. */
    private fun bajarArchivo(url: String, destino: File) {
        val conexion = abrir(url, json = false)
        try {
            val codigo = conexion.responseCode
            if (codigo !in 200..299) {
                conexion.errorStream?.close()
                throw IllegalStateException(T.errorN(codigo, url))
            }
            destino.outputStream().use { salida -> conexion.inputStream.use { it.copyTo(salida) } }
        } catch (e: Exception) {
            conexion.disconnect()
            throw e
        }
    }

    /** Sigue las redirecciones y devuelve la dirección final (la portada de WOL). */
    private fun direccionFinal(url: String): String {
        var actual = url
        repeat(5) {
            val conexion = (URL(actual).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 30_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", AGENTE)
            }
            try {
                val codigo = conexion.responseCode
                if (codigo in 300..399) {
                    val siguiente = conexion.getHeaderField("Location") ?: return actual
                    actual = if (siguiente.startsWith("http")) siguiente
                    else URL(URL(actual), siguiente).toString()
                } else {
                    return actual
                }
            } finally {
                conexion.disconnect()
            }
        }
        return actual
    }

    // ───────────────────────── Biblia ─────────────────────────

    /**
     * La dirección del servicio de datos de la Biblia de estudio, escondida en la portada
     * de jw.org del idioma. Se guarda un mes: no cambia casi nunca.
     */
    private fun datosBiblia(api: Api, simbolo: String): String {
        val clave = "biblia_datos_$simbolo"
        val guardada = api.preferencias.leerTexto(clave, null)?.split('|')
        if (guardada?.size == 2) {
            val edad = System.currentTimeMillis() - (guardada[1].toLongOrNull() ?: 0L)
            if (edad < 30 * Api.DIA) return guardada[0]
        }
        val portada = bajar("https://www.jw.org/$simbolo/")
        val base = Regex("<base href=\"([^\"]+)\"").find(portada)?.groupValues?.get(1)
            ?: throw IllegalStateException(T.sinDatosBiblia(simbolo))
        val camino = Regex("data-bible_data_api=\"([^\"]+)\"").find(portada)?.groupValues?.get(1)
            ?: throw IllegalStateException(T.sinDatosBiblia(simbolo))
        // Sin barra final: a la dirección del capítulo se le añade «/rango».
        val url = (base.trimEnd('/') + "/" + camino.trimStart('/')).trimEnd('/')
        api.preferencias.guardarTexto(clave, "$url|${System.currentTimeMillis()}")
        return url
    }

    private fun libros(api: Api, simbolo: String): String {
        val datos = json.parseToJsonElement(bajar(datosBiblia(api, simbolo), json = true)).jsonObject
        val libros = datos["editionData"]?.jsonObject?.get("books")?.jsonObject
            ?: throw IllegalStateException(T.sinDatosBiblia(simbolo))
        return """{"data":$libros}"""
    }

    private fun capitulo(api: Api, simbolo: String, libro: Int, capitulo: Int): String {
        val primero = libro * 1_000_000L + capitulo * 1_000L
        val url = "${datosBiblia(api, simbolo)}/$primero-${primero + 999}"
        val datos = json.parseToJsonElement(bajar(url, json = true)).jsonObject
        val rango = datos["ranges"]?.jsonObject?.values?.firstOrNull()
            ?: throw IllegalStateException(T.errorN(404, url))
        return """{"data":$rango}"""
    }

    /**
     * Un trozo de libro pendiente de bajar: del capítulo `desde` en adelante (hasta
     * [hastaPedido] capítulos por trozo).
     */
    data class Trozo(val libro: NumberedBook, val desde: Int) {
        val hastaPedido: Int get() = minOf(desde + 11, libro.book.chapters)
    }

    /**
     * Varios trozos de libro en UNA petición: la API de datos admite hasta 12 rangos
     * separados por comas, pero además recorta cada respuesta a algo más de un mega:
     * sirve los rangos en orden hasta llenarla y devuelve la clave del último rango
     * recortada hasta donde llegó de verdad. Aquí se siembra lo que vino completo
     * (repartido por capítulos, [repartirLibro]) y se devuelve, por trozo pedido, el
     * último capítulo que quedó sembrado; con eso quien llama re-encola el resto.
     */
    fun sembrarTrozos(api: Api, simbolo: String, trozos: List<Trozo>): Map<Trozo, Int> {
        require(trozos.size <= 12) { "la API admite 12 rangos por petición" }
        val pedidos = trozos.associateBy { t ->
            val base = t.libro.number * 1_000_000L
            "${base + t.desde * 1_000L}-${base + t.hastaPedido * 1_000L + 999}"
        }
        val url = "${datosBiblia(api, simbolo)}/${pedidos.keys.joinToString(",")}"
        val datos = json.parseToJsonElement(bajar(url, json = true)).jsonObject
        val ranges = datos["ranges"]?.jsonObject ?: throw IllegalStateException(T.errorN(404, url))
        val resultado = HashMap<Trozo, Int>()
        for ((clave, valor) in ranges) {
            val inicio = clave.substringBefore('-').toLongOrNull() ?: continue
            // El rango devuelto empieza donde el pedido; el final puede venir recortado.
            val trozo = trozos.firstOrNull { t ->
                t.libro.number * 1_000_000L + t.desde * 1_000L == inicio
            } ?: continue
            val hasta = if (pedidos[clave] == trozo) {
                trozo.hastaPedido // vino entero
            } else {
                // Recortado: el último capítulo puede estar a medias; no se siembra.
                // Acotado a lo pedido, por si la clave viniera con más de la cuenta.
                val fin = clave.substringAfter('-').toLongOrNull() ?: continue
                minOf((fin / 1_000L % 1_000L).toInt() - 1, trozo.hastaPedido)
            }
            if (hasta < trozo.desde) continue
            val capitulos = repartirLibro(valor.jsonObject, trozo.libro.number, trozo.desde, hasta)
            for ((cap, cuerpo) in capitulos) {
                api.sembrar("/api/v1/bible/$simbolo/${trozo.libro.number}/$cap", cuerpo)
            }
            resultado[trozo] = hasta
        }
        return resultado
    }

    /** Campos del capítulo que usa el lector; el resto (html corrido, enlaces) sobra. */
    private val CAMPOS_DE_CAPITULO = listOf(
        "commentaries", "footnotes", "crossReferences", "superscriptions",
        "chapterOutlines", "multimedia", "pubReferences",
    )

    /**
     * Reparte el contenido de un trozo de libro en un JSON por capítulo, con la misma
     * forma que da la API al pedir el capítulo suelto: los versículos por su vsID y
     * las notas, remisiones, láminas y demás por el rango de su `source`. Lo que no
     * apunta a ningún versículo (la introducción del libro, entradas vacías) se queda
     * fuera, igual que hace la API por capítulo; el lector tampoco lo muestra. Pura.
     */
    fun repartirLibro(range: JsonObject, libro: Int, desdeCap: Int, hastaCap: Int): Map<Int, String> {
        val versiculos = range["verses"]?.jsonArray ?: JsonArray(emptyList())
        val resultado = LinkedHashMap<Int, String>()
        for (cap in desdeCap..hastaCap) {
            val desde = libro * 1_000_000L + cap * 1_000L + 1
            val hasta = desde + 998
            val delCapitulo = buildJsonObject {
                val vs = versiculos.filter { v ->
                    val id = (v as? JsonObject)?.get("vsID")?.jsonPrimitive?.contentOrNull?.toLongOrNull()
                    id != null && id in desde..hasta
                }
                put("citation", citaDelCapitulo(vs))
                put("verses", JsonArray(vs))
                for (campo in CAMPOS_DE_CAPITULO) {
                    val elementos = range[campo]?.jsonArray ?: continue
                    put(campo, JsonArray(elementos.filter { e ->
                        solapa((e as? JsonObject)?.get("source"), desde, hasta)
                    }))
                }
            }
            resultado[cap] = """{"data":$delCapitulo}"""
        }
        return resultado
    }

    /** «Filipenses&nbsp;2:1-30», a partir de los versículos del capítulo. */
    private fun citaDelCapitulo(vs: List<JsonElement>): String {
        val primera = (vs.firstOrNull() as? JsonObject)?.get("standardCitation")
            ?.jsonPrimitive?.contentOrNull ?: return ""
        val ultimo = (vs.lastOrNull() as? JsonObject)?.get("verseNumber")
            ?.jsonPrimitive?.contentOrNull
        return if (vs.size > 1 && ultimo != null) "$primera-$ultimo" else primera
    }

    /** Si el `source` («a», «a-b» o varios separados por comas) toca el rango dado. */
    private fun solapa(fuente: JsonElement?, desde: Long, hasta: Long): Boolean {
        val s = (fuente as? JsonPrimitive)?.contentOrNull ?: return false
        return s.split(',').any { parte ->
            val extremos = parte.trim().split('-')
            val a = extremos[0].toLongOrNull() ?: return@any false
            val b = extremos.getOrNull(1)?.toLongOrNull() ?: a
            a <= hasta && b >= desde
        }
    }

    /** Una página de jw.org por la caché de la app: la ficha de cada libro repite estas. */
    private suspend fun pagina(api: Api, url: String): String {
        val r = api.getCached(url, 30 * Api.DIA)
        if (!r.ok) throw IllegalStateException(r.error ?: T.errorN(r.code, url))
        return r.body
    }

    /** Páginas con la tabla y los grupos de libros: su dirección es distinta en cada idioma. */
    private val PAGINAS_RESUMEN = mapOf(
        "es" to Pair(
            "https://www.jw.org/es/biblioteca/biblia/nwt/lista-de-los-libros-de-la-biblia/",
            "https://www.jw.org/es/biblioteca/biblia/nwt/introduccion/libros-de-la-biblia/",
        ),
        "en" to Pair(
            "https://www.jw.org/en/library/bible/nwt/books-of-the-bible-list/",
            "https://www.jw.org/en/library/bible/nwt/introduction/66-books-of-the-bible/",
        ),
        "cat" to Pair(
            "https://www.jw.org/cat/biblioteca/b%C3%ADblia/nwt/taula-dels-llibres-de-la-biblia/",
            "https://www.jw.org/cat/biblioteca/b%C3%ADblia/nwt/introducci%C3%B3/66-llibres-de-la-biblia/",
        ),
    )

    private suspend fun infoLibro(api: Api, simbolo: String, libro: Int): String {
        val libros = librosComoJson(api, simbolo)
        val entrada = libros[libro.toString()]?.jsonObject
            ?: throw IllegalStateException(T.errorN(404, "bible-info/$simbolo/$libro"))
        val nombre = entrada["standardName"]?.jsonPrimitive?.content.orEmpty()
        val infoUrl = entrada["additionalPages"]?.jsonArray
            ?.map { it.jsonObject }
            ?.firstOrNull { it["type"]?.jsonPrimitive?.content == "introduction" }
            ?.get("url")?.jsonPrimitive?.content

        val paginas = PAGINAS_RESUMEN[simbolo]
        // La tabla y los grupos son los mismos para los 66 libros: se parsean una vez.
        val resumen = resumenEnMemoria?.takeIf { it.first == simbolo }
        val tabla = resumen?.second ?: paginas?.let { InfoLibros.parseTabla(pagina(api, it.first)) } ?: emptyList()
        val grupos = resumen?.third ?: paginas?.let { InfoLibros.parseGrupos(pagina(api, it.second)) } ?: emptyList()
        if (resumen == null && paginas != null) resumenEnMemoria = Triple(simbolo, tabla, grupos)
        val datos = infoUrl?.let { runCatching { InfoLibros.parseDatos(pagina(api, it)) }.getOrNull() } ?: emptyList()

        val normal = InfoLibros.normalizeBookName(nombre)
        val fila = tabla.firstOrNull { InfoLibros.normalizeBookName(it.name) == normal }
        // «Hechos de los apóstoles» es a la vez el grupo y el libro «Hechos».
        val grupo = grupos.firstOrNull { g ->
            g.names.any {
                val n = InfoLibros.normalizeBookName(it)
                n == normal || n.startsWith("$normal ")
            }
        }

        val cuerpo = buildJsonObject {
            put("book", libro)
            put("completed", fila?.completed)
            put("facts", buildJsonArray { datos.forEach { add(it) } })
            put("group", grupo?.group)
            put("groupSummary", grupo?.summary)
            put("infoUrl", infoUrl)
            put("name", nombre)
            put("place", fila?.place)
            put("timeCovered", fila?.timeCovered)
            put("writer", fila?.writer)
        }
        return """{"data":$cuerpo}"""
    }

    // ───────────────────────── Publicaciones ─────────────────────────

    private fun publicacion(pub: String, codigo: String, issue: String? = null): JsonObject {
        val numero = if (issue == null) "" else "&issue=$issue"
        val url = "$CDN_PUB?pub=$pub&langwritten=$codigo$numero&alllangs=0&output=json&txtCMSLang=E"
        return json.parseToJsonElement(bajar(url, json = true)).jsonObject
    }

    /** La Atalaya de estudio del mes corriente (desde 2016 sale un número al mes). */
    private fun atalaya(codigo: String): String {
        val hoy = LocalDate.now()
        val issue = "%04d%02d".format(hoy.year, hoy.monthValue)
        return """{"data":${publicacion("w", codigo, issue)}}"""
    }

    // ───────────────────────── Texto diario ─────────────────────────

    /** Los libros de la Biblia de un idioma, por la propia ruta integrada (ya con caché). */
    private suspend fun librosComoJson(api: Api, simbolo: String): JsonObject {
        val r = api.getCached("/api/v1/bible/$simbolo/books", 30 * Api.DIA)
        if (!r.ok) throw IllegalStateException(r.error ?: T.errorN(r.code, "books"))
        return json.parseToJsonElement(r.body).jsonObject["data"]?.jsonObject
            ?: throw IllegalStateException(T.sinDatosBiblia(simbolo))
    }

    private suspend fun indiceDeCitas(api: Api, simbolo: String): Map<String, Pair<Int, Int>> {
        val libros = librosComoJson(api, simbolo).entries.mapNotNull { (numero, libro) ->
            val b = libro.jsonObject
            fun campo(nombre: String) = b[nombre]?.jsonPrimitive?.content.orEmpty()
            LibroParaCitas(
                chapters = campo("chapterCount").toIntOrNull() ?: return@mapNotNull null,
                names = listOf(
                    campo("standardAbbreviation"),
                    campo("officialAbbreviation"),
                    campo("standardName"),
                    campo("standardSingularBookName"),
                    campo("standardSingularAbbreviation"),
                    campo("standardPluralBookName"),
                    campo("standardPluralAbbreviation"),
                ),
                number = numero.toIntOrNull() ?: return@mapNotNull null,
            )
        }
        return TextoDiarioEpub.indiceDeLibros(libros)
    }

    private fun jsonDePagina(pagina: PaginaDiaria, fecha: String): JsonObject = buildJsonObject {
        put("body", pagina.body)
        put("date", fecha)
        put("scriptures", buildJsonArray {
            pagina.scriptures.forEach { s ->
                add(buildJsonObject {
                    put("book", s.book)
                    put("chapter", s.chapter)
                    put("citation", s.citation)
                    put("text", s.text)
                    put("verse", s.verse)
                })
            }
        })
        put("sources", buildJsonArray {
            pagina.sources.forEach { f ->
                add(buildJsonObject {
                    put("reference", f.reference)
                    put("text", f.text)
                    put("title", f.title)
                })
            }
        })
        put("theme", pagina.theme)
        put("title", pagina.title)
    }

    /**
     * Descarga el EPUB de «Examinemos las Escrituras» de un año y saca los textos de todos
     * sus días, como la ruta propia del servidor. Las fechas salen del orden de las
     * páginas: si algo no cuadra, mejor fallar que servir el texto de otro día.
     */
    private suspend fun anioDeTextos(api: Api, codigo: String, anio: Int): String {
        val pub = "es${"%02d".format(anio % 100)}"
        val libroDelAnio = publicacion(pub, codigo)
        val archivos = libroDelAnio["files"]?.jsonObject?.get(codigo)?.jsonObject
        val epubUrl = archivos?.get("EPUB")?.jsonArray?.firstOrNull()?.jsonObject
            ?.get("file")?.jsonObject?.get("url")?.jsonPrimitive?.content
            ?: throw IllegalStateException(T.sinLibroDelAnio(anio))
        val locale = libroDelAnio["languages"]?.jsonObject?.get(codigo)?.jsonObject
            ?.get("locale")?.jsonPrimitive?.content ?: "en"
        val pubName = libroDelAnio["pubName"]?.jsonPrimitive?.content.orEmpty()

        val indice = indiceDeCitas(api, locale)

        val temporal = File.createTempFile("texto-diario", ".epub")
        try {
            bajarArchivo(epubUrl, temporal)
            val dias = ArrayList<JsonObject>()
            ZipFile(temporal).use { zip ->
                fun leer(nombre: String): String? = zip.getEntry(nombre)?.let { entrada ->
                    zip.getInputStream(entrada).bufferedReader().use { it.readText() }
                }

                val contenedor = leer("META-INF/container.xml")
                val rutaOpf = Regex("full-path=\"([^\"]+)\"").find(contenedor ?: "")?.groupValues?.get(1)
                    ?: "OEBPS/content.opf"
                val opf = leer(rutaOpf) ?: throw IllegalStateException(T.sinLibroDelAnio(anio))
                val carpeta = rutaOpf.substringBeforeLast('/', "").let { if (it.isEmpty()) "" else "$it/" }

                val extractos = HashMap<String, String>()
                for (pagina in TextoDiarioEpub.archivosDelSpine(opf)) {
                    val xhtml = leer(carpeta + pagina) ?: continue
                    for (archivo in TextoDiarioEpub.archivosDeExtractos(xhtml)) {
                        if (archivo !in extractos) extractos[archivo] = leer(carpeta + archivo).orEmpty()
                    }
                    val dia = TextoDiarioEpub.parsePagina(xhtml, indice, extractos) ?: continue
                    dias.add(jsonDePagina(dia, TextoDiarioEpub.fechaDelDia(anio, dias.size)))
                }
            }

            val descolocado = dias.firstOrNull { dia ->
                val titulo = dia["title"]?.jsonPrimitive?.content.orEmpty()
                val fecha = dia["date"]?.jsonPrimitive?.content.orEmpty()
                UN_NUMERO.find(titulo)?.value?.toIntOrNull() != fecha.takeLast(2).toIntOrNull()
            }
            if (dias.size != TextoDiarioEpub.diasDelAnio(anio) || descolocado != null) {
                throw IllegalStateException(T.libroDelAnioNoCuadra(anio, dias.size))
            }

            val cuerpo = buildJsonObject {
                put("days", buildJsonArray { dias.forEach { add(it) } })
                put("langwritten", codigo)
                put("pub", pub)
                put("pubName", pubName)
                put("year", anio)
            }
            return """{"data":$cuerpo}"""
        } finally {
            temporal.delete()
        }
    }

    /** El texto de un día: sale del año entero, que queda guardado en la caché. */
    private suspend fun textoDelDia(api: Api, codigo: String, fecha: String): String {
        val anio = fecha.take(4).toInt()
        val claveAnio = "$codigo-$anio"
        if (claveAnio in sinEpub) return diaPorWol(api, codigo, fecha)
        // El libro de un año no cambia: caché de disco de un año y árbol parseado en memoria.
        val datos = candadoAnio.withLock {
            anioEnMemoria?.takeIf { it.first == claveAnio }?.second ?: run {
                val r = api.getCached("/api/v1/daily-text/year?langwritten=$codigo&year=$anio", 365 * Api.DIA)
                if (!r.ok) {
                    // Idiomas sin EPUB del libro del año (p. ej. catalán): el día sale de WOL.
                    if (r.error == T.sinLibroDelAnio(anio)) {
                        sinEpub.add(claveAnio)
                        return@withLock null
                    }
                    throw IllegalStateException(r.error ?: T.errorN(r.code, "daily-text/year"))
                }
                val d = json.parseToJsonElement(r.body).jsonObject["data"]?.jsonObject
                    ?: throw IllegalStateException(T.sinLibroDelAnio(anio))
                anioEnMemoria = claveAnio to d
                d
            }
        } ?: return diaPorWol(api, codigo, fecha)
        val dia = datos["days"]?.jsonArray?.map { it.jsonObject }
            ?.firstOrNull { it["date"]?.jsonPrimitive?.content == fecha }
            ?: throw IllegalStateException(T.errorN(404, fecha))
        val cuerpo = buildJsonObject {
            dia.forEach { (clave, valor) -> put(clave, valor) }
            put("langwritten", codigo)
            put("pub", datos["pub"]!!)
            put("pubName", datos["pubName"]!!)
        }
        return """{"data":$cuerpo}"""
    }

    /**
     * Busca en la Biblioteca en línea el artículo del que sale el comentario de un día.
     * Mismo camino que la ruta propia del servidor: el texto del día en WOL enlaza las
     * citas de publicaciones (/wol/pc/…), y la última es la fuente.
     */
    /**
     * La semana de reuniones pedida a la Biblioteca en línea: la página semanal da los
     * dos documentos (Guía de actividades y artículo de La Atalaya) y los títulos de
     * sección en el idioma de la app; cada documento se baja como JSON y se parsea con
     * [ReunionesWol]. La caché de la ruta evita repetir las tres peticiones.
     */
    /**
     * El extracto de una cita de publicación (`/wol/pc/…`) de un punto del programa:
     * título de la publicación y párrafos citados, limpios como en el texto diario.
     */
    private fun extractoDePublicacion(codigo: String, ruta: String): String {
        require(ruta.startsWith("/wol/pc/")) { T.errorN(400, ruta) }
        val (host, _, _) = wolPartes(codigo)
        val item = json.parseToJsonElement(bajar("$host$ruta", json = true)).jsonObject
            .get("items")?.jsonArray?.firstOrNull()?.jsonObject
            ?: throw IllegalStateException(T.errorN(404, ruta))
        val parrafos = PARRAFO_HTML
            .findAll(TextoDiarioWol.extracto(item["content"]?.jsonPrimitive?.content.orEmpty()))
            .map { it.groupValues[1] }
        val cuerpo = buildJsonObject {
            put("title", item["title"]?.jsonPrimitive?.content.orEmpty())
            put("paragraphs", buildJsonArray { parrafos.forEach { add(it) } })
            put("pub", item["publicationTitle"]?.jsonPrimitive?.content.orEmpty())
        }
        return """{"data":$cuerpo}"""
    }

    /** Los datos de un vídeo por su clave («pub-jwb-115_7_VIDEO»): título, foto y archivos. */
    private fun video(codigo: String, clave: String): String {
        val url = "$CDN_VIDEO/$codigo/$clave?clientType=www"
        val item = json.parseToJsonElement(bajar(url, json = true)).jsonObject["media"]?.jsonArray?.firstOrNull()
            ?: throw IllegalStateException(T.errorN(404, clave))
        return """{"data":$item}"""
    }

    private fun reuniones(codigo: String, anio: Int, semana: Int): String {
        val (host, locale, biblioteca) = wolPartes(codigo)
        val pagina = bajar("$host/$locale/wol/meetings/$biblioteca/$anio/$semana")
        val (idMwb, idW) = ReunionesWol.docIds(pagina)
            ?: throw IllegalStateException(T.semanaNoDisponible)
        val (tituloVm, tituloWt) = ReunionesWol.titulosDeSecciones(pagina)
            ?: throw IllegalStateException(T.semanaNoDisponible)

        fun documento(id: String): Pair<String, String> {
            val doc = json.parseToJsonElement(bajar("$host/wol/d/$biblioteca/$id", json = true)).jsonObject
            val titulo = doc["title"]?.jsonPrimitive?.content ?: ""
            val contenido = doc["content"]?.jsonPrimitive?.content
                ?: throw IllegalStateException(T.errorN(404, "wol/d/$id"))
            return titulo to contenido
        }

        val (tituloSemana, mwb) = documento(idMwb)
        val (tituloArticulo, w) = documento(idW)
        // El nombre de la publicación de cada cita (La Atalaya, Disfruta de la
        // vida…), para que el botón se entienda sin saberse las abreviaturas, y el
        // documento, para abrirlo entero.
        val citados = HashMap<String, Pair<String, String>>()
        fun citado(ruta: String): Pair<String, String> = citados.getOrPut(ruta) {
            runCatching {
                val item = json.parseToJsonElement(bajar("$host$ruta", json = true)).jsonObject
                    .get("items")?.jsonArray?.firstOrNull()?.jsonObject
                fun campo(nombre: String) = item?.get(nombre)?.jsonPrimitive?.contentOrNull.orEmpty()
                campo("publicationTitle") to campo("url").takeIf { it.startsWith("/wol/d/") }.orEmpty()
            }.getOrDefault("" to "")
        }

        val datos = MeetingsWeek(
            week = CUALQUIER_ETIQUETA.replace(tituloSemana, "").trim(),
            reading = ReunionesWol.lectura(mwb),
            vmTitle = tituloVm,
            wtTitle = tituloWt,
            vm = ReunionesWol.programa(mwb, host).map { parte ->
                if (parte.refs.isEmpty()) {
                    parte
                } else {
                    parte.copy(
                        refs = parte.refs.map {
                            val (pub, doc) = citado(it.path.substringBefore(','))
                            it.copy(pub = pub, doc = doc)
                        },
                    )
                }
            },
            wt = ReunionesWol.atalaya(w, tituloArticulo)
                .copy(body = ReunionesWol.articulo(w, host)),
        )
        return """{"data":${json.encodeToString(MeetingsWeek.serializer(), datos)}}"""
    }

    // ───────────────────────── La Biblioteca en línea ─────────────────────────

    private val RUTA_DE_ESTANTERIA = Regex("^/[a-z-]+/wol/(?:library|publication)/[^?#]+$")
    private val RUTA_DE_CAPITULO = Regex("^/wol/(d|tc)/[\\w/-]+$")
    private val RUTA_DE_CITA = Regex("^/wol/bc/[\\w/-]+$")
    /** La clase con la que wol marca las canciones: su texto se pinta verso a verso. */
    private const val CLASE_DE_CANCION = "docClass-31"
    private val VERSICULO_DE_WOL = Regex("#v=(\\d+):(\\d+):(\\d+)")

    /** Una estantería o el índice de una publicación; con la ruta vacía, la raíz de la biblioteca. */
    private fun estanteria(codigo: String, ruta: String): String {
        val (host, locale, biblioteca) = wolPartes(codigo)
        val pedida = ruta.ifEmpty { "/$locale/wol/library/$biblioteca" }
        require(RUTA_DE_ESTANTERIA.matches(pedida) && ".." !in pedida) { T.errorN(400, ruta) }
        // Las rutas de las secciones llevan tildes («índices»): hay que codificarlas.
        val direccion = if ('%' in pedida) "$host$pedida"
        else host + java.net.URI(null, null, pedida, null).toASCIIString()
        val indice = BibliotecaWol.indice(bajar(direccion), host)
        if (indice.entries.isEmpty()) throw IllegalStateException(T.errorN(404, ruta))
        return """{"data":${json.encodeToString(WolIndex.serializer(), indice)}}"""
    }

    /** Un capítulo entero. Las entradas de los índices impresos (`/wol/tc/`) llevan al suyo. */
    private fun documento(codigo: String, ruta: String): String {
        val tipo = RUTA_DE_CAPITULO.find(ruta)?.groupValues?.get(1)
            ?: throw IllegalArgumentException(T.errorN(400, ruta))
        val (host, _, _) = wolPartes(codigo)
        val destino = if (tipo == "d") ruta else {
            json.parseToJsonElement(bajar("$host$ruta", json = true)).jsonObject["items"]?.jsonArray
                ?.firstOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.content?.substringBefore('#')
                ?.takeIf { it.startsWith("/wol/d/") }
                ?: throw IllegalStateException(T.errorN(404, ruta))
        }
        val doc = json.parseToJsonElement(bajar("$host$destino", json = true)).jsonObject
        fun campo(nombre: String) = doc[nombre]?.jsonPrimitive?.contentOrNull.orEmpty()
        val titulo = BibliotecaWol.textoPlano(campo("title"))
        val capitulo = WolDocument(
            title = titulo,
            location = BibliotecaWol.textoPlano(campo("location")),
            path = destino,
            blocks = BibliotecaWol.capitulo(
                campo("content"), titulo, host, esCancion = CLASE_DE_CANCION in campo("articleClasses").split(' '),
            ),
        )
        if (capitulo.blocks.isEmpty()) throw IllegalStateException(T.errorN(404, ruta))
        return """{"data":${json.encodeToString(WolDocument.serializer(), capitulo)}}"""
    }

    /** El libro, capítulo y versículo de una cita, aunque su texto sea solo «40, 41». */
    private fun destinoDeCita(codigo: String, ruta: String): String {
        require(RUTA_DE_CITA.matches(ruta)) { T.errorN(400, ruta) }
        val (host, _, _) = wolPartes(codigo)
        val url = json.parseToJsonElement(bajar("$host$ruta", json = true)).jsonObject["items"]?.jsonArray
            ?.firstOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull.orEmpty()
        val (libro, capitulo, versiculo) = VERSICULO_DE_WOL.find(url)?.destructured
            ?: throw IllegalStateException(T.errorN(404, ruta))
        val cita = WolCite(libro.toInt(), capitulo.toInt(), versiculo.toInt())
        return """{"data":${json.encodeToString(WolCite.serializer(), cita)}}"""
    }

    private fun wolPartes(codigo: String): Triple<String, String, String> {
        wolEnMemoria?.takeIf { it.first == codigo }?.let { return it.second }
        val portada = direccionFinal("https://wol.jw.org/wol/finder?wtlocale=$codigo")
        val partes = PORTADA_WOL.find(portada)
            ?: throw IllegalStateException(T.errorN(404, portada))
        val t = Triple(partes.groupValues[1], partes.groupValues[2], partes.groupValues[3])
        wolEnMemoria = codigo to t
        return t
    }

    /**
     * El texto de un día pedido a la Biblioteca en línea, para los idiomas cuyo libro del
     * año no sale en EPUB: `wol/dt` da el día, `wol/bc` cada cita con su texto y `wol/pc`
     * el extracto de la fuente. El resultado es el mismo JSON que produce el EPUB, y la
     * caché de la ruta del día evita repetir estas peticiones.
     */
    private fun diaPorWol(api: Api, codigo: String, fecha: String): String {
        val (host, _, biblioteca) = wolPartes(codigo)
        val dia = LocalDate.parse(fecha)
        val texto = json.parseToJsonElement(
            bajar("$host/wol/dt/$biblioteca/${dia.year}/${dia.monthValue}/${dia.dayOfMonth}", json = true)
        ).jsonObject
        val contenido = texto["items"]?.jsonArray?.firstOrNull()?.jsonObject
            ?.get("content")?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException(T.errorN(404, fecha))

        val citas = LinkedHashMap<String, CitaDiaria>()
        for (href in TextoDiarioWol.enlacesDeCitas(contenido)) {
            val item = json.parseToJsonElement(bajar("$host$href", json = true)).jsonObject
                .get("items")?.jsonArray?.firstOrNull()?.jsonObject ?: continue
            fun numero(clave: String) = item[clave]?.jsonPrimitive?.content?.toIntOrNull()
            citas[href] = CitaDiaria(
                book = numero("book") ?: continue,
                chapter = numero("first_chapter") ?: continue,
                citation = item["title"]?.jsonPrimitive?.content.orEmpty(),
                text = TextoDiarioWol.textoDeCita(item["content"]?.jsonPrimitive?.content.orEmpty()),
                verse = numero("first_verse") ?: continue,
            )
        }

        val fuente = TextoDiarioWol.enlaceDeFuente(contenido)?.let { enlace ->
            runCatching {
                val item = json.parseToJsonElement(bajar("$host$enlace", json = true)).jsonObject
                    .get("items")?.jsonArray?.firstOrNull()?.jsonObject
                    ?: return@runCatching null
                FuenteDiaria(
                    reference = TextoDiarioWol.referenciaDeFuente(contenido),
                    text = TextoDiarioWol.extracto(item["content"]?.jsonPrimitive?.content.orEmpty()),
                    title = item["title"]?.jsonPrimitive?.content.orEmpty(),
                )
            }.getOrNull()
        }

        val pagina = TextoDiarioWol.parse(contenido, citas, fuente)
            ?: throw IllegalStateException(T.errorN(404, fecha))
        val cuerpo = buildJsonObject {
            jsonDePagina(pagina, fecha).forEach { (clave, valor) -> put(clave, valor) }
            put("langwritten", codigo)
            put("pub", "es${"%02d".format(dia.year % 100)}")
            put("pubName", "")
        }
        return """{"data":$cuerpo}"""
    }

    private fun fuenteDelDia(codigo: String, fecha: String): String {
        val (host, locale, biblioteca) = wolPartes(codigo)

        val dia = LocalDate.parse(fecha)
        // Sin el idioma en la ruta, WOL responde en JSON; con él devuelve la página entera.
        val texto = json.parseToJsonElement(
            bajar("$host/wol/dt/$biblioteca/${dia.year}/${dia.monthValue}/${dia.dayOfMonth}", json = true)
        ).jsonObject
        val contenido = texto["items"]?.jsonArray?.firstOrNull()?.jsonObject
            ?.get("content")?.jsonPrimitive?.content.orEmpty()
        val citas = CITA_WOL_PC.findAll(contenido).toList()
        val ultima = citas.lastOrNull()?.groupValues?.get(1)
            ?: throw IllegalStateException(T.errorN(404, fecha))
        val primera = ultima.replace(NUMERO_FINAL, "/0")

        val articulo = json.parseToJsonElement(bajar("$host$primera", json = true)).jsonObject
        val item = articulo["items"]?.jsonArray?.firstOrNull()?.jsonObject
            ?: throw IllegalStateException(T.errorN(404, fecha))
        val titulo = item["title"]?.jsonPrimitive?.content.orEmpty()
        val urlArticulo = item["url"]?.jsonPrimitive?.content
            ?: throw IllegalStateException(T.errorN(404, fecha))
        val cuerpo = buildJsonObject {
            put("title", titulo)
            put("url", "$host/$locale$urlArticulo")
        }
        return """{"data":$cuerpo}"""
    }
}
