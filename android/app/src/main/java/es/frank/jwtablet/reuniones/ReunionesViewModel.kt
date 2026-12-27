package es.frank.jwtablet.reuniones

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.Envelope
import es.frank.jwtablet.data.MeetingsWeek
import es.frank.jwtablet.ui.T
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
) {
    val esEstaSemana: Boolean get() = lunes == lunesDeHoy
}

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

    init {
        mostrar(_ui.value.lunes)
    }

    fun abrir(pantalla: String) = _ui.update { it.copy(pantalla = pantalla) }
    fun volver() = _ui.update { it.copy(pantalla = null) }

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
                "/api/v1/meetings?langwritten=${Api.CODIGO}&year=$anio&week=$numero&v=4",
                30 * Api.DIA,
            )
            val semana = if (r.ok) {
                runCatching { api.json.decodeFromString<Envelope<MeetingsWeek>>(r.body).data }.getOrNull()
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
