package es.frank.jwtablet

import es.frank.jwtablet.data.InfoLibros
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Los parsers de las páginas de jw.org con la información de los libros de la Biblia
 * (modo integrado). Los trozos de HTML imitan la forma real de esas páginas.
 */
class InfoLibrosTest {

    // ── La tabla de los libros ──

    private val tabla = """
        <table>
          <thead><tr><th>LIBRO</th><th>ESCRITOR</th><th>DÓNDE SE ESCRIBIÓ</th>
          <th>CUÁNDO SE COMPLETÓ (a.e.c.)</th><th>TIEMPO ABARCADO (a.e.c.)</th></tr></thead>
          <tbody>
            <tr><td>Génesis</td><td>Moisés</td><td>Desierto</td><td>1513</td><td>“En el principio” a 1657</td></tr>
            <tr><td>Rut</td><td>Samuel</td><td>Israel</td><td>c. 1090</td><td></td></tr>
          </tbody>
        </table>
    """.trimIndent()

    @Test
    fun `la tabla anade la era de la cabecera a los anios`() {
        val filas = InfoLibros.parseTabla(tabla)
        assertEquals(2, filas.size)
        assertEquals("Génesis", filas[0].name)
        assertEquals("Moisés", filas[0].writer)
        assertEquals("Desierto", filas[0].place)
        assertEquals("1513 a. e. c.", filas[0].completed)
        assertEquals("“En el principio” a 1657 a. e. c.", filas[0].timeCovered)
        // Las celdas vacías quedan en null.
        assertEquals(null, filas[1].timeCovered)
        assertEquals("c. 1090 a. e. c.", filas[1].completed)
    }

    // ── Los nombres en prosa ──

    @Test
    fun `lista con numeros compartidos`() =
        assertEquals(
            listOf("1 Samuel", "2 Samuel", "1 Reyes", "2 Reyes"),
            InfoLibros.splitNombres("1 y 2 Samuel, y 1 y 2 Reyes"),
        )

    @Test
    fun `lista con tres numeros y un suelto`() =
        assertEquals(
            listOf("1 Juan", "2 Juan", "3 Juan", "Judas"),
            InfoLibros.splitNombres("1, 2 y 3 Juan, y Judas"),
        )

    // ── Los grupos de libros ──

    private val grupos = """
        <div class="bodyTxt">
        <h3>EL PENTATEUCO (5 LIBROS):</h3>
        <p><strong>Génesis, Éxodo, Levítico, Números y Deuteronomio</strong></p>
        <p>Dios creó a la humanidad y la libró de Egipto.</p>
        <h3>HECHOS DE LOS APÓSTOLES:</h3>
        <p>La predicación se extiende por el mundo antiguo.</p>
        </div></article>
    """.trimIndent()

    @Test
    fun `grupos con lista y grupos de un solo libro`() {
        val lista = InfoLibros.parseGrupos(grupos)
        assertEquals(2, lista.size)
        assertEquals("El pentateuco", lista[0].group)
        assertEquals(
            listOf("Génesis", "Éxodo", "Levítico", "Números", "Deuteronomio"),
            lista[0].names,
        )
        assertTrue(lista[0].summary.startsWith("Dios creó"))
        // Sin lista en negrita, el libro es el propio título.
        assertEquals("Hechos de los apóstoles", lista[1].group)
        assertEquals(listOf("Hechos de los apóstoles"), lista[1].names)
    }

    // ── Los «Datos interesantes» ──

    @Test
    fun `los datos interesantes son los puntos tras el titulo`() {
        val html = """
            <h2>Resumen</h2><ul><li>Esto no.</li></ul>
            <h2>Datos interesantes</h2>
            <ul><li>Se escribió en el <em>desierto</em>.</li><li>Abarca 2.369 años.</li></ul>
        """.trimIndent()
        assertEquals(
            listOf("Se escribió en el desierto.", "Abarca 2.369 años."),
            InfoLibros.parseDatos(html),
        )
    }

    @Test
    fun `sin seccion de datos no hay datos`() =
        assertEquals(emptyList<String>(), InfoLibros.parseDatos("<h2>Solo un vídeo</h2>"))

    // ── Limpieza de texto ──

    @Test
    fun `htmlToText limpia entidades y espacios`() =
        assertEquals(
            "“En el principio” & más",
            InfoLibros.htmlToText("<em>&#8220;En el principio&#8221;</em>&nbsp; &amp;  más"),
        )

    @Test
    fun `normalizar quita tildes y mayusculas`() =
        assertEquals("exodo", InfoLibros.normalizeBookName("Éxodo"))
}
