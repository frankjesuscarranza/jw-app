package es.frank.jwtablet.data

import es.frank.jwtablet.ui.T
import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Resultado en bruto de una petición: lo que enseña la pantalla de pruebas. */
data class HttpResult(
    val url: String,
    val code: Int,
    val ms: Long,
    val body: String,
    val error: String? = null,
) {
    val ok: Boolean get() = error == null && code in 200..299
}

/**
 * Cliente de la jw-api desplegada en el servidor de casa.
 * La dirección se puede cambiar desde la pantalla de pruebas y se guarda.
 */
class Api private constructor(context: Context) {

    /** Respuestas guardadas en disco (el sistema puede vaciarla si le hace falta sitio). */
    private val carpetaCache = File(context.cacheDir, "api2")

    init {
        // La caché antigua era plana y no separaba la Biblia por idioma: fuera.
        val legado = File(context.cacheDir, "api")
        if (legado.isDirectory) {
            Thread({ runCatching { legado.deleteRecursively() } }, "limpieza-api").apply { isDaemon = true }.start()
        }
    }

    val prefs: SharedPreferences =
        context.getSharedPreferences("ajustes", Context.MODE_PRIVATE)

    val simbolo: String get() = prefs.getString("idioma_simbolo", "es") ?: "es"
    val codigo: String get() = prefs.getString("idioma_codigo", "S") ?: "S"

    /** Cambia el idioma del contenido; la pantalla se encarga de recargarlo todo. */
    fun cambiarIdioma(simbolo: String, codigo: String) {
        prefs.edit().putString("idioma_simbolo", simbolo).putString("idioma_codigo", codigo).apply()
    }

    /** Idioma de la Biblia; sin elegir, el de la aplicación. */
    val bibliaSimbolo: String get() = prefs.getString("biblia_simbolo", null) ?: simbolo

    /** Elige el idioma de la Biblia; null vuelve al de la aplicación. */
    fun cambiarIdiomaBiblia(simbolo: String?) {
        prefs.edit().apply {
            if (simbolo == null) remove("biblia_simbolo") else putString("biblia_simbolo", simbolo)
        }.apply()
    }

    var baseUrl: String
        get() = prefs.getString(CLAVE_URL, URL_POR_DEFECTO) ?: URL_POR_DEFECTO
        set(value) {
            prefs.edit().putString(CLAVE_URL, value.trim().trimEnd('/')).apply()
        }

    /**
     * Modo integrado (el de serie): la app saca el contenido directamente de jw.org, sin
     * servidor propio. El modo personalizado usa el servidor jw-api de [baseUrl].
     */
    var modoIntegrado: Boolean
        get() = prefs.getString(CLAVE_MODO, "integrado") != "personalizado"
        set(value) {
            prefs.edit().putString(CLAVE_MODO, if (value) "integrado" else "personalizado").apply()
        }

    private fun esIntegrada(path: String) = modoIntegrado && path.startsWith("/api/v1/")

    /**
     * La dirección con la que se guarda una respuesta en la caché. Las rutas de la API
     * usan una clave propia, igual en ambos modos: el JSON es el mismo salga de donde
     * salga, así que lo descargado vale aunque se cambie de modo o de servidor.
     */
    private fun urlDeCache(path: String): String = when {
        path.startsWith("http") -> path
        path.startsWith("/api/v1/") -> "api:$path"
        else -> baseUrl + path
    }

