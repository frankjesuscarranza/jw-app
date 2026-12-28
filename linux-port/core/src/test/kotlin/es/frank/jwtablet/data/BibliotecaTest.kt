package es.frank.jwtablet.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BibliotecaTest {

    private val libro = """
        {"data":{"pubName":"Acerquémonos a Jehová","formattedDate":"","pubImage":{"url":"https://cdn/cl_S_lg.jpg"},
         "files":{"S":{"PDF":[
            {"title":"Normal","file":{"url":"https://cdn/cl_S.pdf"},"filesize":10485760}
         ]}}}}
    """.trimIndent()

    private val revista = """
        {"data":{"pubName":"La Atalaya (ed. estudio)","formattedDate":"Diciembre de&nbsp;2026",
         "pubImage":{"url":"https://cdn/w_S_202612_lg.jpg"},
         "files":{"S":{"PDF":[
            {"title":"Grande","file":{"url":"https://cdn/w_S_202612-lp.pdf"},"filesize":99},
            {"title":"Normal","file":{"url":"https://cdn/w_S_202612.pdf"},"filesize":1607366}
         ]}}}}
    """.trimIndent()

    private val ficha = Biblioteca.Ficha("cl", Biblioteca.Categoria.LIBROS)

    @Test
    fun `un libro saca titulo, portada y pdf`() {
        val pub = Biblioteca.parsear(libro, ficha)!!
        assertEquals("Acerquémonos a Jehová", pub.titulo)
        assertEquals("https://cdn/cl_S_lg.jpg", pub.portada)
        assertEquals("https://cdn/cl_S.pdf", pub.pdfUrl)
        assertEquals(10485760L, pub.pdfBytes)
    }

    @Test
    fun `una revista junta nombre y fecha, sin el nbsp`() {
        val pub = Biblioteca.parsear(revista, Biblioteca.Ficha("w", Biblioteca.Categoria.REVISTAS, esRevista = true))!!
        assertEquals("La Atalaya (ed. estudio) · Diciembre de 2026", pub.titulo)
    }

    @Test
    fun `coge el primer archivo que de verdad es un pdf`() {
        val pub = Biblioteca.parsear(revista, ficha)!!
        assertEquals("https://cdn/w_S_202612-lp.pdf", pub.pdfUrl)
    }

    @Test
    fun `sin pdf no hay publicacion`() {
        val sinPdf = """{"data":{"pubName":"X","files":{"S":{"PDF":[]}}}}"""
        assertNull(Biblioteca.parsear(sinPdf, ficha))
    }

    @Test
    fun `una respuesta rota no revienta`() {
        assertNull(Biblioteca.parsear("{\"error\":true}", ficha))
    }
}
