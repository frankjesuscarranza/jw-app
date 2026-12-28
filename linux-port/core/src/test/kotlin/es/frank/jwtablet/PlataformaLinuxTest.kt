package es.frank.jwtablet

import es.frank.jwtablet.data.Actualizador
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.HttpResult
import es.frank.jwtablet.plataforma.PreferenciasArchivoLinux
import es.frank.jwtablet.plataforma.RutasLinux
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.runBlocking

class PlataformaLinuxTest {

    @get:Rule
    val temporal = TemporaryFolder()

    @Test
    fun `rutas XDG respetan variables absolutas e ignoran relativas`() {
        val home = temporal.newFolder("home-orbit").absolutePath
        val xdgCustom = temporal.newFolder("xdg-custom").absolutePath

        val rutas = RutasLinux(
            nombreApp = "jw-app",
            homeUsuario = home,
            leerEntorno = { clave ->
                when (clave) {
                    "XDG_CONFIG_HOME" -> "$xdgCustom/config"
                    "XDG_DATA_HOME" -> "ruta/relativa/invalida"
                    else -> null
                }
            },
        )

        assertEquals(File("$xdgCustom/config/jw-app"), rutas.carpetaConfig)
        assertEquals(File("$home/.local/share/jw-app"), rutas.carpetaDatos)
        assertEquals(File("$home/.cache/jw-app"), rutas.carpetaCache)
        assertTrue(rutas.espacioLibreBytes(rutas.carpetaDatos) > 0L)
    }

    @Test
    fun `preferencias Linux persisten atomicamente y emiten cambio de idioma`() {
        val archivo = File(temporal.newFolder("cfg"), "ajustes.properties")
        val prefs = PreferenciasArchivoLinux(archivo)

        assertEquals("es", prefs.idiomaObservado.value)
        prefs.guardarTexto("idioma_simbolo", "cat")
        prefs.guardarFlotante("letra", 22.5f)
        prefs.guardarConjunto("favoritos", setOf("40005003", "19023001"))

        assertEquals("cat", prefs.idiomaObservado.value)

        // Nueva instancia releyendo de disco
        val recargadas = PreferenciasArchivoLinux(archivo)
        assertEquals("cat", recargadas.idiomaObservado.value)
        assertEquals(22.5f, recargadas.leerFlotante("letra", 20f), 0.001f)
        assertEquals(setOf("40005003", "19023001"), recargadas.leerConjunto("favoritos"))
    }

    @Test
    fun `Api getCached guarda en disco y sirve copia local si cae la red`() = runBlocking {
        val raiz = temporal.newFolder("entorno")
        val rutas = RutasLinux(
            homeUsuario = raiz.absolutePath,
            leerEntorno = { null },
        )
        val prefs = PreferenciasArchivoLinux(File(rutas.carpetaConfig, "ajustes.properties"))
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

        // Segunda lectura dentro de la ventana de caché: no toca la red
        val r2 = api.getCached("/api/v1/bible/es/books", Api.DIA)
        assertTrue(r2.ok)
        assertEquals(1, llamadas.get())

        // Si caduca la caché pero la red está caída, devuelve la copia guardada en disco
        fallarRed = true
        val r3 = api.getCached("/api/v1/bible/es/books", -1L)
        assertTrue(r3.ok)
        assertEquals("""{"data":{"ok":true}}""", r3.body)
    }

    @Test
    fun `comparacion semantica de versiones en Actualizador`() {
        assertTrue(Actualizador.esMasNueva("0.6.21", "0.6.20"))
        assertTrue(Actualizador.esMasNueva("0.7.0", "0.6.99"))
        assertTrue(Actualizador.esMasNueva("1.0.0", "0.9.9"))
        assertFalse(Actualizador.esMasNueva("0.6.20", "0.6.20"))
        assertFalse(Actualizador.esMasNueva("0.6.9", "0.6.20"))
    }
}
