package es.frank.jwtablet.reuniones

import android.app.Application
import androidx.compose.foundation.ScrollState
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.CitasEnTexto
import es.frank.jwtablet.data.Envelope
import es.frank.jwtablet.data.MeetingRef
import es.frank.jwtablet.data.MeetingsWeek
import es.frank.jwtablet.data.WolExtract
import es.frank.jwtablet.ui.T
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.WeekFields

data class ReunionesUi(
    /** Lunes de la semana que se está viendo. */
    val lunes: LocalDate = lunesDe(LocalDate.now()),
    val lunesDeHoy: LocalDate = lunesDe(LocalDate.now()),
    val semana: MeetingsWeek? = null,
    val cargando: Boolean = false,
    val error: String? = null,
    /** Apartado abierto a pantalla completa, o null en la portada. */
    val pantalla: String? = null,
    /** Cita de publicación abierta en el diálogo, o null. */
    val cita: CitaAbierta? = null,
    /** Índice de libros de la Biblia, para detectar citas escritas en los textos. */
    val indiceCitas: Map<String, Pair<Int, Int>> = emptyMap(),
) {
    val esEstaSemana: Boolean get() = lunes == lunesDeHoy
}

/** El extracto de una cita (lmd, th, rr…) mientras se carga y ya cargado. */
data class CitaAbierta(
    val ref: MeetingRef,
    val extracto: WolExtract? = null,
    val cargando: Boolean = true,
    val error: String? = null,
)

internal fun lunesDe(fecha: LocalDate): LocalDate = fecha.with(DayOfWeek.MONDAY)

/**
 * La semana de reuniones: abre en la actual y permite pasar a la anterior o a la
 * siguiente. Cada semana se pide una vez (ruta propia /meetings, con caché en disco)
 * y las ya vistas quedan en memoria para que ir y volver sea inmediato.
 */
class ReunionesViewModel(app: Application) : AndroidViewModel(app) {

    companion object {
        const val VIDA_Y_MINISTERIO = "vym"
        const val ATALAYA = "atalaya"
    }

    private val api = Api.get(app)
    private val _ui = MutableStateFlow(ReunionesUi())
    val ui: StateFlow<ReunionesUi> = _ui.asStateFlow()

    /** Semanas ya pedidas, con tope LRU. */
    private val vistas = object : LinkedHashMap<LocalDate, MeetingsWeek>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<LocalDate, MeetingsWeek>?) = size > 12
    }
    private var job: Job? = null

    /** El scroll de la pestaña, aquí para que sobreviva a los saltos a la Biblia. */
    val scroll = ScrollState(0)

    init {
        mostrar(_ui.value.lunes)
        // El índice de libros de la Biblia, para detectar las citas escritas
        // («Eze 9:4») en los textos del programa y hacerlas tocables.
        viewModelScope.launch {
            val indice = runCatching { CitasEnTexto.indice(api) }.getOrDefault(emptyMap())
            if (indice.isNotEmpty()) _ui.update { it.copy(indiceCitas = indice) }
        }
    }

    fun abrir(pantalla: String) = _ui.update { it.copy(pantalla = pantalla) }
    fun volver() = _ui.update { it.copy(pantalla = null) }

    fun cerrarCita() = _ui.update { it.copy(cita = null) }

    /** Abre el extracto de una cita del programa (lmd, th, rr…) en el diálogo. */
    fun abrirCita(ref: MeetingRef) {
        _ui.update { it.copy(cita = CitaAbierta(ref)) }
        viewModelScope.launch {
            // Una cita partida trae varias rutas separadas por comas: se piden todas
            // y los párrafos se encadenan en orden.
            var titulo = ""
            val parrafos = ArrayList<String>()
            var fallo: String? = null
            for (ruta in ref.path.split(',')) {
                val r = api.getCached(
                    "/api/v1/wol-extract?langwritten=${Api.CODIGO}&path=${java.net.URLEncoder.encode(ruta, "UTF-8")}&v=2",
                    30 * Api.DIA,
                )
                // El parseo, fuera del hilo principal: el diálogo está animándose mientras carga.
                val extracto = if (r.ok) {
                    withContext(Dispatchers.Default) {
                        runCatching { api.json.decodeFromString<Envelope<WolExtract>>(r.body).data }.getOrNull()
                    }
                } else {
                    null
                }
                if (extracto == null) {
                    // Nada de mensajes técnicos en pantalla: una frase clara y traducida.
                    fallo = T.citaNoCargada
                    break
                }
                if (titulo.isEmpty()) titulo = extracto.title
                extracto.paragraphs.forEach { if (it !in parrafos) parrafos.add(it) }
            }
            _ui.update { ui ->
                val abierta = ui.cita?.takeIf { it.ref == ref } ?: return@update ui
                ui.copy(
                    cita = abierta.copy(
                        extracto = if (fallo == null) WolExtract(titulo, parrafos) else null,
                        cargando = false,
                        error = fallo,
                    ),
                )
            }
        }
    }

    fun estaSemana() = mostrar(lunesDe(LocalDate.now()))
    fun anterior() = mostrar(_ui.value.lunes.minusWeeks(1))
    fun siguiente() = mostrar(_ui.value.lunes.plusWeeks(1))
    fun reintentar() = mostrar(_ui.value.lunes)

    private fun mostrar(lunes: LocalDate) {
        vistas[lunes]?.let { guardada ->
            _ui.update { it.copy(lunes = lunes, semana = guardada, cargando = false, error = null) }
            return
        }
        _ui.update { it.copy(lunes = lunes, semana = null, cargando = true, error = null) }
        job?.cancel()
        job = viewModelScope.launch {
            val campos = WeekFields.ISO
            val anio = lunes.get(campos.weekBasedYear())
            val numero = lunes.get(campos.weekOfWeekBasedYear())
            val r = api.getCached(
                "/api/v1/meetings?langwritten=${Api.CODIGO}&year=$anio&week=$numero&v=10",
                30 * Api.DIA,
            )
            // El JSON de la semana trae el artículo entero de La Atalaya: decodificarlo
            // en el hilo principal costaba fotogramas justo al cambiar de semana.
            val semana = if (r.ok) {
                withContext(Dispatchers.Default) {
                    runCatching { api.json.decodeFromString<Envelope<MeetingsWeek>>(r.body).data }.getOrNull()
                }
            } else {
                null
            }
            if (_ui.value.lunes != lunes) return@launch
            if (semana != null) {
                vistas[lunes] = semana
                _ui.update {
                    it.copy(semana = semana, cargando = false, error = null, lunesDeHoy = lunesDe(LocalDate.now()))
                }
            } else {
                _ui.update { it.copy(cargando = false, error = r.error ?: T.errorN(r.code, "meetings")) }
            }
        }
    }
}
