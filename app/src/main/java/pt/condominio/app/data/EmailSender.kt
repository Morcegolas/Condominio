package pt.condominio.app.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.content.FileProvider
import pt.condominio.app.data.model.Reading
import java.io.File

/**
 * Abre a app de email com a leitura e a fotografia já preenchidas.
 * Sem internet, a app de email guarda a mensagem na caixa de saída e envia quando houver rede.
 */
object EmailSender {

    fun isOnline(context: Context): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return true
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun send(context: Context, reading: Reading): Boolean {
        val photo = reading.photoPath?.let(::File)?.takeIf { it.exists() }
        val type = when {
            photo == null -> "text/plain"
            photo.name.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
            photo.name.endsWith(".png", ignoreCase = true) -> "image/png"
            else -> "image/jpeg"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            this.type = type
            putExtra(Intent.EXTRA_EMAIL, arrayOf(reading.email))
            putExtra(Intent.EXTRA_SUBJECT, "Leitura do contador da garagem: ${reading.kwh} kWh")
            putExtra(Intent.EXTRA_TEXT, reading.message)
            if (photo != null) {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    photo,
                )
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        return try {
            context.startActivity(Intent.createChooser(intent, "Enviar leitura por email"))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
