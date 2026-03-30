package com.odaa.app.ui.bins

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.odaa.app.data.model.BinCategory
import com.odaa.app.ui.bins.components.BinCard
import com.odaa.app.ui.theme.PresetBinColors
import com.odaa.app.util.toComposeColor
import com.odaa.app.util.toHexString

/**
 * Screen for managing user-defined bin categories and label mappings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BinConfigScreen(
    onNavigateBack: () -> Unit,
    binViewModel: BinConfigViewModel = viewModel()
) {
    val bins by binViewModel.bins.collectAsState()
    val showAddDialog by binViewModel.showAddDialog.collectAsState()
    val editingBin by binViewModel.editingBin.collectAsState()
    val availableLabels by binViewModel.availableLabels.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bin Categories") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { binViewModel.showAddDialog() },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add Bin") }
            )
        }
    ) { paddingValues ->
        if (bins.isEmpty()) {
            // Empty state
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Text(
                        text = "No bins configured",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Create bin categories to organize waste items.\nEach bin can have multiple labels mapped to it.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }

                items(bins, key = { it.id }) { bin ->
                    BinCard(
                        bin = bin,
                        onEdit = { binViewModel.startEditing(bin) },
                        onDelete = { binViewModel.removeBin(bin.id) }
                    )
                }

                item { Spacer(modifier = Modifier.height(80.dp)) } // FAB clearance
            }
        }
    }

    // Add dialog
    if (showAddDialog) {
        AddBinDialog(
            onDismiss = { binViewModel.hideAddDialog() },
            onConfirm = { name, emoji, colorHex ->
                binViewModel.addBin(name, emoji, colorHex)
            }
        )
    }

    // Edit dialog (with label mapping)
    editingBin?.let { bin ->
        EditBinDialog(
            bin = bin,
            availableLabels = availableLabels,
            allBins = bins,
            onDismiss = { binViewModel.stopEditing() },
            onSave = { updatedBin -> binViewModel.updateBin(updatedBin) },
            onToggleLabel = { label -> binViewModel.toggleLabelMapping(bin, label) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddBinDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, emoji: String, colorHex: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(PresetBinColors[0]) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Bin Category") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Bin Name") },
                    placeholder = { Text("e.g., Recyclable") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { emoji = it },
                    label = { Text("Emoji") },
                    placeholder = { Text("e.g., ♻\uFE0F") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Color",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PresetBinColors.forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (color == selectedColor) {
                                        Modifier.border(3.dp, Color.White, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedColor = color }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, emoji, selectedColor.toHexString()) },
                enabled = name.isNotBlank()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun EditBinDialog(
    bin: BinCategory,
    availableLabels: List<String>,
    allBins: List<BinCategory>,
    onDismiss: () -> Unit,
    onSave: (BinCategory) -> Unit,
    onToggleLabel: (String) -> Unit
) {
    var name by remember(bin) { mutableStateOf(bin.name) }
    var emoji by remember(bin) { mutableStateOf(bin.emoji) }

    // Build a map of label -> bin for showing which labels are taken by other bins
    val labelToBin = remember(allBins) {
        allBins.flatMap { b -> b.mappedLabels.map { label -> label to b } }.toMap()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit: ${bin.name}") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Bin Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { emoji = it },
                    label = { Text("Emoji") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (availableLabels.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Label Mapping",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Select which model labels belong to this bin:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Scrollable label list
                    Column {
                        availableLabels.forEach { label ->
                            val isChecked = bin.mappedLabels.contains(label)
                            val otherBin = labelToBin[label]
                            val isTakenByOther = otherBin != null && otherBin.id != bin.id

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleLabel(label) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { onToggleLabel(label) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    if (isTakenByOther) {
                                        Text(
                                            text = "Currently in: ${otherBin?.name}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No model labels available. Load a model first to map labels.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    // Use the latest bin from allBins to preserve label changes
                    // made via toggleLabelMapping, then overlay name/emoji edits.
                    val latestBin = allBins.find { it.id == bin.id } ?: bin
                    onSave(latestBin.copy(name = name, emoji = emoji))
                },
                enabled = name.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
