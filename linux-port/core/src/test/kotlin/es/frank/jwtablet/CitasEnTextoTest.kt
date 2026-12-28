package es.frank.jwtablet

import es.frank.jwtablet.data.CitasEnTexto
import es.frank.jwtablet.data.LibroParaCitas
import es.frank.jwtablet.data.TextoDiarioEpub
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CitasEnTextoTest {

    private val indice = TextoDiarioEpub.indiceDeLibros(
        listOf(
            LibroParaCitas(48, listOf("Eze.", "Ezequiel"), 26),
            LibroParaCitas(16, listOf("1 Cor.", "1 Corintios"), 46),
            LibroParaCitas(28, listOf("Hech.", "Hechos"), 44),
            LibroParaCitas(1, listOf("Jud.", "Judas"), 65),
        ),
    )

    @Test
    fun `detecta las citas escritas y las traduce a libro capitulo y versiculo`() {
        val texto = "Recibieron una marca que los protegió (Eze 9:4; rr 173 párr. 6)."
        val citas = CitasEnTexto.detectar(texto, indice)
        assertEquals(1, citas.size)
        val cita = citas.single()
        assertEquals("Eze 9:4", texto.substring(cita.inicio, cita.fin))
        assertEquals(26, cita.libro)
        assertEquals(9, cita.capitulo)
        assertEquals(4, cita.versiculo)
    }

    @Test
    fun `entiende abreviaturas con punto, mayusculas y listas de versiculos`() {
        val citas = CitasEnTexto.detectar("“Examinaban las Escrituras” (HECH. 17:10, 11).", indice)
        assertEquals(1, citas.size)
        assertEquals(44 to (17 to 10), Triple(citas[0].libro, citas[0].capitulo, citas[0].versiculo).let { it.first to (it.second to it.third) })

        val tema = CitasEnTexto.detectar("Basado en 1 Cor. 6:18.", indice)
        assertEquals(46, tema.single().libro)

        // En los libros de un solo capítulo el número es el versículo.
        val judas = CitasEnTexto.detectar("Oren con espíritu santo (Jud. 20).", indice)
        assertEquals(1, judas.single().capitulo)
        assertEquals(20, judas.single().versiculo)
    }

    @Test
    fun `no confunde numeros de publicaciones ni canciones con citas`() {
        val texto = "Canción 119 y oración | w25.08 31 párrs. 1, 2, 6 | it “Cronología” párr. 104 | lección 5"
        assertTrue(CitasEnTexto.detectar(texto, indice).isEmpty())
    }

    @Test
    fun `una lectura de capitulos enteros tambien es tocable`() {
        val citas = CitasEnTexto.detectar("EZEQUIEL 9, 10", indice)
        assertEquals(1, citas.size)
        assertEquals(9, citas.single().capitulo)
        assertEquals(1, citas.single().versiculo)
    }
}
