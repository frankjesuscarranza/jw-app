package es.frank.jwtablet.bible

import androidx.lifecycle.ViewModel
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
import es.frank.jwtablet.plataforma.EntornoPlataforma
import es.frank.jwtablet.ui.T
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
    val selected: String? = null,
    val scrollTo: String? = null,
    val scrollTick: Int = 0,
    val restaurar: Pair<Int, Int>? = null,
    val arrived: Boolean = false,
    val marcados: List<String> = emptyList(),
    val favoritos: Set<String> = emptySet(),
) {
    val currentBook: NumberedBook? get() = books.firstOrNull { it.number == book }
}

class BibleViewModel(entorno: EntornoPlataforma) : ViewModel() {

    private val api = Api.get(entorno)
    private val prefs = entorno.preferencias

    private val _ui = MutableStateFlow(
        BibleUi(
            book = 1,
            chapter = 1,
            favoritos = prefs.leerConjunto("favoritos"),
        )
    )
    val ui: StateFlow<BibleUi> = _ui.asStateFlow()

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
            val r = api.getCached("/api/v1/bible/${api.bibliaSimbolo}/books", 30 * Api.DIA)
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

    fun openVerse(vs: String) {
        val ref = VerseRef.parse(vs) ?: return
        saltar(ref.book, ref.chapter, ref.verse)
    }

    fun saltar(book: Int, chapter: Int, verse: Int?) {
        val cima = Historial.cima()
        if (cima is EnBiblia && cima.libro == book && cima.capitulo == chapter) {
            Historial.sacar()
            volverA(cima)
            return
        }
        lugarActual()?.let(Historial::apilar)
        open(book, chapter, verse)
    }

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

    private var posicion = Triple("", 0, 0)

    val posicionActual: Pair<Int, Int>
        get() = posicion.takeIf { it.first == clave() }?.let { it.second to it.third } ?: (0 to 0)

    var scrollAtendido = -1

    fun recordarPosicion(indice: Int, desplazamiento: Int) {
        posicion = Triple(clave(), indice, desplazamiento)
    }

    private fun clave() = _ui.value.let { "${it.book}/${it.chapter}" }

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
                vs == null -> s.copy(selected = null, marcados = emptyList(), arrived = false)
                vs.endsWith("000") -> s.copy(selected = if (s.selected == vs) s.marcados.lastOrNull() else vs, arrived = false)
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

    private val _info = MutableStateFlow<Map<Int, BookInfo>>(emptyMap())
    val info: StateFlow<Map<Int, BookInfo>> = _info.asStateFlow()
    private val pidiendoInfo = mutableSetOf<Int>()
    private val _infoFallida = MutableStateFlow<Set<Int>>(emptySet())
    val infoFallida: StateFlow<Set<Int>> = _infoFallida.asStateFlow()

    fun loadInfo(book: Int) {
        if (book in _info.value || !pidiendoInfo.add(book)) return
        _infoFallida.update { it - book }
        viewModelScope.launch {
            val ruta = "/api/v1/bible-info/${api.bibliaSimbolo}/$book"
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

    private val _verLector = MutableStateFlow(0)
    val verLector: StateFlow<Int> = _verLector.asStateFlow()

    private val _askBooks = MutableStateFlow(true)
    val askBooks: StateFlow<Boolean> = _askBooks.asStateFlow()

    fun requestBooks() {
        _askBooks.value = true
    }

    fun booksShown() {
        _askBooks.value = false
    }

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
        nuevos?.let { prefs.guardarConjunto("favoritos", it) }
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

    private fun rutaCapitulo(key: String) = "/api/v1/bible/${api.bibliaSimbolo}/$key"

    private var precarga: Job? = null
    @Volatile private var precargando: String? = null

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
