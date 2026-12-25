package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.AiConnectionStatus
import com.example.core.JarvisTab
import com.example.core.PendingMemoryProposal
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.CyanBorderSubtle
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MistCyan
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavyGlass
import com.example.ui.theme.NavyPanel
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.PlasmaAmber
import com.example.ui.theme.SlateMeta
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.VoidObsidian

@Composable
fun HudGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CyanBorderSubtle,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = NavyGlass,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            content = content
        )
    }
}

@Composable
fun TopHudHeader(
    dateText: String,
    timeText: String,
    aiStatus: AiConnectionStatus,
    modifier: Modifier = Modifier
) {
    val statusColor by animateColorAsState(
        targetValue = when (aiStatus) {
            AiConnectionStatus.SAMPLE_MODE -> PlasmaAmber
            AiConnectionStatus.OFFLINE -> AlertCrimson
            AiConnectionStatus.ERROR -> AlertCrimson
        },
        label = "status_color"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(ElectricCyan)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.hud_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = OrbitronFamily,
                        letterSpacing = 3.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = IceWhite
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (timeText.isNotBlank()) "$dateText  •  $timeText" else "TELUGU AI CORE",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = MistCyan
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = statusColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = aiStatus.labelEn,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor
                    )
                )
            }
        }
    }
}

@Composable
fun FirebaseNoticeBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = AmberContainer,
        border = BorderStroke(1.dp, PlasmaAmber.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = PlasmaAmber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.firebase_notice_title),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = PlasmaAmber,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Text(
                    text = stringResource(R.string.firebase_notice_body),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = IceWhite.copy(alpha = 0.9f)
                    )
                )
            }
        }
    }
}

@Composable
fun PendingMemoryApprovalCard(
    proposal: PendingMemoryProposal,
    onApprove: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = NavyElevated,
        border = BorderStroke(1.dp, CyanBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (proposal.isSensitive) Icons.Outlined.ErrorOutline else Icons.Outlined.Memory,
                    contentDescription = null,
                    tint = if (proposal.isSensitive) PlasmaAmber else ElectricCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (proposal.isSensitive) {
                        "సున్నితమైన మెమరీ ఆమోదం (Permission Required)"
                    } else {
                        "మెమరీ సేవ్ చేయాలా సర్? (${proposal.category.labelTe})"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(color = IceWhite)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = proposal.content,
                style = MaterialTheme.typography.bodyMedium.copy(color = MistCyan)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("memory_proposal_dismiss_button"),
                    border = BorderStroke(1.dp, SlateMeta)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MistCyan
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("వద్దు", color = MistCyan)
                }
                Button(
                    onClick = onApprove,
                    modifier = Modifier.testTag("memory_proposal_approve_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = VoidObsidian
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("సేవ్ చేయి", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun JarvisBottomBar(
    currentTab: JarvisTab,
    onTabSelected: (JarvisTab) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(
        modifier = modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = CyanBorderSubtle, shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
        containerColor = NavyPanel,
        contentColor = IceWhite,
        windowInsets = WindowInsets.navigationBars
    ) {
        JarvisTab.entries.forEach { tab ->
            val selected = currentTab == tab
            val icon = when (tab) {
                JarvisTab.HUD -> if (selected) Icons.Rounded.GraphicEq else Icons.Outlined.GraphicEq
                JarvisTab.MEMORY -> if (selected) Icons.Rounded.Memory else Icons.Outlined.Memory
                JarvisTab.COMMANDS -> if (selected) Icons.Rounded.Terminal else Icons.Outlined.Terminal
                JarvisTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
            }
            NavigationBarItem(
                selected = selected,
                onClick = { onTabSelected(tab) },
                modifier = Modifier.testTag("nav_tab_${tab.route}"),
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = "${tab.labelEn} (${tab.labelTe})"
                    )
                },
                label = {
                    Text(
                        text = tab.labelEn,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = VoidObsidian,
                    selectedTextColor = ElectricCyan,
                    indicatorColor = ElectricCyan,
                    unselectedIconColor = MistCyan,
                    unselectedTextColor = SlateMeta
                )
            )
        }
    }
}

@Composable
fun JarvisNavRail(
    currentTab: JarvisTab,
    onTabSelected: (JarvisTab) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        modifier = modifier.border(width = 1.dp, color = CyanBorderSubtle),
        containerColor = NavyPanel,
        contentColor = IceWhite
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        JarvisTab.entries.forEach { tab ->
            val selected = currentTab == tab
            val icon = when (tab) {
                JarvisTab.HUD -> if (selected) Icons.Rounded.GraphicEq else Icons.Outlined.GraphicEq
                JarvisTab.MEMORY -> if (selected) Icons.Rounded.Memory else Icons.Outlined.Memory
                JarvisTab.COMMANDS -> if (selected) Icons.Rounded.Terminal else Icons.Outlined.Terminal
                JarvisTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
            }
            NavigationRailItem(
                selected = selected,
                onClick = { onTabSelected(tab) },
                modifier = Modifier.testTag("nav_rail_${tab.route}"),
                icon = { Icon(imageVector = icon, contentDescription = tab.labelEn) },
                label = { Text(tab.labelEn, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = VoidObsidian,
                    selectedTextColor = ElectricCyan,
                    indicatorColor = ElectricCyan,
                    unselectedIconColor = MistCyan,
                    unselectedTextColor = SlateMeta
                )
            )
        }
    }
}

fun statusDotColor(isOk: Boolean): Color = if (isOk) StatusEmerald else AlertCrimson

val hudBackgroundBrush = Brush.radialGradient(
    colors = listOf(
        Color(0xFF0A1D36),
        Color(0xFF050C1A),
        VoidObsidian
    ),
    radius = 1400f
)
