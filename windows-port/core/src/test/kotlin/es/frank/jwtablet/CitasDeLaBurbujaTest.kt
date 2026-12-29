package es.frank.jwtablet

import es.frank.jwtablet.data.MeetingRef
import es.frank.jwtablet.data.Portadas
import es.frank.jwtablet.data.TextosDeReunion
import es.frank.jwtablet.data.Tramo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CitasDeLaBurbujaTest {

    @Test
    fun `una cita abreviada son versiculos de su capitulo`() {
        fun tramos(escrito: String, capitulo: Int, versiculo: Int) =
            TextosDeReunion.citadoEn(escrito, 44, capitulo, versiculo).tramos
        assertEquals(listOf(Tramo(2, 40, 41)), tramos("40, 41", 2, 40))
        assertEquals(listOf(Tramo(2, 21, 21)), tramos("versículo 21", 2, 21))
        assertEquals(listOf(Tramo(9, 9, 13)), tramos("9:9-13", 9, 9))
        assertEquals(listOf(Tramo(2, 38, 38)), tramos("Hech. 2:38", 2, 38))
        // Si lo escrito no cuadra con el destino, manda el destino.
        assertEquals(listOf(Tramo(3, 4, 4)), tramos("véase el recuadro 7", 3, 4))
    }

    @Test
    fun `el pasaje abreviado se nombra entero`() {
        val indice = mapOf("hech" to (44 to 28), "hechos" to (44 to 28), "1 corintios" to (46 to 16))
        fun nombre(escrito: String, libro: Int, c: Int, v: Int) =
            TextosDeReunion.nombrar(TextosDeReunion.citadoEn(escrito, libro, c, v), indice)
        assertEquals("Hechos 2:40, 41", nombre("40, 41", 44, 2, 40))
        assertEquals("Hechos 9:9-13", nombre("9:9-13", 44, 9, 9))
        assertEquals("1 Corintios 6:18", nombre("versículo 18", 46, 6, 18))
        assertNull(nombre("1", 1, 1, 1))
    }

    @Test
    fun `las publicaciones nombradas en el parrafo se localizan`() {
        val texto = "La marca los protegió (Eze 9:4; rr 173 párr. 6)."
        val rr = MeetingRef("rr 173 párr. 6;", "/a")
        val otra = MeetingRef("w25.08 31", "/b")
        val (donde, ref) = TextosDeReunion.nombradas(texto, listOf(otra, rr), emptyList()).single()
        assertEquals("rr 173 párr. 6", texto.substring(donde))
        assertEquals(rr, ref)
    }

    @Test
    fun `cada cita encuentra su portada`() {
        fun primera(etiqueta: String, nombre: String = "") =
            Portadas.direcciones(Portadas.publicacion(etiqueta, nombre), "S").firstOrNull()?.substringAfter("/img/p/")
        assertEquals("rr/S/pt/rr_S_xs.jpg", primera("rr 173 párr. 6"))
        assertEquals("w/202508/S/pt/w_S_202508_xs.jpg", primera("w25.08 31 párrs. 1, 2, 6"))
        assertEquals("it/S/pt/it_S_xs.jpg", primera("it “Cronología” párr. 104"))
        assertEquals("lfb/S/pt/lfb_S_xs.jpg", primera("lección 57", "Lecciones que aprendo de la Biblia"))
        assertEquals("w/202511/S/pt/w_S_202511_xs.jpg", primera("Cómo mantener la alegría", "La Atalaya (estudio) 2025 | noviembre"))
        // De las revistas antiguas no hay portada: ni se pide.
        assertNull(primera("w07 15/3 10 párr. 3", "La Atalaya 2007 | 15 de marzo"))
        assertEquals("w", Portadas.publicacion("w07 15/3 10 párr. 3")?.simbolo)
        assertEquals("sjj", Portadas.publicacion("Canción 119", "Cantemos con gozo a Jehová")?.simbolo)
        assertNull(Portadas.publicacion("Canción 119"))
    }

    @Test
    fun `una portada que falla deja paso a la siguiente`() {
        val dos = Portadas.direcciones(Portadas.publicacion("zzz 1"), "S")
        assertEquals(2, dos.size)
        Portadas.haFallado(dos[0])
        assertEquals(dos[1], Portadas.elegir(dos))
        Portadas.haFallado(dos[1])
        assertTrue(Portadas.elegir(dos) == null)
    }
}
