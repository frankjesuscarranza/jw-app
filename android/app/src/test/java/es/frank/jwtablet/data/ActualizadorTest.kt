package es.frank.jwtablet.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** De esto depende que salga el aviso de versión nueva. */
class ActualizadorTest {

    @Test
    fun `las versiones se comparan numero a numero`() {
        assertTrue(Actualizador.esMasNueva("0.6.21", "0.6.20"))
        assertTrue(Actualizador.esMasNueva("0.6.10", "0.6.9"))
        assertTrue(Actualizador.esMasNueva("0.7.0", "0.6.99"))
        assertTrue(Actualizador.esMasNueva("1.0", "0.9.9"))
        assertFalse(Actualizador.esMasNueva("0.6.20", "0.6.20"))
        assertFalse(Actualizador.esMasNueva("0.6.9", "0.6.20"))
        assertFalse(Actualizador.esMasNueva("0.6", "0.6.0"))
    }
}
