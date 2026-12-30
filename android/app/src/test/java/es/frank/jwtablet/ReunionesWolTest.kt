package es.frank.jwtablet

import es.frank.jwtablet.data.ReunionesWol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * El programa de reuniones parseado del HTML real de la Biblioteca en línea
 * (semana del 21-27 de diciembre de 2026, guardada en resources).
 */
class ReunionesWolTest {

    private fun fixture(nombre: String): String =
        javaClass.classLoader!!.getResourceAsStream(nombre)!!.bufferedReader().readText()

    // ── Preguntas y vídeos ──

    @Test
    fun `las preguntas y el video de un punto se distinguen de sus parrafos`() {
        val punto = ReunionesWol.programa(fixture("wol-mwb.html")).single { it.videos.isNotEmpty() }
        assertEquals("pub-osg_16_VIDEO", punto.videos.single().key)
        assertTrue("VIDEO" in punto.body[punto.videos.single().at])
        assertTrue(punto.questions.isNotEmpty())
        punto.questions.forEach { assertTrue(punto.body[it], punto.body[it].endsWith("?")) }
        assertFalse(punto.videos.single().at in punto.questions)
    }

    @Test
    fun `las perlas son todo preguntas, y un punto normal no tiene ninguna`() {
        val programa = ReunionesWol.programa(fixture("wol-mwb.html"))
        val perlas = programa.first { it.text.startsWith("2.") }
        assertEquals(perlas.body.indices.toList(), perlas.questions)
        assertEquals(emptyList<Int>(), programa.first { it.text.startsWith("3.") }.questions)
    }

    // ── Lo que no es texto corrido del artículo ──

    @Test
    fun `el recuadro va aparte y lo que sigue vuelve al articulo`() {
        val partes = ReunionesWol.articulo(
            """
            <h2>PRIMER APARTADO</h2>
            <p class="sb">Antes del recuadro.</p>
            <div id="tt1" class="boxSupplement x"><aside>
              <h2>Un recuadro</h2><p>Uno.</p><p>Dos.</p>
            </aside></div>
            <p class="sb">Después del recuadro.</p>
            """,
        )
        assertEquals(listOf("seccion", "parrafo", "recuadro", "parrafo"), partes.map { it.type })
        assertEquals("Un recuadro", partes[2].text)
        assertEquals(listOf("Uno.", "Dos."), partes[2].body)
    }

    @Test
    fun `las notas al pie no se toman por parrafos`() {
        val partes = ReunionesWol.articulo(
            """<p class="sb">El texto.</p><div class="groupFootnote"><p>La aclaración.</p></div>""",
        )
        assertEquals(listOf("parrafo", "nota"), partes.map { it.type })
    }

    // ── La página semanal ──

    @Test
    fun `saca los dos documentos de la pagina semanal`() {
        val ids = ReunionesWol.docIds(fixture("wol-meetings.html"))
        assertEquals("202026408" to "2026604", ids)
    }

    @Test
    fun `saca los titulos de las secciones en espanol y en catalan`() {
        val es = ReunionesWol.titulosDeSecciones(fixture("wol-meetings.html"))
        assertEquals("Vida y Ministerio" to "Estudio de La Atalaya", es)
        val cat = ReunionesWol.titulosDeSecciones(fixture("wol-meetings-cat.html"))
        assertEquals("Vida i predicació" to "Estudi de La Torre de Guaita", cat)
    }

    // ── La Guía de actividades (Vida y Ministerio) ──

    @Test
    fun `la lectura semanal sale del encabezado`() {
        assertEquals("EZEQUIEL 7, 8", ReunionesWol.lectura(fixture("wol-mwb.html")))
    }

    @Test
    fun `el programa trae bloques puntos y canciones en orden`() {
        val programa = ReunionesWol.programa(fixture("wol-mwb.html"))

        val primera = programa.first()
        assertEquals("cancion", primera.type)
        assertTrue(primera.text, primera.text.startsWith("Canción 128"))
        assertEquals("1 min.", primera.detail)

        val bloques = programa.filter { it.type == "seccion" }.map { it.text }
        assertEquals(
            listOf("TESOROS DE LA BIBLIA", "SEAMOS MEJORES MAESTROS", "NUESTRA VIDA CRISTIANA"),
            bloques,
        )

        val perlas = programa.first { it.text.startsWith("2.") }
        assertEquals("punto", perlas.type)
        assertEquals("2. Busquemos perlas escondidas", perlas.text)
        assertEquals("10 mins.", perlas.detail)

        // Ningún punto se queda con la duración dentro del texto.
        assertTrue(programa.none { it.text.contains("min.)") })
    }

    @Test
    fun `el programa no arrastra el encabezado ni etiquetas`() {
        val programa = ReunionesWol.programa(fixture("wol-mwb.html"))
        assertTrue(programa.none { it.text.contains("DICIEMBRE") })
        assertTrue(programa.none { it.text.contains("<") })
    }

    @Test
    fun `cada punto trae sus parrafos de desarrollo sin la duracion ni formularios`() {
        val programa = ReunionesWol.programa(fixture("wol-mwb.html"))
        val primero = programa.first { it.text.startsWith("1.") }
        assertTrue(primero.body.toString(), primero.body.any { it.startsWith("Jehová siempre actúa") })
        assertTrue(primero.body.none { it.contains("(10 mins.)") })
        val perlas = programa.first { it.text.startsWith("2.") }
        assertTrue(perlas.body.toString(), perlas.body.any { it.contains("perlas espirituales") })
        assertTrue(programa.filter { it.type == "cancion" }.all { it.body.isEmpty() })
        // La duración no se repite al principio del párrafo («(4 mins.) Eze 8:7-18…»).
        val lectura = programa.first { it.text.startsWith("3.") }
        assertTrue(lectura.body.toString(), lectura.body.none { it.startsWith("(") })
    }

