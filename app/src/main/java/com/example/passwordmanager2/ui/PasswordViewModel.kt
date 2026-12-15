package com.example.passwordmanager2.ui

import android.app.Application
import android.security.keystore.KeyPermanentlyInvalidatedException
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.passwordmanager2.crypto.CryptoManager
import com.example.passwordmanager2.data.PasswordStorage
import com.example.passwordmanager2.data.StoredPasswordEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.nio.charset.StandardCharsets
import java.util.UUID

enum class Screen { LIST, ADD, DETAIL }

data class BiometricAuthRequest(
    val title: String,
    val subtitle: String,
    val cryptoObject: BiometricPrompt.CryptoObject,
    val isEncrypt: Boolean
)

data class PasswordUiState(
    val currentScreen: Screen = Screen.LIST,
    val entries: List<PasswordListItem> = emptyList(),
    val selectedEntry: PasswordListItem? = null,
    val decryptedPassword: String? = null,
    val authErrorMessage: String? = null,
    val addErrorMessage: String? = null,
    val biometricSetupError: String? = null,
    val isKeyInvalidated: Boolean = false,
    val pendingAuthRequest: BiometricAuthRequest? = null
)

class PasswordViewModel(application: Application) : AndroidViewModel(application) {

    private val cryptoManager = CryptoManager()
    private val storage = PasswordStorage(application.applicationContext)

    // Zwischenspeicher für den laufenden Speichervorgang
    private var pendingTitle: String = ""
    private var pendingUsername: String = ""
    private var pendingPassword: String = ""

    private val _uiState = MutableStateFlow(PasswordUiState())
    val uiState: StateFlow<PasswordUiState> = _uiState.asStateFlow()

    init {
        checkBiometricAvailability()
        loadEntries()
    }

    private fun checkBiometricAvailability() {
        val biometricManager = BiometricManager.from(getApplication())
        val canAuth = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        val errorMsg = when (canAuth) {
            BiometricManager.BIOMETRIC_SUCCESS -> null
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                "Dieses Gerät verfügt über keinen Fingerabdrucksensor."
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                "Der Fingerabdrucksensor ist derzeit nicht verfügbar."
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                "Kein Fingerabdruck eingerichtet. Bitte richte zuerst einen Fingerabdruck in den Geräteeinstellungen ein."
            else -> "Biometrische Authentifizierung wird nicht unterstützt."
        }
        _uiState.update { it.copy(biometricSetupError = errorMsg) }
    }

    private fun loadEntries() {
        val items = storage.getAllEntries().map {
            PasswordListItem(id = it.id, title = it.title, username = it.username)
        }
        _uiState.update { it.copy(entries = items) }
    }

    fun openAddScreen() {
        _uiState.update { it.copy(currentScreen = Screen.ADD, addErrorMessage = null) }
    }

    fun backToList() {
        pendingTitle = ""
        pendingUsername = ""
        pendingPassword = ""
        _uiState.update {
            it.copy(
                currentScreen = Screen.LIST,
                selectedEntry = null,
                decryptedPassword = null,
                authErrorMessage = null,
                addErrorMessage = null,
                pendingAuthRequest = null
            )
        }
    }

