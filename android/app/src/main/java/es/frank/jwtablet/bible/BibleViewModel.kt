package es.frank.jwtablet.bible

import es.frank.jwtablet.ui.T
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.Book
import es.frank.jwtablet.data.BookInfo
import es.frank.jwtablet.data.Chapter
import es.frank.jwtablet.data.Envelope
import es.frank.jwtablet.data.HttpResult
import es.frank.jwtablet.data.NumberedBook
import es.frank.jwtablet.data.VerseRef
import es.frank.jwtablet.navegacion.EnBiblia
import es.frank.jwtablet.navegacion.Historial
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BibleUi(
    val books: List<NumberedBook> = emptyList(),
    val booksError: String? = null,
    val book: Int = 1,
    val chapter: Int = 1,
    val data: Chapter? = null,
    val loading: Boolean = false,
    val error: String? = null,
    /** Versículo tocado (vsID). Si acaba en "000" es la introducción del capítulo. */
    val selected: String? = null,
    /** Versículo al que hay que desplazarse al cargar, y un contador que avisa de cada salto. */
    val scrollTo: String? = null,
    val scrollTick: Int = 0,
    /** Posición exacta (elemento y desplazamiento) a la que volver, en vez de [scrollTo]. */
    val restaurar: Pair<Int, Int>? = null,
    /** Se llegó a [selected] desde una cita o referencia, no tocando el versículo. */
    val arrived: Boolean = false,
    /** Versículos marcados para copiar, compartir o guardar (multiselección, en orden). */
    val marcados: List<String> = emptyList(),
    /** Versículos favoritos (vsID), persistentes. */
    val favoritos: Set<String> = emptySet(),
) {
    val currentBook: NumberedBook? get() = books.firstOrNull { it.number == book }
}

class BibleViewModel(app: Application) : AndroidViewModel(app) {

    private val api = Api.get(app)
    private val prefs = api.prefs

    private val _ui = MutableStateFlow(
        BibleUi(
            book = 1,
            chapter = 1,
            favoritos = prefs.getStringSet("favoritos", emptySet()).orEmpty().toSet(),
        )
    )
    val ui: StateFlow<BibleUi> = _ui.asStateFlow()

