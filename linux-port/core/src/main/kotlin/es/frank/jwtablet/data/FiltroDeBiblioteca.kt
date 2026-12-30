package es.frank.jwtablet.data

import java.text.CollationKey
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

/** Los órdenes que puede ofrecer una lista de la Biblioteca. */
enum class Orden { PROPIO, ALFABETICO, RECIENTES, ANTIGUOS }

/** Un botón para ver solo una parte de la lista. */
sealed interface Grupo {
    /** «1990-1999», en las listas largas por años. */
    data class Decada(val desde: Int, val hasta: Int) : Grupo

    /** Las que comparten antetítulo: «ARTÍCULO DE ESTUDIO», «TESOROS DE LA BIBLIA». */
    data class Tema(val nombre: String) : Grupo

    /** Las semanas de la Guía de actividades, aparte de sus artículos. */
    data object Semanas : Grupo
}

/**
 * Filtra y ordena un índice de la Biblioteca, y decide qué órdenes y botones tienen sentido
 * en él: por fecha en las revistas, por título o por año en los libros, el del propio libro
 * en sus capítulos. Prepara cada entrada una sola vez: escribir no repite trabajo.
 */
class FiltroDeBiblioteca(private val entradas: List<WolEntry>) {

    private val contenido = entradas.filter { it.kind != GRUPO }

    private val textos: List<String> by lazy {
        entradas.map { " " + simplificar("${it.title} ${it.subtitle} ${it.detail}") }
    }

    /** Las posiciones en orden alfabético, sin los rótulos de grupo. */
    private val porTitulo: List<Int> by lazy {
        // El orden español vale para los tres idiomas de la app: la «ñ», detrás de la «n».
        val reglas = Collator.getInstance(Locale.forLanguageTag("es")).apply { strength = Collator.PRIMARY }
        val claves = HashMap<Int, CollationKey>()
        entradas.forEachIndexed { i, e -> if (e.kind != GRUPO) claves[i] = reglas.getCollationKey(paraOrdenar(e)) }
        claves.keys.sorted().sortedWith(compareBy { claves.getValue(it) })
    }

    private val fechas: List<Int?> by lazy { entradas.map { if (it.kind == GRUPO) null else FechaDeEntrada.de(it) } }

    /** Es una lista de publicaciones o números y casi todos llevan fecha. */
    private val fechada: Boolean by lazy {
        contenido.count { it.kind == "indice" } * 10 >= contenido.size * 9 &&
            fechas.count { it != null } * 10 >= contenido.size * 8
    }

    /** Todas se llaman igual salvo el número o la fecha: por título no hay nada que ordenar. */
    private val enSerie: Boolean by lazy {
        val comienzos = contenido.map { e ->
            simplificar(e.title).split(' ').filter { p -> p.none { it.isDigit() } }.take(2)
        }
        comienzos.distinct().size * 2 <= contenido.size || contenido.all { FechaDeEntrada.anio(it) == null }
    }

    /** El orden en que llega la lista, si es uno de los conocidos. */
    val ordenPropio: Orden by lazy {
        val f = fechas.filterNotNull()
        val pares = f.zipWithNext()
        when {
            fechada && pares.count { (a, b) -> a >= b } * 10 >= pares.size * 9 -> Orden.RECIENTES
            fechada && pares.count { (a, b) -> a <= b } * 10 >= pares.size * 9 -> Orden.ANTIGUOS
            yaAlfabetica -> Orden.ALFABETICO
            else -> Orden.PROPIO
        }
    }

    private val yaAlfabetica: Boolean by lazy {
        val pares = porTitulo.zipWithNext()
        // La lista está en orden alfabético si las posiciones ordenadas crecen casi siempre.
        pares.count { (a, b) -> a < b } * 100 >= pares.size * 85
    }

