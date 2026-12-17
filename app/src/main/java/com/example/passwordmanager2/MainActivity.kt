package com.example.passwordmanager2

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.passwordmanager2.ui.PasswordViewModel
import com.example.passwordmanager2.ui.Screen
import com.example.passwordmanager2.ui.screens.AddEntryScreen
import com.example.passwordmanager2.ui.screens.EntryDetailScreen
import com.example.passwordmanager2.ui.screens.PasswordListScreen
import com.example.passwordmanager2.ui.theme.PasswordManager2Theme

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PasswordManager2Theme {
                val viewModel: PasswordViewModel = viewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                // Sobald das ViewModel ein CryptoObject bereitstellt, BiometricPrompt starten (P5, P6)
                LaunchedEffect(state.pendingAuthRequest) {
                    val request = state.pendingAuthRequest ?: return@LaunchedEffect
                    val executor = ContextCompat.getMainExecutor(this@MainActivity)

                    val prompt = BiometricPrompt(
                        this@MainActivity,
                        executor,
                        object : BiometricPrompt.AuthenticationCallback() {
                            override fun onAuthenticationSucceeded(
                                result: BiometricPrompt.AuthenticationResult
                            ) {
                                viewModel.onAuthSucceeded(result)
                            }

                            override fun onAuthenticationError(
                                errorCode: Int,
                                errString: CharSequence
                            ) {
                                viewModel.onAuthError(errorCode, errString)
                            }
                        }
                    )

                    val promptInfo = BiometricPrompt.PromptInfo.Builder()
                        .setTitle(request.title)
                        .setSubtitle(request.subtitle)
                        .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                        .setNegativeButtonText("Abbrechen")
                        .build()

                    prompt.authenticate(promptInfo, request.cryptoObject)
                }

                when (state.currentScreen) {
                    Screen.LIST -> PasswordListScreen(
                        entries = state.entries,
                        isKeyInvalidated = state.isKeyInvalidated,
                        biometricErrorMessage = state.biometricSetupError,
                        onAddClick = viewModel::openAddScreen,
                        onEntryClick = viewModel::openEntry,
                        onResetClick = viewModel::resetVaultAfterInvalidation
                    )

                    Screen.ADD -> AddEntryScreen(
                        errorMessage = state.addErrorMessage,
                        onBackClick = viewModel::backToList,
                        onSaveClick = viewModel::startSaveEntry
                    )

                    Screen.DETAIL -> state.selectedEntry?.let { entry ->
                        EntryDetailScreen(
                            entry = entry,
                            decryptedPassword = state.decryptedPassword,
                            authErrorMessage = state.authErrorMessage,
                            onBackClick = viewModel::backToList,
                            onHideClick = viewModel::hidePassword,
                            onRetryAuthClick = viewModel::retryDecrypt,
                            onDeleteClick = viewModel::deleteCurrentEntry
                        )
                    }
                }
            }
        }
    }
}