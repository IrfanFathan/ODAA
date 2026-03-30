package com.odaa.app.ui.settings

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.odaa.app.util.toPercentString

/**
 * Settings screen for configuring app behavior.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    settingsViewModel: SettingsViewModel = viewModel()
) {
    val config by settingsViewModel.config.collectAsState()
    val availableLabels by settingsViewModel.availableLabels.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Detection Settings
            SectionHeader(title = "Detection")

            // Confidence Threshold
            SettingsCard {
                var sliderValue by remember(config.confidenceThreshold) {
                    mutableFloatStateOf(config.confidenceThreshold)
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Confidence Threshold",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = sliderValue.toPercentString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "Minimum confidence required to show a detection",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Slider(
                        value = sliderValue,
                        onValueChange = { sliderValue = it },
                        onValueChangeFinished = {
                            settingsViewModel.updateConfidenceThreshold(sliderValue)
                        },
                        valueRange = 0.1f..1.0f,
                        steps = 17 // 0.05 increments
                    )
                }
            }

            // Frame Processing Interval
            SettingsCard {
                var sliderValue by remember(config.frameIntervalMs) {
                    mutableFloatStateOf(config.frameIntervalMs.toFloat())
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Frame Interval",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "${sliderValue.toInt()}ms",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "Time between processed frames (lower = faster, higher = less battery)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Slider(
                        value = sliderValue,
                        onValueChange = { sliderValue = it },
                        onValueChangeFinished = {
                            settingsViewModel.updateFrameInterval(sliderValue.toLong())
                        },
                        valueRange = 100f..2000f,
                        steps = 18 // 100ms increments
                    )
                }
            }

            // Display Settings
            SectionHeader(title = "Display")

            // Show Grid Overlay
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Grid Overlay",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Show rule-of-thirds grid on camera preview",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Switch(
                        checked = config.showGridOverlay,
                        onCheckedChange = { settingsViewModel.updateShowGridOverlay(it) }
                    )
                }
            }

            // Show Confidence Values
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Show Confidence",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Display confidence percentage in detection results",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Switch(
                        checked = config.showConfidenceValues,
                        onCheckedChange = { settingsViewModel.updateShowConfidenceValues(it) }
                    )
                }
            }

            // Camera Settings
            SectionHeader(title = "Camera")

            // Front/Back Camera
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Use Front Camera",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Switch between front and back camera",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Switch(
                        checked = config.useFrontCamera,
                        onCheckedChange = { settingsViewModel.updateUseFrontCamera(it) }
                    )
                }
            }

            // ESP32 Connection Settings
            SectionHeader(title = "ESP32 Connection")

            // Enable/Disable ESP32
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Enable ESP32",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Send detection data to ESP32 via TCP",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Switch(
                        checked = config.esp32Enabled,
                        onCheckedChange = { settingsViewModel.updateEsp32Enabled(it) }
                    )
                }
            }

            // ESP32 IP Address and Port
            if (config.esp32Enabled) {
                SettingsCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // IP Address field
                        var ipText by remember(config.esp32IpAddress) {
                            mutableStateOf(config.esp32IpAddress)
                        }
                        OutlinedTextField(
                            value = ipText,
                            onValueChange = { newValue ->
                                ipText = newValue
                                if (newValue.isNotBlank()) {
                                    settingsViewModel.updateEsp32IpAddress(newValue.trim())
                                }
                            },
                            label = { Text("IP Address") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                        )

                        // Port field
                        var portText by remember(config.esp32Port) {
                            mutableStateOf(config.esp32Port.toString())
                        }
                        OutlinedTextField(
                            value = portText,
                            onValueChange = { newValue ->
                                portText = newValue
                                newValue.toIntOrNull()?.let { port ->
                                    if (port in 1..65535) {
                                        settingsViewModel.updateEsp32Port(port)
                                    }
                                }
                            },
                            label = { Text("Port") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )

                        // Connection status indicator
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val statusColor = Color(0xFF9E9E9E) // Gray for disconnected
                            val statusText = "Status shown on camera screen"

                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }

            // Advanced Settings
            SectionHeader(title = "Advanced")

            // Nothing Labels — checkbox list from loaded model labels
            SettingsCard {
                Column {
                    Text(
                        text = "Ignore Labels",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Select labels to ignore during detection",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (availableLabels.isNotEmpty()) {
                        val ignoredSet = remember(config.nothingLabels) {
                            config.nothingLabels.map { it.lowercase() }.toSet()
                        }

                        availableLabels.forEach { label ->
                            val isIgnored = ignoredSet.contains(label.lowercase())
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { settingsViewModel.toggleIgnoreLabel(label) }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isIgnored,
                                    onCheckedChange = { settingsViewModel.toggleIgnoreLabel(label) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "No model loaded. Load a model to see available labels.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
            }

            // About
            SectionHeader(title = "About")

            SettingsCard {
                Column {
                    Text(
                        text = "ODAA - Object Detection Android App",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Version 1.0.0",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "Real-time waste classification using TensorFlow Lite",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun SettingsCard(
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}
