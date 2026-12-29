package es.frank.jwtablet.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideosTest {
    private fun archivo(label: String, extension: String = "mp4") = VideoFile(label, "https://cdn/v_$label.$extension")

    private val video = VideoItem(
        files = listOf(archivo("144p", "3gp"), archivo("240p"), archivo("480p"), archivo("720p"), archivo("1080p")),
        images = mapOf("sqr" to mapOf("lg" to "cuadrada"), "wss" to mapOf("sm" to "chica", "lg" to "grande")),
    )

    @Test
    fun `se elige la mejor calidad que cabe`() {
        assertEquals("https://cdn/v_720p.mp4", video.archivo())
        assertEquals("https://cdn/v_480p.mp4", video.archivo(500))
        assertEquals("https://cdn/v_240p.mp4", video.archivo(100))
        assertNull(VideoItem(files = listOf(archivo("144p", "3gp"))).archivo())
    }

    @Test
    fun `la foto es la apaisada si la hay`() {
        assertEquals("grande", video.miniatura)
        assertEquals("cuadrada", video.copy(images = video.images - "wss").miniatura)
        assertEquals("", VideoItem().miniatura)
    }

    @Test
    fun `el tiempo se escribe como en un reproductor`() {
        assertEquals("6:06", VideoItem(duration = 366.49).tiempo)
        assertEquals("1:02:05", VideoItem(duration = 3725.0).tiempo)
        assertEquals("0:00", VideoItem.reloj(-5))
    }
}
