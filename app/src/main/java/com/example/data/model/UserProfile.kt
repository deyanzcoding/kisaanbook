package com.example.data.model

import androidx.annotation.Keep
import com.example.localization.AppLanguage
import com.example.model.Farmer
import com.example.model.UserType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Allowed user-selectable roles in Kisaan Book.
 * Admin role is strictly excluded from client self-assignment.
 */
enum class KisaanRole(
    val firestoreValue: String,
    val labelEn: String,
    val labelUr: String,
    val labelPs: String,
    val mappedUserType: UserType
) {
    FARMER(
        firestoreValue = "Farmer",
        labelEn = "Farmer",
        labelUr = "کسان",
        labelPs = "بزګر",
        mappedUserType = UserType.FARMER
    ),
    STUDENT(
        firestoreValue = "Agriculture Student",
        labelEn = "Agriculture Student",
        labelUr = "زرعی طالب علم",
        labelPs = "د کرنې زده کوونکی",
        mappedUserType = UserType.FARMER
    ),
    EXPERT(
        firestoreValue = "Agricultural Expert",
        labelEn = "Agricultural Expert",
        labelUr = "زرعی ماہر",
        labelPs = "کرنیز ماهر",
        mappedUserType = UserType.EXPERT
    ),
    DEALER(
        firestoreValue = "Dealer",
        labelEn = "Dealer",
        labelUr = "دوکاندار / ڈیلر",
        labelPs = "دوکاندار / ډیلر",
        mappedUserType = UserType.DEALER
    );

    fun localizedLabel(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.URDU -> labelUr
        AppLanguage.PASHTO -> labelPs
    }

    companion object {
        val allowedFirestoreValues: Set<String> = entries.map { it.firestoreValue }.toSet()

        fun fromRaw(raw: String?): KisaanRole {
            val normalized = raw?.trim().orEmpty()
            return entries.firstOrNull {
                it.firestoreValue.equals(normalized, ignoreCase = true) ||
                    it.name.equals(normalized, ignoreCase = true)
            } ?: FARMER
        }

        fun isAllowedRoleValue(raw: String?): Boolean {
            val normalized = raw?.trim().orEmpty()
            return entries.any { it.firestoreValue == normalized }
        }

        fun isForbiddenAdminRole(raw: String?): Boolean {
            val normalized = raw?.trim()?.lowercase().orEmpty()
            return normalized == "admin" || normalized == "superadmin" || normalized == "administrator"
        }

        fun fromUserType(userType: UserType): KisaanRole = when (userType) {
            UserType.FARMER -> FARMER
            UserType.EXPERT -> EXPERT
            UserType.DEALER -> DEALER
        }
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = KisaanRole.FARMER.firestoreValue,
    val province: String = "",
    val district: String = "",
    val village: String = "",
    val mainCrops: List<String> = emptyList(),
    val experienceYears: Int = 0,
    val bio: String = "",
    val profileImageUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val resolvedRole: KisaanRole
        get() = KisaanRole.fromRaw(role)

    @get:Exclude
    val isProfileComplete: Boolean
        get() = uid.isNotBlank() &&
            name.isNotBlank() &&
            KisaanRole.isAllowedRoleValue(role) &&
            province.isNotBlank() &&
            district.isNotBlank() &&
            village.isNotBlank()

    fun toCreateMap(): Map<String, Any> {
        val safeName = name.trim().ifBlank { email.substringBefore("@").ifBlank { "Kisaan User" } }.take(100)
        val safeRole = if (KisaanRole.isAllowedRoleValue(role)) role else KisaanRole.FARMER.firestoreValue
        val safeCrops = mainCrops.map { it.trim().take(60) }.filter { it.isNotEmpty() }.take(15)
        return mapOf(
            "uid" to uid.trim().take(128),
            "name" to safeName,
            "email" to email.trim().take(150),
            "role" to safeRole,
            "province" to province.trim().take(80),
            "district" to district.trim().take(80),
            "village" to village.trim().take(100),
            "mainCrops" to safeCrops,
            "experienceYears" to experienceYears.coerceIn(0, 100),
            "bio" to bio.trim().take(500),
            "profileImageUrl" to FirestoreSanitizers.sanitizeHttpsUrl(profileImageUrl),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun toFarmer(): Farmer {
        val cleanName = name.trim().ifBlank { "Kisaan Member" }
        val locationLabel = listOf(village.trim(), district.trim(), province.trim())
            .filter { it.isNotEmpty() }
            .joinToString(", ")
            .ifBlank { "Pakistan" }
        val handle = email.substringBefore("@")
            .lowercase()
            .replace(Regex("[^a-z0-9_]+"), "_")
            .trim('_')
            .ifBlank { cleanName.lowercase().replace(" ", "_") }

        return Farmer(
            id = uid.ifBlank { "local_user" },
            name = cleanName,
            username = handle,
            district = locationLabel,
            mainCrops = mainCrops.ifEmpty { listOf("Wheat", "Maize") },
            experienceYears = experienceYears,
            bio = bio.ifBlank { "${resolvedRole.labelEn} on Kisaan Book." },
            isExpert = resolvedRole == KisaanRole.EXPERT,
            userType = resolvedRole.mappedUserType,
            isFollowing = false,
            followersCount = 0,
            followingCount = 0,
            postsCount = 0,
            avatarInitials = cleanName.split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercase() }
                .ifBlank { cleanName.take(2).uppercase() },
            avatarUri = profileImageUrl.takeIf { it.isNotBlank() }
        )
    }

    companion object {
        val pakistaniProvinces: List<String> = listOf(
            "Khyber Pakhtunkhwa",
            "Punjab",
            "Sindh",
            "Balochistan",
            "Islamabad Capital Territory",
            "Gilgit-Baltistan",
            "Azad Kashmir"
        )
    }
}

data class UserProfileUpdate(
    val name: String,
    val role: KisaanRole,
    val province: String,
    val district: String,
    val village: String,
    val mainCrops: List<String>,
    val experienceYears: Int,
    val bio: String,
    val profileImageUrl: String
)
