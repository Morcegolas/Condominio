package pt.condominio.app.domain

import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToLong

private val PT = Locale("pt", "PT")

fun formatCents(cents: Long): String {
    val nf = NumberFormat.getNumberInstance(PT)
    nf.minimumFractionDigits = 2
    nf.maximumFractionDigits = 2
    return "${nf.format(cents / 100.0)} €"
}

/** Valor em cêntimos editável no formulário (ex.: "130,90"). */
fun centsToInput(cents: Long): String {
    val nf = NumberFormat.getNumberInstance(PT)
    nf.minimumFractionDigits = 2
    nf.maximumFractionDigits = 2
    return nf.format(cents / 100.0)
}

/** Números com separador de milhares: "1.234" ou "1.234.567". */
private val THOUSANDS = Regex("""^\d{1,3}(\.\d{3})+$""")

/** Número normalizado: "1234", "1234.5" ou "1234.56". */
private val NUMBER = Regex("""^\d+(\.\d{1,2})?$""")

/**
 * Aceita "1.234,56", "1234,56", "130.90", "1234" ou "1.234" (milhares).
 * Quando os dois separadores aparecem, o último é o decimal ("12,345.67"
 * em inglês também funciona). Devolve null se for inválido ou ambíguo
 * (ex.: "1,234" ou "1.2345").
 */
fun parseAmountToCents(text: String): Long? {
    val cleaned = text.replace("€", "").replace(" ", "").trim()
    if (cleaned.isEmpty()) return null

    val lastComma = cleaned.lastIndexOf(',')
    val lastDot = cleaned.lastIndexOf('.')
    val normalized = when {
        lastComma >= 0 && lastDot >= 0 ->
            if (lastComma > lastDot) cleaned.replace(".", "").replace(',', '.')
            else cleaned.replace(",", "")

        lastComma >= 0 -> {
            // Só vírgula: é o decimal em português. Três dígitos depois da
            // vírgula seriam "milhar em inglês" ou 3 decimais — dinheiro não
            // tem 3 decimais, por isso é ambíguo e rejeita-se.
            if (cleaned.substringAfterLast(',').length == 3) return null
            cleaned.replace(',', '.')
        }

        lastDot >= 0 -> {
            val decimals = cleaned.substringAfterLast('.')
            when {
                // "1.234" com grupos de 3 certos: milhares.
                decimals.length == 3 && THOUSANDS.matches(cleaned) -> cleaned.replace(".", "")
                // "130.90": decimal.
                decimals.length in 1..2 -> cleaned
                else -> return null
            }
        }

        else -> cleaned
    }
    if (!NUMBER.matches(normalized)) return null
    val value = normalized.toDoubleOrNull() ?: return null
    if (value <= 0) return null
    return (value * 100).roundToLong()
}

fun LocalDate.formatShort(): String = "$dayOfMonth ${monthShort(monthValue).lowercase(PT)} $year"

fun LocalDate.formatLong(): String = "$dayOfMonth de ${monthName(monthValue).lowercase(PT)} de $year"

fun formatKwh(kwh: Int): String {
    val nf = NumberFormat.getIntegerInstance(PT)
    return "${nf.format(kwh)} kWh"
}
