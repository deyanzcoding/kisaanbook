package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.CalendarCropData
import com.example.localization.AppLanguage
import com.example.model.CalendarCropGuide
import com.example.model.CalendarType
import com.example.model.MonthInfo
import com.example.model.Province
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ========== DATA & HELPERS ==========

fun getProvinceCropNote(
    crop: String,
    province: Province,
    monthId: Int,
    appLanguage: AppLanguage = AppLanguage.ENGLISH
): String {
    val c = crop.lowercase()
    return when (appLanguage) {
        AppLanguage.URDU -> when {
            c.contains("wheat") -> when (province) {
                Province.SINDH -> if (monthId == 10 || monthId == 11) "زیریں سندھ: 1 تا 20 نومبر بہترین؛ بالائی سندھ: 7 نومبر سے۔" else "سندھ میں عام کاشت نومبر میں مکمل کی جاتی ہے۔"
                Province.KP -> if (monthId == 10) "خیبر پختونخوا میں اگیتی بوائی تقریباً 25 اکتوبر سے شروع کریں۔" else "خیبر پختونخوا میں وسط نومبر تک بوائی مکمل کریں۔"
                Province.PUNJAB -> "پنجاب میں گندم کی بوائی کا بہترین وقت 1 تا 25 نومبر ہے۔"
                else -> "علاقائی موسم کے مطابق اکتوبر تا دسمبر کاشت کریں۔"
            }
            c.contains("cotton") -> when (province) {
                Province.SINDH -> "سندھ میں کپاس کی اگیتی بوائی فروری تا مارچ میں کی جا سکتی ہے۔"
                else -> "پنجاب و دیگر علاقوں میں کپاس کی مرکزی بوائی اپریل تا مئی ہے۔"
            }
            c.contains("rice") -> when (province) {
                Province.SINDH -> "سندھ میں دھان کی پنیری اپریل تا مئی میں پہلے لگائی جاتی ہے۔"
                else -> "پنیری مئی تا جون اور منتقلی جون تا جولائی میں کریں۔"
            }
            c.contains("maize") -> "بہاریہ مکئی فروری تا مارچ اور موسمی مکئی جولائی تا اگست میں بہترین ہے۔"
            else -> "مقامی زرعی توسیعی دفتر کے مطابق زمین کا وتر چیک کر کے بوائی کریں۔"
        }
        AppLanguage.PASHTO -> when {
            c.contains("wheat") -> when (province) {
                Province.SINDH -> if (monthId == 10 || monthId == 11) "سندھ: له 1 تر 20 نومبر د کرلو غوره وخت دی." else "په سندھ کې عمومي کر په نومبر کې کېږي."
                Province.KP -> if (monthId == 10) "په خیبر پښتونخوا کې وختي کر له 25 اکتوبر پیل کړئ." else "په خیبر پښتونخوا کې تر منځني نومبر کر بشپړ کړئ."
                Province.PUNJAB -> "په پنجاب کې د غنمو غوره وخت له 1 تر 25 نومبر دی."
                else -> "د سیمې له هوا سره سم له اکتوبر تر دسمبر وکرئ."
            }
            c.contains("cotton") -> when (province) {
                Province.SINDH -> "په سندھ کې پنبه له فبروري تر مارچ وختي کرل کېدای شي."
                else -> "د پنبې اصلي کر له اپرېل تر مۍ دی."
            }
            c.contains("rice") -> when (province) {
                Province.SINDH -> "په سندھ کې د وریجو بزغلی له اپرېل تر مۍ کرل کېږي."
                else -> "بزغلی په مۍ–جون او نېال په جون–جولای کې ولګوئ."
            }
            c.contains("maize") -> "د پسرلي جوار په فبروري–مارچ او د مني جوار په جولای–اګست کې وکرئ."
            else -> "له کرلو مخکې د سیمه ييزې هوا او خاورې لندبل وګورئ."
        }
        AppLanguage.ENGLISH -> when {
            c.contains("wheat") -> when (province) {
                Province.SINDH -> if (monthId == 10 || monthId == 11) "Lower Sindh: best Nov 1–20. Upper Sindh: from Nov 7." else "Main Sindh sowing finishes in November."
                Province.KP -> if (monthId == 10) "KP: early sowing from Oct 25 recommended in plains." else "KP: complete main sowing by Nov 20 for optimal yield."
                Province.PUNJAB -> "Punjab: prime sowing window is Nov 1–25 across irrigated zones."
                else -> "Oct–Dec depending on altitude and moisture."
            }
            c.contains("cotton") -> when (province) {
                Province.SINDH -> "Sindh allows an earlier cotton start (Feb–Mar in south)."
                else -> "Main sowing window is Apr 1 – May 25 in Punjab and KP."
            }
            c.contains("rice") -> when (province) {
                Province.SINDH -> "Sindh rice nurseries start earlier (Apr–May)."
                else -> "Nursery May–Jun; field transplanting Jun 10 – Jul 25."
            }
            c.contains("maize") -> "Spring Maize: Feb 1 – Mar 15; Autumn/Kharif Maize: Jul 1 – Aug 15."
            else -> "Check field wattar moisture and frost/heat alerts before seedbed prep."
        }
    }
}

