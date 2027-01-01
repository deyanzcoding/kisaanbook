package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.data.model.UserProfile
import com.example.localization.AppLanguage
import com.example.localization.Strings
import com.example.model.CommunityPost
import com.example.model.Farmer
import com.example.model.Post
import com.example.model.Question
import com.example.ui.components.PostCard

@Composable
fun ProfileScreen(
    farmer: Farmer,
    userProfile: UserProfile? = null,
    isLoggedIn: Boolean,
    appLanguage: AppLanguage,
    posts: List<Post>,
    questions: List<Question>,
    savedPosts: List<Post>,
    savedCommunityPosts: List<CommunityPost> = emptyList(),
    onEditProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAuthClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onLikeClick: (String) -> Unit,
    onCommentClick: (Post) -> Unit,
    onSaveClick: (String) -> Unit,
    onDeletePost: (String) -> Unit,
    onFollowClick: (String) -> Unit = {},
    onImageClick: (Post) -> Unit = {},
    onCommunityLikeClick: (String) -> Unit = {},
    onCommunitySaveClick: (String) -> Unit = {},
    onCommunityAddComment: (String, String) -> Unit = { _, _ -> },
    onCommunityAddReply: (String, String, String) -> Unit = { _, _, _ -> },
    onCommunityCommentLike: (String, String) -> Unit = { _, _ -> },
    onCommunityReplyLike: (String, String, String) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO

    var selectedProfileTab by remember { mutableIntStateOf(0) } // 0: Posts, 1: Questions, 2: Saved
    var isBioExpanded by remember { mutableStateOf(false) }
    var userProfileModal by remember { mutableStateOf<Farmer?>(null) }

    val myPosts = remember(posts, farmer.id) {
        posts.filter { it.author.id == farmer.id }
    }

    val myQuestions = remember(questions, farmer.id) {
        questions.filter { it.author.id == farmer.id }
    }

    val totalSavedCount = savedPosts.size + savedCommunityPosts.size

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        // Top Profile Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    // Header Row with Settings button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Strings.tabProfile(appLanguage),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isUrdu) "کسان اکاؤنٹ اور محفوظ سرگرمیاں"
                                else if (isPashto) "د بزګر ګڼون او ساتل شوې برخې"
                                else "Farmer Account & Saved Activity",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onSettingsClick,
                            modifier = Modifier.testTag("profile_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = Strings.settingsTitle(appLanguage),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (isLoggedIn) {
                        // Avatar and Stats Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Large Avatar Circle
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                if (farmer.avatarUri != null) {
                                    AsyncImage(
                                        model = farmer.avatarUri,
                                        contentDescription = farmer.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Text(
                                        text = farmer.avatarInitials,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 24.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            // Stats: Posts, Followers, Following
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                StatColumn(
                                    count = myPosts.size.toString(),
                                    label = if (isUrdu) "پوسٹس" else if (isPashto) "پوسټونه" else "Posts"
                                )
                                StatColumn(
                                    count = farmer.followersCount.toString(),
                                    label = if (isUrdu) "فالوورز" else if (isPashto) "څارونکي" else "Followers"
                                )
                                StatColumn(
                                    count = farmer.followingCount.toString(),
                                    label = if (isUrdu) "فالوونگ" else if (isPashto) "څارل شوي" else "Following"
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Bio Details Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = farmer.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            val roleBadgeText = userProfile?.resolvedRole?.localizedLabel(appLanguage)
                                ?: farmer.userType.let {
                                    if (isUrdu) it.labelUr else it.labelEn
                                }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = roleBadgeText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = userProfile?.email?.takeIf { it.isNotBlank() } ?: "@${farmer.username}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isUrdu) {
                                    "${farmer.district} • ${farmer.experienceYears}+ سال کا تجربہ"
                                } else if (isPashto) {
                                    "${farmer.district} • ${farmer.experienceYears}+ کاله تجربه"
                                } else {
                                    "${farmer.district} • ${farmer.experienceYears}+ years experience"
                                },
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        // Compact Bio paragraph: Clicking toggles show more/show less
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isBioExpanded = !isBioExpanded }
                        ) {
                            Text(
                                text = farmer.bio,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 18.sp,
                                maxLines = if (isBioExpanded) Int.MAX_VALUE else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Text(
                                    text = if (isBioExpanded) {
                                        if (isUrdu) "کم دکھائیں" else if (isPashto) "لږ وښایاست" else "Show less"
                                    } else {
                                        if (isUrdu) "مزید دکھائیں" else if (isPashto) "نور وښایاست" else "Show more"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = if (isBioExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Compact Row: Crops Grown Chips & Edit Profile Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                items(farmer.mainCrops.take(4)) { crop ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = crop,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = onEditProfileClick,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("edit_profile_button"),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = Strings.editProfile(appLanguage),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = onLogoutClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("profile_logout_button"),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = Strings.logout(appLanguage),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        // Guest State Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (isUrdu) "کسان بک میں خوش آمدید" else if (isPashto) "کِسان بُک ته ښه راغلاست" else "Welcome to Kisaan Book",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isUrdu) {
                                    "پوسٹس محفوظ کرنے، سوالات پوچھنے اور منڈی میں اشیاء بیچنے کے لیے لاگ ان کریں۔"
                                } else if (isPashto) {
                                    "د پوسټونو ساتلو، پوښتنو کولو او په منډۍ کې د توکو خرڅولو لپاره ننوځئ."
                                } else {
                                    "Sign in to save posts, ask questions, and list products in the marketplace."
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = onAuthClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_google_sign_in_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = if (isUrdu) "سائن ان / اکاؤنٹ بنائیں"
                                    else if (isPashto) "ننوځئ / ګڼون جوړ کړئ"
                                    else "Sign In / Create Account",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Tabs Row: Posts, Questions, Saved (constant text style & color across all tabs)
        item {
            TabRow(
                selectedTabIndex = selectedProfileTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = selectedProfileTab == 0,
                    onClick = { selectedProfileTab = 0 },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurface,
                    text = {
                        Text(
                            text = "${Strings.myPosts(appLanguage)} (${myPosts.size})",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    icon = { Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedProfileTab == 1,
                    onClick = { selectedProfileTab = 1 },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurface,
                    text = {
                        Text(
                            text = "${Strings.myQuestions(appLanguage)} (${myQuestions.size})",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    icon = { Icon(Icons.Default.QuestionAnswer, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedProfileTab == 2,
                    onClick = { selectedProfileTab = 2 },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurface,
                    text = {
                        Text(
                            text = "${Strings.savedItems(appLanguage)} ($totalSavedCount)",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    icon = { Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }
        }

        // Tab Content
        when (selectedProfileTab) {
            0 -> {
                if (myPosts.isEmpty()) {
                    item {
                        EmptyProfileSection(
                            if (isUrdu) "آپ نے ابھی تک کوئی زرعی پوسٹ شیئر نہیں کی۔"
                            else if (isPashto) "تاسو تر اوسه کوم کرنیز پوسټ نه دی شریک کړی."
                            else "You haven't posted any farm updates yet."
                        )
                    }
                } else {
                    items(myPosts, key = { it.id }) { post ->
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            PostCard(
                                post = post,
                                appLanguage = appLanguage,
                                onLikeClick = { onLikeClick(post.id) },
                                onCommentClick = { onCommentClick(post) },
                                onSaveClick = { onSaveClick(post.id) },
                                onFollowClick = { onFollowClick(post.author.id) },
                                onImageClick = { onImageClick(post) }
                            )
                        }
                    }
                }
            }
            1 -> {
                if (myQuestions.isEmpty()) {
                    item {
                        EmptyProfileSection(
                            if (isUrdu) "ابھی تک کمیونٹی میں کوئی سوال نہیں پوچھا گیا۔"
                            else if (isPashto) "تر اوسه په ټولنه کې کومه پوښتنه نه ده شوې."
                            else "No community questions submitted yet."
                        )
                    }
                } else {
                    items(myQuestions, key = { it.id }) { q ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(q.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(q.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isUrdu) "فصل: ${q.cropCategory}" else if (isPashto) "فصل: ${q.cropCategory}" else "Crop: ${q.cropCategory}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (isUrdu) "${q.answers.size} جوابات" else if (isPashto) "${q.answers.size} ځوابونه" else "${q.answers.size} replies",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                if (savedCommunityPosts.isEmpty() && savedPosts.isEmpty()) {
                    item {
                        EmptyProfileSection(
                            if (isUrdu) "کوئی محفوظ پوسٹ نہیں ہے۔ بعد میں دیکھنے کے لیے کسی بھی پوسٹ پر بک مارک دبائیں۔"
                            else if (isPashto) "کوم خوندي شوی پوسټ نشته. د ساتلو لپاره پر پوسټ د بُک مارک نښه کېکاږئ."
                            else "No saved posts. Tap the bookmark icon on any post to save it for reference."
                        )
                    }
                } else {
                    items(savedCommunityPosts, key = { "comm_${it.id}" }) { cPost ->
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            CommunityPostCard(
                                post = cPost,
                                appLanguage = appLanguage,
                                onAuthorClick = { userProfileModal = cPost.author },
                                onToggleLike = { onCommunityLikeClick(cPost.id) },
                                onToggleSave = {
                                    onCommunitySaveClick(cPost.id)
                                    Toast.makeText(
                                        context,
                                        if (isUrdu) "محفوظ فہرست سے ہٹا دی گئی" else if (isPashto) "له خوندي شویو لرې شو" else "Removed from Saved",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onShareClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Kisaan Book Post by ${cPost.author.name}")
                                        putExtra(Intent.EXTRA_TEXT, "${cPost.author.name} (${cPost.district}):\n${cPost.text}\n\n- Kisaan Book")
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share"))
                                },
                                onAddComment = { text -> onCommunityAddComment(cPost.id, text) },
                                onAddReply = { commentId, text -> onCommunityAddReply(cPost.id, commentId, text) },
                                onToggleCommentLike = { commentId -> onCommunityCommentLike(cPost.id, commentId) },
                                onToggleReplyLike = { commentId, replyId -> onCommunityReplyLike(cPost.id, commentId, replyId) }
                            )
                        }
                    }
                    items(savedPosts, key = { "post_${it.id}" }) { post ->
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            PostCard(
                                post = post,
                                appLanguage = appLanguage,
                                onLikeClick = { onLikeClick(post.id) },
                                onCommentClick = { onCommentClick(post) },
                                onSaveClick = { onSaveClick(post.id) },
                                onFollowClick = { onFollowClick(post.author.id) },
                                onImageClick = { onImageClick(post) }
                            )
                        }
                    }
                }
            }
        }
    }

    userProfileModal?.let { modalFarmer ->
        FarmerProfileBottomSheet(
            farmer = modalFarmer,
            appLanguage = appLanguage,
            onDismiss = { userProfileModal = null }
        )
    }
}

@Composable
private fun StatColumn(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 17.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmptyProfileSection(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
