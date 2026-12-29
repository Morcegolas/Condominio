package pt.condominio.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatTest {

    @Test
    fun parseCommaDecimal() {
        assertEquals(13090L, parseAmountToCents("130,90"))
    }

    @Test
    fun parseThousandsWithComma() {
        assertEquals(123456L, parseAmountToCents("1.234,56"))
    }

    @Test
    fun parseDotDecimal() {
        assertEquals(13090L, parseAmountToCents("130.90"))
    }

    @Test
    fun parseEuroSuffix() {
        assertEquals(6545L, parseAmountToCents("65,45 €"))
    }

    @Test
    fun parseInvalid() {
        assertNull(parseAmountToCents(""))
        assertNull(parseAmountToCents("abc"))
        assertNull(parseAmountToCents("0"))
    }

    @Test
    fun formatCents() {
        assertEquals("130,90 €", formatCents(13090))
    }

    @Test
    fun parseDotAsThousands() {
        assertEquals(123_400L, parseAmountToCents("1.234"))
        assertEquals(123_456_700L, parseAmountToCents("1.234.567"))
    }

    @Test
    fun parseEnglishFormat() {
        assertEquals(1_234_567L, parseAmountToCents("12,345.67"))
    }

    @Test
    fun rejectsAmbiguousAmounts() {
        assertNull(parseAmountToCents("1,234"))
        assertNull(parseAmountToCents("1.2345"))
        assertNull(parseAmountToCents("1234.567"))
    }
}
