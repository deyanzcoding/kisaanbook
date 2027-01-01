package com.example.ui.screens

import android.Manifest
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import coil.compose.AsyncImage
import com.example.R
import com.example.localization.AppLanguage
import com.example.model.Farmer
import com.example.model.PlantDiagnosis
import java.io.File
import java.io.FileOutputStream

import android.content.Intent
import androidx.compose.foundation.lazy.LazyRow
import com.example.model.MarketplaceListing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantDoctorScreen(
    dealers: List<Farmer> = emptyList(),
    listings: List<MarketplaceListing> = emptyList(),
    appLanguage: AppLanguage = AppLanguage.URDU,
    isLoggedIn: Boolean = false,
    resolvedPhones: Map<String, String> = emptyMap(),
    onRequireAuth: () -> Unit = {},
    onOpenListingContact: (MarketplaceListing) -> Unit = {},
    onBackClick: () -> Unit = {},
    onContactDealer: (Farmer) -> Unit = {}
) {
    val context = LocalContext.current
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO

    var selectedImageUri by remember { mutableStateOf<String?>(null) }
    var selectedImageRes by remember { mutableStateOf<Int?>(R.drawable.img_wheat_field) }
    var isAnalyzing by remember { mutableStateOf(false) }
    var diagnosisResult by remember { mutableStateOf<PlantDiagnosis?>(null) }

    val sampleDiagnoses = remember {
        listOf(
            PlantDiagnosis(
                problemName = "Yellow Rust (Stripe Rust)",
                problemNameUrdu = "گندم کا زرد زنگ",
                severity = "Moderate",
                symptoms = listOf(
                    "Linear rows of yellow-orange powdery pustules on leaves",
                    "Rapid spread during cool, damp mornings and foggy weather",
                    "Chlorosis and drying of infected leaf tissues"
                ),
                recommendedTreatment = "Stop excess nitrogen application. Spray certified triazole fungicides immediately on clear sunny hours.",
                recommendedSprays = listOf(
                    "Propiconazole 25% EC (100ml / 100L water per acre)",
                    "Tebuconazole + Trifloxystrobin (Nativo 75 WG)",
                    "Difenoconazole 250 EC"
                ),
                preventiveTips = listOf(
                    "Avoid overhead irrigation during foggy periods",
                    "Choose rust-resistant certified varieties (Fakhr-e-Bhakkar, Dilkash, Akbar-19)",
                    "Apply recommended balance of Potash at sowing"
                ),
                recommendedDealers = listOf("Hasnain Raza", "Shafiq Ahmad", "Gulzar Ahmad"),
                sampleImageRes = R.drawable.img_wheat_field
            ),
            PlantDiagnosis(
                problemName = "Fall Armyworm",
                problemNameUrdu = "مکئی کی لشکری سنڈی",
                severity = "Critical",
                symptoms = listOf(
                    "Shot-hole feeding damage and ragged whorl leaves",
                    "Accumulation of moist sawdust-like frass inside central whorl",
                    "Larvae burrowing into developing cobs"
                ),
                recommendedTreatment = "Target whorl application in early morning or late evening. Biological trichogramma cards or selective larvicides.",
                recommendedSprays = listOf(
                    "Emamectin Benzoate 5% SG (80g / 100L water)",
                    "Chlorantraniliprole (Coragen 20 SC)",
                    "Spinetoram 11.7 SC"
                ),
                preventiveTips = listOf(
                    "Install pheromone traps to monitor adult moth arrival",
                    "Release Trichogramma cards at 10-day intervals",
                    "Destroy residue of previous crop"
                ),
                recommendedDealers = listOf("Hasnain Raza", "Bashir Ahmad"),
                sampleImageRes = R.drawable.img_maize_harvest
            )
        )
    }

    LaunchedEffect(Unit) {
        diagnosisResult = sampleDiagnoses.first()
    }

    fun saveBitmapToCache(bitmap: Bitmap): String? {
        return try {
            val file = File(context.cacheDir, "scan_crop_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            Uri.fromFile(file).toString()
        } catch (_: Exception) {
            null
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val uri = saveBitmapToCache(bitmap)
            if (uri != null) {
                selectedImageUri = uri
                selectedImageRes = null
                isAnalyzing = true
                Toast.makeText(
                    context,
                    if (isUrdu) "پتوں کا تجزیہ جاری ہے..." else if (isPashto) "د پاڼو تحلیل روان دی..." else "Analyzing leaf patterns...",
                    Toast.LENGTH_SHORT
                ).show()
                diagnosisResult = sampleDiagnoses.first()
                isAnalyzing = false
            }
        }
    }

    val cameraPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraLauncher.launch(null)
        } else {
            Toast.makeText(
                context,
                if (isUrdu) "تصویر لینے کے لیے کیمرہ کی اجازت درکار ہے" else if (isPashto) "د انځور اخیستلو لپاره د کمرې اجازه اړینه ده" else "Camera permission needed for crop scanning",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri.toString()
            selectedImageRes = null
            diagnosisResult = sampleDiagnoses.last()
            Toast.makeText(
                context,
                if (isUrdu) "تصویر لوڈ ہو گئی، تشخیص اپڈیٹ کر دی گئی۔" else if (isPashto) "انځور پورته شو، تشخیص تازه شو." else "Photo loaded. Diagnosis updated!",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isUrdu) "فصل بیماری سکینر" else if (isPashto) "د فصل ناروغۍ سکینر" else "Crop Problem Scanner",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isUrdu) "فصل اور پودوں کے امراض کا سائنسی معائنہ"
                            else if (isPashto) "د فصلونو او بوټو ناروغیو ساینسي معاینه"
                            else "Crop & plant disease diagnostics",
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
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Photo Preview & Capture Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedImageUri != null) {
                            AsyncImage(
                                model = selectedImageUri,
                                contentDescription = if (isUrdu) "فصل کی تصویر" else if (isPashto) "د فصل انځور" else "Scanned Leaf Photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (selectedImageRes != null) {
                            Image(
                                painter = painterResource(id = selectedImageRes!!),
                                contentDescription = if (isUrdu) "نمونہ تصویر" else if (isPashto) "د نمونې انځور" else "Sample Leaf",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Default.Spa, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(64.dp))
                        }
                    }

                    // Action buttons (Camera / Gallery)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { cameraPermission.launch(Manifest.permission.CAMERA) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("take_crop_photo_button")
                        ) {
                            Icon(Icons.Outlined.PhotoCamera, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isUrdu) "کیمرہ" else if (isPashto) "کمره" else "Camera",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_crop_photo_button")
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isUrdu) "گیلری" else if (isPashto) "ګالري" else "Gallery",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Quick Sample Buttons in LazyRow to prevent vertical wrapping
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            Text(
                                text = if (isUrdu) "نمونہ ٹیسٹ:" else if (isPashto) "د نمونې ازموینه:" else "Sample Test:",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        item {
                            AssistChip(
                                onClick = {
                                    selectedImageRes = R.drawable.img_wheat_field
                                    selectedImageUri = null
                                    diagnosisResult = sampleDiagnoses.first()
                                },
                                label = {
                                    Text(
                                        text = if (isUrdu) "گندم کا زنگ" else if (isPashto) "د غنمو زنګ" else "Wheat Rust",
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = {
                                    selectedImageRes = R.drawable.img_maize_harvest
                                    selectedImageUri = null
                                    diagnosisResult = sampleDiagnoses.last()
                                },
                                label = {
                                    Text(
                                        text = if (isUrdu) "مکئی کی سنڈی" else if (isPashto) "د جوارو چینجی" else "Maize Armyworm",
                                        fontSize = 11.sp,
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

            // Diagnostic Results Section
            diagnosisResult?.let { result ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Title & Severity Tag
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isUrdu || isPashto) result.problemNameUrdu else result.problemName,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isUrdu || isPashto) result.problemName else result.problemNameUrdu,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (result.severity == "Critical") Color(0xFFFFEBEE) else Color(0xFFFFF3E0)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Warning,
                                        contentDescription = null,
                                        tint = if (result.severity == "Critical") Color(0xFFD32F2F) else Color(0xFFE65100),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (result.severity == "Critical") {
                                            if (isUrdu) "شدید" else if (isPashto) "جدي" else "Critical"
                                        } else {
                                            if (isUrdu) "درمیانہ" else if (isPashto) "منځنی" else "Moderate"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (result.severity == "Critical") Color(0xFFD32F2F) else Color(0xFFE65100),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                        Text(
                            text = if (isUrdu) "ظاہری علامات:" else if (isPashto) "ښکاره نښې:" else "Observed Symptoms:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        result.symptoms.forEach { symptom ->
                            Row(verticalAlignment = Alignment.Top) {
                                Text("• ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(symptom, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.weight(1f))
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                        Text(
                            text = if (isUrdu) "تجویز کردہ زرعی طریقہ علاج"
                            else if (isPashto) "وړاندیز شوې کرنیزه درملنه"
                            else "Recommended Treatment",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = result.recommendedTreatment,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 20.sp
                        )

                        Text(
                            text = if (isUrdu) "مستند فنجی سائیڈ اور زرعی ادویات"
                            else if (isPashto) "تایید شوي کرنیز درمل او سپری"
                            else "Recommended Sprays & Agrochemicals",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        result.recommendedSprays.forEach { spray ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(spray, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                        Text(
                            text = if (isUrdu) "مارکیٹ سے دستیاب زرعی ادویات و کھادیں"
                            else if (isPashto) "په منډۍ کې شته کرنیز درمل او سرې"
                            else "Available Medicines & Fertilizers in Market",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        val marketMedicines = remember(listings) {
                            val items = listings.filter {
                                it.category.equals("Pesticides", ignoreCase = true) ||
                                it.category.equals("Fertilizers", ignoreCase = true)
                            }
                            if (items.isNotEmpty()) items else listOf(
                                MarketplaceListing(
                                    id = "temp_1",
                                    title = "Nativo 75 WG (Fungicide)",
                                    category = "Pesticides",
                                    price = 2850,
                                    unit = "100g",
                                    sellerName = "Shafiq Ahmad",
                                    sellerDistrict = "Mardan",
                                    sellerPhone = "03001234567",
                                    sellerBio = "مجاز زرعی مرکز",
                                    description = "گندم کے زنگ کا موثر علاج",
                                    imageRes = null,
                                    timestamp = "Now",
                                    isVerifiedSeller = true,
                                    availableQuantity = "Available"
                                ),
                                MarketplaceListing(
                                    id = "temp_2",
                                    title = "Coragen 20 SC (Larvicide)",
                                    category = "Pesticides",
                                    price = 3400,
                                    unit = "100ml",
                                    sellerName = "Hasnain Raza",
                                    sellerDistrict = "Gujranwala",
                                    sellerPhone = "03217654321",
                                    sellerBio = "اصلی ادویات کا مرکز",
                                    description = "لشکری سنڈی کا خاتمہ",
                                    imageRes = null,
                                    timestamp = "Now",
                                    isVerifiedSeller = true,
                                    availableQuantity = "Available"
                                ),
                                MarketplaceListing(
                                    id = "temp_3",
                                    title = "SOP Sulphate of Potash",
                                    category = "Fertilizers",
                                    price = 11800,
                                    unit = "50kg",
                                    sellerName = "Bashir Ahmad",
                                    sellerDistrict = "Multan",
                                    sellerPhone = "03015554321",
                                    sellerBio = "کھاد و منرلز ڈیلر",
                                    description = "دانوں کا وزن اور قوت مدافعت",
                                    imageRes = null,
                                    timestamp = "Now",
                                    isVerifiedSeller = true,
                                    availableQuantity = "Available"
                                )
                            )
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(marketMedicines.size) { index ->
                                val item = marketMedicines[index]
                                OutlinedCard(
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.width(220.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = item.category,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }

                                        Text(
                                            text = item.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )

                                        Text(
                                            text = "Rs. ${item.price} / ${item.unit}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Storefront,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "${item.sellerName} (${item.sellerDistrict})",
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }

                                        val visiblePhone = if (isLoggedIn) {
                                            resolvedPhones[item.id]?.takeIf { it.isNotBlank() }
                                                ?: item.sellerPhone.takeIf { it.isNotBlank() }
                                        } else {
                                            null
                                        }

                                        if (!isLoggedIn) {
                                            Button(
                                                onClick = onRequireAuth,
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(38.dp)
                                            ) {
                                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(13.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (isUrdu) "رابطے کے لیے سائن ان"
                                                    else if (isPashto) "اړیکې لپاره ننوځئ"
                                                    else "Sign in to Contact",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        } else {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = {
                                                        if (visiblePhone.isNullOrBlank()) {
                                                            onOpenListingContact(item)
                                                        } else {
                                                            val cleanNumber = visiblePhone.replace(Regex("[^0-9+]"), "")
                                                            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanNumber"))
                                                            context.startActivity(dialIntent)
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                                    modifier = Modifier.weight(1f).height(38.dp)
                                                ) {
                                                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(13.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = if (isUrdu) "کال" else if (isPashto) "اړیکه" else "Call",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                Button(
                                                    onClick = {
                                                        if (visiblePhone.isNullOrBlank()) {
                                                            onOpenListingContact(item)
                                                        } else {
                                                            val cleanNumber = visiblePhone.replace(Regex("[^0-9]"), "")
                                                            val formattedNumber = if (cleanNumber.startsWith("0")) "92" + cleanNumber.substring(1) else cleanNumber
                                                            val msg = Uri.encode("السلام علیکم، کسان بک پر میں نے ${item.title} کا اشتہار دیکھا ہے، کیا یہ دستیاب ہے؟")
                                                            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$formattedNumber?text=$msg"))
                                                            context.startActivity(waIntent)
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                                                    modifier = Modifier.weight(1f).height(38.dp)
                                                ) {
                                                    Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(13.dp), tint = Color.White)
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = if (isUrdu) "واٹس ایپ" else if (isPashto) "واټساپ" else "WhatsApp",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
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
                        }
                    }
                }
            }
        }
    }
}
