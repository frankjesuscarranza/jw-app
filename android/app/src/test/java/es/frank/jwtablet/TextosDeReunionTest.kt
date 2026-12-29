package es.frank.jwtablet

import es.frank.jwtablet.data.CitasEnTexto
import es.frank.jwtablet.data.LibroParaCitas
import es.frank.jwtablet.data.MeetingPart
import es.frank.jwtablet.data.MeetingRef
import es.frank.jwtablet.data.MeetingsWeek
import es.frank.jwtablet.data.TextoDiarioEpub
import es.frank.jwtablet.data.TextosDeReunion
import es.frank.jwtablet.data.Tramo
import es.frank.jwtablet.data.Verse
import es.frank.jwtablet.data.VersoPlano
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextosDeReunionTest {

    private val indice = TextoDiarioEpub.indiceDeLibros(
        listOf(
            LibroParaCitas(48, listOf("Eze", "Ezequiel"), 26),
            LibroParaCitas(6, listOf("1Ti", "1 Timoteo"), 54),
            LibroParaCitas(1, listOf("Jud.", "Judas"), 65),
        ),
    )

    private fun tramos(cita: String, unSolo: Boolean = false) =
        TextosDeReunion.tramos(cita, unSolo).map { Triple(it.capitulo, it.desde, it.hasta) }

    @Test
    fun `entiende versiculos sueltos, listas y rangos`() {
        assertEquals(listOf(Triple(9, 4, 4)), tramos("Eze 9:4"))
        assertEquals(listOf(Triple(9, 5, 6)), tramos("Eze 9:5, 6"))
        assertEquals(listOf(Triple(9, 1, 11)), tramos("Eze 9:1-11"))
        assertEquals(listOf(Triple(9, 2, 2), Triple(9, 5, 7)), tramos("Eze. 9:2, 5-7"))
        assertEquals(listOf(Triple(6, 18, 18)), tramos("1 Cor. 6:18"))
    }

    @Test
    fun `entiende los que pasan de capitulo y los capitulos enteros`() {
        assertEquals(listOf(Triple(7, 58, Tramo.FINAL), Triple(8, 1, 3)), tramos("Hech. 7:58–8:3"))
        assertEquals(listOf(Triple(9, 1, Tramo.FINAL), Triple(10, 1, Tramo.FINAL)), tramos("EZEQUIEL 9, 10"))
        assertEquals(3, tramos("Isaías 1-3").size)
        assertEquals(listOf(Triple(1, 20, 21)), tramos("Jud. 20, 21", unSolo = true))
    }

    @Test
    fun `reparte lo citado por secciones, sin repetir y sin las canciones`() {
        val rr = MeetingRef("rr 173 párr. 6", "/rr")
        val semana = MeetingsWeek(
            week = "", vmTitle = "", wtTitle = "", reading = "EZEQUIEL 9, 10",
            vm = listOf(
                MeetingPart("cancion", "Canción 119", refs = listOf(MeetingRef("Canción 119", "/119"))),
                MeetingPart("seccion", "TESOROS DE LA BIBLIA"),
                MeetingPart("punto", "1", body = listOf("Una marca (Eze 9:4; rr 173).", "Otra vez (Eze 9:4) y (Eze 9:5, 6)."), refs = listOf(rr)),
                MeetingPart("punto", "2", refs = listOf(rr)),
                MeetingPart("seccion", "SEAMOS MEJORES MAESTROS"),
                MeetingPart("punto", "4", body = listOf("Sin citas.")),
                MeetingPart("seccion", "NUESTRA VIDA CRISTIANA"),
                MeetingPart("cancion", "Canción 60", refs = listOf(MeetingRef("Canción 60", "/60"))),
                MeetingPart("punto", "7", body = listOf("Atención constante (1Ti 4:16).")),
            ),
        )
        val secciones = TextosDeReunion.secciones(semana, indice)
        assertEquals(listOf("", "TESOROS DE LA BIBLIA", "NUESTRA VIDA CRISTIANA"), secciones.map { it.titulo })
        assertEquals(listOf("Eze 9:4", "Eze 9:5, 6"), secciones[1].textos.map { it.etiqueta })
        assertEquals(listOf(rr), secciones[1].referencias)
        assertTrue(secciones[2].referencias.isEmpty())
        // El color va por el bloque del programa aunque una sección de en medio no cite nada.
        assertEquals(listOf(-1, 0, 2), secciones.map { it.bloque })
        // Los índices son los de los grupos de la pantalla.
        assertEquals("NUESTRA VIDA CRISTIANA", TextosDeReunion.agrupar(semana.vm)[secciones[2].indice].first?.text)
    }

    @Test
    fun `elige los versiculos y de un capitulo entero solo el principio`() {
        val nueve = (1..11).map { VersoPlano(it, "v$it") }
        fun texto(t: String) = TextosDeReunion.citado(t, CitasEnTexto.detectar(t, indice).single(), setOf(65))
        val lista = TextosDeReunion.elegir(texto("Eze 9:5, 6"), mapOf(9 to nueve))
        assertEquals(listOf(5, 6), lista.versos.map { it.numero })
        assertFalse(lista.sigue)
        val lectura = texto("EZEQUIEL 9, 10")
        assertEquals(listOf(9), TextosDeReunion.capitulosDe(lectura))
        assertEquals(3, TextosDeReunion.elegir(lectura, mapOf(9 to nueve)).versos.size)
        assertTrue(TextosDeReunion.elegir(lectura, mapOf(9 to nueve)).sigue)
    }

    @Test
    fun `limpia el versiculo de numeros, notas y etiquetas`() {
        val html = "<span class=\"style-l\"> <sup class=\"verseNum\"><a href='#'>2 </a></sup> Muchos dicen de mí:</span>" +
            "<span class=\"parabreak\"></span>\r\n<span class=\"style-z\">“Dios no lo va a salvar”.<xref id=\"2\"></xref> <em>(Sélah).</em><fn id=\"1\"></fn></span>"
        assertEquals(
            VersoPlano(2, "Muchos dicen de mí: “Dios no lo va a salvar”. (Sélah)."),
            TextosDeReunion.limpiar(Verse(verseNumber = 2, content = html)),
        )
        val primero = "<span class=\"style-b\"><span class=\"chapterNum\"><a href='#'>9 </a></span> Entonces oí</span>"
        assertEquals("Entonces oí", TextosDeReunion.limpiar(Verse(verseNumber = 1, content = primero)).texto)
    }
}
