package com.example.data.model

import androidx.annotation.Keep
import com.example.model.Answer
import com.example.model.Comment
import com.example.model.CommunityPost
import com.example.model.Farmer
import com.example.model.MachineryDetails
import com.example.model.MarketplaceListing
import com.example.model.NotificationItem
import com.example.model.NotificationType
import com.example.model.Question
import com.example.model.ReplyComment
import com.example.model.UserType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

internal object FirestoreSanitizers {
    private val ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")

    fun isValidId(id: String?): Boolean =
        !id.isNullOrBlank() && id.length <= 128 && ID_REGEX.matches(id)

    fun sanitizeId(raw: String?, prefix: String): String {
        val candidate = raw?.trim()?.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")?.take(120).orEmpty()
        return if (candidate.isNotBlank() && ID_REGEX.matches(candidate)) {
            candidate
        } else {
            "${prefix}_${System.currentTimeMillis()}"
        }
    }

    fun sanitizeHttpsUrl(url: String?): String {
        val clean = url?.trim().orEmpty()
        return if (clean.startsWith("https://", ignoreCase = false) && clean.length <= 1000) {
            clean
        } else {
            ""
        }
    }

    fun formatTimestamp(timestamp: Timestamp?): String {
        if (timestamp == null) return "Just now"
        val diffMillis = (System.currentTimeMillis() - timestamp.toDate().time).coerceAtLeast(0L)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diffMillis)
        val hours = TimeUnit.MILLISECONDS.toHours(diffMillis)
        val days = TimeUnit.MILLISECONDS.toDays(diffMillis)
        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days < 7 -> "${days}d ago"
            else -> SimpleDateFormat("MMM d", Locale.US).format(timestamp.toDate())
        }
    }

    fun initialsFor(name: String): String = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { name.trim().take(2).uppercase().ifBlank { "KB" } }
}

