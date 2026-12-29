package es.frank.jwtablet.integracion

import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLConnection
import java.net.URLStreamHandler
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

/**
 * La red de los tests de integración: contesta lo que se le diga y apunta lo pedido.
 * La app usa su código de siempre (`HttpURLConnection`), pero nada sale a internet: una
 * dirección que no se ha preparado falla como si no hubiera conexión.
 */
object RedDeMentira {
    private class Respuesta(val codigo: Int, val cuerpo: String, val destino: String? = null)

    private val respuestas = ConcurrentHashMap<String, Respuesta>()
    private val apuntadas = Collections.synchronizedList(ArrayList<String>())

    /** Sin conexión: todo falla aunque esté preparado. */
    @Volatile var cortada = false

    /** Las próximas n peticiones fallan y luego vuelve la conexión. */
    @Volatile var cortes = 0

    val pedidas: List<String> get() = synchronized(apuntadas) { apuntadas.toList() }

    fun veces(url: String) = pedidas.count { it == url }

    private val instalada by lazy {
        URL.setURLStreamHandlerFactory { protocolo ->
            if (protocolo == "http" || protocolo == "https") Protocolo else null
        }
    }

    fun empezar() {
        instalada
        respuestas.clear()
        apuntadas.clear()
        cortada = false
        cortes = 0
    }

    fun responde(url: String, cuerpo: String, codigo: Int = 200) {
        respuestas[url] = Respuesta(codigo, cuerpo)
    }

    fun redirige(url: String, destino: String) {
        respuestas[url] = Respuesta(302, "", destino)
    }

    private object Protocolo : URLStreamHandler() {
        override fun openConnection(u: URL): URLConnection = Conexion(u)
    }

    private class Conexion(url: URL) : HttpURLConnection(url) {
        private val respuesta: Respuesta by lazy {
            val direccion = url.toString()
            apuntadas += direccion
            val cortar = synchronized(RedDeMentira) { cortada || cortes > 0 && cortes-- > 0 }
            if (cortar) throw IOException("sin conexión")
            respuestas[direccion] ?: throw IOException("nadie contesta en $direccion")
        }

        override fun connect() = Unit
        override fun disconnect() = Unit
        override fun usingProxy() = false
        override fun getResponseCode(): Int = respuesta.codigo
        override fun getHeaderField(nombre: String?): String? = if (nombre == "Location") respuesta.destino else null
        override fun getInputStream(): InputStream = respuesta.cuerpo.byteInputStream()
        override fun getErrorStream(): InputStream = respuesta.cuerpo.byteInputStream()
    }
}
