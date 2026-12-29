package pt.condominio.app.domain

import pt.condominio.app.data.model.KIND_CONDOMINIO
import pt.condominio.app.data.model.Payment
import java.time.LocalDate

/**
 * Decide o que dizer no lembrete mensal, olhando só para meses já fechados
 * (até ao mês anterior):
 * - meses com pagamento registado mas ainda não pago ("está por pagar");
 * - meses sem qualquer pagamento registado ("ainda não tem pagamento registado").
 * Pagamentos já pagos não são mencionados; registos do tipo Luz não entram.
 */
data class ReminderPlan(
    /** Meses fechados (AAAAMM) cobertos apenas por pagamentos "Por pagar". */
    val pendingMonths: List<Int>,
    /** Total em dívida dos pagamentos "Por pagar" que cobrem esses meses. */
    val pendingTotalCents: Long,
    /** Meses fechados sem qualquer pagamento registado. */
    val unregisteredMonths: List<Int>,
) {
    val isEmpty: Boolean get() = pendingMonths.isEmpty() && unregisteredMonths.isEmpty()

    fun message(): String? {
        if (isEmpty) return null
        val parts = mutableListOf<String>()
        if (pendingMonths.isNotEmpty()) {
            val verb = if (pendingMonths.size == 1) "está" else "estão"
            parts += "${monthListLabel(pendingMonths)} $verb por pagar (${formatCents(pendingTotalCents)})."
        }
        if (unregisteredMonths.isNotEmpty()) {
            val verb = if (unregisteredMonths.size == 1) "não tem" else "não têm"
            parts += "${monthListLabel(unregisteredMonths)} ainda $verb pagamento registado."
        }
        return parts.joinToString(" ")
    }
}

/** Planeia o lembrete para o dia [today] com os [payments] existentes. */
fun reminderPlan(today: LocalDate, payments: List<Payment>): ReminderPlan {
    val previous = today.minusMonths(1)
    val closedMonths = (1..previous.monthValue).map { ym(previous.year, it) }
    val condominio = payments.filter { it.kind == KIND_CONDOMINIO }

    val pendingMonths = mutableListOf<Int>()
    val unregisteredMonths = mutableListOf<Int>()
    val pendingIndexes = mutableSetOf<Int>()

    for (month in closedMonths) {
        val covering = condominio.withIndex().filter { (_, p) ->
            monthsBetween(p.monthFrom, p.monthTo).contains(month)
        }
        when {
            // Já pago: não se menciona.
            covering.any { it.value.paid } -> Unit
            // Sem qualquer registo: convite a registar, não afirma dívida.
            covering.isEmpty() -> unregisteredMonths += month
            // Registado como "Por pagar": agora sim, está por pagar.
            else -> {
                pendingMonths += month
                covering.filter { !it.value.paid }.forEach { pendingIndexes += it.index }
            }
        }
    }

    val pendingTotal = pendingIndexes.sumOf { condominio[it].amountCents }
    return ReminderPlan(pendingMonths, pendingTotal, unregisteredMonths)
}

/** Ex.: "Novembro", "Novembro e Dezembro", "Outubro, Novembro e Dezembro". */
private fun monthListLabel(months: List<Int>): String = when (months.size) {
    1 -> monthName(months.first().ymMonth())
    2 -> "${monthName(months[0].ymMonth())} e ${monthName(months[1].ymMonth())}"
    else -> months.dropLast(1).joinToString(", ") { monthName(it.ymMonth()) } +
        " e " + monthName(months.last().ymMonth())
}
