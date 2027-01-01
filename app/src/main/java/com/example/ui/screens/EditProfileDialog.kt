package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.SampleData
import com.example.data.model.KisaanRole
import com.example.data.model.UserProfile
import com.example.data.model.UserProfileUpdate
import com.example.localization.AppLanguage
import com.example.localization.Strings
import com.example.model.Farmer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileDialog(
    farmer: Farmer,
    userProfile: UserProfile? = null,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    isSaving: Boolean = false,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSave: (UserProfileUpdate) -> Unit
) {
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO

    var name by remember { mutableStateOf(userProfile?.name?.ifBlank { farmer.name } ?: farmer.name) }
    var selectedRole by remember {
        mutableStateOf(userProfile?.resolvedRole ?: KisaanRole.fromUserType(farmer.userType))
    }
    var province by remember {
        mutableStateOf(
            userProfile?.province?.ifBlank { UserProfile.pakistaniProvinces.first() }
                ?: UserProfile.pakistaniProvinces.first()
        )
    }
    var provinceExpanded by remember { mutableStateOf(false) }
    var district by remember {
        mutableStateOf(
            userProfile?.district?.ifBlank {
                farmer.district.split(",").firstOrNull()?.trim().orEmpty()
            } ?: farmer.district.split(",").firstOrNull()?.trim().orEmpty()
        )
    }
    var village by remember { mutableStateOf(userProfile?.village.orEmpty()) }
    var crops by remember {
        mutableStateOf(
            (userProfile?.mainCrops?.takeIf { it.isNotEmpty() } ?: farmer.mainCrops).joinToString(", ")
        )
    }
    var experienceYearsInput by remember {
        mutableStateOf((userProfile?.experienceYears ?: farmer.experienceYears).toString())
    }
    var bio by remember { mutableStateOf(userProfile?.bio?.ifBlank { farmer.bio } ?: farmer.bio) }
    var avatarUri by remember {
        mutableStateOf(userProfile?.profileImageUrl?.takeIf { it.isNotBlank() } ?: farmer.avatarUri)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            avatarUri = uri.toString()
        }
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.90f)
                .clip(RoundedCornerShape(20.dp)),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = Strings.editProfile(appLanguage),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, enabled = !isSaving) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable(enabled = !isSaving) {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (!avatarUri.isNullOrBlank()) {
                            AsyncImage(
                                model = avatarUri,
                                contentDescription = "Selected Profile Photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            Text(
                                text = farmer.avatarInitials,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 26.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("choose_profile_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isUrdu) "گیلری سے تصویر منتخب کریں"
                            else if (isPashto) "له ګالري انځور وټاکئ"
                            else "Choose Photo from Gallery",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!saveError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = saveError,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(Strings.farmerName(appLanguage)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    // Role Selector (Farmer, Agriculture Student, Agricultural Expert, Dealer)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = Strings.selectRole(appLanguage),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        KisaanRole.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { roleOption ->
                                    FilterChip(
                                        selected = selectedRole == roleOption,
                                        onClick = { selectedRole = roleOption },
                                        label = {
                                            Text(
                                                text = roleOption.localizedLabel(appLanguage),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Province Selector
                    ExposedDropdownMenuBox(
                        expanded = provinceExpanded,
                        onExpandedChange = { provinceExpanded = !provinceExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = province,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(Strings.provinceLabel(appLanguage)) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = provinceExpanded)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = provinceExpanded,
                            onDismissRequest = { provinceExpanded = false }
                        ) {
                            UserProfile.pakistaniProvinces.forEach { item ->
                                DropdownMenuItem(
                                    text = { Text(item) },
                                    onClick = {
                                        province = item
                                        provinceExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = district,
                        onValueChange = { district = it },
                        label = { Text(Strings.districtLabel(appLanguage)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(SampleData.pakistaniDistricts.take(8)) { dist ->
                            FilterChip(
                                selected = district.equals(dist, ignoreCase = true),
                                onClick = { district = dist },
                                label = {
                                    Text(
                                        text = dist,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = village,
                        onValueChange = { village = it },
                        label = { Text(Strings.villageLabel(appLanguage)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = crops,
                        onValueChange = { crops = it },
                        label = { Text(Strings.mainCrops(appLanguage)) },
                        placeholder = { Text("Wheat, Maize, Sugarcane") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = experienceYearsInput,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() } && input.length <= 2) {
                                experienceYearsInput = input
                            }
                        },
                        label = {
                            Text(
                                if (isUrdu) "تجربہ (سال)"
                                else if (isPashto) "تجربه (کاله)"
                                else "Experience Years"
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = bio,
                        onValueChange = { if (it.length <= 500) bio = it },
                        label = {
                            Text(
                                if (isUrdu) "مختصر تعارف اور تجربہ"
                                else if (isPashto) "لنډه پېژندنه او تجربه"
                                else "Short Bio & Experience"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 100.dp),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        val cropsList = crops.split(",")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .take(15)
                        val exp = experienceYearsInput.toIntOrNull()?.coerceIn(0, 100) ?: 0
                        onSave(
                            UserProfileUpdate(
                                name = name.trim(),
                                role = selectedRole,
                                province = province.trim(),
                                district = district.trim(),
                                village = village.trim(),
                                mainCrops = cropsList,
                                experienceYears = exp,
                                bio = bio.trim(),
                                profileImageUrl = avatarUri.orEmpty()
                            )
                        )
                    },
                    enabled = name.isNotBlank() && province.isNotBlank() && district.isNotBlank() && !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("save_profile_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = if (isUrdu) "تبدیلیاں محفوظ کریں" else if (isPashto) "بدلونونه خوندي کړئ" else "Save Changes",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
