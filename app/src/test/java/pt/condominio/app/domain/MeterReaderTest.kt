package pt.condominio.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MeterReaderTest {

    /** Texto típico da fotografia de um contador Actaris (layout real). */
    private val meterText = """
        ACTARIS
        V. N. DE FAMALICAO
        PORTUGAL
        0 3 0 8 4 7
        kWh
        230 V
        15 (60) A
        50 Hz
        375 rot/kWh
        PROP. DA EDP
        No 33272028
        CE
        2003
        423.21/36
    """.trimIndent()

    @Test
    fun readsSpacedDigitsNearKwh() {
        assertEquals(30847, MeterReader.extractKwh(meterText))
    }

    @Test
    fun readsCompactDigits() {
        assertEquals(30847, MeterReader.extractKwh("ACTARIS\n030847\nkWh\n230 V"))
        assertEquals(30847, MeterReader.extractKwh("0-3-0-8-4-7 kWh"))
    }

    @Test
    fun readsFormattedNumber() {
        assertEquals(30847, MeterReader.extractKwh("30.847 kWh"))
    }

    @Test
    fun ignoresSerialAndPanelNumbers() {
        // Sem a leitura, só sobram o nº de série (8 dígitos), o ano e tensões.
        assertNull(MeterReader.extractKwh("No 33272028\nCE\n2003\n230 V\n50 Hz\n375 rot/kWh"))
    }

    @Test
    fun prefersReadingOverFourDigitYear() {
        assertEquals(30847, MeterReader.extractKwh("2003\n0 3 0 8 4 7\nkWh"))
    }

    @Test
    fun returnsNullWithoutDigits() {
        assertNull(MeterReader.extractKwh(""))
        assertNull(MeterReader.extractKwh("Olá, isto não é um contador"))
        assertNull(MeterReader.extractKwh("375 rot/kWh"))
    }

    @Test
    fun joinsDigitsSplitAcrossLines() {
        // O recorte do mostrador devolveu o primeiro dígito numa linha à parte.
        assertEquals(30837, MeterReader.extractKwh("3\n0837\nkWh"))
        assertEquals(30847, MeterReader.extractKwh("0 3\n0 8 4 7\nkWh"))
    }

    @Test
    fun toleratesNoiseBetweenDigits() {
        // Texto real do ML Kit na fotografia do contador (mostrador com reflexos).
        assertEquals(30837, MeterReader.extractKwh("3 \"0837\nkWh"))
        // A linha ruidosa do ecrã inteiro é marcada como não-limpa.
        val noisy = MeterReader.findCandidate("30 3\"37\nkWh")
        assertEquals(30337, noisy?.value)
        assertEquals(false, noisy?.clean)
        // Já uma linha limpa é aceite logo.
        val clean = MeterReader.findCandidate("0 3 08 4 7\nkWh")
        assertEquals(30847, clean?.value)
        assertEquals(true, clean?.clean)
    }
}
