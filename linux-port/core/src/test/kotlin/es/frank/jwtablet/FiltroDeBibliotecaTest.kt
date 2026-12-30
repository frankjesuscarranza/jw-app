package es.frank.jwtablet

import es.frank.jwtablet.data.FechaDeEntrada
import es.frank.jwtablet.data.FiltroDeBiblioteca
import es.frank.jwtablet.data.Grupo
import es.frank.jwtablet.data.Orden
import es.frank.jwtablet.data.WolEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class FiltroDeBibliotecaTest {

    private fun libro(titulo: String, sub: String = "", anio: String = "", icono: String = "") =
        WolEntry(title = titulo, subtitle = sub, detail = anio, path = "/x", icon = icono)

    private fun articulo(titulo: String, sub: String = "", icono: String = "") =
        WolEntry(title = titulo, subtitle = sub, path = "/wol/d/x", icon = icono, kind = "documento")

    private fun grupo(titulo: String) = WolEntry(title = titulo, kind = "grupo")
    private fun titulos(l: List<WolEntry>) = l.map { it.subtitle.ifEmpty { it.title } }

    private val libros = listOf(
        libro("Acerquémonos a Jehová (cl)", anio = "2022"), libro("“Amor de Dios” (lv)", anio = "2008"), libro("Anuarios"),
        libro("Nube", anio = "1999"), libro("Ñandú", anio = "2001"), libro("Razonamiento (rs)", anio = "1989"),
        libro("Zorro", anio = "1995"),
    )

    @Test
    fun `sin filtro ni orden devuelve la misma lista`() {
        assertSame(libros, FiltroDeBiblioteca(libros).aplicar("  "))
    }

    @Test
    fun `encuentra sin tildes, por simbolo, por anio y por principio de palabra`() {
        val f = FiltroDeBiblioteca(libros)
        assertEquals(listOf("Acerquémonos a Jehová (cl)"), titulos(f.aplicar("jehova")))
        assertEquals(listOf("Acerquémonos a Jehová (cl)"), titulos(f.aplicar("JEHOVÁ acer")))
        assertEquals(listOf("Razonamiento (rs)"), titulos(f.aplicar("rs")))
        assertEquals(listOf("“Amor de Dios” (lv)"), titulos(f.aplicar("2008")))
        assertEquals(emptyList<String>(), titulos(f.aplicar("zonamiento")))
    }

    @Test
    fun `los libros se ordenan por titulo o por anio`() {
        val f = FiltroDeBiblioteca(libros)
        assertEquals(listOf(Orden.ALFABETICO, Orden.RECIENTES, Orden.ANTIGUOS), f.ordenes)
        val recientes = titulos(f.aplicar("", Orden.RECIENTES))
        // La carpeta sin año, delante; luego 2022, 2008, 2001…
        assertEquals(listOf("Anuarios", "Acerquémonos a Jehová (cl)", "“Amor de Dios” (lv)", "Ñandú"), recientes.take(4))
        assertEquals("Razonamiento (rs)", titulos(f.aplicar("", Orden.ANTIGUOS))[1])
    }

    @Test
    fun `el alfabetico no cuenta comillas ni tildes y pone la enie en su sitio`() {
        val l = listOf("Zorro", "Ñandú", "Nube", "“Amor”", "Ácaro", "Capítulo 10", "Capítulo 2").map { articulo(it) }
        assertEquals(
            listOf("Ácaro", "“Amor”", "Capítulo 2", "Capítulo 10", "Nube", "Ñandú", "Zorro"),
            titulos(FiltroDeBiblioteca(l).aplicar("", Orden.ALFABETICO)),
        )
    }

    @Test
    fun `las revistas solo se ordenan por fecha y se separan por decadas`() {
        val l = (2027 downTo 1950).map { libro("La Atalaya $it", icono = "w") }
        val f = FiltroDeBiblioteca(l)
        assertEquals(Orden.RECIENTES, f.ordenPropio)
        assertEquals(listOf(Orden.RECIENTES, Orden.ANTIGUOS), f.ordenes)
        assertEquals("La Atalaya 1950", titulos(f.aplicar("", Orden.ANTIGUOS)).first())
        assertEquals(Grupo.Decada(2020, 2027), f.grupos.first())
        assertEquals(8, f.grupos.size)
        assertEquals(10, f.aplicar("", null, Grupo.Decada(1990, 1999)).size)
        assertEquals("La Atalaya 1990", titulos(f.aplicar("", Orden.ANTIGUOS, Grupo.Decada(1990, 1999))).first())
    }

    @Test
    fun `los numeros de un anio van por dia, mes o numero`() {
        val meses = listOf("enero", "febrero", "marzo", "abril", "mayo", "junio")
        val f = FiltroDeBiblioteca(meses.flatMap { listOf(libro("8 de $it", icono = "g"), libro("22 de $it", icono = "g")) })
        assertEquals(listOf(Orden.RECIENTES, Orden.ANTIGUOS), f.ordenes)
        assertEquals(Orden.ANTIGUOS, f.ordenPropio)
        assertEquals(listOf("22 de junio", "8 de junio", "22 de mayo"), titulos(f.aplicar("", Orden.RECIENTES)).take(3))
        assertTrue(f.grupos.isEmpty())
        assertTrue(FechaDeEntrada.de(libro("January 8"))!! < FechaDeEntrada.de(libro("març"))!!)
        assertTrue(FechaDeEntrada.de(libro("Núm. 2"))!! < FechaDeEntrada.de(libro("No. 3"))!!)
        assertEquals(2026, FechaDeEntrada.anio(libro("Índice 1986-2026")))
    }

    @Test
    fun `los articulos de una revista no se ordenan, se separan por tipo`() {
        val l = (1..5).map { articulo("ARTÍCULO DE ESTUDIO $it", "Título $it", "w") } +
            articulo("BIOGRAFÍA", "Una vida", "w") + articulo("Preguntas de los lectores", icono = "w")
        val f = FiltroDeBiblioteca(l)
        assertTrue(f.ordenes.isEmpty())
        assertEquals(listOf(Grupo.Tema("ARTÍCULO DE ESTUDIO")), f.grupos)
        assertEquals(5, f.aplicar("", null, f.grupos.single()).size)
    }

    @Test
    fun `la guia separa las semanas de sus articulos`() {
        val l = listOf(articulo("Guía de actividades (enero de 2021)", icono = "mwb")) +
            listOf("4-10 de enero", "11-17 de enero", "29 de enero a 4 de febrero").flatMap {
                listOf(articulo(it, icono = "mwb"), articulo("TESOROS DE LA BIBLIA | LEVÍTICO 1, 2", "Algo", "mwb"))
            }
        val f = FiltroDeBiblioteca(l)
        assertEquals(listOf(Grupo.Semanas, Grupo.Tema("TESOROS DE LA BIBLIA")), f.grupos)
        assertEquals(3, f.aplicar("", null, Grupo.Semanas).size)
        assertFalse(FechaDeEntrada.esSemana("Guía de actividades (enero de 2021)"))
    }

    @Test
    fun `los rotulos se quedan solo si tienen algo debajo y se van al ordenar`() {
        val l = listOf(
            grupo("SECCIÓN 1"), articulo("LECCIÓN 01", "La oración"), articulo("LECCIÓN 02", "La esperanza"),
            grupo("SECCIÓN 2"), articulo("LECCIÓN 03", "Gozo"), articulo("LECCIÓN 04", "Amor"),
        )
        val f = FiltroDeBiblioteca(l)
        assertEquals(listOf("SECCIÓN 2", "Gozo"), titulos(f.aplicar("leccion 3")))
        assertEquals(listOf("SECCIÓN 2", "Gozo"), titulos(f.aplicar("03")))
        assertEquals(listOf("SECCIÓN 1", "La esperanza"), titulos(f.aplicar("esperanza")))
        assertEquals(listOf("Amor", "Gozo", "La esperanza", "La oración"), titulos(f.aplicar("", Orden.ALFABETICO)))
        // Un solo tipo que lo abarca todo no separa nada.
        assertTrue(f.grupos.isEmpty())
    }

    @Test
    fun `un diccionario ya va por letras`() {
        val f = FiltroDeBiblioteca(listOf("Aarón", "Ab", "Abadón", "Abel", "Ácaba").map { articulo(it, icono = "it") })
        assertTrue(f.ordenes.isEmpty())
    }

    // ── El índice de letras ──

    @Test
    fun `cada letra lleva a su primera entrada, sin contar comillas ni tildes`() {
        val nombres = listOf(
            "Aborto", "“Amor”", "Ángeles", "Babilonia", "Cielo", "¿Cómo…?", "Diablo", "Espíritu", "Evolución",
            "Fe", "Gobierno", "Iglesia", "Nube", "Ñandú", "Ñu", "Oración",
        )
        assertEquals(
            listOf("A" to 0, "B" to 3, "C" to 4, "D" to 6, "E" to 7, "F" to 9, "G" to 10, "I" to 11, "N" to 12, "Ñ" to 13, "O" to 15),
            FiltroDeBiblioteca.letras(nombres.map { articulo(it) }),
        )
    }

    @Test
    fun `la introduccion de delante no se toma por la letra i`() {
        val nombres = listOf("Introducción") + ("ABCDEFGH".map { "$it" } + listOf("Iglesia", "Infierno", "Jehová", "Lenguas", "María", "Noé", "Oración"))
        val letras = FiltroDeBiblioteca.letras(nombres.map { articulo(it) }).toMap()
        assertEquals(9, letras["I"])
        assertEquals(1, letras["A"])
    }

    @Test
    fun `en una lista corta o de pocas letras no hay indice`() {
        assertTrue(FiltroDeBiblioteca.letras(libros).isEmpty())
        assertTrue(FiltroDeBiblioteca.letras(List(30) { articulo("Capítulo $it") }).isEmpty())
    }
}
