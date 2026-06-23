package com.example.avatarxdemo.ui.screens

import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.avatarxdemo.camera.CameraManager
import com.example.avatarxdemo.overlay.SkeletonOverlay
import com.example.avatarxdemo.pose.BodyMeasurementEstimator
import com.example.avatarxdemo.pose.PoseResult
import com.example.avatarxdemo.pose.PoseAnalyzer
import com.example.avatarxdemo.ui.components.CameraPermissionGate
import com.example.avatarxdemo.ui.components.StatChip
import com.example.avatarxdemo.ui.theme.AccentPrimary
import com.example.avatarxdemo.ui.theme.AccentSecondary
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun BodyTrackingScreen(onBack: () -> Unit) {
    CameraPermissionGate {
        BodyTrackingContent(onBack)
    }
}

@Composable
private fun BodyTrackingContent(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val cameraManager = remember { CameraManager(context, lifecycleOwner) }
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }

    var poseResult by remember { mutableStateOf<PoseResult?>(null) }
    var fps by remember { mutableFloatStateOf(0f) }
    var frameCount by remember { mutableIntStateOf(0) }
    var lastFpsTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val poseAnalyzer = remember {
        PoseAnalyzer(
            context = context,
            isFrontCamera = { cameraManager.lensFacing == androidx.camera.core.CameraSelector.LENS_FACING_FRONT },
            onResults = { result ->
                poseResult = result
                frameCount++
                val now = System.currentTimeMillis()
                if (now - lastFpsTime >= 1000) {
                    fps = frameCount * 1000f / (now - lastFpsTime)
                    frameCount = 0
                    lastFpsTime = now
                }
            },
            onError = { /* tracking simply pauses until the next frame succeeds */ }
        )
    }

    DisposableEffect(Unit) {
        cameraManager.startCamera(previewView, poseAnalyzer)
        onDispose {
            poseAnalyzer.close()
            cameraManager.shutdown()
        }
    }

    val proportions = remember(poseResult) {
        poseResult?.let { BodyMeasurementEstimator.estimate(it) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

        SkeletonOverlay(pose = poseResult, modifier = Modifier.fillMaxSize())

        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }

            StatChip(label = "FPS", value = fps.roundToInt().toString(), accent = AccentSecondary)

            IconButton(
                onClick = { cameraManager.switchCamera(previewView, poseAnalyzer) },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Switch camera", tint = Color.White)
            }
        }

        // Bottom proportions readout
        if (proportions != null && proportions.shoulderWidthPx > 0f) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(20.dp),
                color = Color.Black.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.large
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Live Body Proportions",
                        color = AccentPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ProportionRow("Shoulder width", "${proportions.shoulderWidthPx.roundToInt()} px")
                    ProportionRow("Hip width", "${proportions.hipWidthPx.roundToInt()} px")
                    ProportionRow("Torso height", "${proportions.torsoHeightPx.roundToInt()} px")
                    ProportionRow(
                        "Shoulder:Hip ratio",
                        String.format(Locale.US, "%.2f", proportions.shoulderToHipRatio)
                    )
                }
            }
        } else {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(24.dp),
                color = Color.Black.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.large
            ) {
                Text(
                    text = "Step back so your full body is visible",
                    color = Color.White,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ProportionRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color(0xFFB8BCC8), style = MaterialTheme.typography.bodyMedium)
        Text(text = value, color = Color.White, style = MaterialTheme.typography.bodyMedium)
    }
}
