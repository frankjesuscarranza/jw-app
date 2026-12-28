package es.frank.jwtablet.data

import es.frank.jwtablet.plataforma.EntornoPlataforma
import es.frank.jwtablet.plataforma.RutasPlataforma
import es.frank.jwtablet.ui.T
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
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

/** Descarga completa de la Biblia por idioma, desacoplada de android.content.Context. */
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

    fun marcaCompleta(rutas: RutasPlataforma, simbolo: String): File =
        File(File(File(rutas.carpetaCache, "api2"), "biblia-$simbolo"), ".completa")

    fun cancelar() {
        trabajo?.cancel()
        _progreso.value = null
    }

    fun despedir() {
        if (trabajo?.isActive != true) _progreso.value = null
    }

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
        val sembrados = HashMap<Int, Int>()
        var completos = 0
        var tropiezos = 0
        while (cola.isNotEmpty() && tropiezos < 4) {
            val tanda = buildList { repeat(minOf(12, cola.size)) { add(cola.removeFirst()) } }
            val resultado = runCatching {
                FuentesDirectas.sembrarTrozos(api, simbolo, tanda)
            }.getOrNull()
            var avance = false
            for (trozo in tanda) {
                val hasta = resultado?.get(trozo)
                if (hasta == null) {
                    cola.addLast(trozo)
                    continue
                }
                avance = true
                val libro = trozo.libro
                val antes = sembrados[libro.number] ?: 0
                val total = antes + (hasta - trozo.desde + 1)
                sembrados[libro.number] = total
                if (hasta < trozo.hastaPedido) {
                    cola.addFirst(FuentesDirectas.Trozo(libro, hasta + 1))
                }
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
            if ((sembrados[libro.number] ?: 0) < libro.book.chapters) continue
            pedirConCalma(api, "/api/v1/bible-info/$simbolo/${libro.number}")?.let {
                api.sembrar("/api/v1/bible-info/$simbolo/${libro.number}", it)
            }
        }
        return completos
    }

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

    fun descargar(entorno: EntornoPlataforma, simbolo: String) {
        if (trabajo?.isActive == true) return
        val api = Api.get(entorno)
        trabajo = alcance.launch {
            _progreso.value = Progreso(simbolo, 0, 0)
            File(File(entorno.rutas.carpetaCache, "api2"), "biblia-$simbolo").deleteRecursively()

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

            coroutineScope {
                if (api.modoIntegrado) {
                    val grupos = libros.withIndex().groupBy({ it.index % 3 }, { it.value }).values
                    grupos.map { grupo ->
                        launch {
                            val completos = descargarConCola(api, simbolo, grupo) {
                                _progreso.value = Progreso(simbolo, hechos.incrementAndGet(), total)
                            }
                            fallos.addAndGet(grupo.size - completos)
                        }
                    }.joinAll()
                } else {
                    val deGolpe = descargarDeGolpe(api, simbolo, libros) {
                        _progreso.value = Progreso(simbolo, hechos.incrementAndGet(), total)
                    }
                    if (!deGolpe) {
                        hechos.set(0)
                        _progreso.value = Progreso(simbolo, 0, total)
                        val turno = Semaphore(3)
                        libros.map { libro ->
                            launch {
                                turno.withPermit {
                                    val body = pedirConCalma(api, "/api/v1/bible-pack/$simbolo/${libro.number}")
                                    val bien = body != null && sembrarPaquete(api, simbolo, libro, body)
                                    if (!bien) fallos.incrementAndGet()
                                    _progreso.value = Progreso(simbolo, hechos.incrementAndGet(), total)
                                }
                            }
                        }.joinAll()
                    }
                }
            }

            if (fallos.get() > 0) {
                _progreso.value = Progreso(simbolo, hechos.get(), total, T.noSeDescargaron(fallos.get()))
            } else {
                runCatching { marcaCompleta(entorno.rutas, simbolo).writeText(System.currentTimeMillis().toString()) }
                _progreso.value = Progreso(simbolo, total, total, terminada = true)
            }
        }
    }
}
