package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
import com.example.localization.AppLanguage
import com.example.model.MarketplaceListing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactSellerSheet(
    listing: MarketplaceListing,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    isLoggedIn: Boolean = false,
    resolvedPhone: String? = null,
    isLoadingPhone: Boolean = false,
    onRequireAuth: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO
    val visiblePhone = if (isLoggedIn) {
        resolvedPhone?.takeIf { it.isNotBlank() } ?: listing.sellerPhone.takeIf { it.isNotBlank() }
    } else {
        null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isUrdu) "ڈیلر / فروخت کنندہ سے رابطہ"
                    else if (isPashto) "له پلورونکي / دوکاندار سره اړیکه"
                    else "Contact Seller / Service Provider",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (isUrdu) "بند کریں" else if (isPashto) "بندول" else "Close"
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // Listing summary card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (listing.imageRes != null) {
                    Image(
                        painter = painterResource(id = listing.imageRes),
                        contentDescription = listing.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = listing.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2
                    )
                    val unitText = if (listing.isServicePerHour) {
                        if (isUrdu) "فی گھنٹہ" else if (isPashto) "فی ساعت" else "Per Hour"
                    } else {
                        listing.unit
                    }
                    Text(
                        text = "Rs. ${listing.price} / $unitText",
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 14.sp
                    )
                    if (!listing.serviceMachineType.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = listing.serviceMachineType,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else if (listing.machineryDetails != null) {
                        Text(
                            text = "${listing.machineryDetails.horsepower} • ${listing.machineryDetails.makeModelYear}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Seller Info Card with Location & Bio
            Text(
                text = if (isUrdu) "ڈیلر و دکان کی تفصیلات"
                else if (isPashto) "د پلورونکي او دوکان معلومات"
                else "Seller & Shop Details",
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = listing.sellerName.take(2).uppercase(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = listing.sellerName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                if (listing.isVerifiedSeller) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = "Verified Seller",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = listing.sellerDistrict,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Seller Bio
                    Text(
                        text = listing.sellerBio,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )

                    val phoneLabel = if (isUrdu) "فون نمبر:" else if (isPashto) "د تلیفون شمېره:" else "Phone:"
                    if (!isLoggedIn) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isUrdu) "فون نمبر دیکھنے اور رابطہ کرنے کے لیے سائن ان کریں"
                                    else if (isPashto) "د تلیفون شمېرې لیدلو لپاره ننوځئ"
                                    else "Sign in to view seller phone number and contact directly.",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else if (isLoadingPhone && visiblePhone == null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Text(
                                text = if (isUrdu) "رابطہ نمبر لوڈ ہو رہا ہے..."
                                else if (isPashto) "د اړیکې شمېره لوډ کیږي..."
                                else "Loading seller phone number...",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (!visiblePhone.isNullOrBlank()) {
                        Text(
                            text = "$phoneLabel $visiblePhone",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("seller_phone_text")
                        )
                    } else {
                        Text(
                            text = if (isUrdu) "فون نمبر دستیاب نہیں ہے۔"
                            else if (isPashto) "د تلیفون شمېره نشته."
                            else "Seller phone number is not available.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (!isLoggedIn) {
                Button(
                    onClick = {
                        onDismiss()
                        onRequireAuth()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("signin_to_contact_seller_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isUrdu) "رابطہ کے لیے سائن ان کریں"
                        else if (isPashto) "د اړیکې لپاره ننوځئ"
                        else "Sign In to Contact Seller",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                // Action Buttons: Real Direct Call & Direct WhatsApp
                val hasPhone = !visiblePhone.isNullOrBlank()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Direct Phone Call
                    Button(
                        onClick = {
                            val phone = visiblePhone ?: return@Button
                            try {
                                val cleanNumber = phone.replace(Regex("[^0-9+]"), "")
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanNumber"))
                                context.startActivity(dialIntent)
                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    if (isUrdu) "کال شروع کرنے میں مسئلہ" else "Unable to start call",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        enabled = hasPhone,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("call_seller_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(imageVector = Icons.Default.Call, contentDescription = "Call")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isUrdu) "براہِ راست کال" else if (isPashto) "مستقیم زنګ" else "Direct Call",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Direct WhatsApp Message
                    Button(
                        onClick = {
                            val phone = visiblePhone ?: return@Button
                            try {
                                val cleanNumber = phone.replace(Regex("[^0-9]"), "")
                                val formattedNumber = if (cleanNumber.startsWith("0")) "92" + cleanNumber.substring(1) else cleanNumber
                                val msg = if (isUrdu) {
                                    "السلام علیکم، میں نے کسان بک پر آپ کا اشتہار دیکھا برائے: ${listing.title}۔ کیا یہ ابھی دستیاب ہے؟"
                                } else {
                                    "Assalam-o-Alaikum, I saw your listing on Kisaan Book for ${listing.title}. Is it available?"
                                }
                                val text = Uri.encode(msg)
                                val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$formattedNumber?text=$text"))
                                context.startActivity(waIntent)
                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    if (isUrdu) "واٹس ایپ کھولنے میں مسئلہ" else "Unable to open WhatsApp",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        enabled = hasPhone,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("whatsapp_seller_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
                    ) {
                        Icon(imageVector = Icons.Default.Chat, contentDescription = "WhatsApp")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isUrdu) "واٹس ایپ" else if (isPashto) "واټساپ" else "WhatsApp",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Safety notice
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isUrdu) "سامان وصول کرنے اور تسلی کرنے کے بعد رقم ادا کریں۔"
                    else if (isPashto) "د مال له کتلو او ډاډ وروسته پیسې ورکړئ."
                    else "Verify the machinery or goods in person before making full payment.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
