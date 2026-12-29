package pt.condominio.app.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Matrix
import android.graphics.Rect
import android.media.ExifInterface
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import pt.condominio.app.domain.MeterReader
import kotlin.coroutines.resume
import kotlin.math.roundToInt

/**
 * Lê o kWh do contador a partir da fotografia. Usa o ML Kit com o modelo
 * embutido no APK: funciona offline e sem pedir permissões.
 *
 * Os mostradores mecânicos (rolos, reflexos, riscos no vidro) dão texto
 * ruidoso no ecrã inteiro. Por isso há duas passagens: primeiro o ecrã todo;
 * se a leitura não vier limpa, a linha dos dígitos é recortada do ficheiro
 * original (alta resolução), ampliada e lida outra vez.
 */
object MeterOcr {

    private const val TAG = "MeterOcr"

    /** Lado máximo da imagem usada na primeira passagem (memória e velocidade). */
    private const val MAX_SIDE = 1600

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private data class Decoded(
        val bitmap: Bitmap,
        val sample: Int,
        val degrees: Int,
        val rawWidth: Int,
        val rawHeight: Int,
    )

    /** Devolve a leitura em kWh, ou null se não a conseguir reconhecer. */
    suspend fun readKwh(path: String): Int? = withContext(Dispatchers.Default) {
        val decoded = decodeScaled(path) ?: return@withContext null
        try {
            val full = recognize(decoded.bitmap) ?: return@withContext null
            Log.d(TAG, "texto reconhecido: ${full.text}")
            val first = MeterReader.findCandidate(full.text)
            // Leitura limpa logo na primeira passagem: confiar.
            if (first != null && first.clean) return@withContext first.value

            // Caso contrário, reler os recortes dos candidatos em alta resolução.
            for (crop in candidateCrops(path, decoded, full)) {
                try {
                    val text = recognize(crop) ?: continue
                    Log.d(TAG, "texto reconhecido (recorte): ${text.text}")
                    MeterReader.findCandidate(text.text)?.let { return@withContext it.value }
                } finally {
                    crop.recycle()
                }
            }
            null
        } finally {
            decoded.bitmap.recycle()
        }
    }

