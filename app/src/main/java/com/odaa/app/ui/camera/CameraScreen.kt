package com.odaa.app.ui.camera

import android.Manifest
import android.util.Log
import android.view.ViewGroup
import androidx.camera.core.AspectRatio
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ModelTraining
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import com.odaa.app.camera.FrameAnalyzer
import com.odaa.app.ui.camera.components.DetectionCard
import com.odaa.app.ui.camera.components.DetectionOverlay
import java.util.concurrent.Executors

/**
 * Main camera screen with real-time classification overlay.
 * Uses a 4:3 bounded preview at the top with a detection card below.
 */
@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToBins: () -> Unit,
    onNavigateToModel: () -> Unit,
    cameraViewModel: CameraViewModel = viewModel()
) {
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)

    LaunchedEffect(Unit) {
        if (!cameraPermissionState.status.isGranted) {
            cameraPermissionState.launchPermissionRequest()
        }
    }

    val detectionState by cameraViewModel.detectionState.collectAsState()
    val config by cameraViewModel.config.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Top bar overlaid on preview area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f) // 4:3 in portrait = width:height = 3:4
        ) {
            if (cameraPermissionState.status.isGranted) {
                // Camera preview — bounded to 4:3
                CameraPreview(
                    cameraViewModel = cameraViewModel,
                    useFrontCamera = config.useFrontCamera,
                    frameIntervalMs = config.frameIntervalMs
                )

                // Overlay
                DetectionOverlay(
                    showGrid = config.showGridOverlay
                )
            } else {
                // Permission not granted
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (cameraPermissionState.status.shouldShowRationale) {
                        Text(
                            text = "Camera permission is required for waste classification.\nPlease grant camera access in Settings.",
                            color = Color.White,
                            modifier = Modifier.padding(32.dp)
                        )
                    } else {
                        Text(
                            text = "Requesting camera permission...",
                            color = Color.White,
                            modifier = Modifier.padding(32.dp)
                        )
                    }
                }
            }

            // Top bar
            TopAppBar(
                title = {
                    Text(
                        text = "ODAA",
                        color = Color.White
                    )
                },
                actions = {
                    IconButton(onClick = onNavigateToModel) {
                        Icon(
                            Icons.Default.ModelTraining,
                            contentDescription = "Model",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = onNavigateToBins) {
                        Icon(
                            Icons.Default.Category,
                            contentDescription = "Bins",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                modifier = Modifier.statusBarsPadding()
            )
        }

        // Detection result card below the preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            DetectionCard(
                detectionState = detectionState,
                showConfidence = config.showConfidenceValues
            )
        }
    }
}

@Composable
private fun CameraPreview(
    cameraViewModel: CameraViewModel,
    useFrontCamera: Boolean,
    frameIntervalMs: Long
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    val frameAnalyzer = remember {
        FrameAnalyzer(
            classifier = cameraViewModel.getClassifier(),
            frameIntervalMs = frameIntervalMs,
            onResult = { result -> cameraViewModel.onClassificationResult(result) }
        )
    }

    val isModelReady by cameraViewModel.isModelReady.collectAsState()

    // Update analyzer when classifier or settings change
    LaunchedEffect(isModelReady) {
        frameAnalyzer.updateClassifier(cameraViewModel.getClassifier())
    }

    LaunchedEffect(frameIntervalMs) {
        frameAnalyzer.updateFrameInterval(frameIntervalMs)
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
        }
    }

    // Hold a reference to the PreviewView so LaunchedEffect can access it
    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = PreviewView.ScaleType.FIT_CENTER
        }
    }

    // Bind camera only when useFrontCamera changes (not on every recomposition)
    LaunchedEffect(useFrontCamera) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()

                @Suppress("DEPRECATION")
                val preview = Preview.Builder()
                    .setTargetAspectRatio(AspectRatio.RATIO_4_3)
                    .build()
                    .also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }

                @Suppress("DEPRECATION")
                val imageAnalysis = ImageAnalysis.Builder()
                    .setTargetAspectRatio(AspectRatio.RATIO_4_3)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                    .build()
                    .also {
                        it.setAnalyzer(cameraExecutor, frameAnalyzer)
                    }

                val cameraSelector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    imageAnalysis
                )
            } catch (e: Exception) {
                Log.e("CameraScreen", "Camera binding failed", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize()
    )
}
