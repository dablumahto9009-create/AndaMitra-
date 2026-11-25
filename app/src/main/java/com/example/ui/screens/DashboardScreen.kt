package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Egg
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.EggMath
import com.example.domain.WhatsAppReportFormatter
import com.example.ui.components.AddShedDialog
import com.example.ui.components.EggnixKpiCard
import com.example.ui.components.EmptyShedCard
import com.example.ui.components.LowFeedAlertBanner
import com.example.ui.components.ShedFilterRow
import com.example.ui.theme.AmberEgg
import com.example.ui.theme.AmberEggDark
import com.example.ui.theme.AmberEggLight
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedLight
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBlueLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.FarmUiState
import java.util.Locale

@Composable
fun DashboardScreen(
    state: FarmUiState,
    onSelectShed: (Long?) -> Unit,
    onAddShed: (String, com.example.data.local.LayerBreed, Long, Int, Double) -> Unit,
    onLoadDemoFarm: () -> Unit,
    onNavigateToGodam: () -> Unit,
    onNavigateToVaccines: () -> Unit,
    onLockApp: () -> Unit
) {
    val strings = state.strings
    val context = LocalContext.current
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.prefs.farmName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    val syncBadge = if (state.isGoogleSignedIn) {
                        strings.cloudSyncActiveLabel
                    } else {
                        strings.offlineStorageActive
                    }
                    Text(
                        text = "${EggMath.formatEpochDay(EggMath.todayEpochDay())} • $syncBadge",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.isGoogleSignedIn) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (state.prefs.mpinEnabled && state.prefs.mpin.length == 4) {
                    IconButton(
                        onClick = onLockApp,
                        modifier = Modifier.testTag("dashboard_lock_btn")
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = strings.lockAppNow, tint = EmeraldPrimary)
                    }
                }
            }
        }

        // Shed Selector Chips
        if (state.sheds.isNotEmpty()) {
            item {
                ShedFilterRow(
                    sheds = state.sheds,
                    selectedShedId = state.selectedShedId,
                    strings = strings,
                    onSelectShed = onSelectShed,
                    onAddShedClick = { showAddShedDialog = true }
                )
            }
        }

        // Low Feed Godam Alert Banner (< 10 bags)
        if (state.isLowFeedStock) {
            item {
                LowFeedAlertBanner(
                    bagsRemaining = state.totalFeedBags,
                    strings = strings,
                    onClick = onNavigateToGodam
                )
            }
        }

        // Empty State if no sheds
        if (state.sheds.isEmpty()) {
            item {
                EmptyShedCard(
                    strings = strings,
                    onAddShed = { showAddShedDialog = true },
                    onLoadDemoFarm = onLoadDemoFarm
                )
            }
        } else {
            // 6 Eggnix-Style KPI Cards (3 rows of 2)
            val kpis = state.kpis
            val bd = kpis.todayBreakdown

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EggnixKpiCard(
                        title = strings.todayProduction,
                        value = bd.formatShort(),
                        subtitle = "${EggMath.formatIndianNumber(kpis.todayTotalEggs)} total (${bd.peti} ${strings.petiUnit})",
                        icon = Icons.Default.Egg,
                        accentColor = AmberEggDark,
                        containerTint = AmberEggLight,
                        modifier = Modifier.weight(1f)
                    )
                    EggnixKpiCard(
                        title = strings.liveBirds,
                        value = EggMath.formatIndianNumber(kpis.liveBirds),
                        subtitle = "${strings.mortalityLabel}: ${String.format(Locale.ENGLISH, "%.2f%%", kpis.cumulativeMortalityPct)}",
                        icon = Icons.Default.Pets,
                        accentColor = EmeraldPrimary,
                        containerTint = EmeraldLight,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EggnixKpiCard(
                        title = strings.henDayLayPct,
                        value = String.format(Locale.ENGLISH, "%.1f%%", kpis.todayLayPct),
                        subtitle = if (kpis.todayLayPct >= 88.0) "Peak Lay Zone" else "Active Laying",
                        icon = Icons.AutoMirrored.Filled.ShowChart,
                        accentColor = EmeraldPrimary,
                        containerTint = EmeraldLight,
                        modifier = Modifier.weight(1f)
                    )
                    EggnixKpiCard(
                        title = strings.feedPerBird,
                        value = "${String.format(Locale.ENGLISH, "%.0f", kpis.feedPerBirdGrams)} g",
                        subtitle = "${String.format(Locale.ENGLISH, "%.1f", kpis.todayFeedBags)} ${strings.bagsUnit}",
                        icon = Icons.Default.Grain,
                        accentColor = InfoBlue,
                        containerTint = InfoBlueLight,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EggnixKpiCard(
                        title = strings.costPerEgg,
                        value = String.format(Locale.ENGLISH, "₹%.2f", kpis.costPerEggInr),
                        subtitle = "30-day avg cost",
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accentColor = AmberEggDark,
                        containerTint = AmberEggLight,
                        modifier = Modifier.weight(1f)
                    )
                    val isProfit = kpis.monthNetProfitInr >= 0.0
                    EggnixKpiCard(
                        title = if (isProfit) strings.monthNetProfit else strings.monthNetLoss,
                        value = EggMath.formatInr(kpis.monthNetProfitInr),
                        subtitle = "${strings.totalIncome}: ${EggMath.formatInr(kpis.monthIncomeInr)}",
                        icon = Icons.Default.AccountBalanceWallet,
                        accentColor = if (isProfit) EmeraldPrimary else DangerRed,
                        containerTint = if (isProfit) EmeraldLight else DangerRedLight,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 1-Click Share Daily Report on WhatsApp
            item {
                val scopeTitle = state.sheds.firstOrNull { it.id == state.selectedShedId }?.name
                    ?: strings.allShedsCombined
                Button(
                    onClick = {
                        val msg = WhatsAppReportFormatter.formatDailyReport(
                            language = state.prefs.language,
                            farmName = state.prefs.farmName,
                            scopeTitle = scopeTitle,
                            dateText = EggMath.formatEpochDay(EggMath.todayEpochDay()),
                            kpis = kpis
                        )
                        WhatsAppReportFormatter.shareOnWhatsApp(context, msg)
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("btn_share_whatsapp"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D))
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.shareWhatsApp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Godam Stock & Market Udhaar Quick Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onNavigateToGodam),
                        color = Color.White,
                        border = BorderStroke(1.dp, HairlineOutline)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Inventory2, contentDescription = null, tint = InfoBlue)
                            Column {
                                Text(strings.godamStockLabel, style = MaterialTheme.typography.labelMedium)
                                Text(
                                    "${String.format(Locale.ENGLISH, "%.1f", state.totalFeedBags)} Bags",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onNavigateToVaccines),
                        color = Color.White,
                        border = BorderStroke(1.dp, HairlineOutline)
                    ) {
                        val pendingVaccines = state.vaccinations.count { !it.isCompleted }
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Vaccines, contentDescription = null, tint = AmberEggDark)
                            Column {
                                Text(strings.upcomingVaccines, style = MaterialTheme.typography.labelMedium)
                                Text(
                                    "$pendingVaccines ${strings.dueLabel}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            }

            // Active Sheds Lifecycle Overview
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, HairlineOutline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.shedsManagement, style = MaterialTheme.typography.titleMedium)
                        state.sheds.forEach { shed ->
                            val (wks, days) = EggMath.ageWeeksAndDays(shed.hatchDateEpochDay)
                            val benchmark = EggMath.standardBreedLayCurve(shed.breedEnum, wks)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.background)
                                    .clickable { onSelectShed(shed.id) }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(shed.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${shed.breedEnum.displayName} • ${strings.ageLabel}: $wks ${strings.weeksShort} $days ${strings.daysShort}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "${EggMath.formatIndianNumber(shed.currentLiveBirds)} birds",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = EmeraldPrimary
                                    )
                                    Text(
                                        "Target ${String.format(Locale.ENGLISH, "%.0f%%", benchmark)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberEggDark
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