    private suspend fun recognize(bitmap: Bitmap): Text? =
        suspendCancellableCoroutine { cont ->
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { result -> if (cont.isActive) cont.resume(result) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
        }

    /** Descodifica reduzindo o tamanho e corrige a rotação (EXIF) da fotografia. */
    private fun decodeScaled(path: String): Decoded? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
        val decoded = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return null

        val orientation = try {
            ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
        val upright = if (degrees == 0) decoded else rotate(decoded, degrees).also { if (it != decoded) decoded.recycle() }
        return Decoded(upright, sample, degrees, bounds.outWidth, bounds.outHeight)
    }

    private fun rotate(bitmap: Bitmap, degrees: Int): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    /**
     * Linhas com aspeto de leitura (4-7 dígitos, sem "/", perto de "kWh"),
     * recortadas do ficheiro original em alta resolução e ampliadas.
     */
    private fun candidateCrops(path: String, decoded: Decoded, result: Text): List<Bitmap> {
        val lines = result.textBlocks.flatMap { it.lines }
        val kwhLines = lines.filter { it.text.contains("kwh", ignoreCase = true) }

        data class Ranked(val line: Text.Line, val score: Int)

        val ranked = lines.mapNotNull { line ->
            val box = line.boundingBox ?: return@mapNotNull null
            val text = line.text
            if ('/' in text) return@mapNotNull null
            val digits = text.count { it.isDigit() }
            if (digits !in 4..7) return@mapNotNull null
            val compact = text.filterNot { it.isWhitespace() }
            if (compact.isEmpty()) return@mapNotNull null
            // Linhas maioritariamente de dígitos (a leitura), não texto normal.
            if (digits.toFloat() / compact.length < 0.6f) return@mapNotNull null

            var score = if (digits >= 5) 4 else 1
            score += 2
            val nearKwh = kwhLines.any { k ->
                val kb = k.boundingBox ?: return@any false
                val dx = maxOf(0, maxOf(box.left, kb.left) - minOf(box.right, kb.right))
                val dy = maxOf(0, maxOf(box.top, kb.top) - minOf(box.bottom, kb.bottom))
                maxOf(dx, dy) <= maxOf(box.height(), kb.height()) * 3
            }
            if (nearKwh) score += 3
            Ranked(line, score)
        }.sortedByDescending { it.score }

        return ranked.take(2).mapNotNull { item ->
            val box = item.line.boundingBox ?: return@mapNotNull null
            val h = box.height()
            val w = box.width()
            val cropRect = Rect(
                (box.left - w * 0.12f).toInt().coerceAtLeast(0),
                (box.top - h * 0.40f).toInt().coerceAtLeast(0),
                (box.right + w * 0.12f).toInt().coerceAtMost(decoded.bitmap.width - 1),
                (box.bottom + h * 1.10f).toInt().coerceAtMost(decoded.bitmap.height - 1),
            )
            cropFromOriginal(path, decoded, cropRect)
        }
    }

    /** Recorta a região (coordenadas no bitmap reduzido/orientado) do ficheiro original e amplia. */
    private fun cropFromOriginal(path: String, decoded: Decoded, rect: Rect): Bitmap? {
        if (rect.width() < 10 || rect.height() < 10) return null
        return try {
            val decoder = BitmapRegionDecoder.newInstance(path, false)
            val region = try {
                val rawRect = toRawRect(decoded, rect) ?: return null
                val cropped = decoder.decodeRegion(rawRect, null) ?: return null
                if (decoded.degrees == 0) cropped else rotate(cropped, decoded.degrees)
            } finally {
                decoder.recycle()
            }
            if (region.width < 10 || region.height < 10) return null

            // Amplia para os dígitos ficarem com tamanho confortável para o OCR.
            val scale = (420f / region.height).coerceIn(1f, 3f)
            if (scale <= 1.02f) {
                region
            } else {
                val scaled = Bitmap.createScaledBitmap(
                    region,
                    (region.width * scale).roundToInt(),
                    (region.height * scale).roundToInt(),
                    true,
                )
                if (scaled != region) region.recycle()
                scaled
            }
        } catch (e: Exception) {
            Log.w(TAG, "recorte falhou", e)
            null
        }
    }

    /** Converte um retângulo do bitmap reduzido/orientado para coordenadas do ficheiro original. */
    private fun toRawRect(decoded: Decoded, r: Rect): Rect? {
        val s = decoded.sample
        val sw = decoded.rawWidth / s
        val sh = decoded.rawHeight / s
        // 1) bitmap orientado -> bitmap amostrado (inverso da rotação EXIF aplicada)
        val x1: Int
        val y1: Int
        val x2: Int
        val y2: Int
        when (decoded.degrees) {
            90 -> {
                x1 = r.top; x2 = r.bottom
                y1 = sh - 1 - r.right; y2 = sh - 1 - r.left
            }
            180 -> {
                x1 = sw - 1 - r.right; x2 = sw - 1 - r.left
                y1 = sh - 1 - r.bottom; y2 = sh - 1 - r.top
            }
            270 -> {
                x1 = sw - 1 - r.bottom; x2 = sw - 1 - r.top
                y1 = r.left; y2 = r.right
            }
            else -> {
                x1 = r.left; x2 = r.right
                y1 = r.top; y2 = r.bottom
            }
        }
        // 2) amostrado -> original (× sample), com limites.
        val left = (x1 * s).coerceIn(0, decoded.rawWidth - 1)
        val top = (y1 * s).coerceIn(0, decoded.rawHeight - 1)
        val right = ((x2 + 1) * s).coerceIn(left + 1, decoded.rawWidth)
        val bottom = ((y2 + 1) * s).coerceIn(top + 1, decoded.rawHeight)
        return Rect(left, top, right, bottom)
    }
}
