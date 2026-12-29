package es.frank.jwtablet.biblioteca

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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import es.frank.jwtablet.R
import es.frank.jwtablet.data.WolEntry
import es.frank.jwtablet.ui.T
import kotlinx.coroutines.flow.drop

/**
 * El filtro de un índice y, al lado, el orden alfabético. El botón atrás borra primero lo
 * escrito. En el PC es otro archivo con el mismo nombre: allí se maneja con el teclado.
 */
@Composable
internal fun RowScope.FiltroDeIndice(
    vm: BibliotecaViewModel,
    pagina: Pagina,
    /** Lo que se está viendo; en el PC, Intro abre la primera. */
    @Suppress("UNUSED_PARAMETER") entradas: List<WolEntry>,
    conOrden: Boolean,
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
            modifier = Modifier.weight(1f).semantics { contentDescription = T.filtrar },
            decorator = { campo ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (pagina.filtro.isEmpty()) {
                        Text(
                            T.filtrar,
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
                    contentDescription = T.borrarFiltro,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
    if (conOrden) {
        Spacer(Modifier.width(8.dp))
        BotonAZ(pagina.alfabetico) { vm.ordenar(pagina, it) }
    }
}

/** «A-Z»: encendido, orden alfabético; apagado, el de la publicación. */
@Composable
private fun BotonAZ(encendido: Boolean, onCambio: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(if (encendido) scheme.primaryContainer else scheme.surfaceContainerLow)
            .toggleable(encendido, role = Role.Switch, onValueChange = onCambio)
            .semantics { contentDescription = T.ordenAlfabetico }
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "A-Z",
            style = MaterialTheme.typography.labelLarge,
            color = if (encendido) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        )
    }
}