    // ── El estudio de La Atalaya ──

    @Test
    fun `la ficha de la atalaya trae titulo tema y cancion`() {
        val ficha = ReunionesWol.atalaya(
            fixture("wol-w.html"),
            "Los buenos amigos nos ayudan a ser fieles a Jehová",
        )
        assertEquals("Los buenos amigos nos ayudan a ser fieles a Jehová", ficha.title)
        assertTrue(ficha.theme, ficha.theme.contains("ECL. 4:12"))
        assertFalse(ficha.theme.contains("<"))
        assertTrue(ficha.song, ficha.song.startsWith("CANCIÓN 135"))
    }

    @Test
    fun `el articulo entero sale en orden con secciones preguntas y parrafos`() {
        val cuerpo = ReunionesWol.articulo(fixture("wol-w.html"))
        assertEquals("pregunta", cuerpo.first().type)
        assertTrue(cuerpo.first().text, cuerpo.first().text.startsWith("1."))
        assertEquals("parrafo", cuerpo[1].type)
        assertTrue(cuerpo[1].text, cuerpo[1].text.startsWith("LOS siervos de Dios"))
        val secciones = cuerpo.filter { it.type == "seccion" }.map { it.text }
        assertTrue(secciones.toString(), secciones.contains("LOS BUENOS AMIGOS NOS APOYAN PARA RECHAZAR LAS TENTACIONES"))
        // Ni el tema ni la etiqueta TEMA ni restos de HTML.
        assertTrue(cuerpo.none { it.text == "TEMA" })
        assertTrue(cuerpo.none { it.text.contains("ECL. 4:12”") && it.type == "parrafo" && cuerpo.indexOf(it) == 0 })
        assertTrue(cuerpo.none { it.text.contains("<") })
        // Sin el numerito de párrafo pegado al texto.
        assertTrue(cuerpo.none { it.type == "parrafo" && it.text.startsWith("2 Jehová") })
        assertTrue(cuerpo.any { it.text.startsWith("Jehová quiere que tengamos amigos") })
    }

    @Test
    fun `las ilustraciones salen con su pie y el pie deja el cuerpo`() {
        val programa = ReunionesWol.programa(fixture("wol-mwb.html"), "https://wol.jw.org")
        val punto1 = programa.first { it.text.startsWith("1.") }
        assertTrue(punto1.image.startsWith("https://wol.jw.org/wol/mp/"))
        assertTrue(punto1.imageCaption.startsWith("Aprovechamos bien el tiempo"))
        // El pie ya no se cuela como párrafo del punto.
        assertTrue(punto1.body.none { it.startsWith("Aprovechamos bien el tiempo") })

        val articulo = ReunionesWol.articulo(fixture("wol-w.html"), "https://wol.jw.org")
        val imagenes = articulo.filter { it.type == "imagen" }
        assertEquals(3, imagenes.size)
        assertTrue(imagenes.all { it.image.startsWith("https://wol.jw.org/wol/mp/") })
        assertTrue(imagenes.any { it.imageCaption.contains("mira el párrafo 18") })
    }

    @Test
    fun `las citas de publicacion de cada punto salen como referencias tocables`() {
        val programa = ReunionesWol.programa(fixture("wol-mwb.html"), "https://wol.jw.org")
        // «DE CASA EN CASA. (lmd lección 1 punto 4).» → una cita con su ruta /wol/pc/.
        val conLmd = programa.filter { parte -> parte.refs.any { it.label.contains("lmd") } }
        assertTrue(conLmd.isNotEmpty())
        conLmd.flatMap { it.refs }.forEach { ref ->
            assertTrue(ref.path.startsWith("/wol/pc/"))
            assertTrue(ref.label.isNotEmpty())
        }
        val etiquetas = conLmd.flatMap { it.refs }.map { it.label }
        assertTrue(etiquetas.any { it.contains("lección") })
    }

    @Test
    fun `las canciones enlazan con su letra en el cancionero`() {
        val programa = ReunionesWol.programa(fixture("wol-mwb.html"), "https://wol.jw.org")
        val canciones = programa.filter { it.type == "cancion" }
        assertTrue(canciones.isNotEmpty())
        // La primera («Canción 128 y oración…») trae el enlace /wol/pc/ del título.
        val primera = canciones.first()
        assertEquals("Canción 128", primera.refs.single().label)
        assertTrue(primera.refs.single().path.startsWith("/wol/pc/"))

        val estudio = ReunionesWol.atalaya(fixture("wol-w.html"), "Título")
        assertTrue(estudio.songRef != null && estudio.songRef!!.label.startsWith("CANCIÓN 135"))
    }

    @Test
    fun `la figura pegada a la cabecera del bloque la hereda su primer punto`() {
        val programa = ReunionesWol.programa(fixture("wol-mwb.html"), "https://wol.jw.org")
        // En el fixture hay una figura pegada a la cabecera «SEAMOS MEJORES MAESTROS»:
        // debe acabar en el primer punto del bloque, no perderse.
        val indiceSeccion = programa.indexOfFirst { it.type == "seccion" && "MAESTROS" in it.text }
        val primerPunto = programa.drop(indiceSeccion + 1).first { it.type == "punto" }
        assertTrue(primerPunto.image.endsWith("/888"))
        assertTrue(primerPunto.imageCaption.startsWith("Pie heredado"))
        // Y la sección en sí no lleva imagen.
        assertTrue(programa[indiceSeccion].image.isEmpty())
    }
}