fun detectProvince(lat: Double, lon: Double): Province {
    return when {
        lat in 23.5..28.5 && lon in 66.5..71.5 -> Province.SINDH
        lat in 27.5..34.0 && lon in 69.5..75.5 -> Province.PUNJAB
        lat in 31.5..37.0 && lon in 69.0..74.5 -> Province.KP
        lat in 24.5..32.0 && lon in 60.5..70.5 -> Province.BALOCHISTAN
        lat in 33.4..33.9 && lon in 72.8..73.3 -> Province.ISLAMABAD
        else -> Province.UNKNOWN
    }
}

fun getDisplayName(month: MonthInfo, type: CalendarType): String = when (type) {
    CalendarType.GREGORIAN -> month.gregorianName
    CalendarType.PASHTUN -> "${month.pashtoScript}\n${month.pashtoName}"
    CalendarType.HIJRI -> month.hijriName
}

@SuppressLint("MissingPermission")
fun fetchLocation(context: Context, onResult: (Double, Double) -> Unit) {
    try {
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    onResult(location.latitude, location.longitude)
                }
            }
            .addOnFailureListener {
                client.lastLocation.addOnSuccessListener { loc ->
                    if (loc != null) onResult(loc.latitude, loc.longitude)
                }
            }
    } catch (_: Exception) {
    }
}

