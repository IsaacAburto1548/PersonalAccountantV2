package com.example.personalaccountant.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.personalaccountant.data.Account
import com.example.personalaccountant.data.CapturedTransaction
import com.example.personalaccountant.data.Person

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassificationDialog(
    capturedTx: CapturedTransaction,
    accounts: List<Account>,
    persons: List<Person>,
    onDismiss: () -> Unit,
    onClassifyAsRegular: (accountId: Int, type: String, category: String, description: String, amount: Double) -> Unit,
    onClassifyAsDebt: (personId: Int, type: String, description: String, amount: Double) -> Unit,
    onAddPerson: (String) -> Unit,
    onDiscard: () -> Unit
) {
    var classificationMode by remember { mutableStateOf("REGULAR") } // "REGULAR" or "DEBT"
    
    // Regular state
    var selectedAccountId by remember { mutableIntStateOf(accounts.firstOrNull()?.id ?: -1) }
    var selectedType by remember { mutableStateOf(capturedTx.extractedType ?: "EXPENSE") }
    var category by remember { mutableStateOf(capturedTx.extractedCategory ?: "General") }
    var description by remember { mutableStateOf(capturedTx.extractedMerchant ?: "") }
    var amount by remember { mutableDoubleStateOf(capturedTx.extractedAmount ?: 0.0) }
    
    // Debt state
    var selectedPersonId by remember { mutableIntStateOf(persons.firstOrNull()?.id ?: -1) }
    var debtType by remember { mutableStateOf("LENT") } // LENT, BORROWED, REPAYMENT_FROM, REPAYMENT_TO

    var accountExpanded by remember { mutableStateOf(false) }
    var personExpanded by remember { mutableStateOf(false) }
    var typeExpanded by remember { mutableStateOf(false) }
    var debtTypeExpanded by remember { mutableStateOf(false) }
    
    var isAddingNewPerson by remember { mutableStateOf(persons.isEmpty()) }
    var newPersonName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clasificar Transacción") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Texto original: ${capturedTx.originalText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = classificationMode == "REGULAR",
                        onClick = { classificationMode = "REGULAR" },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("Ingreso/Gasto")
                    }
                    SegmentedButton(
                        selected = classificationMode == "DEBT",
                        onClick = { classificationMode = "DEBT" },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("Deuda/Préstamo")
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = amount.toString(),
                    onValueChange = { amount = it.toDoubleOrNull() ?: 0.0 },
                    label = { Text("Monto") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (classificationMode == "REGULAR") {
                    // --- REGULAR TRANSACTION FIELDS ---
                    
                    // Type Selection
                    ExposedDropdownMenuBox(
                        expanded = typeExpanded,
                        onExpandedChange = { typeExpanded = !typeExpanded }
                    ) {
                        OutlinedTextField(
                            value = if (selectedType == "INCOME") "Ingreso" else "Gasto",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Tipo") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = typeExpanded,
                            onDismissRequest = { typeExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Gasto") },
                                onClick = { selectedType = "EXPENSE"; typeExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Ingreso") },
                                onClick = { selectedType = "INCOME"; typeExpanded = false }
                            )
                        }
                    }

                    // Account Selection
                    ExposedDropdownMenuBox(
                        expanded = accountExpanded,
                        onExpandedChange = { accountExpanded = !accountExpanded }
                    ) {
                        OutlinedTextField(
                            value = accounts.find { it.id == selectedAccountId }?.name ?: "Seleccionar Cuenta",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Cuenta") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountExpanded) },
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = accountExpanded,
                            onDismissRequest = { accountExpanded = false }
                        ) {
                            accounts.forEach { account ->
                                DropdownMenuItem(
                                    text = { Text(account.name) },
                                    onClick = { selectedAccountId = account.id; accountExpanded = false }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Categoría") },
                        modifier = Modifier.fillMaxWidth()
                    )

                } else {
                    // --- DEBT FIELDS ---
                    
                    if (isAddingNewPerson) {
                        OutlinedTextField(
                            value = newPersonName,
                            onValueChange = { newPersonName = it },
                            label = { Text("Nombre de la nueva persona") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (persons.isNotEmpty()) {
                            TextButton(onClick = { isAddingNewPerson = false }) {
                                Text("Usar una persona existente")
                            }
                        }
                    } else {
                        // Person Selection
                        ExposedDropdownMenuBox(
                            expanded = personExpanded,
                            onExpandedChange = { personExpanded = !personExpanded }
                        ) {
                            OutlinedTextField(
                                value = persons.find { it.id == selectedPersonId }?.name ?: "Seleccionar Persona",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Persona") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = personExpanded) },
                                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = personExpanded,
                                onDismissRequest = { personExpanded = false }
                            ) {
                                persons.forEach { person ->
                                    DropdownMenuItem(
                                        text = { Text(person.name) },
                                        onClick = { selectedPersonId = person.id; personExpanded = false }
                                    )
                                }
                            }
                        }
                        TextButton(onClick = { isAddingNewPerson = true }) {
                            Text("Añadir nueva persona")
                        }
                    }
                    
                    // Debt Type
                    ExposedDropdownMenuBox(
                        expanded = debtTypeExpanded,
                        onExpandedChange = { debtTypeExpanded = !debtTypeExpanded }
                    ) {
                        val typeDisplay = when (debtType) {
                            "LENT" -> "Le presté dinero"
                            "BORROWED" -> "Me prestó dinero"
                            "REPAYMENT_FROM" -> "Me pagó su deuda"
                            "REPAYMENT_TO" -> "Le pagué mi deuda"
                            else -> ""
                        }
                        OutlinedTextField(
                            value = typeDisplay,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Tipo de Movimiento") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = debtTypeExpanded) },
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = debtTypeExpanded,
                            onDismissRequest = { debtTypeExpanded = false }
                        ) {
                            DropdownMenuItem(text = { Text("Le presté dinero") }, onClick = { debtType = "LENT"; debtTypeExpanded = false })
                            DropdownMenuItem(text = { Text("Me prestó dinero") }, onClick = { debtType = "BORROWED"; debtTypeExpanded = false })
                            DropdownMenuItem(text = { Text("Me pagó su deuda") }, onClick = { debtType = "REPAYMENT_FROM"; debtTypeExpanded = false })
                            DropdownMenuItem(text = { Text("Le pagué mi deuda") }, onClick = { debtType = "REPAYMENT_TO"; debtTypeExpanded = false })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (classificationMode == "REGULAR") {
                        if (selectedAccountId != -1) {
                            onClassifyAsRegular(selectedAccountId, selectedType, category, description, amount)
                        }
                    } else {
                        if (isAddingNewPerson) {
                            if (newPersonName.isNotBlank()) {
                                onAddPerson(newPersonName)
                                // We don't automatically classify yet since person creation is async, 
                                // but we could. For simplicity we just exit and let the user re-open, 
                                // OR better, we could make onClassifyAsDebt handle new person creation!
                                // For now, let's just create the person and exit, leaving it pending.
                                onDismiss()
                            }
                        } else {
                            if (selectedPersonId != -1) {
                                onClassifyAsDebt(selectedPersonId, debtType, description, amount)
                            }
                        }
                    }
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDiscard) {
                    Text("Descartar", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancelar")
                }
            }
        }
    )
}
