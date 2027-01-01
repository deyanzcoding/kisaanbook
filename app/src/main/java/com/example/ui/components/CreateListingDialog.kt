package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.localization.AppLanguage
import com.example.model.MachineryDetails

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateListingDialog(
    userDistrict: String,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onDismiss: () -> Unit,
    onPublish: (
        title: String,
        category: String,
        price: Long,
        unit: String,
        description: String,
        district: String,
        phone: String,
        quantity: String?,
        imageRes: Int?,
        isServicePerHour: Boolean,
        serviceMachineType: String?,
        machineryDetails: MachineryDetails?
    ) -> Unit
) {
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO

    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Machinery Service") }
    var machineryIsHourlyService by remember { mutableStateOf(true) }
    var selectedServiceMachine by remember { mutableStateOf("Tractor + Cultivator") }
    var priceStr by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("Hour") }
    var description by remember { mutableStateOf("") }
    var district by remember { mutableStateOf(userDistrict.split(",").firstOrNull()?.trim() ?: "Mardan") }
    var phone by remember { mutableStateOf("03001234567") }
    var quantity by remember { mutableStateOf("Available Daily") }
    var selectedImageRes by remember { mutableStateOf<Int?>(null) }

    // Machinery specific fields
    var tractorModel by remember { mutableStateOf("Millat MF 385") }
    var horsepower by remember { mutableStateOf("85 HP") }
    var machineryCondition by remember { mutableStateOf("Ready for Work") }

    val categories = listOf(
        "Machinery Service" to (if (isUrdu) "مشینری سروس (فی گھنٹہ)" else if (isPashto) "د ماشینري خدمت (ساعت)" else "Machinery Service (Hr)"),
        "Tractor & Machinery" to (if (isUrdu) "ٹریکٹر و مشینری" else if (isPashto) "ټراکټور او ماشینري" else "Tractor & Machinery"),
        "Seeds" to (if (isUrdu) "بیج" else if (isPashto) "تخمونه" else "Seeds"),
        "Fertilizers" to (if (isUrdu) "کھادیں" else if (isPashto) "سرې" else "Fertilizers"),
        "Pesticides" to (if (isUrdu) "زرعی ادویات" else if (isPashto) "کرنیز درمل" else "Pesticides"),
        "Tools" to (if (isUrdu) "اوزار" else if (isPashto) "وسایل" else "Tools"),
        "Produce" to (if (isUrdu) "فصل و اجناس" else if (isPashto) "حاصلات" else "Produce")
    )

    val serviceMachines = listOf(
        "Tractor + Cultivator",
        "Seed Machine / Drill",
        "Combine Harvester",
        "Rotavator",
        "Laser Land Leveler",
        "Wheat Thresher",
        "Boom Sprayer"
    )

    val isMachinerySaleCategory = category == "Tractor & Machinery"
    val isServiceCategory = category == "Machinery Service"
    val isHourlyService = isServiceCategory || (isMachinerySaleCategory && machineryIsHourlyService)

    LaunchedEffect(category, machineryIsHourlyService) {
        when {
            isServiceCategory || (isMachinerySaleCategory && machineryIsHourlyService) -> {
                unit = "Hour"
                quantity = if (isUrdu) "روزانہ دستیاب" else if (isPashto) "هره ورځ شتون لري" else "Available Daily"
                machineryCondition = if (isUrdu) "سروس کے لیے تیار" else if (isPashto) "د خدمت لپاره چمتو" else "Service Ready"
            }
            isMachinerySaleCategory -> {
                unit = if (isUrdu) "مکمل یونٹ" else if (isPashto) "بشپړ ماشین" else "Complete Unit"
                quantity = if (isUrdu) "1 یونٹ" else if (isPashto) "1 واحد" else "1 Unit"
                machineryCondition = if (isUrdu) "بہترین حالت" else if (isPashto) "غوره حالت" else "Used - Excellent"
            }
            category == "Seeds" || category == "Fertilizers" -> {
                unit = if (isUrdu) "50 کلو بوری" else if (isPashto) "50 کیلو بوجۍ" else "50 kg Bag"
                quantity = if (isUrdu) "50 بوریاں" else if (isPashto) "50 بوجۍ" else "50 Bags"
            }
            category == "Pesticides" -> {
                unit = if (isUrdu) "1 لیٹر بوتل" else if (isPashto) "1 لیټره بوتل" else "1 Litre Bottle"
                quantity = if (isUrdu) "20 بوتلیں" else if (isPashto) "20 بوتلونه" else "20 Bottles"
            }
            else -> {
                unit = if (isUrdu) "فی من (40 کلو)" else if (isPashto) "په من (40 کیلو)" else "40 kg Maund"
                quantity = if (isUrdu) "10 من" else if (isPashto) "10 منه" else "10 Maunds"
            }
        }
    }

    val sampleImages = listOf(
        Pair("Tractor", R.drawable.img_pakistan_tractor),
        Pair("Wheat Seed", R.drawable.img_wheat_field),
        Pair("Maize Seed", R.drawable.img_maize_harvest)
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(22.dp)),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isHourlyService -> if (isUrdu) "مشینری سروس (فی گھنٹہ کرایہ)" else if (isPashto) "د ماشینري خدمت (په ساعت کرایه)" else "Offer Machinery Service (Per Hour)"
                                isMachinerySaleCategory -> if (isUrdu) "ٹریکٹر یا مشینری برائے فروخت" else if (isPashto) "ټراکټور یا ماشینري د خرڅلاو لپاره" else "Sell Tractor or Machinery"
                                else -> if (isUrdu) "نیا زرعی اشتہار شامل کریں" else if (isPashto) "نوی کرنیز اعلان اضافه کړئ" else "Post New Marketplace Listing"
                            },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isUrdu) "اپنا ریٹ اور رابطہ نمبر درج کریں" else if (isPashto) "خپل نرخ او اړیکې شمېره ولیکئ" else "Set your rate and contact details",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Category selector chips
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isUrdu) "کیٹیگری منتخب کریں" else if (isPashto) "کټګوري وټاکئ" else "Select Category",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(categories) { (key, displayLabel) ->
                                val isSelected = key == category
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        category = key
                                        if (key == "Machinery Service") machineryIsHourlyService = true
                                    },
                                    label = {
                                        Text(
                                            text = displayLabel,
                                            fontSize = 12.sp,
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

                    // Mode toggle if user chose Tractor & Machinery
                    if (isMachinerySaleCategory) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = machineryIsHourlyService,
                                onClick = { machineryIsHourlyService = true },
                                leadingIcon = { Icon(Icons.Default.Schedule, null, modifier = Modifier.size(16.dp)) },
                                label = {
                                    Text(
                                        text = if (isUrdu) "فی گھنٹہ سروس" else if (isPashto) "د ساعت خدمت" else "Hourly Service",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = !machineryIsHourlyService,
                                onClick = { machineryIsHourlyService = false },
                                leadingIcon = { Icon(Icons.Default.Build, null, modifier = Modifier.size(16.dp)) },
                                label = {
                                    Text(
                                        text = if (isUrdu) "مکمل فروخت" else if (isPashto) "بشپړ خرڅلاو" else "Full Sale",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Machine Type Picker for Hourly Service
                    if (isHourlyService) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isUrdu) "مشینری / سروس کی قسم منتخب کریں" else if (isPashto) "د ماشینري خدمت ډول وټاکئ" else "Select Machinery / Service Type",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(serviceMachines) { machine ->
                                        FilterChip(
                                            selected = selectedServiceMachine == machine,
                                            onClick = {
                                                selectedServiceMachine = machine
                                                if (title.isBlank() || serviceMachines.any { title.startsWith(it) }) {
                                                    title = "$machine Service"
                                                }
                                            },
                                            label = {
                                                Text(
                                                    text = machine,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Title
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = {
                            Text(
                                when {
                                    isHourlyService -> if (isUrdu) "سروس کا عنوان (مثلاً ٹریکٹر مع سیڈ ڈرل سروس)" else if (isPashto) "د خدمت سرلیک (لکه ټراکټور او تخم ماشین)" else "Service Title (e.g. MF 385 + Seed Drill Service)"
                                    isMachinerySaleCategory -> if (isUrdu) "ٹریکٹر کا نام و ماڈل" else if (isPashto) "د ټراکټور نوم او ماډل" else "Tractor / Machine Name & Model"
                                    else -> if (isUrdu) "پروڈکٹ کا نام" else if (isPashto) "د محصول نوم" else "Product Title"
                                }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("listing_title_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Dynamic Machinery Inputs
                    if (isHourlyService || isMachinerySaleCategory) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (isUrdu) "مشینری کی تفصیلات" else if (isPashto) "د ماشینري تفصیلات" else "Machinery Specifications",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = horsepower,
                                        onValueChange = { horsepower = it },
                                        label = { Text(if (isUrdu) "ہارس پاور" else if (isPashto) "هارس پاور" else "Horsepower") },
                                        placeholder = { Text("85 HP") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp)
                                    )

                                    OutlinedTextField(
                                        value = tractorModel,
                                        onValueChange = { tractorModel = it },
                                        label = { Text(if (isUrdu) "ماڈل" else if (isPashto) "ماډل" else "Model / Setup") },
                                        placeholder = { Text("MF 385") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Price & Unit
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = priceStr,
                            onValueChange = { if (it.all { c -> c.isDigit() }) priceStr = it },
                            label = {
                                Text(
                                    when {
                                        isHourlyService -> if (isUrdu) "فی گھنٹہ ریٹ (روپے)" else if (isPashto) "د ساعت نرخ (روپۍ)" else "Price Per Hour (Rs.)"
                                        isMachinerySaleCategory -> if (isUrdu) "کل قیمت (روپے)" else if (isPashto) "ټول قیمت (روپۍ)" else "Total Price (Rs.)"
                                        else -> if (isUrdu) "قیمت (روپے)" else if (isPashto) "قیمت (روپۍ)" else "Price (Rs.)"
                                    }
                                )
                            },
                            placeholder = { Text(if (isHourlyService) "2500" else "5000") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("listing_price_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        if (isHourlyService || isMachinerySaleCategory) {
                            OutlinedTextField(
                                value = if (isHourlyService) {
                                    if (isUrdu) "فی گھنٹہ" else if (isPashto) "په ساعت" else "Per Hour"
                                } else unit,
                                onValueChange = {},
                                label = { Text(if (isUrdu) "یونٹ" else if (isPashto) "واحد" else "Unit") },
                                enabled = false,
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                        } else {
                            OutlinedTextField(
                                value = unit,
                                onValueChange = { unit = it },
                                label = { Text(if (isUrdu) "یونٹ (بوری / کلو)" else if (isPashto) "واحد (بوجۍ / کیلو)" else "Unit (Bag / kg)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }

                    // Phone & District
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text(if (isUrdu) "فون / واٹس ایپ" else if (isPashto) "تلیفون / واټساپ" else "Phone / WhatsApp") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = district,
                            onValueChange = { district = it },
                            label = { Text(if (isUrdu) "ضلع / علاقہ" else if (isPashto) "ولسوالي / سیمه" else "District / Area") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    // Description
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = {
                            Text(
                                when {
                                    isHourlyService -> if (isUrdu) "کام کی تفصیل، دستیابی اور سروس ایریا" else if (isPashto) "د کار تفصیل، وخت او سیمه" else "Service details, area covered & availability"
                                    else -> if (isUrdu) "تفصیلات درج کریں" else if (isPashto) "تفصیلات ولیکئ" else "Listing Details"
                                }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 80.dp),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Sample Photo Picker
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isUrdu) "تصویر منسلک کریں (اختیاری)" else if (isPashto) "انځور غوره کړئ (اختیاري)" else "Attach Photo (Optional)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(sampleImages) { (label, res) ->
                                val isSelected = selectedImageRes == res
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            width = if (isSelected) 3.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { selectedImageRes = res }
                                ) {
                                    Image(
                                        painter = painterResource(id = res),
                                        contentDescription = label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (isUrdu) "منسوخ" else if (isPashto) "لغوه کول" else "Cancel",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val canPublish = title.isNotBlank() && (priceStr.toLongOrNull() ?: 0L) > 0L

                    Button(
                        onClick = {
                            val parsedPrice = priceStr.toLongOrNull() ?: 0L
                            val finalCategory = if (isHourlyService) "Machinery Service" else category
                            val finalUnit = if (isHourlyService) "Hour" else unit.trim()
                            val finalDesc = if (isHourlyService || isMachinerySaleCategory) {
                                buildString {
                                    if (description.isNotBlank()) {
                                        append(description.trim())
                                        append("\n")
                                    }
                                    append("($tractorModel • $horsepower • $machineryCondition)")
                                }
                            } else {
                                description.trim()
                            }

                            onPublish(
                                title.trim(),
                                finalCategory,
                                parsedPrice,
                                finalUnit,
                                finalDesc,
                                district.trim(),
                                phone.trim(),
                                quantity.trim(),
                                selectedImageRes ?: if (isHourlyService || isMachinerySaleCategory) R.drawable.img_pakistan_tractor else null,
                                isHourlyService,
                                if (isHourlyService) selectedServiceMachine else null,
                                if (isHourlyService || isMachinerySaleCategory) {
                                    MachineryDetails(
                                        makeModelYear = tractorModel.trim(),
                                        horsepower = horsepower.trim(),
                                        condition = machineryCondition.trim()
                                    )
                                } else null
                            )
                        },
                        enabled = canPublish,
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("publish_listing_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(
                            text = if (isUrdu) "اشتہار شائع کریں" else if (isPashto) "اعلان خپور کړئ" else "Publish Listing",
                            fontWeight = FontWeight.Bold,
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
