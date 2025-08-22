package com.muaz.myapplication

import android.Manifest
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.chaquo.python.Python
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionStatus
import com.google.accompanist.permissions.rememberPermissionState
import org.json.JSONObject
import java.util.*

@androidx.camera.core.ExperimentalGetImage
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun MainScreen() {
    val context = LocalContext.current
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)
    var colorInfo by remember { mutableStateOf("Waiting for color...") }
    var previewColor by remember { mutableStateOf(Color.Gray) }
    var calibrationMode by remember { mutableStateOf(false) }

    // ✅ TextToSpeech setup
    val ttsRef = remember { mutableStateOf<TextToSpeech?>(null) }

    LaunchedEffect(Unit) {
        ttsRef.value = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsRef.value?.language = Locale.US
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            ttsRef.value?.shutdown()
        }
    }

    when (val permissionStatus = cameraPermissionState.status) {
        is PermissionStatus.Granted -> {
            Box(modifier = Modifier.fillMaxSize()) {
                CameraView(
                    onColorDetected = { r, g, b ->
                        try {
                            val py = Python.getInstance()
                            val module = py.getModule("hello")

                            val jsonString = module.callAttr("get_color_info", r, g, b).toString()
                            val result = JSONObject(jsonString)

                            val name = result.getString("name")
                            val rgb = result.getString("rgb")
                            val hex = result.getString("hex")

                            colorInfo = "Name: $name\nRGB: $rgb\nHex: $hex"
                            previewColor = Color(r, g, b)

                            // ✅ Speak detected color name
                            ttsRef.value?.speak(name, TextToSpeech.QUEUE_FLUSH, null, null)
                        } catch (e: Exception) {
                            colorInfo = "Error: ${e.message}"
                            previewColor = Color.Gray
                        }
                    },
                    calibrateWhite = calibrationMode,
                    onCalibrateWhite = { r, g, b ->
                        try {
                            val py = Python.getInstance()
                            val module = py.getModule("hello")
                            module.callAttr("set_white_reference", r, g, b)
                            colorInfo = "✅ Calibration done! White reference set."
                            previewColor = Color(r, g, b)
                            calibrationMode = false

                            // ✅ Speak confirmation
                            ttsRef.value?.speak("Calibration complete", TextToSpeech.QUEUE_FLUSH, null, null)
                        } catch (e: Exception) {
                            colorInfo = "Error: ${e.message}"
                        }
                    }
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            calibrationMode = true
                            colorInfo = "Tap on a white or neutral area to calibrate."
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !calibrationMode
                    ) {
                        Text("Calibrate White")
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .background(previewColor)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = colorInfo,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }
        }

        is PermissionStatus.Denied -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Camera permission is required.")
                Button(onClick = { cameraPermissionState.launchPermissionRequest() }) {
                    Text("Grant Permission")
                }

                if (permissionStatus.shouldShowRationale) {
                    Text(
                        "We need access to your camera to detect colors in real time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
    }
}
