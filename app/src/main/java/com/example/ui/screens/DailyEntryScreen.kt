package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.EggMath
import com.example.ui.components.AddShedDialog
import com.example.ui.components.EmptyShedCard
import com.example.ui.theme.AmberEggDark
import com.example.ui.theme.AmberEggLight
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.FarmUiState
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyEntryScreen(
    state: FarmUiState,
    onSaveDailyLog: (
        shedId: Long,
        dateEpochDay: Long,
        goodEggsTotal: Int,
        crackedEggs: Int,
        smallEggs: Int,
        feedBags: Double,
        mortality: Int,
        waterLiters: Double,
        notes: String
    ) -> Unit,
    onDeleteLog: (Long) -> Unit,
    onAddShed: (String, com.example.data.local.LayerBreed, Long, Int, Double) -> Unit,
    onLoadDemoFarm: () -> Unit
) {
    val strings = state.strings
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedShedId by remember(state.sheds) {
        mutableLongStateOf(state.selectedShedId ?: state.sheds.firstOrNull()?.id ?: 0L)
    }
    LaunchedEffect(state.sheds, state.selectedShedId) {
        if (selectedShedId == 0L || state.sheds.none { it.id == selectedShedId }) {
            selectedShedId = state.selectedShedId ?: state.sheds.firstOrNull()?.id ?: 0L
        }
    }

    val today = EggMath.todayEpochDay()
    var dateEpochDay by remember { mutableLongStateOf(today) }
    var showDatePicker by remember { mutableStateOf(false) }

    var petiText by remember { mutableStateOf("") }
    var traysText by remember { mutableStateOf("") }
    var looseText by remember { mutableStateOf("") }
    var crackedText by remember { mutableStateOf("") }
    var smallText by remember { mutableStateOf("") }
    var feedBagsText by remember { mutableStateOf("") }
    var mortalityText by remember { mutableStateOf("0") }
    var waterText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var showAddShedDialog by remember { mutableStateOf(false) }

    if (showAddShedDialog) {
        AddShedDialog(
            strings = strings,
            onDismiss = { showAddShedDialog = false },
            onSave = { name, breed, hatch, birds, cost ->
                onAddShed(name, breed, hatch, birds, cost)
                showAddShedDialog = false
            }
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateEpochDay * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        dateEpochDay = EggMath.epochDayFromUtcMillis(ms)
                    }
                    showDatePicker = false
                }) { Text(strings.saveBtn) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(strings.cancelBtn) } }
        ) { DatePicker(state = pickerState) }
    }

    val peti = petiText.toIntOrNull() ?: 0
    val trays = traysText.toIntOrNull() ?: 0
    val loose = looseText.toIntOrNull() ?: 0
    val totalGoodEggs = EggMath.toEggs(peti, trays, loose)
    val selectedShed = state.sheds.firstOrNull { it.id == selectedShedId }
    val feedBags = feedBagsText.toDoubleOrNull() ?: 0.0
    val gramsPerBird = if (selectedShed != null && selectedShed.currentLiveBirds > 0 && feedBags > 0.0) {
        (feedBags * EggMath.KG_PER_BAG * 1000.0) / selectedShed.currentLiveBirds
    } else 0.0

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(strings.quickDailyEntryTitle, style = MaterialTheme.typography.headlineSmall)
            }

            if (state.sheds.isEmpty()) {
                item {
                    EmptyShedCard(
                        strings = strings,
                        onAddShed = { showAddShedDialog = true },
                        onLoadDemoFarm = onLoadDemoFarm
                    )
                }
            } else {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, HairlineOutline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Shed Selector
                            Text(strings.selectShed, style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                state.sheds.forEach { shed ->
                                    FilterChip(
                                        selected = shed.id == selectedShedId,
                                        onClick = { selectedShedId = shed.id },
                                        label = { Text("${shed.name} (${shed.currentLiveBirds})") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldPrimary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }

                            // Date Quick Chips
                            Text(strings.selectDate, style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                FilterChip(
                                    selected = dateEpochDay == today,
                                    onClick = { dateEpochDay = today },
                                    label = { Text(strings.todayChip) }
                                )
                                FilterChip(
                                    selected = dateEpochDay == today - 1,
                                    onClick = { dateEpochDay = today - 1 },
                                    label = { Text(strings.yesterdayChip) }
                                )
                                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(EggMath.formatShortDay(dateEpochDay), fontSize = 12.sp)
                                }
                            }

                            // Good Eggs (Peti / Trays / Loose)
                            Text(strings.goodEggsSection, style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = petiText,
                                    onValueChange = { petiText = it.filter(Char::isDigit) },
                                    label = { Text("${strings.petiUnit} (210)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("entry_peti_input")
                                )
                                OutlinedTextField(
                                    value = traysText,
                                    onValueChange = { traysText = it.filter(Char::isDigit) },
                                    label = { Text("${strings.trayUnit} (30)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("entry_tray_input")
                                )
                                OutlinedTextField(
                                    value = looseText,
                                    onValueChange = { looseText = it.filter(Char::isDigit) },
                                    label = { Text(strings.looseUnit) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("entry_loose_input")
                                )
                            }

                            // Auto-conversion badge
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AmberEggLight)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.totalEggsCalculated, style = MaterialTheme.typography.labelLarge, color = AmberEggDark)
                                val normalized = EggMath.fromEggs(totalGoodEggs)
                                Text(
                                    "${EggMath.formatIndianNumber(totalGoodEggs)} (${normalized.formatShort()})",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberEggDark
                                )
                            }

                            // Cracked & Small Eggs
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = crackedText,
                                    onValueChange = { crackedText = it.filter(Char::isDigit) },
                                    label = { Text(strings.crackedEggs) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = smallText,
                                    onValueChange = { smallText = it.filter(Char::isDigit) },
                                    label = { Text(strings.smallPulletEggs) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Feed Bags & Mortality
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = feedBagsText,
                                    onValueChange = { feedBagsText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                    label = { Text(strings.feedBagsConsumed) },
                                    supportingText = {
                                        if (gramsPerBird > 0.0) {
                                            Text("${String.format(Locale.ENGLISH, "%.0f", gramsPerBird)} g/bird")
                                        }
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("entry_feed_bags_input")
                                )
                                OutlinedTextField(
                                    value = mortalityText,
                                    onValueChange = { mortalityText = it.filter(Char::isDigit) },
                                    label = { Text(strings.mortalityCount) },
                                    supportingText = {
                                        val m = mortalityText.toIntOrNull() ?: 0
                                        if (selectedShed != null && m > 0) {
                                            Text("Live: ${(selectedShed.currentLiveBirds - m).coerceAtLeast(0)}")
                                        }
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("entry_mortality_input")
                                )
                            }

                            // Water & Notes
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = waterText,
                                    onValueChange = { waterText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                    label = { Text(strings.waterLiters) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = notesText,
                                    onValueChange = { notesText = it },
                                    label = { Text(strings.notesOptional) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.4f)
                                )
                            }

                            Button(
                                onClick = {
                                    if (selectedShedId != 0L) {
                                        onSaveDailyLog(
                                            selectedShedId,
                                            dateEpochDay,
                                            totalGoodEggs,
                                            crackedText.toIntOrNull() ?: 0,
                                            smallText.toIntOrNull() ?: 0,
                                            feedBags,
                                            mortalityText.toIntOrNull() ?: 0,
                                            waterText.toDoubleOrNull() ?: 0.0,
                                            notesText
                                        )
                                        petiText = ""
                                        traysText = ""
                                        looseText = ""
                                        crackedText = ""
                                        smallText = ""
                                        feedBagsText = ""
                                        mortalityText = "0"
                                        waterText = ""
                                        notesText = ""
                                        focusManager.clearFocus()
                                        scope.launch { snackbarHostState.showSnackbar(strings.logSavedToast) }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("btn_save_daily_log")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.saveDailyLog, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Recent Entries List
                item {
                    Text(strings.recentLogs, style = MaterialTheme.typography.titleMedium)
                }

                val shedMap = state.sheds.associateBy { it.id }
                items(state.dailyLogs.take(25), key = { it.id }) { log ->
                    val shed = shedMap[log.shedId]
                    val bd = EggMath.fromEggs(log.goodEggsTotal)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, HairlineOutline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "${shed?.name ?: "Shed"} • ${EggMath.formatEpochDay(log.dateEpochDay)}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    "🥚 ${bd.formatShort()} (${log.totalAllEggs})  |  🥣 ${log.feedBagsConsumed} bags  |  ⚠️ ${log.mortalityCount} mort",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    color = EmeraldPrimary
                                )
                                if (log.notes.isNotBlank()) {
                                    Text(log.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = { onDeleteLog(log.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = strings.deleteBtn, tint = DangerRed)
                            }
                        }
                    }
                }
            }
        }
    }
}
