package co.innova.nequivoz

import android.content.Context
import org.json.JSONArray

/** Ajustes y pequeño historial, guardados solo en el celular. */
class Almacen(contexto: Context) {

    private val sp = contexto.applicationContext
        .getSharedPreferences("nequivoz", Context.MODE_PRIVATE)

    var activo: Boolean
        get() = sp.getBoolean("activo", true)
        set(valor) { sp.edit().putBoolean("activo", valor).apply() }

    var soloIngresos: Boolean
        get() = sp.getBoolean("solo_ingresos", true)
        set(valor) { sp.edit().putBoolean("solo_ingresos", valor).apply() }

    var leerNombre: Boolean
        get() = sp.getBoolean("leer_nombre", true)
        set(valor) { sp.edit().putBoolean("leer_nombre", valor).apply() }

    fun historial(): List<String> {
        return try {
            val a = JSONArray(sp.getString("historial", "[]"))
            (0 until a.length()).map { a.getString(it) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun agregar(linea: String) {
        val lista = historial().toMutableList()
        lista.add(0, linea)
        while (lista.size > 15) lista.removeAt(lista.size - 1)
        sp.edit().putString("historial", JSONArray(lista).toString()).apply()
    }

    fun borrarHistorial() {
        sp.edit().remove("historial").apply()
    }
}
