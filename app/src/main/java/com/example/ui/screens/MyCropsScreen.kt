package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppLanguage
import com.example.model.FarmCrop
import com.example.model.Farmer
import com.example.model.NutrientItem
import com.example.ui.components.AddNutrientDialog
import com.example.ui.components.UndoBanner
import com.example.viewmodel.DeletedCropUndo
import com.example.viewmodel.DeletedNutrientUndo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyCropsScreen(
    crops: List<FarmCrop>,
    dealers: List<Farmer> = emptyList(),
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    cropUndoState: DeletedCropUndo? = null,
    nutrientUndoState: DeletedNutrientUndo? = null,
    onAddCropClick: () -> Unit,
    onDeleteCrop: (String) -> Unit = {},
    onUndoDeleteCrop: () -> Unit = {},
    onDismissCropUndo: () -> Unit = {},
    onToggleNutrientCompleted: (cropId: String, nutrientId: String) -> Unit = { _, _ -> },
    onAddNutrient: (cropId: String, NutrientItem) -> Unit = { _, _ -> },
    onDeleteNutrient: (cropId: String, nutrientId: String) -> Unit = { _, _ -> },
    onUndoDeleteNutrient: () -> Unit = {},
    onDismissNutrientUndo: () -> Unit = {},
    onBackClick: () -> Unit,
    onContactDealer: (Farmer) -> Unit = {}
) {
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO

    var selectedCropId by remember { mutableStateOf(crops.firstOrNull()?.id) }
    var previousCropIds by remember { mutableStateOf(crops.map { it.id }) }
    var showAddNutrientDialogForCrop by remember { mutableStateOf<FarmCrop?>(null) }

    LaunchedEffect(crops) {
        val currentIds = crops.map { it.id }
        val newlyAddedId = currentIds.firstOrNull { it !in previousCropIds }
        if (newlyAddedId != null) {
            selectedCropId = newlyAddedId
        } else if (selectedCropId == null || crops.none { it.id == selectedCropId }) {
            selectedCropId = crops.firstOrNull()?.id
        }
        previousCropIds = currentIds
    }

    val selectedCrop = remember(selectedCropId, crops) {
        crops.find { it.id == selectedCropId } ?: crops.firstOrNull()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isUrdu) "فصل پلانر" else if (isPashto) "د فصلونو پلان" else "Crop Planner",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isUrdu) "فصلوں کی دیکھ بھال، کھاد اور ادویات کا شیڈول"
                            else if (isPashto) "د فصلونو پالنه، سرې او درملو مهالوېش"
                            else "Crop care, nutrients & spray schedule",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isUrdu) "واپس" else if (isPashto) "شاته" else "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onAddCropClick, modifier = Modifier.testTag("add_crop_appbar_button")) {
                        Icon(
                            imageVector = Icons.Default.AddCircle,
                            contentDescription = if (isUrdu) "نئی فصل" else if (isPashto) "نوی فصل" else "Add Crop",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddCropClick,
                icon = { Icon(Icons.Default.Add, null) },
                text = {
                    Text(
                        text = if (isUrdu) "نئی فصل" else if (isPashto) "نوی فصل" else "Add Crop",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_crop_fab")
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (crops.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Spa, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (isUrdu) "ابھی کوئی فصل شامل نہیں کی گئی" else if (isPashto) "تر اوسه کوم فصل نه دی زیات شوی" else "No crops added yet",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isUrdu) "موسمی مشورے، کھاد کی مقدار اور سپرے کے اوقات جاننے کے لیے اپنی پہلی فصل درج کریں۔"
                            else if (isPashto) "د هوا مشورو، سرې اندازې او سپری وختونو لپاره خپل لومړی فصل ثبت کړئ."
                            else "Add your first crop to track nutrients, growth progress, and spray schedules.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = onAddCropClick, modifier = Modifier.height(48.dp)) {
                            Icon(Icons.Default.Add, null)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isUrdu) "فصل بنائیں" else if (isPashto) "فصل جوړ کړئ" else "Create Crop",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(crops, key = { it.id }) { crop ->
                            val isSelected = crop.id == selectedCrop?.id
                            val chipCropTitle = if (isUrdu || isPashto) crop.cropNameUrdu.ifBlank { crop.cropName } else crop.cropName
                            val areaUnit = if (isUrdu) "ایکڑ" else if (isPashto) "جریبه" else "Ac"
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedCropId = crop.id },
                                label = {
                                    Text(
                                        text = "$chipCropTitle (${crop.areaAcres} $areaUnit)",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = { Icon(Icons.Default.Eco, null, Modifier.size(15.dp)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                    selectedCrop?.let { crop ->
                        val displayCropName = if (isUrdu || isPashto) crop.cropNameUrdu.ifBlank { crop.cropName } else crop.cropName
                        val animatedNutrientProgress by animateFloatAsState(
                            targetValue = crop.nutrientCompletionProgress,
                            label = "nutrient_progress"
                        )
                        val nutrientPercent = (crop.nutrientCompletionProgress * 100).toInt()

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Card 1: Overview & Delete Crop
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = displayCropName,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 18.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (isUrdu) "قسم: ${crop.variety} • ${crop.areaAcres} ایکڑ"
                                                else if (isPashto) "ډول: ${crop.variety} • ${crop.areaAcres} جریبه"
                                                else "Variety: ${crop.variety} • ${crop.areaAcres} Acres",
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = if (isUrdu || isPashto) crop.currentStageUrdu.ifBlank { crop.currentStage } else crop.currentStage,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { onDeleteCrop(crop.id) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("delete_crop_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = if (isUrdu) "فصل حذف کریں" else if (isPashto) "فصل پاک کړئ" else "Delete crop",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }

                                    // Growth Progress Bar
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isUrdu) "نشوونما: دن ${crop.daysElapsed} از ${crop.durationDays}"
                                                else if (isPashto) "وده: ورځ ${crop.daysElapsed} له ${crop.durationDays}"
                                                else "Growth: Day ${crop.daysElapsed} of ${crop.durationDays}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = if (isUrdu) "${crop.remainingDays} دن باقی"
                                                else if (isPashto) "${crop.remainingDays} ورځې پاتې"
                                                else "${crop.remainingDays} days left",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }

                                        LinearProgressIndicator(
                                            progress = { crop.progressPercent },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(4.dp)),
                                            color = MaterialTheme.colorScheme.primary,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (isUrdu) "مقام: ${crop.district}، ${crop.province}"
                                            else if (isPashto) "ځای: ${crop.district}، ${crop.province}"
                                            else "Location: ${crop.district}, ${crop.province}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (isUrdu) "متوقع پیداوار: ${crop.estimatedYield}"
                                            else if (isPashto) "اټکل حاصل: ${crop.estimatedYield}"
                                            else "Est. Yield: ${crop.estimatedYield}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            // Card 2: Nutrient & Mineral Requirements + Completion Bar + Checkable Minerals
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Science, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = if (isUrdu) "کھاد اور منرلز کی تکمیل"
                                                else if (isPashto) "د سرې او منرالونو پوره کول"
                                                else "Nutrients & Minerals",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        FilledTonalButton(
                                            onClick = { showAddNutrientDialogForCrop = crop },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .heightIn(min = 40.dp)
                                                .testTag("add_nutrient_button")
                                        ) {
                                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (isUrdu) "منرل شامل کریں" else if (isPashto) "منرال زیات کړئ" else "Add Mineral",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    // Nutrient Completion Bar
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (isUrdu) "${crop.completedNutrientsCount} از ${crop.totalNutrientsCount} مکمل"
                                                    else if (isPashto) "${crop.completedNutrientsCount} له ${crop.totalNutrientsCount} بشپړ شوي"
                                                    else "${crop.completedNutrientsCount} of ${crop.totalNutrientsCount} Applied",
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                Text(
                                                    text = "$nutrientPercent%",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            LinearProgressIndicator(
                                                progress = { animatedNutrientProgress },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(10.dp)
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .testTag("nutrient_completion_bar"),
                                                color = if (nutrientPercent == 100) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary,
                                                trackColor = MaterialTheme.colorScheme.surface
                                            )
                                            Text(
                                                text = if (isUrdu) "جب آپ کوئی کھاد یا منرل ڈال لیں تو چیک باکس پر نشان لگائیں"
                                                else if (isPashto) "کله چې کوم منرال یا سره واچوئ نو نښه یې کړئ"
                                                else "Check off each nutrient or mineral as you apply it to track crop nutrition",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                            )
                                        }
                                    }

                                    crop.nutrientsSchedule.forEach { nutrient ->
                                        val nutrientTitle = if (isUrdu || isPashto) nutrient.nameUrdu.ifBlank { nutrient.name } else nutrient.name
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (nutrient.isCompleted) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onToggleNutrientCompleted(crop.id, nutrient.id) }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Checkbox(
                                                    checked = nutrient.isCompleted,
                                                    onCheckedChange = { onToggleNutrientCompleted(crop.id, nutrient.id) },
                                                    modifier = Modifier.testTag("nutrient_checkbox_${nutrient.id}")
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = nutrientTitle,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 13.sp,
                                                            textDecoration = if (nutrient.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                                            color = if (nutrient.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = MaterialTheme.colorScheme.primaryContainer
                                                        ) {
                                                            Text(
                                                                text = nutrient.dosage,
                                                                fontSize = 10.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(
                                                        text = if (isUrdu) "مرحلہ: ${nutrient.stage} • ${nutrient.purpose}"
                                                        else if (isPashto) "پړاو: ${nutrient.stage} • ${nutrient.purpose}"
                                                        else "Stage: ${nutrient.stage} • ${nutrient.purpose}",
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onDeleteNutrient(crop.id, nutrient.id) },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("delete_nutrient_${nutrient.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Delete,
                                                        contentDescription = if (isUrdu) "حذف کریں" else "Delete nutrient",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Card 3: Weather & Field Tips
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Lightbulb, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (isUrdu) "موسم اور کھیت کے مشورے" else if (isPashto) "د هوا او پټي مشورې" else "Weather & Field Advisory Tips",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                    crop.weatherTips.forEach { tip ->
                                        Row(verticalAlignment = Alignment.Top) {
                                            Text("• ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            Text(tip, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                            // Card 4: Medicine & Spray Calendar
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.MedicalServices, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (isUrdu) "زرعی ادویات اور سپرے کیلنڈر" else if (isPashto) "د درملو او سپری مهالوېش" else "Agrochemical & Medicine Calendar",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                    crop.medicineSchedule.forEach { med ->
                                        val medTitle = if (isUrdu || isPashto) med.diseaseOrPestUrdu.ifBlank { med.diseaseOrPest } else med.diseaseOrPest
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = medTitle,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        text = med.timing,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                                Text(
                                                    text = if (isUrdu) "دوائی: ${med.sprayName} • مقدار: ${med.dosage}"
                                                    else if (isPashto) "درمل: ${med.sprayName} • اندازه: ${med.dosage}"
                                                    else "Spray: ${med.sprayName} • Dosage: ${med.dosage}",
                                                    fontSize = 12.sp
                                                )
                                                val dealer = dealers.firstOrNull()
                                                if (dealer != null) {
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                                        TextButton(onClick = { onContactDealer(dealer) }) {
                                                            Icon(Icons.Default.Storefront, null, modifier = Modifier.size(14.dp))
                                                            Spacer(Modifier.width(4.dp))
                                                            Text(
                                                                text = if (isUrdu) "${dealer.name} سے رابطہ کریں"
                                                                else if (isPashto) "له ${dealer.name} سره اړیکه"
                                                                else "Dealer: ${dealer.name}",
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1,
                                                                softWrap = false
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(76.dp))
                        }
                    }
                }
            }

            // 5-second Undo Banner (Crop or Nutrient deletion)
            val undoLabel = if (isUrdu) "واپس لائیں" else if (isPashto) "بیرته راوړل" else "UNDO"
            val activeUndoKey: Any? = nutrientUndoState?.let { "nut_${it.nutrient.id}" } ?: cropUndoState?.let { "crop_${it.crop.id}" }
            val activeUndoMsg = when {
                nutrientUndoState != null -> {
                    val name = if (isUrdu || isPashto) nutrientUndoState.nutrient.nameUrdu else nutrientUndoState.nutrient.name
                    if (isUrdu) "$name حذف کر دیا گیا" else if (isPashto) "$name پاک شو" else "$name removed"
                }
                cropUndoState != null -> {
                    val name = if (isUrdu || isPashto) cropUndoState.crop.cropNameUrdu else cropUndoState.crop.cropName
                    if (isUrdu) "$name فصل حذف کر دی گئی" else if (isPashto) "$name فصل پاک شو" else "$name deleted from Crop Planner"
                }
                else -> ""
            }

            UndoBanner(
                visible = activeUndoKey != null,
                undoKey = activeUndoKey,
                message = activeUndoMsg,
                undoLabel = undoLabel,
                onUndo = {
                    if (nutrientUndoState != null) onUndoDeleteNutrient() else onUndoDeleteCrop()
                },
                onDismiss = {
                    if (nutrientUndoState != null) onDismissNutrientUndo() else onDismissCropUndo()
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 72.dp)
            )
        }
    }

    showAddNutrientDialogForCrop?.let { crop ->
        AddNutrientDialog(
            cropName = if (isUrdu || isPashto) crop.cropNameUrdu else crop.cropName,
            appLanguage = appLanguage,
            onDismiss = { showAddNutrientDialogForCrop = null },
            onAddNutrient = { item ->
                onAddNutrient(crop.id, item)
                showAddNutrientDialogForCrop = null
            }
        )
    }
}
