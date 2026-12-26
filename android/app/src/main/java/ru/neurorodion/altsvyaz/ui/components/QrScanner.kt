package ru.neurorodion.altsvyaz.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Достаёт 6-значный код привязки из содержимого QR-кода.
 * Поддерживает `altsvyaz://link?code=123456`, любые ссылки с `code=123456`
 * и просто 6 цифр.
 */
fun parseLinkCode(raw: String?): String? {
    val text = (raw ?: "").trim()
    if (text.isEmpty()) return null
    val m = Regex("(?i)(?:code=|link/)(\\d{6})").find(text)
    if (m != null) return m.groupValues[1]
    if (Regex("^\\d{6}$").matches(text)) return text
    val digits = Regex("(\\d{6})").find(text)
    return digits?.groupValues?.get(1)
}

/** Сканирует QR-код из выбранного изображения/скриншота через ML Kit. */
fun scanQrFromUri(context: Context, uri: Uri, onResult: (String?) -> Unit) {
    val options = BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .build()
    val scanner = BarcodeScanning.getClient(options)
    try {
        val image = InputImage.fromFilePath(context, uri)
        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                val raw = barcodes.firstNotNullOfOrNull { it.rawValue }
                scanner.close()
                onResult(parseLinkCode(raw))
            }
            .addOnFailureListener {
                scanner.close()
                onResult(null)
            }
    } catch (_: Exception) {
        try { scanner.close() } catch (_: Exception) { }
        onResult(null)
    }
}

/**
 * Настоящий сканер QR-кодов камерой: CameraX (Preview + ImageAnalysis)
 * + ML Kit Barcode Scanning. При наведении на QR-код сразу возвращает
 * 6-значный код через onDetected (ровно один раз).
 */
@Composable
fun QrCameraScanner(
    modifier: Modifier = Modifier,
    onDetected: (String) -> Unit,
    onPermissionDenied: () -> Unit = {},
    parse: (String?) -> String? = { parseLinkCode(it) },
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
        if (!granted) onPermissionDenied()
    }
    LaunchedEffect(Unit) {
        if (!hasPermission) {
            try { permissionLauncher.launch(Manifest.permission.CAMERA) } catch (_: Exception) { }
        }
    }

    if (!hasPermission) {
        Box(
            modifier = modifier.background(Color(0xFF0B0F17)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "Разрешите доступ к камере, чтобы сканировать QR-код",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(24.dp),
            )
        }
        return
    }

    val handled = remember { AtomicBoolean(false) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build(),
        )
    }
    DisposableEffect(Unit) {
        onDispose {
            try { scanner.close() } catch (_: Exception) { }
            try { analysisExecutor.shutdown() } catch (_: Exception) { }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
            val providerFuture = ProcessCameraProvider.getInstance(ctx)
            providerFuture.addListener({
                try {
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                        if (handled.get()) {
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        val mediaImage = imageProxy.image
                        if (mediaImage == null) {
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        val input = InputImage.fromMediaImage(
                            mediaImage, imageProxy.imageInfo.rotationDegrees,
                        )
                        scanner.process(input)
                            .addOnSuccessListener { barcodes ->
                                for (b in barcodes) {
                                    val code = parse(b.rawValue)
                                    if (code != null && handled.compareAndSet(false, true)) {
                                        onDetected(code)
                                        break
                                    }
                                }
                            }
                            .addOnCompleteListener { imageProxy.close() }
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis,
                    )
                } catch (_: Exception) { }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        },
    )
}
