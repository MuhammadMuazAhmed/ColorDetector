package com.muaz.myapplication

import android.graphics.ImageFormat
import android.os.Handler
import android.os.Looper
import android.util.Size
import android.view.MotionEvent
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.nio.ByteBuffer

@androidx.camera.core.ExperimentalGetImage
@Composable
fun CameraView(
    onColorDetected: (Int, Int, Int) -> Unit,
    calibrateWhite: Boolean = false,
    onCalibrateWhite: ((Int, Int, Int) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var showFocusIndicator by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)

                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()

                    val preview = Preview.Builder().build().apply {
                        setSurfaceProvider(previewView.surfaceProvider)
                    }

                    val imageAnalyzer = ImageAnalysis.Builder()
                        .setTargetResolution(Size(640, 480))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageAnalyzer
                    )

                    previewView.setOnTouchListener { view, event ->
                        if (event.action == MotionEvent.ACTION_DOWN) {
                            val factory = previewView.meteringPointFactory
                            val point = factory.createPoint(event.x, event.y)
                            val action = FocusMeteringAction.Builder(point).build()
                            camera.cameraControl.startFocusAndMetering(action)

                            previewView.bitmap?.let { bitmap ->
                                val x = event.x.toInt().coerceIn(0, bitmap.width - 1)
                                val y = event.y.toInt().coerceIn(0, bitmap.height - 1)

                                try {
                                    val pixel = bitmap.getPixel(x, y)
                                    val r = (pixel shr 16) and 0xFF
                                    val g = (pixel shr 8) and 0xFF
                                    val b = pixel and 0xFF

                                    if (calibrateWhite && onCalibrateWhite != null) {
                                        onCalibrateWhite(r, g, b)
                                    } else {
                                        onColorDetected(r, g, b)
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }

                            focusPoint = Offset(event.x, event.y)
                            showFocusIndicator = true
                            Handler(Looper.getMainLooper()).postDelayed({
                                showFocusIndicator = false
                            }, 1200)

                            view.performClick()
                            true
                        } else {
                            false
                        }
                    }

                }, ContextCompat.getMainExecutor(ctx))

                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        if (showFocusIndicator && focusPoint != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.White,
                    radius = 40f,
                    center = focusPoint!!
                )
                drawCircle(
                    color = Color.Black,
                    radius = 20f,
                    center = focusPoint!!
                )
            }
        }
    }
}
