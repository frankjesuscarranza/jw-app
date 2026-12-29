package es.frank.jwtablet.citas

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import es.frank.jwtablet.plataforma.EntornoPlataforma
import es.frank.jwtablet.plataforma.IntegracionWindows
import es.frank.jwtablet.plataforma.PreferenciasArchivoWindows
import es.frank.jwtablet.plataforma.RutasWindows
import es.frank.jwtablet.ui.LocalEntorno
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** La burbuja en una pantalla de verdad (sin ventana): con el puntero y con el dedo. */
@OptIn(ExperimentalTestApi::class)
class BurbujaTest {
    @get:Rule
    val temporal = TemporaryFolder()

    private var abiertos = 0
    private val escrito = LoCitado.Escrito("El título", "Lo que dice la cita")

    private fun enPantalla(prueba: ComposeUiTest.() -> Unit) = runComposeUiTest {
        val rutas = RutasWindows(homeUsuario = temporal.root.absolutePath, leerEntorno = { null })
        val entorno = EntornoPlataforma(
            rutas, PreferenciasArchivoWindows(File(rutas.carpetaConfig, "ajustes.properties")), IntegracionWindows(),
        )
        val enlazado = buildAnnotatedString {
            withLink(LinkAnnotation.Clickable("cita") { abiertos++ }) { append("Eze 9:4") }
        }
        setContent {
            CompositionLocalProvider(LocalEntorno provides entorno) {
                ConBurbuja {
                    Column(Modifier.padding(top = 300.dp)) {
                        TextoConBurbuja(enlazado, TextStyle.Default, citaDe = { _, _ -> escrito })
                        Text("Otra cosa")
                    }
                }
            }
        }
        prueba()
    }

    private fun ComposeUiTest.seVe() = onAllNodesWithText("Lo que dice la cita").fetchSemanticsNodes().isNotEmpty()

    @Test
    fun `sale al dejar el puntero encima y se va al apartarlo`() = enPantalla {
        onNodeWithText("Eze 9:4").performMouseInput { moveTo(center) }
        waitUntil { seVe() }
        onNodeWithText("Otra cosa").performMouseInput { moveTo(center) }
        waitUntil { !seVe() }
        assertEquals(0, abiertos)
    }

    @Test
    fun `sale al mantener pulsado y soltar no abre la cita`() = enPantalla {
        onNodeWithText("Eze 9:4").performTouchInput { down(center) }
        waitUntil { seVe() }
        onNodeWithText("Eze 9:4").performTouchInput { up() }
        waitUntil { !seVe() }
        assertEquals(0, abiertos)
    }

    @Test
    fun `un toque corto abre la cita, sin burbuja`() = enPantalla {
        onNodeWithText("Eze 9:4").performTouchInput {
            down(center)
            up()
        }
        waitForIdle()
        assertEquals(1, abiertos)
        assertEquals(false, seVe())
    }
}
