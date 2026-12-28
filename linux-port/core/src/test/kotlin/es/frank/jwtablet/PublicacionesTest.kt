package es.frank.jwtablet

import es.frank.jwtablet.data.Publicaciones
import es.frank.jwtablet.ui.T
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Referencias abreviadas de publicaciones («w24.07 25 párrs. 18, 19») puestas en
 * palabras. Sin contexto Android la app está en español, que es lo que se prueba.
 */
class PublicacionesTest {

    @After
    fun restaurar() {
        T.forzarIdioma = null
    }

    @Test
    fun `la referencia de wol con seccion tambien se entiende`() {
        val r = Publicaciones.describir("w24.06 30 § 14, 15")
        assertTrue("publicación: ${r.publicacion}", r.publicacion.contains("junio"))
        assertEquals("página 30, párrafos 14 y 15", r.detalle)
    }

    @Test
    fun `en catalan la torre de guaita con la preposicion del mes`() {
        T.forzarIdioma = "cat"
        val mayo = Publicaciones.describir("w24.05 29 § 10, 11")
        assertEquals("La Torre de Guaita de maig de 2024", mayo.publicacion)
        assertEquals("pàgina 29, paràgrafs 10 i 11", mayo.detalle)
        val abril = Publicaciones.describir("w24.04 12 § 3")
        assertEquals("La Torre de Guaita d'abril de 2024", abril.publicacion)
        assertEquals("pàgina 12, paràgraf 3", abril.detalle)
    }

    @Test
    fun `atalaya mensual con pagina y parrafos`() {
        val r = Publicaciones.describir("w24.07 25 párrs. 18, 19")
        assertTrue("publicación: ${r.publicacion}", r.publicacion.contains("Atalaya"))
        assertTrue("publicación: ${r.publicacion}", r.publicacion.contains("julio"))
        assertTrue("publicación: ${r.publicacion}", r.publicacion.contains("2024"))
        assertTrue("detalle: ${r.detalle}", r.detalle.contains("25"))
        assertTrue("detalle: ${r.detalle}", r.detalle.contains("18"))
    }

    @Test
    fun `una referencia desconocida se devuelve tal cual`() {
        val cruda = "xyz99 7 párr. 3"
        assertEquals(cruda, Publicaciones.describir(cruda).publicacion)
    }

    @Test
    fun `el texto junta publicacion y detalle`() {
        val r = Publicaciones.describir("w24.07 25 párrs. 18, 19")
        assertTrue(r.texto.startsWith(r.publicacion))
        assertTrue(r.texto.contains(r.detalle))
    }
}
