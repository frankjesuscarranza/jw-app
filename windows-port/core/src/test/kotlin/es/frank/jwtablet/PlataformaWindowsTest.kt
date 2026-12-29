package es.frank.jwtablet

import es.frank.jwtablet.plataforma.PreferenciasArchivoWindows
import es.frank.jwtablet.plataforma.RutasWindows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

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
}
