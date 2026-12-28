package es.frank.jwtablet.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import es.frank.jwtablet.data.Almacen
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.DailyText
import es.frank.jwtablet.data.DailyTextYear
import es.frank.jwtablet.data.Envelope
import es.frank.jwtablet.data.Publicaciones
import es.frank.jwtablet.data.Source
import es.frank.jwtablet.data.SourceLink
import es.frank.jwtablet.navegacion.EnTextoDiario
import es.frank.jwtablet.plataforma.EntornoPlataforma
import es.frank.jwtablet.plataforma.PreferenciasArchivoWindows
import es.frank.jwtablet.ui.T
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

data class InicioUi(
    val fecha: LocalDate = LocalDate.now(),
    val hoy: LocalDate = LocalDate.now(),
    val texto: DailyText? = null,
    val cargando: Boolean = false,
    val error: String? = null,
    val libroGuardado: Boolean = false,
    val descargando: Boolean = false,
    val errorDescarga: String? = null,
) {
    val esHoy: Boolean get() = fecha == hoy
}

class InicioViewModel(private val entorno: EntornoPlataforma) : ViewModel() {

    private val api = Api.get(entorno)
    private val carpeta get() = Almacen.carpetaTextoDiario(entorno)

    private val _ui = MutableStateFlow(InicioUi())
    val ui: StateFlow<InicioUi> = _ui.asStateFlow()

    private var libro: DailyTextYear? = null

