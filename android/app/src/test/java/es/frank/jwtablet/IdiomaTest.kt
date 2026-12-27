package es.frank.jwtablet

import es.frank.jwtablet.data.Api
import es.frank.jwtablet.ui.T
import java.time.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Los textos de la interfaz en los tres idiomas, forzando el idioma sin preferencias. */
class IdiomaTest {

    @After
    fun restaurar() {
        T.forzarIdioma = null
    }

    @Test
    fun `espanol por defecto`() {
        T.forzarIdioma = null
        assertEquals("Inicio", T.inicio)
        assertEquals("Biblia", T.biblia)
    }

    @Test
    fun `catalan completo en las pantallas principales`() {
        T.forzarIdioma = "cat"
        assertEquals("Inici", T.inicio)
        assertEquals("Bíblia", T.biblia)
        assertEquals("Text Diari", T.textoDiario)
        assertEquals("TEXTOS CITATS", T.textosCitados)
        assertEquals("Llibres de la Bíblia", T.librosBiblia)
        assertEquals("Llegeix el llibre", T.leerLibro)
        assertEquals("1 publicació", T.nPublicaciones(1))
        assertEquals("3 publicacions", T.nPublicaciones(3))
        assertEquals("1 capítol", T.nCapitulos(1))
        assertEquals("28 capítols", T.nCapitulos(28))
    }

    @Test
    fun `ingles sigue intacto`() {
        T.forzarIdioma = "en"
        assertEquals("Home", T.inicio)
        assertEquals("Daily Text", T.textoDiario)
        assertEquals("1 chapter", T.nCapitulos(1))
    }

    // ── Fechas en catalán, con la elisión de «de» ──

    @Test
    fun `fecha larga catalana con de y con d apostrofe`() {
        T.forzarIdioma = "cat"
        assertEquals("Diumenge, 27 de desembre", T.fechaLarga(LocalDate.of(2026, 12, 27)))
        assertEquals("Dimecres, 1 d’abril", T.fechaLarga(LocalDate.of(2026, 4, 1)))
        assertEquals("Dissabte, 15 d’agost", T.fechaLarga(LocalDate.of(2026, 8, 15)))
    }

    @Test
    fun `volver al diario en catalan`() {
        T.forzarIdioma = "cat"
        assertEquals("Torna al text diari d'avui", T.volverAlDiario(LocalDate.of(2026, 12, 27), esHoy = true))
        assertEquals(
            "Torna al text diari del 5 d’octubre",
            T.volverAlDiario(LocalDate.of(2026, 10, 5), esHoy = false),
        )
    }

    @Test
    fun `las eras de la ficha en catalan`() {
        T.forzarIdioma = "cat"
        assertEquals("Cap a l'any 41 de la nostra era", T.era("c. 41 e. c."))
        assertEquals("1513 a 1473 abans de la nostra era", T.era("1513-1473 a. e. c."))
    }

    // ── El catalán está dado de alta con sus códigos ──

    @Test
    fun `el catalan esta entre los idiomas de la app y de la biblia`() {
        val cat = Api.IDIOMAS.firstOrNull { it.first == "cat" }
        assertEquals(Triple("cat", "AN", "Català"), cat)
        assertTrue(Api.IDIOMAS_BIBLIA.any { it.first == "cat" })
    }
}
