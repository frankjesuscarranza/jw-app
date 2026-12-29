package es.frank.jwtablet.integracion

import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.DescargadorBiblia
import es.frank.jwtablet.data.TextosDeReunion
import es.frank.jwtablet.data.VersiculosCitados
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** El texto de las citas y la descarga de la Biblia, de la petición a lo que se enseña. */
class CitasYDescargaTest {
    @get:Rule
    val temporal = TemporaryFolder()

    private val biblia = "http://servidor.prueba:3000/api/v1"
    private lateinit var entorno: EntornoDePrueba
    private lateinit var api: Api

    @Before
    fun preparar() {
        RedDeMentira.empezar()
        entorno = EntornoDePrueba(temporal.root)
        api = entorno.api.apply {
            modoIntegrado = false
            baseUrl = "http://servidor.prueba:3000"
        }
    }

    private fun capitulo(n: Int, versiculos: Int = 6) = (1..versiculos).joinToString(",", """{"verses":[""", "]}") {
        """{"verseNumber":$it,"content":"<sup class=\"verseNum\">$it </sup>Texto $n:$it"}"""
    }

    private fun cita(etiqueta: String, capitulo: Int, versiculo: Int) =
        TextosDeReunion.citadoEn(etiqueta, 26, capitulo, versiculo)

    // ── Los textos citados ──

    @Test
    fun `varias citas del mismo capitulo lo piden una sola vez`() = runBlocking {
        RedDeMentira.responde("$biblia/bible/es/26/9", """{"data":${capitulo(9)}}""")
        val versiculos = VersiculosCitados(api, this)
        val textos = listOf(cita("Eze 9:4", 9, 4), cita("Eze 9:5, 6", 9, 5), cita("Eze 9:1", 9, 1))
            .map { async { versiculos.traer(it) } }.awaitAll()
        assertEquals(listOf("Texto 9:4"), textos[0]!!.versos.map { it.texto })
        assertEquals(listOf(5, 6), textos[1]!!.versos.map { it.numero })
        assertEquals(1, RedDeMentira.pedidas.size)
        assertNotNull(versiculos.yaListo(cita("Eze 9:2", 9, 2)))
    }

    @Test
    fun `si no hay conexion no sale nada, y al volver si`() = runBlocking {
        RedDeMentira.responde("$biblia/bible/es/26/9", """{"data":${capitulo(9)}}""")
        val versiculos = VersiculosCitados(api, this)
        RedDeMentira.cortada = true
        assertNull(versiculos.traer(cita("Eze 9:4", 9, 4)))
        RedDeMentira.cortada = false
        assertNotNull(versiculos.traer(cita("Eze 9:4", 9, 4)))
    }

    @Test
    fun `al cambiar el idioma de la Biblia el texto es otro`() = runBlocking {
        RedDeMentira.responde("$biblia/bible/es/26/9", """{"data":${capitulo(9)}}""")
        RedDeMentira.responde("$biblia/bible/en/26/9", """{"data":${capitulo(9).replace("Texto", "Text")}}""")
        val versiculos = VersiculosCitados(api, this)
        versiculos.traer(cita("Eze 9:4", 9, 4))
        api.cambiarIdiomaBiblia("en")
        assertEquals("Text 9:4", versiculos.traer(cita("Eze 9:4", 9, 4))!!.versos.single().texto)
    }

    // ── La descarga de la Biblia ──

    private fun libros() = RedDeMentira.responde(
        "$biblia/bible/es/books",
        """{"data":{"31":{"chapterCount":"1","standardName":"Abdías"},"37":{"chapterCount":"2","standardName":"Ageo"}}}""",
    )

    private fun descargar(): DescargadorBiblia.Progreso = runBlocking {
        withTimeout(30_000) {
            // Lo que quedara de la prueba anterior: el descargador es uno para toda la app.
            while (DescargadorBiblia.progreso.value != null) {
                DescargadorBiblia.despedir()
                delay(5)
            }
            entorno.descargarBiblia("es")
            DescargadorBiblia.progreso.first { it != null && (it.terminada || it.error != null) }!!
        }
    }

    @Test
    fun `la Biblia se baja en una peticion y se lee sin conexion`() {
        libros()
        RedDeMentira.responde(
            "$biblia/bible-all/es",
            """
            {"books":{"31":1,"37":2}}
            {"book":31,"chapter":1,"data":${capitulo(1)}}
            {"book":37,"chapter":1,"data":${capitulo(1)}}
            {"book":37,"chapter":2,"data":${capitulo(2)}}
            {"book":37,"info":{"book":37}}
            """.trimIndent(),
        )
        assertTrue(descargar().terminada)
        assertTrue(entorno.bibliaCompleta("es"))
        assertEquals(2, RedDeMentira.pedidas.size)

        RedDeMentira.cortada = true
        runBlocking { assertTrue("Texto 2:3" in entorno.arrancar().getCached("/api/v1/bible/es/37/2", Api.DIA).body) }
    }

    @Test
    fun `si se corta a medias, baja libro a libro`() {
        libros()
        RedDeMentira.responde("$biblia/bible-all/es", """{"book":31,"chapter":1,"data":${capitulo(1)}}""")
        RedDeMentira.responde("$biblia/bible-pack/es/31", """{"data":{"chapters":{"1":${capitulo(1)}}}}""")
        RedDeMentira.responde("$biblia/bible-pack/es/37", """{"data":{"chapters":{"1":${capitulo(1)},"2":${capitulo(2)}}}}""")
        assertTrue(descargar().terminada)
        assertTrue(entorno.bibliaCompleta("es"))
    }

    @Test
    fun `un libro que falla se avisa y la Biblia no queda como completa`() {
        libros()
        RedDeMentira.responde("$biblia/bible-all/es", "", codigo = 404)
        RedDeMentira.responde("$biblia/bible-pack/es/31", """{"data":{"chapters":{"1":${capitulo(1)}}}}""")
        // A Ageo le falta un capítulo.
        RedDeMentira.responde("$biblia/bible-pack/es/37", """{"data":{"chapters":{"1":${capitulo(1)}}}}""")
        assertNotNull(descargar().error)
        assertFalse(entorno.bibliaCompleta("es"))
    }
}
