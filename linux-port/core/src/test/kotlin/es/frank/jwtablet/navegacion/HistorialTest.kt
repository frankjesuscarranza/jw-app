package es.frank.jwtablet.navegacion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class HistorialTest {

    private fun biblia(libro: Int, capitulo: Int, versiculo: Int? = null) =
        EnBiblia(libro, capitulo, versiculo, 0, 0, "Volver a $libro $capitulo:${versiculo ?: 1}")

    @Before
    fun limpiar() = Historial.vaciar()

    @Test
    fun `saltar en circulo no alarga el camino de vuelta`() {
        val mateo = biblia(40, 5, 25)
        val lucas = biblia(42, 12, 58)
        repeat(7) {
            Historial.apilar(mateo)
            Historial.apilar(lucas)
        }
        // Por muchas vueltas que se den, cada sitio se recuerda una sola vez.
        assertEquals(2, Historial.pila.value.size)
        assertEquals(lucas, Historial.cima())
    }

    @Test
    fun `la cima no saca y sacar si`() {
        val lugar = biblia(1, 1)
        Historial.apilar(lugar)
        assertEquals(lugar, Historial.cima())
        assertEquals(1, Historial.pila.value.size)
        assertEquals(lugar, Historial.sacar())
        assertEquals(0, Historial.pila.value.size)
    }

    @Test
    fun `solo se recuerdan los diez ultimos sitios`() {
        (1..12).forEach { Historial.apilar(biblia(1, it)) }
        assertEquals((3..12).toList(), Historial.pila.value.map { (it as EnBiblia).capitulo })
    }

    @Test
    fun `sin nada apilado no hay adonde volver`() {
        assertNull(Historial.cima())
        assertNull(Historial.sacar())
    }
}
