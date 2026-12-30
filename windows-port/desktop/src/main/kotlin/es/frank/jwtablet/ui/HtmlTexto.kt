package es.frank.jwtablet.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp

private val ETIQUETA = Regex("<(/?)([a-zA-Z0-9]+)([^>]*)>")
private val BLANCOS = Regex("[ \t\n\r]+")
private val HREF = Regex("""href\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
private val ENTIDAD_NUM = Regex("&#(x?[0-9a-fA-F]+);")

/**
 * Convierte fragmentos HTML simples de jw.org / wol.jw.org a [AnnotatedString]
 * sin depender de `android.text.Html.fromHtml` (solo disponible en Android).
 */
fun htmlAAnnotatedString(
    html: String,
    linkStyles: TextLinkStyles? = null,
    linkInteractionListener: LinkInteractionListener? = null,
): AnnotatedString {
    val builder = AnnotatedString.Builder()
    val pilaEstilos = ArrayList<Pair<String, Int>>()
    val pilaLinks = ArrayList<Pair<String, Int>>()
    var cursor = 0
    // El último carácter añadido, para no arrastrar el sangrado del HTML a cada línea.
    var ultimo = '\n'

    fun soltarTexto(crudo: String) {
        if (crudo.isEmpty()) return
        // En HTML los espacios y saltos de línea del código fuente se colapsan en uno;
        // copiarlos literales dejaba huecos enormes entre párrafos.
        var texto = decodificarEntidades(BLANCOS.replace(crudo, " "))
        if (ultimo == '\n') texto = texto.trimStart()
        if (texto.isEmpty()) return
        builder.append(texto)
        ultimo = texto.last()
    }

    for (m in ETIQUETA.findAll(html)) {
        if (m.range.first > cursor) {
            soltarTexto(html.substring(cursor, m.range.first))
        }
        cursor = m.range.last + 1

        val cierre = m.groupValues[1] == "/"
        val tag = m.groupValues[2].lowercase()
        val attrs = m.groupValues[3]

        if (!cierre) {
            when (tag) {
                "br" -> {
                    builder.append("\n")
                    ultimo = '\n'
                }
                "b", "strong", "i", "em", "u", "sup" -> {
                    pilaEstilos.add(tag to builder.length)
                }
                "a" -> {
                    val url = HREF.find(attrs)?.groupValues?.get(1).orEmpty()
                    if (url.isNotEmpty()) {
                        pilaLinks.add(url to builder.length)
                    }
                }
            }
        } else {
            when (tag) {
                "p", "div", "li" -> {
                    if (builder.length > 0 && ultimo != '\n') {
                        builder.append("\n")
                        ultimo = '\n'
                    }
                }
                "b", "strong", "i", "em", "u", "sup" -> {
                    val idx = pilaEstilos.indexOfLast { it.first == tag }
                    if (idx >= 0) {
                        val (_, inicio) = pilaEstilos.removeAt(idx)
                        val fin = builder.length
                        if (fin > inicio) {
                            val estilo = when (tag) {
                                "b", "strong" -> SpanStyle(fontWeight = FontWeight.Bold)
                                "i", "em" -> SpanStyle(fontStyle = FontStyle.Italic)
                                "u" -> SpanStyle(textDecoration = TextDecoration.Underline)
                                // En sp y no en em: a mitad de párrafo, el escritorio aplica dos veces los tamaños relativos.
                                "sup" -> SpanStyle(baselineShift = BaselineShift.Superscript, fontSize = 12.sp)
                                else -> null
                            }
                            if (estilo != null) builder.addStyle(estilo, inicio, fin)
                        }
                    }
                }
                "a" -> {
                    val ultimo = pilaLinks.removeLastOrNull()
                    if (ultimo != null) {
                        val (url, inicio) = ultimo
                        val fin = builder.length
                        if (fin > inicio) {
                            builder.addLink(
                                LinkAnnotation.Url(
                                    url = url,
                                    styles = linkStyles,
                                    linkInteractionListener = linkInteractionListener,
                                ),
                                inicio,
                                fin,
                            )
                        }
                    }
                }
            }
        }
    }

    if (cursor < html.length) {
        soltarTexto(html.substring(cursor))
    }

    val completo = builder.toAnnotatedString()
    val recortado = completo.text.trimEnd().length
    return if (recortado < completo.length) completo.subSequence(0, recortado) else completo
}

private fun decodificarEntidades(texto: String): String {
    var s = texto
        .replace("&nbsp;", "\u00A0")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&ndash;", "–")
        .replace("&mdash;", "—")
        .replace("&laquo;", "«")
        .replace("&raquo;", "»")
        .replace("&ldquo;", "“")
        .replace("&rdquo;", "”")
    if ("&#" in s) {
        s = ENTIDAD_NUM.replace(s) { m ->
            val raw = m.groupValues[1]
            val code = if (raw.startsWith("x", ignoreCase = true)) {
                raw.drop(1).toIntOrNull(16)
            } else {
                raw.toIntOrNull()
            }
            code?.toChar()?.toString() ?: m.value
        }
    }
    return s
}
