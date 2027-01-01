package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.localization.AppLanguage
import com.example.model.FarmCrop
import com.example.model.KhataEntry
import com.example.model.KhataType
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddKhataEntryDialog(
    crops: List<FarmCrop>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (KhataEntry) -> Unit
) {
    var selectedType by remember { mutableStateOf(KhataType.EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCropId by remember { mutableStateOf(crops.firstOrNull()?.id ?: "") }
    var selectedCategory by remember { mutableStateOf("Seed") }

    val isUrdu = language == AppLanguage.URDU
    val isPashto = language == AppLanguage.PASHTO

    val categories = listOf(
        "Seed" to if (isUrdu) "بیج" else if (isPashto) "تخم" else "Seed",
        "Fertilizer" to if (isUrdu) "کھاد" else if (isPashto) "سره" else "Fertilizer",
        "Land Prep" to if (isUrdu) "زمین تیاری" else if (isPashto) "ځمکه چمتووالی" else "Land Prep",
        "Spray / Medicine" to if (isUrdu) "سپرے اور دوا" else if (isPashto) "درمل" else "Spray / Medicine",
        "Water" to if (isUrdu) "پانی / ٹیوب ویل" else if (isPashto) "اوبه" else "Water",
        "Labor" to if (isUrdu) "مزدوری" else if (isPashto) "مزدوري" else "Labor",
        "Harvest Sale" to if (isUrdu) "فصل فروخت" else if (isPashto) "حاصل پلور" else "Harvest Sale",
        "Other" to if (isUrdu) "دیگر" else if (isPashto) "نور" else "Other"
    )

    val titleText = when {
        isUrdu -> "نیا کھاتہ اندراج"
        isPashto -> "نوی حساب ثبت کړئ"
        else -> "Add Ledger Entry"
    }

    val expenseLabel = when {
        isUrdu -> "خرچہ"
        isPashto -> "لګښت"
        else -> "Expense"
    }

    val incomeLabel = when {
        isUrdu -> "آمدن"
        isPashto -> "عاید"
        else -> "Income"
    }

    val amountLabel = when {
        isUrdu -> "رقم (روپے)"
        isPashto -> "مبلغ (روپۍ)"
        else -> "Amount (PKR)"
    }

    val descLabel = when {
        isUrdu -> "تفصیل یا مقصد (اختیاری)"
        isPashto -> "تفصیل یا مقصد (اختیاري)"
        else -> "Description / Purpose (Optional)"
    }

    val cropLabel = when {
        isUrdu -> "متعلقہ فصل منتخب کریں"
        isPashto -> "اړونده فصل وټاکئ"
        else -> "Associated Crop"
    }

    val categoryLabel = when {
        isUrdu -> "مد / قسم"
        isPashto -> "کټګوري"
        else -> "Category"
    }

    val saveLabel = when {
        isUrdu -> "محفوظ کریں"
        isPashto -> "خوندي کړئ"
        else -> "Save Entry"
    }

    val cancelLabel = when {
        isUrdu -> "منسوخ"
        isPashto -> "لغوه"
        else -> "Cancel"
    }

    val parsedAmount = amountText.toLongOrNull() ?: 0L
    val isSaveEnabled = parsedAmount > 0L

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .wrapContentHeight()
                .padding(12.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = cancelLabel
                        )
                    }
                }

                // Type Toggle (Expense vs Income)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            selectedType = KhataType.EXPENSE
                            if (selectedCategory == "Harvest Sale") selectedCategory = "Seed"
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("khata_type_expense"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedType == KhataType.EXPENSE) Color(0xFFC62828) else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (selectedType == KhataType.EXPENSE) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(expenseLabel, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }

                    Button(
                        onClick = {
                            selectedType = KhataType.INCOME
                            selectedCategory = "Harvest Sale"
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("khata_type_income"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedType == KhataType.INCOME) Color(0xFF2E7D32) else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (selectedType == KhataType.INCOME) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(incomeLabel, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }

                // Amount
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { if (it.all { char -> char.isDigit() }) amountText = it },
                    label = { Text(amountLabel) },
                    placeholder = { Text("5000") },
                    leadingIcon = {
                        Icon(Icons.Default.Payments, contentDescription = null)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("khata_amount_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                // Description
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(descLabel) },
                    placeholder = {
                        Text(
                            if (isUrdu) "مثلاً 2 بوری ڈی اے پی کھاد"
                            else if (isPashto) "د بېلګې په توګه 2 بوجۍ DAP سره"
                            else "e.g. 2 bags DAP fertilizer"
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("khata_description_input"),
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp)
                )

                // Crop selection (registered crops + General Farm)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = cropLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(crops, key = { it.id }) { crop ->
                            val isSelected = crop.id == selectedCropId
                            val label = if (isUrdu || isPashto) crop.cropNameUrdu.ifBlank { crop.cropName } else crop.cropName
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedCropId = crop.id },
                                label = { Text(label, maxLines = 1, softWrap = false) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                        item {
                            val generalLabel = if (isUrdu) "عام فارم" else if (isPashto) "عمومي فارم" else "General Farm"
                            FilterChip(
                                selected = selectedCropId.isBlank(),
                                onClick = { selectedCropId = "" },
                                label = { Text(generalLabel, maxLines = 1, softWrap = false) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }

                // Category selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = categoryLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { (catKey, catDisplayName) ->
                            val isSelected = catKey == selectedCategory
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedCategory = catKey },
                                label = { Text(catDisplayName, maxLines = 1, softWrap = false) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(cancelLabel, maxLines = 1, softWrap = false)
                    }

                    Button(
                        onClick = {
                            if (parsedAmount > 0L) {
                                val selectedCrop = crops.find { it.id == selectedCropId }
                                val localizedCat = categories.find { it.first == selectedCategory }?.second ?: selectedCategory
                                val finalDesc = description.trim().ifEmpty { localizedCat }
                                val newEntry = KhataEntry(
                                    id = UUID.randomUUID().toString(),
                                    cropId = selectedCrop?.id,
                                    cropName = selectedCrop?.cropName
                                        ?: if (isUrdu) "عام فارم" else if (isPashto) "عمومي فارم" else "General Farm",
                                    type = selectedType,
                                    category = localizedCat,
                                    amount = parsedAmount,
                                    description = finalDesc,
                                    date = if (isUrdu) "آج" else if (isPashto) "نن" else "Today"
                                )
                                onSave(newEntry)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("khata_save_button"),
                        enabled = isSaveEnabled,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(saveLabel, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
