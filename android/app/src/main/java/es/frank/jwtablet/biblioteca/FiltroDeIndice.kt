package es.frank.jwtablet.biblioteca

import es.frank.jwtablet.ui.EnPapel
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import es.frank.jwtablet.R
import es.frank.jwtablet.data.Orden
import es.frank.jwtablet.data.WolEntry
import es.frank.jwtablet.ui.T
import kotlinx.coroutines.flow.drop

/**
 * El filtro de un índice y, al lado, el orden en que se ve. El botón atrás borra primero lo
 * escrito. En el PC es otro archivo con el mismo nombre: allí se maneja con el teclado.
 */
@Composable
internal fun RowScope.FiltroDeIndice(
    vm: BibliotecaViewModel,
    pagina: Pagina,
    /** Lo que se está viendo; en el PC, Intro abre la primera. */
    @Suppress("UNUSED_PARAMETER") entradas: List<WolEntry>,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val foco = LocalFocusManager.current
    BackHandler(enabled = pagina.filtro.isNotEmpty()) { pagina.campoDeFiltro.clearText() }
    // Al cambiar lo escrito, la lista se enseña desde arriba; al volver a ella, no se toca.
    LaunchedEffect(pagina) {
        snapshotFlow { pagina.filtro }.drop(1).collect { pagina.rejilla.requestScrollToItem(0) }
    }

    Row(
        modifier
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(scheme.surfaceContainerLow)
            .padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(R.drawable.ic_buscar),
            contentDescription = null,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            state = pagina.campoDeFiltro,
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
            cursorBrush = SolidColor(scheme.primary),
            // La lista ya está filtrada al escribir: «Buscar» solo recoge el teclado.
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
            onKeyboardAction = { foco.clearFocus() },
            modifier = Modifier.weight(1f).semantics { contentDescription = T.buscar },
            decorator = { campo ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (pagina.filtro.isEmpty()) {
                        Text(
                            T.buscar,
                            style = MaterialTheme.typography.bodyLarge,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    campo()
                }
            },
        )
        if (pagina.filtro.isEmpty()) {
            Spacer(Modifier.width(14.dp))
        } else {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { pagina.campoDeFiltro.clearText() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_cerrar),
                    contentDescription = T.borrarBusqueda,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
    val orden = pagina.filtroDeBiblioteca ?: return
    if (orden.ordenes.size > 1) {
        Spacer(Modifier.width(8.dp))
        MenuDeOrden(orden.ordenes, pagina.orden ?: orden.ordenPropio) { vm.ordenar(pagina, it) }
    }
}

/** El orden que se está viendo; al tocarlo se elige otro de los que tienen sentido en la lista. */
@Composable
private fun MenuDeOrden(ordenes: List<Orden>, actual: Orden, onElegir: (Orden) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var abierto by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .height(44.dp)
                .clip(RoundedCornerShape(50))
                .background(scheme.surfaceContainerLow)
                .clickable(onClickLabel = T.ordenar) { abierto = true }
                .padding(start = 18.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                T.orden(actual),
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
            )
            Icon(
                painterResource(R.drawable.ic_desplegar),
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp).size(18.dp),
            )
        }
        EnPapel {
            DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
                ordenes.forEach { orden ->
                    DropdownMenuItem(
                        text = { Text(T.orden(orden)) },
                        trailingIcon = if (orden != actual) null else {
                            { Icon(painterResource(R.drawable.ic_hecho), contentDescription = null, Modifier.size(18.dp)) }
                        },
                        onClick = {
                            abierto = false
                            onElegir(orden)
                        },
                    )
                }
            }
        }
    }
}
