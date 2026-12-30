package es.frank.jwtablet.bible

import es.frank.jwtablet.data.Api
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import es.frank.jwtablet.data.Chapter

/*
 * El texto de cada versículo llega como HTML de jw.org, con sus propias
 * marcas:
 *   <span class="style-b">   prosa
 *   <span class="style-l">   primera línea de un verso (poesía)
 *   <span class="style-z">   línea de continuación (poesía, sangrada)
 *   <span class="style-w|s"> encabezados (Salmos)
 *   <span class="parabreak"> fin de párrafo      <span class="newblock"> salto de línea
 *   <span class="chapterNum"> número de capítulo  <sup class="verseNum"> número de versículo
 *   <fn id>  llamada a nota al pie               <xref id> referencia cruzada (no se pinta)
 *
 * Aquí se convierte todo el capítulo en una lista de bloques (párrafos o
 * líneas), y se apunta qué trozo de cada bloque es de qué versículo para
 * poder tocarlo y resaltarlo.
 */

enum class BlockKind { PROSE, POETRY, POETRY_INDENT, HEADING }

data class VerseRange(val vs: String, val start: Int, val end: Int)

data class Block(
    val text: AnnotatedString,
    val ranges: List<VerseRange>,
    val kind: BlockKind,
    val gapBefore: Boolean,
) {
    /** Medidas antiguas del bloque, halladas una vez por capítulo (fuera del equals). */
    val medidas: List<Medidas.Medida> by lazy {
        // Las palabras que se buscan son las de la Biblia en español.
        if (Api.BIBLIA_SIMBOLO == "es") Medidas.en(text.text) else emptyList()
    }
}

data class ReaderColors(
    val number: Color,
    val numberWithNotes: Color,
    val accent: Color,
)

/**
 * Último troceo de cada capítulo, por si se vuelve a él enseguida (cambiar de pestaña
 * y volver): el HTML no se vuelve a recorrer. La clave usa la identidad del capítulo,
 * que el ViewModel conserva entre pantallas.
 */
private val BLOQUES_GUARDADOS = object : LinkedHashMap<String, List<Block>>(8, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Block>>) = size > 4
}

fun bloquesCacheados(chapter: Chapter, versesWithNotes: Set<String>, colors: ReaderColors, letra: Float): List<Block> {
    val clave = "${System.identityHashCode(chapter)}|${versesWithNotes.hashCode()}|${colors.hashCode()}|$letra"
    synchronized(BLOQUES_GUARDADOS) { BLOQUES_GUARDADOS[clave] }?.let { return it }
    val bloques = buildBlocks(chapter, versesWithNotes, colors, letra)
    synchronized(BLOQUES_GUARDADOS) { BLOQUES_GUARDADOS[clave] = bloques }
    return bloques
}

fun buildBlocks(chapter: Chapter, versesWithNotes: Set<String>, colors: ReaderColors, letra: Float): List<Block> {
    val builder = BlockBuilder()
    val chapterStyle = SpanStyle(
        fontSize = 2.1.em,
        fontWeight = FontWeight.Bold,
        color = colors.accent,
    )
    val footnoteStyle = SpanStyle(
        color = colors.accent,
        fontWeight = FontWeight.Bold,
        baselineShift = BaselineShift(0.35f),
        fontSize = (letra * 0.7f).sp,
    )
    // En sp y no en em: en el escritorio, un tamaño relativo a mitad de párrafo se aplica dos veces.
    // Y algo menos alto que un superíndice normal, que allí estira el renglón.
    fun numberStyle(color: Color) = SpanStyle(
        fontSize = (letra * 0.68f).sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.SansSerif,
        baselineShift = BaselineShift(0.35f),
        color = color,
    )
    val plain = numberStyle(colors.number)
    val withNotes = numberStyle(colors.numberWithNotes)

    chapter.verses.forEachIndexed { index, verse ->
        // Encabezados que van justo antes de este versículo.
        chapter.superscriptions
            .filter { s -> s.source == verse.vsID || (index == 0 && s.source?.endsWith("000") == true) }
            .forEach { s ->
                builder.breakBlock(paragraph = true)
                builder.forceHeading = true
                parseHtml(s.content.orEmpty(), builder, plain, chapterStyle, footnoteStyle)
                builder.breakBlock(paragraph = true)
                builder.forceHeading = false
            }

        builder.beginVerse(verse.vsID)
        parseHtml(
            verse.content,
            builder,
            if (verse.vsID in versesWithNotes) withNotes else plain,
            chapterStyle,
            footnoteStyle,
        )
        builder.endVerse()
    }
    builder.breakBlock(paragraph = false)
    return builder.blocks
}