    // Screen 2 -> Speichern geklickt
    fun startSaveEntry(title: String, username: String, password: String) {
        viewModelScope.launch {
            try {
                val cipher = cryptoManager.getEncryptCipher()
                pendingTitle = title
                pendingUsername = username
                pendingPassword = password

                _uiState.update {
                    it.copy(
                        addErrorMessage = null,
                        pendingAuthRequest = BiometricAuthRequest(
                            title = "Eintrag speichern",
                            subtitle = "Finger auf den Sensor legen",
                            cryptoObject = BiometricPrompt.CryptoObject(cipher),
                            isEncrypt = true
                        )
                    )
                }
            } catch (_: KeyPermanentlyInvalidatedException) {
                handleKeyInvalidated()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(addErrorMessage = "Fehler beim Vorbereiten der Verschlüsselung.")
                }
            }
        }
    }

    // Screen 1 -> Eintrag angetippt (Screen 3)
    fun openEntry(item: PasswordListItem) {
        _uiState.update {
            it.copy(
                currentScreen = Screen.DETAIL,
                selectedEntry = item,
                decryptedPassword = null,
                authErrorMessage = null
            )
        }
        requestDecryptForEntry(item.id)
    }

    fun retryDecrypt() {
        val currentId = _uiState.value.selectedEntry?.id ?: return
        _uiState.update { it.copy(authErrorMessage = null) }
        requestDecryptForEntry(currentId)
    }

    private fun requestDecryptForEntry(entryId: String) {
        val stored = storage.getAllEntries().find { it.id == entryId } ?: return
        viewModelScope.launch {
            try {
                val cipher = cryptoManager.getDecryptCipher(stored.iv)
                _uiState.update {
                    it.copy(
                        pendingAuthRequest = BiometricAuthRequest(
                            title = "Passwort anzeigen",
                            subtitle = "Finger auf den Sensor legen",
                            cryptoObject = BiometricPrompt.CryptoObject(cipher),
                            isEncrypt = false
                        )
                    )
                }
            } catch (_: KeyPermanentlyInvalidatedException) {
                handleKeyInvalidated()
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(authErrorMessage = "Entschlüsselung konnte nicht gestartet werden.")
                }
            }
        }
    }


    fun onAuthSucceeded(result: BiometricPrompt.AuthenticationResult) {
        val request = _uiState.value.pendingAuthRequest ?: return
        val authedCipher = result.cryptoObject?.cipher ?: return
        _uiState.update { it.copy(pendingAuthRequest = null) }

        viewModelScope.launch {
            try {
                if (request.isEncrypt) {
                    val (ciphertext, iv) = cryptoManager.encrypt(
                        pendingPassword.toByteArray(StandardCharsets.UTF_8),
                        authedCipher
                    )
                    storage.addEntry(
                        StoredPasswordEntry(
                            id = UUID.randomUUID().toString(),
                            title = pendingTitle,
                            username = pendingUsername,
                            ciphertext = ciphertext,
                            iv = iv
                        )
                    )
                    pendingTitle = ""
                    pendingUsername = ""
                    pendingPassword = ""
                    loadEntries()
                    backToList()
                } else {
                    val entryId = _uiState.value.selectedEntry?.id ?: return@launch
                    val stored = storage.getAllEntries().find { it.id == entryId } ?: return@launch
                    val plainBytes = cryptoManager.decrypt(stored.ciphertext, authedCipher)
                    val plainPassword = String(plainBytes, StandardCharsets.UTF_8)
                    _uiState.update {
                        it.copy(
                            decryptedPassword = plainPassword,
                            authErrorMessage = null
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        authErrorMessage = "Kryptografischer Fehler beim Verarbeiten.",
                        addErrorMessage = "Fehler beim Verschlüsseln."
                    )
                }
            }
        }
    }

    // Screen 5: Abbruch oder Lockout durch Bio
    fun onAuthError(errorCode: Int, errString: CharSequence) {
        val wasEncrypt = _uiState.value.pendingAuthRequest?.isEncrypt == true
        val message = when (errorCode) {
            BiometricPrompt.ERROR_NEGATIVE_BUTTON,
            BiometricPrompt.ERROR_USER_CANCELED,
            BiometricPrompt.ERROR_CANCELED -> "Das Passwort bleibt verborgen."
            BiometricPrompt.ERROR_LOCKOUT,
            BiometricPrompt.ERROR_LOCKOUT_PERMANENT ->
                "Zu viele Fehlversuche. Fingerabdrucksensor vorübergehend gesperrt."
            else -> errString.toString()
        }

        _uiState.update {
            it.copy(
                pendingAuthRequest = null,
                authErrorMessage = if (!wasEncrypt) message else null,
                addErrorMessage = if (wasEncrypt) "Speichern abgebrochen ($message)" else null
            )
        }
    }

    fun hidePassword() {
        _uiState.update {
            it.copy(
                decryptedPassword = null,
                authErrorMessage = "Das Passwort bleibt verborgen."
            )
        }
    }

    fun deleteCurrentEntry() {
        val entryId = _uiState.value.selectedEntry?.id ?: return
        storage.deleteEntry(entryId)
        loadEntries()
        backToList()
    }

    private fun handleKeyInvalidated() {
        pendingTitle = ""
        pendingUsername = ""
        pendingPassword = ""
        _uiState.update {
            it.copy(
                currentScreen = Screen.LIST,
                selectedEntry = null,
                decryptedPassword = null,
                pendingAuthRequest = null,
                isKeyInvalidated = true
            )
        }
    }

    // Screen 6 -> "Neu beginnen": löscht alte Einträge, legt neuen keystore key an
    fun resetVaultAfterInvalidation() {
        viewModelScope.launch {
            storage.clearAll()
            cryptoManager.resetKey()
            loadEntries()
            _uiState.update {
                it.copy(
                    isKeyInvalidated = false,
                    authErrorMessage = null,
                    addErrorMessage = null
                )
            }
        }
    }
}