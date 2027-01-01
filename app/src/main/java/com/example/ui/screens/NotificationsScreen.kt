package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppLanguage
import com.example.localization.Strings
import com.example.model.NotificationItem
import com.example.model.NotificationType
import com.example.ui.components.UndoBanner
import com.example.viewmodel.DeletedNotificationUndo

enum class NotifCategoryFilter {
    ALL, FARM, COMMUNITY, MARKET, SYSTEM
}

enum class CommunitySubFilter {
    ALL, LIKES, COMMENTS, SHARES
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notifications: List<NotificationItem>,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    undoState: DeletedNotificationUndo? = null,
    onBackClick: () -> Unit,
    onNotificationClick: (NotificationItem) -> Unit,
    onMarkAllRead: () -> Unit,
    onDeleteNotification: (String) -> Unit = {},
    onUndoDelete: () -> Unit = {},
    onDismissUndo: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO

    var selectedCategory by remember { mutableStateOf(NotifCategoryFilter.ALL) }
    var selectedCommunitySub by remember { mutableStateOf(CommunitySubFilter.ALL) }

    val filteredNotifications = remember(notifications, selectedCategory, selectedCommunitySub) {
        notifications.filter { notif ->
            when (selectedCategory) {
                NotifCategoryFilter.ALL -> true
                NotifCategoryFilter.FARM -> notif.category.equals("CROP", ignoreCase = true) ||
                        notif.category.equals("KHATA", ignoreCase = true) ||
                        notif.type == NotificationType.CROP_REMINDER ||
                        notif.type == NotificationType.KHATA_ALERT
                NotifCategoryFilter.MARKET -> notif.category.equals("MARKET", ignoreCase = true) || notif.type == NotificationType.MARKET_INQUIRY
                NotifCategoryFilter.SYSTEM -> notif.category.equals("SYSTEM", ignoreCase = true) || notif.type == NotificationType.ADVISORY
                NotifCategoryFilter.COMMUNITY -> {
                    val isCommunity = notif.category.equals("COMMUNITY", ignoreCase = true) ||
                            notif.type in listOf(NotificationType.LIKE, NotificationType.COMMENT, NotificationType.REPLY, NotificationType.SHARE, NotificationType.FOLLOW)
                    if (!isCommunity) false
                    else {
                        when (selectedCommunitySub) {
                            CommunitySubFilter.ALL -> true
                            CommunitySubFilter.LIKES -> notif.type == NotificationType.LIKE
                            CommunitySubFilter.COMMENTS -> notif.type == NotificationType.COMMENT || notif.type == NotificationType.REPLY
                            CommunitySubFilter.SHARES -> notif.type == NotificationType.SHARE
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("notifications_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = if (isUrdu) "واپس" else if (isPashto) "شاته" else "Back",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isUrdu) "اطلاعات اور پیغامات" else if (isPashto) "خبرتیاوې او پیغامونه" else "Alerts & Messages",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isUrdu) "فصل، کمیونٹی اور مارکیٹ کے الرٹس"
                                else if (isPashto) "د فصل، ټولنې او منډۍ خبرتیاوې"
                                else "Crop, community & market alerts",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    TextButton(
                        onClick = onMarkAllRead,
                        enabled = notifications.any { !it.isRead },
                        modifier = Modifier.testTag("mark_all_read_button")
                    ) {
                        Text(
                            text = Strings.markAllRead(appLanguage),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Main Category Filter Chips
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategory == NotifCategoryFilter.ALL,
                            onClick = { selectedCategory = NotifCategoryFilter.ALL },
                            label = {
                                Text(
                                    text = if (isUrdu) "تمام" else if (isPashto) "ټول" else "All",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCategory == NotifCategoryFilter.FARM,
                            onClick = { selectedCategory = NotifCategoryFilter.FARM },
                            label = {
                                Text(
                                    text = if (isUrdu) "فصل و کھاتہ" else if (isPashto) "فصل او حساب" else "Crops & Ledger",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Agriculture, null, Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCategory == NotifCategoryFilter.COMMUNITY,
                            onClick = { selectedCategory = NotifCategoryFilter.COMMUNITY },
                            label = {
                                Text(
                                    text = Strings.tabCommunity(appLanguage),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Forum, null, Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCategory == NotifCategoryFilter.MARKET,
                            onClick = { selectedCategory = NotifCategoryFilter.MARKET },
                            label = {
                                Text(
                                    text = Strings.tabMarket(appLanguage),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Storefront, null, Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCategory == NotifCategoryFilter.SYSTEM,
                            onClick = { selectedCategory = NotifCategoryFilter.SYSTEM },
                            label = {
                                Text(
                                    text = if (isUrdu) "موبائل و سسٹم" else if (isPashto) "موبایل او غونډال" else "System",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Notifications, null, Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                // If Community is selected, show Sub-filter Chips
                if (selectedCategory == NotifCategoryFilter.COMMUNITY) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            SuggestionChip(
                                onClick = { selectedCommunitySub = CommunitySubFilter.ALL },
                                label = {
                                    Text(
                                        text = if (isUrdu) "سبھی" else if (isPashto) "ټول" else "All",
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = if (selectedCommunitySub == CommunitySubFilter.ALL)
                                        MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                                )
                            )
                        }
                        item {
                            SuggestionChip(
                                onClick = { selectedCommunitySub = CommunitySubFilter.LIKES },
                                label = {
                                    Text(
                                        text = if (isUrdu) "پسند" else if (isPashto) "خوښې" else "Likes",
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                icon = { Icon(Icons.Default.Favorite, null, tint = Color(0xFFD32F2F), modifier = Modifier.size(14.dp)) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = if (selectedCommunitySub == CommunitySubFilter.LIKES)
                                        MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                                )
                            )
                        }
                        item {
                            SuggestionChip(
                                onClick = { selectedCommunitySub = CommunitySubFilter.COMMENTS },
                                label = {
                                    Text(
                                        text = if (isUrdu) "تبصرے" else if (isPashto) "نظرونه" else "Comments",
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                icon = { Icon(Icons.Default.ChatBubble, null, tint = Color(0xFF1565C0), modifier = Modifier.size(14.dp)) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = if (selectedCommunitySub == CommunitySubFilter.COMMENTS)
                                        MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                                )
                            )
                        }
                        item {
                            SuggestionChip(
                                onClick = { selectedCommunitySub = CommunitySubFilter.SHARES },
                                label = {
                                    Text(
                                        text = if (isUrdu) "شیئرز" else if (isPashto) "شریکول" else "Shares",
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                icon = { Icon(Icons.Default.Share, null, tint = Color(0xFF2E7D32), modifier = Modifier.size(14.dp)) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = if (selectedCommunitySub == CommunitySubFilter.SHARES)
                                        MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                                )
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (filteredNotifications.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsNone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = if (isUrdu) "کوئی نیا الرٹ نہیں ہے"
                                    else if (isPashto) "کومه نوې خبرتیا نشته"
                                    else "No notifications yet",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                } else {
                    items(filteredNotifications, key = { it.id }) { item ->
                        NotificationCard(
                            item = item,
                            appLanguage = appLanguage,
                            onClick = { onNotificationClick(item) },
                            onDeleteClick = { onDeleteNotification(item.id) }
                        )
                    }
                }
            }

            val undoLabel = if (isUrdu) "واپس لائیں" else if (isPashto) "بیرته راوړل" else "UNDO"
            val undoMsg = undoState?.notification?.let { n ->
                val titleText = when (appLanguage) {
                    AppLanguage.ENGLISH -> n.titleEn.ifBlank { n.title }
                    AppLanguage.PASHTO -> n.titlePs.ifBlank { n.title }
                    AppLanguage.URDU -> n.title
                }
                if (isUrdu) "$titleText حذف کر دیا گیا"
                else if (isPashto) "$titleText پاک شو"
                else "$titleText removed"
            } ?: ""

            UndoBanner(
                visible = undoState != null,
                undoKey = undoState?.notification?.id,
                message = undoMsg,
                undoLabel = undoLabel,
                onUndo = onUndoDelete,
                onDismiss = onDismissUndo,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
fun NotificationCard(
    item: NotificationItem,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit = {}
) {
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO

    val displayTitle = when (appLanguage) {
        AppLanguage.ENGLISH -> item.titleEn.ifBlank { item.title }
        AppLanguage.PASHTO -> item.titlePs.ifBlank { item.title }
        AppLanguage.URDU -> item.title
    }
    val displayMessage = when (appLanguage) {
        AppLanguage.ENGLISH -> item.messageEn.ifBlank { item.message }
        AppLanguage.PASHTO -> item.messagePs.ifBlank { item.message }
        AppLanguage.URDU -> item.message
    }

    val icon: ImageVector = when (item.type) {
        NotificationType.LIKE -> Icons.Default.Favorite
        NotificationType.COMMENT, NotificationType.REPLY -> Icons.Default.ChatBubble
        NotificationType.SHARE -> Icons.Default.Share
        NotificationType.FOLLOW -> Icons.Default.PersonAdd
        NotificationType.MARKET_INQUIRY -> Icons.Default.Storefront
        NotificationType.ADVISORY -> Icons.Default.WbSunny
        NotificationType.CROP_REMINDER -> Icons.Default.Eco
        NotificationType.KHATA_ALERT -> Icons.Default.AccountBalanceWallet
    }

    val iconColor: Color = when (item.type) {
        NotificationType.LIKE -> Color(0xFFD32F2F)
        NotificationType.COMMENT, NotificationType.REPLY -> Color(0xFF1565C0)
        NotificationType.SHARE -> Color(0xFF2E7D32)
        NotificationType.FOLLOW -> Color(0xFF2E7D32)
        NotificationType.MARKET_INQUIRY -> Color(0xFFE65100)
        NotificationType.ADVISORY -> Color(0xFFF57F17)
        NotificationType.CROP_REMINDER -> Color(0xFF2E7D32)
        NotificationType.KHATA_ALERT -> Color(0xFF00695C)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .testTag("notif_item_${item.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (!item.isRead) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = displayMessage,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.timestamp,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = when (item.category.uppercase()) {
                                "MARKET" -> Strings.tabMarket(appLanguage)
                                "CROP" -> if (isUrdu) "فصل پلانر" else if (isPashto) "فصل پلان" else "Crop Planner"
                                "KHATA" -> if (isUrdu) "کھاتہ" else if (isPashto) "حساب" else "Farm Ledger"
                                "SYSTEM" -> if (isUrdu) "سسٹم" else if (isPashto) "غونډال" else "System"
                                else -> Strings.tabCommunity(appLanguage)
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (!item.isRead) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("delete_notif_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = if (isUrdu) "حذف کریں" else if (isPashto) "پاکول" else "Delete alert",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
