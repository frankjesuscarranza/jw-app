package es.frank.jwtablet.biblioteca

import es.frank.jwtablet.ui.EnPapel
import es.frank.jwtablet.ui.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import es.frank.jwtablet.ui.clickable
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
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import jw_app_windows.desktop.generated.resources.Res
import jw_app_windows.desktop.generated.resources.ic_buscar
import jw_app_windows.desktop.generated.resources.ic_cerrar
import jw_app_windows.desktop.generated.resources.ic_desplegar
import jw_app_windows.desktop.generated.resources.ic_hecho
import es.frank.jwtablet.data.Orden
import es.frank.jwtablet.data.WolEntry
import es.frank.jwtablet.ui.AtajoDeBuscar
import es.frank.jwtablet.ui.T
import kotlinx.coroutines.flow.drop

/**
 * El filtro de un índice y, al lado, el orden en que se ve. Con el teclado: Ctrl+F lleva al
 * filtro, Escape borra lo escrito, Intro abre la primera entrada y las flechas pasan a la lista.
 */
@Composable
internal fun RowScope.FiltroDeIndice(
    vm: BibliotecaViewModel,
    pagina: Pagina,
    /** Lo que se está viendo: Intro abre la primera. */
    entradas: List<WolEntry>,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val foco = LocalFocusManager.current
    val alCampo = remember { FocusRequester() }
    DisposableEffect(pagina) {
        val quitar = AtajoDeBuscar.registrar {
            alCampo.requestFocus()
            // Como en cualquier programa: lo que hubiera queda marcado para escribir encima.
            pagina.campoDeFiltro.edit { selection = TextRange(0, length) }
        }
        onDispose(quitar)
    }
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
            painterResource(Res.drawable.ic_buscar),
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
            modifier = Modifier
                .weight(1f)
                .focusRequester(alCampo)
                .onPreviewKeyEvent { evento ->
                    val primera = entradas.firstOrNull { it.kind != "grupo" }
                    when {
                        evento.type != KeyEventType.KeyDown -> false
                        // Sin nada en la lista, la flecha no debe saltar a la barra de abajo.
                        evento.key == Key.DirectionDown -> primera == null || foco.moveFocus(FocusDirection.Down)
                        evento.key == Key.Enter || evento.key == Key.NumPadEnter -> {
                            if (primera != null && pagina.filtro.isNotBlank()) vm.abrirEntrada(primera)
                            true
                        }
                        else -> false
                    }
                }
                .semantics { contentDescription = T.buscar },
            decorator = { campo ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (pagina.filtro.isEmpty()) {
                        Text(
                            T.buscarConTecla,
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
                    painterResource(Res.drawable.ic_cerrar),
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
                painterResource(Res.drawable.ic_desplegar),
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
                            { Icon(painterResource(Res.drawable.ic_hecho), contentDescription = null, Modifier.size(18.dp)) }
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

/** Un borde alrededor de la entrada a la que se ha llegado con el teclado. */
@Composable
internal fun Modifier.marcaDeFoco(forma: Shape): Modifier {
    var enfocada by remember { mutableStateOf(false) }
    val color = MaterialTheme.colorScheme.primary
    return onFocusChanged { enfocada = it.isFocused }
        .then(if (enfocada) Modifier.border(2.dp, color, forma) else Modifier)
}

/** Las flechas mueven la selección por la lista; Intro abre la que está marcada. */
@Composable
internal fun Modifier.flechasDelTeclado(): Modifier {
    val foco = LocalFocusManager.current
    return onKeyEvent { evento ->
        if (evento.type != KeyEventType.KeyDown) return@onKeyEvent false
        when (evento.key) {
            Key.DirectionDown -> foco.moveFocus(FocusDirection.Down)
            Key.DirectionUp -> foco.moveFocus(FocusDirection.Up)
            Key.DirectionLeft -> foco.moveFocus(FocusDirection.Left)
            Key.DirectionRight -> foco.moveFocus(FocusDirection.Right)
            else -> false
        }
    }
}
