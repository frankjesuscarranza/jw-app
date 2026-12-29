package es.frank.jwtablet.data

import es.frank.jwtablet.plataforma.EntornoPlataforma
import es.frank.jwtablet.plataforma.PreferenciasArchivoWindows
import es.frank.jwtablet.plataforma.RutasPlataforma
import es.frank.jwtablet.ui.T
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * La Biblioteca: publicaciones corrientes de jw.org con su portada y su PDF.
 * En Linux los PDF se guardan en $XDG_DATA_HOME/jw-app/biblioteca/ y se abren con xdg-open.
 */
object Biblioteca {

    enum class Categoria { LIBROS, REVISTAS, FOLLETOS, CANCIONERO }

    data class Ficha(val simbolo: String, val categoria: Categoria, val esRevista: Boolean = false)

    val CATALOGO = listOf(
        Ficha("w", Categoria.REVISTAS, esRevista = true),
        Ficha("lff", Categoria.LIBROS),
        Ficha("lfb", Categoria.LIBROS),
        Ficha("bhs", Categoria.LIBROS),
        Ficha("jy", Categoria.LIBROS),
        Ficha("ia", Categoria.LIBROS),
        Ficha("cl", Categoria.LIBROS),
        Ficha("bt", Categoria.LIBROS),
        Ficha("rr", Categoria.LIBROS),
        Ficha("od", Categoria.LIBROS),
        Ficha("fg", Categoria.FOLLETOS),
        Ficha("ll", Categoria.FOLLETOS),
        Ficha("th", Categoria.FOLLETOS),
        Ficha("lmd", Categoria.FOLLETOS),
        Ficha("sjj", Categoria.CANCIONERO),
    )

    data class Publicacion(
        val simbolo: String,
        val categoria: Categoria,
        val titulo: String,
        val portada: String?,
        val pdfUrl: String,
        val pdfBytes: Long,
    )

    private const val CACHE_MS = 7L * 24 * 60 * 60 * 1000

    fun parsear(cuerpo: String, ficha: Ficha): Publicacion? = runCatching {
        val data = Json.parseToJsonElement(cuerpo).jsonObject["data"]!!.jsonObject
        val nombre = data["pubName"]!!.jsonPrimitive.content
        val fecha = data["formattedDate"]?.jsonPrimitive?.content
            ?.replace("&nbsp;", " ")?.trim().orEmpty()
        val idiomas = data["files"]!!.jsonObject
        val pdf = idiomas.values.first().jsonObject["PDF"]!!.jsonArray
            .map { it.jsonObject }
            .first { it["file"]!!.jsonObject["url"]!!.jsonPrimitive.content.endsWith(".pdf") }
        Publicacion(
            simbolo = ficha.simbolo,
            categoria = ficha.categoria,
            titulo = if (fecha.isEmpty()) nombre else "$nombre · $fecha",
            portada = data["pubImage"]?.jsonObject?.get("url")?.jsonPrimitive?.content
                ?.takeIf { it.isNotEmpty() },
            pdfUrl = pdf["file"]!!.jsonObject["url"]!!.jsonPrimitive.content,
            pdfBytes = pdf["filesize"]!!.jsonPrimitive.content.toLong(),
        )
    }.getOrNull()

    @Volatile private var enMemoria: Pair<String, List<Publicacion>>? = null

    /**
     * Lo que ya hay en memoria, para pintarlo al instante mientras [cargar] busca lo que
     * falte: hay publicaciones que no existen en un idioma (dos en catalán) y, sin esto,
     * cada entrada a la pestaña volvería a enseñar los esqueletos.
     */
    fun yaCargadas(codigo: String): List<Publicacion>? = enMemoria?.takeIf { it.first == codigo }?.second

    /** Pide el catálogo; si alguna ficha falló, en la siguiente entrada se reintentan solo esas. */
    suspend fun cargar(api: Api): List<Publicacion> {
        val codigo = api.codigo
        val guardado = yaCargadas(codigo)
        if (guardado != null && guardado.size == CATALOGO.size) return guardado
        val hechas = guardado.orEmpty().associateBy { it.simbolo }
        val lista = coroutineScope {
            val calma = Semaphore(4)
            CATALOGO.map { ficha ->
                async {
                    hechas[ficha.simbolo] ?: calma.withPermit {
                        val path = if (ficha.esRevista) {
                            "/api/v1/pub-media/watchtower?langwritten=$codigo"
                        } else {
                            "/api/v1/pub-media/publication?pub=${ficha.simbolo}&langwritten=$codigo"
                        }
                        val r = api.getCached(path, CACHE_MS)
                        if (r.ok) withContext(Dispatchers.Default) { parsear(r.body, ficha) } else null
                    }
                }
            }.mapNotNull { it.await() }
        }
        if (lista.isNotEmpty()) enMemoria = codigo to lista
        return lista
    }

    private fun carpeta(rutas: RutasPlataforma) = File(rutas.carpetaDatos, "biblioteca")

    fun archivo(rutas: RutasPlataforma, simbolo: String): File =
        File(carpeta(rutas), "$simbolo.pdf")

    fun descargadas(rutas: RutasPlataforma): Set<String> =
        carpeta(rutas).list()?.mapNotNull { it.removeSuffix(".pdf").takeIf { _ -> it.endsWith(".pdf") } }
            ?.toSet().orEmpty()

    suspend fun descargar(rutas: RutasPlataforma, pub: Publicacion): Boolean = withContext(Dispatchers.IO) {
        val destino = archivo(rutas, pub.simbolo)
        destino.parentFile?.mkdirs()
        val tmp = File(destino.parentFile, "${destino.name}.tmp")
        runCatching {
            val conexion = URL(pub.pdfUrl).openConnection() as HttpURLConnection
            conexion.connectTimeout = 15_000
            conexion.readTimeout = 60_000
            try {
                conexion.inputStream.use { entrada ->
                    tmp.outputStream().use { salida -> entrada.copyTo(salida) }
                }
            } finally {
                conexion.disconnect()
            }
            if (tmp.length() == 0L) throw IllegalStateException("vacío")
            PreferenciasArchivoWindows.moverAtomico(tmp, destino)
        }.onFailure {
            // Sin restos: el temporal de una descarga fallida ocupaba sitio.
            tmp.delete()
        }.isSuccess
    }

    fun abrir(entorno: EntornoPlataforma, simbolo: String): Boolean =
        entorno.sistema.abrirPdf(archivo(entorno.rutas, simbolo))

    fun eliminar(rutas: RutasPlataforma, simbolo: String) {
        archivo(rutas, simbolo).delete()
    }

    fun peso(rutas: RutasPlataforma): Long =
        carpeta(rutas).listFiles().orEmpty().filter { it.name.endsWith(".pdf") }.sumOf { it.length() }

    fun nombre(categoria: Categoria): String = when (categoria) {
        Categoria.LIBROS -> T.catLibros
        Categoria.REVISTAS -> T.catRevistas
        Categoria.FOLLETOS -> T.catFolletos
        Categoria.CANCIONERO -> T.catCancionero
    }
}
