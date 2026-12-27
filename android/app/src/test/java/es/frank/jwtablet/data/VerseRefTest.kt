package es.frank.jwtablet.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VerseRefTest {

    @Test
    fun `un vsID normal se descompone bien`() {
        val ref = VerseRef.parse("40005025")!!
        assertEquals(40, ref.book)
        assertEquals(5, ref.chapter)
        assertEquals(25, ref.verse)
    }

    @Test
    fun `un rango abre su primer versiculo`() {
        // Mateo 5:25 refiere a Lucas 12:58, 59: el servidor manda "42012058-42012059".
        val ref = VerseRef.parse("42012058-42012059")!!
        assertEquals(42, ref.book)
        assertEquals(12, ref.chapter)
        assertEquals(58, ref.verse)
    }

    @Test
    fun `lo que no es una referencia se rechaza`() {
        assertNull(VerseRef.parse("no-numero"))
        assertNull(VerseRef.parse("99005025")) // libro fuera de 1..66
    }
}
