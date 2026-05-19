package com.mr10.catchit.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.mr10.catchit.ui.components.ConnectionPrepDialog
import com.mr10.catchit.ui.components.HeroButton
import com.mr10.catchit.ui.components.PremiumSurface
import com.mr10.catchit.ui.receive.ReceiveViewModel
import com.mr10.catchit.ui.theme.EmeraldGreen
import com.mr10.catchit.util.NetworkUtils
import com.mr10.catchit.util.PermissionUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiveScreen(
    viewModel: ReceiveViewModel,
    onIpScanned: (String, Int) -> Unit
) {
    val context = LocalContext.current
    var manualIp by remember { mutableStateOf("") }
    val lifecycleOwner = LocalLifecycleOwner.current
    
    var isScanning by remember { mutableStateOf(false) }
    var isConnectionReady by remember { mutableStateOf(false) }
    var hasCameraPermission by remember { mutableStateOf(PermissionUtils.hasPermissions(context, PermissionUtils.getReceivePermissions())) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { permissions ->
            hasCameraPermission = permissions[Manifest.permission.CAMERA] == true
            isConnectionReady = NetworkUtils.getLocalIpAddress(context) != "0.0.0.0"
        }
    )

    LaunchedEffect(Unit) {
        val ip = NetworkUtils.getLocalIpAddress(context)
        isConnectionReady = ip != "0.0.0.0"
    }

    PremiumSurface {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            // Header
            Text(
                text = "Receive Files",
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Wait for a sender to connect",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.outline
            )

            Spacer(modifier = Modifier.height(64.dp))

            // Central Pulsing Hero
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (!isScanning) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        HeroButton(
                            icon = Icons.Rounded.FileDownload,
                            label = "READY TO RECEIVE",
                            primaryColor = EmeraldGreen,
                            onClick = {
                                if (hasCameraPermission) isScanning = true
                                else permissionLauncher.launch(PermissionUtils.getReceivePermissions())
                            }
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = if (isConnectionReady) "Connected to Local Network" else "Waiting for Wi-Fi...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isConnectionReady) EmeraldGreen else Color.Gray
                        )
                    }
                } else {
                    // Camera Scanner
                    ScannerOverlay(
                        onIpScanned = onIpScanned,
                        onClose = { isScanning = false }
                    )
                }
            }

            // Manual Connection Area
            AnimatedVisibility(visible = !isScanning) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    OutlinedTextField(
                        value = manualIp,
                        onValueChange = { manualIp = it },
                        label = { Text("Enter Sender IP") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        trailingIcon = {
                            IconButton(onClick = { 
                                val parts = manualIp.split(":")
                                onIpScanned(parts[0], parts.getOrNull(1)?.toInt() ?: 8080)
                            }) {
                                Icon(Icons.Rounded.QrCodeScanner, null)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ScannerOverlay(
    onIpScanned: (String, Int) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(32.dp))
            .border(2.dp, EmeraldGreen, RoundedCornerShape(32.dp))
    ) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also {
                            it.setAnalyzer(ContextCompat.getMainExecutor(ctx)) { imageProxy ->
                                processImageProxy(imageProxy) { data ->
                                    val parts = data.removePrefix("CATCHIT:").split(":")
                                    if (parts.size >= 1) {
                                        onIpScanned(parts[0], parts.getOrNull(1)?.toInt() ?: 8080)
                                    }
                                }
                            }
                        }
                    try {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            imageAnalysis
                        )
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = Modifier.fillMaxSize()
        )
        
        // Scan Guide
        Box(
            modifier = Modifier
                .size(250.dp)
                .align(Alignment.Center)
                .border(2.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
        )

        IconButton(
            onClick = onClose,
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape)
        ) {
            Icon(Icons.Rounded.QrCodeScanner, null, tint = Color.White)
        }
    }
}

@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
private fun processImageProxy(imageProxy: ImageProxy, onDataScanned: (String) -> Unit) {
    val mediaImage = imageProxy.image
    if (mediaImage != null) {
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        val scanner = BarcodeScanning.getClient()
        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                for (barcode in barcodes) {
                    barcode.rawValue?.let { onDataScanned(it) }
                }
            }
            .addOnFailureListener { it.printStackTrace() }
            .addOnCompleteListener { imageProxy.close() }
    } else {
        imageProxy.close()
    }
}
