package com.example.personalaccountant.ui.screens

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.personalaccountant.data.backup.BackupImportMode
import com.example.personalaccountant.data.prefs.GeminiApiKeyState
import com.example.personalaccountant.ui.viewmodel.SettingsViewModel
import com.example.personalaccountant.ui.viewmodel.VerificationState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val geminiApiKey by viewModel.geminiApiKey.collectAsState()
    val geminiApiKeyState by viewModel.geminiApiKeyState.collectAsState()
    val monitoredPackages by viewModel.monitoredNotificationPackages.collectAsState()
    val backupPreview by viewModel.backupPreview.collectAsState()
    val backupResult by viewModel.backupImportResult.collectAsState()
    val backupError by viewModel.backupError.collectAsState()
    val encryptedBackupNeedsPassword by viewModel.encryptedBackupNeedsPassword.collectAsState()
    val verificationState by viewModel.verificationState.collectAsState()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val coroutineScope = rememberCoroutineScope()

    var localApiKey by remember(geminiApiKey) { mutableStateOf(geminiApiKey) }
    var localMonitoredPackages by remember(monitoredPackages) {
        mutableStateOf(monitoredPackages.sorted().joinToString("\n"))
    }
    var showKey by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var backupPassword by remember { mutableStateOf("") }
    var unlockBackupPassword by remember { mutableStateOf("") }
    val installedApps = remember(context) { context.loadInstalledApps() }

    val exportBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val json = pendingExportJson ?: return@rememberLauncherForActivityResult
        pendingExportJson = null
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
            }
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                viewModel.loadBackupPreview(stream.readBytes().toString(Charsets.UTF_8))
            }
        }
    }

    val isGeminiActive = geminiApiKey.isNotBlank() && verificationState == VerificationState.Valid

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configuración", fontWeight = FontWeight.Black) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Status Card
            Card(
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isGeminiActive)
                                Brush.horizontalGradient(listOf(Color(0xFF43A047), Color(0xFF66BB6A)))
                            else
                                Brush.horizontalGradient(listOf(Color(0xFF1565C0), Color(0xFF42A5F5)))
                        )
                        .padding(20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isGeminiActive) Icons.Default.CheckCircle else Icons.Default.Settings,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column {
                            Text(
                                text = if (isGeminiActive) "✨ Gemini IA Activo" else "⚙️ Modo Local (ML Kit)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = if (isGeminiActive)
                                    "La IA de Google analiza tus facturas con precisión máxima."
                                else
                                    "El escáner funciona sin internet. Configura Gemini para mayor precisión.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            // Gemini API Key Section
            Card(
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Gemini API Key",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Obtén tu llave gratuita en: aistudio.google.com/app/apikey",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = localApiKey,
                        onValueChange = { localApiKey = it },
                        label = { Text("API Key") },
                        placeholder = { Text("AQ... o AIza...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    imageVector = if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showKey) "Ocultar" else "Mostrar"
                                )
                            }
                        }
                    )

                    // Verification feedback
                    AnimatedVisibility(verificationState != VerificationState.Idle) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when (verificationState) {
                                VerificationState.Verifying -> {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text("Verificando con Google...", style = MaterialTheme.typography.bodySmall)
                                }
                                VerificationState.Valid -> {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF43A047), modifier = Modifier.size(16.dp))
                                    Text("API Key válida. Gemini activado.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF43A047))
                                }
                                VerificationState.Invalid -> {
                                    Icon(Icons.Default.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    Text("API Key inválida. Revísala e intenta de nuevo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                }
                                else -> {}
                            }
                        }
                    }

                    AnimatedVisibility(geminiApiKeyState == GeminiApiKeyState.Invalidated) {
                        Text(
                            "La API Key guardada ya no se puede descifrar. Vuelve a ingresarla.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.saveAndVerifyKey(localApiKey) },
                            enabled = localApiKey.isNotBlank() && verificationState != VerificationState.Verifying,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Guardar y Verificar")
                        }
                        if (geminiApiKey.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.clearKey()
                                    localApiKey = ""
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Borrar")
                            }
                        }
                    }
                }
            }

            // How to get API key info
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "¿Cómo obtener tu API Key gratuita?",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    val steps = listOf(
                        "1. Ve a aistudio.google.com",
                        "2. Inicia sesión con tu cuenta de Google",
                        "3. Haz clic en 'Get API Key'",
                        "4. Crea un nuevo proyecto o usa uno existente",
                        "5. Copia la clave generada y pégala aquí"
                    )
                    steps.forEach { step ->
                        Text(
                            step,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "✅ Es completamente gratuita (hasta 15 peticiones/min)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF43A047)
                    )
                    TextButton(
                        onClick = { uriHandler.openUri("https://aistudio.google.com/app/apikey") },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("Abrir Google AI Studio")
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }


            Card(
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Respaldos",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Exporta o restaura tus cuentas, movimientos, deudas, pagos fijos, capturas y reglas. No se exporta la API Key.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = backupPassword,
                        onValueChange = { backupPassword = it },
                        label = { Text("Contraseña opcional para cifrar") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    val json = viewModel.buildBackupJson(backupPassword)
                                    pendingExportJson = json
                                    exportBackupLauncher.launch(
                                        if (backupPassword.isBlank()) "financify-backup.json" else "financify-backup-encrypted.json"
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Exportar")
                        }
                        OutlinedButton(
                            onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Importar")
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Notificaciones monitoreadas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "La app solo procesara notificaciones de las aplicaciones marcadas. Puedes elegir cualquier app instalada del sistema o de usuario.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = localMonitoredPackages,
                        onValueChange = { localMonitoredPackages = it },
                        label = { Text("Un paquete por linea") },
                        placeholder = { Text("com.google.android.apps.walletnfcrel") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                    )
                    OutlinedButton(
                        onClick = { showAppPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Elegir apps instaladas")
                    }
                    Button(
                        onClick = { viewModel.saveMonitoredNotificationPackages(localMonitoredPackages) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Guardar apps monitoreadas")
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Acerca de Financify",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Financify - Built by IBI / Isaac Build Ideas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Gestion financiera personal offline-first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    backupPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = viewModel::dismissBackupMessages,
            title = { Text("Importar respaldo") },
            text = {
                Text(
                    "Respaldo de ${preview.application}\n" +
                        "Exportado: ${preview.exportedAt ?: "Sin fecha"}\n\n" +
                        "Cuentas: ${preview.accounts}\n" +
                        "Movimientos: ${preview.transactions}\n" +
                        "Personas: ${preview.persons}\n" +
                        "Deudas: ${preview.debtTransactions}\n" +
                        "Pagos fijos: ${preview.fixedRules}\n" +
                        "Cargos de tarjeta: ${preview.creditCardCharges}\n" +
                        "Capturas: ${preview.capturedTransactions}\n" +
                        "Reglas: ${preview.classificationRules}\n\n" +
                        "Fusionar conserva tus datos actuales. Reemplazar borra los datos financieros actuales y restaura este archivo."
                )
            },
            confirmButton = {
                Button(onClick = { viewModel.importPendingBackup(BackupImportMode.MERGE) }) {
                    Text("Fusionar")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { viewModel.importPendingBackup(BackupImportMode.REPLACE) }) {
                        Text("Reemplazar", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = viewModel::dismissBackupMessages) {
                        Text("Cancelar")
                    }
                }
            }
        )
    }

    backupResult?.let { result ->
        AlertDialog(
            onDismissRequest = viewModel::dismissBackupMessages,
            title = { Text("Respaldo importado") },
            text = {
                Text(
                    "Modo: ${result.mode}\n" +
                        "Cuentas: ${result.importedAccounts}\n" +
                        "Movimientos: ${result.importedTransactions}\n" +
                        "Personas: ${result.importedPersons}\n" +
                        "Deudas: ${result.importedDebtTransactions}\n" +
                        "Pagos fijos: ${result.importedFixedRules}\n" +
                        "Cargos de tarjeta: ${result.importedCreditCardCharges}\n" +
                        "Capturas: ${result.importedCapturedTransactions}\n" +
                        "Reglas: ${result.importedClassificationRules}\n" +
                        "Duplicados omitidos: ${result.skippedDuplicates}"
                )
            },
            confirmButton = {
                Button(onClick = viewModel::dismissBackupMessages) {
                    Text("Listo")
                }
            }
        )
    }

    backupError?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::dismissBackupMessages,
            title = { Text("No se pudo procesar") },
            text = { Text(message) },
            confirmButton = {
                Button(onClick = viewModel::dismissBackupMessages) {
                    Text("Entendido")
                }
            }
        )
    }

    if (encryptedBackupNeedsPassword) {
        AlertDialog(
            onDismissRequest = viewModel::dismissBackupMessages,
            title = { Text("Respaldo cifrado") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Ingresa la contraseña para previsualizar este respaldo.")
                    OutlinedTextField(
                        value = unlockBackupPassword,
                        onValueChange = { unlockBackupPassword = it },
                        label = { Text("Contraseña") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.unlockEncryptedBackup(unlockBackupPassword) },
                    enabled = unlockBackupPassword.isNotBlank()
                ) {
                    Text("Abrir")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissBackupMessages) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showAppPicker) {
        val selectedPackages = localMonitoredPackages
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toMutableSet()

        AlertDialog(
            onDismissRequest = { showAppPicker = false },
            title = { Text("Apps monitoreadas") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(installedApps) { app ->
                        val selected = selectedPackages.contains(app.packageName)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(
                                checked = selected,
                                onCheckedChange = { checked ->
                                    if (checked) selectedPackages.add(app.packageName) else selectedPackages.remove(app.packageName)
                                    localMonitoredPackages = selectedPackages.sorted().joinToString("\n")
                                }
                            )
                            Image(
                                painter = BitmapPainter(app.icon),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    app.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showAppPicker = false }) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAppPicker = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

}

private data class InstalledApp(
    val label: String,
    val packageName: String,
    val icon: ImageBitmap,
    val isSystem: Boolean
)

private fun android.content.Context.loadInstalledApps(): List<InstalledApp> {
    val applications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        packageManager.getInstalledApplications(0)
    }

    return applications
        .mapNotNull { appInfo ->
            runCatching {
                InstalledApp(
                    label = appInfo.loadLabel(packageManager).toString(),
                    packageName = appInfo.packageName,
                    icon = appInfo.loadIcon(packageManager).toImageBitmap(),
                    isSystem = appInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0
                )
            }.getOrNull()
        }
        .distinctBy { it.packageName }
        .sortedWith(
            compareBy<InstalledApp> { it.label.lowercase() }
                .thenBy { it.packageName }
        )
}

private fun Drawable.toImageBitmap(): ImageBitmap {
    if (this is BitmapDrawable && bitmap != null) {
        return bitmap.asImageBitmap()
    }

    val width = intrinsicWidth.takeIf { it > 0 } ?: 48
    val height = intrinsicHeight.takeIf { it > 0 } ?: 48
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bitmap.asImageBitmap()
}
