package com.camstagdev.camstyling.lanzador

import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.pow

/**
 * La calculadora y las conversiones del buscador del cajón. Todo en el
 * teléfono, sin internet: "12*3+4", "(5+3)/2", "15% de 80", "10 km a mi",
 * "30 c en f", "2 gb a mb".
 */
object Calculadora {

    /** El resultado como texto ("= 40"), o null si no es una cuenta ni una conversión. */
    fun resolver(texto: String): String? {
        val t = texto.trim().lowercase()
        if (t.isEmpty()) return null
        convertir(t)?.let { return it }
        return calcular(t)?.let { "= ${formato(it)}" }
    }

    // --- Cuentas ---

    private val SOLO_CUENTA = Regex("^[0-9.,+\\-*/x×÷^%() ]+$")

    fun calcular(texto: String): Double? {
        var t = texto.replace(Regex("(\\d)\\s*% de\\s*"), "$1%*")
        if (!SOLO_CUENTA.matches(t)) return null
        // Tiene que haber al menos una operación entre números.
        if (!Regex("\\d\\s*[+\\-*/x×÷^%]").containsMatchIn(t)) return null
        t = t.replace(" ", "").replace('x', '*').replace('×', '*').replace('÷', '/').replace(',', '.')
        return runCatching { Lector(t).leer() }.getOrNull()?.takeIf { it.isFinite() }
    }

    /** Lee + - * / ^ % y paréntesis, con la precedencia de siempre. */
    private class Lector(private val s: String) {
        private var i = 0

        fun leer(): Double {
            val v = suma()
            require(i == s.length)
            return v
        }

        private fun suma(): Double {
            var v = producto()
            while (i < s.length && (s[i] == '+' || s[i] == '-')) {
                val op = s[i++]
                val b = producto()
                v = if (op == '+') v + b else v - b
            }
            return v
        }

        private fun producto(): Double {
            var v = potencia()
            while (i < s.length && (s[i] == '*' || s[i] == '/')) {
                val op = s[i++]
                val b = potencia()
                v = if (op == '*') v * b else v / b
            }
            return v
        }

        private fun potencia(): Double {
            val base = unario()
            if (i < s.length && s[i] == '^') {
                i++
                return base.pow(potencia())
            }
            return base
        }

        private fun unario(): Double {
            if (i < s.length && s[i] == '-') { i++; return -unario() }
            if (i < s.length && s[i] == '+') { i++; return unario() }
            var v = atomo()
            while (i < s.length && s[i] == '%') { i++; v /= 100 }
            return v
        }

        private fun atomo(): Double {
            if (i < s.length && s[i] == '(') {
                i++
                val v = suma()
                require(i < s.length && s[i] == ')')
                i++
                return v
            }
            val inicio = i
            while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
            require(i > inicio)
            return s.substring(inicio, i).toDouble()
        }
    }

    // --- Conversiones ---

    private enum class Tipo { LARGO, PESO, VOLUMEN, VELOCIDAD, DATOS, TIEMPO, TEMPERATURA }