    /** Capítulos ya leídos, para no volver a pedirlos al servidor. */
    private val cache = object : LinkedHashMap<String, Chapter>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Chapter>?) = size > 40
    }
    private var job: Job? = null

    init {
        loadBooks()
    }

    fun loadBooks() {
        viewModelScope.launch {
            _ui.update { it.copy(booksError = null) }
            val r = api.getCached("/api/v1/bible/${Api.BIBLIA_SIMBOLO}/books", 30 * Api.DIA)
            if (!r.ok) {
                _ui.update { it.copy(booksError = describe(r)) }
                return@launch
            }
            val books = withContext(Dispatchers.Default) {
                runCatching {
                    api.json.decodeFromString<Envelope<Map<String, Book>>>(r.body).data.orEmpty()
                        .mapNotNull { (k, v) -> k.toIntOrNull()?.let { NumberedBook(it, v) } }
                        .sortedBy { it.number }
                }
            }
            books.fold(
                onSuccess = { list -> _ui.update { it.copy(books = list) } },
                onFailure = { e -> _ui.update { it.copy(booksError = T.respuestaInesperada(e.message)) } },
            )
        }
    }

    /**
     * Cambia el idioma de la Biblia sin reiniciar la app: se vacía lo cargado y se
     * vuelven a pedir los libros; la lista vieja queda en pantalla hasta que la nueva
     * entra con su fundido.
     */
    fun cambiarBiblia(simbolo: String?) {
        api.cambiarIdiomaBiblia(simbolo)
        job?.cancel()
        cache.clear()
        pidiendoInfo.clear()
        _info.value = emptyMap()
        _infoFallida.value = emptySet()
        _ui.update {
            it.copy(
                book = 1, chapter = 1, data = null, loading = false, error = null,
                selected = null, scrollTo = null, restaurar = null, arrived = false,
                marcados = emptyList(),
            )
        }
        requestBooks()
        loadBooks()
    }

    fun retry() {
        if (_ui.value.books.isEmpty()) loadBooks()
        load()
    }

    fun open(book: Int, chapter: Int, verse: Int? = null) {
        _verLector.value++
        // Se va directo al lector: que la pantalla no monte antes la lista de libros.
        _askBooks.value = false
        val target = verse?.takeIf { it > 0 }?.let { VerseRef(book, chapter, it).id }
        _ui.update {
            it.copy(
                book = book,
                chapter = chapter,
                selected = target,
                marcados = emptyList(),
                arrived = target != null,
                scrollTo = target,
                scrollTick = it.scrollTick + 1,
                restaurar = null,
            )
        }
        load()
    }

    private var apagarRealce: Job? = null

    /** Lleva la lectura a un versículo del capítulo abierto y lo realza un instante. */
    fun destacar(vs: String) {
        _ui.update {
            it.copy(
                selected = vs,
                marcados = emptyList(),
                arrived = true,
                scrollTo = vs,
                scrollTick = it.scrollTick + 1,
                restaurar = null,
            )
        }
        apagarRealce?.cancel()
        apagarRealce = viewModelScope.launch {
            delay(1200)
            _ui.update { s ->
                if (s.selected == vs && s.arrived) {
                    s.copy(selected = null, marcados = emptyList(), arrived = false)
                } else s
            }
        }
    }

    /** Abre la referencia de un vsID (referencia cruzada, enlace de una nota): se puede volver. */
    fun openVerse(vs: String) {
        val ref = VerseRef.parse(vs)
        if (ref == null) return
        saltar(ref.book, ref.chapter, ref.verse)
    }

    /** Abre una cita recordando dónde se estaba, para el aviso «Volver a…». */
    fun saltar(book: Int, chapter: Int, verse: Int?) {
        // Saltar justo adonde se iba a volver es volver: un ping-pong de referencias
        // (Mateo 5:25 ↔ Lucas 12:58) no acumula vueltas pendientes.
        val cima = Historial.cima()
        if (cima is EnBiblia && cima.libro == book && cima.capitulo == chapter) {
            Historial.sacar()
            volverA(cima)
            return
        }
        lugarActual()?.let(Historial::apilar)
        open(book, chapter, verse)
    }

    /** Vuelve a un sitio guardado: mismo capítulo, versículo marcado y posición de la lectura. */
    fun volverA(lugar: EnBiblia) {
        val marcado = lugar.versiculo?.let { VerseRef(lugar.libro, lugar.capitulo, it).id }
        _ui.update {
            it.copy(
                book = lugar.libro,
                chapter = lugar.capitulo,
                selected = marcado,
                marcados = emptyList(),
                arrived = marcado != null,
                scrollTo = null,
                scrollTick = it.scrollTick + 1,
                restaurar = lugar.indice to lugar.desplazamiento,
            )
        }
        load()
    }

    /** Dónde está ahora la lectura (lo apunta la pantalla al desplazarse). */
    private var posicion = Triple("", 0, 0)

    /** Posición de la lectura al volver a la pestaña de la Biblia. */
    val posicionActual: Pair<Int, Int>
        get() = posicion.takeIf { it.first == clave() }?.let { it.second to it.third } ?: (0 to 0)

    /** Último salto ya atendido por la pantalla: al volver a la pestaña no se repite. */
    var scrollAtendido = -1

    fun recordarPosicion(indice: Int, desplazamiento: Int) {
        posicion = Triple(clave(), indice, desplazamiento)
    }

    private fun clave() = _ui.value.let { "${it.book}/${it.chapter}" }

    /** El sitio actual de la lectura, para poder volver a él. */
    fun lugarActual(): EnBiblia? {
        val s = _ui.value
        val nombre = s.currentBook?.book?.standardName ?: return null
        val versiculo = s.selected?.takeUnless { it.endsWith("000") }?.let { VerseRef.parse(it)?.verse }
        val (indice, desplazamiento) = posicionActual
        val cita = "$nombre ${s.chapter}" + (versiculo?.let { ":$it" } ?: "")
        return EnBiblia(s.book, s.chapter, versiculo, indice, desplazamiento, T.volverA(cita))
    }

    fun next() {
        val s = _ui.value
        val total = s.currentBook?.book?.chapters ?: return
        when {
            s.chapter < total -> open(s.book, s.chapter + 1)
            s.book < 66 -> open(s.book + 1, 1)
        }
    }

    fun previous() {
        val s = _ui.value
        when {
            s.chapter > 1 -> open(s.book, s.chapter - 1)
            s.book > 1 -> {
                val last = s.books.firstOrNull { it.number == s.book - 1 }?.book?.chapters ?: 1
                open(s.book - 1, last.coerceAtLeast(1))
            }
        }
    }

    fun select(vs: String?) {
        _ui.update { s ->
            when {
                // Cerrar: fuera selección y notas.
                vs == null -> s.copy(selected = null, marcados = emptyList(), arrived = false)
                // La introducción solo abre sus notas: no entra en la multiselección.
                vs.endsWith("000") -> s.copy(selected = if (s.selected == vs) s.marcados.lastOrNull() else vs, arrived = false)
                // Tocar uno marcado lo desmarca; las notas pasan al último que quede.
                vs in s.marcados -> {
                    val resto = s.marcados - vs
                    s.copy(
                        marcados = resto,
                        selected = if (s.selected == vs) resto.lastOrNull() else s.selected,
                        arrived = false,
                    )
                }
                else -> s.copy(marcados = s.marcados + vs, selected = vs, arrived = false)
            }
        }
    }

    /** Enseña las notas del versículo al que se llegó desde una cita. */
    private val _info = MutableStateFlow<Map<Int, BookInfo>>(emptyMap())

    /** Información de los libros ya pedidos (grupo, escritor, fechas, datos interesantes). */
    val info: StateFlow<Map<Int, BookInfo>> = _info.asStateFlow()
    private val pidiendoInfo = mutableSetOf<Int>()
    private val _infoFallida = MutableStateFlow<Set<Int>>(emptySet())

    /** Libros cuya información no se pudo pedir: se enseñan sin ella, sin esqueleto. */
    val infoFallida: StateFlow<Set<Int>> = _infoFallida.asStateFlow()

    /** Pide la información de un libro si aún no se tiene. Si falla, la portada sale sin ella. */
    fun loadInfo(book: Int) {
        if (book in _info.value || !pidiendoInfo.add(book)) return
        _infoFallida.update { it - book }
        viewModelScope.launch {
            val ruta = "/api/v1/bible-info/${Api.BIBLIA_SIMBOLO}/$book"
            val data = withContext(Dispatchers.Default) {
                fun leer(r: HttpResult) = if (!r.ok) null else {
                    runCatching { api.json.decodeFromString<Envelope<BookInfo>>(r.body).data }.getOrNull()
                }
                val guardada = leer(api.getCached(ruta, 30 * Api.DIA))
                // Lo guardado por versiones que solo tenían la ficha en español: se pide de nuevo.
                if (guardada == null || guardada.writer != null) return@withContext guardada
                val nueva = api.get(ruta)
                leer(nueva)?.takeIf { it.writer != null }?.also { api.sembrar(ruta, nueva.body) } ?: guardada
            }
            if (data != null) _info.update { it + (book to data) } else _infoFallida.update { it + book }
            pidiendoInfo.remove(book)
        }
    }

    // Cada open() pide ver el lector: con esto la pantalla cierra el selector aunque
    // estuviera delante (una cita abierta desde Inicio debe aterrizar en el versículo).
    private val _verLector = MutableStateFlow(0)
    val verLector: StateFlow<Int> = _verLector.asStateFlow()

    // Arranca pidiendo la lista de libros: la app no recuerda el último capítulo visitado.
    private val _askBooks = MutableStateFlow(true)

    /** true cuando se ha pedido ver la lista de todos los libros (volver a pulsar «Biblia»). */
    val askBooks: StateFlow<Boolean> = _askBooks.asStateFlow()

    fun requestBooks() {
        _askBooks.value = true
    }

    fun booksShown() {
        _askBooks.value = false
    }

    /** Marca o desmarca como favoritos los versículos seleccionados (si todos lo son, los quita). */
    fun alternarFavoritos() {
        // Sin efectos dentro de update: su lambda puede re-ejecutarse si hay contención,
        // y escribiría las preferencias dos veces.
        var nuevos: Set<String>? = null
        _ui.update { s ->
            val objetivo = s.marcados.ifEmpty { listOfNotNull(s.selected?.takeUnless { it.endsWith("000") }) }
            if (objetivo.isEmpty()) return@update s
            val favoritos =
                if (s.favoritos.containsAll(objetivo)) s.favoritos - objetivo.toSet()
                else s.favoritos + objetivo
            nuevos = favoritos
            s.copy(favoritos = favoritos)
        }
        nuevos?.let { prefs.edit().putStringSet("favoritos", it).apply() }
    }

    private fun load() {
        val s = _ui.value
        val key = "${s.book}/${s.chapter}"
        job?.cancel()
        cache[key]?.let { cached ->
            _ui.update { it.copy(data = cached, loading = false, error = null) }
            precargarVecinos(s.book, s.chapter)
            return
        }
        _ui.update { it.copy(data = null, loading = true, error = null) }
        job = viewModelScope.launch {
            // Si la precarga está bajando justo este capítulo, se la espera y se aprovecha:
            // nada de bajar lo mismo dos veces a la vez.
            if (precargando == key) {
                precarga?.join()
                cache[key]?.let { listo ->
                    _ui.update { it.copy(data = listo, loading = false) }
                    precargarVecinos(s.book, s.chapter)
                    return@launch
                }
            }
            val r = api.getCached(rutaCapitulo(key), 90 * Api.DIA)
            if (!r.ok) {
                _ui.update { it.copy(loading = false, error = describe(r)) }
                return@launch
            }
            val parsed = withContext(Dispatchers.Default) {
                runCatching { api.json.decodeFromString<Envelope<Chapter>>(r.body).data?.also { it.indice } }
            }
            val chapter = parsed.getOrNull()
            if (chapter == null || chapter.verses.isEmpty()) {
                val motivo = parsed.exceptionOrNull()?.message ?: T.sinVersiculos
                _ui.update { it.copy(loading = false, error = T.respuestaInesperada(motivo)) }
            } else {
                cache[key] = chapter
                _ui.update { it.copy(data = chapter, loading = false) }
                precargarVecinos(s.book, s.chapter)
            }
        }
    }

    private fun rutaCapitulo(key: String) = "/api/v1/bible/${Api.BIBLIA_SIMBOLO}/$key"

    private var precarga: Job? = null

    /** Clave que la precarga está bajando ahora mismo, si hay alguna. */
    @Volatile private var precargando: String? = null

    /**
     * Deja preparados los capítulos vecinos (en memoria y en disco) para que las flechas
     * sean inmediatas en los dos sentidos. Un solo trabajo de poca prioridad, el siguiente
     * primero; si se cambia de capítulo, se cancela.
     */
    private fun precargarVecinos(book: Int, chapter: Int) {
        val libros = _ui.value.books
        val total = libros.firstOrNull { it.number == book }?.book?.chapters ?: return
        val vecinos = buildList {
            when {
                chapter < total -> add(book to chapter + 1)
                book < 66 -> add(book + 1 to 1)
            }
            when {
                chapter > 1 -> add(book to chapter - 1)
                book > 1 -> {
                    val cabo = libros.firstOrNull { it.number == book - 1 }?.book?.chapters
                    if (cabo != null) add(book - 1 to cabo)
                }
            }
        }.filter { (b, c) -> !cache.containsKey("$b/$c") }
        if (vecinos.isEmpty()) return
        precarga?.cancel()
        precarga = viewModelScope.launch {
            try {
                for ((b, c) in vecinos) {
                    val key = "$b/$c"
                    precargando = key
                    val r = api.getCached(rutaCapitulo(key), 90 * Api.DIA)
                    if (!r.ok) continue
                    val parsed = withContext(Dispatchers.Default) {
                        runCatching { api.json.decodeFromString<Envelope<Chapter>>(r.body).data?.also { it.indice } }.getOrNull()
                    }
                    if (parsed != null && parsed.verses.isNotEmpty()) cache[key] = parsed
                }
            } finally {
                precargando = null
            }
        }
    }

    private fun describe(r: HttpResult): String = api.describe(r)
}
