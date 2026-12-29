package pt.condominio.app.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pt.condominio.app.data.EmailSender
import pt.condominio.app.data.model.Reading
import pt.condominio.app.domain.formatKwh
import pt.condominio.app.domain.formatLong
import pt.condominio.app.ui.CondominioViewModel
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingScreen(vm: CondominioViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsState()
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }

    // rememberSaveable: o que já foi preenchido sobrevive a rodar o ecrã.
    var kwhText by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(settings.email) {
        // O email guardado só chega depois do DataStore emitir; usa-o como
        // valor inicial enquanto o utilizador não escrever nada.
        if (email == null) email = settings.email
    }
    var photoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPath by rememberSaveable { mutableStateOf<String?>(null) }
    val online = remember { EmailSender.isOnline(context) }

    // Leitura automática do contador a partir da fotografia.
    val ocrBusy by vm.meterOcrBusy.collectAsState()
    val detectedKwh by vm.meterKwh.collectAsState()
    LaunchedEffect(detectedKwh) {
        detectedKwh?.let { value ->
            kwhText = value.toString()
            vm.consumeMeterKwh()
        }
    }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val path = pendingPath
        pendingPath = null
        when {
            ok && path != null -> {
                photoPath = path
                vm.readMeterFromPhoto(path)
            }
            path != null -> File(path).delete()
        }
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = vm.saveReadingPhoto(uri)
                photoPath = saved
                if (saved != null) vm.readMeterFromPhoto(saved)
            }
        }
    }

    // Escolher um email dos contactos: o picker do sistema dá acesso temporário
    // só ao email escolhido (não precisa de permissão de contactos).
    val pickContactEmail = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data ?: return@rememberLauncherForActivityResult
            scope.launch {
                val picked = withContext(Dispatchers.IO) { readContactEmail(context, uri) }
                if (picked != null) {
                    email = picked
                } else {
                    vm.notify("Esse contacto não tem email.")
                }
            }
        }
    }

    fun pickEmailFromContacts() {
        val intent = Intent(Intent.ACTION_PICK)
            .setType(ContactsContract.CommonDataKinds.Email.CONTENT_TYPE)
        try {
            pickContactEmail.launch(intent)
        } catch (_: ActivityNotFoundException) {
            vm.notify("Não encontrei uma app de contactos.")
        }
    }

    fun launchCamera() {
        val dir = File(context.filesDir, "readings").apply { mkdirs() }
        val file = File(dir, "leitura_${System.currentTimeMillis()}.jpg")
        pendingPath = file.absolutePath
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        takePicture.launch(uri)
    }

    val kwh = kwhText.toIntOrNull()
    val canSend = kwh != null && kwh > 0 && photoPath != null && (email ?: "").contains("@")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Registar leitura") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
            Text("Fotografia do contador", style = MaterialTheme.typography.labelLarge)
            val photo = photoPath
            if (photo != null) {
                AsyncImage(
                    model = File(photo),
                    contentDescription = "Fotografia do contador",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
                TextButton(onClick = { photoPath = null }) { Text("Tirar outra") }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = ::launchCamera, modifier = Modifier.weight(1f)) {
                        Text("Tirar fotografia")
                    }
                    OutlinedButton(onClick = { pickImage.launch("image/*") }, modifier = Modifier.weight(1f)) {
                        Text("Escolher imagem")
                    }
                }
            }

            OutlinedTextField(
                value = kwhText,
                onValueChange = { value -> kwhText = value.filter { it.isDigit() } },
                label = { Text("kW atuais") },
                supportingText = if (ocrBusy) {
                    {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                            Text("A ler o contador da fotografia…")
                        }
                    }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = email ?: "",
                onValueChange = { email = it },
                label = { Text("Email") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                trailingIcon = {
                    IconButton(onClick = ::pickEmailFromContacts) {
                        Icon(Icons.Default.Person, contentDescription = "Escolher dos contactos")
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Mensagem", style = MaterialTheme.typography.labelLarge)
                    Text(
                        buildReadingMessage(kwh ?: 0, today),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            if (!online) {
                Text(
                    "Sem internet agora: o email fica na caixa de saída da app de email e é enviado quando houver ligação.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = {
                    val value = kwhText.toIntOrNull() ?: return@Button
                    val address = (email ?: "").trim()
                    val reading = Reading(
                        dateEpochDay = today.toEpochDay(),
                        kwh = value,
                        photoPath = photoPath,
                        email = address,
                        message = buildReadingMessage(value, today),
                        sent = false,
                    )
                    vm.updateSettings { it.copy(email = address) }
                    vm.saveReading(reading) { saved ->
                        if (EmailSender.send(context, saved)) {
                            vm.markReadingSent(saved)
                            vm.notify(
                                if (online) {
                                    "Email preparado."
                                } else {
                                    "Sem rede: o email ficou na caixa de saída."
                                },
                            )
                            onBack()
                        } else {
                            vm.notify("Não encontrei uma app de email no telemóvel.")
                        }
                    }
                },
                enabled = canSend,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text("Enviar por email")
            }
            }
        }
    }
}

private fun readContactEmail(context: Context, uri: Uri): String? {
    val projection = arrayOf(ContactsContract.CommonDataKinds.Email.ADDRESS)
    return try {
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getString(0)?.trim()?.takeIf { it.contains("@") }
            } else {
                null
            }
        }
    } catch (_: SecurityException) {
        null
    }
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..12 -> "Bom dia"
    in 13..19 -> "Boa tarde"
    else -> "Boa noite"
}

private fun buildReadingMessage(kwh: Int, date: LocalDate): String =
    "${greeting()},\n\n" +
        "Segue a leitura do contador da luz da garagem: ${formatKwh(kwh)} (${date.formatLong()}).\n" +
        "Em anexo, a fotografia do contador.\n\n" +
        "Obrigado."
