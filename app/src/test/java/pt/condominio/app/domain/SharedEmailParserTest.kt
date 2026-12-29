package pt.condominio.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedEmailParserTest {

    private val statement = """
        Data: 21 de outubro de 2026

        Exmo(a) Sr(a)

        Encontram-se em pagamento as quotas de condomínio a seguir discriminadas.

        Fração      Doc nº   Descritivo                                              Emissão     Vencimento  Valor (€)
        P - 4º ESQ  Q 13199   Quota do orçamento - Outubro / 2026                      01-10-2026  09-10-2026  55,64
        V16 - GAR 16 Q 13220  Quota do orçamento - Outubro / 2026                      01-10-2026  09-10-2026  3,86
        P - 4º ESQ  Q 13239   Quota do fundo comum de reserva - Outubro / 2026        01-10-2026  09-10-2026  5,56
        V16 - GAR 16 Q 13260  Quota do fundo comum de reserva - Outubro / 2026        01-10-2026  09-10-2026  0,39

        Total em débito: 65,45

        A Administração do Condomínio
    """.trimIndent()

    @Test
    fun parsesTotalAndMonth() {
        val draft = SharedEmailParser.parse(statement)
        assertEquals(6545L, draft?.amountCents)
        assertEquals(202610, draft?.month)
    }

    @Test
    fun sumsValuesWhenTotalIsMissing() {
        val withoutTotal = statement.lines().filterNot { it.contains("Total em débito") }.joinToString("\n")
        val draft = SharedEmailParser.parse(withoutTotal)
        assertEquals(6545L, draft?.amountCents)
    }

    @Test
    fun fallsBackToDates() {
        val draft = SharedEmailParser.parse("Vencimento 09-11-2026, valor 12,34")
        assertEquals(202611, draft?.month)
        assertEquals(1234L, draft?.amountCents)
    }

    @Test
    fun toleratesExtraSpaces() {
        val draft = SharedEmailParser.parse("Total   em   débito:   65,45")
        assertEquals(6545L, draft?.amountCents)
    }

    @Test
    fun returnsNullForGarbage() {
        assertNull(SharedEmailParser.parse("Olá, tudo bem?"))
    }

    /** Extrato discriminado (relatório de dívida) com quotas normais e extras. */
    private val itemizedStatement = """
        Fração      Doc nº   Descritivo                                              Emissão     Vencimento  Valor (€)
        P - 4º ESQ  Q 9663   Impermeabilização da Cobertura (14 prest)               01-12-2023  09-12-2023  148,91
        V16 - GAR 16 Q 9684  Impermeabilização da Cobertura (14 prest)               01-12-2023  09-12-2023  9,81
        P - 4º ESQ  Q 9946   Quota do orçamento - Dezembro                          01-12-2023  09-12-2023  47,31
        V16 - GAR 16 Q 9967  Quota do orçamento - Dezembro                          01-12-2023  09-12-2023  2,97
        P - 4º ESQ  Q 9986   Quota do fundo comum de reserva - Dezembro / 2023     01-12-2023  09-12-2023  4,73
        V16 - GAR 16 Q 10007 Quota do fundo comum de reserva - Dezembro / 2023     01-12-2023  09-12-2023  0,30
        P - 4º ESQ  E 10012  Quota do orçamento - Outubro                           30-11-2023  08-12-2023  224,98
        P - 4º ESQ  Q 9703   Impermeabilização da Cobertura (14 prest)               01-01-2024  09-01-2024  148,91
        V16 - GAR 16 Q 9724  Impermeabilização da Cobertura (14 prest)               01-01-2024  09-01-2024  9,81
        P - 4º ESQ  Q 10028  Quota do orçamento - Janeiro / 2024                    01-01-2024  09-01-2024  52,71
        V16 - GAR 16 Q 10049 Quota do orçamento - Janeiro / 2024                    01-01-2024  09-01-2024  3,37
        P - 4º ESQ  Q 10068  Quota do fundo comum de reserva - Janeiro / 2024      01-01-2024  09-01-2024  5,27
        V16 - GAR 16 Q 10089 Quota do fundo comum de reserva - Janeiro / 2024      01-01-2024  09-01-2024  0,34
        P - 4º ESQ  Q 10108  Retroativos do orçamento Janeiro 2024                  01-01-2024  09-01-2024  5,40
        V16 - GAR 16 Q 10129 Retroativos do orçamento Janeiro 2024                  01-01-2024  09-01-2024  0,40
        P - 4º ESQ  Q 10148  Retroativos do fundo de reserva Janeiro 2024           01-01-2024  09-01-2024  0,54
        V16 - GAR 16 Q 10169 Retroativos do fundo de reserva Janeiro 2024           01-01-2024  09-01-2024  0,04
        P - 4º ESQ  Q 9743   Impermeabilização da Cobertura (14 prest)               01-02-2024  09-02-2024  148,91
        V16 - GAR 16 Q 9764  Impermeabilização da Cobertura (14 prest)               01-02-2024  09-02-2024  9,81
        P - 4º ESQ  Q 10188  Quota do orçamento - Fevereiro / 2024                  01-02-2024  09-02-2024  52,71
        V16 - GAR 16 Q 10209 Quota do orçamento - Fevereiro / 2024                  01-02-2024  09-02-2024  3,37
        P - 4º ESQ  Q 10228  Quota do fundo comum de reserva - Fevereiro / 2024    01-02-2024  09-02-2024  5,27
        V16 - GAR 16 Q 10249 Quota do fundo comum de reserva - Fevereiro / 2024    01-02-2024  09-02-2024  0,34
        P - 4º ESQ  Q 10988  Desvio Orçamento 2022/2023                             01-02-2024  09-02-2024  135,24
        V16 - GAR 16 Q 11009 Desvio Orçamento 2022/2023                             01-02-2024  09-02-2024  11,34
        Total em débito: 1.032,79
    """.trimIndent()

    @Test
    fun extractsExtrasFromItemizedStatement() {
        val draft = SharedEmailParser.parse(itemizedStatement)
        assertEquals(103_279L, draft?.amountCents)
        assertEquals(202401, draft?.month)
        // Só os extras: as quotas normais (orçamento / fundo comum) ficam de fora.
        // Valores das duas frações somados, por descritivo.
        assertEquals(
            listOf(
                "Impermeabilização da Cobertura (14 prest)" to 47_616L,
                "Retroativos do orçamento Janeiro 2024" to 580L,
                "Retroativos do fundo de reserva Janeiro 2024" to 58L,
                "Desvio Orçamento 2022/2023" to 14_658L,
            ),
            draft?.extras?.map { it.name to it.amountCents },
        )
    }

    @Test
    fun simpleStatementHasNoExtras() {
        val draft = SharedEmailParser.parse(statement)
        assertTrue(draft?.extras.isNullOrEmpty())
    }
}