    /** Unidad -> (tipo, cuánto vale en la unidad base del tipo). */
    private val UNIDADES: Map<String, Pair<Tipo, Double>> = buildMap {
        fun u(tipo: Tipo, valor: Double, vararg nombres: String) = nombres.forEach { put(it, tipo to valor) }
        u(Tipo.LARGO, 0.001, "mm", "milimetro", "milimetros")
        u(Tipo.LARGO, 0.01, "cm", "centimetro", "centimetros")
        u(Tipo.LARGO, 1.0, "m", "metro", "metros")
        u(Tipo.LARGO, 1000.0, "km", "kilometro", "kilometros")
        u(Tipo.LARGO, 0.0254, "in", "pulgada", "pulgadas")
        u(Tipo.LARGO, 0.3048, "ft", "pie", "pies")
        u(Tipo.LARGO, 0.9144, "yd", "yarda", "yardas")
        u(Tipo.LARGO, 1609.344, "mi", "milla", "millas")
        u(Tipo.PESO, 0.001, "mg")
        u(Tipo.PESO, 1.0, "g", "gramo", "gramos")
        u(Tipo.PESO, 1000.0, "kg", "kilo", "kilos", "kilogramo", "kilogramos")
        u(Tipo.PESO, 28.349523125, "oz", "onza", "onzas")
        u(Tipo.PESO, 453.59237, "lb", "lbs", "libra", "libras")
        u(Tipo.PESO, 1_000_000.0, "t", "tonelada", "toneladas")
        u(Tipo.VOLUMEN, 0.001, "ml", "mililitro", "mililitros")
        u(Tipo.VOLUMEN, 1.0, "l", "litro", "litros")
        u(Tipo.VOLUMEN, 3.785411784, "gal", "galon", "galones")
        u(Tipo.VOLUMEN, 0.0295735295625, "floz")
        u(Tipo.VOLUMEN, 0.24, "taza", "tazas")
        u(Tipo.VELOCIDAD, 1.0, "km/h", "kmh", "kph")
        u(Tipo.VELOCIDAD, 1.609344, "mph")
        u(Tipo.VELOCIDAD, 3.6, "m/s")
        u(Tipo.VELOCIDAD, 1.852, "nudo", "nudos", "kn")
        u(Tipo.DATOS, 1.0, "b", "byte", "bytes")
        u(Tipo.DATOS, 1024.0, "kb")
        u(Tipo.DATOS, 1024.0 * 1024, "mb")
        u(Tipo.DATOS, 1024.0 * 1024 * 1024, "gb")
        u(Tipo.DATOS, 1024.0 * 1024 * 1024 * 1024, "tb")
        u(Tipo.TIEMPO, 1.0, "s", "seg", "segundo", "segundos")
        u(Tipo.TIEMPO, 60.0, "min", "minuto", "minutos")
        u(Tipo.TIEMPO, 3600.0, "h", "hora", "horas")
        u(Tipo.TIEMPO, 86400.0, "dia", "dias")
        u(Tipo.TIEMPO, 604800.0, "semana", "semanas")
        u(Tipo.TEMPERATURA, 0.0, "c", "°c", "celsius", "centigrados")
        u(Tipo.TEMPERATURA, 0.0, "f", "°f", "fahrenheit")
        u(Tipo.TEMPERATURA, 0.0, "k", "kelvin")
    }

    private val CONVERSION = Regex("^(-?[0-9]+(?:[.,][0-9]+)?)\\s*([^\\s0-9]+)\\s+(?:a|en|to|->)\\s+(\\S+)$")

    private fun convertir(texto: String): String? {
        val m = CONVERSION.find(sinTildes(texto)) ?: return null
        val (numero, de, a) = m.destructured
        val valor = numero.replace(',', '.').toDoubleOrNull() ?: return null
        val (tipoDe, baseDe) = UNIDADES[de] ?: return null
        val (tipoA, baseA) = UNIDADES[a] ?: return null
        if (tipoDe != tipoA) return null
        val resultado = if (tipoDe == Tipo.TEMPERATURA) {
            temperatura(valor, de.removePrefix("°").first(), a.removePrefix("°").first())
        } else {
            valor * baseDe / baseA
        }
        return "${formato(valor)} $de = ${formato(resultado)} $a"
    }

    private fun temperatura(v: Double, de: Char, a: Char): Double {
        val celsius = when (de) { 'f' -> (v - 32) * 5 / 9; 'k' -> v - 273.15; else -> v }
        return when (a) { 'f' -> celsius * 9 / 5 + 32; 'k' -> celsius + 273.15; else -> celsius }
    }

    private fun sinTildes(t: String) = java.text.Normalizer.normalize(t, java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

    /** Hasta 10 cifras, sin ceros de más. */
    fun formato(v: Double): String =
        BigDecimal(v).round(MathContext(10)).stripTrailingZeros().toPlainString().let { if (it == "-0") "0" else it }
}