// ========== MAIN CALENDAR SCREEN ==========

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO

    var selectedType by remember { mutableStateOf(CalendarType.GREGORIAN) }
    var selectedMonth by remember { mutableStateOf<MonthInfo?>(null) }
    var selectedCropGuide by remember { mutableStateOf<CalendarCropGuide?>(null) }
    var province by remember { mutableStateOf(Province.KP) }
    var searchQuery by remember { mutableStateOf("") }
    var locationReady by remember { mutableStateOf(false) }

    val calendarNow = remember { Calendar.getInstance() }
    val currentMonthId = remember(calendarNow) { calendarNow.get(Calendar.MONTH) + 1 }
    val todayFormatted = remember {
        SimpleDateFormat("EEE, MMM d, yyyy", Locale.US).format(Date())
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            fetchLocation(context) { lat, lon ->
                province = detectProvince(lat, lon)
                locationReady = true
            }
        } else {
            locationReady = false
        }
    }

    LaunchedEffect(Unit) {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED) {
            fetchLocation(context) { lat, lon ->
                province = detectProvince(lat, lon)
                locationReady = true
            }
        }
    }

    val locationPrefix = if (isUrdu) "علاقہ:" else if (isPashto) "سیمه:" else "Province:"
    val provinceDisplay = when {
        province == Province.KP && isUrdu -> "خیبر پختونخوا"
        province == Province.KP && isPashto -> "خیبر پښتونخوا"
        province == Province.PUNJAB && isUrdu -> "پنجاب"
        province == Province.PUNJAB && isPashto -> "پنجاب"
        province == Province.SINDH && isUrdu -> "سندھ"
        province == Province.SINDH && isPashto -> "سندھ"
        province == Province.BALOCHISTAN && isUrdu -> "بلوچستان"
        province == Province.BALOCHISTAN && isPashto -> "بلوچستان"
        else -> province.displayName
    }
    val locationStatusText = "$locationPrefix $provinceDisplay"

    val allMonths = CalendarCropData.allMonthsList
    val filteredMonths = remember(searchQuery, allMonths) {
        if (searchQuery.isBlank()) {
            allMonths
        } else {
            allMonths.filter { month ->
                month.baseCrops.any { it.contains(searchQuery, ignoreCase = true) } ||
                    month.cropGuides.any { guide ->
                        guide.name.contains(searchQuery, ignoreCase = true) ||
                            guide.nameUrdu.contains(searchQuery, ignoreCase = true) ||
                            guide.namePashto.contains(searchQuery, ignoreCase = true) ||
                            guide.varieties.any { v -> v.contains(searchQuery, ignoreCase = true) }
                    } ||
                    month.gregorianName.contains(searchQuery, ignoreCase = true) ||
                    month.pashtoName.contains(searchQuery, ignoreCase = true) ||
                    month.dateRangeLabel.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isUrdu) "فصل کیلنڈر" else if (isPashto) "د فصلونو جنتري" else "Crop Calendar",
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isUrdu) "بوائی کی تاریخیں، دورانیہ اور مکمل رہنمائی"
                                else if (isPashto) "د کرلو نېټې، موده او لارښوونې"
                                else "Sowing Dates, Seed Windows & Guides",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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
                    var expanded by remember { mutableStateOf(false) }
                    TextButton(
                        onClick = { expanded = true },
                        modifier = Modifier.testTag("calendar_type_button")
                    ) {
                        Text(
                            text = selectedType.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        CalendarType.values().forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                onClick = {
                                    selectedType = type
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Today's Date & GPS Location Banner
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clickable {
                        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                        if (fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED) {
                            fetchLocation(context) { lat, lon ->
                                province = detectProvince(lat, lon)
                                locationReady = true
                            }
                        } else {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    }
                    .testTag("calendar_location_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = locationStatusText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (locationReady) {
                                    if (isUrdu) "جی پی ایس سے علاقہ اپ ڈیٹ ہو گیا"
                                    else if (isPashto) "د GPS له لارې سیمه وپېژندل شوه"
                                    else "Tap to refresh GPS province"
                                } else {
                                    if (isUrdu) "لوکیشن کی اجازت کے لیے یہاں دبائیں"
                                    else if (isPashto) "د ځای اجازې لپاره دلته کلیک وکړئ"
                                    else "Tap to detect province via GPS"
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Today,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = todayFormatted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calendar_search_input"),
                placeholder = {
                    Text(
                        text = if (isUrdu) "فصل یا بیج تلاش کریں (گندم، کپاس، چاول...)"
                        else if (isPashto) "فصل یا تخم ولټوئ (غنم، پنبه، وريجې...)"
                        else "Search crop or variety (wheat, cotton, maize, okra...)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                shape = RoundedCornerShape(24.dp),
                singleLine = true
            )

            Spacer(Modifier.height(10.dp))

            if (searchQuery.isNotBlank()) {
                Text(
                    text = if (isUrdu) "\"$searchQuery\" سے متعلق مہینے:"
                    else if (isPashto) "د \"$searchQuery\" اړوند میاشتې:"
                    else "Months matching \"$searchQuery\":",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            } else {
                Text(
                    text = if (isUrdu) "تفصیلی تاریخیں اور فصلوں کی رہنمائی دیکھنے کے لیے مہینہ منتخب کریں"
                    else if (isPashto) "د کرلو نېټو او لارښوونو لپاره یوه میاشت وټاکئ"
                    else "Tap any month to view sowing dates, seed window & crop guides",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            // Month grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredMonths, key = { it.id }) { month ->
                    MonthCard(
                        month = month,
                        displayName = getDisplayName(month, selectedType),
                        isCurrent = month.id == currentMonthId,
                        currentMonthLabel = if (isUrdu) "موجودہ مہینہ" else if (isPashto) "اوسنۍ میاشت" else "Current Month",
                        cropsCountLabel = if (isUrdu) "${month.cropGuides.size} فصلیں"
                        else if (isPashto) "${month.cropGuides.size} فصلونه"
                        else "${month.cropGuides.size} Crops",
                        onClick = { selectedMonth = month }
                    )
                }
            }
        }
    }

    // Month Detail Dialog — Lists all clickable crops with sowing dates & seed window duration
    selectedMonth?.let { month ->
        val phaseText = when (appLanguage) {
            AppLanguage.URDU -> month.seasonPhaseUrdu.ifBlank { month.seasonPhase }
            AppLanguage.PASHTO -> month.seasonPhasePashto.ifBlank { month.seasonPhase }
            AppLanguage.ENGLISH -> month.seasonPhase
        }

        Dialog(
            onDismissRequest = { selectedMonth = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .fillMaxHeight(0.84f)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Dialog Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = getDisplayName(month, selectedType).replace("\n", " • "),
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${month.dateRangeLabel} • ${month.hijriName} • $provinceDisplay",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { selectedMonth = null }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isUrdu) "بند کریں" else if (isPashto) "بندول" else "Close"
                            )
                        }
                    }

                    HorizontalDivider()

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (phaseText.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Eco,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = phaseText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (isUrdu) "مکمل تفصیل دیکھنے کے لیے کسی بھی فصل پر کلک کریں:"
                            else if (isPashto) "د بشپړو معلوماتو لپاره په هر فصل کلیک وکړئ:"
                            else "Tap any crop below for seed window & full cultivation guide:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        month.cropGuides.forEach { crop ->
                            val cropTitle = when (appLanguage) {
                                AppLanguage.URDU -> crop.nameUrdu
                                AppLanguage.PASHTO -> crop.namePashto
                                AppLanguage.ENGLISH -> crop.name
                            }
                            val sowingDates = when (appLanguage) {
                                AppLanguage.URDU -> crop.sowingDatesUrdu
                                AppLanguage.PASHTO -> crop.sowingDatesPashto
                                AppLanguage.ENGLISH -> crop.sowingDates
                            }
                            val seedWindowLabel = when (appLanguage) {
                                AppLanguage.URDU -> "بیج کا وقت: ${crop.seedSowingWindowDays} دن"
                                AppLanguage.PASHTO -> "د تخم موده: ${crop.seedSowingWindowDays} ورځې"
                                AppLanguage.ENGLISH -> "${crop.seedSowingWindowDays} Days Seed Window"
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { selectedCropGuide = crop }
                                    .testTag("calendar_crop_${crop.id}"),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = cropTitle,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = crop.category,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }

                                        Spacer(Modifier.height(6.dp))

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.DateRange,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = sowingDates,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }

                                        Spacer(Modifier.height(4.dp))

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = seedWindowLabel,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                            Text(
                                                text = crop.cropDurationDays,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    Spacer(Modifier.width(8.dp))

                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Details",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isUrdu) "زرعی مشورہ: بوائی سے پہلے زمین کی نمی اور موسمی پیشگوئی ضرور چیک کریں۔"
                            else if (isPashto) "کرنیزه مشوره: له کرلو مخکې د خاورې لندبل او د هوا وړاندوینه وګورئ."
                            else "Advisory: Always verify soil moisture and weather forecasts before sowing.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { selectedMonth = null }) {
                            Text(if (isUrdu) "بند کریں" else if (isPashto) "بندول" else "Close")
                        }
                    }
                }
            }
        }
    }

    // Full Crop Cultivation & Seed Guide Dialog
    selectedCropGuide?.let { crop ->
        val monthId = selectedMonth?.id ?: currentMonthId
        CropGuideDetailDialog(
            crop = crop,
            province = province,
            monthId = monthId,
            appLanguage = appLanguage,
            onDismiss = { selectedCropGuide = null }
        )
    }
}

