package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppLanguage
import com.example.model.FarmCrop
import com.example.model.KhataEntry
import com.example.model.KhataType
import com.example.ui.components.UndoBanner
import com.example.viewmodel.DeletedKhataUndo
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KhataScreen(
    entries: List<KhataEntry>,
    crops: List<FarmCrop>,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    undoState: DeletedKhataUndo? = null,
    onAddEntryClick: () -> Unit,
    onDeleteEntry: (String) -> Unit,
    onUndoDeleteEntry: () -> Unit = {},
    onDismissUndo: () -> Unit = {},
    onBackClick: () -> Unit,
    onCreateCropClick: () -> Unit = {}
) {
    val isUrdu = appLanguage == AppLanguage.URDU
    val isPashto = appLanguage == AppLanguage.PASHTO

    var selectedCropFilter by remember { mutableStateOf("All Crops") }
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.US) }

    val filteredEntries = remember(entries, selectedCropFilter) {
        if (selectedCropFilter == "All Crops") entries else {
            entries.filter { it.cropName.equals(selectedCropFilter, ignoreCase = true) }
        }
    }

    val totalExpense = remember(filteredEntries) {
        filteredEntries.filter { it.type == KhataType.EXPENSE }.sumOf { it.amount }
    }

    val totalIncome = remember(filteredEntries) {
        filteredEntries.filter { it.type == KhataType.INCOME }.sumOf { it.amount }
    }

    val netProfit = totalIncome - totalExpense

    val cropFilterOptions = remember(crops) {
        listOf("All Crops") + crops.map { it.cropName }.distinct()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isUrdu) "زمین داری کھاتہ" else if (isPashto) "د ځمکه دارۍ حساب" else "Farm Ledger",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isUrdu) "فصلوں کا آمدن اور اخراجات کا ڈیجیٹل رجسٹر"
                            else if (isPashto) "د فصلونو د عاید او لګښتونو ډیجیټل راجستر"
                            else "Digital register of crop income and expenses",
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
                    IconButton(onClick = onAddEntryClick, modifier = Modifier.testTag("add_khata_appbar_button")) {
                        Icon(
                            imageVector = Icons.Default.AddCircle,
                            contentDescription = if (isUrdu) "کھاتہ درج کریں" else if (isPashto) "حساب ثبت کړئ" else "Add Entry",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddEntryClick,
                icon = { Icon(Icons.Default.Add, null) },
                text = {
                    Text(
                        text = if (isUrdu) "کھاتہ درج کریں" else if (isPashto) "حساب ثبت کړئ" else "Add Entry",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_khata_fab")
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
            // KPI Balance Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isUrdu) "خالص نفع یا بچت" else if (isPashto) "خالصه ګټه یا پاتې" else "Net Profit / Balance",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "PKR ${numberFormat.format(netProfit)}",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (netProfit >= 0) Color(0xFF2E7D32) else Color(0xFFD32F2F),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (netProfit >= 0) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (netProfit >= 0) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                                contentDescription = null,
                                tint = if (netProfit >= 0) Color(0xFF2E7D32) else Color(0xFFD32F2F)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                    // 2 Columns: Total Expense & Total Income
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFD32F2F))
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isUrdu) "کل اخراجات" else if (isPashto) "ټول لګښتونه" else "Total Expense",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "PKR ${numberFormat.format(totalExpense)}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFD32F2F),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF2E7D32))
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isUrdu) "کل آمدن" else if (isPashto) "ټول عاید" else "Total Income",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "PKR ${numberFormat.format(totalIncome)}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E7D32),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Crop Filter Chips + Add Crop Plus Chip
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(cropFilterOptions) { option ->
                    val isSelected = option == selectedCropFilter
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCropFilter = option },
                        label = {
                            Text(
                                text = if (option == "All Crops") {
                                    if (isUrdu) "تمام فصلیں" else if (isPashto) "ټول فصلونه" else "All Crops"
                                } else option,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }

                item {
                    AssistChip(
                        onClick = onCreateCropClick,
                        label = {
                            Text(
                                text = if (isUrdu) "نئی فصل" else if (isPashto) "نوی فصل" else "New Crop",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = if (isUrdu) "نئی فصل" else if (isPashto) "نوی فصل" else "Add Crop",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("add_crop_in_khata_row")
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Entries List
            if (filteredEntries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.AccountBalanceWallet, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(54.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (isUrdu) "ابھی کوئی اندراج موجود نہیں" else if (isPashto) "تر اوسه کوم حساب نه دی ثبت شوی" else "No entries recorded yet",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isUrdu) "بیج، کھاد، ٹریکٹر کرایہ یا فصل کی فروخت آسانی سے درج کریں۔"
                            else if (isPashto) "د تخم، سرې، ټراکټور کرایې یا حاصل خرڅلاو په اسانۍ ثبت کړئ."
                            else "Record seed, fertilizer, tractor fuel, or harvest sales simply.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = onAddEntryClick, modifier = Modifier.height(48.dp)) {
                            Text(
                                text = if (isUrdu) "پہلا اندراج کریں" else if (isPashto) "لومړی حساب ثبت کړئ" else "Add First Entry",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredEntries, key = { it.id }) { entry ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (entry.type == KhataType.EXPENSE) Color(0xFFFFEBEE) else Color(0xFFE8F5E9)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (entry.type == KhataType.EXPENSE) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
                                            contentDescription = null,
                                            tint = if (entry.type == KhataType.EXPENSE) Color(0xFFD32F2F) else Color(0xFF2E7D32),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    Spacer(Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = entry.category,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                            ) {
                                                Text(
                                                    text = entry.cropName,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        if (entry.description.isNotBlank()) {
                                            Text(
                                                text = entry.description,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Text(
                                            text = entry.date,
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${if (entry.type == KhataType.EXPENSE) "-" else "+"}PKR ${numberFormat.format(entry.amount)}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (entry.type == KhataType.EXPENSE) Color(0xFFD32F2F) else Color(0xFF2E7D32),
                                        maxLines = 1,
                                        softWrap = false
                                    )

                                    IconButton(
                                        onClick = { onDeleteEntry(entry.id) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("delete_khata_${entry.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = if (isUrdu) "حذف کریں" else if (isPashto) "پاکول" else "Delete entry",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

            val undoLabel = if (isUrdu) "واپس لائیں" else if (isPashto) "بیرته راوړل" else "UNDO"
            val undoMsg = undoState?.let { deleted ->
                val e = deleted.entry
                if (isUrdu) "${e.category} (PKR ${numberFormat.format(e.amount)}) حذف کر دیا گیا"
                else if (isPashto) "${e.category} (PKR ${numberFormat.format(e.amount)}) پاک شو"
                else "${e.category} (PKR ${numberFormat.format(e.amount)}) deleted"
            } ?: ""

            UndoBanner(
                visible = undoState != null,
                undoKey = undoState?.entry?.id,
                message = undoMsg,
                undoLabel = undoLabel,
                onUndo = onUndoDeleteEntry,
                onDismiss = onDismissUndo,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 72.dp)
            )
        }
    }
}
