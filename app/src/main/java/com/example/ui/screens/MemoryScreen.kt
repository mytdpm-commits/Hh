package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.JarvisUiState
import com.example.core.MemoryCategory
import com.example.core.MemoryItem
import com.example.ui.components.HudGlassCard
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

@Composable
fun MemoryScreen(
    uiState: JarvisUiState,
    onSearchChange: (String) -> Unit,
    onFilterChange: (MemoryCategory?) -> Unit,
    onSaveMemory: (
        existingId: Long,
        existingCreatedAt: Long,
        category: MemoryCategory,
        title: String,
        content: String,
        isSensitive: Boolean
    ) -> Boolean,
    onDeleteMemory: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingMemory by remember { mutableStateOf<MemoryItem?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }

    val filteredMemories = remember(
        uiState.memories,
        uiState.memorySearchQuery,
        uiState.selectedMemoryFilter
    ) {
        uiState.memories.filter { item ->
            val matchesCategory = uiState.selectedMemoryFilter == null ||
                item.category == uiState.selectedMemoryFilter
            val query = uiState.memorySearchQuery.trim().lowercase()
            val matchesQuery = query.isEmpty() ||
                item.title.lowercase().contains(query) ||
                item.content.lowercase().contains(query)
            matchesCategory && matchesQuery
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "LOCAL MEMORY / మెమరీ ఆర్కిటెక్చర్",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "${uiState.memories.size} SQLite records • ${uiState.messages.size} chat turns",
                    style = MaterialTheme.typography.bodySmall.copy(color = MistCyan)
                )
            }
            FloatingActionButton(
                onClick = {
                    editingMemory = null
                    showEditorDialog = true
                },
                modifier = Modifier.testTag("add_memory_fab"),
                containerColor = ElectricCyan,
                contentColor = VoidObsidian
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.cd_add_memory)
                )
            }
        }

        // Security rule summary
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            shape = RoundedCornerShape(12.dp),
            color = NavyElevated,
            border = BorderStroke(1.dp, CyanBorderSubtle)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "పాస్‌వర్డ్‌లు మరియు API కీలు ఎప్పుడూ మెమరీలో సేవ్ చేయబడవు.",
                    style = MaterialTheme.typography.bodySmall.copy(color = IceWhite)
                )
            }
        }

        OutlinedTextField(
            value = uiState.memorySearchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("memory_search_input"),
            placeholder = {
                Text("మెమరీలో వెతకండి…", color = SlateMeta)
            },
            leadingIcon = {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = MistCyan)
            },
            trailingIcon = {
                if (uiState.memorySearchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = MistCyan
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ElectricCyan,
                unfocusedBorderColor = CyanBorderSubtle,
                focusedContainerColor = NavyPanel,
                unfocusedContainerColor = NavyPanel,
                focusedTextColor = IceWhite,
                unfocusedTextColor = IceWhite
            )
        )

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = uiState.selectedMemoryFilter == null,
                    onClick = { onFilterChange(null) },
                    modifier = Modifier.height(48.dp),
                    label = { Text("అన్నీ (All)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyan,
                        selectedLabelColor = VoidObsidian,
                        containerColor = NavyPanel,
                        labelColor = MistCyan
                    )
                )
            }
            items(MemoryCategory.entries) { category ->
                FilterChip(
                    selected = uiState.selectedMemoryFilter == category,
                    onClick = { onFilterChange(category) },
                    modifier = Modifier.height(48.dp),
                    label = { Text("${category.labelTe} (${category.labelEn})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyan,
                        selectedLabelColor = VoidObsidian,
                        containerColor = NavyPanel,
                        labelColor = MistCyan
                    )
                )
            }
        }

        if (filteredMemories.isEmpty()) {
            HudGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Memory,
                        contentDescription = null,
                        tint = SlateMeta,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "సరిపోయే మెమరీలు ఏవీ లేవు",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "కొత్త మెమరీ జోడించడానికి + బటన్ నొక్కండి లేదా “గుర్తుంచుకో …” అని చెప్పండి.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredMemories, key = { it.id }) { item ->
                    HudGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (item.isSensitive) PlasmaAmber.copy(alpha = 0.55f) else CyanBorderSubtle
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ElectricCyan.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = item.category.labelEn.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            color = ElectricCyan
                                        ),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                                if (item.isSensitive) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "SENSITIVE",
                                        style = MaterialTheme.typography.labelSmall.copy(color = PlasmaAmber)
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        editingMemory = item
                                        showEditorDialog = true
                                    },
                                    modifier = Modifier.testTag("edit_memory_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = stringResource(R.string.cd_edit_memory),
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteMemory(item.id) },
                                    modifier = Modifier.testTag("delete_memory_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete_memory),
                                        tint = AlertCrimson,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.content,
                            style = MaterialTheme.typography.bodyMedium.copy(color = MistCyan)
                        )
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        MemoryEditorDialog(
            initial = editingMemory,
            onDismiss = { showEditorDialog = false },
            onSave = { category, title, content, isSensitive ->
                val ok = onSaveMemory(
                    editingMemory?.id ?: 0L,
                    editingMemory?.createdAt ?: 0L,
                    category,
                    title,
                    content,
                    isSensitive
                )
                if (ok) showEditorDialog = false
            }
        )
    }
}

@Composable
private fun MemoryEditorDialog(
    initial: MemoryItem?,
    onDismiss: () -> Unit,
    onSave: (MemoryCategory, String, String, Boolean) -> Unit
) {
    var category by remember(initial) { mutableStateOf(initial?.category ?: MemoryCategory.PREFERENCE) }
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var content by remember(initial) { mutableStateOf(initial?.content.orEmpty()) }
    var isSensitive by remember(initial) { mutableStateOf(initial?.isSensitive ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyElevated,
        title = {
            Text(
                text = if (initial == null) "కొత్త మెమరీ జోడించండి" else "మెమరీ సవరించండి",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MemoryCategory.entries) { option ->
                        FilterChip(
                            selected = category == option,
                            onClick = { category = option },
                            label = { Text(option.labelEn) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = VoidObsidian
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("శీర్షిక (Title)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_title_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = CyanBorder,
                        focusedTextColor = IceWhite,
                        unfocusedTextColor = IceWhite
                    )
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("వివరాలు (Content)") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_content_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = CyanBorder,
                        focusedTextColor = IceWhite,
                        unfocusedTextColor = IceWhite
                    )
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = isSensitive,
                        onCheckedChange = { isSensitive = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = PlasmaAmber,
                            checkmarkColor = VoidObsidian
                        )
                    )
                    Text(
                        text = "సున్నితమైన అంశం (AI కి పంపబడదు)",
                        style = MaterialTheme.typography.bodySmall.copy(color = IceWhite)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(category, title, content, isSensitive) },
                modifier = Modifier.testTag("memory_save_dialog_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = VoidObsidian
                )
            ) {
                Text("సేవ్ చేయి", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("రద్దు", color = MistCyan)
            }
        }
    )
}
