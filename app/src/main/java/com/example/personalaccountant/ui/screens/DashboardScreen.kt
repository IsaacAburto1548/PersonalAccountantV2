package com.example.personalaccountant.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButtonDefaults
import com.example.personalaccountant.R
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import android.content.Intent
import android.net.Uri
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.example.personalaccountant.ui.components.AccountCard
import com.example.personalaccountant.ui.components.ClassificationDialog
import com.example.personalaccountant.ui.components.ConfirmationDialog
import com.example.personalaccountant.ui.components.SpendingPieChart
import com.example.personalaccountant.ui.components.EmptyStateView
import com.example.personalaccountant.ui.theme.BorderGray
import com.example.personalaccountant.ui.viewmodel.DashboardUiEvent
import com.example.personalaccountant.ui.viewmodel.DashboardViewModel
import com.example.personalaccountant.ui.viewmodel.DebtsViewModel
import com.example.personalaccountant.data.TransactionType
import com.example.personalaccountant.utils.formatCurrencyWithSymbol
import com.example.personalaccountant.utils.formatDateTime
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import com.example.personalaccountant.ui.theme.ExpenseRed
import com.example.personalaccountant.ui.theme.IncomeGreen
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FloatingActionButtonDefaults.elevation
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import com.example.personalaccountant.ui.viewmodel.ScanState

