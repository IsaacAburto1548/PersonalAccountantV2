package com.example.personalaccountant.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import android.net.Uri
import com.example.personalaccountant.data.Account
import com.example.personalaccountant.data.AccountType
import com.example.personalaccountant.data.CapturedTransactionStatus
import com.example.personalaccountant.data.CapturedTransaction
import com.example.personalaccountant.data.Transaction
import com.example.personalaccountant.data.TransactionType
import com.example.personalaccountant.data.repository.FinanceRepository
import com.example.personalaccountant.utils.ReceiptScanner
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import com.example.personalaccountant.utils.CsvExporter
import com.example.personalaccountant.utils.PdfExporter
import com.example.personalaccountant.data.prefs.PreferenceManager
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToLong

sealed class DashboardUiEvent {
    data class ShowSnackbar(val message: String) : DashboardUiEvent()
    data class PdfGenerated(val file: File) : DashboardUiEvent()
    data class CsvGenerated(val file: File) : DashboardUiEvent()
}

data class SpendingCategory(val category: String, val amount: Long, val percentage: Float)
data class IncomeExpenseStat(val income: Long, val expense: Long)

sealed class DashboardUiState {
    object Loading : DashboardUiState()
    data class Success(
        val totalBalance: Long,
        val accounts: List<Account>,
        val recentTransactions: List<Transaction>,
        val spendingByCategory: List<SpendingCategory>
    ) : DashboardUiState()
    data class Error(val message: String) : DashboardUiState()
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: FinanceRepository,
    private val pdfExporter: PdfExporter,
    private val csvExporter: CsvExporter,
    private val preferenceManager: PreferenceManager
) : ViewModel() {

    private val _uiEvent = Channel<DashboardUiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    val totalBalance: StateFlow<Long> = repository.totalBalance
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val isDarkMode: StateFlow<Boolean> = preferenceManager.isDarkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val accounts: StateFlow<List<Account>> = repository.allAccounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeAccountId = preferenceManager.activeAccountId

    val activeAccount: StateFlow<Account?> = combine(accounts, activeAccountId) { accountList, activeId ->
        accountList.firstOrNull { it.id == activeId } ?: accountList.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeAccountBalance: StateFlow<Long> = activeAccount
        .map { it?.currentBalance ?: 0L }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val pendingCapturedTransactions: StateFlow<List<com.example.personalaccountant.data.CapturedTransaction>> = repository.pendingCapturedTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            accounts.collect { accountList ->
                val activeId = activeAccountId.value
                if (accountList.isNotEmpty() && accountList.none { it.id == activeId }) {
                    preferenceManager.setActiveAccountId(accountList.first().id)
                }
            }
        }
    }

    private val _selectedAccountIds = kotlinx.coroutines.flow.MutableStateFlow<Set<Int>>(emptySet())
    val selectedAccountIds = _selectedAccountIds.asStateFlow()

    private val _isSelectionMode = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isSelectionMode = _isSelectionMode.asStateFlow()

    fun toggleSelection(accountId: Int) {
        if (!_isSelectionMode.value) {
            _isSelectionMode.value = true
        }
        val current = _selectedAccountIds.value
        if (current.contains(accountId)) {
            _selectedAccountIds.value = current - accountId
            if (_selectedAccountIds.value.isEmpty()) {
                _isSelectionMode.value = false
            }
        } else {
            _selectedAccountIds.value = current + accountId
        }
    }

    fun clearSelection() {
        _isSelectionMode.value = false
        _selectedAccountIds.value = emptySet()
    }

    fun deleteSelectedAccounts() {
        viewModelScope.launch {
            val idsToDelete = _selectedAccountIds.value
            val accountsToDelete = accounts.value.filter { it.id in idsToDelete }
            accountsToDelete.forEach { repository.deleteAccount(it) }
            _uiEvent.send(DashboardUiEvent.ShowSnackbar("${idsToDelete.size} cuentas eliminadas"))
            clearSelection()
        }
    }

    val recentTransactions: StateFlow<List<Transaction>> = repository.allTransactions
        .combine(activeAccount) { transactions, account ->
            account?.let { selectedAccount ->
                transactions.filter { it.accountId == selectedAccount.id }
            } ?: emptyList()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val spendingByCategory: StateFlow<List<SpendingCategory>> = recentTransactions
        .map { transactions ->
            val expenses = transactions.filter { it.type == TransactionType.EXPENSE }
            val total = expenses.sumOf { it.amount }
            if (total == 0L) return@map emptyList()
            expenses
                .groupBy { it.category.categoryKey() }
                .map { (_, txs) ->
                    val amount = txs.sumOf { it.amount }
                    SpendingCategory(
                        txs.firstOrNull()?.category?.cleanCategory()?.ifBlank { "General" } ?: "General",
                        amount,
                        (amount.toDouble() / total.toDouble()).toFloat()
                    )
                }
                .sortedByDescending { it.amount }
                .take(5)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val incomeExpenseStat: StateFlow<IncomeExpenseStat> = recentTransactions
        .map { transactions ->
            val income = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
            val expense = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
            IncomeExpenseStat(income, expense)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), IncomeExpenseStat(0L, 0L))

    private val currentMonth = Calendar.getInstance().get(Calendar.MONTH)
    private val currentYear = Calendar.getInstance().get(Calendar.YEAR)

    val chartData: StateFlow<Map<String, Long>> = repository.allTransactions.map { transactions ->
        val monthTxs = transactions.filter { tx ->
            val cal = Calendar.getInstance().apply { timeInMillis = tx.date }
            cal.get(Calendar.MONTH) == currentMonth && cal.get(Calendar.YEAR) == currentYear
        }
        val categoryTotals = monthTxs.groupBy { it.category.categoryKey() }
            .mapValues { entry -> entry.value.sumOf { tx -> tx.amount } }
        categoryTotals
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun setActiveAccount(accountId: Int) {
        preferenceManager.setActiveAccountId(accountId)
    }

    fun exportMonthlyReport() {
        viewModelScope.launch {
            val calendar = Calendar.getInstance()
            val monthName = calendar.getDisplayName(Calendar.MONTH, Calendar.LONG, java.util.Locale("es", "ES"))
            val year = calendar.get(Calendar.YEAR)
            
            val txs = repository.allTransactions.first() 
            val accs = repository.allAccounts.first()
            
            val file = pdfExporter.generateMonthlyReport(txs, accs, monthName ?: "Actual", year)
            if (file != null) {
                _uiEvent.send(DashboardUiEvent.PdfGenerated(file))
            } else {
                _uiEvent.send(DashboardUiEvent.ShowSnackbar("Error al generar el PDF"))
            }
        }
    }

    fun exportMonthlyCsvReport() {
        viewModelScope.launch {
            val calendar = Calendar.getInstance()
            val monthName = calendar.getDisplayName(Calendar.MONTH, Calendar.LONG, java.util.Locale("es", "ES"))
            val year = calendar.get(Calendar.YEAR)
            
            val txs = repository.allTransactions.first() 
            val accs = repository.allAccounts.first()
            
            val file = csvExporter.generateMonthlyReport(txs, accs, monthName ?: "Actual", year)
            if (file != null) {
                _uiEvent.send(DashboardUiEvent.CsvGenerated(file))
            } else {
                _uiEvent.send(DashboardUiEvent.ShowSnackbar("Error al generar el CSV"))
            }
        }
    }

    fun seedDataIfEmpty(
        onDone: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            val currentAccounts = repository.allAccounts.first()
            if (currentAccounts.isEmpty()) {
                repository.addAccount(Account(name = "Efectivo", currentBalance = 0L, type = AccountType.CASH))
                repository.addAccount(Account(name = "Cuenta Principal", currentBalance = 0L, type = AccountType.BANK))
                _uiEvent.send(DashboardUiEvent.ShowSnackbar("Cuentas iniciales creadas"))
            }
            onDone?.invoke()
        }
    }

    fun addAccount(name: String, balance: Double, type: String) {
        viewModelScope.launch {
            repository.addAccount(Account(name = name, currentBalance = balance.roundToLong(), type = AccountType.fromStorage(type)))
            _uiEvent.send(DashboardUiEvent.ShowSnackbar("Cuenta creada: $name"))
        }
    }

    fun toggleDarkMode() {
        preferenceManager.toggleDarkMode()
    }

    fun deleteAccount(account: Account) {
        viewModelScope.launch {
            repository.deleteAccount(account)
            _uiEvent.send(DashboardUiEvent.ShowSnackbar("Cuenta eliminada: ${account.name}"))
        }
    }

    fun updateAccount(account: Account) {
        viewModelScope.launch {
            repository.updateAccount(account)
            _uiEvent.send(DashboardUiEvent.ShowSnackbar("Cuenta actualizada"))
        }
    }

    fun renameAccount(account: Account, newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isBlank()) return

        viewModelScope.launch {
            repository.updateAccount(account.copy(name = cleanName))
            _uiEvent.send(DashboardUiEvent.ShowSnackbar("Cuenta renombrada"))
        }
    }

    // ---------------------------------------------------------------------------
    // Receipt Scanner
    // ---------------------------------------------------------------------------
    private val _scanState = kotlinx.coroutines.flow.MutableStateFlow(ScanState.Idle)
    val scanState: kotlinx.coroutines.flow.StateFlow<ScanState> = _scanState.asStateFlow()

    private val _scanMessage = kotlinx.coroutines.flow.MutableStateFlow("Analizando imagen...")
    val scanMessage: kotlinx.coroutines.flow.StateFlow<String> = _scanMessage.asStateFlow()

    private val _lastScannedTransaction = kotlinx.coroutines.flow.MutableStateFlow<CapturedTransaction?>(null)
    val lastScannedTransaction: kotlinx.coroutines.flow.StateFlow<CapturedTransaction?> = _lastScannedTransaction.asStateFlow()

    fun clearLastScannedTransaction() {
        _lastScannedTransaction.value = null
    }

    fun processReceiptImage(context: Context, uri: Uri) {
        viewModelScope.launch {
            _scanState.value = ScanState.Scanning
            _scanMessage.value = "Analizando factura..."
            try {
                val apiKey = preferenceManager.getGeminiApiKey()
                val result = ReceiptScanner.scan(context, uri, apiKey.ifBlank { null })

                val transaction = CapturedTransaction(
                    originalText = result.rawText.take(500),
                    extractedAmount = result.amount?.roundToLong(),
                    extractedMerchant = result.merchant,
                    extractedCategory = result.category,
                    extractedType = TransactionType.fromStorage(result.type),
                    date = System.currentTimeMillis(),
                    sourcePackage = "SCANNER",
                    status = CapturedTransactionStatus.PENDING
                )
                val id = repository.addCapturedTransaction(transaction)
                _lastScannedTransaction.value = transaction.copy(id = id.toInt())
                _scanState.value = ScanState.Done
                _uiEvent.send(DashboardUiEvent.ShowSnackbar("✅ Factura analizada. Revisa tus pendientes."))
            } catch (e: Exception) {
                _scanState.value = ScanState.Error
                _uiEvent.send(DashboardUiEvent.ShowSnackbar("Error al analizar la imagen: ${e.message}"))
            } finally {
                kotlinx.coroutines.delay(1500)
                _scanState.value = ScanState.Idle
            }
        }
    }

    fun processBankStatementImage(context: Context, uri: Uri, accountId: Int) {
        viewModelScope.launch {
            _scanState.value = ScanState.Scanning
            _scanMessage.value = "Importando movimientos..."
            try {
                val account = repository.allAccounts.first().firstOrNull { it.id == accountId }
                    ?: throw IllegalStateException("Selecciona una cuenta valida")
                val apiKey = preferenceManager.getGeminiApiKey()
                val movements = ReceiptScanner.scanBankStatement(context, uri, apiKey.ifBlank { null })

                if (movements.isEmpty()) {
                    _uiEvent.send(DashboardUiEvent.ShowSnackbar("No se encontraron movimientos en la imagen"))
                    return@launch
                }

                movements.forEach { movement ->
                    repository.addTransaction(
                        Transaction(
                            type = TransactionType.fromStorage(movement.type),
                            amount = movement.amount.roundToLong(),
                            date = movement.date.toTimestampOrNow(),
                            description = movement.description.ifBlank { "Movimiento bancario" },
                            category = movement.category.ifBlank { "General" },
                            accountId = account.id
                        )
                    )
                }

                preferenceManager.setActiveAccountId(account.id)
                _scanState.value = ScanState.Done
                _uiEvent.send(
                    DashboardUiEvent.ShowSnackbar(
                        "${movements.size} movimientos importados en ${account.name}"
                    )
                )
            } catch (e: Exception) {
                _scanState.value = ScanState.Error
                _uiEvent.send(DashboardUiEvent.ShowSnackbar("Error al importar movimientos: ${e.message}"))
            } finally {
                kotlinx.coroutines.delay(1500)
                _scanState.value = ScanState.Idle
                _scanMessage.value = "Analizando imagen..."
            }
        }
    }

    private fun String.toTimestampOrNow(): Long {
        val normalized = trim()
        val formats = listOf(
            SimpleDateFormat("yyyy-MM-dd", Locale.US),
            SimpleDateFormat("dd/MM/yyyy", Locale.US),
            SimpleDateFormat("dd-MM-yyyy", Locale.US)
        )

        for (format in formats) {
            runCatching {
                format.isLenient = false
                return format.parse(normalized)?.time ?: System.currentTimeMillis()
            }
        }
        return System.currentTimeMillis()
    }

    private fun String.cleanCategory(): String {
        return trim().replace(Regex("\\s+"), " ")
    }

    private fun String.categoryKey(): String {
        return cleanCategory().ifBlank { "General" }.lowercase()
    }
}

enum class ScanState { Idle, Scanning, Done, Error }
