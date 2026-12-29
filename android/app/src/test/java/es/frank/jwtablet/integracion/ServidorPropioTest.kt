package es.frank.jwtablet.integracion

import es.frank.jwtablet.data.Api
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** La app con un servidor propio: caché en disco, cortes de red y rutas que aún no conoce. */
class ServidorPropioTest {
    @get:Rule
    val temporal = TemporaryFolder()

    private val servidor = "http://servidor.prueba:3000"
    private val libros = "/api/v1/bible/es/books"
    private lateinit var entorno: EntornoDePrueba
    private lateinit var api: Api

    @Before
    fun preparar() {
        RedDeMentira.empezar()
        entorno = EntornoDePrueba(temporal.root)
        api = entorno.api.apply {
            modoIntegrado = false
            baseUrl = "$servidor/ "
        }
    }

    @Test
    fun `lo leido se guarda y sigue abriendose sin conexion`() = runBlocking {
        RedDeMentira.responde(servidor + libros, """{"data":1}""")
        assertTrue(api.getCached(libros, Api.DIA).ok)
        assertTrue(api.getCached(libros, Api.DIA).ok)
        assertEquals(1, RedDeMentira.veces(servidor + libros))

        // Caducado y sin red, tras cerrar la app: vale la copia que hay.
        RedDeMentira.cortada = true
        val r = entorno.arrancar().getCached(libros, -1L)
        assertEquals("""{"data":1}""", r.body)
    }

    @Test
    fun `un corte momentaneo se reintenta una vez`() = runBlocking {
        RedDeMentira.responde(servidor + libros, "{}")
        RedDeMentira.cortes = 1
        assertTrue(api.get(libros).ok)
        assertEquals(2, RedDeMentira.veces(servidor + libros))
    }

    @Test
    fun `un error del servidor no se guarda ni pisa lo guardado`() = runBlocking {
        RedDeMentira.responde(servidor + libros, """{"message":"roto"}""", codigo = 500)
        val fallo = api.getCached(libros, Api.DIA)
        assertFalse(fallo.ok)
        assertTrue(api.describe(fallo), "roto" in api.describe(fallo))

        RedDeMentira.responde(servidor + libros, "bien")
        assertEquals("bien", api.getCached(libros, Api.DIA).body)
        RedDeMentira.responde(servidor + libros, "", codigo = 500)
        assertEquals("bien", api.getCached(libros, -1L).body)
    }

    @Test
    fun `cambiar de modo aprovecha lo ya guardado`() = runBlocking {
        RedDeMentira.responde(servidor + libros, "guardado")
        api.getCached(libros, Api.DIA)
        api.modoIntegrado = true
        assertEquals("guardado", api.getCached(libros, Api.DIA).body)
        assertEquals(1, RedDeMentira.pedidas.size)
    }

    @Test
    fun `si el servidor aun no conoce la Biblioteca, la app la saca de wol`() = runBlocking {
        CasosDePrueba.prepararRed()
        val ruta = "/api/v1/wol-library?langwritten=S&path=&v=1"
        RedDeMentira.responde(servidor + ruta, "", codigo = 404)
        assertTrue(api.get(ruta).ok)

        // Con el resto de rutas un 404 es un 404.
        RedDeMentira.responde(servidor + libros, "", codigo = 404)
        assertEquals(404, api.get(libros).code)
    }
}
