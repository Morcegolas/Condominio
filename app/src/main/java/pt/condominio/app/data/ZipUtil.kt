package pt.condominio.app.data

import java.io.InputStream
import java.util.zip.ZipInputStream

/** Lê todas as entradas de um ZIP (apenas o xlsx, sempre pequeno) para memória. */
fun readZipEntries(input: InputStream): Map<String, ByteArray> {
    val entries = LinkedHashMap<String, ByteArray>()
    ZipInputStream(input).use { zip ->
        var entry = zip.nextEntry
        while (entry != null) {
            if (!entry.isDirectory) {
                entries[entry.name] = zip.readBytes()
            }
            zip.closeEntry()
            entry = zip.nextEntry
        }
    }
    return entries
}