    /** Los órdenes entre los que se puede elegir; vacío si no hay ninguno que aporte. */
    val ordenes: List<Orden> by lazy {
        when {
            contenido.all { it.kind == "numero" } -> emptyList()
            fechada -> buildList {
                if (ordenPropio == Orden.PROPIO) add(Orden.PROPIO)
                if (!enSerie) add(Orden.ALFABETICO)
                add(Orden.RECIENTES)
                add(Orden.ANTIGUOS)
            }
            // Los artículos de un número siguen el orden de la revista, y un diccionario ya va por letras.
            yaAlfabetica || contenido.any { it.icon in REVISTAS } -> emptyList()
            // Los doce meses de «Examinemos las Escrituras»: por letra, abril iría el primero.
            fechas.count { it != null } * 10 >= contenido.size * 6 -> emptyList()
            else -> listOf(Orden.PROPIO, Orden.ALFABETICO)
        }
    }

    /** Los botones para ver solo una parte; vacío si no hay partes claras. */
    val grupos: List<Grupo> by lazy {
        if (fechada) decadas() else temas()
    }

    private fun decadas(): List<Grupo> {
        if (contenido.size < MINIMO_PARA_DECADAS) return emptyList()
        val anios = contenido.mapNotNull { FechaDeEntrada.anio(it) }
        val tope = anios.maxOrNull() ?: return emptyList()
        val decadas = anios.map { it / 10 * 10 }.distinct().sortedDescending()
        if (decadas.size < 3) return emptyList()
        return decadas.map { Grupo.Decada(it, minOf(it + 9, tope)) }
    }

    private fun temas(): List<Grupo> {
        if (contenido.any { it.kind == "indice" }) return emptyList()
        val repetidos = contenido.mapNotNull(::temaDe).groupingBy { it }.eachCount()
            .filter { it.value >= 2 }.entries.sortedByDescending { it.value }.take(MAXIMO_DE_TEMAS)
        val semanas = contenido.count { it.subtitle.isEmpty() && FechaDeEntrada.esSemana(it.title) }
        val grupos = buildList {
            if (semanas >= 2) add(Grupo.Semanas)
            repetidos.forEach { add(Grupo.Tema(it.key)) }
        }
        // Si un solo tipo es casi toda la lista (los capítulos de un libro), separarlo no aporta.
        val mayor = maxOf(semanas, repetidos.firstOrNull()?.value ?: 0)
        return if (mayor * 4 >= contenido.size * 3) emptyList() else grupos
    }

    private fun esDe(e: WolEntry, grupo: Grupo): Boolean = when (grupo) {
        is Grupo.Decada -> FechaDeEntrada.anio(e)?.let { it / 10 * 10 == grupo.desde } == true
        is Grupo.Tema -> temaDe(e) == grupo.nombre
        Grupo.Semanas -> e.subtitle.isEmpty() && FechaDeEntrada.esSemana(e.title)
    }

    /** Hace ya las cuentas de los órdenes y los botones, para no hacerlas al pintar. */
    fun preparar() = apply {
        ordenes
        grupos
        ordenPropio
    }

    /**
     * Las entradas que contienen todas las palabras de [busca], cada una como principio de
     * palabra («jehova» encuentra «Jehová»), y que son de [grupo]. Los rótulos solo se quedan
     * si les queda algo debajo; en otro orden sobran, porque la lista es una sola.
     */
    fun aplicar(busca: String, orden: Orden? = null, grupo: Grupo? = null): List<WolEntry> {
        val palabras = simplificar(busca).split(' ').filter { it.isNotEmpty() }
        val comoViene = orden == null || orden == ordenPropio
        if (palabras.isEmpty() && comoViene && grupo == null) return entradas
        fun casa(i: Int) = palabras.all { " $it" in textos[i] } && (grupo == null || esDe(entradas[i], grupo))
        if (!comoViene) {
            val posiciones = when (orden) {
                Orden.RECIENTES -> porFecha(descendente = true)
                Orden.ANTIGUOS -> porFecha(descendente = false)
                Orden.ALFABETICO -> porTitulo
                else -> entradas.indices.filter { entradas[it].kind != GRUPO }
            }
            return posiciones.filter(::casa).map { entradas[it] }
        }
        val salida = ArrayList<WolEntry>()
        var rotulo: WolEntry? = null
        entradas.forEachIndexed { i, e ->
            if (e.kind == GRUPO) {
                rotulo = e
            } else if (casa(i)) {
                rotulo?.let { salida += it }
                rotulo = null
                salida += e
            }
        }
        return salida
    }

