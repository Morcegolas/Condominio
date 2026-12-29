package pt.condominio.app.domain

import pt.condominio.app.data.model.Payment

enum class CoverageStatus { NONE, PAID, DUPLICATE }

data class MonthCoverage(val month: Int, val count: Int) {
    val status: CoverageStatus
        get() = when {
            count == 0 -> CoverageStatus.NONE
            count == 1 -> CoverageStatus.PAID
            else -> CoverageStatus.DUPLICATE
        }
}

/** Quantos pagamentos (pagos) cobrem cada mês do ano indicado. */
fun coverageForYear(payments: List<Payment>, year: Int): List<MonthCoverage> {
    val counts = IntArray(13)
    payments.asSequence().filter { it.paid }.forEach { payment ->
        for (month in monthsBetween(payment.monthFrom, payment.monthTo)) {
            if (month.ymYear() == year) counts[month.ymMonth()]++
        }
    }
    return (1..12).map { MonthCoverage(it, counts[it]) }
}
