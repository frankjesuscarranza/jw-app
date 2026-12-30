package es.frank.jwtablet.reuniones

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import es.frank.jwtablet.citas.LectorDeCitas
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.CitaEnTexto
import es.frank.jwtablet.data.CitasEnTexto
import es.frank.jwtablet.data.Envelope
import es.frank.jwtablet.data.MeetingRef
import es.frank.jwtablet.data.MeetingsWeek
import es.frank.jwtablet.data.SeccionCitada
import es.frank.jwtablet.data.TextoCitado
import es.frank.jwtablet.data.TextosDeReunion
import es.frank.jwtablet.data.VideoItem
import es.frank.jwtablet.data.WolExtract
import es.frank.jwtablet.plataforma.EntornoPlataforma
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

/** La barra derecha de Vida y Ministerio: lo que cita el programa, repartido por secciones. */
data class PanelUi(
    val abierto: Boolean = false,
    val secciones: List<SeccionCitada> = emptyList(),
    /** Secciones plegadas (por su índice); entran desplegadas. */
    val plegadas: Set<Int> = emptySet(),
    /** Referencias con su extracto desplegado (por su clave). */
    val desplegadas: Set<String> = emptySet(),
    /** Lo último que se tocó en el programa, que queda resaltado. */
    val elegida: String? = null,
    /** Sube con cada toque: la barra se desliza hasta [elegida] y la hace latir. */
    val pulso: Int = 0,
)

/** La clave de un texto o una referencia dentro de su sección. */
internal fun claveDe(seccion: Int, texto: TextoCitado) = "$seccion:t:${texto.libro}:${texto.tramos.hashCode()}"
internal fun claveDe(seccion: Int, ref: MeetingRef) = "$seccion:r:${ref.path}"

