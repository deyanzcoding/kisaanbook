package com.example.ui.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.FirestoreSanitizers
import com.example.data.model.UserProfile
import com.example.data.model.UserProfileUpdate
import com.example.data.repository.StorageRepository
import com.example.data.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ProfileSaveState {
    data object Idle : ProfileSaveState
    data object Saving : ProfileSaveState
    data class Success(val profile: UserProfile) : ProfileSaveState
    data class Error(val message: String) : ProfileSaveState
}

class UserViewModel @JvmOverloads constructor(
    private val userRepository: UserRepository = UserRepository(),
    private val storageRepository: StorageRepository = StorageRepository()
) : ViewModel() {

    private val _saveState = MutableStateFlow<ProfileSaveState>(ProfileSaveState.Idle)
    val saveState: StateFlow<ProfileSaveState> = _saveState.asStateFlow()

    fun saveProfile(
        uid: String,
        update: UserProfileUpdate,
        context: Context? = null,
        fallbackAvatarUrl: String = "",
        onSaved: (UserProfile) -> Unit = {}
    ) {
        if (_saveState.value is ProfileSaveState.Saving) return
        _saveState.value = ProfileSaveState.Saving

        viewModelScope.launch {
            val rawImage = update.profileImageUrl.trim()
            val resolvedImage = when {
                rawImage.startsWith("https://") -> rawImage
                (rawImage.startsWith("content://") || rawImage.startsWith("file://")) && context != null -> {
                    storageRepository.uploadAvatar(context.applicationContext, rawImage)
                        .getOrNull()
                        ?.takeIf { it.startsWith("https://") }
                        ?: FirestoreSanitizers.sanitizeHttpsUrl(fallbackAvatarUrl)
                }
                else -> FirestoreSanitizers.sanitizeHttpsUrl(rawImage.ifBlank { fallbackAvatarUrl })
            }

            val sanitizedUpdate = update.copy(profileImageUrl = resolvedImage)
            val result = userRepository.updateUserProfile(uid, sanitizedUpdate)
            result.fold(
                onSuccess = { savedProfile ->
                    _saveState.value = ProfileSaveState.Success(savedProfile)
                    onSaved(savedProfile)
                },
                onFailure = { error ->
                    _saveState.value = ProfileSaveState.Error(
                        error.localizedMessage ?: "Failed to save profile changes. Please try again."
                    )
                }
            )
        }
    }

    fun resetSaveState() {
        _saveState.value = ProfileSaveState.Idle
    }
}
