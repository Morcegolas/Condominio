package pt.condominio.app.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import pt.condominio.app.data.model.ExtraItem
import pt.condominio.app.data.model.KIND_LUZ
import pt.condominio.app.data.model.Payment
import pt.condominio.app.data.model.Reading
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupManagerTest {

    @get:Rule
    val folder = TemporaryFolder()

    // ------------------------------------------------------------ helpers

    private fun zip(vararg entries: Pair<String, ByteArray>): ByteArrayInputStream {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { out ->
            entries.forEach { (name, content) ->
                out.putNextEntry(ZipEntry(name))
                out.write(content)
                out.closeEntry()
            }
        }
        return ByteArrayInputStream(bytes.toByteArray())
    }

    private fun paymentJson(attachment: String? = null): JSONObject =
        JSONObject()
            .put("dateEpochDay", 20_000L)
            .put("amountCents", 100L)
            .put("paid", true)
            .put("monthFrom", 202612)
            .put("monthTo", 202612)
            .put("note", "")
            .put("kind", 0)
            .apply { if (attachment != null) put("attachment", attachment) }

    private fun backupJson(vararg payments: JSONObject): ByteArray =
        JSONObject()
            .put("version", 1)
            .put("payments", JSONArray().apply { payments.forEach { put(it) } })
            .toString()
            .toByteArray()

    // ------------------------------------------------------------ testes

    @Test
    fun roundTrip() {
        val sourceAtts = folder.newFolder("src_atts")
        val sourceReads = folder.newFolder("src_reads")
        val att = File(sourceAtts, "att_1.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val photo = File(sourceReads, "leitura_1.jpg").apply { writeBytes(byteArrayOf(4, 5)) }

        val payments = listOf(
            Payment(
                dateEpochDay = LocalDate.of(2026, 12, 1).toEpochDay(),
                amountCents = 14_080,
                paid = true,
                monthFrom = 202612,
                monthTo = 202612,
                note = "Desvio",
                attachmentPath = att.absolutePath,
                kind = KIND_LUZ,
                kwh = 4321,
                extrasCents = 5_000,
                extras = listOf(
                    ExtraItem("Impermeabilização da cobertura (11/14)", 15_872),
                    ExtraItem("Seguro da garagem", 1_397),
                ),
            ),
        )
        val readings = listOf(
            Reading(
                dateEpochDay = LocalDate.of(2026, 12, 27).toEpochDay(),
                kwh = 1234,
                photoPath = photo.absolutePath,
                email = "a@b.pt",
                message = "Leitura",
                sent = true,
            ),
        )

        val out = ByteArrayOutputStream()
        writeBackupZip(out, payments, readings, "Teste")

        // Restaura para pastas novas (simula outro telemóvel).
        val targetAtts = folder.newFolder("atts")
        val targetReads = folder.newFolder("reads")
        val data = restoreBackupFiles(ByteArrayInputStream(out.toByteArray()), targetAtts, targetReads)

        val payment = data.payments.single()
        assertEquals(14_080L, payment.amountCents)
        assertEquals(202612, payment.monthFrom)
        assertEquals("Desvio", payment.note)
        assertEquals(KIND_LUZ, payment.kind)
        assertEquals(4321, payment.kwh)
        assertEquals(5_000L, payment.extrasCents)
        assertEquals(
            listOf(
                ExtraItem("Impermeabilização da cobertura (11/14)", 15_872),
                ExtraItem("Seguro da garagem", 1_397),
            ),
            payment.extras,
        )
        assertNotNull(payment.attachmentPath)
        assertArrayEquals(byteArrayOf(1, 2, 3), File(payment.attachmentPath!!).readBytes())

        val reading = data.readings.single()
        assertEquals(1234, reading.kwh)
        assertEquals("a@b.pt", reading.email)
        assertTrue(reading.sent)
        assertNotNull(reading.photoPath)
        assertArrayEquals(byteArrayOf(4, 5), File(reading.photoPath!!).readBytes())
    }

    @Test
    fun rejectsPathTraversal() {
        val atts = folder.newFolder("atts")
        // O alvo que uma entrada maliciosa tentaria alcançar, fora da pasta dos anexos.
        val outside = File(folder.root.parentFile, "outside-traversal-test.txt")
        outside.delete()

        val input = zip(
            "attachments/../../outside-traversal-test.txt" to byteArrayOf(9),
            "backup.json" to backupJson(
                paymentJson(attachment = "../../outside-traversal-test.txt"),
            ),
        )

        val data = restoreBackupFiles(input, atts, folder.newFolder("reads"))

        assertEquals(1, data.payments.size)
        assertNull(data.payments.single().attachmentPath)
        assertFalse(outside.exists())
        assertTrue(atts.listFiles().isNullOrEmpty())
    }

    @Test
    fun removesUnreferencedFiles() {
        val atts = folder.newFolder("atts")
        val input = zip(
            "attachments/att_a.jpg" to byteArrayOf(1),
            "attachments/orphan.jpg" to byteArrayOf(2),
            "backup.json" to backupJson(paymentJson(attachment = "att_a.jpg")),
        )

        val data = restoreBackupFiles(input, atts, folder.newFolder("reads"))

        assertTrue(File(atts, "att_a.jpg").isFile)
        assertFalse(File(atts, "orphan.jpg").exists())
        assertEquals("att_a.jpg", File(data.payments.single().attachmentPath!!).name)
    }

    @Test(expected = IllegalArgumentException::class)
    fun failsWithoutBackupJson() {
        val input = zip("README.txt" to "hello".toByteArray())
        restoreBackupFiles(input, folder.newFolder("atts"), folder.newFolder("reads"))
    }

    @Test
    fun removesOrphanFiles() {
        val dir = folder.newFolder("atts")
        val keep = File(dir, "att_keep.jpg").apply { writeBytes(byteArrayOf(1)) }
        File(dir, "att_orphan.jpg").apply { writeBytes(byteArrayOf(2)) }

        val deleted = deleteUnreferencedFiles(listOf(dir), setOf(keep.absolutePath))

        assertEquals(1, deleted)
        assertTrue(keep.isFile)
        assertFalse(File(dir, "att_orphan.jpg").exists())
    }
}
