package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.localization.AppLanguage
import com.example.model.Comment
import com.example.model.CommunityPost
import com.example.model.Farmer
import com.example.model.ReplyComment
import com.example.model.UserType
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityScreen(
    communityPosts: List<CommunityPost>,
    selectedMediaFilter: String, // "All", "Text", "Voice", "By Picture"
    appLanguage: AppLanguage = AppLanguage.URDU,
    onMediaFilterSelect: (String) -> Unit,
    onCreatePostClick: () -> Unit,
    onToggleLike: (postId: String) -> Unit,
    onToggleSave: (postId: String) -> Unit = {},
    onAddComment: (postId: String, text: String) -> Unit,
    onAddReply: (postId: String, commentId: String, text: String) -> Unit,
    onToggleCommentLike: (postId: String, commentId: String) -> Unit,
    onToggleReplyLike: (postId: String, commentId: String, replyId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryChip by remember { mutableStateOf("All") }
    var userProfileModal by remember { mutableStateOf<Farmer?>(null) }

    val listState = rememberLazyListState()

    // Scroll-derived state for collapsing title and search bar
    val isScrolledDown by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40
        }
    }

    val categoryChips = listOf(
        "All" to if (isUrdu) "سب" else if (isPashto) "ټول" else "All",
        "Farmer problems" to if (isUrdu) "کسان مسائل" else if (isPashto) "د بزګرانو ستونزې" else "Farmer Problems",
        "Zari mahir suggestions" to if (isUrdu) "زرعی ماہر مشورے" else if (isPashto) "د کرنې پوهانو مشورې" else "Expert Advice",
        "Seeds" to if (isUrdu) "بیج" else if (isPashto) "تخمونه" else "Seeds",
        "Agrochemicals" to if (isUrdu) "ادویات" else if (isPashto) "درمل" else "Agrochemicals",
        "Others" to if (isUrdu) "دیگر" else if (isPashto) "نور" else "Others"
    )

    val mediaChips = listOf(
        "All" to if (isUrdu) "تمام پوسٹس" else if (isPashto) "ټول پوسټونه" else "All Posts",
        "Text" to if (isUrdu) "صرف تحریر" else if (isPashto) "یوازې لیکنه" else "Text Only",
        "Voice" to if (isUrdu) "صوتی پیغامات" else if (isPashto) "غږیز پیغامونه" else "Voice Notes",
        "By Picture" to if (isUrdu) "تصاویر والی" else if (isPashto) "انځوریز" else "With Photos"
    )

    // Filtering posts
    val filteredPosts = remember(communityPosts, selectedCategoryChip, selectedMediaFilter, searchQuery) {
        communityPosts.filter { post ->
            val matchesCategory = when (selectedCategoryChip) {
                "All" -> true
                "Farmer problems" -> post.category.equals("Farmer problems", true) || post.author.userType == UserType.FARMER
                "Zari mahir suggestions" -> post.category.equals("Zari mahir suggestions", true) || post.author.userType == UserType.EXPERT
                "Seeds" -> post.category.equals("Seeds", true) || post.text.contains("بیج", true)
                "Agrochemicals" -> post.category.equals("Agrochemicals", true) || post.text.contains("سپرے", true) || post.text.contains("کھاد", true)
                else -> true
            }

            val matchesMedia = when (selectedMediaFilter) {
                "All" -> true
                "Text" -> post.hasText && !post.hasVoice && !post.hasPicture
                "Voice" -> post.hasVoice
                "By Picture" -> post.hasPicture
                else -> true
            }

            val matchesSearch = if (searchQuery.isBlank()) true else {
                post.text.contains(searchQuery, ignoreCase = true) ||
                        post.author.name.contains(searchQuery, ignoreCase = true) ||
                        post.district.contains(searchQuery, ignoreCase = true)
            }

            matchesCategory && matchesMedia && matchesSearch
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Collapsing Top Section: Title & Search Bar hide when scrolling down, sticky Filter Chips remain pinned
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = if (isScrolledDown) 4.dp else 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(bottom = 8.dp)
                ) {
                    AnimatedVisibility(visible = !isScrolledDown) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isUrdu) "کسان کمیونٹی" else if (isPashto) "د کِسان ټولنه" else "Kisaan Community",
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isUrdu) "کسان، ڈیلرز اور زرعی ماہرین"
                                        else if (isPashto) "بزګران، پلورونکي او کرنیز پوهان"
                                        else "Farmers, Dealers & Agri Experts",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Search Bar
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = {
                                    Text(
                                        text = if (isUrdu) "سوال، کسان یا مسئلہ تلاش کریں..." else if (isPashto) "پوښتنه، بزګر یا ستونزه ولټوئ..." else "Search questions, farmers, or issues...",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = "Search")
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotBlank()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                    }

                    // Sticky Filter Chips Row 1: Media Types (All, Text, Voice, By Picture)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(mediaChips) { (key, label) ->
                            val isSelected = selectedMediaFilter == key
                            FilterChip(
                                selected = isSelected,
                                onClick = { onMediaFilterSelect(key) },
                                label = {
                                    Text(
                                        text = label,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    when (key) {
                                        "Voice" -> Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                        "By Picture" -> Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                        "Text" -> Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                        else -> null
                                    }
                                },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }

                    // Sticky Filter Chips Row 2: Categories
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(categoryChips) { (key, label) ->
                            val isSelected = selectedCategoryChip == key
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedCategoryChip = key },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }
            }

            // Post Feed
            if (filteredPosts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Forum,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = if (isUrdu) "کوئی پوسٹ نہیں ملی" else if (isPashto) "کوم پوسټ ونه موندل شو" else "No posts found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isUrdu) "نئی پوسٹ بنانے کے لیے نیچے + کا بٹن دبائیں۔" else if (isPashto) "د نوي پوسټ لپاره لاندې + تڼۍ کېکاږئ." else "Tap the + button below to share a new post.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredPosts, key = { it.id }) { post ->
                        CommunityPostCard(
                            post = post,
                            appLanguage = appLanguage,
                            onAuthorClick = { userProfileModal = post.author },
                            onToggleLike = { onToggleLike(post.id) },
                            onToggleSave = {
                                onToggleSave(post.id)
                                val msg = if (!post.isSaved) {
                                    if (isUrdu) "پوسٹ پروفائل میں محفوظ ہو گئی" else if (isPashto) "پوسټ پروفایل کې خوندي شو" else "Post saved to your Profile"
                                } else {
                                    if (isUrdu) "محفوظ فہرست سے ہٹا دی گئی" else if (isPashto) "له خوندي شویو لرې شو" else "Removed from Saved"
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            },
                            onShareClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Kisaan Book Post by ${post.author.name}")
                                    putExtra(Intent.EXTRA_TEXT, "${post.author.name} (${post.district}):\n${post.text}\n\n- Kisaan Book App")
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share post via"))
                            },
                            onAddComment = { text -> onAddComment(post.id, text) },
                            onAddReply = { commentId, text -> onAddReply(post.id, commentId, text) },
                            onToggleCommentLike = { commentId -> onToggleCommentLike(post.id, commentId) },
                            onToggleReplyLike = { commentId, replyId -> onToggleReplyLike(post.id, commentId, replyId) }
                        )
                    }
                }
            }
        }

        // Prominent Floating Action Button (+) to Create Post
        FloatingActionButton(
            onClick = onCreatePostClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("create_community_post_fab"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            shape = CircleShape
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Create Post",
                modifier = Modifier.size(28.dp)
            )
        }

        // Author Profile Modal Bottom Sheet (opens from down side professionally)
        userProfileModal?.let { farmer ->
            FarmerProfileBottomSheet(
                farmer = farmer,
                appLanguage = appLanguage,
                onDismiss = { userProfileModal = null }
            )
        }
    }
}

