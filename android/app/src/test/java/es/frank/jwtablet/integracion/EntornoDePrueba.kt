package es.frank.jwtablet.integracion

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.DescargadorBiblia
import java.io.File

/** Una instalación recién hecha de la app, con sus carpetas en [raiz] y sin tablet. */
class EntornoDePrueba(private val raiz: File) {
    private val contexto = ContextoDePrueba(raiz)

    init {
        contexto.ajustes.edit().putBoolean("cache_migrada_v1", true).apply()
    }

    val api: Api = arrancar()

    /** Otra vez desde cero en memoria, con lo que haya quedado en disco. */
    fun arrancar(): Api {
        Api::class.java.getDeclaredField("instancia").apply { isAccessible = true }.set(null, null)
        return Api.get(contexto)
    }

    fun descargarBiblia(simbolo: String) = DescargadorBiblia.descargar(contexto, simbolo)

    fun bibliaCompleta(simbolo: String): Boolean = DescargadorBiblia.marcaCompleta(contexto, simbolo).isFile

    private class ContextoDePrueba(private val raiz: File) : ContextWrapper(null) {
        val ajustes = AjustesEnMemoria()
        override fun getApplicationContext(): Context = this
        override fun getCacheDir(): File = File(raiz, "cache").apply { mkdirs() }
        override fun getFilesDir(): File = File(raiz, "datos").apply { mkdirs() }
        override fun getSharedPreferences(nombre: String?, modo: Int): SharedPreferences = ajustes
    }

    @Suppress("UNCHECKED_CAST")
    private class AjustesEnMemoria : SharedPreferences, SharedPreferences.Editor {
        private val valores = java.util.concurrent.ConcurrentHashMap<String, Any>()

        private fun poner(clave: String, valor: Any?) = apply {
            if (valor == null) valores.remove(clave) else valores[clave] = valor
        }

        override fun getAll(): Map<String, *> = valores
        override fun getString(clave: String, si: String?): String? = valores[clave] as String? ?: si
        override fun getStringSet(clave: String, si: Set<String>?): Set<String>? = valores[clave] as Set<String>? ?: si
        override fun getInt(clave: String, si: Int): Int = valores[clave] as Int? ?: si
        override fun getLong(clave: String, si: Long): Long = valores[clave] as Long? ?: si
        override fun getFloat(clave: String, si: Float): Float = valores[clave] as Float? ?: si
        override fun getBoolean(clave: String, si: Boolean): Boolean = valores[clave] as Boolean? ?: si
        override fun contains(clave: String): Boolean = valores.containsKey(clave)
        override fun edit(): SharedPreferences.Editor = this
        override fun registerOnSharedPreferenceChangeListener(o: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(o: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

        override fun putString(clave: String, valor: String?) = poner(clave, valor)
        override fun putStringSet(clave: String, valor: Set<String>?) = poner(clave, valor)
        override fun putInt(clave: String, valor: Int) = poner(clave, valor)
        override fun putLong(clave: String, valor: Long) = poner(clave, valor)
        override fun putFloat(clave: String, valor: Float) = poner(clave, valor)
        override fun putBoolean(clave: String, valor: Boolean) = poner(clave, valor)
        override fun remove(clave: String) = poner(clave, null)
        override fun clear() = apply { valores.clear() }
        override fun commit() = true
        override fun apply() = Unit
    }
}