private enum class ImageScanMode { Receipt, BankStatement }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    navController: NavController,
    viewModel: DashboardViewModel,
    debtsViewModel: DebtsViewModel
) {
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
    val activeAccountBalance by viewModel.activeAccountBalance.collectAsStateWithLifecycle()
    val recentTransactions by viewModel.recentTransactions.collectAsStateWithLifecycle()
    val spendingByCategory by viewModel.spendingByCategory.collectAsStateWithLifecycle()
    val incomeExpenseStat by viewModel.incomeExpenseStat.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val isSelectionMode by viewModel.isSelectionMode.collectAsStateWithLifecycle()
    val selectedAccountIds by viewModel.selectedAccountIds.collectAsStateWithLifecycle()
    val pendingCapturedTransactions by viewModel.pendingCapturedTransactions.collectAsStateWithLifecycle()
    val persons by debtsViewModel.allPersons.collectAsStateWithLifecycle()
    val classificationRules by debtsViewModel.allRules.collectAsStateWithLifecycle()
    
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val scanMessage by viewModel.scanMessage.collectAsStateWithLifecycle()
    val lastScannedTransaction by viewModel.lastScannedTransaction.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showDeleteConfirmation by remember { androidx.compose.runtime.mutableStateOf(false) }
    var selectedCapturedTx by remember { mutableStateOf<com.example.personalaccountant.data.CapturedTransaction?>(null) }
    var showScanMenu by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<com.example.personalaccountant.data.Account?>(null) }
    var accountToDelete by remember { mutableStateOf<com.example.personalaccountant.data.Account?>(null) }
    var capturedTxToDiscard by remember { mutableStateOf<com.example.personalaccountant.data.CapturedTransaction?>(null) }
    var showStatementImportDialog by remember { mutableStateOf(false) }
    var statementAccount by remember { mutableStateOf<com.example.personalaccountant.data.Account?>(null) }
    var statementAccountExpanded by remember { mutableStateOf(false) }
    var imageScanMode by remember { mutableStateOf(ImageScanMode.Receipt) }

    LaunchedEffect(activeAccount, accounts) {
        if (statementAccount == null || accounts.none { it.id == statementAccount?.id }) {
            statementAccount = activeAccount ?: accounts.firstOrNull()
        }
    }

    fun processSelectedImage(uri: android.net.Uri) {
        when (imageScanMode) {
            ImageScanMode.Receipt -> viewModel.processReceiptImage(context, uri)
            ImageScanMode.BankStatement -> {
                val accountId = statementAccount?.id ?: activeAccount?.id ?: -1
                viewModel.processBankStatementImage(context, uri, accountId)
            }
        }
    }

    // Camera launcher - takes a photo and processes it
    var tempImageUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) tempImageUri?.let { processSelectedImage(it) }
    }

    fun launchCamera(mode: ImageScanMode) {
        imageScanMode = mode
        val file = java.io.File(context.cacheDir, "receipt_${System.currentTimeMillis()}.jpg")
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", file
        )
        tempImageUri = uri
        cameraLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera(imageScanMode)
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Se necesita permiso de cámara para escanear facturas")
            }
        }
    }
    // Gallery launcher - picks an existing image
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { processSelectedImage(it) }
    }

    // Seed data if empty
    LaunchedEffect(accounts) {
        if (accounts.isEmpty()) {
            viewModel.seedDataIfEmpty()
        }
    }

    LaunchedEffect(lastScannedTransaction) {
        lastScannedTransaction?.let { tx ->
            selectedCapturedTx = tx
            viewModel.clearLastScannedTransaction()
        }
    }

    // Handle UI Events
    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is DashboardUiEvent.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is DashboardUiEvent.PdfGenerated -> {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        event.file
                    )
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "application/pdf")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Abrir Informe"))
                }
                is DashboardUiEvent.CsvGenerated -> {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        event.file
                    )
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "text/csv")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Abrir CSV"))
                }
            }
        }
    }

    if (showDeleteConfirmation) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Eliminar cuentas") },
            text = { Text("¿Seguro que deseas eliminar las ${selectedAccountIds.size} cuentas seleccionadas?") },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        viewModel.deleteSelectedAccounts()
                        showDeleteConfirmation = false
                    }
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    accountToDelete?.let { account ->
        ConfirmationDialog(
            title = "Eliminar cuenta",
            message = "¿Seguro que deseas eliminar ${account.name}? También se eliminarán sus movimientos.",
            confirmButtonText = "Eliminar",
            onConfirm = {
                viewModel.deleteAccount(account)
                accountToDelete = null
            },
            onDismiss = { accountToDelete = null },
            isDestructive = true
        )
    }

    capturedTxToDiscard?.let { tx ->
        ConfirmationDialog(
            title = "Descartar pendiente",
            message = "¿Seguro que deseas descartar este movimiento pendiente?",
            confirmButtonText = "Descartar",
            onConfirm = {
                debtsViewModel.discardCapturedTransaction(tx)
                capturedTxToDiscard = null
                selectedCapturedTx = null
            },
            onDismiss = { capturedTxToDiscard = null },
            isDestructive = true
        )
    }

    editingAccount?.let { account ->
        var editedName by remember(account.id) { mutableStateOf(account.name) }

        androidx.compose.material3.AlertDialog(
            onDismissRequest = { editingAccount = null },
            title = { Text("Editar cuenta") },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = editedName,
                    onValueChange = { editedName = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.renameAccount(account, editedName)
                        editingAccount = null
                    },
                    enabled = editedName.isNotBlank()
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingAccount = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showStatementImportDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showStatementImportDialog = false },
            title = { Text("Importar movimientos") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Elige la cuenta donde se van a registrar todos los movimientos detectados.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ExposedDropdownMenuBox(
                        expanded = statementAccountExpanded,
                        onExpandedChange = { statementAccountExpanded = !statementAccountExpanded }
                    ) {
                        OutlinedTextField(
                            value = statementAccount?.name ?: "Seleccionar cuenta",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Cuenta destino") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(
                                    expanded = statementAccountExpanded
                                )
                            },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = statementAccountExpanded,
                            onDismissRequest = { statementAccountExpanded = false }
                        ) {
                            accounts.forEach { account ->
                                DropdownMenuItem(
                                    text = { Text(account.name) },
                                    onClick = {
                                        statementAccount = account
                                        statementAccountExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showStatementImportDialog = false
                        imageScanMode = ImageScanMode.BankStatement
                        galleryLauncher.launch("image/*")
                    },
                    enabled = statementAccount != null
                ) {
                    Text("Elegir imagen")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { showStatementImportDialog = false }) {
                        Text("Cancelar")
                    }
                    TextButton(
                        onClick = {
                            showStatementImportDialog = false
                            imageScanMode = ImageScanMode.BankStatement
                            when {
                                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                    PackageManager.PERMISSION_GRANTED -> launchCamera(ImageScanMode.BankStatement)
                                else -> cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        enabled = statementAccount != null
                    ) {
                        Text("Tomar foto")
                    }
                }
            }
        )
    }

    BackHandler(enabled = isSelectionMode) {
        viewModel.clearSelection()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (isSelectionMode) {
                        Text("${selectedAccountIds.size} seleccionadas")
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.logo_financify),
                                contentDescription = "Logo",
                                modifier = Modifier
                                    .size(44.dp)
                                    .padding(2.dp)
                            )
                            Text("Financify", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Black)
                        }
                    }
                },
                navigationIcon = {
                    if (isSelectionMode) {
                        IconButton(onClick = { viewModel.clearSelection() }) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar selección", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                },
                actions = {
                    if (isSelectionMode) {
                        IconButton(onClick = { showDeleteConfirmation = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar seleccionadas", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    } else {
                        IconButton(onClick = { viewModel.exportMonthlyCsvReport() }) {
                            Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Exportar CSV", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                        IconButton(onClick = { viewModel.exportMonthlyReport() }) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = "Exportar PDF", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                        IconButton(onClick = { viewModel.toggleDarkMode() }) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Alternar Modo Oscuro",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        IconButton(onClick = { navController.navigate("settings") }) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Configuracion",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isSelectionMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (!isSelectionMode) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Scanner FAB (secondary)
                    Box {
                        FloatingActionButton(
                            onClick = { showScanMenu = true },
                            containerColor = MaterialTheme.colorScheme.secondary,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.size(48.dp)
                        ) {
                            if (scanState == ScanState.Scanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Icon(Icons.Default.CameraAlt, contentDescription = "Escanear Factura", tint = MaterialTheme.colorScheme.onSecondary, modifier = Modifier.size(22.dp))
                            }
                        }
                        DropdownMenu(
                            expanded = showScanMenu,
                            onDismissRequest = { showScanMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Añadir manualmente") },
                                onClick = {
                                    showScanMenu = false
                                    val accountId = activeAccount?.id ?: -1
                                    navController.navigate("add_transaction?transactionId=-1&accountId=$accountId")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("📸 Tomar Foto") },
                                onClick = {
                                    showScanMenu = false
                                    imageScanMode = ImageScanMode.Receipt
                                    when {
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                            PackageManager.PERMISSION_GRANTED -> launchCamera(ImageScanMode.Receipt)
                                        else -> cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("🖼️ Elegir de Galería") },
                                onClick = {
                                    showScanMenu = false
                                    imageScanMode = ImageScanMode.Receipt
                                    galleryLauncher.launch("image/*")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Importar movimientos") },
                                onClick = {
                                    showScanMenu = false
                                    statementAccount = activeAccount ?: accounts.firstOrNull()
                                    showStatementImportDialog = true
                                }
                            )
                        }
                    }
                    // Main add transaction FAB
                    FloatingActionButton(
                        onClick = {
                            val accountId = activeAccount?.id ?: -1
                            navController.navigate("add_transaction?transactionId=-1&accountId=$accountId")
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(16.dp),
                        elevation = FloatingActionButtonDefaults.elevation(8.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Nueva Transacción", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (pendingCapturedTransactions.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "${pendingCapturedTransactions.size} Transacciones Pendientes",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            pendingCapturedTransactions.take(3).forEach { tx ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clickable { selectedCapturedTx = tx },
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(tx.extractedMerchant ?: "Desconocido", modifier = Modifier.weight(1f), maxLines = 1)
                                    Text(
                                        text = formatCurrencyWithSymbol(tx.extractedAmount ?: 0L),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (pendingCapturedTransactions.size > 3) {
                                Text("... y ${pendingCapturedTransactions.size - 3} más", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            
            // Premium Total Balance Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                    )
                                )
                            )
                            .padding(24.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = activeAccount?.let { "Saldo de ${it.name}" } ?: "Selecciona una cuenta",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatCurrencyWithSymbol(activeAccountBalance),
                                style = MaterialTheme.typography.displayLarge,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Toca una cuenta para ver sus movimientos por separado",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            // Flow Analysis Bar Chart
            if (incomeExpenseStat.income > 0 || incomeExpenseStat.expense > 0) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            com.example.personalaccountant.ui.components.ComparativeBarChart(
                                income = incomeExpenseStat.income,
                                expense = incomeExpenseStat.expense
                            )
                        }
                    }
                }
            }

            // Spending pie chart - MOVED BELOW TOTAL BALANCE
            if (spendingByCategory.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {

                            SpendingPieChart(
                                categories = spendingByCategory,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }


            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cuentas",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { navController.navigate("add_account") }) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Añadir Cuenta",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            items(accounts) { account ->
                AccountCard(
                    account = account,
                    onDelete = { accountToDelete = account },
                    onEdit = { editingAccount = account },
                    onClick = { viewModel.setActiveAccount(account.id) },
                    isActive = activeAccount?.id == account.id,
                    isSelected = selectedAccountIds.contains(account.id),
                    isSelectionMode = isSelectionMode,
                    onHighlight = { viewModel.toggleSelection(account.id) }
                )
            }
            
            if (accounts.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Sin cuentas",
                        subtitle = "Agrega una cuenta para comenzar",
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            }

            item {
                Text(
                    text = "Recientes",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            items(recentTransactions) { transaction ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { navController.navigate("add_transaction?transactionId=${transaction.id}&accountId=-1") },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (transaction.type == TransactionType.INCOME) IncomeGreen.copy(alpha = 0.1f)
                                        else ExpenseRed.copy(alpha = 0.1f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (transaction.type == TransactionType.INCOME) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                                    contentDescription = null,
                                    tint = if (transaction.type == TransactionType.INCOME) IncomeGreen else ExpenseRed,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = transaction.description,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = formatDateTime(transaction.date),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }
                        }
                        Text(
                            text = "${if (transaction.type == TransactionType.INCOME) "+" else "-"} ${formatCurrencyWithSymbol(transaction.amount)}",
                            color = if (transaction.type == TransactionType.INCOME) IncomeGreen else ExpenseRed,
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(64.dp)) }
        }
        }

        if (scanState == ScanState.Scanning) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(scanMessage, fontWeight = FontWeight.Bold)
                        LinearProgressIndicator(modifier = Modifier.width(180.dp))
                    }
                }
            }
        }
        }
    
    selectedCapturedTx?.let { tx ->
        ClassificationDialog(
            capturedTx = tx,
            accounts = accounts,
            persons = persons,
            classificationRules = classificationRules,
            onDismiss = { selectedCapturedTx = null },
            onClassifyAsRegular = { accountId, type, category, description, amount ->
                debtsViewModel.classifyAsRegularTransaction(tx, accountId, type, category, description, amount)
                selectedCapturedTx = null
            },
            onClassifyAsDebt = { personId, type, description, amount ->
                debtsViewModel.classifyAsDebt(tx, personId, type, description, amount)
                selectedCapturedTx = null
            },
            onAddPerson = { name ->
                debtsViewModel.addPerson(name) { }
            },
            onDiscard = {
                capturedTxToDiscard = tx
            }
        )
    }
}