private class BlockBuilder {
    val blocks = ArrayList<Block>()
    var styleClass: Char = 'b'
    var forceHeading = false

    private var sb = AnnotatedString.Builder()
    private var ranges = ArrayList<VerseRange>()
    private var kind: BlockKind? = null
    private var pendingGap = false
    private var blockGap = false
    private var lastChar = ' '
    private var currentVs: String? = null
    private var vsStart = 0

    fun beginVerse(vs: String) {
        // Dos versículos seguidos en el mismo párrafo: que no se peguen.
        if (sb.length > 0 && lastChar != ' ') {
            sb.append(' ')
            lastChar = ' '
        }
        currentVs = vs
        vsStart = sb.length
    }

    /** Deja fuera del rango del versículo actual lo añadido hasta ahora. */
    fun excludeFromRange() {
        if (currentVs != null) vsStart = sb.length
    }

    fun endVerse() {
        closeRange()
        currentVs = null
    }

    private fun closeRange() {
        val vs = currentVs ?: return
        if (sb.length > vsStart) ranges.add(VerseRange(vs, vsStart, sb.length))
    }

    fun breakBlock(paragraph: Boolean) {
        closeRange()
        if (sb.length > 0) {
            val full = sb.toAnnotatedString()
            val length = full.text.trimEnd().length
            if (length > 0) {
                val k = kind ?: BlockKind.PROSE
                val previous = blocks.lastOrNull()?.kind
                // En poesía el fin de párrafo separa líneas, no estrofas: solo
                // se deja hueco cuando interviene prosa o un encabezado.
                val gap = blockGap && (k.isBlockLevel() || previous?.isBlockLevel() == true)
                blocks.add(
                    Block(
                        text = full.subSequence(0, length),
                        ranges = ranges.mapNotNull { r ->
                            val end = minOf(r.end, length)
                            if (end > r.start) r.copy(end = end) else null
                        },
                        kind = k,
                        gapBefore = gap,
                    )
                )
            }
        }
        sb = AnnotatedString.Builder()
        ranges = ArrayList()
        kind = null
        blockGap = false
        lastChar = ' '
        vsStart = 0
        if (paragraph) pendingGap = true
    }

    private fun BlockKind.isBlockLevel() = this == BlockKind.PROSE || this == BlockKind.HEADING

    fun append(text: String, style: SpanStyle?, swallowNextSpace: Boolean = false) {
        var t = text
        if (lastChar == ' ') t = t.trimStart(' ')
        if (t.isEmpty()) return
        if (kind == null) {
            kind = when {
                forceHeading -> BlockKind.HEADING
                styleClass == 'l' -> BlockKind.POETRY
                styleClass == 'z' -> BlockKind.POETRY_INDENT
                styleClass == 'w' || styleClass == 's' -> BlockKind.HEADING
                else -> BlockKind.PROSE
            }
            blockGap = pendingGap
            pendingGap = false
        }
        if (style != null) {
            sb.pushStyle(style)
            sb.append(t)
            sb.pop()
        } else {
            sb.append(t)
        }
        lastChar = if (swallowNextSpace) ' ' else t.last()
    }
}

private enum class Role { NONE, STYLE, CHAPTER, NUMBER, ITALIC, BOLD }

private class Elem(val name: String, val role: Role, val previousStyle: Char)

private val TAG = Regex("<(/?)([a-zA-Z][a-zA-Z0-9]*)([^>]*)>")
private val CLASS_ATTR = Regex("class\\s*=\\s*[\"']([^\"']*)[\"']")
private val SPACES = Regex("[ \\t\\r\\n]+")
private val ENTITY = Regex("&(#x?[0-9a-fA-F]+|[a-zA-Z]+);")

private val ITALIC = SpanStyle(fontStyle = FontStyle.Italic)
private val BOLD = SpanStyle(fontWeight = FontWeight.Bold)
private val BOLD_ITALIC = SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)

