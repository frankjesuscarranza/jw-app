package es.frank.jwtablet

import es.frank.jwtablet.data.EraDeLibro
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Fechas de la ficha del libro: lo que manda la API («c. 41 e. c.», «b. 1000 B.C.E.», «aprox.
 * 98 n. e.») debe salir en palabras llanas, venga en el idioma que venga la Biblia.
 */
class EraTest {
    private fun es(valor: String, abarca: Boolean = false) = EraDeLibro.enPalabras(valor, "es", abarca)
    private fun en(valor: String, abarca: Boolean = false) = EraDeLibro.enPalabras(valor, "en", abarca)
    private fun cat(valor: String, abarca: Boolean = false) = EraDeLibro.enPalabras(valor, "cat", abarca)

    @Test
    fun `una fecha sola`() {
        assertEquals("Año 1513 antes de nuestra era", es("1513 a. e. c."))
        assertEquals("Hacia el año 41 de nuestra era", es("c. 41 e. c."))
        assertEquals("Hacia el año 820 antes de nuestra era (?)", es("c. 820 a. e. c. (?)"))
        assertEquals("1513 B.C.E.", en("1513 B.C.E."))
        assertEquals("About 41 C.E.", en("c. 41 C.E."))
        assertEquals("Any 1513 abans de la nostra era", cat("1513 a. n. e."))
        assertEquals("Cap a l'any 41 de la nostra era", cat("aprox. 41 n. e."))
    }

    @Test
    fun `la misma sigla es antes en espanol y despues en ingles`() {
        assertEquals("Antes del año 1000 antes de nuestra era", es("a. 1000 a. e. c."))
        assertEquals("After 443 B.C.E.", en("a. 443 B.C.E."))
        assertEquals("Before 1000 B.C.E.", en("b. 1000 B.C.E."))
        assertEquals("Després de l'any 443 abans de la nostra era", cat("d. 443 a. n. e."))
    }

    @Test
    fun `el tiempo que abarca es un tramo`() {
        assertEquals("Del año 1657 al 1512 antes de nuestra era", es("1657-1512 a. e. c.", abarca = true))
        assertEquals("De cerca del año 1450 a cerca del 1120 antes de nuestra era", es("c. 1450-c. 1120 a. e. c.", abarca = true))
        assertEquals("Del año 2 antes de nuestra era al 33 de nuestra era", es("2 a. e. c.-33 e. c.", abarca = true))
        assertEquals("Before 804 to after 745 B.C.E.", en("b. 804–a. 745 B.C.E.", abarca = true))
        assertEquals("2 B.C.E. to 33 C.E.", en("2 B.C.E.–33 C.E.", abarca = true))
        assertEquals("De l'any 456 a després del 443 abans de la nostra era", cat("456-d. 443 a. n. e.", abarca = true))
    }

    @Test
    fun `si se completo entre dos anios, no es un tramo`() {
        assertEquals("Hacia los años 60 a 65 de nuestra era", es("c. 60-65 e. c."))
        assertEquals("About 60–65 C.E.", en("c. 60-65 C.E."))
        assertEquals("Cap als anys 60 a 65 de la nostra era", cat("aprox. 60-65 n. e."))
    }

    @Test
    fun `la fecha que va dentro de un texto`() {
        assertEquals("“En el principio” hasta el año 1657 antes de nuestra era", es("“En el principio” hasta 1657 a. e. c.", abarca = true))
        assertEquals("Más de 140 años entre 1657 y 1473 antes de nuestra era", es("Más de 140 años entre 1657 y 1473 a. e. c.", abarca = true))
        assertEquals("Después del prólogo, del año 29 al 33 de nuestra era", es("Después del prólogo, 29-33 e. c.", abarca = true))
        assertEquals("«Al principi» fins a l'any 1657 abans de la nostra era", cat("«Al principi» fins a 1657 a. n. e.", abarca = true))
        assertEquals("After 1 Chronicles 9:44: about 1077 to 1037 B.C.E.", en("After 1 Chronicles 9:44: c. 1077-1037 B.C.E.", abarca = true))
        assertEquals("1 mes (1512)", es("1 mes (1512)", abarca = true))
    }

    @Test
    fun `con la Biblia en otro idioma, la fecha va en el de la aplicacion y las frases en el suyo`() {
        assertEquals("Después del año 443 antes de nuestra era", es("a. 443 B.C.E."))
        assertEquals("“In the beginning” to 1657 B.C.E.", es("“In the beginning” to 1657 B.C.E.", abarca = true))
    }
}
