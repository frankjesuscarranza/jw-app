package es.frank.jwtablet

import es.frank.jwtablet.data.CitaDiaria
import es.frank.jwtablet.data.FuenteDiaria
import es.frank.jwtablet.data.TextoDiarioWol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * El parser del texto diario de WOL (idiomas sin EPUB del libro del año, como el
 * catalán). Las fixtures de `test/resources` son respuestas reales de wol.jw.org
 * del 27 de diciembre de 2026 en catalán: `wol/dt` (el día), `wol/bc` (dos citas)
 * y `wol/pc` (el extracto de la fuente).
 */
class TextoDiarioWolTest {

    private fun fixture(nombre: String): String =
        javaClass.classLoader!!.getResourceAsStream(nombre)!!.bufferedReader().readText()

    private val dia = fixture("wol-dt.html")

    // ── Las piezas del día ──

    @Test
    fun `encuentra las citas biblicas en orden y sin repetir`() {
        val enlaces = TextoDiarioWol.enlacesDeCitas(dia)
        assertEquals(6, enlaces.size)
        assertEquals("/wol/bc/r55/lp-an/1102026211/96/0", enlaces.first())
        assertEquals("/wol/bc/r55/lp-an/1102026211/100/0", enlaces.last())
    }

    @Test
    fun `encuentra el enlace de la fuente`() {
        assertEquals("/wol/pc/r55/lp-an/1102026211/26/0", TextoDiarioWol.enlaceDeFuente(dia))
    }

    @Test
    fun `la referencia de la fuente es la tanda impresa sin parentesis`() {
        assertEquals("w24.05 29 § 10, 11", TextoDiarioWol.referenciaDeFuente(dia))
    }

    // ── El texto de una cita (wol/bc) ──

    @Test
    fun `limpia la cita de un versiculo`() {
        val texto = TextoDiarioWol.textoDeCita(fixture("wol-bc-1cor.html"))
        assertTrue(texto.startsWith("<p>Fugiu de la immoralitat sexual!"))
        assertFalse("sin número de versículo", texto.contains("18 "))
        assertFalse("sin llamadas de nota", texto.contains("*"))
        assertFalse("sin etiquetas de wol", texto.contains("<a"))
    }

    @Test
    fun `limpia la cita de un pasaje de varios versiculos`() {
        val texto = TextoDiarioWol.textoDeCita(fixture("wol-bc-1tes.html"))
        assertTrue(texto.contains("La voluntat de Déu és que sigueu sants"))
        assertFalse(texto.contains("+"))
        assertFalse(texto.contains("<a"))
    }

    @Test
    fun `limpia la cita de un libro poetico con numeros en span`() {
        val texto = TextoDiarioWol.textoDeCita(fixture("wol-bc-cant.html"))
        assertTrue(texto.contains("Ell té el braç esquerre sota el meu cap"))
        assertFalse("sin número de versículo en span", texto.contains("6 Ell"))
        assertFalse(texto.contains("+"))
    }

    // ── El extracto de la fuente (wol/pc) ──

    @Test
    fun `el extracto conserva las citas cortas de solo cifras`() {
        val extracto = TextoDiarioWol.extracto(
            """<p id="p1" data-pid="1" class="sb">Lea los versículos <a href="/wol/bc/r4/lp-s/1/0/0" class="b">6</a> y <a href="/wol/bc/r4/lp-s/1/1/0" class="b">9</a>.</p>""",
        )
        assertTrue(extracto, extracto.contains("6 y 9"))
    }

    @Test
    fun `el extracto salta la pregunta y los campos del formulario`() {
        val extracto = TextoDiarioWol.extracto(fixture("wol-pc.html"))
        assertTrue(extracto.isNotEmpty())
        assertFalse("sin la pregunta de repaso", extracto.contains("Què poden fer les parelles"))
        assertFalse("sin campos de formulario", extracto.contains("textarea"))
        assertFalse("sin números de párrafo sueltos", extracto.contains("<sup>"))
    }

    // ── El día entero ──

    private fun citasDePrueba(): Map<String, CitaDiaria> {
        val texto1 = TextoDiarioWol.textoDeCita(fixture("wol-bc-1cor.html"))
        val texto5 = TextoDiarioWol.textoDeCita(fixture("wol-bc-1tes.html"))
        return mapOf(
            "/wol/bc/r55/lp-an/1102026211/96/0" to CitaDiaria(46, 6, "1 Corintis 6:18", texto1, 18),
            "/wol/bc/r55/lp-an/1102026211/100/0" to CitaDiaria(52, 4, "1 Tessalonicencs 4:3-7", texto5, 3),
        )
    }

    @Test
    fun `monta la pagina del dia con titulo tema y citas enlazadas`() {
        val fuente = FuenteDiaria(
            reference = TextoDiarioWol.referenciaDeFuente(dia),
            text = TextoDiarioWol.extracto(fixture("wol-pc.html")),
            title = "Com poden prendre bones decisions les parelles que estan sortint?",
        )
        val pagina = TextoDiarioWol.parse(dia, citasDePrueba(), fuente)!!

        assertEquals("Diumenge, 27 de desembre", pagina.title)
        assertTrue(pagina.theme.contains("Fugiu de la immoralitat sexual!"))
        // La cita del tema es la primera: bible://46/6/18#0.
        assertTrue(pagina.theme.contains("<a href=\"bible://46/6/18#0\">"))
        // El cuerpo enlaza la última cita con el índice siguiente, en orden de aparición.
        assertTrue(pagina.body.contains("<a href=\"bible://52/4/3#1\">"))
        assertEquals(2, pagina.scriptures.size)
        assertEquals("1 Corintis 6:18", pagina.scriptures[0].citation)
        // La tanda de la fuente no queda en el cuerpo; va aparte, como con el EPUB.
        assertFalse(pagina.body.contains("w24.05"))
        assertEquals(1, pagina.sources.size)
        assertEquals("w24.05 29 § 10, 11", pagina.sources[0].reference)
        // Sin restos de wol en el texto corrido.
        assertFalse(pagina.body.contains("/wol/"))
        assertFalse(pagina.body.contains("data-pid"))
    }

    @Test
    fun `sin parrafo del tema no hay pagina`() {
        assertNull(TextoDiarioWol.parse("<div class=\"bodyTxt\"><p>algo</p></div>", emptyMap(), null))
    }

    @Test
    fun `los enlaces de citas no resueltas quedan como texto plano`() {
        val pagina = TextoDiarioWol.parse(dia, emptyMap(), null)!!
        assertTrue(pagina.body.contains("Ef. 5:3"))
        assertFalse(pagina.body.contains("<a"))
        assertEquals(0, pagina.scriptures.size)
    }
}
