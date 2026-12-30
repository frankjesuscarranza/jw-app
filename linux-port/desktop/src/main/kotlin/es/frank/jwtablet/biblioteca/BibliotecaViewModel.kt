package es.frank.jwtablet.biblioteca

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import es.frank.jwtablet.citas.LoCitado
import es.frank.jwtablet.data.TextosDeReunion
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.CitasEnTexto
import es.frank.jwtablet.data.Envelope
import es.frank.jwtablet.data.FiltroDeBiblioteca
import es.frank.jwtablet.data.Grupo
import es.frank.jwtablet.data.MeetingRef
import es.frank.jwtablet.data.Orden
import es.frank.jwtablet.data.WolCite
import es.frank.jwtablet.data.WolDocument
import es.frank.jwtablet.data.WolEntry
import es.frank.jwtablet.data.WolIndex
import es.frank.jwtablet.plataforma.EntornoPlataforma
import es.frank.jwtablet.reuniones.CitaAbierta
import es.frank.jwtablet.reuniones.cargarCita
import es.frank.jwtablet.ui.T
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Una pantalla abierta de la Biblioteca: una estantería, el índice de una publicación o un
 * capítulo. Guarda su contenido y su posición, así que volver a ella es inmediato.
 */
@Stable
class Pagina(
    ruta: String,
    val titulo: String,
    val esCapitulo: Boolean,
    /** Los capítulos del índice desde el que se abrió, para pasar al anterior y al siguiente. */
    val hermanos: List<WolEntry> = emptyList(),
    /** El párrafo al que hay que bajar al abrirla (enlaces `#h=`), o 0. */
    parrafo: Int = 0,
) {
    var ruta by mutableStateOf(ruta)
        internal set
    var indice by mutableStateOf<WolIndex?>(null)
        internal set
    var capitulo by mutableStateOf<WolDocument?>(null)
        internal set
    var fallo by mutableStateOf(false)
        internal set
    var parrafoPendiente by mutableStateOf(parrafo)
        internal set

    /** Lo que se ha escrito para filtrar este índice, y cómo se ha pedido ver. */
    val campoDeFiltro = TextFieldState()
    val filtro: String get() = campoDeFiltro.text.toString()
    /** El orden elegido, o null con el que trae la lista. */
    var orden by mutableStateOf<Orden?>(null)
        internal set
    var grupo by mutableStateOf<Grupo?>(null)
        internal set

    /** Lo que filtra y ordena este índice, ya preparado fuera del hilo principal. */
    var filtroDeBiblioteca by mutableStateOf<FiltroDeBiblioteca?>(null)
        internal set

    /** El último capítulo que se abrió desde este índice, para seguir por él. */
    var ultimoLeido by mutableStateOf<WolEntry?>(null)
        internal set

    /** La ruta con que se abrió: no cambia al pasar de una vista a otra. */
    internal val origen = ruta

    var lista by mutableStateOf(LazyListState())
        private set
    var rejilla by mutableStateOf(LazyGridState())
        private set

    /**
     * Al quitarse de la pantalla. La posición de una lista se queda agarrada a la última pantalla
     * que la enseñó, y con ella a la ventana entera, aunque ya no exista: girar la tablet dejaba
     * la anterior en memoria. Aquí se guarda solo por dónde iba.
     */
    fun soltar() {
        lista = LazyListState(lista.firstVisibleItemIndex, lista.firstVisibleItemScrollOffset)
        rejilla = LazyGridState(rejilla.firstVisibleItemIndex, rejilla.firstVisibleItemScrollOffset)
    }

    /** Los textos ya convertidos de HTML, por bloque: volver a pasar por uno no lo repite. */
    internal val textos = HashMap<String, AnnotatedString>()

    /** El desplazamiento lateral de las tablas, compartido por todas las filas de la misma. */
    private val laterales = HashMap<Int, ScrollState>()
    internal fun lateral(columnas: Int) = laterales.getOrPut(columnas) { ScrollState(0) }

    internal var trabajo: Job? = null

    /** Se ha abierto desde otra pestaña: atrás vuelve a ella y no a las estanterías. */
    internal var deVisita = false
}

/**
 * La Biblioteca: las estanterías de la Biblioteca en línea y, dentro, el índice y el texto
 * de cada publicación. Lo abierto se apila; vive aquí para sobrevivir a los saltos a la Biblia.
 */
class BibliotecaViewModel(private val entorno: EntornoPlataforma) : ViewModel() {

    private val api = Api.get(entorno)
    private val _pila = mutableStateListOf<Pagina>()
    val pila: List<Pagina> get() = _pila

    /** La estantería de PDF, que es un apartado aparte. */
    var enPdf by mutableStateOf(false)

    /** Cita de otra publicación abierta en el diálogo, o null. */
    var cita by mutableStateOf<CitaAbierta?>(null)
        private set

