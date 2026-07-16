package com.example.personalaccountant.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.personalaccountant.R
import com.example.personalaccountant.data.Account
import com.example.personalaccountant.data.Transaction
import com.example.personalaccountant.ui.components.ConfirmationDialog
import com.example.personalaccountant.ui.viewmodel.TransactionViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    navController: NavController,
    transactionId: Int? = null,
    initialAccountId: Int = -1,
    viewModel: TransactionViewModel = hiltViewModel()
) {
    var amount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("EXPENSE") }
    var selectedAccount by remember { mutableStateOf<Account?>(null) }
    var accountExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var originalTransaction by remember { mutableStateOf<Transaction?>(null) }
    var showDeleteTransactionConfirmation by remember { mutableStateOf(false) }
    var categoryToDelete by remember { mutableStateOf<String?>(null) }

    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val customCategories by viewModel.customCategories.collectAsStateWithLifecycle()
    
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryText by remember { mutableStateOf("") }

    // Load transaction if editing
    LaunchedEffect(transactionId) {
        if (transactionId != null && transactionId != -1) {
            val transaction = viewModel.getTransaction(transactionId)
            if (transaction != null) {
                originalTransaction = transaction
                amount = transaction.amount.toString()
                description = transaction.description
                category = transaction.category
                type = transaction.type.name
                selectedDate = transaction.date
            }
        }
    }

    // Auto-select account and category
    LaunchedEffect(accounts, originalTransaction) {
        if (selectedAccount == null) {
            if (originalTransaction != null) {
                selectedAccount = accounts.find { it.id == originalTransaction!!.accountId }
            } else if (initialAccountId != -1) {
                selectedAccount = accounts.find { it.id == initialAccountId } ?: accounts.firstOrNull()
            } else if (accounts.isNotEmpty()) {
                selectedAccount = accounts.first()
            }
        }
        if (category.isEmpty() && originalTransaction == null) {
            category = categories.first()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_financify),
                            contentDescription = "Logo",
                            modifier = Modifier.size(50.dp)
                        )
                        Text(
                            if (transactionId != null && transactionId != -1) "Editar" else "Agregar",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
                    }
                },
                actions = {
                    if (transactionId != null && transactionId != -1 && originalTransaction != null) {
                        IconButton(onClick = { showDeleteTransactionConfirmation = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Type Selection
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = type == "INCOME", onClick = { type = "INCOME" })
                Text("Ingreso")
                Spacer(modifier = Modifier.padding(8.dp))
                RadioButton(selected = type == "EXPENSE", onClick = { type = "EXPENSE" })
                Text("Gasto")
            }

            // Account Selector
            ExposedDropdownMenuBox(
                expanded = accountExpanded,
                onExpandedChange = { accountExpanded = !accountExpanded }
            ) {
                OutlinedTextField(
                    value = selectedAccount?.name ?: "Seleccionar Cuenta",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Cuenta") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountExpanded) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = accountExpanded,
                    onDismissRequest = { accountExpanded = false }
                ) {
                    accounts.forEach { account ->
                        DropdownMenuItem(
                            text = { Text(account.name) },
                            onClick = {
                                selectedAccount = account
                                accountExpanded = false
                            }
                        )
                    }
                }
            }

            val amountValue = amount.toDoubleOrNull()
            val amountError = amount.isNotEmpty() && (amountValue == null || amountValue <= 0.0)

            OutlinedTextField(
                value = amount,
                onValueChange = { if (it.all { char -> char.isDigit() || char == '.' || char == '-' }) amount = it },
                label = { Text("Monto") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                isError = amountError,
                supportingText = {
                    if (amountError) {
                        Text("El monto debe ser mayor a 0", color = MaterialTheme.colorScheme.error)
                    }
                }
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descripción") },
                modifier = Modifier.fillMaxWidth()
            )
            
            // Category Selector (Selection-only)
            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = !categoryExpanded }
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Categoría") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                category = cat
                                categoryExpanded = false
                            },
                            trailingIcon = if (cat in customCategories) ({
                                IconButton(
                                    onClick = {
                                        categoryToDelete = cat
                                    },
                                    modifier = androidx.compose.ui.Modifier.size(20.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Eliminar categoría",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                                    )
                                }
                            }) else null
                        )
                    }
                    androidx.compose.material3.HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("➕ Añadir nueva categoría", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) },
                        onClick = {
                            categoryExpanded = false
                            showAddCategoryDialog = true
                        }
                    )
                }
            }

            // Date Picker
            OutlinedTextField(
                value = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(selectedDate)),
                onValueChange = {},
                readOnly = true,
                label = { Text("Fecha") },
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Default.DateRange, contentDescription = "Seleccionar Fecha")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (showDatePicker) {
                val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDate)
                DatePickerDialog(
                    onDismissRequest = { showDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            datePickerState.selectedDateMillis?.let { newDateMillis ->
                                val currentTime = Calendar.getInstance()
                                currentTime.timeInMillis = selectedDate
                                
                                // The DatePicker returns UTC midnight, but we just want the date parts.
                                // Actually, DatePicker returns UTC time. Let's create a UTC calendar to get day/month/year,
                                // then set those into local calendar.
                                val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
                                utcCal.timeInMillis = newDateMillis
                                
                                val localCal = Calendar.getInstance()
                                localCal.timeInMillis = selectedDate
                                localCal.set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                                localCal.set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                                localCal.set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                                
                                selectedDate = localCal.timeInMillis
                            }
                            showDatePicker = false
                        }) {
                            Text("OK")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDatePicker = false }) {
                            Text("Cancel")
                        }
                    }
                ) {
                    DatePicker(state = datePickerState)
                }
            }

            Button(
                onClick = {
                    if (amount.isNotEmpty() && selectedAccount != null && category.isNotEmpty()) {
                        if (originalTransaction != null) {
                            viewModel.updateTransaction(
                                id = originalTransaction!!.id,
                                amount = amount.toDoubleOrNull() ?: 0.0,
                                description = description,
                                category = category,
                                type = type,
                                accountId = selectedAccount!!.id,
                                originalTransaction = originalTransaction!!.copy(date = selectedDate)
                            )
                        } else {
                            viewModel.addTransaction(
                                amount = amount.toDoubleOrNull() ?: 0.0,
                                description = description,
                                category = category,
                                type = type,
                                accountId = selectedAccount!!.id,
                                date = selectedDate
                            )
                        }
                        navController.popBackStack()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = amount.isNotBlank() && !amountError && selectedAccount != null && category.isNotEmpty()
            ) {
                Text(if (originalTransaction != null) "Actualizar Transacción" else "Guardar Transacción")
            }
        }
    }

    if (showAddCategoryDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("Nueva Categoría") },
            text = {
                OutlinedTextField(
                    value = newCategoryText,
                    onValueChange = { newCategoryText = it },
                    label = { Text("Nombre de categoría") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newCategoryText.isNotBlank()) {
                            viewModel.addCustomCategory(newCategoryText.trim())
                            category = newCategoryText.trim()
                            newCategoryText = ""
                            showAddCategoryDialog = false
                        }
                    }
                ) {
                    Text("Añadir")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showDeleteTransactionConfirmation && originalTransaction != null) {
        ConfirmationDialog(
            title = "Eliminar transacción",
            message = "¿Seguro que deseas eliminar esta transacción?",
            confirmButtonText = "Eliminar",
            onConfirm = {
                viewModel.deleteTransaction(originalTransaction!!)
                showDeleteTransactionConfirmation = false
                navController.popBackStack()
            },
            onDismiss = { showDeleteTransactionConfirmation = false },
            isDestructive = true
        )
    }

    categoryToDelete?.let { cat ->
        ConfirmationDialog(
            title = "Eliminar categoría",
            message = "¿Seguro que deseas eliminar la categoría $cat?",
            confirmButtonText = "Eliminar",
            onConfirm = {
                viewModel.removeCustomCategory(cat)
                if (category == cat) category = categories.firstOrNull { it != cat } ?: ""
                categoryToDelete = null
            },
            onDismiss = { categoryToDelete = null },
            isDestructive = true
        )
    }
}
