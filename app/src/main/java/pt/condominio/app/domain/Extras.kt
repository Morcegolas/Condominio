package pt.condominio.app.domain

import pt.condominio.app.data.model.ExtraItem
import pt.condominio.app.data.model.KIND_CONDOMINIO
import pt.condominio.app.data.model.Payment
import java.time.LocalDate
import kotlin.math.roundToLong

/**
 * Extras (obras, seguros, desvios…) de cada pagamento.
 *
 * 1. Pagamentos novos/convertidos: lista explícita [Payment.extras] (nome + valor).
 * 2. Pagamentos antigos só com nota: a diferença entre o valor pago e a quota
 *    normal do ano × meses cobertos. Se a nota tiver várias descrições (ex.:
 *    "Impermeabilização (11/14). Seguro da garagem."), o valor da primeira é
 *    estimado pelos outros pagamentos da mesma despesa (ex.: outras prestações
 *    da impermeabilização) e o restante fica para as restantes linhas.
 *
 * A quota mensal normal é inferida dos pagamentos do ano sem nota nem extras
 * (valor por mês mais comum); se não houver, o menor valor por mês dos pagos.
 */
object ExtrasCalculator {

    /** Uma despesa de extras agregada por ano (ex.: todas as prestações de uma obra). */
    data class ExtraExpense(val name: String, val amountCents: Long)

    /** Total de extras de um pagamento (soma dos itens). */
    fun extrasCents(payment: Payment, all: List<Payment>): Long =
        itemsFor(payment, all).sumOf { it.amountCents }

    /** Extras por ano (ano da data do pagamento, como no Histórico). Só anos com extras. */
    fun extrasByYear(payments: List<Payment>): Map<Int, Long> =
        payments.asSequence()
            .filter { it.paid && it.kind == KIND_CONDOMINIO }
            .groupBy { yearOf(it) }
            .mapValues { (_, list) -> list.sumOf { extrasCents(it, payments) } }
            .filterValues { it > 0 }

    /**
     * Maiores despesas de extras por ano (até [limit]), agrupadas pelo nome
     * sem a indicação de prestação ("(1, 2/14)", "(11/14)" etc.).
     */
    fun topExpensesByYear(payments: List<Payment>, limit: Int = 2): Map<Int, List<ExtraExpense>> {
        val result = HashMap<Int, List<ExtraExpense>>()
        val byYear = payments.filter { it.paid && it.kind == KIND_CONDOMINIO }.groupBy { yearOf(it) }
        for ((year, list) in byYear) {
            data class Acc(val name: String, var amount: Long)
            val grouped = LinkedHashMap<String, Acc>()
            for (p in list) {
                for (item in itemsFor(p, payments)) {
                    if (item.amountCents <= 0) continue
                    val display = baseName(item.name).ifEmpty { "Outros extras" }
                    val acc = grouped.getOrPut(display.lowercase()) { Acc(display, 0L) }
                    acc.amount += item.amountCents
                }
            }
            val top = grouped.values
                .map { ExtraExpense(it.name, it.amount) }
                .sortedByDescending { it.amountCents }
                .take(limit)
            if (top.isNotEmpty()) result[year] = top
        }
        return result
    }

    /** Itens de extras de um pagamento (lista explícita ou derivada da nota antiga). */
    fun itemsFor(payment: Payment, all: List<Payment>): List<ExtraItem> {
        if (!payment.paid || payment.kind != KIND_CONDOMINIO) return emptyList()

        payment.extras?.let { list ->
            return list.map { it.copy(amountCents = it.amountCents.coerceAtLeast(0)) }
                .filter { it.amountCents > 0 }
        }

        val extra = legacyExtra(payment, all)
        if (extra <= 0) return emptyList()
        val names = extraNames(payment.note)
        if (names.isEmpty()) return listOf(ExtraItem("Outros extras", extra))
        if (names.size == 1) return listOf(ExtraItem(names[0], extra))

        // Várias descrições na mesma nota: estima a primeira pelos pagamentos
        // iguais (uma só descrição) e o restante vai para as outras linhas.
        val primary = names[0]
        val others = names.drop(1)
        val estimated = comparablePrimaryAmount(payment, primary, all)?.coerceAtMost(extra)
        val primaryAmount = estimated ?: extra
        val result = mutableListOf(ExtraItem(primary, primaryAmount))
        val remaining = extra - primaryAmount
        if (remaining > 0) {
            val share = remaining / others.size
            var rest = remaining - share * others.size
            others.forEach { name ->
                val value = share + if (rest > 0) { rest -= 1; 1 } else 0
                if (value > 0) result += ExtraItem(name, value)
            }
        }
        return result
    }

