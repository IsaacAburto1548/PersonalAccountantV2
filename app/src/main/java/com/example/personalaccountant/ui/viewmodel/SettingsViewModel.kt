package com.example.personalaccountant.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.personalaccountant.data.ClassificationRule
import com.example.personalaccountant.data.backup.BackupExporter
import com.example.personalaccountant.data.backup.BackupCrypto
import com.example.personalaccountant.data.backup.BackupImportMode
import com.example.personalaccountant.data.backup.BackupImportResult
import com.example.personalaccountant.data.backup.BackupImporter
import com.example.personalaccountant.data.backup.BackupPreview
import com.example.personalaccountant.data.prefs.GeminiApiKeyState
import com.example.personalaccountant.data.prefs.PreferenceManager
import com.example.personalaccountant.data.repository.FinanceRepository
import com.example.personalaccountant.data.reconciliation.ReconciliationEngine
import com.example.personalaccountant.data.reconciliation.ReconciliationSummary
import com.example.personalaccountant.utils.ReceiptScanner
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class VerificationState { Idle, Verifying, Valid, Invalid }

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferenceManager: PreferenceManager,
    private val backupExporter: BackupExporter,
    private val backupImporter: BackupImporter,
    private val financeRepository: FinanceRepository,
    private val reconciliationEngine: ReconciliationEngine
) : ViewModel() {

    val geminiApiKey: StateFlow<String> = preferenceManager.geminiApiKey
    val geminiApiKeyState: StateFlow<GeminiApiKeyState> = preferenceManager.geminiApiKeyState
    val monitoredNotificationPackages: StateFlow<Set<String>> = preferenceManager.monitoredNotificationPackages
    val classificationRules: StateFlow<List<ClassificationRule>> =
        financeRepository.allClassificationRules.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    val reconciliationSummary: StateFlow<ReconciliationSummary> =
        combine(financeRepository.allCapturedTransactions, financeRepository.allTransactions) { captured, transactions ->
            reconciliationEngine.findCandidates(captured, transactions)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ReconciliationSummary(emptyList())
        )

    private val _verificationState = MutableStateFlow<VerificationState>(VerificationState.Idle)
    val verificationState: StateFlow<VerificationState> = _verificationState.asStateFlow()

    private val _backupPreview = MutableStateFlow<BackupPreview?>(null)
    val backupPreview: StateFlow<BackupPreview?> = _backupPreview.asStateFlow()

    private val _backupImportResult = MutableStateFlow<BackupImportResult?>(null)
    val backupImportResult: StateFlow<BackupImportResult?> = _backupImportResult.asStateFlow()

    private val _backupError = MutableStateFlow<String?>(null)
    val backupError: StateFlow<String?> = _backupError.asStateFlow()

    private val _encryptedBackupNeedsPassword = MutableStateFlow(false)
    val encryptedBackupNeedsPassword: StateFlow<Boolean> = _encryptedBackupNeedsPassword.asStateFlow()

    private var pendingBackupJson: String? = null
    private var pendingEncryptedBackupJson: String? = null

    init {
        viewModelScope.launch {
            geminiApiKey.collect { key ->
                if (key.isNotBlank() && _verificationState.value == VerificationState.Idle) {
                    _verificationState.value = VerificationState.Valid
                }
            }
        }
    }

    fun saveAndVerifyKey(key: String) {
        viewModelScope.launch {
            val cleanKey = key.trim()
            if (cleanKey.isBlank()) {
                clearKey()
                return@launch
            }

            _verificationState.value = VerificationState.Verifying
            val isValid = ReceiptScanner.verifyGeminiKey(cleanKey)
            if (isValid) {
                preferenceManager.setGeminiApiKey(cleanKey)
                _verificationState.value = VerificationState.Valid
            } else {
                _verificationState.value = VerificationState.Invalid
            }
        }
    }

    fun clearKey() {
        viewModelScope.launch {
            preferenceManager.setGeminiApiKey("")
            _verificationState.value = VerificationState.Idle
        }
    }

    fun saveMonitoredNotificationPackages(rawPackages: String) {
        val packages = rawPackages
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()
        preferenceManager.setMonitoredNotificationPackages(packages)
    }

    suspend fun buildBackupJson(): String {
        return backupExporter.exportJson()
    }

    suspend fun buildBackupJson(password: String): String {
        val plainJson = backupExporter.exportJson()
        return if (password.isBlank()) plainJson else BackupCrypto.encrypt(plainJson, password)
    }

    fun loadBackupPreview(json: String) {
        viewModelScope.launch {
            runCatching {
                if (BackupCrypto.isEncrypted(json)) {
                    pendingEncryptedBackupJson = json
                    pendingBackupJson = null
                    _backupPreview.value = null
                    _backupImportResult.value = null
                    _backupError.value = null
                    _encryptedBackupNeedsPassword.value = true
                    return@launch
                }
                val preview = backupImporter.preview(json)
                pendingBackupJson = json
                pendingEncryptedBackupJson = null
                _backupPreview.value = preview
                _backupImportResult.value = null
                _backupError.value = null
                _encryptedBackupNeedsPassword.value = false
            }.onFailure { error ->
                pendingBackupJson = null
                _backupPreview.value = null
                _backupError.value = error.message ?: "No se pudo leer el respaldo."
            }
        }
    }

    fun unlockEncryptedBackup(password: String) {
        val encryptedJson = pendingEncryptedBackupJson ?: return
        viewModelScope.launch {
            runCatching {
                BackupCrypto.decrypt(encryptedJson, password)
            }.onSuccess { plainJson ->
                pendingEncryptedBackupJson = null
                _encryptedBackupNeedsPassword.value = false
                loadBackupPreview(plainJson)
            }.onFailure { error ->
                _backupError.value = error.message ?: "No se pudo descifrar el respaldo."
            }
        }
    }

    fun importPendingBackup(mode: BackupImportMode) {
        val json = pendingBackupJson ?: return
        viewModelScope.launch {
            runCatching {
                backupImporter.importJson(json, mode)
            }.onSuccess { result ->
                _backupImportResult.value = result
                _backupPreview.value = null
                pendingBackupJson = null
                _backupError.value = null
            }.onFailure { error ->
                _backupError.value = error.message ?: "No se pudo importar el respaldo."
            }
        }
    }

    fun dismissBackupMessages() {
        _backupPreview.value = null
        _backupImportResult.value = null
        _backupError.value = null
        pendingBackupJson = null
        pendingEncryptedBackupJson = null
        _encryptedBackupNeedsPassword.value = false
    }

    fun addClassificationRule(keyword: String, category: String?, transactionType: String?) {
        viewModelScope.launch {
            if (keyword.isBlank()) return@launch
            financeRepository.addClassificationRule(
                ClassificationRule(
                    keyword = keyword.trim(),
                    suggestedPersonId = null,
                    suggestedCategory = category?.trim()?.takeIf { it.isNotBlank() },
                    suggestedTransactionType = transactionType?.trim()?.takeIf { it.isNotBlank() }
                )
            )
        }
    }

    fun deleteClassificationRule(rule: ClassificationRule) {
        viewModelScope.launch {
            financeRepository.deleteClassificationRule(rule)
        }
    }

    fun discardCapturedCandidate(capturedTransactionId: Int) {
        viewModelScope.launch {
            financeRepository.updateCapturedTransactionStatus(
                capturedTransactionId,
                com.example.personalaccountant.data.CapturedTransactionStatus.DISCARDED
            )
        }
    }
}