    /** El índice de libros de la Biblia, para reconocer las citas escritas. */
    var libros by mutableStateOf<Map<String, Pair<Int, Int>>>(emptyMap())
        private set

    /** Se llama al entrar en la pestaña: no se pide nada hasta que hace falta. */
    fun alEntrar() {
        if (_pila.isEmpty()) abrir(Pagina("", "", esCapitulo = false))
        if (libros.isEmpty()) {
            viewModelScope.launch { libros = runCatching { CitasEnTexto.indice(api) }.getOrDefault(emptyMap()) }
        }
    }

    /**
     * Abre un documento desde otra pestaña. Los [capitulos] son los que se citan juntos:
     * anterior y siguiente pasan de uno a otro.
     */
    fun visitar(capitulos: List<WolEntry>, elegido: Int) {
        enPdf = false
        cerrarVisita()
        alEntrar()
        val hermanos = capitulos.map { it.copy(path = it.path.substringBefore('#')) }
        val entrada = capitulos[elegido]
        // «#h=16:0-20:0» es el párrafo por el que empieza lo citado; el 1 es el principio.
        val parrafo = entrada.path.substringAfter("#h=", "").takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        abrir(
            Pagina(hermanos[elegido].path, entrada.title, true, hermanos, if (parrafo > 1) parrafo else 0)
                .apply { deVisita = true },
        )
    }

    /** Quita lo que se abrió con [visitar] y lo que se haya abierto desde ello. */
    fun cerrarVisita() {
        val desde = _pila.indexOfFirst { it.deVisita }
        if (desde > 0) while (_pila.size > desde) cerrarUltima()
    }

    fun irALaRaiz() {
        enPdf = false
        while (_pila.size > 1) cerrarUltima()
    }

    fun volver() {
        if (_pila.size > 1) cerrarUltima()
    }

    private fun cerrarUltima() {
        _pila.removeAt(_pila.size - 1).trabajo?.cancel()
    }

    /** Lo que se está leyendo, para el aviso «Volver a…». */
    fun nombreDeLoAbierto(): String =
        _pila.lastOrNull()?.let { it.capitulo?.title ?: it.titulo }?.ifEmpty { null } ?: T.biblioteca

    fun abrirEntrada(entrada: WolEntry) {
        val esCapitulo = entrada.path.startsWith("/wol/d/")
        val hermanos = if (!esCapitulo) emptyList() else {
            _pila.lastOrNull()?.indice?.entries.orEmpty().filter { it.path.startsWith("/wol/d/") }
        }
        if (esCapitulo) apuntarLectura(entrada)
        abrir(Pagina(entrada.path, entrada.subtitle.ifEmpty { entrada.title }, esCapitulo, hermanos))
    }

    private fun abrir(pagina: Pagina) {
        _pila += pagina
        cargar(pagina)
    }

    /** Cambia la vista de un índice («SECCIÓN 2», «POR TÍTULO») sin apilar otra pantalla. */
    fun cambiarVista(pagina: Pagina, ruta: String) {
        if (ruta == pagina.ruta) return
        pagina.ruta = ruta
        pagina.campoDeFiltro.clearText()
        pagina.orden = null
        pagina.grupo = null
        cargar(pagina)
    }

    /** Solo cambia cómo se enseña la lista: anterior y siguiente siguen el orden del libro. */
    fun ordenar(pagina: Pagina, orden: Orden) {
        pagina.orden = orden
        pagina.rejilla.requestScrollToItem(0)
    }

    /** Enseña solo una década o un tipo de artículo; null, todo. */
    fun verGrupo(pagina: Pagina, grupo: Grupo?) {
        pagina.grupo = grupo
        pagina.rejilla.requestScrollToItem(0)
    }

    /** Apunta en su índice el capítulo que se abre, para ofrecer «Seguir leyendo». */
    private fun apuntarLectura(entrada: WolEntry) {
        val indice = _pila.lastOrNull { !it.esCapitulo } ?: return
        if (indice.indice?.entries.orEmpty().none { it.path == entrada.path }) return
        indice.ultimoLeido = entrada
        entorno.preferencias.guardarTexto(claveDeLectura(indice), entrada.path)
    }

    private fun claveDeLectura(pagina: Pagina) = "leyendo_${pagina.origen}"

    /** El capítulo que está a [paso] del abierto en su índice (-1 el anterior, 1 el siguiente). */
    fun vecino(pagina: Pagina, paso: Int): WolEntry? {
        val ruta = pagina.capitulo?.path ?: pagina.ruta
        val i = pagina.hermanos.indexOfFirst { it.path == ruta }
        return if (i < 0) null else pagina.hermanos.getOrNull(i + paso)
    }

    fun irA(pagina: Pagina, entrada: WolEntry) {
        val nueva = Pagina(entrada.path, entrada.subtitle.ifEmpty { entrada.title }, true, pagina.hermanos)
        nueva.deVisita = pagina.deVisita
        apuntarLectura(entrada)
        pagina.trabajo?.cancel()
        _pila[_pila.size - 1] = nueva
        cargar(nueva)
    }