    /** Por fecha; las que no la llevan («Anuarios», que es una carpeta) van delante. */
    private fun porFecha(descendente: Boolean): List<Int> {
        val (con, sin) = entradas.indices.filter { entradas[it].kind != GRUPO }.partition { fechas[it] != null }
        return sin + if (descendente) con.sortedByDescending { fechas[it] } else con.sortedBy { fechas[it] }
    }

    companion object {
        /**
         * Las letras por las que empieza una lista en orden alfabético y dónde empieza cada una,
         * para saltar a ella; vacío si la lista es corta o no hay letras bastantes.
         */
        fun letras(entradas: List<WolEntry>): List<Pair<String, Int>> {
            if (entradas.size < MINIMO_PARA_LETRAS || entradas.all { it.kind == "numero" }) return emptyList()
            // De cada letra, su tramo más largo: la introducción, delante de todo, no es la «I».
            val tramos = LinkedHashMap<String, IntRange>()
            var desde = 0
            while (desde < entradas.size) {
                val letra = letraDe(entradas[desde])
                var hasta = desde
                while (hasta + 1 < entradas.size && letraDe(entradas[hasta + 1]) == letra) hasta++
                val previo = tramos[letra]
                if (letra != null && (previo == null || hasta - desde > previo.last - previo.first)) tramos[letra] = desde..hasta
                desde = hasta + 1
            }
            if (tramos.size < MINIMO_DE_LETRAS) return emptyList()
            return tramos.map { it.key to it.value.first }.sortedBy { it.second }
        }

        /** «“Amor de Dios”» va en la A y «Ñandú» en la Ñ; null si no empieza por una letra. */
        fun letraDe(e: WolEntry): String? {
            if (e.kind == GRUPO) return null
            val primera = SIGNOS.replace(e.subtitle.ifEmpty { e.title }, " ").trim().firstOrNull()?.uppercaseChar() ?: return null
            if (!primera.isLetter()) return null
            return if (primera == 'Ñ') "Ñ" else TILDES.replace(Normalizer.normalize("$primera", Normalizer.Form.NFD), "")
        }

        private const val MINIMO_PARA_LETRAS = 16
        private const val MINIMO_DE_LETRAS = 5
        private const val GRUPO = "grupo"
        private const val MINIMO_PARA_DECADAS = 20
        private const val MAXIMO_DE_TEMAS = 6
        private val REVISTAS = setOf("w", "g", "km", "mwb")
        private val TILDES = Regex("\\p{Mn}+")
        private val SIGNOS = Regex("[^\\p{L}\\p{N}]+")
        private val NUMERO = Regex("\\d+")
        private val CEROS = Regex("(?<![\\p{L}\\p{N}])0+(?=\\d)")
        private val NUMERO_FINAL = Regex("\\s*\\d+$")

        /** Minúsculas, sin tildes ni signos ni ceros delante: «LECCIÓN 01» se encuentra con «1». */
        internal fun simplificar(texto: String): String {
            val sinTildes = TILDES.replace(Normalizer.normalize(texto, Normalizer.Form.NFD), "")
            return CEROS.replace(SIGNOS.replace(sinTildes.lowercase(Locale.ROOT), " ").trim(), "")
        }

        /** «ARTÍCULO DE ESTUDIO 12» → «ARTÍCULO DE ESTUDIO»; null si no lleva antetítulo o es una fecha. */
        internal fun temaDe(e: WolEntry): String? {
            if (e.subtitle.isEmpty()) return null
            return NUMERO_FINAL.replace(e.title.substringBefore(" | ").trim(), "")
                .takeIf { t -> t.isNotEmpty() && t.none { it.isDigit() } }
        }

        /**
         * Lo que se lee en grande en la lista, sin comillas ni «¿» delante y con los números
         * igualados, para que «Capítulo 2» vaya antes que «Capítulo 10».
         */
        private fun paraOrdenar(e: WolEntry): String {
            val titulo = SIGNOS.replace(e.subtitle.ifEmpty { e.title }, " ").trim()
            return NUMERO.replace(titulo) { it.value.padStart(6, '0') }
        }
    }
}
