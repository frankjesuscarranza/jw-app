package es.frank.jwtablet

import es.frank.jwtablet.data.Chapter
import es.frank.jwtablet.data.Envelope
import es.frank.jwtablet.data.FuentesDirectas
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * El reparto local de un libro entero en capítulos (descarga por lotes). El fixture
 * es sintético: estructura real de la API de datos, contenido inventado.
 */
class RepartirLibroTest {

    private val json = Json { ignoreUnknownKeys = true }

    // Un «libro» 50 de 2 capítulos: 2 versículos en el 1 y 1 en el 2.
    private val libro = """
    {
      "citation": "Libro 1:1-2:1",
      "html": "<p>corrido que sobra</p>",
      "verses": [
        {"vsID": "50001001", "chapterNumber": 1, "verseNumber": 1, "standardCitation": "Libro&nbsp;1:1", "content": "v1"},
        {"vsID": "50001002", "chapterNumber": 1, "verseNumber": 2, "standardCitation": "Libro&nbsp;1:2", "content": "v2"},
        {"vsID": "50002001", "chapterNumber": 2, "verseNumber": 1, "standardCitation": "Libro&nbsp;2:1", "content": "v3"}
      ],
      "commentaries": [
        {"id": "1", "content": "nota del 1:1 al 1:2", "source": "50001001-50001002", "label": "1:1"},
        {"id": "2", "content": "nota del 2:1", "source": "50002001", "label": "2:1"},
        {"id": "3", "content": "introducción sin versículo", "source": null, "label": null},
        {"id": "4", "content": null, "source": null, "label": null}
      ],
      "footnotes": [
        {"content": "al pie del 2:1", "source": "50002001"}
      ],
      "crossReferences": [
        {"source": "50001002", "targets": [{"vs": "40001001", "standardCitation": "Otro&nbsp;1:1", "abbreviatedCitation": "Ot&nbsp;1:1"}]}
      ],
      "superscriptions": [],
      "chapterOutlines": [
        {"content": "esquema 1", "title": "t1", "source": "50001000-50001999"},
        {"content": "esquema 2", "title": "t2", "source": "50002000-50002999"}
      ],
      "multimedia": [
        {"label": "lámina del 1:1", "source": "50001001", "type": "image"}
      ],
      "pubReferences": []
    }
    """

    private fun repartido(): Map<Int, Chapter> {
        val range = json.parseToJsonElement(libro).jsonObject
        return FuentesDirectas.repartirLibro(range, 50, 1, 2).mapValues { (_, cuerpo) ->
            json.decodeFromString<Envelope<Chapter>>(cuerpo).data!!
        }
    }

    @Test
    fun `cada capitulo se queda con sus versiculos y su cita`() {
        val caps = repartido()
        assertEquals(setOf(1, 2), caps.keys)
        assertEquals(listOf("v1", "v2"), caps[1]!!.verses.map { it.content })
        assertEquals(listOf("v3"), caps[2]!!.verses.map { it.content })
        assertEquals("Libro&nbsp;1:1-2", caps[1]!!.citation)
        assertEquals("Libro&nbsp;2:1", caps[2]!!.citation)
    }

    @Test
    fun `las notas van al capitulo de su source y las sueltas se quedan fuera`() {
        val caps = repartido()
        assertEquals(listOf("nota del 1:1 al 1:2"), caps[1]!!.commentaries.map { it.content })
        assertEquals(listOf("nota del 2:1"), caps[2]!!.commentaries.map { it.content })
        assertEquals(listOf("al pie del 2:1"), caps[2]!!.footnotes.map { it.content })
        assertTrue(caps[1]!!.footnotes.isEmpty())
        assertEquals(1, caps[1]!!.crossReferences.size)
        assertEquals("esquema 1", caps[1]!!.chapterOutlines.single().content)
        assertEquals("esquema 2", caps[2]!!.chapterOutlines.single().content)
        assertEquals("lámina del 1:1", caps[1]!!.multimedia.single().label)
        assertTrue(caps[2]!!.multimedia.isEmpty())
    }
}