private fun parseHtml(
    html: String,
    b: BlockBuilder,
    numberStyle: SpanStyle,
    chapterStyle: SpanStyle,
    footnoteStyle: SpanStyle,
) {
    val stack = ArrayList<Elem>()
    var italic = 0
    var bold = 0
    var inNumber = 0
    var inChapter = 0
    var pos = 0

    fun text(raw: String) {
        val t = SPACES.replace(decodeEntities(raw), " ")
        if (t.isEmpty()) return
        when {
            inChapter > 0 -> {
                val n = t.trim()
                if (n.isNotEmpty()) {
                    b.append(n, chapterStyle)
                    b.append(" ", null)
                    // El número grande de capítulo es decoración: fuera del rango del versículo.
                    b.excludeFromRange()
                }
            }
            inNumber > 0 -> {
                val n = t.trim()
                if (n.isNotEmpty()) b.append("$n\u202F", numberStyle, swallowNextSpace = true)
            }
            else -> b.append(
                t,
                when {
                    italic > 0 && bold > 0 -> BOLD_ITALIC
                    italic > 0 -> ITALIC
                    bold > 0 -> BOLD
                    else -> null
                },
            )
        }
    }

    for (m in TAG.findAll(html)) {
        if (m.range.first > pos) text(html.substring(pos, m.range.first))
        pos = m.range.last + 1
        val closing = m.groupValues[1] == "/"
        val name = m.groupValues[2].lowercase()
        val attrs = m.groupValues[3]

        if (!closing) {
            val classes = CLASS_ATTR.find(attrs)?.groupValues?.get(1).orEmpty().split(' ')
            val previousStyle = b.styleClass
            var role = Role.NONE
            when (name) {
                "span" -> when {
                    "parabreak" in classes -> b.breakBlock(paragraph = true)
                    "newblock" in classes -> b.breakBlock(paragraph = false)
                    "chapterNum" in classes -> {
                        role = Role.CHAPTER
                        inChapter++
                    }
                    else -> classes.firstOrNull { it.length == 7 && it.startsWith("style-") }?.let {
                        role = Role.STYLE
                        b.styleClass = it[6]
                    }
                }
                "sup" -> if ("verseNum" in classes) {
                    role = Role.NUMBER
                    inNumber++
                }
                "em", "i" -> {
                    role = Role.ITALIC
                    italic++
                }
                "strong", "b" -> {
                    role = Role.BOLD
                    bold++
                }
                "fn" -> b.append("*", footnoteStyle)
                "br" -> b.breakBlock(paragraph = false)
            }
            if (name != "br" && !attrs.trimEnd().endsWith("/")) {
                stack.add(Elem(name, role, previousStyle))
            }
        } else {
            val index = stack.indexOfLast { it.name == name }
            if (index >= 0) {
                while (stack.size > index) {
                    val e = stack.removeAt(stack.size - 1)
                    when (e.role) {
                        Role.CHAPTER -> inChapter--
                        Role.NUMBER -> inNumber--
                        Role.ITALIC -> italic--
                        Role.BOLD -> bold--
                        Role.STYLE -> b.styleClass = e.previousStyle
                        Role.NONE -> Unit
                    }
                }
            }
        }
    }
    if (pos < html.length) text(html.substring(pos))
}

private fun decodeEntities(s: String): String {
    if ('&' !in s) return s
    return ENTITY.replace(s) { m ->
        val e = m.groupValues[1]
        when {
            e.startsWith("#x") || e.startsWith("#X") ->
                e.drop(2).toIntOrNull(16)?.let { String(Character.toChars(it)) } ?: m.value
            e.startsWith("#") ->
                e.drop(1).toIntOrNull()?.let { String(Character.toChars(it)) } ?: m.value
            else -> when (e) {
                "nbsp" -> "\u00A0"
                "amp" -> "&"
                "lt" -> "<"
                "gt" -> ">"
                "quot" -> "\""
                "apos" -> "'"
                "ndash" -> "–"
                "mdash" -> "—"
                "hellip" -> "…"
                "laquo" -> "«"
                "raquo" -> "»"
                "shy" -> ""
                else -> m.value
            }
        }
    }
}
