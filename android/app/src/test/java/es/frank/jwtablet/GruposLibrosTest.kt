package es.frank.jwtablet

import es.frank.jwtablet.bible.GRUPOS_GRIEGAS
import es.frank.jwtablet.bible.GRUPOS_HEBREAS
import es.frank.jwtablet.bible.tinteDeLibro
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GruposLibrosTest {

    @Test
    fun `los grupos cubren los 66 libros sin huecos ni solapes`() {
        val grupos = GRUPOS_HEBREAS + GRUPOS_GRIEGAS
        val cubiertos = grupos.flatMap { it.desde..it.hasta }
        assertEquals((1..66).toList(), cubiertos.sorted())
        assertEquals(66, cubiertos.size)
    }

    @Test
    fun `grupos contiguos se pintan con tonos distintos`() {
        (GRUPOS_HEBREAS + GRUPOS_GRIEGAS).zipWithNext().forEach { (a, b) ->
            assertTrue("${a.desde}-${a.hasta} y ${b.desde}-${b.hasta}", a.tinte != b.tinte)
        }
        assertTrue(tinteDeLibro(1) != tinteDeLibro(6))
        assertTrue(tinteDeLibro(39) != tinteDeLibro(40))
    }
}
