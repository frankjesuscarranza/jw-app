package es.frank.jwtablet.data

import es.frank.jwtablet.plataforma.EntornoPlataforma
import es.frank.jwtablet.plataforma.Preferencias
import es.frank.jwtablet.plataforma.PreferenciasArchivoWindows
import es.frank.jwtablet.plataforma.RutasPlataforma
import es.frank.jwtablet.ui.T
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
 * Cliente de contenido desacoplado de Android.
 * Funciona tanto en modo integrado (directo contra jw.org vía [FuentesDirectas])
 * como contra un servidor jw-api propio.
 */
class Api(
    val rutas: RutasPlataforma,
    val preferencias: Preferencias,
    private val transporteHttp: ((String) -> HttpResult)? = null,
) {

    /** Respuestas guardadas en disco (~/.cache/jw-app/api2 en Linux). */
    private val carpetaCache = File(rutas.carpetaCache, "api2")

    init {
        val legado = File(rutas.carpetaCache, "api")
        if (legado.isDirectory) {
            Thread({ runCatching { legado.deleteRecursively() } }, "limpieza-api").apply { isDaemon = true }.start()
        }
        if (!preferencias.leerBooleano("cache_migrada_v1", false)) {
            Thread({
                runCatching { migrarClaves(carpetaCache, baseUrl) }
                preferencias.guardarBooleano("cache_migrada_v1", true)
            }, "migracion-cache").apply { isDaemon = true }.start()
        }
    }

    val simbolo: String get() = preferencias.leerTexto("idioma_simbolo", "es") ?: "es"
    val codigo: String get() = preferencias.leerTexto("idioma_codigo", "S") ?: "S"

    /** Cambia el idioma del contenido; Preferencias emite en su StateFlow para recomponer en vivo. */
    fun cambiarIdioma(simbolo: String, codigo: String) {
        preferencias.guardarTexto("idioma_codigo", codigo)
        preferencias.guardarTexto("idioma_simbolo", simbolo)
    }

    /** Idioma de la Biblia; sin elegir, el de la aplicación. */
    val bibliaSimbolo: String get() = preferencias.leerTexto("biblia_simbolo", null) ?: simbolo

    /** Elige el idioma de la Biblia; null vuelve al de la aplicación. */
    fun cambiarIdiomaBiblia(simbolo: String?) {
        preferencias.guardarTexto("biblia_simbolo", simbolo)
    }

    var baseUrl: String
        get() = preferencias.leerTexto(CLAVE_URL, URL_POR_DEFECTO) ?: URL_POR_DEFECTO
        set(value) {
            preferencias.guardarTexto(CLAVE_URL, value.trim().trimEnd('/'))
        }

    var modoIntegrado: Boolean
        get() = preferencias.leerTexto(CLAVE_MODO, "integrado") != "personalizado"
        set(value) {
            preferencias.guardarTexto(CLAVE_MODO, if (value) "integrado" else "personalizado")
        }

    private fun esIntegrada(path: String) = modoIntegrado && path.startsWith("/api/v1/")

    private fun urlDeCache(path: String): String = when {
        path.startsWith("http") -> path
        path.startsWith("/api/v1/") -> "api:$path"
        else -> baseUrl + path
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
        val pedirFn = transporteHttp ?: ::pedir
        val r = pedirFn(url).let { r -> if (r.error != null) { delay(300); pedirFn(url) } else r }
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

    fun sembrar(path: String, body: String) {
        val url = urlDeCache(path)
        runCatching { guardar(File(File(carpetaCache, carpetaDeCache(url)), clave(url)), body) }
    }

    private fun guardar(archivo: File, body: String) {
        val padre = archivo.parentFile?.apply { mkdirs() }
        val temporal = File(padre, "${archivo.name}.${Thread.currentThread().id}.tmp")
        temporal.writeText(body)
        PreferenciasArchivoWindows.moverAtomico(temporal, archivo)
    }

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

        val IDIOMAS = listOf(
            Triple("es", "S", "Español"),
            Triple("en", "E", "English"),
            Triple("cat", "AN", "Català"),
        )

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

        internal fun migrarClaves(carpetaCache: File, base: String): Int {
            var movidos = 0
            fun renombra(carpeta: File, path: String) {
                val viejo = File(carpeta, clave(base + path))
                if (viejo.isFile) {
                    runCatching {
                        PreferenciasArchivoWindows.moverAtomico(viejo, File(carpeta, clave("api:$path")))
                        movidos++
                    }
                }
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

        private val RUTA_DE_BIBLIA = Regex("/bible(?:-info)?/([a-z]{2,3})/")

        fun carpetaDeCache(url: String): String {
            val biblia = RUTA_DE_BIBLIA.find(url)?.groupValues?.get(1)
            return if (biblia != null) "biblia-$biblia" else "comun"
        }

        val SIMBOLO: String get() = instancia?.simbolo ?: "es"
        val CODIGO: String get() = instancia?.codigo ?: "S"
        val BIBLIA_SIMBOLO: String get() = instancia?.bibliaSimbolo ?: SIMBOLO

        /** Etiqueta BCP 47 de un símbolo de jw.org, para el guionado («cat» es «ca»). */
        fun etiquetaLocale(simbolo: String): String = if (simbolo == "cat") "ca" else simbolo

        @Volatile
        private var instancia: Api? = null

        fun get(entorno: EntornoPlataforma): Api =
            instancia ?: synchronized(this) {
                instancia ?: Api(entorno.rutas, entorno.preferencias).also { instancia = it }
            }
    }
}
