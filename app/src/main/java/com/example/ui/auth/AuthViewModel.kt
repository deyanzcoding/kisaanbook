package com.example.ui.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.UserProfile
import com.example.data.repository.AuthRepository
import com.example.data.repository.EmailAuthOutcome
import com.example.data.repository.GoogleSignInOutcome
import com.example.data.repository.UserRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

sealed interface AuthState {
    data object Loading : AuthState
    data object Unauthenticated : AuthState
    data class ProfileIncomplete(val profile: UserProfile) : AuthState
    data class Authenticated(val profile: UserProfile) : AuthState
    data class ProfileError(val uid: String, val message: String) : AuthState
}

class AuthViewModel @JvmOverloads constructor(
    private val authRepository: AuthRepository = AuthRepository(),
    private val userRepository: UserRepository = UserRepository()
) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _isGuestBrowsing = MutableStateFlow(false)
    val isGuestBrowsing: StateFlow<Boolean> = _isGuestBrowsing.asStateFlow()

    private val _isSigningIn = MutableStateFlow(false)
    val isSigningIn: StateFlow<Boolean> = _isSigningIn.asStateFlow()

    private val _authErrorMessage = MutableStateFlow<String?>(null)
    val authErrorMessage: StateFlow<String?> = _authErrorMessage.asStateFlow()

    private val _authSuccessMessage = MutableStateFlow<String?>(null)
    val authSuccessMessage: StateFlow<String?> = _authSuccessMessage.asStateFlow()

    private var profileObserverJob: Job? = null
    private var currentFirebaseUser: FirebaseUser? = null
    private var pendingDisplayName: String? = null

    init {
        viewModelScope.launch {
            authRepository.observeAuthState().collectLatest { user ->
                currentFirebaseUser = user
                profileObserverJob?.cancel()
                if (user == null) {
                    pendingDisplayName = null
                    _authState.value = AuthState.Unauthenticated
                } else {
                    _isGuestBrowsing.value = false
                    syncUserProfile(user, pendingDisplayName)
                }
            }
        }
    }

    private fun syncUserProfile(user: FirebaseUser, preferredName: String? = null) {
        _authState.value = AuthState.Loading
        profileObserverJob = viewModelScope.launch {
            val result = userRepository.ensureOrLoadUserProfile(user, preferredName)
            pendingDisplayName = null
            result.fold(
                onSuccess = { initialProfile ->
                    emitProfileState(initialProfile)
                    // Keep listening for real-time updates on this user's own document
                    runCatching {
                        userRepository.observeUserProfile(initialProfile.uid).collectLatest { updated ->
                            if (updated != null) {
                                emitProfileState(updated)
                            }
                        }
                    }
                },
                onFailure = { error ->
                    _authState.value = AuthState.ProfileError(
                        uid = user.uid,
                        message = error.localizedMessage
                            ?: "Unable to load your profile from Firestore. Please check your internet connection."
                    )
                }
            )
        }
    }

    private fun emitProfileState(profile: UserProfile) {
        _authState.value = if (profile.isProfileComplete) {
            AuthState.Authenticated(profile)
        } else {
            AuthState.ProfileIncomplete(profile)
        }
    }

    fun signInWithGoogle(activityContext: Context) {
        if (_isSigningIn.value) return
        _isSigningIn.value = true
        _authErrorMessage.value = null
        _authSuccessMessage.value = null

        viewModelScope.launch {
            when (val outcome = authRepository.signInWithGoogle(activityContext)) {
                is GoogleSignInOutcome.Success -> {
                    _isGuestBrowsing.value = false
                    _authErrorMessage.value = null
                    if (currentFirebaseUser?.uid != outcome.user.uid) {
                        currentFirebaseUser = outcome.user
                        profileObserverJob?.cancel()
                        syncUserProfile(outcome.user)
                    }
                }
                GoogleSignInOutcome.Cancelled -> {
                    _authErrorMessage.value = null
                }
                is GoogleSignInOutcome.NetworkError -> {
                    _authErrorMessage.value = outcome.message
                }
                is GoogleSignInOutcome.Failure -> {
                    _authErrorMessage.value = outcome.message
                }
            }
            _isSigningIn.value = false
        }
    }

    fun signInWithEmail(email: String, password: String) {
        if (_isSigningIn.value) return
        _isSigningIn.value = true
        _authErrorMessage.value = null
        _authSuccessMessage.value = null

        viewModelScope.launch {
            when (val outcome = authRepository.signInWithEmail(email, password)) {
                is EmailAuthOutcome.Success -> {
                    _isGuestBrowsing.value = false
                    _authErrorMessage.value = null
                    if (currentFirebaseUser?.uid != outcome.user.uid) {
                        currentFirebaseUser = outcome.user
                        profileObserverJob?.cancel()
                        syncUserProfile(outcome.user)
                    }
                }
                is EmailAuthOutcome.NetworkError -> {
                    _authErrorMessage.value = outcome.message
                }
                is EmailAuthOutcome.Failure -> {
                    _authErrorMessage.value = outcome.message
                }
            }
            _isSigningIn.value = false
        }
    }

    fun registerWithEmail(name: String, email: String, password: String) {
        if (_isSigningIn.value) return
        _isSigningIn.value = true
        _authErrorMessage.value = null
        _authSuccessMessage.value = null
        pendingDisplayName = name.trim().takeIf { it.isNotBlank() }

        viewModelScope.launch {
            when (val outcome = authRepository.registerWithEmail(name, email, password)) {
                is EmailAuthOutcome.Success -> {
                    _isGuestBrowsing.value = false
                    _authErrorMessage.value = null
                    if (currentFirebaseUser?.uid != outcome.user.uid) {
                        currentFirebaseUser = outcome.user
                        profileObserverJob?.cancel()
                        syncUserProfile(outcome.user, pendingDisplayName)
                    }
                }
                is EmailAuthOutcome.NetworkError -> {
                    pendingDisplayName = null
                    _authErrorMessage.value = outcome.message
                }
                is EmailAuthOutcome.Failure -> {
                    pendingDisplayName = null
                    _authErrorMessage.value = outcome.message
                }
            }
            _isSigningIn.value = false
        }
    }

    fun sendPasswordReset(email: String) {
        if (_isSigningIn.value) return
        _isSigningIn.value = true
        _authErrorMessage.value = null
        _authSuccessMessage.value = null

        viewModelScope.launch {
            authRepository.sendPasswordResetEmail(email).fold(
                onSuccess = {
                    _authSuccessMessage.value = "Password reset link sent to ${email.trim()}."
                },
                onFailure = { error ->
                    _authErrorMessage.value = error.localizedMessage
                        ?: "Unable to send password reset email. Please check the address."
                }
            )
            _isSigningIn.value = false
        }
    }

    fun retryProfileSync() {
        val user = currentFirebaseUser ?: authRepository.currentUser
        if (user == null) {
            _authState.value = AuthState.Unauthenticated
        } else {
            profileObserverJob?.cancel()
            syncUserProfile(user, pendingDisplayName)
        }
    }

    fun onProfileUpdated(profile: UserProfile) {
        emitProfileState(profile)
    }

    fun continueAsGuest() {
        _authErrorMessage.value = null
        _authSuccessMessage.value = null
        _isGuestBrowsing.value = true
    }

    fun exitGuestToSignIn() {
        _authErrorMessage.value = null
        _authSuccessMessage.value = null
        _isGuestBrowsing.value = false
    }

    fun clearAuthError() {
        _authErrorMessage.value = null
        _authSuccessMessage.value = null
    }

    fun signOut(context: Context) {
        profileObserverJob?.cancel()
        pendingDisplayName = null
        _isGuestBrowsing.value = false
        _authErrorMessage.value = null
        _authSuccessMessage.value = null
        viewModelScope.launch {
            authRepository.signOut(context)
            _authState.value = AuthState.Unauthenticated
        }
    }
}
