package com.example.data.repository

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.firebase.FirebaseProvider
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface GoogleSignInOutcome {
    data class Success(val user: FirebaseUser) : GoogleSignInOutcome
    data object Cancelled : GoogleSignInOutcome
    data class NetworkError(val message: String) : GoogleSignInOutcome
    data class Failure(val message: String) : GoogleSignInOutcome
}

sealed interface EmailAuthOutcome {
    data class Success(val user: FirebaseUser) : EmailAuthOutcome
    data class NetworkError(val message: String) : EmailAuthOutcome
    data class Failure(val message: String) : EmailAuthOutcome
}

class AuthRepository(
    private val firebaseAuth: FirebaseAuth = FirebaseProvider.auth
) {
    val currentUser: FirebaseUser?
        get() = firebaseAuth.currentUser

    fun observeAuthState(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser)
        }
        firebaseAuth.addAuthStateListener(listener)
        trySend(firebaseAuth.currentUser)
        awaitClose {
            firebaseAuth.removeAuthStateListener(listener)
        }
    }

    suspend fun signInWithGoogle(activityContext: Context): GoogleSignInOutcome {
        val webClientId = activityContext.getString(R.string.default_web_client_id).trim()
        if (webClientId.isEmpty()) {
            return GoogleSignInOutcome.Failure(
                "Google Sign-In is not configured. Missing default_web_client_id in google-services.json."
            )
        }

        val credentialManager = CredentialManager.create(activityContext)
        val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val result = credentialManager.getCredential(
                context = activityContext,
                request = request
            )
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = firebaseAuth.signInWithCredential(firebaseCredential).await()
                val signedInUser = authResult.user
                if (signedInUser != null) {
                    GoogleSignInOutcome.Success(signedInUser)
                } else {
                    GoogleSignInOutcome.Failure("Google sign-in completed without a Firebase user.")
                }
            } else {
                GoogleSignInOutcome.Failure("Unsupported credential type returned by Credential Manager.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInOutcome.Cancelled
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google credential available: ${e.message}")
            GoogleSignInOutcome.Failure(
                "No Google account found on this device. Please add a Google account or verify SHA-1/SHA-256 setup."
            )
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Credential Manager error: ${e.type} - ${e.message}")
            val msg = e.message.orEmpty()
            if (msg.contains("network", ignoreCase = true) || msg.contains("timeout", ignoreCase = true)) {
                GoogleSignInOutcome.NetworkError("Network error while contacting Google Sign-In. Please check your internet connection.")
            } else {
                GoogleSignInOutcome.Failure(e.localizedMessage ?: "Google Sign-In failed. Please try again.")
            }
        } catch (e: GoogleIdTokenParsingException) {
            Log.e(TAG, "Failed to parse Google ID token", e)
            GoogleSignInOutcome.Failure("Invalid Google account response. Please try again.")
        } catch (e: FirebaseNetworkException) {
            Log.w(TAG, "Firebase network failure during sign-in", e)
            GoogleSignInOutcome.NetworkError("Network error while signing in to Kisaan Book. Please check your connection.")
        } catch (e: FirebaseAuthException) {
            Log.e(TAG, "Firebase auth failure: ${e.errorCode}", e)
            GoogleSignInOutcome.Failure(e.localizedMessage ?: "Authentication failed (${e.errorCode}).")
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected Google sign-in error", e)
            GoogleSignInOutcome.Failure(e.localizedMessage ?: "Unexpected sign-in error. Please try again.")
        }
    }

    suspend fun signInWithEmail(email: String, password: String): EmailAuthOutcome {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            return EmailAuthOutcome.Failure("Please enter a valid email address.")
        }
        if (password.isEmpty()) {
            return EmailAuthOutcome.Failure("Please enter your password.")
        }
        return try {
            val authResult = firebaseAuth.signInWithEmailAndPassword(cleanEmail, password).await()
            val signedInUser = authResult.user
            if (signedInUser != null) {
                EmailAuthOutcome.Success(signedInUser)
            } else {
                EmailAuthOutcome.Failure("Email sign-in completed without a Firebase user.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseNetworkException) {
            Log.w(TAG, "Network error during email sign-in", e)
            EmailAuthOutcome.NetworkError("Network error while signing in. Please check your internet connection.")
        } catch (_: FirebaseAuthInvalidUserException) {
            EmailAuthOutcome.Failure("No account found with this email address.")
        } catch (_: FirebaseAuthInvalidCredentialsException) {
            EmailAuthOutcome.Failure("Incorrect email or password. Please try again.")
        } catch (e: FirebaseAuthException) {
            Log.e(TAG, "Email sign-in failed: ${e.errorCode}", e)
            EmailAuthOutcome.Failure(e.localizedMessage ?: "Sign-in failed (${e.errorCode}).")
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected email sign-in error", e)
            EmailAuthOutcome.Failure(e.localizedMessage ?: "Sign-in failed. Please try again.")
        }
    }

    suspend fun registerWithEmail(
        displayName: String,
        email: String,
        password: String
    ): EmailAuthOutcome {
        val cleanName = displayName.trim().take(100)
        val cleanEmail = email.trim()
        if (cleanName.isEmpty()) {
            return EmailAuthOutcome.Failure("Please enter your full name.")
        }
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            return EmailAuthOutcome.Failure("Please enter a valid email address.")
        }
        if (password.length < 6) {
            return EmailAuthOutcome.Failure("Password must be at least 6 characters.")
        }
        return try {
            val authResult = firebaseAuth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val createdUser = authResult.user
            if (createdUser != null) {
                runCatching {
                    val profileRequest = UserProfileChangeRequest.Builder()
                        .setDisplayName(cleanName)
                        .build()
                    createdUser.updateProfile(profileRequest).await()
                }
                EmailAuthOutcome.Success(createdUser)
            } else {
                EmailAuthOutcome.Failure("Account creation completed without a Firebase user.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseNetworkException) {
            Log.w(TAG, "Network error during email registration", e)
            EmailAuthOutcome.NetworkError("Network error while creating your account. Please check your connection.")
        } catch (_: FirebaseAuthWeakPasswordException) {
            EmailAuthOutcome.Failure("Password is too weak. Use at least 6 characters.")
        } catch (_: FirebaseAuthInvalidCredentialsException) {
            EmailAuthOutcome.Failure("Invalid email address format.")
        } catch (_: FirebaseAuthUserCollisionException) {
            EmailAuthOutcome.Failure("An account with this email already exists. Try signing in instead.")
        } catch (e: FirebaseAuthException) {
            Log.e(TAG, "Email registration failed: ${e.errorCode}", e)
            EmailAuthOutcome.Failure(e.localizedMessage ?: "Registration failed (${e.errorCode}).")
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected email registration error", e)
            EmailAuthOutcome.Failure(e.localizedMessage ?: "Registration failed. Please try again.")
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Please enter your email address first."))
        }
        return try {
            firebaseAuth.sendPasswordResetEmail(cleanEmail).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Password reset failed", e)
            Result.failure(e)
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            firebaseAuth.signOut()
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }.onFailure { err ->
                Log.w(TAG, "CredentialManager clearCredentialState skipped: ${err.message}")
            }
        }
    }

    private companion object {
        const val TAG = "AuthRepository"
    }
}
