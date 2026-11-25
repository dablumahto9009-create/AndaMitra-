package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.onGoogleSignInClicked
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.JetBrainsMonoFamily
import com.google.firebase.auth.FirebaseUser

@Composable
fun OnboardingFlowScreen(
    currentLanguage: AppLanguage,
    strings: AppStrings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSaveFarmProfile: (farmName: String, ownerName: String) -> Unit,
    onGoogleSignInSuccess: (FirebaseUser?, String, String) -> Unit,
    onCompleteWithMpin: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var step by remember { mutableIntStateOf(1) }
    var farmName by remember { mutableStateOf("Shri Balaji Layer Farm") }
    var ownerName by remember { mutableStateOf("") }
    var isGoogleSigningIn by remember { mutableStateOf(false) }
    var googleAuthError by remember { mutableStateOf<String?>(null) }

    var firstPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var confirmingPhase by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = step > 1) {
        if (step == 3 && confirmingPhase) {
            confirmingPhase = false
            confirmPin = ""
            firstPin = ""
            pinError = null
        } else {
            step -= 1
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Step indicator pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (1..3).forEach { s ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(if (s <= step) EmeraldPrimary else HairlineOutline)
                    )
                }
            }

            when (step) {
                1 -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_farm_hero),
                        contentDescription = strings.appName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                            .clip(RoundedCornerShape(22.dp))
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Translate, contentDescription = null, tint = EmeraldPrimary)
                        Text(strings.selectLanguageTitle, style = MaterialTheme.typography.headlineSmall)
                    }
                    Text(
                        strings.selectLanguageSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AppLanguage.entries.forEach { lang ->
                        val selected = lang == currentLanguage
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onSelectLanguage(lang) }
                                .testTag("lang_option_${lang.code}"),
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) EmeraldLight else Color.White
                            ),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) EmeraldPrimary else HairlineOutline
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(lang.displayLabel, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        lang.nativeSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = EmeraldPrimary
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { step = 2 },
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("onboarding_lang_continue")
                    ) {
                        Text(strings.continueBtn, fontSize = 16.sp)
                    }
                }

                2 -> {
                    Text(strings.googleAccountTitle, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        strings.googleAccountSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = farmName,
                        onValueChange = { farmName = it },
                        label = { Text(strings.farmNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("onboarding_farm_name")
                    )
                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it },
                        label = { Text(strings.ownerNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = EmeraldLight.copy(alpha = 0.55f)),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.CloudDone, contentDescription = null, tint = EmeraldPrimary)
                                Text(
                                    strings.continueWithGoogle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EmeraldPrimary
                                )
                            }
                            Text(
                                strings.googleCloudSyncReadyNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (googleAuthError != null) {
                                Text(
                                    text = googleAuthError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DangerRed
                                )
                            }
                            Button(
                                onClick = {
                                    googleAuthError = null
                                    isGoogleSigningIn = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = { user ->
                                            isGoogleSigningIn = false
                                            onSaveFarmProfile(farmName, ownerName.ifBlank { user?.displayName.orEmpty() })
                                            onGoogleSignInSuccess(user, farmName, ownerName)
                                            step = 3
                                        },
                                        onAuthError = { msg ->
                                            isGoogleSigningIn = false
                                            googleAuthError = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = {
                                            isGoogleSigningIn = false
                                        }
                                    )
                                },
                                enabled = !isGoogleSigningIn,
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("onboarding_google_signin")
                            ) {
                                if (isGoogleSigningIn) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(strings.continueWithGoogle, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            onSaveFarmProfile(farmName, ownerName)
                            step = 3
                        },
                        enabled = !isGoogleSigningIn,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("onboarding_offline_continue")
                    ) {
                        Text(strings.skipContinueOffline, fontSize = 15.sp)
                    }
                }

                3 -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(EmeraldLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(28.dp))
                        }
                        Text(
                            text = if (!confirmingPhase) strings.setupMpinTitle else strings.confirm4DigitMpin,
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (!confirmingPhase) strings.enter4DigitMpin else strings.setupMpinSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        val activePin = if (!confirmingPhase) firstPin else confirmPin
                        PinDotsRow(length = activePin.length)
                        if (pinError != null) {
                            Text(pinError!!, color = DangerRed, style = MaterialTheme.typography.bodySmall)
                        }
                        NumericKeypad(
                            onDigit = { digit ->
                                pinError = null
                                if (!confirmingPhase) {
                                    if (firstPin.length < 4) {
                                        firstPin += digit
                                        if (firstPin.length == 4) {
                                            confirmingPhase = true
                                        }
                                    }
                                } else {
                                    if (confirmPin.length < 4) {
                                        confirmPin += digit
                                        if (confirmPin.length == 4) {
                                            if (confirmPin == firstPin) {
                                                onCompleteWithMpin(confirmPin)
                                            } else {
                                                pinError = strings.mpinMismatchError
                                                firstPin = ""
                                                confirmPin = ""
                                                confirmingPhase = false
                                            }
                                        }
                                    }
                                }
                            },
                            onBackspace = {
                                pinError = null
                                if (!confirmingPhase) {
                                    if (firstPin.isNotEmpty()) firstPin = firstPin.dropLast(1)
                                } else {
                                    if (confirmPin.isNotEmpty()) confirmPin = confirmPin.dropLast(1)
                                    else confirmingPhase = false
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MpinLockScreen(
    farmName: String,
    strings: AppStrings,
    onVerifyMpin: (String) -> Boolean
) {
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(EmeraldLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Lock, contentDescription = strings.unlockTitle, tint = EmeraldPrimary, modifier = Modifier.size(32.dp))
            }
            Text(farmName, style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
            Text(strings.unlockTitle, style = MaterialTheme.typography.headlineSmall)
            Text(
                strings.unlockSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PinDotsRow(length = entered.length)
            if (errorMsg != null) {
                Text(errorMsg!!, color = DangerRed, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(4.dp))
            NumericKeypad(
                onDigit = { digit ->
                    errorMsg = null
                    if (entered.length < 4) {
                        entered += digit
                        if (entered.length == 4) {
                            if (!onVerifyMpin(entered)) {
                                errorMsg = strings.wrongMpinError
                                entered = ""
                            }
                        }
                    }
                },
                onBackspace = {
                    errorMsg = null
                    if (entered.isNotEmpty()) entered = entered.dropLast(1)
                }
            )
        }
    }
}

@Composable
fun PinDotsRow(length: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(vertical = 8.dp)) {
        (0 until 4).forEach { i ->
            val filled = i < length
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (filled) EmeraldPrimary else Color.Transparent)
                    .let { mod ->
                        if (!filled) mod.background(HairlineOutline) else mod
                    }
            )
        }
    }
}

@Composable
fun NumericKeypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("", "0", "BACK")
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                row.forEach { key ->
                    when (key) {
                        "" -> Spacer(Modifier.size(72.dp))
                        "BACK" -> {
                            Surface(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onBackspace)
                                    .testTag("mpin_backspace"),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = CircleShape
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = "Backspace",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        else -> {
                            Surface(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .clickable { onDigit(key) }
                                    .testTag("mpin_key_$key"),
                                color = Color.White,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, HairlineOutline),
                                shadowElevation = 1.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = key,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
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
