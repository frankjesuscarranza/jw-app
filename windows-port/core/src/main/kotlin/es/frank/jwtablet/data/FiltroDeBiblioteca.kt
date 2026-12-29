package es.frank.jwtablet.data

import java.text.CollationKey
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

/**
 * Filtra y ordena un índice de la Biblioteca. Prepara cada entrada una sola vez —sin tildes
 * para buscar, con su clave para ordenar— y solo si hace falta: escribir no repite trabajo.
 */
class FiltroDeBiblioteca(private val entradas: List<WolEntry>) {

    private val textos: List<String> by lazy {
        entradas.map { " " + simplificar("${it.title} ${it.subtitle} ${it.detail}") }
    }

    /** Las posiciones en orden alfabético, sin los rótulos de grupo. */
    private val porOrden: List<Int> by lazy {
        // El orden español vale para los tres idiomas de la app: la «ñ», detrás de la «n».
        val reglas = Collator.getInstance(Locale.forLanguageTag("es")).apply { strength = Collator.PRIMARY }
        val claves = HashMap<Int, CollationKey>()
        entradas.forEachIndexed { i, e -> if (e.kind != GRUPO) claves[i] = reglas.getCollationKey(paraOrdenar(e)) }
        claves.keys.sorted().sortedWith(compareBy { claves.getValue(it) })
    }

    /**
     * Las entradas que contienen todas las palabras de [busca], cada una como principio de
     * palabra («jehova» encuentra «Jehová»). Los rótulos de grupo solo se quedan si les queda
     * algo debajo; en orden alfabético sobran, porque la lista es una sola.
     */
    fun aplicar(busca: String, alfabetico: Boolean): List<WolEntry> {
        val palabras = simplificar(busca).split(' ').filter { it.isNotEmpty() }
        if (palabras.isEmpty() && !alfabetico) return entradas
        fun casa(i: Int) = palabras.all { " $it" in textos[i] }
        if (alfabetico) return porOrden.filter(::casa).map { entradas[it] }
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

    companion object {
        private const val GRUPO = "grupo"
        private val TILDES = Regex("\\p{Mn}+")
        private val SIGNOS = Regex("[^\\p{L}\\p{N}]+")
        private val NUMERO = Regex("\\d+")

        /** Minúsculas, sin tildes ni signos. */
        internal fun simplificar(texto: String): String {
            val sinTildes = TILDES.replace(Normalizer.normalize(texto, Normalizer.Form.NFD), "")
            return SIGNOS.replace(sinTildes.lowercase(Locale.ROOT), " ").trim()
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