    fun reintentar(pagina: Pagina) = cargar(pagina)

    private fun cargar(pagina: Pagina) {
        pagina.fallo = false
        pagina.trabajo?.cancel()
        pagina.trabajo = viewModelScope.launch {
            if (pagina.esCapitulo) {
                val doc = pedir<WolDocument>("wol-document", pagina.ruta, 60 * Api.DIA)
                pagina.capitulo = doc
                pagina.fallo = doc == null
            } else {
                // Las estanterías crecen con cada número nuevo: una semana.
                val indice = pedir<WolIndex>("wol-library", pagina.ruta, 7 * Api.DIA)
                if (indice != null) {
                    val filtro = withContext(Dispatchers.Default) { FiltroDeBiblioteca(indice.entries).preparar() }
                    val leido = entorno.preferencias.leerTexto(claveDeLectura(pagina))
                    pagina.filtroDeBiblioteca = filtro
                    pagina.ultimoLeido = indice.entries.firstOrNull { it.path == leido && it.kind == "documento" }
                    pagina.indice = indice
                }
                pagina.fallo = indice == null
            }
        }
    }

    /** Pide una de las rutas de la Biblioteca en línea y la decodifica fuera del hilo principal. */
    private suspend inline fun <reified D> pedir(servicio: String, ruta: String, edad: Long): D? {
        val r = api.getCached(
            "/api/v1/$servicio?langwritten=${Api.CODIGO}&path=${URLEncoder.encode(ruta, "UTF-8")}&v=1",
            edad,
        )
        if (!r.ok) return null
        return withContext(Dispatchers.Default) {
            runCatching { api.json.decodeFromString<Envelope<D>>(r.body).data }.getOrNull()
        }
    }

    /**
     * Un enlace del texto: las citas bíblicas llevan a la Biblia, las de publicaciones se
     * abren en un diálogo y los capítulos, en la propia Biblioteca.
     */
    fun abrirEnlace(
        pagina: Pagina,
        url: String,
        texto: String,
        onVersiculo: (libro: Int, capitulo: Int, versiculo: Int) -> Unit,
    ) {
        val ruta = url.substringBefore('#')
        val parrafo = url.substringAfter("#h=", "").takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        when {
            url.startsWith("/wol/bc/") -> {
                // Lo normal es que el texto ya diga el pasaje («Hech. 2:38»): al instante y sin
                // red. Si está abreviado («40, 41», «versículo 21»), lo sabe la Biblioteca.
                val escrita = CitasEnTexto.detectar(texto.trim(), libros).firstOrNull()?.takeIf { it.inicio == 0 }
                if (escrita != null) {
                    onVersiculo(escrita.libro, escrita.capitulo, escrita.versiculo)
                    return
                }
                viewModelScope.launch {
                    val destino = pedir<WolCite>("wol-cite", ruta, 365 * Api.DIA) ?: return@launch
                    // Si mientras tanto se ha ido a otro sitio, ya no se le saca de él.
                    if (_pila.lastOrNull() === pagina) onVersiculo(destino.book, destino.chapter, destino.verse)
                }
            }
            url.startsWith("/wol/pc/") -> abrirCita(MeetingRef(texto.trim(), ruta))
            ruta == pagina.capitulo?.path -> pagina.parrafoPendiente = parrafo
            else -> abrir(Pagina(ruta, texto.trim(), esCapitulo = true, hermanos = pagina.hermanos, parrafo = parrafo))
        }
    }

    /** Lo que cita un enlace del texto, para enseñarlo en la burbuja sin irse de la página. */
    fun citadoEn(url: String, texto: String): LoCitado? {
        val ruta = url.substringBefore('#')
        val escrito = texto.trim()
        return when {
            url.startsWith("/wol/bc/") -> {
                val escrita = CitasEnTexto.detectar(escrito, libros).firstOrNull()?.takeIf { it.inicio == 0 }
                if (escrita == null) LoCitado.Enlace(ruta, escrito)
                else LoCitado.Pasaje(
                    TextosDeReunion.citado(escrito, escrita, TextosDeReunion.librosDeUnCapitulo(libros)),
                )
            }
            url.startsWith("/wol/pc/") -> LoCitado.Publicacion(MeetingRef(escrito, ruta))
            url.startsWith("/wol/d/") -> LoCitado.Documento(
                ruta, escrito, url.substringAfter("#h=", "").takeWhile { it.isDigit() }.toIntOrNull() ?: 0,
            )
            else -> null
        }
    }

    fun abrirCita(ref: MeetingRef) {
        cita = CitaAbierta(ref)
        viewModelScope.launch {
            val cargada = cargarCita(api, ref)
            if (cita?.ref == ref) cita = cargada
        }
    }

    fun cerrarCita() {
        cita = null
    }
}
