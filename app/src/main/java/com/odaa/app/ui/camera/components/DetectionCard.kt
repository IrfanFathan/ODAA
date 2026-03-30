package com.odaa.app.ui.camera.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.odaa.app.data.model.DetectionState
import com.odaa.app.ui.theme.DetectedColor
import com.odaa.app.ui.theme.ErrorColor
import com.odaa.app.ui.theme.UnmappedColor
import com.odaa.app.ui.theme.WaitingColor
import com.odaa.app.util.toComposeColor
import com.odaa.app.util.toPercentString

/**
 * Card that displays the current detection result at the bottom of the camera screen.
 */
@Composable
fun DetectionCard(
    detectionState: DetectionState,
    showConfidence: Boolean = true,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + slideInVertically { it },
        exit = fadeOut() + slideOutVertically { it },
        modifier = modifier
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.Black.copy(alpha = 0.85f)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            when (detectionState) {
                is DetectionState.Waiting -> {
                    WaitingContent()
                }

                is DetectionState.NoModel -> {
                    NoModelContent()
                }

                is DetectionState.Detected -> {
                    DetectedContent(
                        label = detectionState.label,
                        binName = detectionState.bin.name,
                        binEmoji = detectionState.bin.emoji,
                        binColor = detectionState.bin.colorHex.toComposeColor(),
                        confidence = detectionState.confidence,
                        showConfidence = showConfidence
                    )
                }

                is DetectionState.Unmapped -> {
                    UnmappedContent(
                        label = detectionState.label,
                        confidence = detectionState.confidence,
                        showConfidence = showConfidence
                    )
                }

                is DetectionState.Error -> {
                    ErrorContent(message = detectionState.message)
                }
            }
        }
    }
}

@Composable
private fun WaitingContent() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(WaitingColor)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = "Point camera at a waste item",
            color = Color.White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
private fun NoModelContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "No Model Loaded",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Go to Model Management to load a TFLite model",
            color = Color.White.copy(alpha = 0.6f),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DetectedContent(
    label: String,
    binName: String,
    binEmoji: String,
    binColor: Color,
    confidence: Float,
    showConfidence: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Bin emoji and color indicator
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(binColor.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = binEmoji.ifEmpty { "\u2699" },
                fontSize = 28.sp
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label.replaceFirstChar { it.uppercase() },
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(DetectedColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = binName,
                    color = binColor,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (showConfidence) {
            Text(
                text = confidence.toPercentString(),
                color = DetectedColor,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun UnmappedContent(
    label: String,
    confidence: Float,
    showConfidence: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(UnmappedColor.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "?", fontSize = 28.sp, color = UnmappedColor)
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label.replaceFirstChar { it.uppercase() },
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(UnmappedColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Not mapped to any bin",
                    color = UnmappedColor,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        if (showConfidence) {
            Text(
                text = confidence.toPercentString(),
                color = UnmappedColor,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ErrorContent(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(ErrorColor)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = message,
            color = ErrorColor,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}
