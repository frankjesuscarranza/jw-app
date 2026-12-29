package es.frank.jwtablet.data

import es.frank.jwtablet.ui.T
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PublicacionesTest {

    @After
    fun restaurar() {
        T.forzarIdioma = null
    }

    private fun texto(referencia: String) = Publicaciones.describir(referencia).texto

    @Test
    fun `referencias del texto diario`() {
        assertEquals("La Atalaya de julio de 2024, página 25, párrafos 18 y 19", texto("w24.07 25 párrs. 18, 19"))
        assertEquals("La Atalaya de agosto de 2024, página 3, párrafo 3", texto("w24.08 3 párr. 3"))
        assertEquals("La Atalaya de junio de 2024, página 2, párrafos 1 a 3", texto("w24.06 2 párrs. 1-3"))
        assertEquals(
            "La Atalaya de diciembre de 2024, páginas 14 y 15, párrafos 4 y 5",
            texto("w24.12 14, 15 párrs. 4, 5"),
        )
        assertEquals(
            "La Atalaya de enero de 2025, página 11, párrafo 15; página 13, párrafo 16",
            texto("w25.01 11 párr. 15; 13 párr. 16"),
        )
        assertEquals(
            "La Atalaya de enero de 2025, página 8, párrafos 1, 2 y 4; página 9, párrafo 5",
            texto("w25.01 8 párrs. 1, 2, 4; 9 párr. 5"),
        )
    }

    @Test
    fun `formato antiguo con dia y mes`() {
        assertEquals("La Atalaya del 15 de enero de 1998, página 5", texto("w98 15/1 pág. 5"))
        assertEquals("La Atalaya del 1 de julio de 2015", texto("w15 1/7"))
    }

    @Test
    fun `enlace al numero en jw org`() {
        assertEquals(
            "https://www.jw.org/finder?wtlocale=S&pub=w&issue=202407",
            Publicaciones.describir("w24.07 25 párrs. 18, 19").enlace,
        )
        assertEquals(
            "https://www.jw.org/finder?wtlocale=S&pub=w&issue=19980115",
            Publicaciones.describir("w98 15/1 5").enlace,
        )
    }

    @Test
    fun `lo que no se reconoce se deja como viene`() {
        val rara = Publicaciones.describir("ijwyp artículo 28")
        assertEquals("ijwyp artículo 28", rara.texto)
        assertNull(rara.enlace)
        // Publicación conocida pero detalle raro: no se inventa nada.
        assertEquals("La Atalaya de julio de 2024, recuadro", texto("w24.07 recuadro"))
    }

    @Test
    fun `la referencia de wol con seccion tambien se entiende`() {
        val r = Publicaciones.describir("w24.06 30 § 14, 15")
        assertEquals("La Atalaya de junio de 2024", r.publicacion)
        assertEquals("página 30, párrafos 14 y 15", r.detalle)
    }

    @Test
    fun `en catalan la torre de guaita con la preposicion del mes`() {
        T.forzarIdioma = "cat"
        assertEquals("La Torre de Guaita de maig de 2024, pàgina 29, paràgrafs 10 i 11", texto("w24.05 29 § 10, 11"))
        assertEquals("La Torre de Guaita d'abril de 2024, pàgina 12, paràgraf 3", texto("w24.04 12 § 3"))
    }
}
