package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ai.ParsedQuickLog
import com.example.i18n.AppLanguage
import com.example.ui.theme.AmberEggDark
import com.example.ui.theme.AmberEggLight
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HairlineOutline
import com.example.ui.viewmodel.FarmUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmAiBottomSheet(
    state: FarmUiState,
    onDismiss: () -> Unit,
    onSendOfflineQuery: (String) -> Unit,
    onConfirmQuickLog: (Long, ParsedQuickLog) -> Unit,
    onSendAdvisoryQuery: (String) -> Unit
) {
    val strings = state.strings
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var aiMode by remember { mutableIntStateOf(0) } // 0 = Offline Live Data & Quick Log, 1 = Disease & Feed Advice (AiRepository)
    var inputText by remember { mutableStateOf("") }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                inputText = spoken
                if (aiMode == 0) onSendOfflineQuery(spoken) else onSendAdvisoryQuery(spoken)
                inputText = ""
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape).background(EmeraldLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.SmartToy, contentDescription = null, tint = EmeraldPrimary)
                    }
                    Column {
                        Text(strings.farmAiTitle, style = MaterialTheme.typography.titleMedium)
                        Text(strings.farmAiOfflineBadge, style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = aiMode == 0,
                    onClick = { aiMode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text(strings.farmAiTabLive, fontSize = 12.sp, maxLines = 1) }
                SegmentedButton(
                    selected = aiMode == 1,
                    onClick = { aiMode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text(strings.farmAiTabAdvice, fontSize = 12.sp, maxLines = 1) }
            }

            if (aiMode == 1) {
                Surface(
                    color = EmeraldLight,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.SmartToy, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                        Text(
                            strings.geminiLiveAiNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldPrimary
                        )
                    }
                }
            }

            // Quick suggestion chips
            val chips = if (aiMode == 0) {
                when (state.prefs.language) {
                    AppLanguage.HINDI -> listOf(
                        "शेड 1 का Lay % क्या है?",
                        "गोदाम में कितना दाना बचा है?",
                        "किस व्यापारी पर उधार है?",
                        "इस महीने का मुनाफा बताओ",
                        "Shed 1 18 पेटी अंडे 5 बैग दाना 1 मृत्यु"
                    )
                    AppLanguage.HINGLISH -> listOf(
                        "Shed 1 ka lay % aur cost per egg kya hai?",
                        "Godam mein kitna dana bacha hai?",
                        "Kis vyapari par kitna udhaar hai?",
                        "Is mahine ka profit batao",
                        "Shed 1 me 18 peti anda, 5 bag feed, 1 mortality"
                    )
                    AppLanguage.ENGLISH -> listOf(
                        "What is Shed 1 lay % and cost per egg?",
                        "How much feed is left in godam?",
                        "Which trader has pending udhaar?",
                        "Show this month net profit",
                        "Shed 1 18 peti eggs 5 bags feed 1 mortality"
                    )
                }
            } else {
                when (state.prefs.language) {
                    AppLanguage.HINDI -> listOf("गर्मी प्रबंधन सलाह", "अंडे का छिलका पतला है (कैल्शियम दाना)")
                    AppLanguage.HINGLISH -> listOf("Layer feed calcium formula", "Summer heat stress upay")
                    AppLanguage.ENGLISH -> listOf("Layer feed calcium formulation", "Summer heat stress control")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                chips.forEach { prompt ->
                    AssistChip(
                        onClick = {
                            if (aiMode == 0) onSendOfflineQuery(prompt) else onSendAdvisoryQuery(prompt)
                        },
                        label = { Text(prompt, fontSize = 11.sp, maxLines = 1) }
                    )
                }
            }

            // Messages area
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.aiMessages.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = strings.askAnythingHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
                items(state.aiMessages, key = { it.id }) { msg ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
                    ) {
                        Surface(
                            color = if (msg.isUser) EmeraldPrimary else MaterialTheme.colorScheme.background,
                            shape = RoundedCornerShape(14.dp),
                            border = if (msg.isUser) null else BorderStroke(1.dp, HairlineOutline)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (msg.advisoryResponse != null) {
                                    Text(
                                        msg.advisoryResponse.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AmberEggDark
                                    )
                                }
                                Text(
                                    msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isUser) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                if (msg.parsedLog != null) {
                                    if (msg.logSaved) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                            Text(strings.logSavedToast, color = EmeraldPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                        }
                                    } else {
                                        Button(
                                            onClick = { onConfirmQuickLog(msg.id, msg.parsedLog) },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_confirm_ai_log")
                                        ) {
                                            Text(strings.confirmAndSaveLog, fontSize = 13.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (state.isAiLoading) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Thinking...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Input Row with Voice + Send
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(strings.askAnythingHint, fontSize = 13.sp, maxLines = 1) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank()) {
                                val query = inputText.trim()
                                inputText = ""
                                if (aiMode == 0) onSendOfflineQuery(query) else onSendAdvisoryQuery(query)
                            }
                        }
                    ),
                    modifier = Modifier.weight(1f).testTag("farm_ai_input")
                )
                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE,
                                if (state.prefs.language == AppLanguage.HINDI) "hi-IN" else "en-IN"
                            )
                        }
                        try {
                            voiceLauncher.launch(intent)
                        } catch (_: Exception) {
                            Toast.makeText(context, "Voice recognizer unavailable on this device", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(EmeraldLight)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = strings.voiceInputTooltip, tint = EmeraldPrimary)
                }
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            val query = inputText.trim()
                            inputText = ""
                            if (aiMode == 0) onSendOfflineQuery(query) else onSendAdvisoryQuery(query)
                        }
                    },
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(EmeraldPrimary).testTag("farm_ai_send")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White)
                }
            }
        }
    }
}
