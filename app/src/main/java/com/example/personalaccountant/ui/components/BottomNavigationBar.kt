package com.example.personalaccountant.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController

@Composable
fun BottomNavigationBar(
    navController: NavController,
    currentRoute: String,
    onNavigate: ((String) -> Unit)? = null
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        NavigationBarItem(
            icon = { Icon(Icons.Default.PieChart, contentDescription = "Inicio") },
            label = { Text("Inicio", fontWeight = if (currentRoute == "dashboard") FontWeight.Bold else FontWeight.Normal) },
            selected = currentRoute == "dashboard",
            onClick = {
                if (currentRoute != "dashboard") {
                    onNavigate?.invoke("dashboard") ?: navController.navigate("dashboard")
                }
            }
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.EventRepeat, contentDescription = "Pagos Fijos") },
            label = { Text("Pagos", fontWeight = if (currentRoute == "fixed_payments") FontWeight.Bold else FontWeight.Normal) },
            selected = currentRoute == "fixed_payments",
            onClick = {
                if (currentRoute != "fixed_payments") {
                    onNavigate?.invoke("fixed_payments") ?: navController.navigate("fixed_payments")
                }
            }
        )
        NavigationBarItem(
            icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = "Historial") },
            label = { Text("Historial", fontWeight = if (currentRoute == "transaction_history") FontWeight.Bold else FontWeight.Normal) },
            selected = currentRoute == "transaction_history",
            onClick = {
                if (currentRoute != "transaction_history") {
                    onNavigate?.invoke("transaction_history") ?: navController.navigate("transaction_history")
                }
            }
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.People, contentDescription = "Deudas") },
            label = { Text("Deudas", fontWeight = if (currentRoute == "debts") FontWeight.Bold else FontWeight.Normal) },
            selected = currentRoute == "debts",
            onClick = {
                if (currentRoute != "debts") {
                    onNavigate?.invoke("debts") ?: navController.navigate("debts")
                }
            }
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.AutoFixHigh, contentDescription = "Herramientas") },
            label = { Text("Herram.", fontWeight = if (currentRoute == "tools") FontWeight.Bold else FontWeight.Normal) },
            selected = currentRoute == "tools",
            onClick = {
                if (currentRoute != "tools") {
                    onNavigate?.invoke("tools") ?: navController.navigate("tools")
                }
            }
        )
    }
}
