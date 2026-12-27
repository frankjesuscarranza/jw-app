package es.frank.jwtablet.data

import android.content.Context
import es.frank.jwtablet.ui.T
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject

/**
 * Baja la Biblia entera de un idioma: primero borra lo que hubiera de ese idioma (lo
 * descargado suelto queda sustituido por la copia completa) y luego baja libro a libro.
 * Con servidor propio pide cada libro EMPAQUETADO (ruta bible-pack: todos sus capítulos
 * y su ficha en una respuesta, 67 peticiones en total); en modo integrado jw.org no
 * empaqueta, así que se piden los capítulos de uno en uno, con calma. Vive fuera de las
 * pantallas: la descarga sigue aunque se cambie de pestaña. Solo una a la vez.
 */
object DescargadorBiblia {

    data class Progreso(
        val simbolo: String,
        val hechos: Int,
        val total: Int,
        val error: String? = null,
        val terminada: Boolean = false,
    )

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _progreso = MutableStateFlow<Progreso?>(null)
    val progreso = _progreso.asStateFlow()
    private var trabajo: Job? = null

    /** Marca que deja una descarga completa, para poder decirlo en Descargas. */
    fun marcaCompleta(context: Context, simbolo: String): File =
        File(File(File(context.cacheDir, "api2"), "biblia-$simbolo"), ".completa")

    fun cancelar() {
        trabajo?.cancel()
        _progreso.value = null
    }

    /** Deja de mostrar el resultado (terminado o fallido) de la última descarga. */
    fun despedir() {
        if (trabajo?.isActive != true) _progreso.value = null
    }

    /**
     * Pide una ruta aguantando los límites del servidor: ante un 429 espera cada vez
     * más (2 s, 4 s… hasta 1 min) y vuelve a intentarlo; otros fallos se reintentan un
     * par de veces. Devuelve el cuerpo, o null si al final no se consiguió.
     */
    private suspend fun pedirConCalma(api: Api, ruta: String): String? {
        var esperaLimite = 2_000L
        var reintentosNormales = 0
        while (true) {
            val r = api.get(ruta)
            when {
                r.ok && r.body.isNotEmpty() -> return r.body
                r.code == 429 && esperaLimite <= 64_000L -> {
                    delay(esperaLimite)
                    esperaLimite *= 2
                }
                reintentosNormales < 2 -> {
                    reintentosNormales++
                    delay(900)
                }
                else -> return null
            }
        }
    }

    /**
     * Modo integrado: un libro capítulo a capítulo directamente de jw.org, con una pausa
     * corta entre peticiones para no agobiar. Cada respuesta queda sembrada en la caché.
     */
    private suspend fun descargarLibroSuelto(api: Api, simbolo: String, libro: NumberedBook): Boolean {
        for (c in 1..libro.book.chapters) {
            val ruta = "/api/v1/bible/$simbolo/${libro.number}/$c"
            val body = pedirConCalma(api, ruta) ?: return false
            api.sembrar(ruta, body)
            delay(150)
        }
        pedirConCalma(api, "/api/v1/bible-info/$simbolo/${libro.number}")?.let {
            api.sembrar("/api/v1/bible-info/$simbolo/${libro.number}", it)
        }
        return true
    }

    /**
     * Reparte un paquete de libro en la caché, como si cada capítulo y la ficha se
     * hubieran pedido sueltos: el lector los encuentra sin enterarse de nada.
     */
    private fun sembrarPaquete(api: Api, simbolo: String, libro: NumberedBook, body: String): Boolean =
        runCatching {
            val data = api.json.parseToJsonElement(body).jsonObject["data"]?.jsonObject
                ?: return false
            val capitulos = data["chapters"]?.jsonObject ?: return false
            if (capitulos.size < libro.book.chapters) return false
            capitulos.forEach { (c, capitulo) ->
                api.sembrar("/api/v1/bible/$simbolo/${libro.number}/$c", """{"data":$capitulo}""")
            }
            data["info"]?.takeIf { it !is JsonNull }?.let {
                api.sembrar("/api/v1/bible-info/$simbolo/${libro.number}", """{"data":$it}""")
            }
            true
        }.getOrDefault(false)

    fun descargar(context: Context, simbolo: String) {
        if (trabajo?.isActive == true) return
        val api = Api.get(context.applicationContext)
        trabajo = alcance.launch {
            _progreso.value = Progreso(simbolo, 0, 0)
            // Sustituye lo que hubiera de este idioma: se baja limpia y entera.
            File(File(context.cacheDir, "api2"), "biblia-$simbolo").deleteRecursively()

            val rLibros = api.getCached("/api/v1/bible/$simbolo/books", 30 * Api.DIA)
            if (!rLibros.ok) {
                _progreso.value = Progreso(simbolo, 0, 0, api.describe(rLibros))
                return@launch
            }
            val libros = runCatching {
                api.json.decodeFromString<Envelope<Map<String, Book>>>(rLibros.body).data.orEmpty()
                    .mapNotNull { (k, v) -> k.toIntOrNull()?.let { NumberedBook(it, v) } }
            }.getOrNull()
            if (libros.isNullOrEmpty()) {
                _progreso.value = Progreso(simbolo, 0, 0, T.respuestaInesperada(null))
                return@launch
            }

            val total = libros.size
            val hechos = AtomicInteger()
            val fallos = AtomicInteger()
            _progreso.value = Progreso(simbolo, 0, total)

            // Pocos paquetes a la vez: cada uno ya trae un libro entero.
            val turno = Semaphore(2)
            coroutineScope {
                libros.map { libro ->
                    launch {
                        turno.withPermit {
                            val bien = if (api.modoIntegrado) {
                                descargarLibroSuelto(api, simbolo, libro)
                            } else {
                                val body = pedirConCalma(api, "/api/v1/bible-pack/$simbolo/${libro.number}")
                                body != null && sembrarPaquete(api, simbolo, libro, body)
                            }
                            if (!bien) fallos.incrementAndGet()
                            _progreso.value = Progreso(simbolo, hechos.incrementAndGet(), total)
                        }
                    }
                }.joinAll()
            }

            if (fallos.get() > 0) {
                _progreso.value = Progreso(simbolo, hechos.get(), total, T.noSeDescargaron(fallos.get()))
            } else {
                runCatching { marcaCompleta(context, simbolo).writeText(System.currentTimeMillis().toString()) }
                _progreso.value = Progreso(simbolo, total, total, terminada = true)
            }
        }
    }
}
