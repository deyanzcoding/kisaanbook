package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppLanguage
import com.example.model.MarketplaceListing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketplaceScreen(
    listings: List<MarketplaceListing>,
    appLanguage: AppLanguage = AppLanguage.URDU,
    isLoggedIn: Boolean = false,
    resolvedPhones: Map<String, String> = emptyMap(),
    onRequireAuth: () -> Unit = {},
    onCreateListingClick: () -> Unit,
    onContactSellerClick: (MarketplaceListing) -> Unit,
    modifier: Modifier = Modifier
) {
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All Categories") }

    val categories = listOf(
        "All Categories" to if (isUrdu) "تمام اشیاء" else if (isPashto) "ټول توکي" else "All Categories",
        "Machinery Service" to if (isUrdu) "مشینری سروس (فی گھنٹہ)" else if (isPashto) "د ماشینري خدمت (ساعت)" else "Machinery Service (Hr)",
        "Machinery" to if (isUrdu) "مشینری خرید و فروخت" else if (isPashto) "ماشینري" else "Machinery",
        "Seeds" to if (isUrdu) "بیج" else if (isPashto) "تخمونه" else "Seeds",
        "Fertilizers" to if (isUrdu) "کھاد" else if (isPashto) "سرې" else "Fertilizers",
        "Pesticides" to if (isUrdu) "ادویات" else if (isPashto) "درمل" else "Pesticides",
        "Tools" to if (isUrdu) "اوزار" else if (isPashto) "وسایل" else "Tools",
        "Produce" to if (isUrdu) "فصل پیداوار" else if (isPashto) "حاصلات" else "Produce"
    )

    val filteredListings = remember(listings, searchQuery, selectedCategory) {
        listings.filter { item ->
            val matchesCategory = when (selectedCategory) {
                "All Categories" -> true
                "Machinery" -> item.category.equals("Machinery", ignoreCase = true) ||
                        item.category.equals("Tractor & Machinery", ignoreCase = true)
                "Machinery Service" -> item.category.equals("Machinery Service", ignoreCase = true) ||
                        item.category.equals("Services", ignoreCase = true) ||
                        item.isServicePerHour
                else -> item.category.equals(selectedCategory, ignoreCase = true)
            }
            val matchesSearch = if (searchQuery.isBlank()) true else {
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.sellerName.contains(searchQuery, ignoreCase = true) ||
                item.sellerDistrict.contains(searchQuery, ignoreCase = true) ||
                item.description.contains(searchQuery, ignoreCase = true) ||
                (item.serviceMachineType?.contains(searchQuery, ignoreCase = true) == true)
            }
            matchesCategory && matchesSearch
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
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = if (isUrdu) "کسان منڈی" else if (isPashto) "د بزګرانو منډۍ" else "Kisaan Marketplace",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isUrdu) "بیج، کھاد، مشینری اور فی گھنٹہ سروس"
                            else if (isPashto) "تخمونه، سرې، ماشینري او د ساعت خدمتونه"
                            else "Seeds, Machinery & Hourly Farm Services",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onCreateListingClick,
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("sell_listing_button")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isUrdu) "فروخت / کرایہ" else if (isPashto) "خرڅلاو / کرایه" else "Sell / Rent",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = if (isUrdu) "بیج، ٹریکٹر، کھاد یا اوزار تلاش کریں..."
                            else if (isPashto) "تخم، ټراکټور، سره یا وسایل ولټوئ..."
                            else "Search seeds, tractors, fertilizers, tools...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(24.dp),
                    singleLine = true
                )

                // Category Chips
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { (key, label) ->
                        val isSelected = key == selectedCategory
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = key },
                            label = {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            }
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Safety banner
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFE8F5E9),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isUrdu) "کسان سے کسان براہ راست منڈی: تصدیق شدہ مقامی ڈیلرز اور مشینری مالکان۔"
                            else if (isPashto) "له بزګر څخه بزګر ته مخامخ منډۍ: باوري سیمه ییز پلورونکي."
                            else "Direct Farmer-to-Farmer Marketplace: Verified local suppliers and machinery owners.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (filteredListings.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.ShoppingBag,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isUrdu) "اس زمرے میں کوئی اشتہار نہیں ملا"
                                else if (isPashto) "په دې برخه کې کوم اعلان ونه موندل شو"
                                else "No listings found in '$selectedCategory'",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isUrdu) "اپنی زرعی اشیاء یا مشینری پیش کرنے کے لیے اوپر بٹن دبائیں۔"
                                else if (isPashto) "د خپلو توکو یا ماشینري اعلان لپاره پورته تڼۍ کېکاږئ."
                                else "Have agricultural products or machinery to offer? Tap 'Sell / Rent'!",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredListings, key = { it.id }) { listing ->
                    ListingCard(
                        listing = listing,
                        appLanguage = appLanguage,
                        isLoggedIn = isLoggedIn,
                        resolvedPhone = resolvedPhones[listing.id],
                        onRequireAuth = onRequireAuth,
                        onContactClick = { onContactSellerClick(listing) }
                    )
                }
            }
        }
    }
}

