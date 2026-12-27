package es.frank.jwtablet

import es.frank.jwtablet.data.ReunionesWol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * El programa de reuniones parseado del HTML real de la Biblioteca en línea
 * (semana del 21-27 de diciembre de 2026, guardada en resources).
 */
class ReunionesWolTest {

    private fun fixture(nombre: String): String =
        javaClass.classLoader!!.getResourceAsStream(nombre)!!.bufferedReader().readText()

    // ── La página semanal ──

    @Test
    fun `saca los dos documentos de la pagina semanal`() {
        val ids = ReunionesWol.docIds(fixture("wol-meetings.html"))
        assertEquals("202026408" to "2026604", ids)
    }

    @Test
    fun `saca los titulos de las secciones en espanol y en catalan`() {
        val es = ReunionesWol.titulosDeSecciones(fixture("wol-meetings.html"))
        assertEquals("Vida y Ministerio" to "Estudio de La Atalaya", es)
        val cat = ReunionesWol.titulosDeSecciones(fixture("wol-meetings-cat.html"))
        assertEquals("Vida i predicació" to "Estudi de La Torre de Guaita", cat)
    }

    // ── La Guía de actividades (Vida y Ministerio) ──

    @Test
    fun `la lectura semanal sale del encabezado`() {
        assertEquals("EZEQUIEL 7, 8", ReunionesWol.lectura(fixture("wol-mwb.html")))
    }

    @Test
    fun `el programa trae bloques puntos y canciones en orden`() {
        val programa = ReunionesWol.programa(fixture("wol-mwb.html"))

        val primera = programa.first()
        assertEquals("cancion", primera.type)
        assertTrue(primera.text, primera.text.startsWith("Canción 128"))
        assertEquals("1 min.", primera.detail)

        val bloques = programa.filter { it.type == "seccion" }.map { it.text }
        assertEquals(
            listOf("TESOROS DE LA BIBLIA", "SEAMOS MEJORES MAESTROS", "NUESTRA VIDA CRISTIANA"),
            bloques,
        )

        val perlas = programa.first { it.text.startsWith("2.") }
        assertEquals("punto", perlas.type)
        assertEquals("2. Busquemos perlas escondidas", perlas.text)
        assertEquals("10 mins.", perlas.detail)

        // Ningún punto se queda con la duración dentro del texto.
        assertTrue(programa.none { it.text.contains("min.)") })
    }

    @Test
    fun `el programa no arrastra el encabezado ni etiquetas`() {
        val programa = ReunionesWol.programa(fixture("wol-mwb.html"))
        assertTrue(programa.none { it.text.contains("DICIEMBRE") })
        assertTrue(programa.none { it.text.contains("<") })
    }

    // ── El estudio de La Atalaya ──

    @Test
    fun `la ficha de la atalaya trae titulo tema y cancion`() {
        val ficha = ReunionesWol.atalaya(
            fixture("wol-w.html"),
            "Los buenos amigos nos ayudan a ser fieles a Jehová",
        )
        assertEquals("Los buenos amigos nos ayudan a ser fieles a Jehová", ficha.title)
        assertTrue(ficha.theme, ficha.theme.contains("ECL. 4:12"))
        assertFalse(ficha.theme.contains("<"))
        assertTrue(ficha.song, ficha.song.startsWith("CANCIÓN 135"))
    }
}
