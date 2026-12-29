package es.frank.jwtablet.navegacion

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate

/** Un sitio de la app al que se puede volver, con el texto del aviso («Volver a Mateo 13:44»). */
sealed interface Lugar {
    val aviso: String
}

/** El texto diario de un día, con lo que se había bajado en la página. */
data class EnTextoDiario(val fecha: LocalDate, val scroll: Int, override val aviso: String) : Lugar

/** La pestaña Reuniones tal como quedó (el propio ViewModel conserva semana y pantalla). */
data class EnReuniones(override val aviso: String) : Lugar

/** La pestaña Biblioteca tal como quedó (el propio ViewModel conserva lo abierto y su posición). */
data class EnBiblioteca(override val aviso: String) : Lugar

/** Un capítulo de la Biblia, con el versículo marcado y la posición exacta de la lectura. */
data class EnBiblia(
    val libro: Int,
    val capitulo: Int,
    val versiculo: Int?,
    val indice: Int,
    val desplazamiento: Int,
    override val aviso: String,
) : Lugar

/**
 * Sitios de los que se ha saltado al abrir una cita o una referencia, el último arriba.
 * Mientras haya alguno se ve el aviso «Volver a…», y el botón atrás también vuelve.
 */
object Historial {
    private val _pila = MutableStateFlow<List<Lugar>>(emptyList())
    val pila: StateFlow<List<Lugar>> = _pila.asStateFlow()

    fun apilar(lugar: Lugar) {
        _pila.update { pila ->
            // Cada sitio una sola vez: saltar en círculo no alarga el camino de vuelta.
            (pila.filterNot { it.aviso == lugar.aviso } + lugar).takeLast(MAXIMO)
        }
    }

    /** El último sitio apilado, sin sacarlo. */
    fun cima(): Lugar? = _pila.value.lastOrNull()

    fun sacar(): Lugar? {
        val ultimo = _pila.value.lastOrNull() ?: return null
        _pila.update { it.dropLast(1) }
        return ultimo
    }

    fun vaciar() {
        _pila.value = emptyList()
    }

    private const val MAXIMO = 10
}