    private val vistos = object : LinkedHashMap<LocalDate, DailyText>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<LocalDate, DailyText>?) = size > 30
    }
    private val enlaces = object : LinkedHashMap<LocalDate, String>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<LocalDate, String>?) = size > 30
    }
    private var job: Job? = null

    init {
        mostrar(LocalDate.now())
    }

    fun alVolver() {
        val s = _ui.value
        val hoy = LocalDate.now()
        when {
            s.esHoy && hoy != s.hoy -> mostrar(hoy)
            s.texto == null && !s.cargando -> mostrar(s.fecha)
            hoy != s.hoy -> _ui.update { it.copy(hoy = hoy) }
        }
    }

    var scroll = 0

    fun irA(fecha: LocalDate, scroll: Int) {
        this.scroll = scroll
        if (fecha != _ui.value.fecha || _ui.value.texto == null) mostrar(fecha)
    }

    fun lugarActual(): EnTextoDiario {
        val fecha = _ui.value.fecha
        return EnTextoDiario(fecha, scroll, T.volverAlDiario(fecha, fecha == LocalDate.now()))
    }

    fun reintentar() = mostrar(_ui.value.fecha)
    fun anterior() = mostrar(_ui.value.fecha.minusDays(1))
    fun siguiente() = mostrar(_ui.value.fecha.plusDays(1))
    fun irAHoy() = mostrar(LocalDate.now())

    private fun mostrar(fecha: LocalDate) {
        job?.cancel()
        _ui.update {
            it.copy(
                fecha = fecha,
                hoy = LocalDate.now(),
                texto = it.texto.takeIf { _ -> it.fecha == fecha },
                cargando = true,
                error = null,
                errorDescarga = it.errorDescarga.takeIf { _ -> it.fecha.year == fecha.year },
            )
        }
        job = viewModelScope.launch {
            val guardado = leerLibro(fecha.year)
            _ui.update { it.copy(libroGuardado = guardado != null) }

            val local = guardado?.days?.firstOrNull { it.date == fecha.toString() } ?: vistos[fecha]
            if (local != null) {
                _ui.update { it.copy(texto = local, cargando = false) }
                return@launch
            }

            val r = api.getCached(rutaDia(fecha), 30 * Api.DIA)
            if (!r.ok) {
                _ui.update { it.copy(cargando = false, error = api.describe(r)) }
                return@launch
            }
            val texto = leerDia(r.body)
            if (texto == null) {
                _ui.update { it.copy(cargando = false, error = T.respuestaInesperada) }
            } else {
                vistos[fecha] = texto
                _ui.update { it.copy(texto = texto, cargando = false) }
                precargarVecinos(fecha)
            }
        }
    }

    private fun rutaDia(fecha: LocalDate) = "/api/v1/daily-text?langwritten=${api.codigo}&date=$fecha"

    private suspend fun leerDia(cuerpo: String): DailyText? = withContext(Dispatchers.Default) {
        runCatching { api.json.decodeFromString<Envelope<DailyText>>(cuerpo).data }.getOrNull()
            ?.takeIf { it.body.isNotBlank() }
    }

    private var precarga: Job? = null

    private fun precargarVecinos(fecha: LocalDate) {
        precarga?.cancel()
        precarga = viewModelScope.launch {
            for (dia in listOf(fecha.plusDays(1), fecha.minusDays(1))) {
                if (dia in vistos || libro?.year == dia.year) continue
                val r = api.getCached(rutaDia(dia), 30 * Api.DIA)
                if (r.ok) leerDia(r.body)?.let { vistos[dia] = it }
            }
        }
    }

    fun descargar() {
        if (_ui.value.descargando) return
        val anio = _ui.value.fecha.year
        _ui.update { it.copy(descargando = true, errorDescarga = null) }
        viewModelScope.launch {
            val r = api.getCached("/api/v1/daily-text/year?langwritten=${api.codigo}&year=$anio", 365 * Api.DIA)
            val error = if (!r.ok) {
                api.describe(r)
            } else {
                withContext(Dispatchers.IO) {
                    runCatching {
                        val datos = api.json.decodeFromString<Envelope<DailyTextYear>>(r.body).data
                        check(datos != null && datos.year == anio && datos.days.size >= 365) {
                            T.libroIncompleto
                        }
                        carpeta.mkdirs()
                        val temporal = File(carpeta, "$anio.json.tmp")
                        temporal.writeText(api.json.encodeToString(DailyTextYear.serializer(), datos))
                        PreferenciasArchivoWindows.moverAtomico(temporal, archivo(anio))
                        libro = datos
                    }.exceptionOrNull()?.let { T.noSeGuardoLibro(it.message) }
                }
            }
            _ui.update {
                val mismoAnio = it.fecha.year == anio
                it.copy(
                    descargando = false,
                    errorDescarga = error.takeIf { mismoAnio },
                    libroGuardado = it.libroGuardado || (error == null && mismoAnio),
                )
            }
        }
    }

    fun borrar() {
        val anio = _ui.value.fecha.year
        if (libro?.year == anio) libro = null
        _ui.update { it.copy(libroGuardado = false, errorDescarga = null) }
        viewModelScope.launch(Dispatchers.IO) { archivo(anio).delete() }
    }

    suspend fun enlaceFuente(fuente: Source): String? {
        val fecha = _ui.value.fecha
        enlaces[fecha]?.let { return it }
        val r = api.getCached("/api/v1/daily-text/source?langwritten=${api.codigo}&date=$fecha", 30 * Api.DIA)
        val exacto = r.takeIf { it.ok }?.let {
            runCatching { api.json.decodeFromString<Envelope<SourceLink>>(it.body).data?.url }.getOrNull()
        }?.takeIf { it.startsWith("https://") }
        if (exacto != null) enlaces[fecha] = exacto
        return exacto ?: Publicaciones.describir(fuente.reference).enlace
    }

    private fun archivo(anio: Int): File {
        val nuevo = File(carpeta, "$anio-${api.simbolo}.json")
        if (!nuevo.exists() && api.simbolo == "es") {
            val viejo = File(carpeta, "$anio.json")
            if (viejo.exists()) return viejo
        }
        return nuevo
    }

    private suspend fun leerLibro(anio: Int): DailyTextYear? {
        libro?.takeIf { it.year == anio }?.let { return it }
        val leido = withContext(Dispatchers.IO) {
            val archivo = archivo(anio)
            if (!archivo.exists()) return@withContext null
            runCatching { api.json.decodeFromString<DailyTextYear>(archivo.readText()) }
                .getOrNull()
                ?.takeIf { it.year == anio && it.days.isNotEmpty() }
        }
        if (leido != null) libro = leido
        return leido
    }
}