/**
 * Community Post Item Card (Meta/Facebook Clean Style)
 */
@Composable
fun CommunityPostCard(
    post: CommunityPost,
    appLanguage: AppLanguage = AppLanguage.URDU,
    onAuthorClick: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleSave: () -> Unit = {},
    onShareClick: () -> Unit,
    onAddComment: (String) -> Unit,
    onAddReply: (commentId: String, text: String) -> Unit,
    onToggleCommentLike: (commentId: String) -> Unit,
    onToggleReplyLike: (commentId: String, replyId: String) -> Unit
) {
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO
    var isExpandedDescription by remember { mutableStateOf(false) }
    var isCommentsOpen by remember { mutableStateOf(false) }
    var newCommentText by remember { mutableStateOf("") }

    // Truncate author name if > 11 chars
    val rawName = post.author.name
    val displayName = if (rawName.length > 11) rawName.take(11) + "..." else rawName

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: DP, Truncated Name, Badge, Address, Timestamp, Save Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                        .clickable { onAuthorClick() }
                ) {
                    // Avatar
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = post.author.name.take(2).uppercase(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            UserBadge(userType = post.author.userType, appLanguage = appLanguage)
                        }

                        val typeLabel = when (post.author.userType) {
                            UserType.FARMER -> if (isUrdu) "کسان" else if (isPashto) "بزګر" else "Farmer"
                            UserType.EXPERT -> if (isUrdu) "زرعی ماہر" else if (isPashto) "د کرنې پوه" else "Agri Expert"
                            UserType.DEALER -> if (isUrdu) "دوکاندار" else if (isPashto) "دوکاندار" else "Dealer"
                        }
                        Text(
                            text = "${post.district} • $typeLabel • ${post.timestamp}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.testTag("community_save_btn_${post.id}")
                ) {
                    Icon(
                        imageVector = if (post.isSaved) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (post.isSaved) "Saved" else "Save Post",
                        tint = if (post.isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Post Description with "Show more / Show less" if > 2 lines
            if (post.hasText) {
                Column {
                    Text(
                        text = post.text,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = if (isExpandedDescription) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { isExpandedDescription = !isExpandedDescription }
                    )
                    if (post.text.length > 80) {
                        Text(
                            text = if (isExpandedDescription) {
                                if (isUrdu) "کم دکھائیں" else if (isPashto) "لږ ښودل" else "Show less"
                            } else {
                                if (isUrdu) "مزید دکھائیں" else if (isPashto) "نور ښودل" else "Show more"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            modifier = Modifier
                                .clickable { isExpandedDescription = !isExpandedDescription }
                                .padding(top = 4.dp)
                        )
                    }
                }
            }

            // Prominent Voice Player if post has voice
            if (post.hasVoice) {
                VoicePlayerBar(
                    durationSeconds = post.voiceDurationSeconds.coerceAtLeast(15),
                    appLanguage = appLanguage
                )
            }

            // Compact Media Container
            if (post.hasPicture) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.05f))
                ) {
                    if (post.imageUri != null) {
                        AsyncImage(
                            model = post.imageUri,
                            contentDescription = "Post Picture",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else if (post.imageRes != null) {
                        Image(
                            painter = painterResource(id = post.imageRes),
                            contentDescription = "Post Picture",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            // Action Buttons: Like, Comment, Save, Share
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Like Button
                TextButton(
                    onClick = onToggleLike,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = if (post.isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Icon(
                        imageVector = if (post.isLiked) Icons.Default.ThumbUp else Icons.Outlined.ThumbUp,
                        contentDescription = "Like",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isUrdu) {
                            if (post.likeCount > 0) "${post.likeCount} پسند" else "پسند"
                        } else if (isPashto) {
                            if (post.likeCount > 0) "${post.likeCount} خوښ" else "خوښول"
                        } else {
                            if (post.likeCount > 0) "${post.likeCount}" else "Like"
                        },
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Comment Button
                TextButton(
                    onClick = { isCommentsOpen = !isCommentsOpen },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comments",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isUrdu) {
                            if (post.comments.isNotEmpty()) "${post.comments.size} تبصرے" else "تبصرہ"
                        } else if (isPashto) {
                            if (post.comments.isNotEmpty()) "${post.comments.size} نظرونه" else "نظر"
                        } else {
                            if (post.comments.isNotEmpty()) "${post.comments.size}" else "Comment"
                        },
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Save Button
                TextButton(
                    onClick = onToggleSave,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = if (post.isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Icon(
                        imageVector = if (post.isSaved) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Save",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isUrdu) {
                            if (post.isSaved) "محفوظ" else "محفوظ"
                        } else if (isPashto) {
                            "ساتل"
                        } else {
                            if (post.isSaved) "Saved" else "Save"
                        },
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Share Button
                TextButton(
                    onClick = onShareClick,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isUrdu) "شیئر" else if (isPashto) "شریکول" else "Share",
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Comments & Replies Section
            AnimatedVisibility(visible = isCommentsOpen) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Comment Input Field
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newCommentText,
                            onValueChange = { newCommentText = it },
                            placeholder = {
                                Text(
                                    text = if (isUrdu) "اپنا جواب تحریر کریں..." else if (isPashto) "خپل نظر ولیکئ..." else "Write a comment...",
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(20.dp),
                            singleLine = true
                        )
                        IconButton(
                            onClick = {
                                if (newCommentText.isNotBlank()) {
                                    onAddComment(newCommentText)
                                    newCommentText = ""
                                }
                            },
                            enabled = newCommentText.isNotBlank(),
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(Icons.Default.Send, contentDescription = "Send", modifier = Modifier.size(18.dp))
                        }
                    }

                    post.comments.forEach { comment ->
                        CommentItem(
                            comment = comment,
                            appLanguage = appLanguage,
                            onLike = { onToggleCommentLike(comment.id) },
                            onReply = { replyText -> onAddReply(comment.id, replyText) },
                            onToggleReplyLike = { replyId -> onToggleReplyLike(comment.id, replyId) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * User Badges:
 * - Green Leaf for Farmers
 * - Gold/Platinum tick for Zari Mahir (Experts)
 * - Store icon for Dokandar (Dealers)
 */
@Composable
fun UserBadge(
    userType: UserType,
    appLanguage: AppLanguage = AppLanguage.URDU
) {
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO
    when (userType) {
        UserType.FARMER -> {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFFE8F5E9),
                modifier = Modifier.padding(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Eco,
                        contentDescription = "Farmer Badge",
                        tint = Color(0xFF2E7D32),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (isUrdu) "کسان" else if (isPashto) "بزګر" else "Farmer",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2E7D32),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        UserType.EXPERT -> {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFFFFF8E1),
                modifier = Modifier.padding(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = "Expert Badge",
                        tint = Color(0xFFF57F17),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (isUrdu) "زرعی ماہر" else if (isPashto) "د کرنې پوه" else "Expert",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF57F17),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        UserType.DEALER -> {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFFE1F5FE),
                modifier = Modifier.padding(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Storefront,
                        contentDescription = "Dealer Badge",
                        tint = Color(0xFF0288D1),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (isUrdu) "دوکاندار" else if (isPashto) "دوکاندار" else "Dealer",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0288D1),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/**
 * Responsive Voice Player Bar with Play/Pause and Animated progress
 */
@Composable
fun VoicePlayerBar(
    durationSeconds: Int,
    appLanguage: AppLanguage = AppLanguage.URDU
) {
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO
    var isPlaying by remember { mutableStateOf(false) }
    var progressSeconds by remember { mutableStateOf(0) }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (isPlaying && progressSeconds < durationSeconds) {
                delay(1000L)
                progressSeconds += 1
            }
            if (progressSeconds >= durationSeconds) {
                isPlaying = false
                progressSeconds = 0
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = { isPlaying = !isPlaying },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ),
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isUrdu) "صوتی پیغام" else if (isPashto) "غږیز پیغام" else "Voice Note",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Text(
                        text = String.format("%02d:%02d / %02d:%02d", progressSeconds / 60, progressSeconds % 60, durationSeconds / 60, durationSeconds % 60),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                LinearProgressIndicator(
                    progress = { if (durationSeconds > 0) progressSeconds.toFloat() / durationSeconds.toFloat() else 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}

/**
 * Comment & Reply hierarchy item
 */
@Composable
fun CommentItem(
    comment: Comment,
    appLanguage: AppLanguage = AppLanguage.URDU,
    onLike: () -> Unit,
    onReply: (String) -> Unit,
    onToggleReplyLike: (String) -> Unit
) {
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO
    var showReplyInput by remember { mutableStateOf(false) }
    var replyText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Comment Box
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Header: Author & Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = comment.authorName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        UserBadge(userType = comment.authorType, appLanguage = appLanguage)
                    }
                    Text(
                        text = comment.timestamp,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // Comment Content
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = comment.text,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val likeText = if (isUrdu) "پسند" else if (isPashto) "خوښ" else "Like"
                        Text(
                            text = if (comment.likeCount > 0) "$likeText (${comment.likeCount})" else likeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (comment.isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.clickable { onLike() }
                        )

                        Text(
                            text = if (isUrdu) "جواب" else if (isPashto) "ځواب" else "Reply",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.clickable { showReplyInput = !showReplyInput }
                        )
                    }
                }
            }
        }

        // Reply Input
        if (showReplyInput) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    placeholder = {
                        Text(
                            text = if (isUrdu) "جواب تحریر کریں..." else if (isPashto) "ځواب ولیکئ..." else "Write a reply...",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true
                )
                IconButton(
                    onClick = {
                        if (replyText.isNotBlank()) {
                            onReply(replyText)
                            replyText = ""
                            showReplyInput = false
                        }
                    },
                    enabled = replyText.isNotBlank()
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Nested Replies
        if (comment.replies.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                comment.replies.forEach { reply ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = reply.authorName,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    UserBadge(userType = reply.authorType, appLanguage = appLanguage)
                                }
                                Text(
                                    text = reply.timestamp,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = reply.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )

                                val replyLikeLabel = if (isUrdu) "پسند" else if (isPashto) "خوښ" else "Like"
                                Text(
                                    text = if (reply.likeCount > 0) "$replyLikeLabel (${reply.likeCount})" else replyLikeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (reply.isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.clickable { onToggleReplyLike(reply.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Farmer Profile Bottom Sheet (opens professionally from down side)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmerProfileBottomSheet(
    farmer: Farmer,
    appLanguage: AppLanguage = AppLanguage.URDU,
    onDismiss: () -> Unit
) {
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Avatar
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = farmer.name.take(2).uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = farmer.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    UserBadge(userType = farmer.userType, appLanguage = appLanguage)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${farmer.district} • " + if (isUrdu) "${farmer.experienceYears} سالہ تجربہ" else if (isPashto) "${farmer.experienceYears} کلنه تجربه" else "${farmer.experienceYears} years experience",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Stats Row
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(farmer.postsCount.toString(), fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
                        Text(if (isUrdu) "پوسٹس" else if (isPashto) "پوسټونه" else "Posts", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    Box(modifier = Modifier.height(24.dp).width(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(farmer.followersCount.toString(), fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
                        Text(if (isUrdu) "فالوورز" else if (isPashto) "تعقیبوونکي" else "Followers", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    Box(modifier = Modifier.height(24.dp).width(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(farmer.followingCount.toString(), fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
                        Text(if (isUrdu) "فالوونگ" else if (isPashto) "تعقیب شوي" else "Following", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }

            // Bio
            if (farmer.bio.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = farmer.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp),
                        lineHeight = 20.sp
                    )
                }
            }

            if (farmer.mainCrops.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isUrdu) "اہم فصلیں و مہارت:" else if (isPashto) "مهم فصلونه او مهارت:" else "Main Crops & Expertise:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(farmer.mainCrops) { crop ->
                            SuggestionChip(
                                onClick = {},
                                label = { Text(crop, fontSize = 11.sp, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (isUrdu) "بند کریں" else if (isPashto) "بند کړئ" else "Close",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
