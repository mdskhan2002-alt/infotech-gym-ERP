package com.example.data

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val TAG = "AuthRepository"

sealed class AuthResult {
    data class Success(val user: FirebaseUser?) : AuthResult()
    data class Error(val message: String) : AuthResult()
    object Loading : AuthResult()
    object Idle : AuthResult()
}

class AuthenticationRepository(
    private val firebaseAuth: FirebaseAuth? = try { FirebaseAuth.getInstance() } catch (e: Exception) { null }
) {
    private val _authState = MutableStateFlow<AuthResult>(AuthResult.Idle)
    val authState: StateFlow<AuthResult> = _authState.asStateFlow()

    val currentUser: FirebaseUser?
        get() = firebaseAuth?.currentUser

    val isUserLoggedIn: Boolean
        get() = firebaseAuth?.currentUser != null

    init {
        firebaseAuth?.addAuthStateListener { auth ->
            val user = auth.currentUser
            if (user != null) {
                _authState.value = AuthResult.Success(user)
            } else {
                _authState.value = AuthResult.Idle
            }
        }
    }

    private fun resolveWebClientId(context: Context): String {
        return try {
            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (resId != 0) {
                context.getString(resId)
            } else {
                "973636481621-aphom74j0slknqd5smgg4bhupakseh5m.apps.googleusercontent.com"
            }
        } catch (e: Exception) {
            "973636481621-aphom74j0slknqd5smgg4bhupakseh5m.apps.googleusercontent.com"
        }
    }

    /**
     * Silent Auto-Sign-In on App Startup via GetGoogleIdOption (background / startup).
     * Single option per request to prevent sheet unresponsiveness on API 36.
     */
    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: (FirebaseUser) -> Unit = {},
        onUnauthenticated: () -> Unit = {}
    ) {
        val current = firebaseAuth?.currentUser
        if (current != null) {
            _authState.value = AuthResult.Success(current)
            onAuthSuccess(current)
            return
        }

        val auth = firebaseAuth
        if (auth == null) {
            Log.w(TAG, "Firebase Auth is null, auto sign-in skipped")
            onUnauthenticated()
            return
        }

        val clientId = resolveWebClientId(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val result = credentialManager.getCredential(context, request)
                val credential = result.credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                    val authResult = auth.signInWithCredential(authCredential).await()
                    val user = authResult.user
                    if (user != null) {
                        _authState.value = AuthResult.Success(user)
                        onAuthSuccess(user)
                    } else {
                        onUnauthenticated()
                    }
                } else {
                    onUnauthenticated()
                }
            } catch (e: Exception) {
                // Silent check failure (NoCredentialException on new devices) is expected
                Log.d(TAG, "Silent auto sign-in not applicable: ${e.message}")
                onUnauthenticated()
            }
        }
    }

    /**
     * Interactive Google Sign-In via GetSignInWithGoogleOption.
     * Single option per request and explicit GetCredentialCancellationException handling.
     */
    fun signInWithGoogle(
        activity: Activity,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: (FirebaseUser) -> Unit = {},
        onAuthError: (String) -> Unit = {},
        onAuthCancelled: () -> Unit = {}
    ) {
        _authState.value = AuthResult.Loading
        val clientId = resolveWebClientId(activity)

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val result = credentialManager.getCredential(activity, request)
                val credential = result.credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val auth = firebaseAuth
                    if (auth == null) {
                        val errMsg = "Firebase Auth is not initialized"
                        _authState.value = AuthResult.Error(errMsg)
                        onAuthError(errMsg)
                        return@launch
                    }
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                    val authResult = auth.signInWithCredential(authCredential).await()
                    val user = authResult.user
                    _authState.value = AuthResult.Success(user)
                    if (user != null) {
                        onAuthSuccess(user)
                    }
                } else {
                    val errMsg = "Unexpected credential format received"
                    _authState.value = AuthResult.Error(errMsg)
                    onAuthError(errMsg)
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                _authState.value = AuthResult.Idle
                onAuthCancelled()
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                val errMsg = e.localizedMessage ?: "Google Sign-In failed. Please try again."
                _authState.value = AuthResult.Error(errMsg)
                onAuthError(errMsg)
            }
        }
    }

    /**
     * Authenticate via custom or test credentials (used for emulator/unit tests).
     */
    suspend fun signInWithCredential(credential: com.google.firebase.auth.AuthCredential): AuthResult {
        val auth = firebaseAuth ?: return AuthResult.Error("Firebase Auth is not initialized")
        return try {
            _authState.value = AuthResult.Loading
            val result = auth.signInWithCredential(credential).await()
            val state = AuthResult.Success(result.user)
            _authState.value = state
            state
        } catch (e: Exception) {
            val err = AuthResult.Error(e.localizedMessage ?: "Authentication failed")
            _authState.value = err
            err
        }
    }

    /**
     * Sign out of Firebase and clear Credential Manager state.
     */
    fun signOut(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        firebaseAuth?.signOut()
        _authState.value = AuthResult.Idle
        scope.launch {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.e(TAG, "Failed to clear credential state", e)
            } finally {
                onSignOutComplete()
            }
        }
    }
}