@Composable
private fun CropGuideDetailDialog(
    crop: CalendarCropGuide,
    province: Province,
    monthId: Int,
    appLanguage: AppLanguage,
    onDismiss: () -> Unit
) {
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO

    val cropName = when (appLanguage) {
        AppLanguage.URDU -> crop.nameUrdu
        AppLanguage.PASHTO -> crop.namePashto
        AppLanguage.ENGLISH -> crop.name
    }
    val sowingDates = when (appLanguage) {
        AppLanguage.URDU -> crop.sowingDatesUrdu
        AppLanguage.PASHTO -> crop.sowingDatesPashto
        AppLanguage.ENGLISH -> crop.sowingDates
    }
    val harvestWindow = when (appLanguage) {
        AppLanguage.URDU -> crop.harvestWindowUrdu
        AppLanguage.PASHTO -> crop.harvestWindowPashto
        AppLanguage.ENGLISH -> crop.harvestWindow
    }
    val soilTip = when (appLanguage) {
        AppLanguage.URDU -> crop.soilAndWaterTipUrdu
        AppLanguage.PASHTO -> crop.soilAndWaterTipPashto
        AppLanguage.ENGLISH -> crop.soilAndWaterTip
    }
    val fertTip = when (appLanguage) {
        AppLanguage.URDU -> crop.fertilizerTipUrdu
        AppLanguage.PASHTO -> crop.fertilizerTipPashto
        AppLanguage.ENGLISH -> crop.fertilizerTip
    }
    val provinceNote = getProvinceCropNote(crop.name, province, monthId, appLanguage)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.86f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cropName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${crop.category} • ${province.displayName}",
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

                HorizontalDivider()

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Key Dates & Seed Window Grid (2x2)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CropMetricCard(
                            icon = Icons.Default.DateRange,
                            label = if (isUrdu) "بوائی کی تاریخیں" else if (isPashto) "د کرلو نېټې" else "Sowing Dates",
                            value = sowingDates,
                            modifier = Modifier.weight(1f)
                        )
                        CropMetricCard(
                            icon = Icons.Default.Schedule,
                            label = if (isUrdu) "بیج بوائی کا دورانیہ" else if (isPashto) "د تخم کرلو موده" else "Seed Window",
                            value = if (isUrdu) "${crop.seedSowingWindowDays} دن"
                            else if (isPashto) "${crop.seedSowingWindowDays} ورځې"
                            else "${crop.seedSowingWindowDays} Days",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CropMetricCard(
                            icon = Icons.Default.EventAvailable,
                            label = if (isUrdu) "فصل کا کل دورانیہ" else if (isPashto) "د فصل ټوله موده" else "Crop Duration",
                            value = crop.cropDurationDays,
                            modifier = Modifier.weight(1f)
                        )
                        CropMetricCard(
                            icon = Icons.Default.Agriculture,
                            label = if (isUrdu) "کٹائی کا وقت" else if (isPashto) "د راټولولو وخت" else "Harvest Window",
                            value = harvestWindow,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Seed Rate Card
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Eco,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isUrdu) "شرح بیج فی ایکڑ" else if (isPashto) "د تخم اندازه په جریب" else "Recommended Seed Rate",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = crop.seedRatePerAcre,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    // Recommended Varieties
                    if (crop.varieties.isNotEmpty()) {
                        Text(
                            text = if (isUrdu) "بہترین اقسام (Varieties)"
                            else if (isPashto) "غوره تخمونه"
                            else "Recommended Varieties",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(crop.varieties) { variety ->
                                AssistChip(
                                    onClick = {},
                                    label = {
                                        Text(
                                            text = variety,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // Province Note
                    if (provinceNote.isNotBlank()) {
                        GuidanceSectionCard(
                            icon = Icons.Default.LocationOn,
                            title = if (isUrdu) "صوبائی ہدایت" else if (isPashto) "د سیمې لارښوونه" else "Regional Sowing Note",
                            body = provinceNote
                        )
                    }

                    // Soil & Water
                    GuidanceSectionCard(
                        icon = Icons.Default.WaterDrop,
                        title = if (isUrdu) "زمین و آبپاشی" else if (isPashto) "خاوره او اوبه" else "Soil & Irrigation",
                        body = soilTip
                    )

                    // Fertilizer Tip
                    GuidanceSectionCard(
                        icon = Icons.Default.Science,
                        title = if (isUrdu) "کھاد کا شیڈول" else if (isPashto) "د سرې مهالوېش" else "Fertilizer Guidance",
                        body = fertTip
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text(
                            text = if (isUrdu) "سمجھ گیا" else if (isPashto) "سمه ده" else "Got It",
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

@Composable
private fun CropMetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = label,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun GuidanceSectionCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = CardDefaults.outlinedCardBorder(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = body,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun MonthCard(
    month: MonthInfo,
    displayName: String,
    isCurrent: Boolean,
    currentMonthLabel: String = "Current Month",
    cropsCountLabel: String = "",
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(114.dp)
            .clickable { onClick() }
            .testTag("calendar_month_${month.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrent)
                MaterialTheme.colorScheme.primaryContainer
            else
                MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isCurrent) 3.dp else 1.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (isCurrent) {
                    Text(
                        text = currentMonthLabel,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Text(
                    text = displayName,
                    textAlign = TextAlign.Center,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (month.dateRangeLabel.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = month.dateRangeLabel,
                        fontSize = 9.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (cropsCountLabel.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = cropsCountLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
