package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.LayerBreed
import com.example.data.local.ShedEntity
import com.example.domain.EggMath
import com.example.i18n.AppStrings
import com.example.ui.theme.AmberEgg
import com.example.ui.theme.AmberEggDark
import com.example.ui.theme.AmberEggLight
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedLight
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale

@Composable
fun ShedFilterRow(
    sheds: List<ShedEntity>,
    selectedShedId: Long?,
    strings: AppStrings,
    onSelectShed: (Long?) -> Unit,
    onAddShedClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = selectedShedId == null,
            onClick = { onSelectShed(null) },
            label = { Text(strings.allShedsCombined, maxLines = 1) },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = EmeraldPrimary,
                selectedLabelColor = Color.White
            ),
            modifier = Modifier.testTag("chip_all_sheds")
        )
        sheds.forEach { shed ->
            val (wks, _) = EggMath.ageWeeksAndDays(shed.hatchDateEpochDay)
            FilterChip(
                selected = selectedShedId == shed.id,
                onClick = { onSelectShed(shed.id) },
                label = { Text("${shed.name} (${wks}w)", maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldPrimary,
                    selectedLabelColor = Color.White
                ),
                modifier = Modifier.testTag("chip_shed_${shed.id}")
            )
        }
        if (onAddShedClick != null) {
            OutlinedButton(
                onClick = onAddShedClick,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_quick_add_shed")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.addShed, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.addShed, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun LowFeedAlertBanner(
    bagsRemaining: Double,
    strings: AppStrings,
    onClick: () -> Unit
) {
    val bagsStr = String.format(Locale.ENGLISH, "%.1f", bagsRemaining)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("low_feed_alert_banner"),
        color = DangerRedLight,
        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(DangerRed),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Warning, contentDescription = strings.lowFeedAlertTitle, tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${strings.lowFeedAlertTitle} ($bagsStr ${strings.bagsUnit})",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color(0xFF7F1D1D)
                )
                Text(
                    text = strings.lowFeedAlertDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF991B1B)
                )
            }
        }
    }
}

@Composable
fun EggnixKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color = EmeraldPrimary,
    containerTint: Color = EmeraldLight,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, HairlineOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(containerTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyShedCard(
    strings: AppStrings,
    onAddShed: () -> Unit,
    onLoadDemoFarm: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, HairlineOutline)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_shed),
                contentDescription = strings.emptyShedTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = strings.emptyShedTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.emptyShedDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAddShed,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("empty_add_shed_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.addShed)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onLoadDemoFarm,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("empty_load_demo_button"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberEggDark),
                border = BorderStroke(1.dp, AmberEgg)
            ) {
                Text(strings.loadSampleFarm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddShedDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (name: String, breed: LayerBreed, hatchEpochDay: Long, initialBirds: Int, costInr: Double) -> Unit
) {
    var name by remember { mutableStateOf("Shed 1") }
    var breed by remember { mutableStateOf(LayerBreed.BV300) }
    var breedExpanded by remember { mutableStateOf(false) }
    var hatchEpochDay by remember { mutableLongStateOf(EggMath.todayEpochDay() - (22 * 7)) }
    var showDatePicker by remember { mutableStateOf(false) }
    var birdsText by remember { mutableStateOf("5000") }
    var costText by remember { mutableStateOf("1100000") }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = hatchEpochDay * 86_400_000L
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        hatchEpochDay = EggMath.epochDayFromUtcMillis(millis)
                    }
                    showDatePicker = false
                }) { Text(strings.saveBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancelBtn) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    val (ageW, ageD) = EggMath.ageWeeksAndDays(hatchEpochDay)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addShed, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.shedName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dialog_shed_name")
                )
                ExposedDropdownMenuBox(
                    expanded = breedExpanded,
                    onExpandedChange = { breedExpanded = !breedExpanded }
                ) {
                    OutlinedTextField(
                        value = breed.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.breed) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = breedExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = breedExpanded,
                        onDismissRequest = { breedExpanded = false }
                    ) {
                        LayerBreed.entries.forEach { b ->
                            DropdownMenuItem(
                                text = { Text("${b.displayName} (Peak ${b.peakLayPct}%)") },
                                onClick = {
                                    breed = b
                                    breedExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("${strings.hatchDate}: ${EggMath.formatEpochDay(hatchEpochDay)} (${ageW}w ${ageD}d)")
                }
                OutlinedTextField(
                    value = birdsText,
                    onValueChange = { birdsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(strings.initialBirds) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dialog_shed_birds")
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(strings.birdCostInr) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val birds = birdsText.toIntOrNull()?.coerceAtLeast(1) ?: 1000
                    val cost = costText.toDoubleOrNull() ?: 0.0
                    onSave(name.ifBlank { "Shed 1" }, breed, hatchEpochDay, birds, cost)
                },
                modifier = Modifier.testTag("dialog_shed_save")
            ) {
                Text(strings.saveBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelBtn) }
        }
    )
}
