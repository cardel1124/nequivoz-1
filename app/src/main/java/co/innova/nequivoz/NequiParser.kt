package co.innova.nequivoz

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/** Resultado de leer una notificación de ingreso. */
data class Pago(val monto: Long, val centavos: Int, val nombre: String?)

/**
 * Extrae monto y remitente del texto de una notificación de Nequi.
 * Nequi no publica un formato oficial, así que el extractor es tolerante:
 * reconoce varias formas ("X te envió $50.000", "Recibiste $50.000 de X", etc.).
 */
object NequiParser {

    // Frases que indican que ENTRÓ plata.
    private val INGRESO = Regex(
        "(te\\s+(envi|transfir|consign|pag|mand|deposit|abon|gir)\\w*|recibiste|te\\s+lleg|lleg[oó]\\s+plata|plata\\s+recibida|dinero\\s+recibido|te\\s+enviaron)",
        RegexOption.IGNORE_CASE
    )

    // Frases que indican que SALIÓ plata o que solo te la están pidiendo.
    private val EGRESO = Regex(
        "(enviaste|pagaste|retiraste|compraste|recargaste|transferiste|sacaste|se\\s+descont|te\\s+cobr|pediste|te\\s+(est[aá]\\s+)?pid|te\\s+solicit|solicitud|compra\\s+en)",
        RegexOption.IGNORE_CASE
    )

    // Montos con signo de pesos: $50.000  $1.250.000,50  $50,000  $50000
    private val MONTO_PESOS = Regex(
        "\\x24\\s*([0-9]{1,3}(?:\\.[0-9]{3})+(?:,[0-9]{1,2})?|[0-9]{1,3}(?:,[0-9]{3})+(?:\\.[0-9]{1,2})?|[0-9]+(?:[.,][0-9]{1,2})?)"
    )

    // Montos sin signo: "50.000 pesos"
    private val MONTO_SIN_SIGNO = Regex(
        "([0-9]{1,3}(?:\\.[0-9]{3})+|[0-9]+)\\s*(?:pesos|COP)",
        RegexOption.IGNORE_CASE
    )

    // "Juan Pérez te envió ..."
    private val NOMBRE_A = Regex(
        "([^\\n!¡?¿:;.,]{2,60}?)\\s+te\\s+(?:envi|transfir|consign|pag|mand|deposit|abon|gir)",
        RegexOption.IGNORE_CASE
    )

    // "... recibiste $50.000 de Juan Pérez"
    private val NOMBRE_B = Regex(
        "\\bde(?:sde)?\\s+([^\\n!¡?¿:;,.\\x24]{2,60}?)(?=\\s+(?:por|a\\s+tu|en\\s+tu|con|desde|hoy|a\\s+las)\\b|\\s*[.,!\\n\\x24]|\\s*\\z)",
        RegexOption.IGNORE_CASE
    )

    private val PREFIJOS = Regex(
        "^(?:\\s*(?:nequi|plata\\s+recibida|nueva\\s+plata|te\\s+lleg[oó]\\s+plata|lleg[oó]\\s+plata|dinero\\s+recibido|transferencia\\s+recibida|hola)\\s*[:!\\-–]*\\s*)+",
        RegexOption.IGNORE_CASE
    )

    private val MINUSCULAS = setOf("de", "del", "la", "las", "los", "y", "e")

    /** Devuelve el pago si el texto es un ingreso; null si no lo es. */
    fun analizar(textoCompleto: String): Pago? {
        val texto = textoCompleto.trim()
        val ingreso = INGRESO.find(texto) ?: return null
        if (EGRESO.containsMatchIn(texto)) return null

        var montos = MONTO_PESOS.findAll(texto).toList()
        if (montos.isEmpty()) montos = MONTO_SIN_SIGNO.findAll(texto).toList()
        // El monto más cercano a la frase de "te envió / recibiste".
        val elegido = montos.minByOrNull { Math.abs(it.range.first - ingreso.range.first) } ?: return null

        val numero = aNumero(elegido.groupValues[1]) ?: return null
        if (numero.signum() <= 0) return null
        val pesos = numero.setScale(0, RoundingMode.DOWN).toLong()
        val centavos = numero.subtract(BigDecimal(pesos)).movePointRight(2)
            .setScale(0, RoundingMode.HALF_UP).toInt()

        return Pago(pesos, centavos, buscarNombre(texto))
    }

    /** Frase que se dice en voz alta. */
    fun frase(pago: Pago, leerNombre: Boolean = true): String {
        val monto = StringBuilder()
        monto.append(if (pago.monto == 1L) "1 peso" else "${pago.monto} pesos")
        if (pago.centavos > 0) monto.append(" con ${pago.centavos} centavos")
        val quien = when {
            !leerNombre || pago.nombre == null -> ""
            pago.nombre.startsWith("el número") -> " del número" + pago.nombre.removePrefix("el número")
            else -> " de ${pago.nombre}"
        }
        return "Nequi. Recibiste $monto$quien."
    }

    private fun aNumero(crudo: String): BigDecimal? {
        val hayPunto = crudo.contains('.')
        val hayComa = crudo.contains(',')
        val limpio = when {
            hayPunto && hayComa ->
                if (crudo.lastIndexOf('.') > crudo.lastIndexOf(',')) crudo.replace(",", "")
                else crudo.replace(".", "").replace(',', '.')
            hayPunto ->
                if (Regex("[0-9]{1,3}(\\.[0-9]{3})+").matches(crudo)) crudo.replace(".", "") else crudo
            hayComa ->
                if (Regex("[0-9]{1,3}(,[0-9]{3})+").matches(crudo)) crudo.replace(",", "") else crudo.replace(',', '.')
            else -> crudo
        }
        return limpio.toBigDecimalOrNull()
    }

    private fun buscarNombre(texto: String): String? {
        val crudo = NOMBRE_A.find(texto)?.groupValues?.get(1)
            ?: NOMBRE_B.find(texto)?.groupValues?.get(1)
            ?: return null

        var nombre = crudo.replace(PREFIJOS, "").replace(Regex("\\s+"), " ").trim()
        if (nombre.length < 2) return null

        // Si es un número de celular, se dice por grupos de dígitos.
        val soloDigitos = nombre.replace(" ", "")
        if (soloDigitos.length == 10 && soloDigitos.all { it.isDigit() }) {
            return "el número ${soloDigitos.substring(0, 3)} ${soloDigitos.substring(3, 6)} " +
                "${soloDigitos.substring(6, 8)} ${soloDigitos.substring(8)}"
        }
        if (nombre.any { it.isDigit() }) return null

        val minus = nombre.lowercase(Locale("es", "CO"))
        if (minus == "nequi" || minus == "ti") return null
        if (minus.startsWith("tu ") || minus.startsWith("tus ") ||
            minus.startsWith("un ") || minus.startsWith("una ")
        ) return null

        nombre = capitalizar(nombre)
        return nombre
    }

    private fun capitalizar(s: String): String {
        val loc = Locale("es", "CO")
        return s.lowercase(loc)
            .split(" ")
            .filter { it.isNotEmpty() }
            .mapIndexed { i, palabra ->
                if (i > 0 && palabra in MINUSCULAS) palabra
                else palabra.replaceFirstChar { c -> c.titlecase(loc) }
            }
            .joinToString(" ")
    }
}
