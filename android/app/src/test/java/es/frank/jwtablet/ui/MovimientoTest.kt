package es.frank.jwtablet.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MovimientoTest {
    @Test
    fun `la cercania es maxima bajo el dedo y cae en campana`() {
        assertEquals(1f, cercania(0f, 80f), 0.001f)
        assertEquals(0.41f, cercania(80f, 80f), 0.01f)
        assertTrue(cercania(160f, 80f) < 0.05f)
    }

    @Test
    fun `da igual a que lado este el dedo`() {
        assertEquals(cercania(50f, 80f), cercania(-50f, 80f), 0f)
    }

    @Test
    fun `una pestana aun sin colocar no crece`() {
        assertEquals(0f, cercania(0f, 0f), 0f)
    }
}
