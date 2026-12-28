package es.frank.jwtablet

import es.frank.jwtablet.data.ListaDeNotas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ListaDeNotasTest {
    @Test
    fun `lo guardado se lee igual, con comillas, saltos y acentos`() {
        val notas = listOf("La «marca» en la frente", "Dos\nlíneas, y \"comillas\"", "[3]")
        assertEquals(notas, ListaDeNotas.leer(ListaDeNotas.escribir(notas), null))
    }

    @Test
    fun `el comentario único de versiones anteriores no se pierde`() {
        assertEquals(listOf("Mi nota"), ListaDeNotas.leer(null, "Mi nota"))
    }

    @Test
    fun `las notas vacías se descartan y sin notas no se guarda nada`() {
        assertEquals(listOf("a"), ListaDeNotas.leer(ListaDeNotas.escribir(listOf(" a ", "  ")), null))
        assertNull(ListaDeNotas.escribir(listOf("", " ")))
        assertEquals(emptyList<String>(), ListaDeNotas.leer(null, null))
    }
}
