package pt.condominio.app.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import pt.condominio.app.data.model.KIND_CONDOMINIO
import pt.condominio.app.data.model.KIND_LUZ
import pt.condominio.app.domain.CoverageStatus
import pt.condominio.app.domain.MonthCoverage
import pt.condominio.app.domain.monthShort
import pt.condominio.app.ui.theme.tabular
import java.io.File

/** Ecrãs largos (tablets, landscape, janelas grandes): layout em duas colunas. */
@Composable
fun rememberIsExpandedWidth(): Boolean =
    LocalConfiguration.current.screenWidthDp >= 840

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KindSelector(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = selected == KIND_CONDOMINIO,
            onClick = { onSelect(KIND_CONDOMINIO) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            label = {
                Text(
                    "Condomínio",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
        )
        SegmentedButton(
            selected = selected == KIND_LUZ,
            onClick = { onSelect(KIND_LUZ) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            label = {
                Text(
                    "Luz garagem",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
        )
    }
}

@Composable
fun YearHeader(year: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onChange(year - 1) }) {
            Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Ano anterior")
        }
        Text(
            "$year",
            style = MaterialTheme.typography.headlineMedium.tabular,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 220.dp),
        )
        IconButton(onClick = { onChange(year + 1) }) {
            Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Ano seguinte")
        }
    }
}

@Composable
fun CoverageGrid(
    coverage: List<MonthCoverage>,
    modifier: Modifier = Modifier,
    /** Meses ainda não decorridos (no ano corrente) ficam esmaecidos quando não pagos. */
    dimAfter: Int = Int.MAX_VALUE,
    /** Meses que têm pagamentos com extras (nota preenchida). */
    monthsWithExtras: Set<Int> = emptySet(),
    onMonthClick: (Int) -> Unit = {},
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (row in 0 until 4) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (col in 0 until 3) {
                    val item = coverage.getOrNull(row * 3 + col) ?: continue
                    val dimmed = item.month > dimAfter && item.status == CoverageStatus.NONE
                    MonthCell(
                        item = item,
                        dimmed = dimmed,
                        hasExtras = item.month in monthsWithExtras,
                        modifier = Modifier.weight(1f),
                    ) { onMonthClick(item.month) }
                }
            }
        }
    }
}

@Composable
private fun MonthCell(
    item: MonthCoverage,
    dimmed: Boolean,
    hasExtras: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val container = when {
        dimmed -> scheme.surfaceVariant.copy(alpha = 0.35f)
        item.status == CoverageStatus.NONE -> scheme.surfaceVariant
        item.status == CoverageStatus.PAID -> scheme.primaryContainer
        else -> scheme.errorContainer
    }
    val content = when {
        dimmed -> scheme.onSurfaceVariant.copy(alpha = 0.5f)
        item.status == CoverageStatus.NONE -> scheme.onSurfaceVariant
        item.status == CoverageStatus.PAID -> scheme.onPrimaryContainer
        else -> scheme.onErrorContainer
    }
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = container,
        contentColor = content,
    ) {
        Box {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(monthShort(item.month), style = MaterialTheme.typography.labelMedium)
                when (item.status) {
                    CoverageStatus.NONE -> PendingDot(color = content)
                    CoverageStatus.PAID -> Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    CoverageStatus.DUPLICATE -> Icon(
                        Icons.Filled.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            // Ponto dourado no canto: mês com extras (nota no pagamento).
            if (hasExtras) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp, end = 8.dp)
                        .size(7.dp)
                        .background(scheme.tertiary, CircleShape),
                )
            }
        }
    }
}

/** Círculo oco: marcador de "por pagar"/pendente. */
@Composable
fun PendingDot(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.tertiary) {
    Box(
        modifier
            .size(10.dp)
            .border(BorderStroke(2.dp, color), CircleShape),
    )
}

@Composable
fun StatusLine(text: String, leading: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        leading()
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun EmptyState(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    body: String = "",
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            ) {
                Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            if (body.isNotBlank()) {
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Pré-visualização do comprovativo; tocar abre numa app externa. */
@Composable
fun AttachmentPreview(
    path: String,
    modifier: Modifier = Modifier,
    openError: (String) -> Unit = {},
) {
    val context = LocalContext.current

    fun open() {
        val file = File(path)
        if (!file.exists()) {
            openError("O ficheiro do comprovativo já não existe no telemóvel.")
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeTypeFor(file))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            openError("Não encontrei uma app para abrir este ficheiro.")
        }
    }

    if (path.endsWith(".pdf", ignoreCase = true)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = modifier
                .fillMaxWidth()
                .clickable(onClick = ::open),
        ) {
            Row(
                Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        "PDF",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Text(
                    File(path).name,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    } else {
        Column(modifier) {
            AsyncImage(
                model = File(path),
                contentDescription = "Comprovativo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        RoundedCornerShape(14.dp),
                    )
                    .clickable(onClick = ::open),
            )
            Text(
                "Toca para abrir",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

private fun mimeTypeFor(file: File): String = when (file.extension.lowercase()) {
    "pdf" -> "application/pdf"
    "png" -> "image/png"
    "webp" -> "image/webp"
    "gif" -> "image/gif"
    "heic", "heif" -> "image/heic"
    else -> "image/jpeg"
}

/** Barra de progresso suave, com extremos arredondados. */
@Composable
fun CoverageProgress(covered: Int, elapsed: Int, modifier: Modifier = Modifier) {
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LinearProgressIndicator(
            progress = { covered / elapsed.coerceAtLeast(1).toFloat() },
            strokeCap = StrokeCap.Round,
            modifier = Modifier.weight(1f),
        )
        Text(
            "$covered/$elapsed",
            style = MaterialTheme.typography.labelMedium.tabular,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
