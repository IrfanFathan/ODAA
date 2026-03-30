package com.odaa.app.ui.camera.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Camera overlay with targeting reticle and optional grid.
 */
@Composable
fun DetectionOverlay(
    showGrid: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val canvasWidth = size.width
        val canvasHeight = size.height

        // Semi-transparent overlay outside the reticle area
        val reticleSize = minOf(canvasWidth, canvasHeight) * 0.65f
        val reticleLeft = (canvasWidth - reticleSize) / 2
        val reticleTop = (canvasHeight - reticleSize) / 2.5f

        // Draw darkened overlay
        drawRect(
            color = Color.Black.copy(alpha = 0.3f),
            size = size
        )

        // Cut out the reticle area (clear the center)
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(reticleLeft, reticleTop),
            size = Size(reticleSize, reticleSize),
            cornerRadius = CornerRadius(24f, 24f),
            blendMode = BlendMode.Clear
        )

        // Draw reticle border
        drawRoundRect(
            color = Color.White.copy(alpha = 0.8f),
            topLeft = Offset(reticleLeft, reticleTop),
            size = Size(reticleSize, reticleSize),
            cornerRadius = CornerRadius(24f, 24f),
            style = Stroke(width = 3f)
        )

        // Draw corner brackets
        val bracketLength = reticleSize * 0.12f
        val bracketStroke = 5f
        val bracketColor = Color.White

        // Top-left corner
        drawLine(bracketColor, Offset(reticleLeft, reticleTop + 24f), Offset(reticleLeft, reticleTop + bracketLength), strokeWidth = bracketStroke)
        drawLine(bracketColor, Offset(reticleLeft, reticleTop), Offset(reticleLeft + bracketLength, reticleTop), strokeWidth = bracketStroke)

        // Top-right corner
        drawLine(bracketColor, Offset(reticleLeft + reticleSize, reticleTop + 24f), Offset(reticleLeft + reticleSize, reticleTop + bracketLength), strokeWidth = bracketStroke)
        drawLine(bracketColor, Offset(reticleLeft + reticleSize, reticleTop), Offset(reticleLeft + reticleSize - bracketLength, reticleTop), strokeWidth = bracketStroke)

        // Bottom-left corner
        drawLine(bracketColor, Offset(reticleLeft, reticleTop + reticleSize - 24f), Offset(reticleLeft, reticleTop + reticleSize - bracketLength), strokeWidth = bracketStroke)
        drawLine(bracketColor, Offset(reticleLeft, reticleTop + reticleSize), Offset(reticleLeft + bracketLength, reticleTop + reticleSize), strokeWidth = bracketStroke)

        // Bottom-right corner
        drawLine(bracketColor, Offset(reticleLeft + reticleSize, reticleTop + reticleSize - 24f), Offset(reticleLeft + reticleSize, reticleTop + reticleSize - bracketLength), strokeWidth = bracketStroke)
        drawLine(bracketColor, Offset(reticleLeft + reticleSize, reticleTop + reticleSize), Offset(reticleLeft + reticleSize - bracketLength, reticleTop + reticleSize), strokeWidth = bracketStroke)

        // Optional grid
        if (showGrid) {
            val gridColor = Color.White.copy(alpha = 0.3f)
            val thirdW = reticleSize / 3f
            val thirdH = reticleSize / 3f

            // Vertical lines
            for (i in 1..2) {
                drawLine(
                    gridColor,
                    Offset(reticleLeft + thirdW * i, reticleTop),
                    Offset(reticleLeft + thirdW * i, reticleTop + reticleSize),
                    strokeWidth = 1f
                )
            }

            // Horizontal lines
            for (i in 1..2) {
                drawLine(
                    gridColor,
                    Offset(reticleLeft, reticleTop + thirdH * i),
                    Offset(reticleLeft + reticleSize, reticleTop + thirdH * i),
                    strokeWidth = 1f
                )
            }
        }
    }
}
