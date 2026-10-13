package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

sealed class AuthResult {
    data class Success(val user: FirebaseUser?) : AuthResult()
    data class Error(val message: String) : AuthResult()
    object Loading : AuthResult()
    object Idle : AuthResult()
}

class AuthenticationRepository(
    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val _authState = MutableStateFlow<AuthResult>(AuthResult.Idle)
    val authState: StateFlow<AuthResult> = _authState.asStateFlow()

    val currentUser: FirebaseUser?
        get() = firebaseAuth.currentUser

    val isUserLoggedIn: Boolean
        get() = firebaseAuth.currentUser != null

    suspend fun signInWithEmail(email: String, pass: String): AuthResult {
        return try {
            _authState.value = AuthResult.Loading
            val result = firebaseAuth.signInWithEmailAndPassword(email, pass).await()
            val state = AuthResult.Success(result.user)
            _authState.value = state
            state
        } catch (e: Exception) {
            val err = AuthResult.Error(e.localizedMessage ?: "Authentication failed")
            _authState.value = err
            err
        }
    }

    suspend fun signUpWithEmail(email: String, pass: String): AuthResult {
        return try {
            _authState.value = AuthResult.Loading
            val result = firebaseAuth.createUserWithEmailAndPassword(email, pass).await()
            val state = AuthResult.Success(result.user)
            _authState.value = state
            state
        } catch (e: Exception) {
            val err = AuthResult.Error(e.localizedMessage ?: "Registration failed")
            _authState.value = err
            err
        }
    }

    fun signOut() {
        firebaseAuth.signOut()
        _authState.value = AuthResult.Idle
    }
}
