package es.frank.jwtablet

import es.frank.jwtablet.data.Chapter
import es.frank.jwtablet.data.Commentary
import es.frank.jwtablet.data.CrossReference
import es.frank.jwtablet.data.CrossTarget
import es.frank.jwtablet.data.Footnote
import es.frank.jwtablet.data.Outline
import es.frank.jwtablet.data.Verse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IndiceDeNotasTest {
    private val versiculos = (1..4).map { Verse(vsID = "4000500$it", verseNumber = it) }

    @Test
    fun `cada anotación va a su versículo, su rango o su lista`() {
        val indice = Chapter(
            verses = versiculos,
            commentaries = listOf(Commentary("estudio", "40005002-40005003"), Commentary(" ", "40005001")),
            footnotes = listOf(Footnote("pie", "40005001, 40005003")),
            crossReferences = listOf(CrossReference("40005003", listOf(CrossTarget("1001001"), CrossTarget("1001002")))),
        ).indice

        assertEquals(listOf("40005001", "40005002", "40005003"), indice.anotados)
        assertEquals(setOf("40005002", "40005003"), indice.conNotaDeEstudio)
        assertEquals(listOf("pie"), indice.de("40005003").footnotes.map { it.content })
        assertEquals(listOf("1001001", "1001002"), indice.de("40005003").targets.map { it.vs })
        assertTrue(indice.de("40005004").vacias)
        assertTrue(indice.de("no es un número").vacias)
    }

    @Test
    fun `la introducción solo cuenta si tiene notas o esquema`() {
        assertNull(Chapter(verses = versiculos).indice.intro)
        assertEquals("40005000", Chapter(verses = versiculos, chapterOutlines = listOf(Outline("esquema"))).indice.intro)
        val conNota = Chapter(verses = versiculos, commentaries = listOf(Commentary("nota", "40005000"))).indice
        assertEquals("40005000", conNota.intro)
        assertEquals(emptyList<String>(), conNota.anotados)
    }

    @Test
    fun `un capítulo sin versículos no falla`() {
        assertNull(Chapter().indice.intro)
        assertEquals(emptyList<String>(), Chapter().indice.anotados)
    }
}