@Keep
@IgnoreExtraProperties
data class PostDoc(
    val postId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = KisaanRole.FARMER.firestoreValue,
    val authorDistrict: String = "",
    val authorAvatarUrl: String = "",
    val text: String = "",
    val category: String = "General",
    val mediaType: String = "TEXT",
    val district: String = "",
    val imageUrl: String = "",
    val voiceUrl: String = "",
    val voiceDurationSeconds: Int = 0,
    val likeCount: Long = 0L,
    val commentCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val safeImageUrl = FirestoreSanitizers.sanitizeHttpsUrl(imageUrl)
        val safeVoiceUrl = FirestoreSanitizers.sanitizeHttpsUrl(voiceUrl)
        val safeDuration = voiceDurationSeconds.coerceIn(0, 600)
        val rawText = text.trim().take(2000)
        val safeText = if (rawText.isEmpty() && safeImageUrl.isEmpty() && safeVoiceUrl.isEmpty()) {
            if (safeDuration > 0) "Voice Note (${safeDuration}s)" else "Farm Update"
        } else {
            rawText
        }
        val computedMediaType = when {
            safeImageUrl.isNotEmpty() && (safeVoiceUrl.isNotEmpty() || safeDuration > 0) -> "MIXED"
            safeImageUrl.isNotEmpty() && safeText.isNotEmpty() -> "MIXED"
            safeImageUrl.isNotEmpty() -> "PICTURE"
            safeVoiceUrl.isNotEmpty() || safeDuration > 0 -> "VOICE"
            else -> "TEXT"
        }
        val safeRole = if (KisaanRole.isAllowedRoleValue(authorRole)) authorRole else KisaanRole.FARMER.firestoreValue
        return mapOf(
            "postId" to postId,
            "authorUid" to authorUid,
            "authorName" to authorName.trim().ifBlank { "Kisaan User" }.take(100),
            "authorRole" to safeRole,
            "authorDistrict" to authorDistrict.trim().take(80),
            "authorAvatarUrl" to FirestoreSanitizers.sanitizeHttpsUrl(authorAvatarUrl),
            "text" to safeText,
            "category" to category.trim().ifBlank { "General" }.take(60),
            "mediaType" to computedMediaType,
            "district" to district.trim().take(80),
            "imageUrl" to safeImageUrl,
            "voiceUrl" to safeVoiceUrl,
            "voiceDurationSeconds" to safeDuration,
            "likeCount" to 0L,
            "commentCount" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun toCommunityPost(
        isLiked: Boolean = false,
        isSaved: Boolean = false,
        comments: List<Comment> = emptyList()
    ): CommunityPost {
        val role = KisaanRole.fromRaw(authorRole)
        val cleanName = authorName.ifBlank { "Kisaan Member" }
        val handle = cleanName.lowercase().replace(Regex("[^a-z0-9_]+"), "_").trim('_').ifBlank { "farmer" }
        return CommunityPost(
            id = postId,
            author = Farmer(
                id = authorUid,
                name = cleanName,
                username = handle,
                district = authorDistrict.ifBlank { district.ifBlank { "Pakistan" } },
                mainCrops = emptyList(),
                experienceYears = 5,
                bio = role.labelEn,
                isExpert = role == KisaanRole.EXPERT,
                userType = role.mappedUserType,
                avatarInitials = FirestoreSanitizers.initialsFor(cleanName),
                avatarUri = authorAvatarUrl.takeIf { it.isNotBlank() }
            ),
            text = text,
            voiceUri = voiceUrl.takeIf { it.isNotBlank() },
            voiceDurationSeconds = voiceDurationSeconds,
            imageRes = null,
            imageUri = imageUrl.takeIf { it.isNotBlank() },
            category = category.ifBlank { "General" },
            district = district.ifBlank { authorDistrict.ifBlank { "Mardan" } },
            timestamp = FirestoreSanitizers.formatTimestamp(createdAt),
            likeCount = likeCount.toInt().coerceAtLeast(0),
            isLiked = isLiked,
            isSaved = isSaved,
            comments = comments
        )
    }

    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): PostDoc? {
            if (!doc.exists()) return null
            val id = doc.getString("postId")?.takeIf { it.isNotBlank() } ?: doc.id
            return PostDoc(
                postId = id,
                authorUid = doc.getString("authorUid").orEmpty(),
                authorName = doc.getString("authorName").orEmpty(),
                authorRole = doc.getString("authorRole") ?: KisaanRole.FARMER.firestoreValue,
                authorDistrict = doc.getString("authorDistrict").orEmpty(),
                authorAvatarUrl = doc.getString("authorAvatarUrl").orEmpty(),
                text = doc.getString("text").orEmpty(),
                category = doc.getString("category") ?: "General",
                mediaType = doc.getString("mediaType") ?: "TEXT",
                district = doc.getString("district").orEmpty(),
                imageUrl = doc.getString("imageUrl").orEmpty(),
                voiceUrl = doc.getString("voiceUrl").orEmpty(),
                voiceDurationSeconds = (doc.getLong("voiceDurationSeconds") ?: 0L).toInt(),
                likeCount = doc.getLong("likeCount") ?: 0L,
                commentCount = doc.getLong("commentCount") ?: 0L,
                createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class CommentDoc(
    val commentId: String = "",
    val postId: String = "",
    val parentCommentId: String? = null,
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = KisaanRole.FARMER.firestoreValue,
    val authorDistrict: String = "",
    val text: String = "",
    val likeCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val safeRole = if (KisaanRole.isAllowedRoleValue(authorRole)) authorRole else KisaanRole.FARMER.firestoreValue
        val map = mutableMapOf<String, Any>(
            "commentId" to commentId,
            "postId" to postId,
            "authorUid" to authorUid,
            "authorName" to authorName.trim().ifBlank { "Kisaan User" }.take(100),
            "authorRole" to safeRole,
            "authorDistrict" to authorDistrict.trim().take(80),
            "text" to text.trim().take(1000),
            "likeCount" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!parentCommentId.isNullOrBlank() && FirestoreSanitizers.isValidId(parentCommentId)) {
            map["parentCommentId"] = parentCommentId
        }
        return map
    }

    companion object {
        fun fromSnapshot(doc: DocumentSnapshot, fallbackPostId: String): CommentDoc? {
            if (!doc.exists()) return null
            val id = doc.getString("commentId")?.takeIf { it.isNotBlank() } ?: doc.id
            return CommentDoc(
                commentId = id,
                postId = doc.getString("postId") ?: fallbackPostId,
                parentCommentId = doc.getString("parentCommentId")?.takeIf { it.isNotBlank() },
                authorUid = doc.getString("authorUid").orEmpty(),
                authorName = doc.getString("authorName").orEmpty(),
                authorRole = doc.getString("authorRole") ?: KisaanRole.FARMER.firestoreValue,
                authorDistrict = doc.getString("authorDistrict").orEmpty(),
                text = doc.getString("text").orEmpty(),
                likeCount = doc.getLong("likeCount") ?: 0L,
                createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }

        fun toNestedComments(docs: List<CommentDoc>): List<Comment> {
            val repliesByParent = docs
                .filter { !it.parentCommentId.isNullOrBlank() }
                .groupBy { it.parentCommentId!! }

            return docs
                .filter { it.parentCommentId.isNullOrBlank() }
                .map { top ->
                    val role = KisaanRole.fromRaw(top.authorRole)
                    val replies = repliesByParent[top.commentId].orEmpty().map { rep ->
                        val repRole = KisaanRole.fromRaw(rep.authorRole)
                        ReplyComment(
                            id = rep.commentId,
                            authorName = rep.authorName.ifBlank { "Kisaan Member" },
                            authorType = repRole.mappedUserType,
                            authorDistrict = rep.authorDistrict.ifBlank { "Pakistan" },
                            text = rep.text,
                            timestamp = FirestoreSanitizers.formatTimestamp(rep.createdAt),
                            isLiked = false,
                            likeCount = rep.likeCount.toInt().coerceAtLeast(0)
                        )
                    }
                    Comment(
                        id = top.commentId,
                        authorName = top.authorName.ifBlank { "Kisaan Member" },
                        authorDistrict = top.authorDistrict.ifBlank { "Pakistan" },
                        text = top.text,
                        timestamp = FirestoreSanitizers.formatTimestamp(top.createdAt),
                        isExpert = role == KisaanRole.EXPERT,
                        authorType = role.mappedUserType,
                        isLiked = false,
                        likeCount = top.likeCount.toInt().coerceAtLeast(0),
                        replies = replies
                    )
                }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ProductDoc(
    val productId: String = "",
    val sellerUid: String = "",
    val sellerName: String = "",
    val sellerDistrict: String = "",
    val sellerBio: String = "",
    val title: String = "",
    val category: String = "Seeds",
    val price: Long = 0L,
    val unit: String = "Unit",
    val description: String = "",
    val imageUrl: String = "",
    val availableQuantity: String? = null,
    val isServicePerHour: Boolean = false,
    val serviceMachineType: String? = null,
    val makeModelYear: String? = null,
    val horsepower: String? = null,
    val condition: String? = null,
    val isVerifiedSeller: Boolean = false,
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val safeCategory = if (category in ALLOWED_CATEGORIES) category else "Seeds"
        val map = mutableMapOf<String, Any>(
            "productId" to productId,
            "sellerUid" to sellerUid,
            "sellerName" to sellerName.trim().ifBlank { "Kisaan Seller" }.take(100),
            "sellerDistrict" to sellerDistrict.trim().take(80),
            "sellerBio" to sellerBio.trim().take(300),
            "title" to title.trim().ifBlank { "Farm Listing" }.take(120),
            "category" to safeCategory,
            "price" to price.coerceIn(0L, 100_000_000L),
            "unit" to unit.trim().ifBlank { "Unit" }.take(40),
            "description" to description.trim().take(1500),
            "imageUrl" to FirestoreSanitizers.sanitizeHttpsUrl(imageUrl),
            "isServicePerHour" to isServicePerHour,
            "status" to "active",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        availableQuantity?.trim()?.takeIf { it.isNotEmpty() }?.let {
            map["availableQuantity"] = it.take(60)
        }
        serviceMachineType?.trim()?.takeIf { it.isNotEmpty() }?.let {
            map["serviceMachineType"] = it.take(80)
        }
        makeModelYear?.trim()?.takeIf { it.isNotEmpty() }?.let {
            map["makeModelYear"] = it.take(80)
        }
        horsepower?.trim()?.takeIf { it.isNotEmpty() }?.let {
            map["horsepower"] = it.take(40)
        }
        condition?.trim()?.takeIf { it.isNotEmpty() }?.let {
            map["condition"] = it.take(60)
        }
        return map
    }

    /**
     * Converts public Firestore catalog doc into MarketplaceListing.
     * Seller phone number is deliberately excluded here and fetched only
     * when the user is authenticated via `ProductRepository.getProductContactPhone`.
     */
    fun toMarketplaceListing(resolvedPhone: String = ""): MarketplaceListing {
        val machinery = if (!makeModelYear.isNullOrBlank() || !horsepower.isNullOrBlank() || !condition.isNullOrBlank()) {
            MachineryDetails(
                makeModelYear = makeModelYear.orEmpty(),
                horsepower = horsepower.orEmpty(),
                condition = condition.orEmpty()
            )
        } else {
            null
        }
        return MarketplaceListing(
            id = productId,
            title = title,
            category = category,
            price = price,
            unit = unit,
            sellerName = sellerName,
            sellerDistrict = sellerDistrict,
            sellerPhone = resolvedPhone,
            description = description,
            imageRes = null,
            timestamp = FirestoreSanitizers.formatTimestamp(createdAt),
            isVerifiedSeller = isVerifiedSeller,
            availableQuantity = availableQuantity,
            sellerBio = sellerBio.ifBlank { "Authorized Agricultural Input Dealer & Farmer Partner." },
            machineryDetails = machinery,
            isServicePerHour = isServicePerHour,
            serviceMachineType = serviceMachineType
        )
    }

    companion object {
        val ALLOWED_CATEGORIES = setOf(
            "Machinery Service",
            "Machinery",
            "Tractor & Machinery",
            "Seeds",
            "Fertilizers",
            "Pesticides",
            "Tools",
            "Produce"
        )

        fun fromSnapshot(doc: DocumentSnapshot): ProductDoc? {
            if (!doc.exists()) return null
            val id = doc.getString("productId")?.takeIf { it.isNotBlank() } ?: doc.id
            return ProductDoc(
                productId = id,
                sellerUid = doc.getString("sellerUid").orEmpty(),
                sellerName = doc.getString("sellerName").orEmpty(),
                sellerDistrict = doc.getString("sellerDistrict").orEmpty(),
                sellerBio = doc.getString("sellerBio").orEmpty(),
                title = doc.getString("title").orEmpty(),
                category = doc.getString("category") ?: "Seeds",
                price = doc.getLong("price") ?: 0L,
                unit = doc.getString("unit") ?: "Unit",
                description = doc.getString("description").orEmpty(),
                imageUrl = doc.getString("imageUrl").orEmpty(),
                availableQuantity = doc.getString("availableQuantity"),
                isServicePerHour = doc.getBoolean("isServicePerHour") == true,
                serviceMachineType = doc.getString("serviceMachineType"),
                makeModelYear = doc.getString("makeModelYear"),
                horsepower = doc.getString("horsepower"),
                condition = doc.getString("condition"),
                isVerifiedSeller = doc.getBoolean("isVerifiedSeller") == true,
                status = doc.getString("status") ?: "active",
                createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ProductContactDoc(
    val productId: String = "",
    val sellerUid: String = "",
    val sellerPhone: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "sellerUid" to sellerUid,
        "sellerPhone" to sellerPhone.trim().take(25),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): ProductContactDoc? {
            if (!doc.exists()) return null
            return ProductContactDoc(
                productId = doc.getString("productId").orEmpty(),
                sellerUid = doc.getString("sellerUid").orEmpty(),
                sellerPhone = doc.getString("sellerPhone").orEmpty(),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class QuestionDoc(
    val questionId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = KisaanRole.FARMER.firestoreValue,
    val authorDistrict: String = "",
    val title: String = "",
    val description: String = "",
    val cropCategory: String = "Wheat",
    val district: String = "",
    val mediaType: String? = null,
    val mediaUrl: String? = null,
    val audioDurationSeconds: Int = 0,
    val acceptedAnswerId: String? = null,
    val answerCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val safeRole = if (KisaanRole.isAllowedRoleValue(authorRole)) authorRole else KisaanRole.FARMER.firestoreValue
        val map = mutableMapOf<String, Any>(
            "questionId" to questionId,
            "authorUid" to authorUid,
            "authorName" to authorName.trim().ifBlank { "Kisaan User" }.take(100),
            "authorRole" to safeRole,
            "authorDistrict" to authorDistrict.trim().take(80),
            "title" to title.trim().take(200),
            "description" to description.trim().take(2000),
            "cropCategory" to cropCategory.trim().ifBlank { "General" }.take(60),
            "district" to district.trim().take(80),
            "answerCount" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        mediaType?.takeIf { it in setOf("VOICE", "PICTURE", "TEXT") }?.let {
            map["mediaType"] = it
        }
        val safeMediaUrl = FirestoreSanitizers.sanitizeHttpsUrl(mediaUrl)
        if (safeMediaUrl.isNotEmpty()) {
            map["mediaUrl"] = safeMediaUrl
        }
        if (audioDurationSeconds in 1..600) {
            map["audioDurationSeconds"] = audioDurationSeconds
        }
        return map
    }

    fun toQuestion(answers: List<Answer> = emptyList()): Question {
        val role = KisaanRole.fromRaw(authorRole)
        val cleanName = authorName.ifBlank { "Kisaan Member" }
        val handle = cleanName.lowercase().replace(Regex("[^a-z0-9_]+"), "_").trim('_').ifBlank { "farmer" }
        return Question(
            id = questionId,
            author = Farmer(
                id = authorUid,
                name = cleanName,
                username = handle,
                district = authorDistrict.ifBlank { district.ifBlank { "Pakistan" } },
                mainCrops = emptyList(),
                bio = role.labelEn,
                isExpert = role == KisaanRole.EXPERT,
                userType = role.mappedUserType,
                avatarInitials = FirestoreSanitizers.initialsFor(cleanName)
            ),
            title = title,
            description = description,
            cropCategory = cropCategory,
            district = district.ifBlank { authorDistrict },
            timestamp = FirestoreSanitizers.formatTimestamp(createdAt),
            acceptedAnswerId = acceptedAnswerId,
            answers = answers,
            mediaType = mediaType,
            mediaUri = mediaUrl,
            audioDurationSeconds = audioDurationSeconds
        )
    }

    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): QuestionDoc? {
            if (!doc.exists()) return null
            val id = doc.getString("questionId")?.takeIf { it.isNotBlank() } ?: doc.id
            return QuestionDoc(
                questionId = id,
                authorUid = doc.getString("authorUid").orEmpty(),
                authorName = doc.getString("authorName").orEmpty(),
                authorRole = doc.getString("authorRole") ?: KisaanRole.FARMER.firestoreValue,
                authorDistrict = doc.getString("authorDistrict").orEmpty(),
                title = doc.getString("title").orEmpty(),
                description = doc.getString("description").orEmpty(),
                cropCategory = doc.getString("cropCategory") ?: "General",
                district = doc.getString("district").orEmpty(),
                mediaType = doc.getString("mediaType"),
                mediaUrl = doc.getString("mediaUrl"),
                audioDurationSeconds = (doc.getLong("audioDurationSeconds") ?: 0L).toInt(),
                acceptedAnswerId = doc.getString("acceptedAnswerId"),
                answerCount = doc.getLong("answerCount") ?: 0L,
                createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class AnswerDoc(
    val answerId: String = "",
    val questionId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = KisaanRole.FARMER.firestoreValue,
    val district: String = "",
    val text: String = "",
    val upvotes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val safeRole = if (KisaanRole.isAllowedRoleValue(authorRole)) authorRole else KisaanRole.FARMER.firestoreValue
        return mapOf(
            "answerId" to answerId,
            "questionId" to questionId,
            "authorUid" to authorUid,
            "authorName" to authorName.trim().ifBlank { "Kisaan User" }.take(100),
            "authorRole" to safeRole,
            "district" to district.trim().take(80),
            "text" to text.trim().take(2000),
            "upvotes" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun toAnswer(acceptedAnswerId: String?): Answer {
        val role = KisaanRole.fromRaw(authorRole)
        return Answer(
            id = answerId,
            authorName = authorName.ifBlank { "Kisaan Member" },
            authorRole = role.labelEn,
            district = district.ifBlank { "Pakistan" },
            text = text,
            timestamp = FirestoreSanitizers.formatTimestamp(createdAt),
            upvotes = upvotes.toInt().coerceAtLeast(0),
            isAccepted = acceptedAnswerId != null && acceptedAnswerId == answerId,
            isExpert = role == KisaanRole.EXPERT,
            authorType = role.mappedUserType
        )
    }

    companion object {
        fun fromSnapshot(doc: DocumentSnapshot, fallbackQuestionId: String): AnswerDoc? {
            if (!doc.exists()) return null
            val id = doc.getString("answerId")?.takeIf { it.isNotBlank() } ?: doc.id
            return AnswerDoc(
                answerId = id,
                questionId = doc.getString("questionId") ?: fallbackQuestionId,
                authorUid = doc.getString("authorUid").orEmpty(),
                authorName = doc.getString("authorName").orEmpty(),
                authorRole = doc.getString("authorRole") ?: KisaanRole.FARMER.firestoreValue,
                district = doc.getString("district").orEmpty(),
                text = doc.getString("text").orEmpty(),
                upvotes = doc.getLong("upvotes") ?: 0L,
                createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class NotificationDoc(
    val notificationId: String = "",
    val recipientUid: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val type: String = NotificationType.ADVISORY.name,
    val category: String = "SYSTEM",
    val title: String = "",
    val titleEn: String = "",
    val titlePs: String = "",
    val message: String = "",
    val messageEn: String = "",
    val messagePs: String = "",
    val targetId: String? = null,
    val isRead: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val safeType = if (type in ALLOWED_TYPES) type else NotificationType.ADVISORY.name
        val safeCategory = if (category in ALLOWED_CATEGORIES) category else "SYSTEM"
        val map = mutableMapOf<String, Any>(
            "notificationId" to notificationId,
            "recipientUid" to recipientUid,
            "actorUid" to actorUid,
            "actorName" to actorName.trim().ifBlank { "Kisaan Book" }.take(100),
            "type" to safeType,
            "category" to safeCategory,
            "title" to title.trim().ifBlank { "Update" }.take(150),
            "titleEn" to titleEn.trim().take(150),
            "titlePs" to titlePs.trim().take(150),
            "message" to message.trim().ifBlank { "New activity" }.take(500),
            "messageEn" to messageEn.trim().take(500),
            "messagePs" to messagePs.trim().take(500),
            "isRead" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!targetId.isNullOrBlank() && FirestoreSanitizers.isValidId(targetId)) {
            map["targetId"] = targetId
        }
        return map
    }

    fun toNotificationItem(): NotificationItem {
        val parsedType = NotificationType.entries.firstOrNull { it.name == type }
            ?: NotificationType.ADVISORY
        return NotificationItem(
            id = notificationId,
            type = parsedType,
            title = title,
            message = message,
            timestamp = FirestoreSanitizers.formatTimestamp(createdAt),
            isRead = isRead,
            actorName = actorName,
            targetPostId = targetId,
            category = category,
            titleEn = titleEn.ifBlank { title },
            titlePs = titlePs.ifBlank { title },
            messageEn = messageEn.ifBlank { message },
            messagePs = messagePs.ifBlank { message }
        )
    }

    companion object {
        val ALLOWED_TYPES = NotificationType.entries.map { it.name }.toSet()
        val ALLOWED_CATEGORIES = setOf("COMMUNITY", "MARKET", "CROP", "KHATA", "SYSTEM")

        fun fromSnapshot(doc: DocumentSnapshot): NotificationDoc? {
            if (!doc.exists()) return null
            val id = doc.getString("notificationId")?.takeIf { it.isNotBlank() } ?: doc.id
            return NotificationDoc(
                notificationId = id,
                recipientUid = doc.getString("recipientUid").orEmpty(),
                actorUid = doc.getString("actorUid").orEmpty(),
                actorName = doc.getString("actorName").orEmpty(),
                type = doc.getString("type") ?: NotificationType.ADVISORY.name,
                category = doc.getString("category") ?: "SYSTEM",
                title = doc.getString("title").orEmpty(),
                titleEn = doc.getString("titleEn").orEmpty(),
                titlePs = doc.getString("titlePs").orEmpty(),
                message = doc.getString("message").orEmpty(),
                messageEn = doc.getString("messageEn").orEmpty(),
                messagePs = doc.getString("messagePs").orEmpty(),
                targetId = doc.getString("targetId"),
                isRead = doc.getBoolean("isRead") == true,
                createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ReportDoc(
    val reportId: String = "",
    val reporterUid: String = "",
    val targetType: String = "post",
    val targetId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val safeTargetType = if (targetType in ALLOWED_TARGET_TYPES) targetType else "post"
        return mapOf(
            "reportId" to reportId,
            "reporterUid" to reporterUid,
            "targetType" to safeTargetType,
            "targetId" to targetId,
            "reason" to reason.trim().ifBlank { "Inappropriate content" }.take(100),
            "details" to details.trim().take(1000),
            "status" to "open",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    companion object {
        val ALLOWED_TARGET_TYPES = setOf("post", "comment", "product", "question", "user")
    }
}
