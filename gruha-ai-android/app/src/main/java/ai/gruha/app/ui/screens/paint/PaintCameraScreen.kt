package ai.gruha.app.ui.screens.paint

import ai.gruha.app.GruhaApplication
import ai.gruha.app.util.ImageCompressor
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.common.util.concurrent.ListenableFuture
import java.io.File
import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaintCameraScreen(
    projectId: String,
    onBack: () -> Unit,
    onCaptured: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val app = context.applicationContext as GruhaApplication
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED,
        )
    }
    val launcher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted -> hasPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasPermission) launcher.launch(Manifest.permission.CAMERA)
    }

    val previewView = remember { PreviewView(context) }
    val imageCapture = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build() }
    DisposableEffect(hasPermission, lifecycleOwner) {
        if (!hasPermission) {
            return@DisposableEffect onDispose { }
        }
        val cameraProviderFuture: ListenableFuture<ProcessCameraProvider> =
            ProcessCameraProvider.getInstance(context)
        val executor = Executors.newSingleThreadExecutor()
        val listener =
            Runnable {
                val provider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                val selector = CameraSelector.DEFAULT_BACK_CAMERA
                provider.unbindAll()
                val cam =
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        imageCapture,
                    )
                cam.cameraControl.setExposureCompensationIndex(0)
                cam.cameraControl.setAeLock(true)
            }
        cameraProviderFuture.addListener(listener, ContextCompat.getMainExecutor(context))
        onDispose {
            runCatching {
                cameraProviderFuture.get().unbindAll()
            }
            executor.shutdown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Wall photo") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
        ) {
            if (hasPermission) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize(),
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val thirdW = size.width / 3f
                    val thirdH = size.height / 3f
                    val gridColor = Color.White.copy(alpha = 0.35f)
                    drawLine(gridColor, Offset(thirdW, 0f), Offset(thirdW, size.height), strokeWidth = 2f)
                    drawLine(gridColor, Offset(2 * thirdW, 0f), Offset(2 * thirdW, size.height), strokeWidth = 2f)
                    drawLine(gridColor, Offset(0f, thirdH), Offset(size.width, thirdH), strokeWidth = 2f)
                    drawLine(gridColor, Offset(0f, 2 * thirdH), Offset(size.width, 2 * thirdH), strokeWidth = 2f)
                    val cx = size.width / 2
                    val cy = size.height / 2
                    val r = size.minDimension * 0.12f
                    val path =
                        Path().apply {
                            moveTo(cx - r, cy)
                            lineTo(cx + r, cy)
                            moveTo(cx, cy - r)
                            lineTo(cx, cy + r)
                        }
                    drawPath(path, Color.White.copy(alpha = 0.7f), style = Stroke(width = 3f))
                }
                Text(
                    "Keep the main wall in the center",
                    modifier =
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(16.dp)
                            .background(Color.Black.copy(alpha = 0.45f), MaterialTheme.shapes.small)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                )
                Button(
                    onClick = {
                        val out = File(context.cacheDir, "capture_${System.currentTimeMillis()}.jpg")
                        val opts = ImageCapture.OutputFileOptions.Builder(out).build()
                        imageCapture.takePicture(
                            opts,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                    val compressed = ImageCompressor.compressToJpegFile(context, out)
                                    out.delete()
                                    app.pendingPaintImagePath = compressed.absolutePath
                                    onCaptured()
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    // stay on screen; could show snackbar
                                }
                            },
                        )
                    },
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(16.dp),
                ) {
                    Text("Capture")
                }
            } else {
                Text(
                    "Camera permission is required.",
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }
}
