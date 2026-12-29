package es.frank.jwtablet

import es.frank.jwtablet.plataforma.PreferenciasArchivoLinux
import es.frank.jwtablet.plataforma.RutasLinux
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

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
}
