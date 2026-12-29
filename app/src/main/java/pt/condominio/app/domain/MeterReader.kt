package pt.condominio.app.domain

/**
 * Extrai a leitura (kWh) do texto reconhecido numa fotografia de contador.
 *
 * Os contadores têm uma linha de dígitos (por ex. "0 3 0 8 4 7", "030847" ou
 * "30.847") junto à unidade "kWh", e outros números no painel: tensão,
 * corrente, frequência, rotações, número de série e ano. A escolha dá
 * prioridade a números de 5 a 7 dígitos, em linha só com números e perto de
 * "kWh"; o número de série (8 dígitos), os valores pequenos e linhas com
 * "/" ou letras são descartados.
 */
object MeterReader {

    /** Leitura extraída e se o texto estava limpo (só dígitos e separadores . espaço -). */
    data class Candidate(val value: Int, val clean: Boolean)

    /**
     * Sequência de 4 a 8 dígitos, com separadores simples (espaço, ponto,
     * hífen) ou ruído típico do OCR entre dígitos (aspas, apóstrofo, etc.).
     */
    private val CANDIDATE = Regex("""(?<![0-9])[0-9](?:[ .\-"'`,_]*[0-9])*(?![0-9])""")

    /** Linha só com números e separadores (incluindo ruído de OCR). */
    private val NUMERIC_LINE = Regex("""^[0-9 .\-"'`,_]+$""")

    private const val CLEAN_SEPARATORS = " .-"

    fun extractKwh(ocrText: String): Int? = findCandidate(ocrText)?.value

    fun findCandidate(ocrText: String): Candidate? {
        val lines = ocrText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null

        var best: Scored? = null

        fun kwhNear(from: Int, to: Int): Boolean =
            lines.subList(maxOf(0, from - 1), minOf(lines.size, to + 2))
                .any { it.contains("kwh", ignoreCase = true) }

        fun evaluate(text: String, lineIndex: Int, nearKwh: Boolean) {
            // Linhas com "/" (ex.: "375 rot/kWh", "423.21/36") nunca são a leitura.
            if ('/' in text) return
            val numericLine = NUMERIC_LINE.matches(text)

            for (match in CANDIDATE.findAll(text)) {
                val raw = match.value
                val digits = raw.filter { it.isDigit() }
                if (digits.length !in 4..7) continue

                val clean = raw.all { it.isDigit() || it in CLEAN_SEPARATORS }
                var score = if (digits.length >= 5) 4 else 1
                if (numericLine) score += 2 else score -= 1
                if (nearKwh) score += 3

                val value = digits.toIntOrNull() ?: continue
                if (value <= 0) continue

                val candidate = Scored(Candidate(value, clean), digits.length, score, lineIndex)
                val current = best
                if (current == null || candidate.isBetterThan(current)) best = candidate
            }
        }

        for ((index, line) in lines.withIndex()) {
            evaluate(line, index, kwhNear(index, index))

            // O OCR às vezes separa os dígitos do mostrador em linhas seguidas
            // ("3" e "0837"): junta linhas consecutivas só com números.
            if (NUMERIC_LINE.matches(line)) {
                var merged = line
                var j = index + 1
                while (j < lines.size && NUMERIC_LINE.matches(lines[j])) {
                    merged = "$merged ${lines[j]}"
                    val digits = merged.count { it.isDigit() }
                    if (digits > 7) break
                    if (digits >= 4) evaluate(merged, index, kwhNear(index, j))
                    j++
                }
            }
        }
        return best?.takeIf { it.score >= 4 }?.candidate
    }

    private data class Scored(val candidate: Candidate, val digits: Int, val score: Int, val line: Int) {
        fun isBetterThan(other: Scored): Boolean =
            compareValuesBy(this, other, { it.score }, { it.digits }, { -it.line }) > 0
    }
}
