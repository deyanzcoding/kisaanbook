package com.example.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.SampleData
import com.example.data.model.KisaanRole
import com.example.data.model.UserProfile
import com.example.data.model.UserProfileUpdate
import com.example.localization.AppLanguage
import com.example.localization.Strings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSetupScreen(
    initialProfile: UserProfile,
    appLanguage: AppLanguage,
    saveState: ProfileSaveState,
    onSubmit: (UserProfileUpdate) -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO

    var name by remember(initialProfile.uid) { mutableStateOf(initialProfile.name) }
    var selectedRole by remember(initialProfile.uid) { mutableStateOf(initialProfile.resolvedRole) }
    var province by remember(initialProfile.uid) {
        mutableStateOf(initialProfile.province.ifBlank { UserProfile.pakistaniProvinces.first() })
    }
    var provinceExpanded by remember { mutableStateOf(false) }
    var district by remember(initialProfile.uid) { mutableStateOf(initialProfile.district) }
    var village by remember(initialProfile.uid) { mutableStateOf(initialProfile.village) }
    var cropsInput by remember(initialProfile.uid) {
        mutableStateOf(initialProfile.mainCrops.joinToString(", "))
    }
    var experienceInput by remember(initialProfile.uid) {
        mutableStateOf(if (initialProfile.experienceYears > 0) initialProfile.experienceYears.toString() else "")
    }
    var bio by remember(initialProfile.uid) { mutableStateOf(initialProfile.bio) }

    val isSaving = saveState is ProfileSaveState.Saving
    val isFormValid = name.isNotBlank() &&
        province.isNotBlank() &&
        district.isNotBlank() &&
        village.isNotBlank()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = Strings.completeProfileTitle(appLanguage),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isUrdu) "کسان بُک میں اپنا زرعی تعارف مکمل کریں"
                            else if (isPashto) "په کِسان بُک کې خپل کرنیز پروفایل بشپړ کړئ"
                            else "Step 1 of 1 — Personalize your Kisaan Book profile",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onSignOutClick,
                        enabled = !isSaving,
                        modifier = Modifier.testTag("setup_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Logout,
                            contentDescription = Strings.logout(appLanguage)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Google Account Linked Banner (shows pre-filled Google photo & email without re-asking)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            if (initialProfile.profileImageUrl.isNotBlank()) {
                                AsyncImage(
                                    model = initialProfile.profileImageUrl,
                                    contentDescription = initialProfile.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Text(
                                    text = initialProfile.name.take(2).uppercase().ifBlank { "KB" },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = initialProfile.name.ifBlank { "Google Account" },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "Google Verified",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (initialProfile.email.isNotBlank()) {
                                Text(
                                    text = initialProfile.email,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Error Banner if save failed
                if (saveState is ProfileSaveState.Error) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = saveState.message,
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Display Name (pre-populated from Google, editable)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(Strings.farmerName(appLanguage)) },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_name_input")
                )

                // Role Selector (Farmer, Agriculture Student, Agricultural Expert, Dealer — never Admin)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = Strings.selectRole(appLanguage),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val roles = KisaanRole.entries
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        roles.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { roleOption ->
                                    RoleChoiceCard(
                                        role = roleOption,
                                        icon = roleIcon(roleOption),
                                        label = roleOption.localizedLabel(appLanguage),
                                        selected = selectedRole == roleOption,
                                        onClick = { selectedRole = roleOption },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("setup_role_${roleOption.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }

                // Province Dropdown
                ExposedDropdownMenuBox(
                    expanded = provinceExpanded,
                    onExpandedChange = { provinceExpanded = !provinceExpanded }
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
                            .testTag("setup_province_dropdown")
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

                // District Input + Quick Suggestions
                OutlinedTextField(
                    value = district,
                    onValueChange = { district = it },
                    label = { Text(Strings.districtLabel(appLanguage)) },
                    placeholder = { Text("e.g. Mardan, Multan, Faisalabad") },
                    leadingIcon = { Icon(Icons.Default.LocationCity, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_district_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SampleData.pakistaniDistricts.take(10)) { quickDistrict ->
                        FilterChip(
                            selected = district.equals(quickDistrict, ignoreCase = true),
                            onClick = { district = quickDistrict },
                            label = {
                                Text(
                                    text = quickDistrict,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }

                // Village / Tehsil Input
                OutlinedTextField(
                    value = village,
                    onValueChange = { village = it },
                    label = { Text(Strings.villageLabel(appLanguage)) },
                    placeholder = {
                        Text(
                            if (isUrdu) "گاؤں یا تحصیل کا نام"
                            else if (isPashto) "د کلي یا تحصیل نوم"
                            else "e.g. Takht Bhai, Chak 45"
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_village_input")
                )

                // Optional Main Crops
                OutlinedTextField(
                    value = cropsInput,
                    onValueChange = { cropsInput = it },
                    label = {
                        Text(
                            "${Strings.mainCrops(appLanguage)} (${Strings.optionalLabel(appLanguage)})"
                        )
                    },
                    placeholder = { Text("Wheat, Maize, Sugarcane") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_crops_input")
                )

                // Optional Experience & Bio
                OutlinedTextField(
                    value = experienceInput,
                    onValueChange = { value ->
                        if (value.all { it.isDigit() } && value.length <= 2) {
                            experienceInput = value
                        }
                    },
                    label = {
                        Text(
                            if (isUrdu) "تجربہ (سال - اختیاری)"
                            else if (isPashto) "تجربه (کاله - اختیاري)"
                            else "Experience Years (Optional)"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 500) bio = it },
                    label = {
                        Text(
                            if (isUrdu) "مختصر تعارف (اختیاری)"
                            else if (isPashto) "لنډه پېژندنه (اختیاري)"
                            else "Short Bio (Optional)"
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 90.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = {
                        val crops = cropsInput.split(",")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .take(15)
                        val years = experienceInput.toIntOrNull()?.coerceIn(0, 100) ?: 0
                        onSubmit(
                            UserProfileUpdate(
                                name = name.trim(),
                                role = selectedRole,
                                province = province.trim(),
                                district = district.trim(),
                                village = village.trim(),
                                mainCrops = crops,
                                experienceYears = years,
                                bio = bio.trim(),
                                profileImageUrl = initialProfile.profileImageUrl
                            )
                        )
                    },
                    enabled = isFormValid && !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("profile_setup_save_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Text(
                        text = Strings.saveAndContinue(appLanguage),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun RoleChoiceCard(
    role: KisaanRole,
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun roleIcon(role: KisaanRole): ImageVector = when (role) {
    KisaanRole.FARMER -> Icons.Default.Agriculture
    KisaanRole.STUDENT -> Icons.Default.School
    KisaanRole.EXPERT -> Icons.Default.Science
    KisaanRole.DEALER -> Icons.Default.Storefront
}
