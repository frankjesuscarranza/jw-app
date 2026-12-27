package es.frank.jwtablet

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.frank.jwtablet.ui.AUMENTO
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Una pestaña de la barra. */
internal data class Seccion(val id: Int, val nombre: String, val icono: Int)

/**
 * La lupa de la barra: crece solo el icono de la pestaña que se toca; los vecinos se quedan
 * quietos. Solo se lee al dibujar, así que mover el dedo no recompone nada.
 */
private class Lupa(private val alcance: CoroutineScope, cuantas: Int) {
    private val centros = FloatArray(cuantas)
    private val anchos = FloatArray(cuantas)
    private val fuerzas = List(cuantas) { Animatable(0f) }
    private val animaciones = arrayOfNulls<Job>(cuantas)
    private var tocada: Int? = null

    // Quien ha quitado las animaciones en Android tampoco quiere iconos que saltan.
    private val quieta get() = alcance.coroutineContext[MotionDurationScale]?.scaleFactor == 0f

    fun colocar(i: Int, x: Float, ancho: Float) {
        centros[i] = x + ancho / 2
        anchos[i] = ancho
    }

    fun aumento(i: Int): Float = fuerzas[i].value

    /** El dedo está sobre la pestaña [i], o en un hueco si es null. */
    fun tocar(i: Int?) {
        if (i == tocada) return
        // Al deslizar, la que se deja atrás encoge ya, sin acabar de crecer.
        tocada?.let { encoger(it, esperar = false) }
        tocada = i
        if (i == null || quieta) return
        animaciones[i]?.cancel()
        animaciones[i] = alcance.launch { fuerzas[i].animateTo(1f, tween(140, easing = FastOutSlowInEasing)) }
    }

    /** Primero acaba de crecer: así también se nota en un toque corto. */
    fun soltar() {
        tocada?.let { encoger(it, esperar = true) }
        tocada = null
    }

    private fun encoger(i: Int, esperar: Boolean) {
        val subida = animaciones[i] ?: return
        animaciones[i] = alcance.launch {
            if (esperar) subida.join()
            fuerzas[i].animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow))
        }
    }

    fun pestanaEn(x: Float): Int? = centros.indices.firstOrNull { abs(x - centros[it]) <= anchos[it] / 2 }
}

/**
 * Barra de secciones: baja y con el nombre al lado del icono, para no quitar sitio al texto.
 * En pantallas estrechas (móvil) no caben así: el nombre va debajo del icono.
 *
 * El icono que se toca crece. Se puede deslizar por la barra y soltar en la sección
 * que se quiera, además de tocarla.
 */
@Composable
internal fun BarraInferior(secciones: List<Seccion>, seccion: Int, onSeccion: (Int) -> Unit) {
    val alcance = rememberCoroutineScope()
    val lupa = remember(alcance, secciones.size) { Lupa(alcance, secciones.size) }
    val elegir by rememberUpdatedState { i: Int -> onSeccion(secciones[i].id) }

    // Sin Surface: recortaría los iconos, que al crecer asoman por encima de la barra.
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
            ),
    ) {
        val estrecha = maxWidth < 680.dp
        Row(
            Modifier
                .fillMaxWidth()
                .height(if (estrecha) 58.dp else 48.dp)
                .pointerInput(lupa) {
                    awaitEachGesture {
                        // Mira el dedo antes que las pestañas y sin quitarles el toque.
                        val toque = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val primera = lupa.pestanaEn(toque.position.x)
                        var salio = false
                        lupa.tocar(primera)
                        try {
                            while (true) {
                                val dedo = awaitPointerEvent(PointerEventPass.Initial).changes
                                    .firstOrNull { it.id == toque.id } ?: break
                                val aqui = lupa.pestanaEn(dedo.position.x)
                                if (dedo.pressed) {
                                    lupa.tocar(aqui)
                                    if (aqui != primera) salio = true
                                } else {
                                    // Si no salió de su pestaña, el toque ya lo atiende ella. Un gesto
                                    // que se queda el sistema (ir a inicio) llega aquí ya consumido.
                                    val dentro = dedo.position.y in 0f..size.height.toFloat()
                                    if (salio && dentro && aqui != null && !dedo.isConsumed) elegir(aqui)
                                    break
                                }
                            }
                        } finally {
                            lupa.soltar()
                        }
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(if (estrecha) 0.dp else 8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            secciones.forEachIndexed { i, s ->
                Pestana(
                    seccion = s,
                    actual = s.id == seccion,
                    estrecha = estrecha,
                    aumento = { lupa.aumento(i) },
                    onClick = { onSeccion(s.id) },
                    modifier = Modifier
                        .onPlaced { lupa.colocar(i, it.positionInParent().x, it.size.width.toFloat()) }
                        .then(if (estrecha) Modifier.weight(1f) else Modifier),
                )
            }
        }
    }
}

@Composable
private fun Pestana(
    seccion: Seccion,
    actual: Boolean,
    estrecha: Boolean,
    aumento: () -> Float,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val toques = remember { MutableInteractionSource() }
    Box(
        modifier
            .minimumInteractiveComponentSize()
            .selectable(actual, interactionSource = toques, indication = null, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // El fondo va aparte para que solo él recorte la onda del toque, y no el icono.
        Box(
            Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(if (estrecha) 14.dp else 50.dp))
                .background(if (actual) scheme.primaryContainer else Color.Transparent)
                .indication(toques, ripple()),
        )
        CompositionLocalProvider(
            LocalContentColor provides if (actual) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        ) {
            if (estrecha) {
                Column(Modifier.padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    IconoLupa(seccion.icono, lado = 22.dp, subida = 10.dp, aumento)
                    Text(seccion.nombre, style = MaterialTheme.typography.labelSmall, letterSpacing = 0.sp, maxLines = 1, softWrap = false)
                }
            } else {
                Row(
                    Modifier.widthIn(min = 120.dp).padding(horizontal = 18.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Sube más: el nombre está al lado y la placa lo taparía.
                    IconoLupa(seccion.icono, lado = 20.dp, subida = 26.dp, aumento)
                    Spacer(Modifier.width(8.dp))
                    Text(seccion.nombre, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/** El icono crece hacia arriba, sobre una placa que lo separa del contenido que tapa. */
@Composable
private fun IconoLupa(icono: Int, lado: Dp, subida: Dp, aumento: () -> Float) {
    val placa = MaterialTheme.colorScheme.surfaceContainerHighest
    val borde = MaterialTheme.colorScheme.primary
    Icon(
        painterResource(icono),
        contentDescription = null,
        modifier = Modifier
            .size(lado)
            .graphicsLayer {
                val a = aumento()
                scaleX = 1f + AUMENTO * a
                scaleY = scaleX
                translationY = -subida.toPx() * a
                transformOrigin = TransformOrigin(0.5f, 1f)
            }
            .drawBehind {
                val a = aumento().coerceIn(0f, 1f)
                if (a < 0.02f) return@drawBehind
                val margen = 5.dp.toPx()
                val esquina = Offset(-margen, -margen)
                val medida = Size(size.width + 2 * margen, size.height + 2 * margen)
                val radio = CornerRadius(9.dp.toPx())
                drawRoundRect(placa, esquina, medida, radio, alpha = a)
                drawRoundRect(borde, esquina, medida, radio, style = Stroke(1.dp.toPx()), alpha = a * a)
            },
    )
}
