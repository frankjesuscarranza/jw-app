package es.frank.jwtablet

import es.frank.jwtablet.ui.T
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Fechas de la ficha del libro: lo que manda la API («c. 41 e. c.») debe salir
 * en palabras llanas. Sin contexto Android la app está en español, el idioma
 * por defecto, que es el que se comprueba aquí.
 */
class EraTest {

    @Test
    fun `hacia un anio de nuestra era`() =
        assertEquals("Hacia el año 41 de nuestra era", T.era("c. 41 e. c."))

    @Test
    fun `rango entre antes y despues de nuestra era`() =
        assertEquals(
            "Año 2 antes de nuestra era al año 33 de nuestra era",
            T.era("2 a. e. c.-33 e. c."),
        )

    @Test
    fun `texto libre con anio final`() =
        assertEquals(
            "“En el principio” hasta el año 1657 antes de nuestra era",
            T.era("“En el principio” hasta 1657 a. e. c."),
        )

    @Test
    fun `rango hacia dentro de la misma era`() =
        assertEquals("Hacia el año 61 al año 64 de nuestra era", T.era("c. 61-64 e. c."))
}
