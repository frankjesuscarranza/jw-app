package es.frank.jwtablet

import es.frank.jwtablet.data.Almacen
import org.junit.Assert.assertEquals
import org.junit.Test

/** Tamaños en palabras («1,2 MB»): es lo que enseña Ajustes → Descargas. */
class AlmacenTest {

    @Test
    fun `kilobytes sin decimales`() =
        assertEquals("10 KB", Almacen.humano(10L * 1024))

    @Test
    fun `megabytes con un decimal y coma en espanol`() =
        assertEquals("1,0 MB", Almacen.humano(1024L * 1024))

    @Test
    fun `gigabytes con un decimal`() =
        assertEquals("2,5 GB", Almacen.humano(2_684_354_560L))

    @Test
    fun `cero bytes`() =
        assertEquals("0 KB", Almacen.humano(0L))
}
