package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.JarvisUiState
import com.example.core.TeluguCommandRouter
import com.example.ui.components.HudGlassCard
import com.example.ui.theme.CyanBorderSubtle
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HoloSapphire
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MistCyan
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.VoidObsidian

@Composable
fun CommandsScreen(
    uiState: JarvisUiState,
    onRunCommand: (String) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "TELUGU VOICE COMMANDS / వాయిస్ ఆదేశాలు",
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "ఏ ఆదేశాన్నైనా ట్యాప్ చేసి వెంటనే పరీక్షించండి లేదా మైక్ ద్వారా చెప్పండి.",
                style = MaterialTheme.typography.bodySmall.copy(color = MistCyan)
            )
        }

        items(TeluguCommandRouter.builtInCommands, key = { it.actionKey }) { cmd ->
            HudGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onRunCommand(cmd.phraseTe) }
                    .testTag("cmd_card_${cmd.actionKey}"),
                borderColor = CyanBorderSubtle
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ElectricCyan.copy(alpha = 0.14f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = cmd.phraseTe,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = IceWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Text(
                                text = "${cmd.phraseEn} • ${cmd.descriptionTe}",
                                style = MaterialTheme.typography.bodySmall.copy(color = MistCyan)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = "Run ${cmd.phraseEn}",
                        tint = ElectricCyan,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        if (uiState.commandStats.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "FREQUENTLY USED / తరచుగా వాడినవి",
                    style = MaterialTheme.typography.titleSmall
                )
            }
            items(uiState.commandStats.take(5), key = { it.id }) { stat ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRunCommand(stat.commandText) },
                    shape = RoundedCornerShape(14.dp),
                    color = NavyElevated,
                    border = BorderStroke(1.dp, HoloSapphire.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stat.commandText,
                            style = MaterialTheme.typography.bodyMedium.copy(color = IceWhite),
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ElectricCyan.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${stat.usageCount}x",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    color = ElectricCyan
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Terminal,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "TERMUX:API COMPANION (VIVO X200 PRO)",
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "ఐచ్ఛికం: మీరు Termux కూడా వాడితే, ఈ కమాండ్లను కాపీ చేసి ఉపయోగించండి.",
                style = MaterialTheme.typography.bodySmall.copy(color = MistCyan)
            )
        }

        items(TeluguCommandRouter.termuxSnippets, key = { it.title }) { snippet ->
            HudGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = snippet.title,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = snippet.descriptionTe,
                            style = MaterialTheme.typography.bodySmall.copy(color = MistCyan)
                        )
                    }
                    IconButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText(snippet.title, snippet.command))
                            onShowToast("సర్, కమాండ్ కాపీ చేయబడింది.")
                        },
                        modifier = Modifier.testTag("copy_termux_${snippet.title.lowercase().replace(" ", "_")}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_snippet),
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = VoidObsidian,
                    border = BorderStroke(1.dp, CyanBorderSubtle)
                ) {
                    Text(
                        text = snippet.command,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            color = ElectricCyan
                        ),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}
