package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.localization.AppLanguage
import com.example.model.DailyForecastUi
import com.example.model.FarmCrop
import com.example.model.Farmer
import com.example.model.KhataEntry
import com.example.model.KhataType
import com.example.model.WeatherUiState
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    currentUser: Farmer,
    farmCrops: List<FarmCrop>,
    khataEntries: List<KhataEntry>,
    selectedDistrict: String,
    weatherState: WeatherUiState = WeatherUiState(),
    unreadNotifCount: Int,
    appLanguage: AppLanguage,
    onDistrictChange: (String) -> Unit,
    onLocationResolved: (locality: String, lat: Double?, lon: Double?) -> Unit = { loc, _, _ -> onDistrictChange(loc) },
    onRetryWeather: () -> Unit = {},
    onNotificationClick: () -> Unit,
    onOpenPlantDoctor: () -> Unit,
    onOpenMyCrops: () -> Unit,
    onOpenCreateCrop: () -> Unit,
    onOpenKhata: () -> Unit,
    onOpenAddKhataEntry: () -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isLocating by remember { mutableStateOf(false) }
    var weatherExpanded by remember { mutableStateOf(false) }

    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO

    fun resolveCoordinatesAndNotify(lat: Double, lon: Double) {
        coroutineScope.launch {
            val locality = withContext(Dispatchers.IO) {
                try {
                    val geocoder = Geocoder(context, Locale.ENGLISH)
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(lat, lon, 1)
                    addresses?.firstOrNull()?.locality
                        ?: addresses?.firstOrNull()?.subAdminArea
                        ?: addresses?.firstOrNull()?.adminArea
                        ?: selectedDistrict.ifBlank { "Mardan" }
                } catch (_: Exception) {
                    selectedDistrict.ifBlank { "Mardan" }
                }
            }
            onLocationResolved(locality, lat, lon)
            isLocating = false
            Toast.makeText(
                context,
                when {
                    isUrdu -> "مقام اور موسم اپڈیٹ: $locality"
                    isPashto -> "ځای او هوا تازه شوه: $locality"
                    else -> "Weather updated for $locality"
                },
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Real Android Location Permission & FusedLocation Fetch
    @SuppressLint("MissingPermission")
    fun fetchRealDeviceLocation() {
        isLocating = true
        try {
            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
            fusedClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                CancellationTokenSource().token
            ).addOnSuccessListener { fusedLoc ->
                if (fusedLoc != null) {
                    resolveCoordinatesAndNotify(fusedLoc.latitude, fusedLoc.longitude)
                } else {
                    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                    val providers = listOf(
                        LocationManager.GPS_PROVIDER,
                        LocationManager.NETWORK_PROVIDER,
                        LocationManager.PASSIVE_PROVIDER
                    )
                    var bestLocation: Location? = null
                    for (provider in providers) {
                        if (runCatching { locationManager.isProviderEnabled(provider) }.getOrDefault(false)) {
                            val loc = locationManager.getLastKnownLocation(provider)
                            if (loc != null && (bestLocation == null || loc.accuracy < bestLocation.accuracy)) {
                                bestLocation = loc
                            }
                        }
                    }
                    if (bestLocation != null) {
                        resolveCoordinatesAndNotify(bestLocation.latitude, bestLocation.longitude)
                    } else {
                        isLocating = false
                        onRetryWeather()
                        Toast.makeText(
                            context,
                            if (isUrdu) "جی پی ایس فعال کریں" else if (isPashto) "مهرباني وکړئ GPS چالان کړئ" else "Enable GPS to detect exact location",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }.addOnFailureListener {
                isLocating = false
                onRetryWeather()
                Toast.makeText(
                    context,
                    if (isUrdu) "مقام حاصل کرنے میں مسئلہ" else if (isPashto) "د ځای موندلو ستونزه" else "Could not retrieve GPS location",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } catch (_: Exception) {
            isLocating = false
            Toast.makeText(context, "Location error", Toast.LENGTH_SHORT).show()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchRealDeviceLocation()
        } else {
            isLocating = false
            Toast.makeText(
                context,
                if (isUrdu) "مقام کی اجازت درکار ہے"
                else if (isPashto) "د ځای اجازه اړینه ده"
                else "Location permission is required to detect your area",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun requestLocationWithPermission() {
        val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fineGranted || coarseGranted) {
            fetchRealDeviceLocation()
        } else {
            isLocating = true
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Khata calculations
    val totalExpense = remember(khataEntries) {
        khataEntries.filter { it.type == KhataType.EXPENSE }.sumOf { it.amount }
    }
    val totalIncome = remember(khataEntries) {
        khataEntries.filter { it.type == KhataType.INCOME }.sumOf { it.amount }
    }
    val netProfit = totalIncome - totalExpense
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.US) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top App Header Bar
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_kisaan_book_logo),
                                contentDescription = if (isUrdu) "کسان بُک لوگو" else if (isPashto) "د کِسان بُک نښان" else "Kisaan Book Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isUrdu) "کسان بُک" else if (isPashto) "کِسان بُک" else "Kisaan Book",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isUrdu) "زرعی اور مالیاتی مرکز" else if (isPashto) "کرنیز او مالي مرکز" else "Agricultural & Financial Hub",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Location Pill (triggers permission check + GPS detection)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .testTag("home_location_button")
                                    .clickable { requestLocationWithPermission() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = "Location",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = selectedDistrict.ifBlank { "Mardan" },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isLocating) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            // Notification Icon
                            IconButton(
                                onClick = onNotificationClick,
                                modifier = Modifier.testTag("home_notif_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadNotifCount > 0) {
                                            Badge { Text(unreadNotifCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Notifications,
                                        contentDescription = "Notifications",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Live Weather Forecast Section (Open-Meteo API)
        item {
            CompactWeatherCard(
                district = selectedDistrict,
                weatherState = weatherState,
                isUrdu = isUrdu,
                isPashto = isPashto,
                isExpanded = weatherExpanded,
                onToggleExpand = { weatherExpanded = !weatherExpanded },
                onRetry = onRetryWeather
            )
        }

        // 3. Feature 1: Plant Doctor / Crop Problem Scanner
        item {
            PaddingBox {
                FeatureHubCard(
                    title = if (isUrdu) "پودوں کا ڈاکٹر اور بیماری کی تشخیص" else if (isPashto) "د بوټو ډاکټر او د ناروغۍ تشخیص" else "Plant Doctor & Crop Scanner",
                    subtitle = if (isUrdu) "کیمرہ سے پودے یا پتے کی تصویر لیں، فوری بیماری اور علاج جانیں" else if (isPashto) "د کیمرې له لارې د پاڼې انځور واخلئ او سمدستي درملنه وګورئ" else "Take a photo of damaged leaves to detect disease, symptoms, and sprays",
                    icon = Icons.Default.CameraAlt,
                    badgeText = if (isUrdu) "کیمرہ معائنہ" else if (isPashto) "کیمره معاینه" else "Camera Scanner",
                    primaryActionText = if (isUrdu) "فصل معائنہ شروع کریں" else if (isPashto) "د فصل معاینه پیل کړئ" else "Open Plant Doctor",
                    gradientColors = listOf(Color(0xFF2E7D32), Color(0xFF1B5E20)),
                    onClick = onOpenPlantDoctor
                )
            }
        }

        // 4. Feature 2: Crop Planner
        item {
            PaddingBox {
                FarmCropsHubCard(
                    crops = farmCrops,
                    isUrdu = isUrdu,
                    isPashto = isPashto,
                    onOpenAllCrops = onOpenMyCrops,
                    onCreateCrop = onOpenCreateCrop
                )
            }
        }

        // 5. Feature 3: Farm Ledger (Zameen-dari Khata)
        item {
            PaddingBox {
                KhataHubCard(
                    netProfit = netProfit,
                    totalExpense = totalExpense,
                    totalIncome = totalIncome,
                    entryCount = khataEntries.size,
                    numberFormat = numberFormat,
                    isUrdu = isUrdu,
                    isPashto = isPashto,
                    onOpenKhata = onOpenKhata,
                    onAddEntry = onOpenAddKhataEntry
                )
            }
        }

        // 6. Feature 4: Pakistan Crop Calendar (Gregorian, Hijri, Pashtun/Desi)
        item {
            PaddingBox {
                FeatureHubCard(
                    title = if (isUrdu) "پاکستان زرعی کلینڈر" else if (isPashto) "د پاکستان کرنیزه جنتري" else "Pakistan Crop Calendar",
                    subtitle = if (isUrdu) "عیسوی، ہجری اور پشتون کلینڈر کے مطابق بوائی اور کٹائی کے اوقات" else if (isPashto) "د عیسوي، هجري او پښتون جنتري له مخې د کرکېلې وختونه" else "Gregorian, Hijri, and Pashtun sowing calendar with regional guides",
                    icon = Icons.Default.CalendarMonth,
                    badgeText = if (isUrdu) "تین کلینڈر" else if (isPashto) "درې جنترۍ" else "3 Calendars",
                    primaryActionText = if (isUrdu) "زرعی کلینڈر کھولیں" else if (isPashto) "کرنیزه جنتري پرانیزئ" else "Open Calendar",
                    gradientColors = listOf(Color(0xFF00796B), Color(0xFF004D40)),
                    onClick = onOpenCalendar
                )
            }
        }
    }
}

@Composable
private fun PaddingBox(content: @Composable () -> Unit) {
    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
        content()
    }
}

private data class WeatherVisual(
    val icon: ImageVector,
    val tint: Color,
    val badgeBg: Color,
    val labelEn: String,
    val labelUr: String,
    val labelPs: String,
    val tipEn: String,
    val tipUr: String,
    val tipPs: String
)

private fun mapWmoWeather(code: Int, isDay: Boolean = true): WeatherVisual {
    return when (code) {
        0 -> WeatherVisual(
            icon = if (isDay) Icons.Default.WbSunny else Icons.Default.NightsStay,
            tint = Color(0xFFF57C00),
            badgeBg = Color(0xFFFFF3E0),
            labelEn = "Clear Sky",
            labelUr = "صاف موسم",
            labelPs = "صاف هوا",
            tipEn = "Ideal conditions for spraying and harvesting",
            tipUr = "سپرے اور کٹائی کے لیے بہترین موسم",
            tipPs = "د سپرې او راټولولو لپاره غوره هوا"
        )
        1, 2, 3 -> WeatherVisual(
            icon = Icons.Default.WbCloudy,
            tint = Color(0xFF607D8B),
            badgeBg = Color(0xFFECEFF1),
            labelEn = "Partly Cloudy",
            labelUr = "جزوی ابر آلود",
            labelPs = "نیمه ورېځ",
            tipEn = "Good conditions for field work & fertilizing",
            tipUr = "کھیتی باڑی اور کھاد ڈالنے کے لیے موزوں",
            tipPs = "د کروندې کار او سرې اچولو لپاره مناسب"
        )
        45, 48 -> WeatherVisual(
            icon = Icons.Default.Cloud,
            tint = Color(0xFF78909C),
            badgeBg = Color(0xFFECEFF1),
            labelEn = "Foggy",
            labelUr = "دھند",
            labelPs = "غبار",
            tipEn = "Delay morning foliar sprays until fog clears",
            tipUr = "دھند چھٹنے تک صبح کا سپرے مؤخر کریں",
            tipPs = "تر غبار وروسته د سهار سپرې وکړئ"
        )
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> WeatherVisual(
            icon = Icons.Default.WaterDrop,
            tint = Color(0xFF1E88E5),
            badgeBg = Color(0xFFE3F2FD),
            labelEn = "Rainy",
            labelUr = "بارش",
            labelPs = "باران",
            tipEn = "Pause irrigation & pesticide spray before rain",
            tipUr = "بارش سے پہلے آبپاشی اور سپرے روک دیں",
            tipPs = "له باران مخکې اوبه ورکول او سپرې ودروئ"
        )
        71, 73, 75, 77, 85, 86 -> WeatherVisual(
            icon = Icons.Default.AcUnit,
            tint = Color(0xFF0288D1),
            badgeBg = Color(0xFFE1F5FE),
            labelEn = "Snow / Frost",
            labelUr = "سردی اور پالا",
            labelPs = "واوره او یخنۍ",
            tipEn = "Protect sensitive vegetable nurseries from frost",
            tipUr = "نازک سبزیوں کی پنیری کو پالے سے بچائیں",
            tipPs = "نازک سبزيجات له یخنۍ وساتئ"
        )
        95, 96, 99 -> WeatherVisual(
            icon = Icons.Default.Thunderstorm,
            tint = Color(0xFF5E35B1),
            badgeBg = Color(0xFFEDE7F6),
            labelEn = "Thunderstorm",
            labelUr = "آندھی اور طوفان",
            labelPs = "تندر او طوفان",
            tipEn = "Secure farm equipment and avoid spraying",
            tipUr = "زرعی آلات محفوظ رکھیں اور سپرے نہ کریں",
            tipPs = "کرنیز وسایل وساتئ او سپرې مه کوئ"
        )
        else -> WeatherVisual(
            icon = Icons.Default.WbSunny,
            tint = Color(0xFFF57C00),
            badgeBg = Color(0xFFFFF3E0),
            labelEn = "Fair Weather",
            labelUr = "معتدل موسم",
            labelPs = "مناسب هوا",
            tipEn = "Good conditions for field operations",
            tipUr = "کھیتی باڑی کے لیے سازگار موسم",
            tipPs = "د کرنې کارونو لپاره مناسبه هوا"
        )
    }
}

/**
 * Live Weather Forecast Card powered by Open-Meteo API:
 * - Shows real temperature & weather condition for user's district / GPS
 * - Expandable 7-day forecast with Today highlighted
 */
@Composable
fun CompactWeatherCard(
    district: String,
    weatherState: WeatherUiState,
    isUrdu: Boolean,
    isPashto: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onRetry: () -> Unit = {}
) {
    val visual = remember(weatherState.weatherCode, weatherState.isDay) {
        mapWmoWeather(weatherState.weatherCode, weatherState.isDay)
    }
    val todayForecast = weatherState.dailyForecast.firstOrNull()
    val displayTemp = weatherState.currentTempC ?: todayForecast?.tempMaxC

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Main Today Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = visual.badgeBg,
                        modifier = Modifier.size(50.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (weatherState.isLoading && displayTemp == null) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = visual.icon,
                                    contentDescription = visual.labelEn,
                                    tint = visual.tint,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (displayTemp != null) "${displayTemp}°C" else "--°C",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = when {
                                    weatherState.isLoading && displayTemp == null ->
                                        if (isUrdu) "موسم لوڈ ہو رہا ہے..." else if (isPashto) "هوا راځي..." else "Loading forecast..."
                                    weatherState.errorMessage != null && displayTemp == null ->
                                        if (isUrdu) "موسم دستیاب نہیں" else if (isPashto) "هوا نشته" else "Forecast unavailable"
                                    else ->
                                        if (isUrdu) "آج، ${visual.labelUr}" else if (isPashto) "نن، ${visual.labelPs}" else "Today, ${visual.labelEn}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = "${district.ifBlank { weatherState.district }} • " + when {
                                weatherState.errorMessage != null && displayTemp == null ->
                                    if (isUrdu) "دوبارہ کوشش کے لیے ٹیپ کریں" else if (isPashto) "بیا هڅه وکړئ" else "Tap to retry live weather"
                                isUrdu -> visual.tipUr
                                isPashto -> visual.tipPs
                                else -> visual.tipEn
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (weatherState.errorMessage != null && displayTemp == null) {
                    IconButton(onClick = onRetry) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Retry",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    IconButton(onClick = onToggleExpand) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = "Toggle Forecast",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Expandable 7-Day Live Forecast
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isUrdu) "7 دن کی موسمی پیشگوئی" else if (isPashto) "د 7 ورځو د هوا وړاندوینه" else "7-Day Weather Forecast",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (weatherState.windSpeedKmh > 0) {
                            Text(
                                text = if (isUrdu) "ہوا: ${weatherState.windSpeedKmh} کلومیٹر"
                                else if (isPashto) "باد: ${weatherState.windSpeedKmh} ک.م"
                                else "Wind: ${weatherState.windSpeedKmh} km/h",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    if (weatherState.dailyForecast.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (weatherState.isLoading) {
                                    if (isUrdu) "لائیو ڈیٹا لوڈ ہو رہا ہے..." else if (isPashto) "ژوندی معلومات راځي..." else "Fetching live forecast..."
                                } else {
                                    if (isUrdu) "انٹرنیٹ چیک کریں اور دوبارہ کوشش کریں" else if (isPashto) "انټرنیټ وګورئ او بیا هڅه وکړئ" else "Check connection and tap retry"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onRetry) {
                                Text(
                                    text = if (isUrdu) "تازہ کریں" else if (isPashto) "تازه کول" else "Refresh",
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    } else {
                        weatherState.dailyForecast.forEach { dayItem ->
                            val dayVisual = mapWmoWeather(dayItem.weatherCode)
                            val dayLabel = when {
                                isUrdu -> dayItem.dayLabelUr
                                isPashto -> dayItem.dayLabelPs
                                else -> dayItem.dayLabelEn
                            }

                            if (dayItem.isToday) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    ForecastRowContent(
                                        dayLabel = dayLabel,
                                        badgeText = if (isUrdu) "آج" else if (isPashto) "نن" else "Now",
                                        visual = dayVisual,
                                        tempRange = "${dayItem.tempMaxC}°C / ${dayItem.tempMinC}°C",
                                        precipProb = dayItem.precipitationProb,
                                        isHighlighted = true
                                    )
                                }
                            } else {
                                ForecastRowContent(
                                    dayLabel = dayLabel,
                                    badgeText = null,
                                    visual = dayVisual,
                                    tempRange = "${dayItem.tempMaxC}°C / ${dayItem.tempMinC}°C",
                                    precipProb = dayItem.precipitationProb,
                                    isHighlighted = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForecastRowContent(
    dayLabel: String,
    badgeText: String?,
    visual: WeatherVisual,
    tempRange: String,
    precipProb: Int,
    isHighlighted: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isHighlighted) 12.dp else 8.dp, vertical = if (isHighlighted) 8.dp else 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = visual.icon,
                contentDescription = visual.labelEn,
                tint = visual.tint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = dayLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                color = if (isHighlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (precipProb > 0) {
                Text(
                    text = "${precipProb}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF1E88E5),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Text(
                text = tempRange,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                color = if (isHighlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Standard High-Impact Feature Hub Card
 */
@Composable
fun FeatureHubCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeText: String,
    primaryActionText: String,
    gradientColors: List<Color>,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(gradientColors))
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(32.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = gradientColors.first()
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = primaryActionText,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Farm Crops Hub Card (Zameen-dari)
 */
@Composable
fun FarmCropsHubCard(
    crops: List<FarmCrop>,
    isUrdu: Boolean,
    isPashto: Boolean,
    onOpenAllCrops: () -> Unit,
    onCreateCrop: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Agriculture,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isUrdu) "فصل پلانر" else if (isPashto) "د فصل پلانر" else "Crop Planner",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isUrdu) "${crops.size} فصلیں زیر کاشت" else if (isPashto) "${crops.size} فعال فصلونه" else "${crops.size} active crops",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onCreateCrop,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isUrdu) "نئی فصل" else if (isPashto) "نوی فصل" else "Add Crop",
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (crops.isEmpty()) {
                Text(
                    text = if (isUrdu) "ابھی کوئی فصل درج نہیں ہے۔ نئی فصل شامل کریں تاکہ کھاد اور سپرے کی شیڈولنگ مل سکے۔" else if (isPashto) "تر اوسه کوم فصل نشته. نوی فصل اضافه کړئ." else "No crops added yet. Add your crop for tailored nutrients and medicine schedules.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                crops.take(2).forEach { crop ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAllCrops() },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isUrdu || isPashto) "${crop.cropNameUrdu} (${crop.variety})" else "${crop.cropName} (${crop.variety})",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Text(
                                    text = "${crop.areaAcres} " + if (isUrdu) "ایکڑ" else if (isPashto) "ایکړ" else "Acres",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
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

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isUrdu || isPashto) crop.currentStageUrdu else crop.currentStage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Text(
                                    text = if (isUrdu) "${crop.remainingDays} دن باقی" else if (isPashto) "${crop.remainingDays} ورځې پاتې" else "${crop.remainingDays} days left",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenAllCrops,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = if (isUrdu) "فصلوں کی مکمل فہرست دیکھیں" else if (isPashto) "د فصلونو بشپړ مهالویش وګورئ" else "View Crop Planner & Schedules",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Farm Ledger Hub Card (Zameen-dari Khata)
 */
@Composable
fun KhataHubCard(
    netProfit: Long,
    totalExpense: Long,
    totalIncome: Long,
    entryCount: Int,
    numberFormat: NumberFormat,
    isUrdu: Boolean,
    isPashto: Boolean,
    onOpenKhata: () -> Unit,
    onAddEntry: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFE8F5E9),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color(0xFF2E7D32)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isUrdu) "زمین داری کھاتہ" else if (isPashto) "د ځمکه دارۍ حساب" else "Farm Ledger",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isUrdu) "$entryCount اندراجات محفوظ" else if (isPashto) "$entryCount ثبت شوي حسابونه" else "$entryCount recorded entries",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onAddEntry,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isUrdu) "نیا اندراج" else if (isPashto) "نوی اندراج" else "Add Entry",
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Financial Summary KPI Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Expense Box
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = if (isUrdu) "کل خرچ" else if (isPashto) "ټول لګښت" else "Total Expense",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFC62828),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "₨ ${numberFormat.format(totalExpense)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFC62828),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Income Box
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = if (isUrdu) "کل آمدن" else if (isPashto) "ټول عاید" else "Total Income",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF2E7D32),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "₨ ${numberFormat.format(totalIncome)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E7D32),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Net Profit Box
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (netProfit >= 0) Color(0xFFE3F2FD) else Color(0xFFFFEBEE)
                    )
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = if (isUrdu) "خالص نفع" else if (isPashto) "خالصه ګټه" else "Net Profit",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (netProfit >= 0) Color(0xFF1565C0) else Color(0xFFC62828),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "₨ ${numberFormat.format(netProfit)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (netProfit >= 0) Color(0xFF1565C0) else Color(0xFFC62828),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenKhata,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = if (isUrdu) "مکمل کھاتہ و تفصیلات دیکھیں" else if (isPashto) "بشپړ حساب کتاب وګورئ" else "Open Farm Ledger & Reports",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
