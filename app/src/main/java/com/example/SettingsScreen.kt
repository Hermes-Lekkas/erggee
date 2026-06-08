package com.example

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(viewModel: MusicViewModel, uiState: MusicUiState) {
    val haptic = rememberAppHapticFeedback()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(BorderStroke(1.dp, Color(0x1CFFFFFF)), RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0x0CFFFFFF)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "High Quality Streaming", 
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Stream up to 320 kbps studio sound quality when available",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.5f)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Switch(
                        checked = uiState.highQualityEnabled,
                        onCheckedChange = {
                            haptic.success()
                            viewModel.toggleHighQuality(it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            uncheckedThumbColor = Color.White.copy(alpha = 0.6f),
                            uncheckedTrackColor = Color.White.copy(alpha = 0.1f)
                        )
                    )
                }

                HorizontalDivider(color = Color(0x18FFFFFF), thickness = 1.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Offline Playback Mode", 
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Keep scanned offline sound tracks persistent for network independent playback",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.5f)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Switch(
                        checked = uiState.offlinePlaybackEnabled,
                        onCheckedChange = {
                            haptic.success()
                            viewModel.toggleOfflinePlayback(it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            uncheckedThumbColor = Color.White.copy(alpha = 0.6f),
                            uncheckedTrackColor = Color.White.copy(alpha = 0.1f)
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Storage & Media",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(BorderStroke(1.dp, Color(0x1CFFFFFF)), RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0x0CFFFFFF)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Text(
                    text = "Scan for Music Files",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Deep scan your device for any new music tracks in the Music or Downloads folders. May take a few seconds.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.5f)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        haptic.success()
                        viewModel.scanSongs(true)
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Start Deep Scan",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Dynamic Island Configuration",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(BorderStroke(1.dp, Color(0x1CFFFFFF)), RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0x0CFFFFFF)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                // Enable/Disable Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Show Dynamic Island",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Enable interactive status capsule for active playbacks",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.5f)
                        )
                    }
                    Switch(
                        checked = uiState.dynamicIslandEnabled,
                        onCheckedChange = {
                            haptic.success()
                            viewModel.toggleDynamicIsland(it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            uncheckedThumbColor = Color.White.copy(alpha = 0.6f),
                            uncheckedTrackColor = Color.White.copy(alpha = 0.1f)
                        )
                    )
                }

                if (uiState.dynamicIslandEnabled) {
                    HorizontalDivider(color = Color(0x18FFFFFF), thickness = 1.dp, modifier = Modifier.padding(vertical = 16.dp))

                    // Placement Options
                    Text(
                        text = "Camera Notch Compatibility Preset",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Cope with different phone cameras by selecting the safest location:",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DynamicIslandPlacement.values().forEach { placement ->
                            val isSelected = uiState.dynamicIslandPlacement == placement
                            val label = when (placement) {
                                DynamicIslandPlacement.AUTOMATIC_CAMERA_CUTOUT -> "Auto Camera Wrap (Native Island) - Recommended"
                                DynamicIslandPlacement.CENTER_BELOW_NOTCH -> "Centered (Below Notch)"
                                DynamicIslandPlacement.STATUS_BAR_OVERLAP -> "Top Overlap (Status Bar) - Symmetrical"
                                DynamicIslandPlacement.FLOATING_BOTTOM -> "Bottom Floating (Navigation Safe)"
                            }
                            val desc = when (placement) {
                                DynamicIslandPlacement.AUTOMATIC_CAMERA_CUTOUT -> "Automatically locates hardware camera punch-hole pixel coordinates and dynamically sizes around it."
                                DynamicIslandPlacement.CENTER_BELOW_NOTCH -> "Placed right under the status bar. 100% visible on any camera cutout."
                                DynamicIslandPlacement.STATUS_BAR_OVERLAP -> "Hugs the very top. Sits inside traditional thin-bezel/punch status bars."
                                DynamicIslandPlacement.FLOATING_BOTTOM -> "Slices bottom safe-zone above navigation row. Best for giant tablets."
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptic.majorClick()
                                        viewModel.setDynamicIslandPlacement(placement)
                                    }
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color(0x11FFFFFF),
                                        shape = RoundedCornerShape(12.dp)
                                    ),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color(0x04FFFFFF)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = {
                                            haptic.majorClick()
                                            viewModel.setDynamicIslandPlacement(placement)
                                        },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = MaterialTheme.colorScheme.primary,
                                            unselectedColor = Color.White.copy(alpha = 0.3f)
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White
                                        )
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.5f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0x18FFFFFF), thickness = 1.dp, modifier = Modifier.padding(vertical = 16.dp))

                    // Alignment Y Offset Fine-tuning
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Camera Notch Y-Offset Tuning",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Fine-tune the capsule position vertically",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.5f)
                            )
                        }
                        Text(
                            text = "${uiState.dynamicIslandOffset.roundToInt()} dp",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    var lastOffsetStep by remember { mutableStateOf(-1) }
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = uiState.dynamicIslandOffset,
                        onValueChange = {
                            viewModel.setDynamicIslandOffset(it)
                            val currentStep = (it / 8f).toInt()
                            if (currentStep != lastOffsetStep) {
                                haptic.tick()
                                lastOffsetStep = currentStep
                            }
                        },
                        onValueChangeFinished = {
                            haptic.majorClick()
                            lastOffsetStep = -1
                        },
                        valueRange = -100f..250f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.1f)
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Alignment X Offset Fine-tuning
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Camera Notch X-Offset Tuning",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Fine-tune the capsule position horizontally",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.5f)
                            )
                        }
                        Text(
                            text = "${uiState.dynamicIslandOffsetX.roundToInt()} dp",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    var lastOffsetXStep by remember { mutableStateOf(-1) }
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = uiState.dynamicIslandOffsetX,
                        onValueChange = {
                            viewModel.setDynamicIslandOffsetX(it)
                            val currentStep = (it / 8f).toInt()
                            if (currentStep != lastOffsetXStep) {
                                haptic.tick()
                                lastOffsetXStep = currentStep
                            }
                        },
                        onValueChangeFinished = {
                            haptic.majorClick()
                            lastOffsetXStep = -1
                        },
                        valueRange = -200f..200f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.1f)
                        )
                    )

                    HorizontalDivider(color = Color(0x12FFFFFF), thickness = 1.dp, modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Pill Width Scale",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Adjust the horizontal fit for your device",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.5f)
                            )
                        }
                        Text(
                            text = "${uiState.dynamicIslandWidthPercent.roundToInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    var lastWidthStep by remember { mutableStateOf(-1) }
                    Spacer(modifier = Modifier.height(4.dp))
                    Slider(
                        value = uiState.dynamicIslandWidthPercent,
                        onValueChange = {
                            viewModel.setDynamicIslandWidthPercent(it)
                            val currentStep = (it / 4f).toInt()
                            if (currentStep != lastWidthStep) {
                                haptic.tick()
                                lastWidthStep = currentStep
                            }
                        },
                        onValueChangeFinished = {
                            haptic.majorClick()
                            lastWidthStep = -1
                        },
                        valueRange = 60f..180f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.1f)
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Pill Height Scale",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Adjust the vertical fit for your device",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.5f)
                            )
                        }
                        Text(
                            text = "${uiState.dynamicIslandHeightPercent.roundToInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    var lastHeightStep by remember { mutableStateOf(-1) }
                    Spacer(modifier = Modifier.height(4.dp))
                    Slider(
                        value = uiState.dynamicIslandHeightPercent,
                        onValueChange = {
                            viewModel.setDynamicIslandHeightPercent(it)
                            val currentStep = (it / 4f).toInt()
                            if (currentStep != lastHeightStep) {
                                haptic.tick()
                                lastHeightStep = currentStep
                            }
                        },
                        onValueChangeFinished = {
                            haptic.majorClick()
                            lastHeightStep = -1
                        },
                        valueRange = 60f..180f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.1f)
                        )
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(100.dp)) // Safe-padding bottom to avoid navigation overlap
    }
}
