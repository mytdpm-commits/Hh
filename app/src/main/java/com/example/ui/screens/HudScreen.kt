package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.ChatMessage
import com.example.core.ChatRole
import com.example.core.JarvisUiState
import com.example.core.JarvisVisualState
import com.example.core.TeluguCommandRouter
import com.example.ui.components.FirebaseNoticeBanner
import com.example.ui.components.JarvisCoreVisualization
import com.example.ui.components.PendingMemoryApprovalCard
import com.example.ui.components.VoiceWaveformVisualizer
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.CyanBorderSubtle
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HoloSapphire
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MistCyan
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavyGlass
import com.example.ui.theme.NavyPanel
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.PlasmaAmber
import com.example.ui.theme.SlateMeta
import com.example.ui.theme.VoidObsidian

@Composable
fun HudScreen(
    uiState: JarvisUiState,
    onMicClick: () -> Unit,
    onStopClick: () -> Unit,
    onRepeatClick: () -> Unit,
    onTextChange: (String) -> Unit,
    onSendText: () -> Unit,
    onQuickCommand: (String) -> Unit,
    onRetryError: () -> Unit,
    onApproveMemory: () -> Unit,
    onDismissMemory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.messages.size, uiState.messages.lastOrNull()?.text?.length) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    val stateAccent by animateColorAsState(
        targetValue = when (uiState.visualState) {
            JarvisVisualState.IDLE -> ElectricCyan
            JarvisVisualState.LISTENING -> ElectricCyan
            JarvisVisualState.THINKING -> HoloSapphire
            JarvisVisualState.SPEAKING -> ElectricCyan
            JarvisVisualState.ERROR -> AlertCrimson
        },
        label = "hud_state_accent"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        // Notice explaining Sample AI Mode because Firebase was declined
        FirebaseNoticeBanner(modifier = Modifier.padding(bottom = 8.dp))

        // Compact Arc Reactor Core + Waveform Hero Area
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = NavyGlass,
            border = BorderStroke(1.dp, stateAccent.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: Arc Reactor Core
                    Box(
                        modifier = Modifier
                            .size(134.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onMicClick)
                            .testTag("hud_core_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        JarvisCoreVisualization(
                            visualState = uiState.visualState,
                            audioLevel = uiState.audioLevel,
                            contentDescriptionText = stringResource(R.string.cd_jarvis_core)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Right: State Telemetry + Primary Controls
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // State badge
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = stateAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, stateAccent.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = stateAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = uiState.visualState.labelEn,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = OrbitronFamily,
                                            color = stateAccent,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.4.sp
                                        )
                                    )
                                    Text(
                                        text = uiState.visualState.labelTe,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = IceWhite
                                        )
                                    )
                                }
                            }
                        }

                        // Model & language readout
                        Text(
                            text = "${uiState.config.selectedModel.displayName}  •  ${uiState.config.languageMode.labelTe}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                color = MistCyan
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Active Mic / Stop / Repeat control row (all >= 48.dp touch targets)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isListening = uiState.visualState == JarvisVisualState.LISTENING
                            FilledIconButton(
                                onClick = onMicClick,
                                modifier = Modifier
                                    .size(52.dp)
                                    .testTag("mic_activation_button"),
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = if (isListening) AlertCrimson else ElectricCyan,
                                    contentColor = if (isListening) IceWhite else VoidObsidian
                                )
                            ) {
                                Icon(
                                    imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                    contentDescription = stringResource(
                                        if (isListening) R.string.cd_mic_stop else R.string.cd_mic_start
                                    ),
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            IconButton(
                                onClick = onStopClick,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(NavyElevated)
                                    .testTag("tts_stop_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = stringResource(R.string.cd_tts_stop),
                                    tint = PlasmaAmber,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            IconButton(
                                onClick = onRepeatClick,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(NavyElevated)
                                    .testTag("tts_repeat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Replay,
                                    contentDescription = stringResource(R.string.cd_tts_repeat),
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Waveform bar strip
                VoiceWaveformVisualizer(
                    visualState = uiState.visualState,
                    audioLevel = uiState.audioLevel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                )

                // Processing indicator during THINKING state
                AnimatedVisibility(visible = uiState.visualState == JarvisVisualState.THINKING) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = ElectricCyan,
                        trackColor = NavyElevated
                    )
                }

                // Live partial voice transcript when listening
                AnimatedVisibility(visible = uiState.partialTranscript.isNotBlank()) {
                    Text(
                        text = "“${uiState.partialTranscript}”",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = ElectricCyan,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Error warning banner with retry option
        AnimatedVisibility(visible = uiState.activeErrorMessage != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(14.dp),
                color = CrimsonContainer,
                border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = AlertCrimson,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = uiState.activeErrorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(color = IceWhite),
                        modifier = Modifier.weight(1f)
                    )
                    if (uiState.lastRetryPrompt != null) {
                        TextButton(
                            onClick = onRetryError,
                            modifier = Modifier.testTag("error_retry_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("మళ్లీ", color = ElectricCyan)
                        }
                    }
                }
            }
        }

        // Pending sensitive memory approval prompt
        AnimatedVisibility(visible = uiState.pendingMemory != null) {
            uiState.pendingMemory?.let { proposal ->
                PendingMemoryApprovalCard(
                    proposal = proposal,
                    onApprove = onApproveMemory,
                    onDismiss = onDismissMemory,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // Quick Telugu Voice Command Chips
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(TeluguCommandRouter.builtInCommands, key = { it.actionKey }) { cmd ->
                AssistChip(
                    onClick = { onQuickCommand(cmd.phraseTe) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("quick_cmd_${cmd.actionKey}"),
                    label = {
                        Text(
                            text = cmd.phraseTe,
                            style = MaterialTheme.typography.labelLarge.copy(color = IceWhite),
                            maxLines = 1
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = NavyPanel,
                        labelColor = IceWhite
                    ),
                    border = BorderStroke(1.dp, CyanBorderSubtle)
                )
            }
        }

        // Live Conversation Display
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(
                items = uiState.messages,
                key = { if (it.isStreaming) "streaming_msg" else "msg_${it.id}_${it.timestamp}" }
            ) { message ->
                ChatMessageBubble(message = message)
            }
        }

        // Hands-free active mic indicator badge
        AnimatedVisibility(visible = uiState.config.handsFreeEnabled) {
            Text(
                text = "● ఇన్-యాప్ హ్యాండ్స్-ఫ్రీ మోడ్ సక్రియంగా ఉంది (యాప్ తెరిచి ఉన్నంత వరకు మాత్రమే)",
                style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan),
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        // Text Input Fallback Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = uiState.textInput,
                onValueChange = onTextChange,
                modifier = Modifier
                    .weight(1f)
                    .testTag("command_text_input"),
                placeholder = {
                    Text(
                        text = stringResource(R.string.input_placeholder),
                        style = MaterialTheme.typography.bodyMedium.copy(color = SlateMeta),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = CyanBorderSubtle,
                    focusedContainerColor = NavyPanel,
                    unfocusedContainerColor = NavyPanel,
                    focusedTextColor = IceWhite,
                    unfocusedTextColor = IceWhite,
                    cursorColor = ElectricCyan
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSendText() })
            )

            FilledIconButton(
                onClick = onSendText,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("send_message_button"),
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = ElectricCyan,
                    contentColor = VoidObsidian
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(R.string.cd_send_message)
                )
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(message: ChatMessage) {
    val isUser = message.role == ChatRole.USER
    val alignment = if (isUser) Alignment.End else Alignment.Start
    val bubbleColor = when {
        message.isError -> CrimsonContainer
        isUser -> HoloSapphire.copy(alpha = 0.24f)
        else -> NavyElevated
    }
    val borderColor = when {
        message.isError -> AlertCrimson.copy(alpha = 0.6f)
        isUser -> HoloSapphire.copy(alpha = 0.6f)
        else -> CyanBorder
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.9f),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = bubbleColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isUser) "SIR / మీరు" else "JARVIS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = OrbitronFamily,
                            color = if (isUser) HoloSapphire else ElectricCyan,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp
                        )
                    )
                    if (message.isSampleAi) {
                        Text(
                            text = "SAMPLE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                color = PlasmaAmber
                            )
                        )
                    } else if (message.isStreaming) {
                        Text(
                            text = "LIVE…",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                color = ElectricCyan
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge.copy(color = IceWhite)
                )
            }
        }
    }
}
