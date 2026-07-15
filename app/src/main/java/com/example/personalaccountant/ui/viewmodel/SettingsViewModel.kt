package com.example.personalaccountant.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.personalaccountant.data.prefs.PreferenceManager
import com.example.personalaccountant.utils.ReceiptScanner
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class VerificationState { Idle, Verifying, Valid, Invalid }

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferenceManager: PreferenceManager
) : ViewModel() {

    val geminiApiKey: StateFlow<String> = preferenceManager.geminiApiKey

    private val _verificationState = MutableStateFlow<VerificationState>(VerificationState.Idle)
    val verificationState: StateFlow<VerificationState> = _verificationState.asStateFlow()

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
}