    /** Total de extras à moda antiga: valor explícito (extrasCents) ou diferença pela nota. */
    private fun legacyExtra(payment: Payment, all: List<Payment>): Long {
        payment.extrasCents?.let { return it.coerceAtLeast(0) }
        if (payment.note.isBlank()) return 0
        val months = monthsBetween(payment.monthFrom, payment.monthTo).size
        if (months == 0) return 0
        val base = monthlyBase(yearOf(payment), all) ?: return 0
        return (payment.amountCents - base * months).coerceAtLeast(0)
    }

    /** Valor mais comum dos extras de pagamentos do ano com uma só descrição da mesma despesa. */
    private fun comparablePrimaryAmount(payment: Payment, primaryName: String, all: List<Payment>): Long? {
        val key = baseName(primaryName).lowercase()
        val year = yearOf(payment)
        val amounts = all.asSequence()
            .filter { it.paid && it.kind == KIND_CONDOMINIO && it !== payment && it.extras == null }
            .filter { yearOf(it) == year }
            .filter { p ->
                val names = extraNames(p.note)
                names.size == 1 && baseName(names[0]).lowercase() == key
            }
            .map { legacyExtra(it, all) }
            .filter { it > 0 }
            .toList()
        if (amounts.isEmpty()) return null
        val frequency = amounts.groupingBy { it }.eachCount()
        return frequency.maxWithOrNull(compareBy<Map.Entry<Long, Int>> { it.value }.thenBy { it.key })?.key
    }

    /** Quota mensal normal (em cêntimos) inferida para o ano indicado. */
    fun monthlyBase(year: Int, all: List<Payment>): Long? {
        // Pagamentos com extras (explícitos ou em itens) não definem a quota normal.
        val candidates = all.filter {
            it.paid && it.kind == KIND_CONDOMINIO && it.extrasCents == null &&
                it.extras.isNullOrEmpty() && yearOf(it) == year
        }
        val rates = HashMap<Long, Int>()
        for (p in candidates) {
            if (p.note.isNotBlank()) continue
            val months = monthsBetween(p.monthFrom, p.monthTo).size
            if (months > 0) {
                val rate = (p.amountCents.toDouble() / months).roundToLong()
                rates[rate] = (rates[rate] ?: 0) + 1
            }
        }
        rates.maxWithOrNull(
            compareBy<Map.Entry<Long, Int>> { it.value }.thenBy { it.key },
        )?.let { return it.key }

        // Sem pagamentos sem nota nesse ano: usa o menor valor por mês dos pagos.
        return candidates.asSequence()
            .mapNotNull { p ->
                val months = monthsBetween(p.monthFrom, p.monthTo).size
                if (months > 0) (p.amountCents.toDouble() / months).roundToLong() else null
            }
            .minOrNull()
    }

    /** Nome da despesa sem a indicação de prestação no fim ("(1, 2/14)" etc.). */
    fun baseName(name: String): String =
        name.trim()
            .replace(Regex("""\s*\([^)]*\)\s*\.?$"""), "")
            .trimEnd('.', ';', ',', ' ')
            .ifEmpty { name.trim() }

    /** Nomes das despesas numa nota (uma por linha), sem pontuação final. */
    private fun extraNames(note: String): List<String> =
        note.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { it.trimEnd('.', ';', ',', ' ') }
            .filter { it.isNotEmpty() }

    private fun yearOf(payment: Payment): Int = LocalDate.ofEpochDay(payment.dateEpochDay).year
}

/**
 * Texto de extras de um pagamento para listas/detalhes: itens com valores
 * ("Impermeabilização (11/14) (158,72 €) · Seguro da garagem (13,97 €)") ou,
 * se for um registo antigo sem itens, a nota.
 */
fun Payment.extrasSummary(): String? {
    val items = extras.orEmpty().filter { it.amountCents > 0 }
    if (items.isNotEmpty()) {
        return items.joinToString(" · ") {
            "${it.name.ifBlank { "Extras" }} (${formatCents(it.amountCents)})"
        }
    }
    return note.takeIf { it.isNotBlank() }
}
