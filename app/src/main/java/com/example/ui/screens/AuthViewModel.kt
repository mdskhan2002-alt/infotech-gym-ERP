package com.example.ui.screens

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthResult
import com.example.data.AuthenticationRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val currentUser: FirebaseUser? = null
)

class AuthViewModel(
    val authRepository: AuthenticationRepository = AuthenticationRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(currentUser = authRepository.currentUser)
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.authState.collect { result ->
                when (result) {
                    is AuthResult.Loading -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = true,
                            errorMessage = null,
                            successMessage = null
                        )
                    }
                    is AuthResult.Success -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = null,
                            successMessage = "Signed in successfully!",
                            currentUser = result.user
                        )
                    }
                    is AuthResult.Error -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = result.message,
                            successMessage = null
                        )
                    }
                    is AuthResult.Idle -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = null,
                            successMessage = null,
                            currentUser = authRepository.currentUser
                        )
                    }
                }
            }
        }
    }

    fun attemptAutoSignIn(context: Context, credentialManager: CredentialManager) {
        authRepository.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = viewModelScope,
            onAuthSuccess = { user ->
                _uiState.value = _uiState.value.copy(
                    currentUser = user,
                    isLoading = false,
                    errorMessage = null
                )
            },
            onUnauthenticated = {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        )
    }

    fun signInWithGoogle(
        activity: Activity,
        credentialManager: CredentialManager,
        onSuccess: (FirebaseUser) -> Unit = {}
    ) {
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        authRepository.signInWithGoogle(
            activity = activity,
            credentialManager = credentialManager,
            scope = viewModelScope,
            onAuthSuccess = { user ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    currentUser = user,
                    errorMessage = null
                )
                onSuccess(user)
            },
            onAuthError = { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err
                )
            },
            onAuthCancelled = {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        )
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, successMessage = null)
    }

    fun signOut(context: Context, credentialManager: CredentialManager, onComplete: () -> Unit = {}) {
        authRepository.signOut(
            context = context,
            credentialManager = credentialManager,
            scope = viewModelScope,
            onSignOutComplete = {
                _uiState.value = AuthUiState(currentUser = null)
                onComplete()
            }
        )
    }
}
