package es.frank.jwtablet

import es.frank.jwtablet.data.FechaDeEntrada
import es.frank.jwtablet.data.CitasEnTexto
import es.frank.jwtablet.data.WolEntry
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

    @Test
    fun `las revistas quincenales encuentran su portada en los tres idiomas`() {
        fun numero(etiqueta: String) = Portadas.publicacion(etiqueta)
        assertEquals(Portadas.Publicacion("w", "20120115"), numero("w12 15/1 10 párr. 3"))
        assertEquals(Portadas.Publicacion("w", "20120115"), numero("w12 1/15 10 par. 3"))
        assertEquals(Portadas.Publicacion("wp", "20130501"), numero("w13 1/5 4"))
        assertEquals(Portadas.Publicacion("wp", "20130501"), numero("w13 5/1 4"))
    }

    @Test
    fun `una entrada de la Biblioteca sin portada la busca por su simbolo o su fecha`() {
        fun de(titulo: String, icono: String, ruta: String) = Portadas.deEntrada(WolEntry(title = titulo, icon = icono, path = ruta))
        val revistas = "/es/wol/library/r4/lp-s/biblioteca/la-atalaya/la-atalaya-"
        assertEquals("rs", de("Razonamiento (rs)", "bk", "/es/wol/publication/r4/lp-s/rs")?.simbolo)
        assertEquals("yp1", de("Los jóvenes preguntan (vol. 1) (yp1)", "bk", "/x")?.simbolo)
        assertEquals("S-38", de("S-038 Instrucciones", "manual", "/es/wol/publication/r4/lp-s/S-38")?.simbolo)
        assertEquals(Portadas.Publicacion("wp", "20120101"), de("1 de enero", "w", revistas + "2012/edición-para-el-público/1-de-enero"))
        assertEquals(Portadas.Publicacion("w", "20120615"), de("June 15", "w", revistas + "2012/study-edition/june-15"))
        assertEquals(Portadas.Publicacion("ws", "20130115"), de("15 de enero", "w", revistas + "2013/edición-en-lenguaje-sencillo/15-de-enero"))
        assertEquals(Portadas.Publicacion("w", "201702"), de("febrero", "w", revistas + "2017/edición-de-estudio/febrero"))
        assertEquals(Portadas.Publicacion("wp", "201702"), de("Núm. 2", "w", revistas + "2017/edición-para-el-público/núm-2"))
        assertEquals(Portadas.Publicacion("g", "201201"), de("enero", "g", "/es/wol/library/r4/lp-s/biblioteca/despertad/despertad-2012/enero"))
        // De estas no hay, y no se piden: carpetas, revistas de antes de 2011, anuarios viejos.
        assertNull(de("La Atalaya 2012", "w", revistas + "2012"))
        assertNull(de("1 de enero", "w", revistas + "2005/1-de-enero"))
        assertNull(de("Anuario 1980 (yb80)", "yb", "/x"))
        assertNull(de("Anuarios", "yb", "/es/wol/library/r4/lp-s/biblioteca/libros/anuarios"))
    }

    @Test
    fun `primero la portada de la pagina y despues las de jw_org`() {
        val e = WolEntry(title = "Organizados (od)", icon = "bk", image = "https://wol/thumbnail")
        val todas = Portadas.direcciones(e, "S").map { it.substringAfterLast('/') }
        assertEquals(listOf("thumbnail", "od_univ_xs.jpg", "od_S_xs.jpg"), todas)
    }

    @Test
    fun `una cita se escribe con el nombre del libro entero`() {
        val indice = mapOf("luc" to (42 to 24), "1 cor" to (46 to 16), "1sa" to (9 to 31), "jud" to (65 to 1), "sal" to (19 to 150))
        val nombres = mapOf(42 to "Lucas", 46 to "1 Corintios", 9 to "1 Samuel", 65 to "Judas", 19 to "Salmo")
        fun entera(cita: String) = CitasEnTexto.entera(cita, indice, nombres)
        assertEquals("Lucas 15:22-24", entera("Luc. 15:22-24"))
        assertEquals("1 Corintios 6:18, 19", entera("1 Cor. 6:18, 19"))
        assertEquals("1 Samuel 2:3", entera("1Sa 2:3"))
        assertEquals("Judas 20", entera("Jud. 20"))
        assertEquals("Salmo 83:18", entera("Sal. 83:18"))
        assertNull(entera("versículo 21"))
        assertNull(entera("40, 41"))
    }

    @Test
    fun `la semana se dice sin el anio en los tres idiomas`() {
        assertEquals("28 de diciembre a 3 de enero", FechaDeEntrada.sinAnio("28 de diciembre de 2026 a 3 de enero de 2027"))
        assertEquals("December 28–January 3", FechaDeEntrada.sinAnio("December 28, 2026–January 3, 2027"))
        assertEquals("28 de desembre a 3 de gener", FechaDeEntrada.sinAnio("28 de desembre de 2026 a 3 de gener del 2027"))
        assertEquals("21-27 de diciembre", FechaDeEntrada.sinAnio("21-27 de diciembre"))
    }
}
