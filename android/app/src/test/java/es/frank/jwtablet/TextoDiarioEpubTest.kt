package es.frank.jwtablet

import es.frank.jwtablet.data.LibroParaCitas
import es.frank.jwtablet.data.TextoDiarioEpub
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * El parser del EPUB del texto diario (modo integrado). Los trozos de XHTML imitan la
 * forma real de las páginas del libro «Examinemos las Escrituras todos los días».
 */
class TextoDiarioEpubTest {

    private val indice = TextoDiarioEpub.indiceDeLibros(
        listOf(
            LibroParaCitas(28, listOf("Mat.", "Mt", "Mateo"), 40),
            LibroParaCitas(1, listOf("Jud.", "Jud", "Judas"), 65),
            LibroParaCitas(150, listOf("Sal.", "Sl", "Salmos", "Salmo"), 19),
        )
    )

    // ── Citas escritas ──

    @Test
    fun `cita con capitulo y versiculo`() {
        val cita = TextoDiarioEpub.parseCita("Mat. 6:33", indice)!!
        assertEquals(40, cita.book)
        assertEquals(6, cita.chapter)
        assertEquals(33, cita.verse)
        assertEquals("Mat. 6:33", cita.citation)
    }

    @Test
    fun `cita de libro de un solo capitulo`() {
        val cita = TextoDiarioEpub.parseCita("Jud. 20", indice)!!
        assertEquals(65, cita.book)
        assertEquals(1, cita.chapter)
        assertEquals(20, cita.verse)
    }

    @Test
    fun `cita sin versiculo apunta al primero`() {
        val cita = TextoDiarioEpub.parseCita("Sal. 23", indice)!!
        assertEquals(19, cita.book)
        assertEquals(23, cita.chapter)
        assertEquals(1, cita.verse)
    }

    @Test
    fun `cita de libro desconocido`() =
        assertNull(TextoDiarioEpub.parseCita("Hebreos 11:1", indice))

    // ── El spine del EPUB ──

    @Test
    fun `el spine respeta el orden de lectura`() {
        val opf = """
            <manifest>
              <item id="dia2" href="paginas/002.xhtml" media-type="application/xhtml+xml"/>
              <item id="dia1" href="paginas/001.xhtml" media-type="application/xhtml+xml"/>
              <item id="css" href="estilo.css" media-type="text/css"/>
            </manifest>
            <spine><itemref idref="dia1"/><itemref idref="dia2"/><itemref idref="nada"/></spine>
        """.trimIndent()
        assertEquals(listOf("paginas/001.xhtml", "paginas/002.xhtml"), TextoDiarioEpub.archivosDelSpine(opf))
    }

    @Test
    fun `los extractos se listan una sola vez`() {
        val xhtml = """<a href="x-extracted1.xhtml#pcitation1">w</a> <a href="x-extracted1.xhtml#pcitation2">w</a>"""
        assertEquals(listOf("x-extracted1.xhtml"), TextoDiarioEpub.archivosDeExtractos(xhtml))
    }

    // ── La página de un día ──

    private val pagina = """
        <body>
        <h2>Diciembre</h2>
        <h2>Sábado 26 de diciembre</h2>
        <p class="themeScrp"><em>Sigan buscando primero el Reino</em> (<a epub:type="noteref" href="#citation1">Mat. 6:33</a>).</p>
        <div class="bodyTxt"><p id="p3" data-pid="3" class="sb">¿Qué es lo más importante?
        <a epub:type="noteref" href="#citation1">Mat. 6:33</a> nos lo dice.
        <span id="pcitationsource1"></span><a href="x-extracted4.xhtml#pcitation1">w24.07 25 párrs. 18, 19</a></p></div>
        <div class="groupExt">
        <div id="citation1"> <p class="extScrpCiteTxt"> <a href="#citationsource1">^ <strong>(Mat. 6:33)</strong></a>
        <p>33&nbsp;Sigan, pues, buscando primero el Reino.*</p>
        <p> </p>
        <p>Nota al pie que no debe salir.</p>
        </div>
        </div>
        </body>
    """.trimIndent()

    private val extracto4 = """
        <div><span id="pcitation1"></span><strong>***w24 julio págs. 25-26 Lecciones de los reyes***</strong></a>
        <p><strong>18</strong> El Reino debe ir <em>primero</em> en nuestra vida.</p>
        <p>19 Así imitamos a los reyes fieles.</p>
        </div>
    """.trimIndent()

    @Test
    fun `una pagina entera queda bien leida`() {
        val dia = TextoDiarioEpub.parsePagina(pagina, indice, mapOf("x-extracted4.xhtml" to extracto4))!!

        assertEquals("Sábado 26 de diciembre", dia.title)
        // El tema conserva la cursiva y enlaza la cita.
        assertTrue(dia.theme.contains("<em>Sigan buscando primero el Reino</em>"))
        assertTrue(dia.theme.contains("""<a href="bible://40/6/33#0">Mat. 6:33</a>"""))

        // El comentario enlaza la cita y ya no lleva la referencia del final ni atributos.
        assertTrue(dia.body.contains("""<a href="bible://40/6/33#0">Mat. 6:33</a>"""))
        assertTrue("sin referencia en el cuerpo", !dia.body.contains("w24.07"))
        assertTrue("sin atributos id/class", !dia.body.contains("data-pid"))

        // La cita trae su texto bíblico, sin la nota al pie.
        assertEquals(1, dia.scriptures.size)
        val cita = dia.scriptures[0]
        assertEquals("Mat. 6:33", cita.citation)
        assertTrue(cita.text.contains("buscando primero el Reino"))
        assertTrue("sin notas al pie", !cita.text.contains("no debe salir"))
        assertTrue("sin asteriscos", !cita.text.contains("*"))

        // La fuente: referencia impresa, título limpio y párrafos citados.
        assertEquals(1, dia.sources.size)
        val fuente = dia.sources[0]
        assertEquals("w24.07 25 párrs. 18, 19", fuente.reference)
        assertEquals("Lecciones de los reyes", fuente.title)
        assertTrue(fuente.text.contains("<strong>18</strong>"))
        assertTrue(fuente.text.contains("imitamos a los reyes"))
    }

    @Test
    fun `una pagina que no es un dia devuelve null`() =
        assertNull(TextoDiarioEpub.parsePagina("<body><h1>Portada</h1></body>", indice))

    // ── Fechas ──

    @Test
    fun `las fechas salen del orden de las paginas`() {
        assertEquals("2026-01-01", TextoDiarioEpub.fechaDelDia(2026, 0))
        assertEquals("2026-12-31", TextoDiarioEpub.fechaDelDia(2026, 364))
    }

    @Test
    fun `anios bisiestos`() {
        assertEquals(366, TextoDiarioEpub.diasDelAnio(2024))
        assertEquals(365, TextoDiarioEpub.diasDelAnio(2026))
        assertEquals(365, TextoDiarioEpub.diasDelAnio(2100))
        assertEquals(366, TextoDiarioEpub.diasDelAnio(2000))
    }
}
