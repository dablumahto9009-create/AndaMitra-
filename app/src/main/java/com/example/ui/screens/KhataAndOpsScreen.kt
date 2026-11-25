package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.EggGrade
import com.example.data.local.ExpenseCategory
import com.example.data.local.RateType
import com.example.domain.EggMath
import com.example.i18n.AppLanguage
import com.example.ui.components.LowFeedAlertBanner
import com.example.ui.theme.AmberEggDark
import com.example.ui.theme.AmberEggLight
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.FarmUiState
import com.example.ui.viewmodel.TraderSummary
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KhataAndOpsScreen(
    state: FarmUiState,
    initialSubTab: Int = 0,
    onRecordSale: (
        dateEpochDay: Long,
        traderName: String,
        traderPhone: String,
        grade: EggGrade,
        peti: Int,
        trays: Int,
        loose: Int,
        rateType: RateType,
        rateInr: Double,
        amountPaid: Double,
        notes: String
    ) -> Unit,
    onDeleteSale: (Long) -> Unit,
    onRecordTraderPayment: (traderName: String, amountInr: Double, notes: String) -> Unit,
    onAddFeedStock: (dateEpochDay: Long, feedType: String, bags: Double, notes: String) -> Unit,
    onRecordExpense: (
        dateEpochDay: Long,
        shedId: Long?,
        category: ExpenseCategory,
        amountInr: Double,
        feedBagsPurchased: Double,
        feedType: String,
        description: String
    ) -> Unit,
    onDeleteExpense: (Long) -> Unit
) {
    val strings = state.strings
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            val tabs = listOf(strings.subTabSalesKhata, strings.subTabFeedGodam, strings.subTabExpenses)
            tabs.forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                    modifier = Modifier.testTag("khata_subtab_$idx")
                ) {
                    Text(label, maxLines = 1, fontSize = 12.sp)
                }
            }
        }

        when (subTab) {
            0 -> SalesAndUdhaarSection(
                state = state,
                onRecordSale = onRecordSale,
                onDeleteSale = onDeleteSale,
                onRecordTraderPayment = onRecordTraderPayment
            )
            1 -> FeedGodamSection(
                state = state,
                onAddFeedStock = onAddFeedStock
            )
            else -> ExpensesSection(
                state = state,
                onRecordExpense = onRecordExpense,
                onDeleteExpense = onDeleteExpense
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SalesAndUdhaarSection(
    state: FarmUiState,
    onRecordSale: (Long, String, String, EggGrade, Int, Int, Int, RateType, Double, Double, String) -> Unit,
    onDeleteSale: (Long) -> Unit,
    onRecordTraderPayment: (String, Double, String) -> Unit
) {
    val strings = state.strings
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var traderName by remember { mutableStateOf("") }
    var traderPhone by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf(EggGrade.STANDARD) }
    var petiText by remember { mutableStateOf("") }
    var trayText by remember { mutableStateOf("") }
    var looseText by remember { mutableStateOf("") }
    var rateType by remember { mutableStateOf(RateType.PER_TRAY) }
    var rateText by remember { mutableStateOf("165") }
    var paidText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }

    var paymentTarget by remember { mutableStateOf<TraderSummary?>(null) }

    if (paymentTarget != null) {
        val target = paymentTarget!!
        var payAmt by remember { mutableStateOf(target.pendingUdhaarInr.toInt().toString()) }
        var payNotes by remember { mutableStateOf("Cash / UPI Received") }
        AlertDialog(
            onDismissRequest = { paymentTarget = null },
            title = { Text("${strings.recordPaymentReceived}: ${target.traderName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${strings.pendingUdhaar}: ${EggMath.formatInr(target.pendingUdhaarInr)}")
                    OutlinedTextField(
                        value = payAmt,
                        onValueChange = { payAmt = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(strings.amountInr) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("dialog_payment_amount")
                    )
                    OutlinedTextField(
                        value = payNotes,
                        onValueChange = { payNotes = it },
                        label = { Text(strings.notesOptional) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = payAmt.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) {
                            onRecordTraderPayment(target.traderName, amt, payNotes)
                            Toast.makeText(context, strings.logSavedToast, Toast.LENGTH_SHORT).show()
                        }
                        paymentTarget = null
                    },
                    modifier = Modifier.testTag("dialog_payment_confirm")
                ) { Text(strings.saveBtn) }
            },
            dismissButton = {
                TextButton(onClick = { paymentTarget = null }) { Text(strings.cancelBtn) }
            }
        )
    }

    val peti = petiText.toIntOrNull() ?: 0
    val trays = trayText.toIntOrNull() ?: 0
    val loose = looseText.toIntOrNull() ?: 0
    val totalEggs = EggMath.toEggs(peti, trays, loose)
    val rate = rateText.toDoubleOrNull() ?: 0.0
    val totalBill = when (rateType) {
        RateType.PER_TRAY -> (totalEggs / EggMath.EGGS_PER_TRAY.toDouble()) * rate
        RateType.PER_PETI -> (totalEggs / EggMath.EGGS_PER_PETI.toDouble()) * rate
    }
    val paid = paidText.toDoubleOrNull() ?: 0.0
    val pending = (totalBill - paid).coerceAtLeast(0.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Total Market Udhaar Banner
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = AmberEggLight),
                border = BorderStroke(1.dp, AmberEggDark.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.totalPendingUdhaar, style = MaterialTheme.typography.titleMedium, color = AmberEggDark)
                    Text(
                        EggMath.formatInr(state.totalMarketUdhaar),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = AmberEggDark
                    )
                }
            }
        }

        // New Egg Sale Form
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, HairlineOutline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.newEggSale, style = MaterialTheme.typography.titleMedium)

                    // Quick existing trader chips
                    if (state.traderSummaries.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.traderSummaries.take(8).forEach { t ->
                                FilterChip(
                                    selected = traderName.equals(t.traderName, ignoreCase = true),
                                    onClick = {
                                        traderName = t.traderName
                                        if (t.phone.isNotBlank()) traderPhone = t.phone
                                    },
                                    label = { Text(t.traderName) }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = traderName,
                            onValueChange = { traderName = it },
                            label = { Text(strings.traderName) },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f).testTag("sale_trader_name")
                        )
                        OutlinedTextField(
                            value = traderPhone,
                            onValueChange = { traderPhone = it.filter(Char::isDigit).take(10) },
                            label = { Text(strings.traderPhone) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Grade Chips
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EggGrade.entries.forEach { g ->
                            val label = when (state.prefs.language) {
                                AppLanguage.HINDI -> g.labelHi
                                AppLanguage.HINGLISH -> g.labelHinglish
                                AppLanguage.ENGLISH -> g.labelEn
                            }
                            FilterChip(
                                selected = grade == g,
                                onClick = { grade = g },
                                label = { Text(label, fontSize = 12.sp) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = petiText,
                            onValueChange = { petiText = it.filter(Char::isDigit) },
                            label = { Text(strings.petiUnit) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("sale_peti_input")
                        )
                        OutlinedTextField(
                            value = trayText,
                            onValueChange = { trayText = it.filter(Char::isDigit) },
                            label = { Text(strings.trayUnit) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = looseText,
                            onValueChange = { looseText = it.filter(Char::isDigit) },
                            label = { Text(strings.looseUnit) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(
                            selected = rateType == RateType.PER_TRAY,
                            onClick = { rateType = RateType.PER_TRAY },
                            label = { Text(strings.ratePerTray, fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = rateType == RateType.PER_PETI,
                            onClick = { rateType = RateType.PER_PETI },
                            label = { Text(strings.ratePerPeti, fontSize = 11.sp) }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = rateText,
                            onValueChange = { rateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text(if (rateType == RateType.PER_TRAY) strings.ratePerTray else strings.ratePerPeti) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("sale_rate_input")
                        )
                        OutlinedTextField(
                            value = paidText,
                            onValueChange = { paidText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text(strings.amountPaid) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("sale_paid_input")
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldLight)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${strings.totalBill}: ${EggMath.formatInr(totalBill)}", fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                        Text("${strings.pendingUdhaar}: ${EggMath.formatInr(pending)}", fontWeight = FontWeight.Bold, color = AmberEggDark)
                    }

                    Button(
                        onClick = {
                            if (totalEggs > 0 && rate > 0.0) {
                                onRecordSale(
                                    EggMath.todayEpochDay(),
                                    traderName,
                                    traderPhone,
                                    grade,
                                    peti,
                                    trays,
                                    loose,
                                    rateType,
                                    rate,
                                    paid,
                                    notesText
                                )
                                petiText = ""
                                trayText = ""
                                looseText = ""
                                paidText = ""
                                notesText = ""
                                focusManager.clearFocus()
                                Toast.makeText(context, strings.logSavedToast, Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = totalEggs > 0 && rate > 0.0,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_save_sale")
                    ) {
                        Text(strings.saveSale)
                    }
                }
            }
        }

        // Trader Udhaar Khata Ledger
        if (state.traderSummaries.isNotEmpty()) {
            item {
                Text(strings.traderLedger, style = MaterialTheme.typography.titleMedium)
            }
            items(state.traderSummaries, key = { it.traderName }) { trader ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, HairlineOutline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(trader.traderName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Total Bill: ${EggMath.formatInr(trader.totalBilledInr)} • Paid: ${EggMath.formatInr(trader.totalPaidInr)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = EggMath.formatInr(trader.pendingUdhaarInr),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (trader.pendingUdhaarInr > 0.5) DangerRed else EmeraldPrimary
                            )
                        }
                        if (trader.pendingUdhaarInr > 0.5) {
                            OutlinedButton(
                                onClick = { paymentTarget = trader },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_collect_${trader.traderName}")
                            ) {
                                Icon(Icons.Default.Payments, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.recordPaymentReceived)
                            }
                        }
                    }
                }
            }
        }

        // Recent Egg Sales
        if (state.eggSales.isNotEmpty()) {
            item {
                Text(strings.recentLogs, style = MaterialTheme.typography.titleMedium)
            }
            items(state.eggSales.take(20), key = { it.id }) { sale ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, HairlineOutline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${sale.traderName} • ${EggMath.formatEpochDay(sale.dateEpochDay)}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${sale.petiCount}P ${sale.trayCount}T ${sale.looseCount}L • Bill ${EggMath.formatInr(sale.totalBillInr)} • Due ${EggMath.formatInr(sale.pendingUdhaarInr)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteSale(sale.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = strings.deleteBtn, tint = DangerRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedGodamSection(
    state: FarmUiState,
    onAddFeedStock: (dateEpochDay: Long, feedType: String, bags: Double, notes: String) -> Unit
) {
    val strings = state.strings
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var feedType by remember { mutableStateOf("Layer Mash") }
    var bagsText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (state.isLowFeedStock) {
            item {
                LowFeedAlertBanner(
                    bagsRemaining = state.totalFeedBags,
                    strings = strings,
                    onClick = {}
                )
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, HairlineOutline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(strings.currentGodamStock, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${String.format(Locale.ENGLISH, "%.0f", state.totalFeedKg)} kg",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "${String.format(Locale.ENGLISH, "%.1f", state.totalFeedBags)} ${strings.bagsUnit}",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = if (state.totalFeedBags < EggMath.LOW_FEED_ALERT_BAGS) DangerRed else EmeraldPrimary
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, HairlineOutline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.addFeedStock, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = feedType,
                            onValueChange = { feedType = it },
                            label = { Text(strings.feedType) },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = bagsText,
                            onValueChange = { bagsText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text(strings.bagsUnit) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("godam_add_bags_input")
                        )
                    }
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text(strings.notesOptional) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val bags = bagsText.toDoubleOrNull() ?: 0.0
                            if (bags > 0.0) {
                                onAddFeedStock(EggMath.todayEpochDay(), feedType, bags, notesText)
                                bagsText = ""
                                notesText = ""
                                focusManager.clearFocus()
                                Toast.makeText(context, strings.logSavedToast, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_add_godam_stock")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.addFeedStock)
                    }
                }
            }
        }

        items(state.feedTransactions.take(30), key = { it.id }) { tx ->
            val isIn = tx.deltaKg >= 0
            val bags = tx.deltaKg / EggMath.KG_PER_BAG
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, HairlineOutline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${tx.feedType} • ${EggMath.formatEpochDay(tx.dateEpochDay)}", style = MaterialTheme.typography.titleSmall)
                        if (tx.notes.isNotBlank()) {
                            Text(tx.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text(
                        text = "${if (isIn) "+" else ""}${String.format(Locale.ENGLISH, "%.1f", bags)} bags",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (isIn) EmeraldPrimary else InfoBlue
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpensesSection(
    state: FarmUiState,
    onRecordExpense: (Long, Long?, ExpenseCategory, Double, Double, String, String) -> Unit,
    onDeleteExpense: (Long) -> Unit
) {
    val strings = state.strings
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var category by remember { mutableStateOf(ExpenseCategory.FEED) }
    var catExpanded by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var feedBagsText by remember { mutableStateOf("") }
    var feedTypeText by remember { mutableStateOf("Layer Mash") }
    var descText by remember { mutableStateOf("") }

    fun catLabel(c: ExpenseCategory): String = when (state.prefs.language) {
        AppLanguage.HINDI -> c.labelHi
        AppLanguage.HINGLISH -> c.labelHinglish
        AppLanguage.ENGLISH -> c.labelEn
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, HairlineOutline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.recordExpense, style = MaterialTheme.typography.titleMedium)

                    ExposedDropdownMenuBox(
                        expanded = catExpanded,
                        onExpandedChange = { catExpanded = !catExpanded }
                    ) {
                        OutlinedTextField(
                            value = catLabel(category),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.categoryLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = catExpanded,
                            onDismissRequest = { catExpanded = false }
                        ) {
                            ExpenseCategory.entries.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text(catLabel(c)) },
                                    onClick = {
                                        category = c
                                        catExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(strings.amountInr) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("expense_amount_input")
                    )

                    if (category == ExpenseCategory.FEED) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = feedBagsText,
                                onValueChange = { feedBagsText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text(strings.bagsPurchasedOptional) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("expense_feed_bags_input")
                            )
                            OutlinedTextField(
                                value = feedTypeText,
                                onValueChange = { feedTypeText = it },
                                label = { Text(strings.feedType) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = descText,
                        onValueChange = { descText = it },
                        label = { Text(strings.notesOptional) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            if (amt > 0.0) {
                                onRecordExpense(
                                    EggMath.todayEpochDay(),
                                    state.selectedShedId,
                                    category,
                                    amt,
                                    feedBagsText.toDoubleOrNull() ?: 0.0,
                                    feedTypeText,
                                    descText
                                )
                                amountText = ""
                                feedBagsText = ""
                                descText = ""
                                focusManager.clearFocus()
                                Toast.makeText(context, strings.logSavedToast, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_save_expense")
                    ) {
                        Text(strings.recordExpense)
                    }
                }
            }
        }

        items(state.expenses.take(30), key = { it.id }) { exp ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, HairlineOutline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${catLabel(exp.categoryEnum)} • ${EggMath.formatEpochDay(exp.dateEpochDay)}", style = MaterialTheme.typography.titleSmall)
                        if (exp.description.isNotBlank() || exp.feedBagsPurchased > 0.0) {
                            Text(
                                buildString {
                                    if (exp.feedBagsPurchased > 0.0) append("${exp.feedBagsPurchased} bags • ")
                                    append(exp.description)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        EggMath.formatInr(exp.amountInr),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = DangerRed
                    )
                    IconButton(onClick = { onDeleteExpense(exp.id) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = strings.deleteBtn, tint = DangerRed)
                    }
                }
            }
        }
    }
}
