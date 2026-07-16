package com.example.personalaccountant.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.personalaccountant.data.CapturedTransaction
import com.example.personalaccountant.data.CapturedTransactionStatus
import com.example.personalaccountant.data.ClassificationRule
import com.example.personalaccountant.data.DebtTransaction
import com.example.personalaccountant.data.DebtTransactionType
import com.example.personalaccountant.data.Person
import com.example.personalaccountant.data.Transaction
import com.example.personalaccountant.data.TransactionType
import com.example.personalaccountant.data.repository.FinanceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.absoluteValue
import kotlin.math.roundToLong

@HiltViewModel
class DebtsViewModel @Inject constructor(private val repository: FinanceRepository) : ViewModel() {

    val pendingCapturedTransactions: StateFlow<List<CapturedTransaction>> =
        repository.pendingCapturedTransactions.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allPersons: StateFlow<List<Person>> =
        repository.allPersons.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
        
    val allRules: StateFlow<List<ClassificationRule>> = 
        repository.allClassificationRules.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val totalOwedToMe: StateFlow<Long> = allPersons.map { persons ->
        persons.filter { it.balance > 0 }.sumOf { it.balance }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val totalIOwe: StateFlow<Long> = allPersons.map { persons ->
        persons.filter { it.balance < 0 }.sumOf { it.balance.absoluteValue }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)
    
    fun getTransactionsForPerson(personId: Int): StateFlow<List<DebtTransaction>> {
        return repository.getTransactionsForPerson(personId).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    fun addPerson(name: String, initialBalance: Double = 0.0, onComplete: (Int) -> Unit) {
        viewModelScope.launch {
            val id = repository.addPerson(Person(name = name, balance = initialBalance.roundToLong()))
            onComplete(id.toInt())
        }
    }
    
    fun addDebtTransaction(personId: Int, amount: Long, type: String, description: String) {
        viewModelScope.launch {
            repository.addDebtTransaction(
                DebtTransaction(
                    personId = personId,
                    amount = amount,
                    type = DebtTransactionType.fromStorage(type),
                    date = System.currentTimeMillis(),
                    description = description
                )
            )
        }
    }
    
    fun classifyAsRegularTransaction(
        capturedTx: CapturedTransaction,
        accountId: Int,
        type: String,
        category: String,
        description: String,
        amount: Long
    ) {
        viewModelScope.launch {
            val transaction = Transaction(
                type = TransactionType.fromStorage(type),
                amount = amount,
                date = capturedTx.date,
                description = description.ifBlank { capturedTx.extractedMerchant ?: "Transacción capturada" },
                category = category,
                accountId = accountId
            )
            repository.classifyCapturedAsTransaction(capturedTx.id, transaction)
        }
    }
    
    fun classifyAsDebt(capturedTx: CapturedTransaction, personId: Int, type: String, description: String, amount: Long) {
         viewModelScope.launch {
            repository.classifyCapturedAsDebt(
                capturedTx.id,
                DebtTransaction(
                    personId = personId,
                    amount = amount,
                    type = DebtTransactionType.fromStorage(type),
                    date = capturedTx.date,
                    description = description.ifBlank { capturedTx.extractedMerchant ?: "Movimiento de deuda capturado" }
                )
            )
        }
    }

    fun discardCapturedTransaction(capturedTx: CapturedTransaction) {
        viewModelScope.launch {
            repository.updateCapturedTransactionStatus(capturedTx.id, CapturedTransactionStatus.DISCARDED)
        }
    }
    
    fun deletePerson(person: Person) {
        viewModelScope.launch {
            repository.deletePerson(person)
        }
    }
}

class DebtsViewModelFactory(private val repository: FinanceRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DebtsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DebtsViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