@Composable
fun ListingCard(
    listing: MarketplaceListing,
    appLanguage: AppLanguage = AppLanguage.URDU,
    isLoggedIn: Boolean = false,
    resolvedPhone: String? = null,
    onRequireAuth: () -> Unit = {},
    onContactClick: () -> Unit
) {
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("listing_card_${listing.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (listing.imageRes != null) {
                Image(
                    painter = painterResource(id = listing.imageRes),
                    contentDescription = listing.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (listing.isServicePerHour) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = if (listing.isServicePerHour) {
                                listing.serviceMachineType ?: if (isUrdu) "مشینری سروس" else if (isPashto) "د ماشینري خدمت" else "Hourly Service"
                            } else {
                                listing.category
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (listing.isServicePerHour) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Text(
                        text = if (listing.isServicePerHour || listing.unit.equals("Hour", ignoreCase = true)) {
                            "Rs. ${listing.price} / " + if (isUrdu) "گھنٹہ" else if (isPashto) "ساعت" else "Hr"
                        } else {
                            "Rs. ${listing.price} / ${listing.unit}"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = listing.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = listing.description,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Seller Details Card
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = listing.sellerName,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (listing.isVerifiedSeller) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = listing.sellerDistrict,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Text(
                            text = listing.sellerBio,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Action Buttons: Auth-gated Direct Call, WhatsApp & Full Contact Details
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    val visiblePhone = if (isLoggedIn) {
                        resolvedPhone?.takeIf { it.isNotBlank() } ?: listing.sellerPhone.takeIf { it.isNotBlank() }
                    } else {
                        null
                    }

                    if (!isLoggedIn) {
                        Button(
                            onClick = onRequireAuth,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1.7f)
                                .heightIn(min = 40.dp)
                                .testTag("listing_signin_contact_${listing.id}")
                        ) {
                            Icon(imageVector = Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isUrdu) "رابطے کے لیے سائن ان"
                                else if (isPashto) "اړیکې لپاره ننوځئ"
                                else "Sign in to Contact",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                if (visiblePhone.isNullOrBlank()) {
                                    onContactClick()
                                } else {
                                    val cleanNumber = visiblePhone.replace(Regex("[^0-9+]"), "")
                                    val dialIntent = android.content.Intent(android.content.Intent.ACTION_DIAL, android.net.Uri.parse("tel:$cleanNumber"))
                                    context.startActivity(dialIntent)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isUrdu) "کال" else if (isPashto) "اړیکه" else "Call",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = {
                                if (visiblePhone.isNullOrBlank()) {
                                    onContactClick()
                                } else {
                                    val cleanNumber = visiblePhone.replace(Regex("[^0-9]"), "")
                                    val formattedNumber = if (cleanNumber.startsWith("0")) "92" + cleanNumber.substring(1) else cleanNumber
                                    val text = android.net.Uri.encode("السلام علیکم، میں نے کسان بک پر آپ کا اشتہار برائے ${listing.title} دیکھا ہے۔")
                                    val waIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://wa.me/$formattedNumber?text=$text"))
                                    context.startActivity(waIntent)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(15.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isUrdu) "واٹس ایپ" else if (isPashto) "واټساپ" else "WhatsApp",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onContactClick,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                    ) {
                        Text(
                            text = if (isUrdu) "تفصیلات" else if (isPashto) "تفصیل" else "Details",
                            fontSize = 12.sp,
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
