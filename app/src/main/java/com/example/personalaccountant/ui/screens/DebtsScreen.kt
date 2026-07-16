package com.example.personalaccountant.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.personalaccountant.data.DebtTransactionType
import com.example.personalaccountant.data.Person
import com.example.personalaccountant.ui.components.ConfirmationDialog
import com.example.personalaccountant.ui.theme.ExpenseRed
import com.example.personalaccountant.ui.theme.IncomeGreen
import com.example.personalaccountant.ui.viewmodel.DebtsViewModel
import com.example.personalaccountant.utils.formatCurrencyWithSymbol

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsScreen(
    debtsViewModel: DebtsViewModel
) {
    val allPersons by debtsViewModel.allPersons.collectAsState()
    val totalOwedToMe by debtsViewModel.totalOwedToMe.collectAsState()
    val totalIOwe by debtsViewModel.totalIOwe.collectAsState()

    var showAddPersonDialog by remember { mutableStateOf(false) }
    var selectedPerson by remember { mutableStateOf<Person?>(null) }
    var personToDelete by remember { mutableStateOf<Person?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Personas y Deudas", fontWeight = FontWeight.Black) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddPersonDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(16.dp),
                elevation = FloatingActionButtonDefaults.elevation(8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Añadir Persona", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            // Summary Dashboard
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(IncomeGreen, IncomeGreen.copy(alpha = 0.7f))
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column {
                            Text("Me deben", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.9f))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                formatCurrencyWithSymbol(totalOwedToMe),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                        }
                    }
                }
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(ExpenseRed, ExpenseRed.copy(alpha = 0.7f))
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column {
                            Text("Yo debo", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.9f))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                formatCurrencyWithSymbol(totalIOwe),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
            Text("Contactos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(allPersons) { person ->
                    PersonCard(
                        person = person,
                        onClick = { selectedPerson = person },
                        onDelete = { personToDelete = person }
                    )
                }
            }
        }
    }

    if (showAddPersonDialog) {
        AddPersonDialog(
            onDismiss = { showAddPersonDialog = false },
            onSave = { name ->
                debtsViewModel.addPerson(name = name, onComplete = {})
                showAddPersonDialog = false
            }
        )
    }
    
    selectedPerson?.let { person ->
        PersonDetailDialog(
            person = person,
            debtsViewModel = debtsViewModel,
            onDismiss = { selectedPerson = null }
        )
    }

    personToDelete?.let { person ->
        ConfirmationDialog(
            title = "Eliminar persona",
            message = "¿Seguro que deseas eliminar ${person.name} y su historial de deudas?",
            confirmButtonText = "Eliminar",
            onConfirm = {
                debtsViewModel.deletePerson(person)
                personToDelete = null
                if (selectedPerson?.id == person.id) selectedPerson = null
            },
            onDismiss = { personToDelete = null },
            isDestructive = true
        )
    }
}

@Composable
fun PersonCard(person: Person, onClick: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                // Avatar circle
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = person.name.take(1).uppercase(),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(person.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    
                    val balanceText = when {
                        person.balance > 0 -> "Te debe: ${formatCurrencyWithSymbol(person.balance)}"
                        person.balance < 0 -> "Le debes: ${formatCurrencyWithSymbol(Math.abs(person.balance))}"
                        else -> "Al día"
                    }
                    val color = when {
                        person.balance > 0 -> IncomeGreen
                        person.balance < 0 -> ExpenseRed
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    
                    Text(balanceText, color = color, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
fun AddPersonDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Añadir Persona") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre") }
            )
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onSave(name) }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun PersonDetailDialog(person: Person, debtsViewModel: DebtsViewModel, onDismiss: () -> Unit) {
    // Collect specific transactions for this person
    val transactions by debtsViewModel.getTransactionsForPerson(person.id).collectAsState(initial = emptyList())
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(person.name) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                val balanceText = when {
                    person.balance > 0 -> "Te debe: ${formatCurrencyWithSymbol(person.balance)}"
                    person.balance < 0 -> "Le debes: ${formatCurrencyWithSymbol(Math.abs(person.balance))}"
                    else -> "Al día"
                }
                Text(balanceText, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
                
                Text("Historial de Movimientos", style = MaterialTheme.typography.labelLarge)
                LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                    if (transactions.isEmpty()) {
                        item { Text("No hay movimientos registrados", modifier = Modifier.padding(vertical = 8.dp)) }
                    }
                    items(transactions) { tx ->
                        val (typeDisplay, color) = when(tx.type) {
                            DebtTransactionType.LENT -> "Préstamo otorgado" to Color(0xFF388E3C)
                            DebtTransactionType.BORROWED -> "Préstamo recibido" to MaterialTheme.colorScheme.error
                            DebtTransactionType.REPAYMENT_FROM -> "Abono recibido" to Color.Blue
                            DebtTransactionType.REPAYMENT_TO -> "Abono realizado" to Color.Blue
                            else -> "Desconocido" to Color.Gray
                        }
                        
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(typeDisplay, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(tx.description, style = MaterialTheme.typography.bodyMedium)
                            }
                            Text(formatCurrencyWithSymbol(tx.amount), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

