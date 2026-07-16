package com.example.personalaccountant.data.prefs

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

private val Context.secureDataStore by preferencesDataStore(name = "financify_secure_prefs")

enum class GeminiApiKeyState {
    Missing,
    Available,
    Invalidated
}

@Singleton
class PreferenceManager @Inject constructor(@ApplicationContext context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences = appContext.getSharedPreferences("financify_prefs", Context.MODE_PRIVATE)
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    private val _isDarkMode = MutableStateFlow(prefs.getBoolean("dark_mode", false))
    val isDarkMode = _isDarkMode.asStateFlow()

    fun setDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean("dark_mode", enabled).apply()
        _isDarkMode.value = enabled
    }

    fun toggleDarkMode() {
        setDarkMode(!_isDarkMode.value)
    }

    private val PREF_CUSTOM_CATEGORIES = "custom_categories"
    private val PREF_ACTIVE_ACCOUNT_ID = "active_account_id"
    private val PREF_MONITORED_NOTIFICATION_PACKAGES = "monitored_notification_packages"

    companion object {
        val DEFAULT_MONITORED_NOTIFICATION_PACKAGES = setOf(
            "com.google.android.apps.walletnfcrel",
            "com.google.android.apps.messaging",
            "com.samsung.android.messaging"
        )
    }
    
    private val _customCategories = MutableStateFlow(
        (prefs.getStringSet(PREF_CUSTOM_CATEGORIES, emptySet())?.toList() ?: emptyList())
            .normalizedCategoryList()
    )
    val customCategories = _customCategories.asStateFlow()

    fun addCustomCategory(category: String) {
        val cleanCategory = category.cleanCategory()
        if (cleanCategory.isBlank()) return

        val current = _customCategories.value.normalizedCategoryList()
        if (current.none { it.categoryKey() == cleanCategory.categoryKey() }) {
            val updated = (current + cleanCategory).normalizedCategoryList()
            prefs.edit().putStringSet(PREF_CUSTOM_CATEGORIES, updated.toSet()).apply()
            _customCategories.value = updated
        }
    }

    fun removeCustomCategory(category: String) {
        val key = category.categoryKey()
        val updated = _customCategories.value
            .filterNot { it.categoryKey() == key }
            .normalizedCategoryList()

        if (updated.size != _customCategories.value.size) {
            prefs.edit().putStringSet(PREF_CUSTOM_CATEGORIES, updated.toSet()).apply()
            _customCategories.value = updated
        }
    }

    // Simulator Preferences
    fun getSimLoan(): String = prefs.getString("sim_loan", "170000") ?: "170000"
    fun setSimLoan(value: String) = prefs.edit().putString("sim_loan", value).apply()

    fun getSimInterest(): String = prefs.getString("sim_interest", "33") ?: "33"
    fun setSimInterest(value: String) = prefs.edit().putString("sim_interest", value).apply()

    fun getSimTerm(): String = prefs.getString("sim_term", "5") ?: "5"
    fun setSimTerm(value: String) = prefs.edit().putString("sim_term", value).apply()

    fun getSimSalary(): String = prefs.getString("sim_salary", "500000") ?: "500000"
    fun setSimSalary(value: String) = prefs.edit().putString("sim_salary", value).apply()

    // Gemini API Key
    private val PREF_GEMINI_API_KEY = "gemini_api_key"
    private val ENCRYPTED_GEMINI_API_KEY = stringPreferencesKey("gemini_api_key_encrypted")
    private val KEYSTORE_ALIAS = "financify_gemini_api_key"

    private val _geminiApiKey = MutableStateFlow(prefs.getString(PREF_GEMINI_API_KEY, "") ?: "")
    val geminiApiKey = _geminiApiKey.asStateFlow()

    private val _geminiApiKeyState = MutableStateFlow(GeminiApiKeyState.Missing)
    val geminiApiKeyState = _geminiApiKeyState.asStateFlow()

    init {
        appScope.launch {
            migrateLegacyGeminiKeyIfNeeded()
            appContext.secureDataStore.data
                .catch { emit(emptyPreferences()) }
                .map { preferences ->
                    preferences[ENCRYPTED_GEMINI_API_KEY]
                        ?.let { encrypted -> decrypt(encrypted) }
                        ?: ""
                }
                .collect { key ->
                    _geminiApiKey.value = key
                    if (_geminiApiKeyState.value != GeminiApiKeyState.Invalidated) {
                        _geminiApiKeyState.value = if (key.isBlank()) GeminiApiKeyState.Missing else GeminiApiKeyState.Available
                    }
                }
        }
    }

    private val _activeAccountId = MutableStateFlow(
        prefs.getInt(PREF_ACTIVE_ACCOUNT_ID, -1).takeIf { it != -1 }
    )
    val activeAccountId = _activeAccountId.asStateFlow()

    private val _monitoredNotificationPackages = MutableStateFlow(
        prefs.getStringSet(PREF_MONITORED_NOTIFICATION_PACKAGES, DEFAULT_MONITORED_NOTIFICATION_PACKAGES)?.toSet()
            ?: DEFAULT_MONITORED_NOTIFICATION_PACKAGES
    )
    val monitoredNotificationPackages = _monitoredNotificationPackages.asStateFlow()

    fun setActiveAccountId(accountId: Int) {
        prefs.edit().putInt(PREF_ACTIVE_ACCOUNT_ID, accountId).apply()
        _activeAccountId.value = accountId
    }

    fun setMonitoredNotificationPackages(packages: Set<String>) {
        val cleaned = packages
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()

        prefs.edit().putStringSet(PREF_MONITORED_NOTIFICATION_PACKAGES, cleaned).apply()
        _monitoredNotificationPackages.value = cleaned
    }

    fun shouldMonitorNotificationPackage(packageName: String): Boolean {
        return _monitoredNotificationPackages.value.contains(packageName)
    }

    suspend fun setGeminiApiKey(key: String) {
        val cleanKey = key.trim()
        appContext.secureDataStore.edit { preferences ->
            if (cleanKey.isBlank()) {
                preferences.remove(ENCRYPTED_GEMINI_API_KEY)
                _geminiApiKeyState.value = GeminiApiKeyState.Missing
            } else {
                preferences[ENCRYPTED_GEMINI_API_KEY] = encrypt(cleanKey)
                _geminiApiKeyState.value = GeminiApiKeyState.Available
            }
        }
        prefs.edit().remove(PREF_GEMINI_API_KEY).apply()
        _geminiApiKey.value = cleanKey
    }

    fun getGeminiApiKey(): String = _geminiApiKey.value

    private suspend fun migrateLegacyGeminiKeyIfNeeded() {
        val legacyKey = prefs.getString(PREF_GEMINI_API_KEY, "") ?: ""
        if (legacyKey.isBlank()) return

        val existingEncryptedKey = appContext.secureDataStore.data
            .catch { emit(emptyPreferences()) }
            .first()[ENCRYPTED_GEMINI_API_KEY]

        if (existingEncryptedKey.isNullOrBlank()) {
            setGeminiApiKey(legacyKey)
        } else {
            prefs.edit().remove(PREF_GEMINI_API_KEY).apply()
        }
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val encryptedBytes = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val encodedIv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val encodedValue = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
        return "$encodedIv:$encodedValue"
    }

    private fun decrypt(value: String): String {
        return runCatching {
            val parts = value.split(":")
            require(parts.size == 2)
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val encryptedBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val spec = javax.crypto.spec.GCMParameterSpec(128, iv)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), spec)
            String(cipher.doFinal(encryptedBytes), Charsets.UTF_8)
        }.getOrElse {
            _geminiApiKeyState.value = GeminiApiKeyState.Invalidated
            ""
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey)?.let { return it }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )
        val keySpec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setUserAuthenticationRequired(false)
            .build()

        keyGenerator.init(keySpec)
        return keyGenerator.generateKey()
    }

    private fun String.cleanCategory(): String {
        return trim().replace(Regex("\\s+"), " ")
    }

    private fun String.categoryKey(): String {
        return cleanCategory().lowercase()
    }

    private fun List<String>.normalizedCategoryList(): List<String> {
        return map { it.cleanCategory() }
            .filter { it.isNotBlank() }
            .distinctBy { it.categoryKey() }
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
    }
}
