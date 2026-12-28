package es.frank.jwtablet

import es.frank.jwtablet.data.Actualizador
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.HttpResult
import es.frank.jwtablet.plataforma.PreferenciasArchivoWindows
import es.frank.jwtablet.plataforma.RutasWindows
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

class PlataformaWindowsTest {

    @get:Rule
    val temporal = TemporaryFolder()

    @Test
    fun `rutas Windows usan APPDATA y LOCALAPPDATA con respaldo a user_home`() {
        val home = temporal.newFolder("user-home").absolutePath
        val roaming = temporal.newFolder("Roaming").absolutePath
        val local = temporal.newFolder("Local").absolutePath

        val rutas = RutasWindows(
            nombreApp = "jw-app",
            homeUsuario = home,
            leerEntorno = { clave ->
                when (clave) {
                    "APPDATA" -> roaming
                    "LOCALAPPDATA" -> local
                    else -> null
                }
            },
        )

        assertEquals(File(roaming, "jw-app"), rutas.carpetaConfig)
        assertEquals(File(File(local, "jw-app"), "data"), rutas.carpetaDatos)
        assertEquals(File(File(local, "jw-app"), "cache"), rutas.carpetaCache)
        assertTrue(rutas.espacioLibreBytes(rutas.carpetaDatos) > 0L)

        val rutasRespaldo = RutasWindows(
            nombreApp = "jw-app",
            homeUsuario = home,
            leerEntorno = { null },
        )
        assertEquals(File("$home/AppData/Roaming/jw-app"), rutasRespaldo.carpetaConfig)
        assertEquals(File("$home/AppData/Local/jw-app/data"), rutasRespaldo.carpetaDatos)
        assertEquals(File("$home/AppData/Local/jw-app/cache"), rutasRespaldo.carpetaCache)
    }

    @Test
    fun `preferencias Windows persisten atomicamente y emiten cambio de idioma`() {
        val archivo = File(temporal.newFolder("cfg"), "ajustes.properties")
        val prefs = PreferenciasArchivoWindows(archivo)

        assertEquals("es", prefs.idiomaObservado.value)
        prefs.guardarTexto("idioma_simbolo", "en")
        prefs.guardarFlotante("letra", 21.0f)
        prefs.guardarConjunto("favoritos", setOf("40005003", "19023001"))

        assertEquals("en", prefs.idiomaObservado.value)

        val recargadas = PreferenciasArchivoWindows(archivo)
        assertEquals("en", recargadas.idiomaObservado.value)
        assertEquals(21.0f, recargadas.leerFlotante("letra", 20f), 0.001f)
        assertEquals(setOf("40005003", "19023001"), recargadas.leerConjunto("favoritos"))
    }

    @Test
    fun `Api getCached guarda en disco y sirve copia local si cae la red`() = runBlocking {
        val raiz = temporal.newFolder("entorno")
        val rutas = RutasWindows(
            homeUsuario = raiz.absolutePath,
            leerEntorno = { null },
        )
        val prefs = PreferenciasArchivoWindows(File(rutas.carpetaConfig, "ajustes.properties"))
        val llamadas = AtomicInteger(0)
        var fallarRed = false

        val api = Api(
            rutas = rutas,
            preferencias = prefs,
            transporteHttp = { url ->
                llamadas.incrementAndGet()
                if (fallarRed) HttpResult(url, 0, 5, "", error = "sin red")
                else HttpResult(url, 200, 10, """{"data":{"ok":true}}""")
            },
        ).apply {
            modoIntegrado = false
            baseUrl = "http://127.0.0.1:3000"
        }

        val r1 = api.getCached("/api/v1/bible/es/books", Api.DIA)
        assertTrue(r1.ok)
        assertEquals(1, llamadas.get())

        val r2 = api.getCached("/api/v1/bible/es/books", Api.DIA)
        assertTrue(r2.ok)
        assertEquals(1, llamadas.get())

        fallarRed = true
        val r3 = api.getCached("/api/v1/bible/es/books", -1L)
        assertTrue(r3.ok)
        assertEquals("""{"data":{"ok":true}}""", r3.body)
    }

    @Test
    fun `comparacion semantica de versiones en Actualizador`() {
        assertTrue(Actualizador.esMasNueva("0.6.21", "0.6.20"))
        assertFalse(Actualizador.esMasNueva("0.6.20", "0.6.20"))
        assertFalse(Actualizador.esMasNueva("0.6.9", "0.6.20"))
    }
}
