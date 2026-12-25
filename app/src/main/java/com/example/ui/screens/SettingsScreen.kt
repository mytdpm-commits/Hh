package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.SettingsVoice
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.GeminiModelOption
import com.example.core.JarvisUiState
import com.example.core.LanguageMode
import com.example.ui.components.FirebaseNoticeBanner
import com.example.ui.components.HudGlassCard
import com.example.ui.components.statusDotColor
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.CyanBorderSubtle
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MistCyan
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavyPanel
import com.example.ui.theme.PlasmaAmber
import com.example.ui.theme.SlateMeta
import com.example.ui.theme.VoidObsidian
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: JarvisUiState,
    onSelectModel: (GeminiModelOption) -> Unit,
    onSelectLanguage: (LanguageMode) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSpeechPitchChange: (Float) -> Unit,
    onAutoSpeakChange: (Boolean) -> Unit,
    onHandsFreeChange: (Boolean) -> Unit,
    onContextWindowChange: (Int) -> Unit,
    onTestSpeech: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showClearDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "CONFIGURATION / సెట్టింగ్స్",
                style = MaterialTheme.typography.titleSmall
            )
        }

        item {
            FirebaseNoticeBanner()
        }

        // Google Gemini Model Selection (Single Provider Only)
        item {
            HudGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "GOOGLE GEMINI MODEL (ONLY AI ENGINE)",
                    style = MaterialTheme.typography.labelMedium.copy(color = ElectricCyan)
                )
                Spacer(modifier = Modifier.height(6.dp))
                GeminiModelOption.entries.forEach { option ->
                    val selected = uiState.config.selectedModel == option
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSelectModel(option) },
                            modifier = Modifier.testTag("model_radio_${option.name.lowercase()}"),
                            colors = RadioButtonDefaults.colors(
                                selectedColor = ElectricCyan,
                                unselectedColor = MistCyan
                            )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.displayName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${option.modelId} • ${option.descriptionTe}",
                                style = MaterialTheme.typography.bodySmall.copy(color = MistCyan)
                            )
                        }
                    }
                }
            }
        }

        // Language Settings
        item {
            HudGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "DEFAULT LANGUAGE / భాష",
                    style = MaterialTheme.typography.labelMedium.copy(color = ElectricCyan)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LanguageMode.entries.forEach { mode ->
                        FilterChip(
                            selected = uiState.config.languageMode == mode,
                            onClick = { onSelectLanguage(mode) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("lang_chip_${mode.name.lowercase()}"),
                            label = {
                                Text(
                                    text = mode.labelTe,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = VoidObsidian,
                                containerColor = NavyElevated,
                                labelColor = MistCyan
                            )
                        )
                    }
                }
            }
        }

        // Voice STT / TTS Engine Controls
        item {
            HudGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "VOICE ENGINE (STT & TTS)",
                    style = MaterialTheme.typography.labelMedium.copy(color = ElectricCyan)
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Speak Telugu Replies", style = MaterialTheme.typography.titleMedium)
                        Text("జవాబులను స్వయంచాలకంగా చదివి వినిపిస్తుంది", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = uiState.config.autoSpeakEnabled,
                        onCheckedChange = onAutoSpeakChange,
                        modifier = Modifier.testTag("auto_speak_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = VoidObsidian,
                            checkedTrackColor = ElectricCyan
                        )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("In-App Hands-Free Mode", style = MaterialTheme.typography.titleMedium)
                        Text("యాప్ తెరిచి ఉన్నంత వరకు మాత్రమే నిరంతరం వింటుంది", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = uiState.config.handsFreeEnabled,
                        onCheckedChange = onHandsFreeChange,
                        modifier = Modifier.testTag("hands_free_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = VoidObsidian,
                            checkedTrackColor = ElectricCyan
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Speech Speed: ${String.format("%.2fx", uiState.config.speechRate)}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        color = IceWhite
                    )
                )
                Slider(
                    value = uiState.config.speechRate,
                    onValueChange = onSpeechRateChange,
                    valueRange = 0.6f..1.6f,
                    colors = SliderDefaults.colors(
                        thumbColor = ElectricCyan,
                        activeTrackColor = ElectricCyan,
                        inactiveTrackColor = NavyElevated
                    )
                )

                Text(
                    text = "Voice Pitch: ${String.format("%.2f", uiState.config.speechPitch)}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        color = IceWhite
                    )
                )
                Slider(
                    value = uiState.config.speechPitch,
                    onValueChange = onSpeechPitchChange,
                    valueRange = 0.75f..1.35f,
                    colors = SliderDefaults.colors(
                        thumbColor = ElectricCyan,
                        activeTrackColor = ElectricCyan,
                        inactiveTrackColor = NavyElevated
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onTestSpeech,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("test_tts_button"),
                        border = BorderStroke(1.dp, CyanBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RecordVoiceOver,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("టెస్ట్ వాయిస్", color = ElectricCyan)
                    }

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent("com.android.settings.TTS_SETTINGS"))
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        border = BorderStroke(1.dp, CyanBorderSubtle)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SettingsVoice,
                            contentDescription = null,
                            tint = MistCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("TTS సెట్టింగ్స్", color = MistCyan)
                    }
                }
            }
        }

        // Context Management & Privacy
        item {
            HudGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "CONTEXT & PRIVACY / గోప్యత",
                    style = MaterialTheme.typography.labelMedium.copy(color = ElectricCyan)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Recent Context Window: ${uiState.config.contextWindowSize} turns",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        color = IceWhite
                    )
                )
                Slider(
                    value = uiState.config.contextWindowSize.toFloat(),
                    onValueChange = { onContextWindowChange(it.roundToInt()) },
                    valueRange = 4f..20f,
                    steps = 7,
                    colors = SliderDefaults.colors(
                        thumbColor = ElectricCyan,
                        activeTrackColor = ElectricCyan,
                        inactiveTrackColor = NavyElevated
                    )
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Secondary AI: None • No hardcoded API keys • Sensitive data filtered",
                        style = MaterialTheme.typography.bodySmall.copy(color = MistCyan)
                    )
                }
            }
        }

        // Live Safe Diagnostics Card
        item {
            HudGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "SYSTEM DIAGNOSTICS / స్థితి",
                    style = MaterialTheme.typography.labelMedium.copy(color = ElectricCyan)
                )
                Spacer(modifier = Modifier.height(8.dp))
                DiagnosticRow("Internet Connection", if (uiState.diagnostics.isOnline) "Online" else "Offline", uiState.diagnostics.isOnline)
                DiagnosticRow("Gemini Backend", if (uiState.diagnostics.firebaseEnabled) "Connected" else "Firebase Required", uiState.diagnostics.firebaseEnabled)
                DiagnosticRow("Microphone Permission", if (uiState.diagnostics.hasMicPermission) "Granted" else "Tap to Grant", uiState.diagnostics.hasMicPermission)
                DiagnosticRow("Speech-to-Text Service", if (uiState.diagnostics.isSpeechAvailable) "Ready" else "Unavailable", uiState.diagnostics.isSpeechAvailable)
                DiagnosticRow("Telugu TTS Voice", uiState.diagnostics.ttsStatusMessage, uiState.diagnostics.isTeluguVoiceAvailable)

                if (!uiState.diagnostics.hasMicPermission) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onRequestMicPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = VoidObsidian
                        )
                    ) {
                        Text("మైక్రోఫోన్ అనుమతి ఇవ్వండి", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Clear History
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = NavyPanel,
                border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Clear Conversation History", style = MaterialTheme.typography.titleMedium)
                        Text("స్టోర్ చేసిన చాట్ సందేశాలన్నింటినీ తొలగిస్తుంది", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("clear_history_button"),
                        border = BorderStroke(1.dp, AlertCrimson)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = null,
                            tint = AlertCrimson,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("క్లియర్", color = AlertCrimson)
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = NavyElevated,
            title = { Text("చాట్ హిస్టరీ క్లియర్ చేయాలా?") },
            text = {
                Text(
                    "సంభాషణ చరిత్ర మాత్రమే తొలగించబడుతుంది. మీ సేవ్ చేసిన మెమరీలు సురక్షితంగా ఉంటాయి.",
                    color = MistCyan
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson, contentColor = IceWhite)
                ) {
                    Text("క్లియర్ చేయి")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showClearDialog = false }) {
                    Text("వద్దు", color = MistCyan)
                }
            }
        )
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String, isOk: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(statusDotColor(isOk))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(color = IceWhite)
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                color = if (isOk) ElectricCyan else PlasmaAmber
            )
        )
    }
}
