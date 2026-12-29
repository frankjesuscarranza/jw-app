package es.frank.jwtablet.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import es.frank.jwtablet.ui.T
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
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

/**
 * La Biblioteca: publicaciones corrientes de jw.org, con su portada y su PDF.
 *
 * El catálogo es una lista de símbolos; los datos (título oficial, portada, enlace
 * y tamaño del PDF) vienen del servidor por `pub-media/publication`, así que si
 * una publicación deja de existir simplemente no se muestra. El PDF se descarga
 * directamente de jw.org y se guarda en `files/biblioteca/`.
 */
object Biblioteca {

    enum class Categoria { LIBROS, REVISTAS, FOLLETOS, CANCIONERO }

    /** Una entrada del catálogo: el símbolo de la publicación y dónde se expone. */
    data class Ficha(val simbolo: String, val categoria: Categoria, val esRevista: Boolean = false)

    /** Las publicaciones que enseña la Biblioteca. La Atalaya se resuelve al número actual. */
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

    /** Una publicación ya resuelta, lista para pintar. */
    data class Publicacion(
        val simbolo: String,
        val categoria: Categoria,
        val titulo: String,
        val portada: String?,
        val pdfUrl: String,
        val pdfBytes: Long,
    )

    private const val CACHE_MS = 7L * 24 * 60 * 60 * 1000

    /**
     * Saca de la respuesta de `pub-media/publication` lo que la Biblioteca pinta.
     * Devuelve null si falta el PDF (publicación rara o respuesta coja): se oculta.
     */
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

    // El catálogo de la sesión, por idioma: entrar y salir de la pestaña no re-parsea nada.
    @Volatile private var enMemoria: Pair<String, List<Publicacion>>? = null

    /**
     * Lo que ya hay en memoria, para pintarlo al instante mientras [cargar] busca lo que
     * falte: hay publicaciones que no existen en un idioma (dos en catalán) y, sin esto,
     * cada entrada a la pestaña volvería a enseñar los esqueletos.
     */
    fun yaCargadas(codigo: String): List<Publicacion>? = enMemoria?.takeIf { it.first == codigo }?.second

    /**
     * Pide el catálogo entero (con caché de una semana) y descarta lo que falle. Si
     * alguna ficha falló (red floja a medio cargar), en la siguiente entrada se
     * reintentan SOLO las que faltan: antes el catálogo cojo quedaba memorizado
     * para toda la sesión y la Biblioteca se veía medio vacía hasta matar la app.
     */
    suspend fun cargar(api: Api): List<Publicacion> {
        val guardado = yaCargadas(Api.CODIGO)
        if (guardado != null && guardado.size == CATALOGO.size) return guardado
        val hechas = guardado.orEmpty().associateBy { it.simbolo }
        val lista = coroutineScope {
            val calma = Semaphore(4)
            CATALOGO.map { ficha ->
                async {
                    hechas[ficha.simbolo] ?: calma.withPermit {
                        val path = if (ficha.esRevista) {
                            "/api/v1/pub-media/watchtower?langwritten=${Api.CODIGO}"
                        } else {
                            "/api/v1/pub-media/publication?pub=${ficha.simbolo}&langwritten=${Api.CODIGO}"
                        }
                        val r = api.getCached(path, CACHE_MS)
                        // El parseo del JSON, fuera del hilo principal: son respuestas grandes.
                        if (r.ok) withContext(Dispatchers.Default) { parsear(r.body, ficha) } else null
                    }
                }
            }.mapNotNull { it.await() }
        }
        if (lista.isNotEmpty()) enMemoria = Api.CODIGO to lista
        return lista
    }

    // ---- El PDF en la tablet ----

    private fun carpeta(context: Context) = File(context.filesDir, "biblioteca")

    fun archivo(context: Context, simbolo: String): File =
        File(carpeta(context), "$simbolo.pdf")

    /** Símbolos con PDF ya guardado: una sola lectura del directorio para toda la rejilla. */
    fun descargadas(context: Context): Set<String> =
        carpeta(context).list()?.mapNotNull { it.removeSuffix(".pdf").takeIf { _ -> it.endsWith(".pdf") } }
            ?.toSet().orEmpty()

    /** Baja el PDF de jw.org a `files/biblioteca/`; primero a un temporal, por si se corta. */
    suspend fun descargar(context: Context, pub: Publicacion): Boolean = withContext(Dispatchers.IO) {
        val destino = archivo(context, pub.simbolo)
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
            tmp.renameTo(destino) || throw IllegalStateException("rename")
        }.onFailure {
            // Sin restos: el temporal de una descarga fallida ocupaba sitio y
            // engordaba el peso que enseña Ajustes.
            tmp.delete()
        }.isSuccess
    }

    /** Abre el PDF con el visor de la tablet. False si no hay ninguno instalado. */
    fun abrir(context: Context, simbolo: String): Boolean {
        val uri = FileProvider.getUriForFile(
            context, "${context.packageName}.archivos", archivo(context, simbolo),
        )
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/pdf")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun eliminar(context: Context, simbolo: String) {
        archivo(context, simbolo).delete()
    }

    /** Lo que ocupan los PDF descargados, para la tarjeta Descargas de Ajustes. */
    fun peso(context: Context): Long =
        carpeta(context).listFiles().orEmpty().filter { it.name.endsWith(".pdf") }.sumOf { it.length() }

    /** El nombre de una categoría, en el idioma de la app. */
    fun nombre(categoria: Categoria): String = when (categoria) {
        Categoria.LIBROS -> T.catLibros
        Categoria.REVISTAS -> T.catRevistas
        Categoria.FOLLETOS -> T.catFolletos
        Categoria.CANCIONERO -> T.catCancionero
    }
}
