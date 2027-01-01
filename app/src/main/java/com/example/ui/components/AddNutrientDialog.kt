package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.localization.AppLanguage
import com.example.model.NutrientItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddNutrientDialog(
    cropName: String,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onDismiss: () -> Unit,
    onAddNutrient: (NutrientItem) -> Unit
) {
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO

    data class MineralPreset(
        val en: String,
        val ur: String,
        val defaultStage: String,
        val defaultStageUr: String,
        val defaultDosage: String,
        val defaultPurpose: String,
        val defaultPurposeUr: String
    )

    val presets = remember {
        listOf(
            MineralPreset("Nitrogen (Urea)", "نائٹروجن (یوریا)", "Vegetative Stage", "نشوونما مرحلہ", "1 Bag / Acre", "Leaf & stem growth", "پتوں اور شاخوں کی بڑھوتری"),
            MineralPreset("Phosphorus (DAP)", "فاسفورس (ڈی اے پی)", "At Sowing", "بوائی کے وقت", "1 Bag / Acre", "Strong root development", "جڑوں کی مضبوطی"),
            MineralPreset("Potash (SOP)", "پوٹاش (ایس او پی)", "Flowering / Booting", "گوبھ / پھول مرحلہ", "12.5 kg / Acre", "Grain filling & quality", "دانہ کا وزن اور چمک"),
            MineralPreset("Zinc Sulfate 33%", "زنک سلفیٹ", "Tillering Stage", "شگوفے نکلتے وقت", "5 kg / Acre", "Prevents leaf yellowing", "پتوں کی پیلاہٹ سے بچاؤ"),
            MineralPreset("Boron Foliar", "بوران سپرے", "Flowering Stage", "پھول نکلتے وقت", "250 ml / Acre", "Improves pollination & fruit set", "پھل و دانہ بننے میں مدد"),
            MineralPreset("Sulphur", "سلفر", "Pre-Flowering", "پھول سے پہلے", "8 kg / Acre", "Soil pH balance & oil content", "زمین کی اصلاح و طاقت"),
            MineralPreset("Magnesium Sulfate", "میگنیشیم", "Mid Growth", "درمیانی نشوونما", "5 kg / Acre", "Chlorophyll & green vigor", "پتوں کی ہریالی اور خوراک"),
            MineralPreset("Calcium Nitrate", "کیلشیم نائٹریٹ", "Fruit Development", "پھل بنتے وقت", "10 kg / Acre", "Firmness & stress resistance", "پودے اور پھل کی مضبوطی"),
            MineralPreset("Humic Acid", "ہیومک ایسڈ", "First Irrigation", "پہلے پانی پر", "4 kg / Acre", "Root nutrient uptake", "زمین کی زرخیزی میں اضافہ")
        )
    }

    var nameInput by remember { mutableStateOf("") }
    var stageInput by remember {
        mutableStateOf(if (isUrdu) "نشوونما کا مرحلہ" else if (isPashto) "د ودې پړاو" else "Vegetative / Mid Stage")
    }
    var dosageInput by remember {
        mutableStateOf(if (isUrdu) "5 کلو فی ایکڑ" else if (isPashto) "5 کیلو په جریب" else "5 kg / Acre")
    }
    var purposeInput by remember {
        mutableStateOf(if (isUrdu) "فصل کی صحت اور پیداوار میں اضافہ" else if (isPashto) "د فصل روغتیا او حاصل زیاتوالی" else "Improves plant vigor & yield")
    }
    var markAsCompleted by remember { mutableStateOf(false) }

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
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isUrdu) "کھاد یا منرل شامل کریں"
                            else if (isPashto) "سره یا منرال زیات کړئ"
                            else "Add Nutrient / Mineral",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = cropName,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = {
                        Text(
                            if (isUrdu) "کھاد یا منرل کا نام (لکھیں یا منتخب کریں)"
                            else if (isPashto) "د سرې یا منرال نوم"
                            else "Nutrient / Mineral Name"
                        )
                    },
                    placeholder = {
                        Text(
                            if (isUrdu) "مثلاً زنک، بوران، سلفر، یوریا..."
                            else if (isPashto) "مثلاً زنک، بوران، سلفر، یوریا..."
                            else "e.g. Zinc, Boron, Urea, NPK..."
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Science, null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_nutrient_name_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets) { preset ->
                        val chipTitle = if (isUrdu || isPashto) preset.ur else preset.en
                        val isSelected = nameInput.trim().equals(preset.en, true) || nameInput.trim() == preset.ur
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                nameInput = chipTitle
                                stageInput = if (isUrdu || isPashto) preset.defaultStageUr else preset.defaultStage
                                dosageInput = preset.defaultDosage
                                purposeInput = if (isUrdu || isPashto) preset.defaultPurposeUr else preset.defaultPurpose
                            },
                            label = { Text(chipTitle, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = dosageInput,
                        onValueChange = { dosageInput = it },
                        label = { Text(if (isUrdu) "مقدار" else if (isPashto) "اندازه" else "Dosage") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = stageInput,
                        onValueChange = { stageInput = it },
                        label = { Text(if (isUrdu) "مرحلہ" else if (isPashto) "پړاو" else "Stage") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = purposeInput,
                    onValueChange = { purposeInput = it },
                    label = { Text(if (isUrdu) "فائدہ / مقصد" else if (isPashto) "ګټه / مقصد" else "Purpose") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { markAsCompleted = !markAsCompleted },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = markAsCompleted,
                        onCheckedChange = { markAsCompleted = it },
                        modifier = Modifier.testTag("add_nutrient_completed_checkbox")
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isUrdu) "یہ کھاد / منرل پہلے ہی ڈال دیا گیا ہے"
                        else if (isPashto) "دا سره / منرال لا دمخه کارول شوی دی"
                        else "Mark this nutrient / mineral as already applied",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isUrdu) "منسوخ" else if (isPashto) "لغوه" else "Cancel", maxLines = 1, softWrap = false)
                    }

                    Button(
                        onClick = {
                            val cleanName = nameInput.trim()
                            if (cleanName.isNotEmpty()) {
                                val matched = presets.find {
                                    it.en.equals(cleanName, true) || it.ur == cleanName
                                }
                                onAddNutrient(
                                    NutrientItem(
                                        name = matched?.en ?: cleanName,
                                        nameUrdu = matched?.ur ?: cleanName,
                                        stage = stageInput.trim().ifEmpty { "Mid Stage" },
                                        dosage = dosageInput.trim().ifEmpty { "As recommended" },
                                        purpose = purposeInput.trim().ifEmpty { "Crop nutrition" },
                                        recommendedDealers = emptyList(),
                                        isCompleted = markAsCompleted,
                                        id = "nut_${System.currentTimeMillis()}"
                                    )
                                )
                            }
                        },
                        enabled = nameInput.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("submit_add_nutrient_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (isUrdu) "شامل کریں" else if (isPashto) "زیات کړئ" else "Add",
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
