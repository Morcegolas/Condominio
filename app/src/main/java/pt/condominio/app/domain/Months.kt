package pt.condominio.app.domain

import java.time.YearMonth

val MONTH_NAMES = listOf(
    "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
    "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro",
)

val MONTH_SHORT = listOf(
    "Jan", "Fev", "Mar", "Abr", "Mai", "Jun",
    "Jul", "Ago", "Set", "Out", "Nov", "Dez",
)

fun monthName(month: Int): String = MONTH_NAMES[(month - 1).coerceIn(0, 11)]

fun monthShort(month: Int): String = MONTH_SHORT[(month - 1).coerceIn(0, 11)]

/** Codificação AAAAMM (ex.: 202512 = dezembro de 2025). */
fun ym(year: Int, month: Int): Int = year * 100 + month

fun Int.ymYear(): Int = this / 100

fun Int.ymMonth(): Int = this % 100

fun Int.ymLabel(): String = "${monthShort(ymMonth())} ${ymYear()}"

fun Int.ymLongLabel(): String = "${monthName(ymMonth())} ${ymYear()}"

fun YearMonth.toYm(): Int = ym(year, monthValue)

fun Int.toYearMonth(): YearMonth = YearMonth.of(ymYear(), ymMonth())

fun java.time.LocalDate.toYm(): Int = ym(year, monthValue)

/** Todos os meses entre dois AAAAMM, inclusive. Vazio se a ordem estiver invertida. */
fun monthsBetween(from: Int, to: Int): List<Int> {
    if (from <= 0 || to < from) return emptyList()
    val result = ArrayList<Int>()
    var y = from.ymYear()
    var m = from.ymMonth()
    while (result.size < 600) {
        val current = ym(y, m)
        if (current > to) break
        result.add(current)
        if (m == 12) {
            m = 1
            y++
        } else {
            m++
        }
    }
    return result
}

/** Ex.: "Dez–Jan", "Fev–Mai" ou "Dez 2025–Jan 2026" quando muda de ano. */
fun rangeLabel(from: Int, to: Int): String = when {
    from == to -> from.ymLongLabel()
    from.ymYear() == to.ymYear() -> "${monthShort(from.ymMonth())}–${monthShort(to.ymMonth())}"
    else -> "${from.ymLabel()}–${to.ymLabel()}"
}
