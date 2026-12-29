package es.frank.jwtablet

import es.frank.jwtablet.data.BibliotecaWol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** El HTML de estos tests es inventado, con la forma del de wol.jw.org: aquí no se guarda contenido. */
class BibliotecaWolTest {

    private fun tarjeta(ruta: String, linea1: String, linea2: String = "", icono: String = "bk", imagen: String = "") = """
        <li class="row card" role="presentation">
        <a href="$ruta" class="jwac showRuby cardContainer lnk">
        <div class="cardThumbnail "><img class="cardThumbnailImage jwf-jw-icons-all jwi-x jwi-x
            jwf-jw-icons-all icon-$icono " ${if (imagen.isEmpty()) "" else "src=\"$imagen\""}/></div>
        <div class="cardTitleBlock"><div class="    cardLine1
            ellipsized "><span class="sectionIcon"></span> $linea1 </div>
        <div class="   ${if (linea2.isEmpty()) "hidden" else "cardLine2 ellipsized"} "> $linea2 </div></div>
        <div class="cardTitleDetail">1999</div></a></li>"""

    @Test
    fun `una estanteria da sus publicaciones y salta las Biblias`() {
        val i = BibliotecaWol.indice(
            """<h1><a class="backNav" href="/x"><span class="icon"></span><span class="title">Libros</span></a></h1>
            <ul class="directory navCard">""" +
                tarjeta("/es/wol/library/r4/lp-s/biblioteca/biblias", "Biblias", icono = "bi") +
                tarjeta("/es/wol/library/r4/lp-s/biblioteca/índices", "Índices", icono = "dx") +
                tarjeta("/es/wol/publication/r4/lp-s/ab", "Un libro &amp; otro  (ab)", imagen = "/es/wol/publication/r4/lp-s/ab/thumbnail") +
                tarjeta("/es/wol/binav/r4/lp-s", "Sin sitio en la app") + "</ul>",
            "https://h",
        )
        assertEquals("Libros", i.title)
        assertEquals(listOf("Índices", "Un libro & otro (ab)"), i.entries.map { it.title })
        assertEquals("dx", i.entries[0].icon)
        assertEquals("1999", i.entries[1].detail)
        assertEquals("https://h/es/wol/publication/r4/lp-s/ab/thumbnail", i.entries[1].image)
        assertEquals("indice", i.entries[1].kind)
    }

    @Test
    fun `el indice de una publicacion trae vistas, grupos y capitulos`() {
        val i = BibliotecaWol.indice(
            """<ul class="directory pageList"><li class="viewPage selected"><a href="/es/wol/publication/r4/lp-s/ab/0"><span class="title">SECCIÓN 1</span></a></li>
            <li class="viewPage"><a href="/es/wol/publication/r4/lp-s/ab/9"><span class="title">SECCIÓN 2</span></a></li></ul>
            <li class="group"><div class="title">VACÍO</div></li>
            <li class="group"><div class="title">LECCIONES</div><ul>""" +
                tarjeta("/es/wol/d/r4/lp-s/123", "LECCIÓN 01", "Título") + "</ul></li>" +
                """<li class="gridItem" role="presentation" ><a href="/es/wol/d/r4/lp-s/124"><span class="title">7</span></a></li>""",
        )
        assertEquals(listOf(true, false), i.tabs.map { it.selected })
        assertEquals(listOf("grupo", "documento", "numero"), i.entries.map { it.kind })
        assertEquals("LECCIONES", i.entries[0].title)
        // Las rutas de capítulo van sin idioma: así wol responde en JSON.
        assertEquals("/wol/d/r4/lp-s/123", i.entries[1].path)
        assertEquals("Título", i.entries[1].subtitle)
    }

