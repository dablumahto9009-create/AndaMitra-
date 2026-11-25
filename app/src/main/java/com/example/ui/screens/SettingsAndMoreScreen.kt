package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.signOutGoogle
import com.example.data.local.LayerBreed
import com.example.data.local.ShedEntity
import com.example.data.local.VaccinationEntity
import com.example.domain.EggMath
import com.example.i18n.AppLanguage
import com.example.ui.components.AddShedDialog
import com.example.ui.theme.AmberEggDark
import com.example.ui.theme.AmberEggLight
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedLight
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HairlineOutline
import com.example.ui.viewmodel.FarmUiState
import com.google.firebase.auth.FirebaseUser

@Composable
fun SettingsAndMoreScreen(
    state: FarmUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onAddShed: (String, LayerBreed, Long, Int, Double) -> Unit,
    onDeleteShed: (ShedEntity) -> Unit,
    onToggleVaccineDone: (VaccinationEntity) -> Unit,
    onAddCustomVaccine: (Long, String, String, Long) -> Unit,
    onUpdateMpin: (String, Boolean) -> Unit,
    onLockAppNow: () -> Unit,
    onGenerateJsonBackup: () -> String,
    onGenerateCsvBackup: () -> String,
    onSaveOptionalGeminiKeyNote: (String) -> Unit,
    onGoogleSignInSuccess: (FirebaseUser?) -> Unit,
    onGoogleSignOutSuccess: () -> Unit,
    onSyncNow: () -> Unit
) {
    val strings = state.strings
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var showAddShedDialog by remember { mutableStateOf(false) }
    var showChangeMpinDialog by remember { mutableStateOf(false) }
    var showAddVaccineDialog by remember { mutableStateOf(false) }
    var isGoogleSigningIn by remember { mutableStateOf(false) }
    var googleError by remember { mutableStateOf<String?>(null) }
    var geminiNote by remember(state.prefs.optionalGeminiKeyNote) {
        mutableStateOf(state.prefs.optionalGeminiKeyNote)
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onGenerateJsonBackup().toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "JSON Backup Saved", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onGenerateCsvBackup().toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "Excel CSV Exported", Toast.LENGTH_SHORT).show()
            }
        }
    }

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

    if (showChangeMpinDialog) {
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showChangeMpinDialog = false },
            title = { Text(strings.changeMpin) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 4) newPin = it.filter(Char::isDigit) },
                        label = { Text(strings.enter4DigitMpin) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 4) confirmPin = it.filter(Char::isDigit) },
                        label = { Text(strings.confirm4DigitMpin) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) Text(error!!, color = DangerRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newPin.length == 4 && newPin == confirmPin) {
                        onUpdateMpin(newPin, true)
                        showChangeMpinDialog = false
                        Toast.makeText(context, "MPIN Updated", Toast.LENGTH_SHORT).show()
                    } else {
                        error = strings.mpinMismatchError
                    }
                }) { Text(strings.saveBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showChangeMpinDialog = false }) { Text(strings.cancelBtn) }
            }
        )
    }

    if (showAddVaccineDialog && state.sheds.isNotEmpty()) {
        var title by remember { mutableStateOf("") }
        var details by remember { mutableStateOf("") }
        var daysFromNow by remember { mutableStateOf("7") }
        var targetShedId by remember { mutableLongStateOf(state.sheds.first().id) }

        AlertDialog(
            onDismissRequest = { showAddVaccineDialog = false },
            title = { Text(strings.addCustomVaccine) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.sheds.take(3).forEach { s ->
                            FilterChip(
                                selected = targetShedId == s.id,
                                onClick = { targetShedId = s.id },
                                label = { Text(s.name, maxLines = 1, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Vaccine / Medicine Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text(strings.notesOptional) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = daysFromNow,
                        onValueChange = { daysFromNow = it.filter(Char::isDigit) },
                        label = { Text("Due in days from today") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        val offset = daysFromNow.toLongOrNull() ?: 7L
                        onAddCustomVaccine(targetShedId, title, details, EggMath.todayEpochDay() + offset)
                        showAddVaccineDialog = false
                    }
                }) { Text(strings.saveBtn) }
            },
            dismissButton = { TextButton(onClick = { showAddVaccineDialog = false }) { Text(strings.cancelBtn) } }
        )
    }

    val shedNames = state.sheds.associate { it.id to it.name }
    val today = EggMath.todayEpochDay()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Language Switcher
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, HairlineOutline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Translate, contentDescription = null, tint = EmeraldPrimary)
                        Text(strings.changeLanguage, style = MaterialTheme.typography.titleMedium)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = state.prefs.language == lang,
                                onClick = { onSelectLanguage(lang) },
                                label = { Text(lang.displayLabel.substringBefore(" ("), fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.weight(1f).testTag("settings_lang_${lang.code}")
                            )
                        }
                    }
                }
            }
        }

        // 2. Sheds & Flock Lifecycle Management
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, HairlineOutline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.shedsManagement, style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = { showAddShedDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.addShed, fontSize = 12.sp)
                        }
                    }
                    if (state.sheds.isEmpty()) {
                        Text(strings.emptyShedDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        state.sheds.forEach { shed ->
                            val (w, d) = EggMath.ageWeeksAndDays(shed.hatchDateEpochDay)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.background)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(shed.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${shed.breedEnum.displayName} • ${w}w ${d}d • Live ${shed.currentLiveBirds}/${shed.initialBirds}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteShed(shed) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = strings.deleteBtn, tint = DangerRed)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Layer Vaccination & Deworming Calendar
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, HairlineOutline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Vaccines, contentDescription = null, tint = AmberEggDark)
                            Text(strings.vaccinationCalendar, style = MaterialTheme.typography.titleMedium)
                        }
                        if (state.sheds.isNotEmpty()) {
                            OutlinedButton(onClick = { showAddVaccineDialog = true }) {
                                Text("+", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    state.vaccinations.take(12).forEach { vac ->
                        val isOverdue = !vac.isCompleted && vac.dueDateEpochDay < today
                        val badgeColor = when {
                            vac.isCompleted -> EmeraldLight
                            isOverdue -> DangerRedLight
                            else -> AmberEggLight
                        }
                        val badgeTextColor = when {
                            vac.isCompleted -> EmeraldPrimary
                            isOverdue -> DangerRed
                            else -> AmberEggDark
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(badgeColor.copy(alpha = 0.45f))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(vac.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${shedNames[vac.shedId] ?: "Shed"} • Wk ${vac.targetWeek} • ${EggMath.formatEpochDay(vac.dueDateEpochDay)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = badgeTextColor
                                )
                            }
                            TextButton(onClick = { onToggleVaccineDone(vac) }) {
                                if (vac.isCompleted) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = strings.completedLabel, tint = EmeraldPrimary)
                                } else {
                                    Text(strings.markDone, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Security (MPIN) & Backup / Sync
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, HairlineOutline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = EmeraldPrimary)
                        Text(strings.changeMpin, style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showChangeMpinDialog = true },
                            modifier = Modifier.weight(1f).testTag("btn_change_mpin")
                        ) {
                            Text(strings.changeMpin, fontSize = 12.sp)
                        }
                        Button(
                            onClick = onLockAppNow,
                            modifier = Modifier.weight(1f).testTag("btn_lock_now")
                        ) {
                            Text(strings.lockAppNow, fontSize = 12.sp)
                        }
                    }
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Backup, contentDescription = null, tint = EmeraldPrimary)
                        Text(strings.backupAndSync, style = MaterialTheme.typography.titleMedium)
                    }
                    if (state.isGoogleSignedIn) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(EmeraldLight.copy(alpha = 0.65f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CloudDone, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        strings.cloudSyncActiveLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = EmeraldPrimary
                                    )
                                    Text(
                                        "${strings.signedInAsLabel}: ${state.firebaseUserEmail ?: state.firebaseUserName ?: "Google Account"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            if (state.lastSyncMessage != null) {
                                Text(
                                    text = state.lastSyncMessage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldPrimary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onSyncNow,
                                    enabled = !state.isSyncingCloud,
                                    modifier = Modifier.weight(1f).testTag("btn_sync_now")
                                ) {
                                    if (state.isSyncingCloud) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.syncingStatus, fontSize = 12.sp)
                                    } else {
                                        Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.syncNowBtn, fontSize = 12.sp)
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        signOutGoogle(credentialManager, scope) {
                                            onGoogleSignOutSuccess()
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("btn_google_signout")
                                ) {
                                    Text(strings.signOutBtn, fontSize = 12.sp)
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(AmberEggLight)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CloudOff, contentDescription = null, tint = AmberEggDark, modifier = Modifier.size(18.dp))
                                Text(
                                    strings.offlineModeActiveLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AmberEggDark
                                )
                            }
                            Text(
                                strings.googleCloudSyncReadyNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = AmberEggDark
                            )
                            if (googleError != null) {
                                Text(googleError!!, style = MaterialTheme.typography.bodySmall, color = DangerRed)
                            }
                            Button(
                                onClick = {
                                    googleError = null
                                    isGoogleSigningIn = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = { user ->
                                            isGoogleSigningIn = false
                                            onGoogleSignInSuccess(user)
                                        },
                                        onAuthError = { msg ->
                                            isGoogleSigningIn = false
                                            googleError = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = {
                                            isGoogleSigningIn = false
                                        }
                                    )
                                },
                                enabled = !isGoogleSigningIn,
                                modifier = Modifier.fillMaxWidth().testTag("btn_settings_google_signin")
                            ) {
                                if (isGoogleSigningIn) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(strings.continueWithGoogle, fontSize = 13.sp)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                runCatching {
                                    jsonExportLauncher.launch("andamitra_backup_${EggMath.todayEpochDay()}.json")
                                }.onFailure {
                                    Toast.makeText(context, "Unable to open file picker", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("btn_export_json")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.exportJsonBackup, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    csvExportLauncher.launch("andamitra_report_${EggMath.todayEpochDay()}.csv")
                                }.onFailure {
                                    Toast.makeText(context, "Unable to open file picker", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("btn_export_csv")
                        ) {
                            Text(strings.exportCsvExcel, fontSize = 12.sp)
                        }
                    }
                    TextButton(onClick = {
                        val share = Intent.createChooser(
                            Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, onGenerateJsonBackup())
                            },
                            strings.exportJsonBackup
                        )
                        runCatching {
                            context.startActivity(share)
                        }.onFailure {
                            Toast.makeText(context, "No sharing app available", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Text("Share Backup Text")
                    }
                }
            }
        }

        // 5. Smart Farm AI Settings
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, HairlineOutline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.SmartToy, contentDescription = null, tint = EmeraldPrimary)
                        Text(strings.aiSettingsTitle, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        strings.geminiLiveAiNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldPrimary
                    )
                    OutlinedTextField(
                        value = geminiNote,
                        onValueChange = { geminiNote = it },
                        label = { Text(strings.optionalGeminiKeyLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            onSaveOptionalGeminiKeyNote(geminiNote)
                            Toast.makeText(context, "Saved locally", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(strings.saveBtn)
                    }
                }
            }
        }
    }
}
