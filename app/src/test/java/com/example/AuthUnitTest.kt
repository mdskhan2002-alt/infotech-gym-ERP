package com.example

import com.example.data.AuthResult
import com.example.ui.screens.AuthUiState
import org.junit.Assert.*
import org.junit.Test

class AuthUnitTest {

    @Test
    fun testAuthResultTypes() {
        val success = AuthResult.Success(null)
        val error = AuthResult.Error("Google Sign-In failed")
        val loading = AuthResult.Loading
        val idle = AuthResult.Idle

        assertNotNull(success)
        assertEquals("Google Sign-In failed", error.message)
        assertNotNull(loading)
        assertNotNull(idle)
    }

    @Test
    fun testAuthUiStateDefaults() {
        val defaultState = AuthUiState()
        assertFalse(defaultState.isLoading)
        assertNull(defaultState.errorMessage)
        assertNull(defaultState.successMessage)
        assertNull(defaultState.currentUser)
    }
}
