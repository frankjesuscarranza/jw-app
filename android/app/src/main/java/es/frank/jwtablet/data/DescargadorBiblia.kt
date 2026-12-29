package es.frank.jwtablet.data

import android.content.Context
import es.frank.jwtablet.ui.T
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Baja la Biblia entera de un idioma: primero borra lo que hubiera de ese idioma (lo
 * descargado suelto queda sustituido por la copia completa) y luego baja libro a libro.
 * Con servidor propio pide cada libro EMPAQUETADO (ruta bible-pack: todos sus capítulos
 * y su ficha en una respuesta, 67 peticiones en total); en modo integrado la API de
 * datos de jw.org sirve hasta 12 rangos por petición y algo más de un mega por
 * respuesta, así que el texto baja a trozos de varios capítulos con una cola que
 * continúa donde cada respuesta se quedó (unas 50 peticiones, más la ficha de cada
 * libro). Vive fuera de las pantallas: la descarga sigue aunque se cambie de
 * pestaña. Solo una a la vez.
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
        val t = trabajo
        // La barra se limpia también cuando el trabajo muera de verdad: entre el cancel
        // y la muerte, un libro que estuviera terminando podía volver a publicarla.
        // Solo si no se ha empezado ya otra descarga: la barra nueva no se toca.
        t?.invokeOnCompletion { if (trabajo === t) _progreso.value = null }
        t?.cancel()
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
     * Modo integrado: baja el texto de un grupo de libros con una COLA de trozos de
     * hasta 12 capítulos. Cada vuelta pide hasta 12 trozos de una vez
     * ([FuentesDirectas.sembrarTrozos]); la API sirve lo que cabe en la respuesta y
     * la cola re-encola lo que quedó a medias, hasta terminar. Después baja la ficha
     * de cada libro. Devuelve cuántos libros quedaron completos y avisa del progreso.
     */
    private suspend fun descargarConCola(
        api: Api,
        simbolo: String,
        libros: List<NumberedBook>,
        alCompletarLibro: (NumberedBook) -> Unit,
    ): Int {
        val cola = ArrayDeque<FuentesDirectas.Trozo>()
        for (libro in libros) {
            var cap = 1
            while (cap <= libro.book.chapters) {
                cola.addLast(FuentesDirectas.Trozo(libro, cap))
                cap += 12
            }
        }
        val sembrados = HashMap<Int, Int>() // libro -> capítulos ya sembrados
        var completos = 0
        var tropiezos = 0
        while (cola.isNotEmpty() && tropiezos < 4) {
            // El camino feliz no suspende nunca (peticiones bloqueantes): sin esta
            // comprobación, Cancelar no detenía la descarga hasta terminarla entera.
            coroutineContext.ensureActive()
            val tanda = buildList { repeat(minOf(12, cola.size)) { add(cola.removeFirst()) } }
            val resultado = try {
                FuentesDirectas.sembrarTrozos(api, simbolo, tanda)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            var avance = false
            for (trozo in tanda) {
                val hasta = resultado?.get(trozo)
                if (hasta == null) {
                    cola.addLast(trozo) // no vino: a la cola otra vez
                    continue
                }
                avance = true
                val libro = trozo.libro
                val antes = sembrados[libro.number] ?: 0
                val total = antes + (hasta - trozo.desde + 1)
                sembrados[libro.number] = total
                // Lo que quedó a medias sigue primero, para no perder el hilo.
                if (hasta < trozo.hastaPedido) {
                    cola.addFirst(FuentesDirectas.Trozo(libro, hasta + 1))
                }
                // Solo cuenta al cruzar la meta: un reintento no debe sumar dos veces.
                if (antes < libro.book.chapters && total >= libro.book.chapters) {
                    completos++
                    alCompletarLibro(libro)
                }
            }
            if (avance) tropiezos = 0 else {
                tropiezos++
                delay(1500L * tropiezos)
            }
        }
        for (libro in libros) {
            coroutineContext.ensureActive()
            if ((sembrados[libro.number] ?: 0) < libro.book.chapters) continue
            pedirConCalma(api, "/api/v1/bible-info/$simbolo/${libro.number}")?.let {
                api.sembrar("/api/v1/bible-info/$simbolo/${libro.number}", it)
            }
        }
        return completos
    }

    /**
     * Servidor propio: toda la Biblia en UNA petición (ruta bible-all, NDJSON). Las
     * líneas llegan en flujo —una por capítulo, otra con la ficha de cada libro— y
     * se siembran al momento, así que nunca hay más de un capítulo en memoria.
     * Devuelve true si llegó completa; si no (servidor sin la ruta, corte), quien
     * llama cae al camino de paquetes por libro.
     */
    private suspend fun descargarDeGolpe(
        api: Api,
        simbolo: String,
        libros: List<NumberedBook>,
        alCompletarLibro: () -> Unit,
    ): Boolean {
        val esperados = libros.associate { it.number to it.book.chapters }
        val sembrados = HashMap<Int, Int>()
        var completos = 0
        val error = api.porLineas("/api/v1/bible-all/$simbolo") { linea ->
            val objeto = runCatching { api.json.parseToJsonElement(linea).jsonObject }
                .getOrNull() ?: return@porLineas
            val libro = objeto["book"]?.jsonPrimitive?.intOrNull ?: return@porLineas
            val capitulo = objeto["chapter"]?.jsonPrimitive?.intOrNull
            if (capitulo != null) {
                val datos = objeto["data"]?.takeIf { it !is JsonNull } ?: return@porLineas
                api.sembrar("/api/v1/bible/$simbolo/$libro/$capitulo", """{"data":$datos}""")
                val ya = (sembrados[libro] ?: 0) + 1
                sembrados[libro] = ya
                if (ya == esperados[libro]) {
                    completos++
                    alCompletarLibro()
                }
            } else {
                objeto["info"]?.takeIf { it !is JsonNull }?.let {
                    api.sembrar("/api/v1/bible-info/$simbolo/$libro", """{"data":$it}""")
                }
            }
        }
        return error == null && completos == libros.size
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
        // Solo el contexto de aplicación: la descarga dura minutos y sobrevive a la
        // pantalla; capturar el Activity que llama lo retendría todo ese tiempo.
        val app = context.applicationContext
        val api = Api.get(app)
        trabajo = alcance.launch {
            // Cancelada, ya no toca la barra: la petición que estuviera en el aire termina
            // unos segundos después y la hacía reaparecer.
            val esta = coroutineContext.job
            fun avisar(p: Progreso) { if (esta.isActive) _progreso.value = p }
            avisar(Progreso(simbolo, 0, 0))
            // Sustituye lo que hubiera de este idioma: se baja limpia y entera.
            File(File(app.cacheDir, "api2"), "biblia-$simbolo").deleteRecursively()

            val rLibros = api.getCached("/api/v1/bible/$simbolo/books", 30 * Api.DIA)
            if (!rLibros.ok) {
                avisar(Progreso(simbolo, 0, 0, api.describe(rLibros)))
                return@launch
            }
            val libros = runCatching {
                api.json.decodeFromString<Envelope<Map<String, Book>>>(rLibros.body).data.orEmpty()
                    .mapNotNull { (k, v) -> k.toIntOrNull()?.let { NumberedBook(it, v) } }
            }.getOrNull()
            if (libros.isNullOrEmpty()) {
                avisar(Progreso(simbolo, 0, 0, T.respuestaInesperada(null)))
                return@launch
            }

            val total = libros.size
            val hechos = AtomicInteger()
            val fallos = AtomicInteger()
            avisar(Progreso(simbolo, 0, total))

            coroutineScope {
                if (api.modoIntegrado) {
                    // Tres colas en paralelo, con los libros repartidos a turnos.
                    val grupos = libros.withIndex().groupBy({ it.index % 3 }, { it.value }).values
                    grupos.map { grupo ->
                        launch {
                            val completos = descargarConCola(api, simbolo, grupo) {
                                avisar(Progreso(simbolo, hechos.incrementAndGet(), total))
                            }
                            fallos.addAndGet(grupo.size - completos)
                        }
                    }.joinAll()
                } else {
                    // Primero «de golpe»: toda la Biblia en una petición. Si el
                    // servidor no tiene la ruta o el flujo se corta, se vuelve al
                    // camino clásico de un paquete por libro.
                    val deGolpe = descargarDeGolpe(api, simbolo, libros) {
                        avisar(Progreso(simbolo, hechos.incrementAndGet(), total))
                    }
                    if (!deGolpe) {
                        hechos.set(0)
                        avisar(Progreso(simbolo, 0, total))
                        val turno = Semaphore(3)
                        libros.map { libro ->
                            launch {
                                turno.withPermit {
                                    val body = pedirConCalma(api, "/api/v1/bible-pack/$simbolo/${libro.number}")
                                    val bien = body != null && sembrarPaquete(api, simbolo, libro, body)
                                    if (!bien) fallos.incrementAndGet()
                                    avisar(Progreso(simbolo, hechos.incrementAndGet(), total))
                                }
                            }
                        }.joinAll()
                    }
                }
            }

            if (fallos.get() > 0) {
                avisar(Progreso(simbolo, hechos.get(), total, T.noSeDescargaron(fallos.get())))
            } else {
                runCatching { marcaCompleta(app, simbolo).writeText(System.currentTimeMillis().toString()) }
                avisar(Progreso(simbolo, total, total, terminada = true))
            }
        }
    }
}
