package es.frank.jwtablet

import es.frank.jwtablet.data.Publicaciones
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Referencias abreviadas de publicaciones («w24.07 25 párrs. 18, 19») puestas en
 * palabras. Sin contexto Android la app está en español, que es lo que se prueba.
 */
class PublicacionesTest {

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
