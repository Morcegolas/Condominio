package pt.condominio.app.domain

import pt.condominio.app.data.model.ExtraItem
import java.text.Normalizer

/**
 * Extrai o valor, o mês e os extras de um email/PDF do condomínio.
 * Ex.: "Total em débito: 65,45", "Quota do orçamento - Outubro / 2026" e
 * linhas discriminadas como
 * "P - 4º ESQ  Q 9663  Impermeabilização da Cobertura (14 prest)  01-12-2023  09-12-2023  148,91".
 */
object SharedEmailParser {

    data class Draft(
        val amountCents: Long?,
        val month: Int?,
        /** Extras lidos das linhas da tabela (nome + valor somado das frações). */
        val extras: List<ExtraItem> = emptyList(),
    )

    private val MONTH_NAMES = listOf(
        "janeiro", "fevereiro", "marco", "abril", "maio", "junho",
        "julho", "agosto", "setembro", "outubro", "novembro", "dezembro",
    )

    /** Linha da tabela: Fração | Doc nº | Descritivo | Emissão | Vencimento | Valor. */
    private val ITEM_ROW = Regex(
        """^\s*(.+?)\s+([A-Z])\s+(\d{3,})\s+(.+?)\s+(\d{2}-\d{2}-\d{4})\s+(\d{2}-\d{2}-\d{4})\s+([\d.]+,\d{2})\s*$""",
    )

    /** Quota normal do mês: "Quota do orçamento …" / "Quota do fundo comum de reserva …". */
    private val BASE_QUOTA = Regex("""^quota\s+do\s+(orcamento|fundo\s+comum\s+de\s+reserva)\b""")

    fun parse(text: String): Draft? {
        if (text.isBlank()) return null
        val normalized = normalize(text)
        val amount = totalAmount(normalized) ?: sumAmounts(text)
        val month = monthFromDescription(normalized) ?: monthFromDate(normalized)
        val extras = parseExtras(text)
        if (amount == null && month == null && extras.isEmpty()) return null
        return Draft(amount, month, extras)
    }

    private fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")

    private fun totalAmount(normalized: String): Long? {
        val match = Regex("total\\s+em\\s+debito\\s*:?\\s*([\\d.,]+)").find(normalized) ?: return null
        return parseAmountToCents(match.groupValues[1])
    }

    /** Se o total vier ocultado, soma os valores da tabela. */
    private fun sumAmounts(text: String): Long? {
        val values = Regex("\\d{1,3}(?:\\.\\d{3})*,\\d{2}|\\d+,\\d{2}")
            .findAll(text)
            .mapNotNull { parseAmountToCents(it.value) }
            .toList()
        return if (values.isEmpty()) null else values.sum()
    }

    private fun monthFromDescription(normalized: String): Int? {
        MONTH_NAMES.forEachIndexed { index, name ->
            val match = Regex("$name\\s*(?:/|de)\\s*(20\\d{2})").find(normalized)
            if (match != null) return ym(match.groupValues[1].toInt(), index + 1)
        }
        return null
    }

    private fun monthFromDate(normalized: String): Int? {
        val match = Regex("(\\d{2})-(\\d{2})-(20\\d{2})").find(normalized) ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        if (month !in 1..12) return null
        return ym(match.groupValues[3].toInt(), month)
    }

    /**
     * Extras das linhas discriminadas: tudo o que não seja a quota normal do
     * mês ("Quota do orçamento…" / "Quota do fundo comum de reserva…"), com os
     * valores das frações do mesmo descritivo somados.
     */
    private fun parseExtras(text: String): List<ExtraItem> {
        val byKey = LinkedHashMap<String, Pair<String, Long>>()
        for (rawLine in text.lines()) {
            val match = ITEM_ROW.matchEntire(rawLine.trim()) ?: continue
            val description = match.groupValues[4].trim()
            if (isBaseQuota(description)) continue
            val value = parseAmountToCents(match.groupValues[7]) ?: continue
            val key = normalize(description)
            val current = byKey[key]
            byKey[key] = if (current == null) {
                description to value
            } else {
                current.first to (current.second + value)
            }
        }
        return byKey.values.map { (name, cents) -> ExtraItem(name, cents) }
    }

    private fun isBaseQuota(description: String): Boolean =
        BASE_QUOTA.containsMatchIn(normalize(description).trim())
}
