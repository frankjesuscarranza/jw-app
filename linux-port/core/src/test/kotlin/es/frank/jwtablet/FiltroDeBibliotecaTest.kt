package es.frank.jwtablet

import es.frank.jwtablet.data.FiltroDeBiblioteca
import es.frank.jwtablet.data.WolEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class FiltroDeBibliotecaTest {

    private fun libro(titulo: String, sub: String = "", anio: String = "") =
        WolEntry(title = titulo, subtitle = sub, detail = anio, path = "/x")

    private fun grupo(titulo: String) = WolEntry(title = titulo, kind = "grupo")
    private fun titulos(l: List<WolEntry>) = l.map { it.subtitle.ifEmpty { it.title } }

    private val libros = listOf(
        libro("Razonamiento (rs)", anio = "1989"), libro("“Amor de Dios” (lv)", anio = "2008"),
        libro("Ñandú"), libro("Zorro"), libro("Nube"), libro("Acerquémonos a Jehová (cl)", anio = "2022"),
    )

    @Test
    fun `sin filtro ni orden devuelve la misma lista`() {
        assertSame(libros, FiltroDeBiblioteca(libros).aplicar("  ", false))
    }

    @Test
    fun `encuentra sin tildes, por simbolo, por anio y por principio de palabra`() {
        val f = FiltroDeBiblioteca(libros)
        assertEquals(listOf("Acerquémonos a Jehová (cl)"), titulos(f.aplicar("jehova", false)))
        assertEquals(listOf("Acerquémonos a Jehová (cl)"), titulos(f.aplicar("JEHOVÁ acer", false)))
        assertEquals(listOf("Razonamiento (rs)"), titulos(f.aplicar("rs", false)))
        assertEquals(listOf("“Amor de Dios” (lv)"), titulos(f.aplicar("2008", false)))
        assertEquals(emptyList<String>(), titulos(f.aplicar("zonamiento", false)))
    }

    @Test
    fun `ordena sin contar comillas ni tildes y con la enie en su sitio`() {
        assertEquals(
            listOf("Acerquémonos a Jehová (cl)", "“Amor de Dios” (lv)", "Nube", "Ñandú", "Razonamiento (rs)", "Zorro"),
            titulos(FiltroDeBiblioteca(libros).aplicar("", true)),
        )
    }

    @Test
    fun `los numeros se ordenan por su valor`() {
        val l = listOf(libro("Capítulo 10"), libro("Capítulo 2"), libro("Capítulo 1"))
        assertEquals(listOf("Capítulo 1", "Capítulo 2", "Capítulo 10"), titulos(FiltroDeBiblioteca(l).aplicar("", true)))
    }

    @Test
    fun `los rotulos se quedan solo si tienen algo debajo y se van al ordenar`() {
        val l = listOf(
            grupo("SECCIÓN 1"), libro("LECCIÓN 01", "La oración"), libro("LECCIÓN 02", "La esperanza"),
            grupo("SECCIÓN 2"), libro("LECCIÓN 03", "Gozo"),
        )
        val f = FiltroDeBiblioteca(l)
        assertEquals(listOf("SECCIÓN 2", "Gozo"), titulos(f.aplicar("leccion 03", false)))
        assertEquals(listOf("SECCIÓN 1", "La esperanza"), titulos(f.aplicar("esperanza", false)))
        assertEquals(listOf("Gozo", "La esperanza", "La oración"), titulos(f.aplicar("", true)))
    }
}