/** Baja el extracto de una cita y la devuelve ya cargada, o con su error. */
internal suspend fun cargarCita(api: Api, ref: MeetingRef): CitaAbierta {
    // Una cita partida trae varias rutas separadas por comas: se piden todas
    // y los párrafos se encadenan en orden.
    var titulo = ""
    val parrafos = ArrayList<String>()
    var fallo: String? = null
    for (ruta in ref.path.split(',')) {
        val r = api.getCached(
            "/api/v1/wol-extract?langwritten=${Api.CODIGO}&path=${java.net.URLEncoder.encode(ruta, "UTF-8")}&v=3",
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
    return CitaAbierta(
        ref = ref,
        extracto = if (fallo == null) WolExtract(titulo, parrafos) else null,
        cargando = false,
        error = fallo,
    )
}

internal fun lunesDe(fecha: LocalDate): LocalDate = fecha.with(DayOfWeek.MONDAY)

/**
 * La semana de reuniones: abre en la actual y permite pasar a la anterior o a la
 * siguiente. Cada semana se pide una vez (ruta propia /meetings, con caché en disco)
 * y las ya vistas quedan en memoria para que ir y volver sea inmediato.
 */
class ReunionesViewModel(val entorno: EntornoPlataforma) : ViewModel() {

    companion object {
        const val VIDA_Y_MINISTERIO = "vym"
        const val ATALAYA = "atalaya"
    }

    private val api = Api.get(entorno)
    private val _ui = MutableStateFlow(ReunionesUi())
    val ui: StateFlow<ReunionesUi> = _ui.asStateFlow()

    /** Semanas ya pedidas, con tope LRU. */
    private val vistas = object : LinkedHashMap<LocalDate, MeetingsWeek>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<LocalDate, MeetingsWeek>?) = size > 12
    }
    private var job: Job? = null

    /** El scroll de la pestaña, aquí para que sobreviva a los saltos a la Biblia. */
    val scroll = ScrollState(0)

    fun abrir(pantalla: String) {
        _ui.update { it.copy(pantalla = pantalla) }
        if (pantalla == VIDA_Y_MINISTERIO) precargarTextos()
    }
    fun volver() = _ui.update { it.copy(pantalla = null) }

    /** Atrás (o Escape en el PC): primero cierra la barra derecha y luego la pantalla. */
    fun atras() {
        if (_ui.value.pantalla == VIDA_Y_MINISTERIO && _panel.value.abierto) cerrarPanel() else volver()
    }

    // ── La barra derecha de Vida y Ministerio ──

    // En su propio flujo: abrirla o plegar una sección no recompone el programa.
    private val _panel = MutableStateFlow(PanelUi())
    val panel: StateFlow<PanelUi> = _panel.asStateFlow()

    /** Su desplazamiento, aquí para volver de la Biblia al mismo sitio. */
    var listaDelPanel by mutableStateOf(LazyListState())
        private set

    /** Al quitarse de la pantalla: ver [Pagina.soltar][es.frank.jwtablet.biblioteca.Pagina.soltar]. */
    fun soltarPanel() {
        listaDelPanel = LazyListState(listaDelPanel.firstVisibleItemIndex, listaDelPanel.firstVisibleItemScrollOffset)
    }

    /** El último [PanelUi.pulso] ya enseñado: al volver a la pestaña no se repite. */
    var pulsoVisto = 0

    /** Compartido con la burbuja: lo que trae una ya lo tiene la otra. */
    private val lector = LectorDeCitas.de(api)
    val versiculos = lector.versiculos

    fun alternarPanel() = _panel.update { it.copy(abierto = !it.abierto) }
    fun cerrarPanel() = _panel.update { it.copy(abierto = false) }

    fun plegarSeccion(indice: Int) = _panel.update {
        it.copy(plegadas = if (indice in it.plegadas) it.plegadas - indice else it.plegadas + indice)
    }

    fun desplegarReferencia(clave: String) = _panel.update {
        it.copy(desplegadas = if (clave in it.desplegadas) it.desplegadas - clave else it.desplegadas + clave)
    }

    /** Un texto bíblico tocado en el programa: se abre la barra por él. */
    fun verTexto(seccion: Int, cita: CitaEnTexto, etiqueta: String) =
        verEnPanel(seccion, claveDe(seccion, citado(cita, etiqueta)))

    /** Una publicación tocada en el programa: se abre la barra con su extracto desplegado. */
    fun verReferencia(seccion: Int, ref: MeetingRef) {
        val clave = claveDe(seccion, ref)
        _panel.update { it.copy(desplegadas = it.desplegadas + clave) }
        verEnPanel(seccion, clave)
    }

    private fun verEnPanel(seccion: Int, clave: String) = _panel.update {
        it.copy(abierto = true, plegadas = it.plegadas - seccion, elegida = clave, pulso = it.pulso + 1)
    }

    private var deUnCapitulo: Set<Int> = emptySet()

    /** La cita detectada en un texto, con los versículos que abarca. */
    fun citado(cita: CitaEnTexto, etiqueta: String): TextoCitado =
        TextosDeReunion.citado(etiqueta, cita, deUnCapitulo)

    private var repartiendo: Job? = null

    /** Reparte por secciones lo que cita la semana, en segundo plano y una vez por semana. */
    private fun repartirCitas() {
        val semana = _ui.value.semana ?: return
        val indice = _ui.value.indiceCitas.ifEmpty { return }
        repartiendo?.cancel()
        repartiendo = viewModelScope.launch {
            val secciones = withContext(Dispatchers.Default) { TextosDeReunion.secciones(semana, indice) }
            _panel.update { PanelUi(abierto = it.abierto, secciones = secciones, pulso = it.pulso) }
            pulsoVisto = _panel.value.pulso
            if (_ui.value.pantalla == VIDA_Y_MINISTERIO) precargarTextos()
        }
    }

    private var precarga: Job? = null

    /** Deja los textos en memoria, de uno en uno, para que la barra se abra ya escrita. */
    private fun precargarTextos() {
        precarga?.cancel()
        precarga = viewModelScope.launch {
            for (seccion in _panel.value.secciones) for (texto in seccion.textos) versiculos.traer(texto)
        }
    }

    internal fun extractoListo(ref: MeetingRef): CitaAbierta? = lector.extractoListo(ref)
    internal suspend fun extracto(ref: MeetingRef): CitaAbierta = lector.extracto(ref)

    // ── Los vídeos del programa ──

    private val videos = HashMap<String, VideoItem>()
    fun videoListo(clave: String): VideoItem? = videos[clave]

    /** Los datos de un vídeo, o null si no han llegado. Una semana: jw.org cambia a veces los archivos. */
    suspend fun video(clave: String): VideoItem? {
        val r = api.getCached("/api/v1/mediator/media-items/${Api.CODIGO}/$clave", 7 * Api.DIA)
        if (!r.ok) return null
        return withContext(Dispatchers.Default) {
            runCatching { api.json.decodeFromString<Envelope<VideoItem>>(r.body).data }.getOrNull()
        }?.takeIf { it.archivo() != null }?.also { videos[clave] = it }
    }

    fun cerrarCita() = _ui.update { it.copy(cita = null) }

    /** Abre el extracto de una cita del programa (lmd, th, rr…) en el diálogo. */
    fun abrirCita(ref: MeetingRef) {
        _ui.update { it.copy(cita = CitaAbierta(ref)) }
        viewModelScope.launch {
            val cargada = cargarCita(api, ref)
            _ui.update { ui -> if (ui.cita?.ref == ref) ui.copy(cita = cargada) else ui }
        }
    }

    fun estaSemana() = mostrar(lunesDe(LocalDate.now()))
    fun anterior() = mostrar(_ui.value.lunes.minusWeeks(1))
    fun siguiente() = mostrar(_ui.value.lunes.plusWeeks(1))
    fun reintentar() = mostrar(_ui.value.lunes)

    private fun mostrar(lunes: LocalDate) {
        vistas[lunes]?.let { guardada ->
            _ui.update { it.copy(lunes = lunes, semana = guardada, cargando = false, error = null) }
            repartirCitas()
            return
        }
        _ui.update { it.copy(lunes = lunes, semana = null, cargando = true, error = null) }
        job?.cancel()
        job = viewModelScope.launch {
            val campos = WeekFields.ISO
            val anio = lunes.get(campos.weekBasedYear())
            val numero = lunes.get(campos.weekOfWeekBasedYear())
            val r = api.getCached(
                "/api/v1/meetings?langwritten=${api.codigo}&year=$anio&week=$numero&v=12",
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
                repartirCitas()
            } else {
                _ui.update { it.copy(cargando = false, error = r.error ?: T.errorN(r.code, "meetings")) }
            }
        }
    }

    // Al final: usa lo declarado arriba.
    init {
        mostrar(_ui.value.lunes)
        // El índice de libros de la Biblia, para detectar las citas escritas
        // («Eze 9:4») en los textos del programa y hacerlas tocables.
        viewModelScope.launch {
            val indice = runCatching { CitasEnTexto.indice(api) }.getOrDefault(emptyMap())
            if (indice.isNotEmpty()) {
                deUnCapitulo = TextosDeReunion.librosDeUnCapitulo(indice)
                _ui.update { it.copy(indiceCitas = indice) }
                repartirCitas()
            }
        }
    }
}
