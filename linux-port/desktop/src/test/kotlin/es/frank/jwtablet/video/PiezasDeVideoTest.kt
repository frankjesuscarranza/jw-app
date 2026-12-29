package es.frank.jwtablet.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PiezasDeVideoTest {
    @get:Rule
    val carpeta = TemporaryFolder()

    private fun queFalta() = PiezasDeVideo.queFalta(listOf("", "/no/existe", carpeta.root.path))

    @Test
    fun `nombra el paquete que falta`() {
        assertEquals("«gst-plugins-good» + «gst-libav»", queFalta())
        carpeta.newFile("libgstopenh264.so")
        assertEquals("«gst-plugins-good»", queFalta())
        carpeta.newFile("libgstisomp4.so")
        assertNull(queFalta())
    }

    @Test
    fun `sin carpetas conocidas no se da por hecho que falte nada`() {
        assertNull(PiezasDeVideo.queFalta(listOf("/no/existe")))
    }
}
