package es.frank.jwtablet

import es.frank.jwtablet.bible.GRUPOS_GRIEGAS
import es.frank.jwtablet.bible.GRUPOS_HEBREAS
import org.junit.Assert.assertEquals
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
    fun `cada grupo de una leyenda lleva su color, en claro y en oscuro`() {
        for (leyenda in listOf(GRUPOS_HEBREAS, GRUPOS_GRIEGAS)) {
            assertEquals(leyenda.size, leyenda.map { it.claro }.distinct().size)
            assertEquals(leyenda.size, leyenda.map { it.oscuro }.distinct().size)
        }
    }
}