    @Test
    fun `un capitulo sale por bloques, sin su titulo ni los campos de respuesta`() {
        val b = BibliotecaWol.bloques(
            """<header><p class="contextTtl" data-pid="1"><strong>LECCIÓN 1</strong></p><h1 data-pid="2">Título</h1></header>
            <div class="bodyTxt"><h2 data-pid="3"><strong>Subtítulo</strong></h2>
            <p class="qu" data-pid="4">1. ¿Pregunta?</p>
            <div class="gen-field"><label>Respuesta</label><div><textarea></textarea></div></div>
            <p data-pid="5" title="a > b"><span class="parNum"><strong><sup>1</sup></strong></span> Hola
               <a href="/wol/bc/r4/lp-s/9/0/0" class="b">Mat. 5:3</a>, <a href="/otro">fuera</a>&nbsp;<em>x</em><a class="fn" href="/wol/fn/r4/lp-s/9/0">a</a></p>
            <div class="fn-ref"><p data-pid="6"><a href="#footnotesource1" class="fn-symbol">a</a> Nota.</p></div></div>""",
        )
        assertEquals(listOf("antetitulo", "seccion", "pregunta", "parrafo", "nota"), b.map { it.type })
        assertEquals(5, b[3].pid)
        assertEquals(
            "<b><sup>1</sup></b> Hola <a href=\"/wol/bc/r4/lp-s/9/0/0\">Mat. 5:3</a>, fuera&nbsp;<i>x</i><sup>a</sup>",
            b[3].text,
        )
        assertEquals("<sup>a</sup> Nota.", b[4].text)
    }

    @Test
    fun `listas dentro de listas, recuadros y citas`() {
        val b = BibliotecaWol.bloques(
            """<ol><li><p>Uno</p><ul><li><p>Dentro</p><p>Sigue</p></li></ul></li><li><p>Dos</p></li></ol>
            <ul class="noMarker"><li>Suelto</li></ul>
            <div class="boxSupplement"><aside><div class="boxContent"><h2>Caja</h2><p>Texto</p></div></aside></div>
            <blockquote><p>Cita</p></blockquote>
            <ol class="source"><li><p><span class="txtSrcBullet">4. </span>Con su número</p></li></ol>""",
        )
        assertEquals(listOf("1.", "•", "", "2.", ""), b.take(5).map { it.marker })
        assertEquals(listOf(1, 2, 2, 1, 1), b.take(5).map { it.level })
        assertEquals(listOf(1, 1), b.filter { it.box > 0 }.map { it.box })
        assertEquals("cita", b[7].type)
        assertEquals("4." to "Con su número", b[8].marker to b[8].text)
    }

    @Test
    fun `ilustraciones con su pie y su proporcion, sin los adornos`() {
        val b = BibliotecaWol.bloques(
            """<div class="north_center"><figure><img data-img-small-src="/p.jpg" src="/g.jpg" alt="Alt" width="1200" height="600"/>
            <figcaption><p>El pie</p></figcaption></figure></div>
            <div class="west_left eighth"><figure><img src="/icono.png" width="10" height="10"/></figure></div>""",
            "https://h",
        )
        assertEquals(1, b.size)
        assertEquals("https://h/g.jpg", b[0].image)
        assertEquals("El pie" to "Alt", b[0].caption to b[0].alt)
        assertEquals(2f, b[0].ratio)
    }

    @Test
    fun `las tablas salen por filas, con las celdas vacias en su sitio`() {
        val b = BibliotecaWol.bloques(
            """<table><thead><tr><th><p>A</p></th><th><p>B</p></th></tr></thead>
            <tr><td><p>1</p><p>uno</p></td><td> </td></tr></table>""",
        )
        assertEquals(listOf("cabecera", "fila"), b.map { it.type })
        assertEquals(listOf("1<br>uno", ""), b[1].cells)
    }

    @Test
    fun `los libros antiguos repiten el titulo en el texto y no marcan los subtitulos`() {
        val b = BibliotecaWol.capitulo(
            """<p class="st"><strong>Capítulo 5</strong></p><p class="st"><strong>El título</strong></p>
            <p>Texto.</p><p class="ss"><strong>Un subtítulo</strong></p><p><strong>Negrita</strong> al empezar.</p>""",
            "El título",
        )
        assertEquals(listOf("antetitulo", "parrafo", "apartado", "parrafo"), b.map { it.type })
    }

    @Test
    fun `las canciones van verso a verso`() {
        val b = BibliotecaWol.capitulo(
            """<p class="themeScrp">(Salmo)</p><ol class="source"><li><p class="sl"><span class="txtSrcBullet">1. </span>Un verso</p>
            <p class="sz">otro</p></li></ol>""",
            "Canción", esCancion = true,
        )
        assertEquals(listOf("tema", "verso", "verso"), b.map { it.type })
        assertEquals("1.", b[1].marker)
    }

    @Test
    fun `un html cortado no rompe nada`() {
        assertEquals(listOf("a"), BibliotecaWol.bloques("<p>a</p><p class=\"b").map { it.text })
        assertTrue(BibliotecaWol.bloques("").isEmpty())
        assertTrue(BibliotecaWol.indice("<html></html>").entries.isEmpty())
    }
}
