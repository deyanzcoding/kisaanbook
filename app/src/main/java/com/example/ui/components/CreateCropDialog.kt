package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.localization.AppLanguage
import com.example.model.FarmCrop
import com.example.model.MedicineItem
import com.example.model.NutrientItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateCropDialog(
    userDistrict: String,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onDismiss: () -> Unit,
    onCropCreated: (FarmCrop) -> Unit
) {
    val context = LocalContext.current
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO

    var cropNameInput by remember { mutableStateOf("Wheat") }
    var varietyInput by remember { mutableStateOf("Fakhr-e-Bhakkar") }
    var areaInput by remember { mutableStateOf("4.0") }
    var durationInput by remember { mutableStateOf("150") }
    var selectedSoil by remember { mutableStateOf("Loam") }
    var districtInput by remember { mutableStateOf(userDistrict.split(",").firstOrNull()?.trim() ?: "Mardan") }

    data class CropPreset(
        val en: String,
        val ur: String,
        val ps: String,
        val defaultVariety: String,
        val defaultDuration: Int
    )

    val cropPresets = remember {
        listOf(
            CropPreset("Wheat", "گندم", "غنم", "Fakhr-e-Bhakkar", 150),
            CropPreset("Maize", "مکئی", "جوار", "Pioneer P1429", 110),
            CropPreset("Cotton", "کپاس", "پنبه", "CKC-01", 180),
            CropPreset("Rice", "چاول", "وريجې", "Super Basmati 515", 125),
            CropPreset("Sugarcane", "کماد", "ګني", "CPF-250", 300),
            CropPreset("Potato", "آلو", "کچالو", "Mozika", 105),
            CropPreset("Tomato", "ٹماٹر", "رومی بانجان", "Rio Grande", 100),
            CropPreset("Onion", "پیاز", "پیاز", "Phulkara", 135),
            CropPreset("Mustard", "سرسوں", "شړشم", "Super Canola", 135),
            CropPreset("Peas", "مٹر", "مټر", "Climax Improved", 95)
        )
    }

    val soilOptions = listOf(
        "Loam" to (if (isUrdu) "زرخیز میرا مٹی" else if (isPashto) "نرمه زرخېزه خاوره" else "Fertile Loam"),
        "Clay Loam" to (if (isUrdu) "بھاری پکی مٹی" else if (isPashto) "سخته خټینه خاوره" else "Clay Loam"),
        "Sandy Loam" to (if (isUrdu) "ہلکی ریتلی مٹی" else if (isPashto) "شګلنه خاوره" else "Sandy Loam"),
        "Canal Command" to (if (isUrdu) "نہری زرخیز رقبہ" else if (isPashto) "نهرې خړوبه ځمکه" else "Canal Irrigated")
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isUrdu) "نئی فصل شامل کریں"
                            else if (isPashto) "نوی فصل زیات کړئ"
                            else "Add New Farm Crop",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isUrdu) "فصل خود لکھیں یا فہرست سے منتخب کریں"
                            else if (isPashto) "فصل پخپله ولیکئ یا له لېست څخه وټاکئ"
                            else "Type any crop name or pick a preset below",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isUrdu) "بند کریں" else if (isPashto) "بندول" else "Close"
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                // Crop Name Input Field (user can type any custom crop or select via chips below)
                OutlinedTextField(
                    value = cropNameInput,
                    onValueChange = { typed ->
                        cropNameInput = typed
                        val matched = cropPresets.find {
                            it.en.equals(typed.trim(), ignoreCase = true) ||
                                it.ur == typed.trim() ||
                                it.ps == typed.trim()
                        }
                        if (matched != null) {
                            durationInput = matched.defaultDuration.toString()
                        }
                    },
                    label = {
                        Text(
                            if (isUrdu) "فصل کا نام (لکھیں یا نیچے سے منتخب کریں)"
                            else if (isPashto) "د فصل نوم (ولیکئ یا لاندې وټاکئ)"
                            else "Crop Name (Type your own or select below)"
                        )
                    },
                    placeholder = {
                        Text(
                            if (isUrdu) "مثلاً گندم، تمباکو، سورج مکھی..."
                            else if (isPashto) "د بېلګې په توګه غنم، تنباکو، لمرګلی..."
                            else "e.g. Wheat, Tobacco, Sunflower, Vegetables..."
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Eco, null, tint = MaterialTheme.colorScheme.primary) },
                    trailingIcon = {
                        if (cropNameInput.isNotEmpty()) {
                            IconButton(onClick = { cropNameInput = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("crop_name_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                // Quick Select Preset Chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cropPresets) { preset ->
                        val chipLabel = when (appLanguage) {
                            AppLanguage.URDU -> preset.ur
                            AppLanguage.PASHTO -> preset.ps
                            AppLanguage.ENGLISH -> preset.en
                        }
                        val isSelected = cropNameInput.trim().equals(preset.en, ignoreCase = true) ||
                            cropNameInput.trim() == preset.ur ||
                            cropNameInput.trim() == preset.ps
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                cropNameInput = if (isUrdu) preset.ur else if (isPashto) preset.ps else preset.en
                                varietyInput = preset.defaultVariety
                                durationInput = preset.defaultDuration.toString()
                            },
                            label = {
                                Text(
                                    text = chipLabel,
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

                // Variety
                OutlinedTextField(
                    value = varietyInput,
                    onValueChange = { varietyInput = it },
                    label = {
                        Text(if (isUrdu) "بیج کی قسم" else if (isPashto) "د تخم ډول" else "Seed Variety")
                    },
                    placeholder = {
                        Text("e.g. Fakhr-e-Bhakkar, Pioneer P1429")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("crop_variety_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                // Area & Duration Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = areaInput,
                        onValueChange = { filtered ->
                            if (filtered.all { it.isDigit() || it == '.' }) areaInput = filtered
                        },
                        label = {
                            Text(
                                if (isUrdu) "رقبہ (ایکڑ)" else if (isPashto) "مساحت (جریبه)" else "Area (Acres)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        placeholder = { Text("4.0") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("crop_area_input"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = durationInput,
                        onValueChange = { filtered ->
                            if (filtered.all { it.isDigit() }) durationInput = filtered
                        },
                        label = {
                            Text(
                                if (isUrdu) "مدت (دن)" else if (isPashto) "موده (ورځې)" else "Duration (Days)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        placeholder = { Text("120") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("crop_duration_input"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                }

                // Soil Type
                Text(
                    text = if (isUrdu) "زمین کی قسم" else if (isPashto) "د خاورې ډول" else "Soil Type",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(soilOptions) { (soilKey, soilLabel) ->
                        val isSelected = soilKey == selectedSoil
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedSoil = soilKey },
                            label = {
                                Text(
                                    text = soilLabel,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }

                // District / Location
                OutlinedTextField(
                    value = districtInput,
                    onValueChange = { districtInput = it },
                    label = {
                        Text(if (isUrdu) "ضلع اور علاقہ" else if (isPashto) "ولسوالي او سیمه" else "District & Area")
                    },
                    leadingIcon = { Icon(Icons.Default.LocationOn, null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                val trimmedCrop = cropNameInput.trim()
                val canSubmit = trimmedCrop.isNotEmpty()

                // Create Action Button
                Button(
                    onClick = {
                        if (!canSubmit) return@Button
                        val matchedPreset = cropPresets.find {
                            it.en.equals(trimmedCrop, ignoreCase = true) ||
                                it.ur == trimmedCrop ||
                                it.ps == trimmedCrop
                        }
                        val enCropName = matchedPreset?.en ?: trimmedCrop
                        val urCropName = when {
                            matchedPreset != null -> if (isPashto) matchedPreset.ps else matchedPreset.ur
                            else -> trimmedCrop
                        }
                        val acres = (areaInput.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.1)
                        val duration = (durationInput.toIntOrNull() ?: matchedPreset?.defaultDuration ?: 120).coerceIn(30, 400)

                        val stamp = System.currentTimeMillis()
                        val nutrients = listOf(
                            NutrientItem(
                                name = "DAP (Phosphorus)",
                                nameUrdu = "ڈی اے پی (فاسفورس)",
                                stage = if (isUrdu) "بوائی کے وقت" else if (isPashto) "د کرلو پر مهال" else "At Sowing",
                                dosage = if (isUrdu) "1 بوری فی ایکڑ" else if (isPashto) "1 بوجۍ په جریب" else "1 Bag / Acre",
                                purpose = if (isUrdu) "جڑوں کی مضبوطی اور ابتدائی نشوونما" else if (isPashto) "د ريښو پياوړتيا او لومړنۍ وده" else "Root establishment & early vigor",
                                isCompleted = false,
                                id = "nut_dap_$stamp"
                            ),
                            NutrientItem(
                                name = "Urea (Nitrogen)",
                                nameUrdu = "یوریا (نائٹروجن)",
                                stage = if (isUrdu) "پہلے پانی پر" else if (isPashto) "په لومړیو اوبو کې" else "First Irrigation",
                                dosage = if (isUrdu) "1 بوری فی ایکڑ" else if (isPashto) "1 بوجۍ په جریب" else "1 Bag / Acre",
                                purpose = if (isUrdu) "پتوں اور شاخوں کا پھیلاؤ" else if (isPashto) "د پاڼو او څانګو وده" else "Leafy growth and shoot vigor",
                                isCompleted = false,
                                id = "nut_urea_$stamp"
                            ),
                            NutrientItem(
                                name = "SOP / Potash",
                                nameUrdu = "پوٹاش کھاد",
                                stage = if (isUrdu) "پھول یا گوبھ مرحلہ" else if (isPashto) "د ګل او وږي پړاو" else "Flowering / Booting",
                                dosage = if (isUrdu) "12.5 کلو فی ایکڑ" else if (isPashto) "12.5 کیلو په جریب" else "12.5 kg / Acre",
                                purpose = if (isUrdu) "دانہ اور پھل کا وزن بڑھانا" else if (isPashto) "د دانې وزن او قوت زیاتول" else "Grain weight & stress resilience",
                                isCompleted = false,
                                id = "nut_potash_$stamp"
                            ),
                            NutrientItem(
                                name = "Zinc Sulfate 33%",
                                nameUrdu = "زنک سلفیٹ",
                                stage = if (isUrdu) "ابتدائی نشوونما" else if (isPashto) "لومړنۍ وده" else "Tillering Stage",
                                dosage = if (isUrdu) "5 کلو فی ایکڑ" else if (isPashto) "5 کیلو په جریب" else "5 kg / Acre",
                                purpose = if (isUrdu) "پتوں کی پیلاہٹ سے بچاؤ" else if (isPashto) "د پاڼو د ژېړوالي مخنيوی" else "Prevents zinc deficiency & boosts yield",
                                isCompleted = false,
                                id = "nut_zinc_$stamp"
                            )
                        )

                        val medicines = listOf(
                            MedicineItem(
                                diseaseOrPest = "Weed Management",
                                diseaseOrPestUrdu = "جڑی بوٹیاں",
                                sprayName = "Selective Pre/Post Weedicide",
                                timing = if (isUrdu) "بوائی کے 25 تا 35 دن بعد" else if (isPashto) "له کرلو 25–35 ورځې وروسته" else "25–35 days after sowing",
                                dosage = if (isUrdu) "صاف دھوپ والے دن" else if (isPashto) "په روښانه لمر کې" else "Apply in clear sunny hours"
                            ),
                            MedicineItem(
                                diseaseOrPest = "Fungal Blight / Rust",
                                diseaseOrPestUrdu = "پھپھوندی اور زنگ",
                                sprayName = "Propiconazole 25 EC",
                                timing = if (isUrdu) "علامات ظاہر ہونے پر" else if (isPashto) "د نښو په لیدو سره" else "On first symptom appearance",
                                dosage = "100ml / 100L water"
                            )
                        )

                        val tips = when (appLanguage) {
                            AppLanguage.URDU -> listOf(
                                "$districtInput کی زمین بوائی کے وقت متوازن فاسفورس سے بہتر پیداوار دیتی ہے۔",
                                "زیادہ دھند یا بارش سے پہلے سپرے کرنے سے گریز کریں۔",
                                "مقامی موسمی پیشگوئی کے مطابق پانی کا وقفہ ترتیب دیں۔"
                            )
                            AppLanguage.PASHTO -> listOf(
                                "د $districtInput خاوره د کرلو پر مهال متوازن فاسفورس سره ښه حاصل ورکوي.",
                                "په سخته لندبل یا باران کې له سپرې کولو ډډه وکړئ.",
                                "د سیمې د هوا وړاندوینې سره سم اوبه ورکړئ."
                            )
                            AppLanguage.ENGLISH -> listOf(
                                "Soil in $districtInput responds well to balanced phosphorus at sowing.",
                                "Avoid spraying before rain or heavy morning fog.",
                                "Schedule irrigation based on live local weather forecasts."
                            )
                        }

                        val newCrop = FarmCrop(
                            id = "crop_$stamp",
                            cropName = enCropName,
                            cropNameUrdu = urCropName,
                            variety = varietyInput.ifBlank { if (isUrdu) "مستند قسم" else "Certified" },
                            sowingDate = if (isUrdu) "آج" else if (isPashto) "نن" else "Today",
                            areaAcres = acres,
                            soilType = selectedSoil,
                            district = districtInput.ifBlank { "Mardan" },
                            province = if (districtInput.contains("Mardan", true) || districtInput.contains("Swat", true) || districtInput.contains("Peshawar", true) || districtInput.contains("KP", true)) "KP" else "Punjab",
                            currentStage = if (isUrdu) "بوائی کا مرحلہ" else if (isPashto) "د کرلو پړاو" else "Early Sowing / Germination",
                            currentStageUrdu = "بوائی اور اگاؤ کا مرحلہ",
                            durationDays = duration,
                            daysElapsed = 1,
                            weatherTips = tips,
                            nutrientsSchedule = nutrients,
                            medicineSchedule = medicines,
                            estimatedYield = if (isUrdu) "${(acres * 40).toInt()} من" else "${(acres * 40).toInt()} Maunds"
                        )

                        onCropCreated(newCrop)
                        Toast.makeText(
                            context,
                            if (isUrdu) "$urCropName فصل شامل ہو گئی"
                            else if (isPashto) "$urCropName فصل زیات شو"
                            else "$enCropName crop added to planner",
                            Toast.LENGTH_SHORT
                        ).show()
                        onDismiss()
                    },
                    enabled = canSubmit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("submit_create_crop_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Eco, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isUrdu) "فصل شامل کریں" else if (isPashto) "فصل ثبت کړئ" else "Save Crop Plan",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