    init {
        if (!prefs.getBoolean("cache_migrada_v1", false)) {
            Thread({
                runCatching { migrarClaves(carpetaCache, baseUrl) }
                prefs.edit().putBoolean("cache_migrada_v1", true).apply()
            }, "migracion-cache").apply { isDaemon = true }.start()
        }
    }

    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
        explicitNulls = false
    }

    suspend fun get(path: String): HttpResult = withContext(Dispatchers.IO) {
        if (esIntegrada(path)) return@withContext FuentesDirectas.resolver(this@Api, path)
        val url = if (path.startsWith("http")) path else baseUrl + path
        // Si falla la conexión (no una respuesta de error), se reintenta una vez enseguida:
        // cubre cortes momentáneos de la red y conexiones reutilizadas que ya estaban cerradas.
        val r = pedir(url).let { r -> if (r.error != null) { delay(300); pedir(url) } else r }
        // Un servidor sin actualizar no conoce las rutas de la Biblioteca: la app la saca ella
        // misma de jw.org, como en modo integrado, en vez de dejar la pestaña vacía.
        if (r.code == 404 && RUTAS_DE_BIBLIOTECA.any(path::startsWith)) FuentesDirectas.resolver(this@Api, path) else r
    }

    private fun pedir(url: String): HttpResult {
        val inicio = System.currentTimeMillis()
        var conexion: HttpURLConnection? = null
        try {
            conexion = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 90_000
                setRequestProperty("Accept", "application/json")
            }
            val code = conexion.responseCode
            val stream = if (code in 200..399) conexion.inputStream else conexion.errorStream
            // Leer la respuesta entera y cerrarla deja la conexión libre para reutilizarla.
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            return HttpResult(url, code, System.currentTimeMillis() - inicio, body)
        } catch (e: Exception) {
            conexion?.disconnect()
            return HttpResult(
                url = url,
                code = 0,
                ms = System.currentTimeMillis() - inicio,
                body = "",
                error = e.message ?: e.javaClass.simpleName,
            )
        }
    }

    /**
     * Pide una ruta del servidor y entrega la respuesta LÍNEA a LÍNEA, sin cargarla
     * entera en memoria: para flujos grandes como la Biblia completa (bible-all).
     * Devuelve null si todo fue bien, o el texto del error. Solo con servidor propio.
     */
    suspend fun porLineas(path: String, porLinea: (String) -> Unit): String? =
        withContext(Dispatchers.IO) {
            var conexion: HttpURLConnection? = null
            try {
                conexion = (URL(baseUrl + path).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 90_000
                    setRequestProperty("Accept", "application/x-ndjson")
                }
                if (conexion.responseCode !in 200..299) {
                    conexion.errorStream?.close()
                    return@withContext T.errorN(conexion.responseCode, path)
                }
                conexion.inputStream.bufferedReader().useLines { lineas ->
                    lineas.forEach {
                        // La lectura bloqueante no ve la cancelación: comprobarla por
                        // línea hace que Cancelar pare el flujo de verdad.
                        ensureActive()
                        if (it.isNotBlank()) porLinea(it)
                    }
                }
                null
            } catch (e: CancellationException) {
                conexion?.disconnect()
                throw e
            } catch (e: Exception) {
                conexion?.disconnect()
                e.message ?: e.javaClass.simpleName
            }
        }

    /**
     * Como [get], pero guarda la respuesta en disco. Si hay una guardada de hace menos de
     * [maxEdadMs] se usa sin preguntar al servidor; si es más vieja se pide de nuevo, y si el
     * servidor no responde se usa la vieja. Para lo que casi no cambia: libros, capítulos…
     */
    suspend fun getCached(path: String, maxEdadMs: Long): HttpResult = withContext(Dispatchers.IO) {
        val url = urlDeCache(path)
        val archivo = File(File(carpetaCache, carpetaDeCache(url)), clave(url))
        val guardado = archivo.takeIf { it.isFile }
        if (guardado != null && System.currentTimeMillis() - guardado.lastModified() < maxEdadMs) {
            runCatching { guardado.readText() }.getOrNull()?.takeIf { it.isNotEmpty() }?.let {
                return@withContext HttpResult(url, 200, 0, it)
            }
        }
        val r = get(path)
        if (r.ok && r.body.isNotEmpty()) {
            runCatching { guardar(archivo, r.body) }
            r
        } else {
            guardado?.let { viejo -> runCatching { HttpResult(url, 200, 0, viejo.readText()) }.getOrNull() } ?: r
        }
    }

    /** Guarda a mano una respuesta en la caché, como si [getCached] la hubiera pedido. */
    fun sembrar(path: String, body: String) {
        val url = urlDeCache(path)
        runCatching { guardar(File(File(carpetaCache, carpetaDeCache(url)), clave(url)), body) }
    }

    private fun guardar(archivo: File, body: String) {
        archivo.parentFile?.mkdirs()
        // Se escribe aparte y se renombra: nunca queda un archivo a medias.
        val temporal = File(carpetaCache, archivo.name + ".tmp")
        temporal.writeText(body)
        temporal.renameTo(archivo)
    }

    /** Explica en una frase por qué falló una petición. */
    fun describe(r: HttpResult): String = when {
        r.error != null -> T.noConecta(if (modoIntegrado) "jw.org" else baseUrl, r.error)
        r.code == 429 -> T.servidorLimitando
        else -> {
            val detalle = runCatching { json.decodeFromString<ApiError>(r.body).message }
                .getOrNull().orEmpty()
            T.errorN(r.code, detalle)
        }
    }

    companion object {
        const val URL_POR_DEFECTO = "http://192.168.1.40:3000"
        const val DIA = 24L * 60 * 60 * 1000
        private const val CLAVE_URL = "url_api"
        private const val CLAVE_MODO = "servidor_modo"
        private val RUTAS_DE_BIBLIOTECA =
            listOf("/api/v1/wol-library?", "/api/v1/wol-document?", "/api/v1/wol-cite?")

        /** Idiomas que ofrece la app: símbolo (/bible y /jw), código MEPS (/wol, /daily-text…) y nombre. */
        val IDIOMAS = listOf(
            Triple("es", "S", "Español"),
            Triple("en", "E", "English"),
            Triple("cat", "AN", "Català"),
        )

        /** Idiomas en que se puede leer la Biblia (símbolo de jw.org y nombre propio). */
        val IDIOMAS_BIBLIA = listOf(
            "es" to "Español",
            "en" to "English",
            "cat" to "Català",
        )

        private const val HEX = "0123456789abcdef"

        internal fun clave(url: String): String {
            val resumen = MessageDigest.getInstance("SHA-1").digest(url.toByteArray())
            val sb = StringBuilder(resumen.size * 2)
            for (b in resumen) {
                val v = b.toInt() and 0xFF
                sb.append(HEX[v ushr 4]).append(HEX[v and 0x0F])
            }
            return sb.toString()
        }

        /**
         * Las descargas de versiones anteriores se guardaban con la dirección del servidor
         * dentro de la clave; ahora la clave es común a ambos modos (`api:<ruta>`). Renombra
         * lo ya descargado (la Biblia entera, el texto diario del año) para no perderlo.
         */
        internal fun migrarClaves(carpetaCache: File, base: String): Int {
            var movidos = 0
            fun renombra(carpeta: File, path: String) {
                val viejo = File(carpeta, clave(base + path))
                if (viejo.isFile && viejo.renameTo(File(carpeta, clave("api:$path")))) movidos++
            }
            carpetaCache.listFiles()?.filter { it.isDirectory }?.forEach { carpeta ->
                val s = Regex("^biblia-([a-z]{2,3})$").find(carpeta.name)?.groupValues?.get(1)
                if (s != null) {
                    renombra(carpeta, "/api/v1/bible/$s/books")
                    for (b in 1..66) {
                        renombra(carpeta, "/api/v1/bible-info/$s/$b")
                        for (c in 1..150) renombra(carpeta, "/api/v1/bible/$s/$b/$c")
                    }
                } else if (carpeta.name == "comun") {
                    for (codigo in IDIOMAS.map { it.second }) {
                        for (anio in 2024..2030) {
                            renombra(carpeta, "/api/v1/daily-text/year?langwritten=$codigo&year=$anio")
                        }
                    }
                }
            }
            return movidos
        }

        /**
         * Subcarpeta de la caché para una URL: la Biblia va separada por idioma, para poder
         * medirla y borrarla desde Descargas; el resto comparte carpeta.
         */
        private val RUTA_DE_BIBLIA = Regex("/bible(?:-info)?/([a-z]{2,3})/")

        fun carpetaDeCache(url: String): String {
            val biblia = RUTA_DE_BIBLIA.find(url)?.groupValues?.get(1)
            return if (biblia != null) "biblia-$biblia" else "comun"
        }

        /** Idioma del contenido, elegido en Perfil. */
        val SIMBOLO: String get() = instancia?.simbolo ?: "es" // para /bible y /jw
        val CODIGO: String get() = instancia?.codigo ?: "S" // para /wol, /mediator, /pub-media y /meeting
        val BIBLIA_SIMBOLO: String get() = instancia?.bibliaSimbolo ?: SIMBOLO

        /** Etiqueta BCP 47 de un símbolo de jw.org, para el guionado («cat» es «ca»). */
        fun etiquetaLocale(simbolo: String): String = if (simbolo == "cat") "ca" else simbolo

        @Volatile
        private var instancia: Api? = null

        fun get(context: Context): Api =
            instancia ?: synchronized(this) {
                instancia ?: Api(context.applicationContext).also { instancia = it }
            }
    }
}
