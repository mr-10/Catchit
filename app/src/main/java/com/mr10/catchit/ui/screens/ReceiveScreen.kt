package com.mr10.catchit.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.mr10.catchit.ui.components.ConnectionPrepDialog
import com.mr10.catchit.ui.receive.ReceiveViewModel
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
    
    var showPrepDialog by remember { mutableStateOf(false) }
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
        
        if (!hasCameraPermission) {
            permissionLauncher.launch(PermissionUtils.getReceivePermissions())
        }
    }

    if (showPrepDialog) {
        ConnectionPrepDialog(
            isSender = false,
            onOpenSettings = { viewModel.openWifiSettings() },
            onCheckReady = {
                val ip = NetworkUtils.getLocalIpAddress(context)
                if (ip != "0.0.0.0") {
                    isConnectionReady = true
                    showPrepDialog = false
                }
            },
            onDismiss = { showPrepDialog = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Receive Files") })
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (!isConnectionReady) {
                Box(modifier = Modifier.weight(0.6f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Wifi,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { showPrepDialog = true }) {
                            Text("Setup Connection")
                        }
                    }
                }
            } else if (!hasCameraPermission) {
                Box(modifier = Modifier.weight(0.6f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Camera permission is required to scan QR code")
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { permissionLauncher.launch(PermissionUtils.getReceivePermissions()) }) {
                            Text("Grant Permission")
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.weight(0.6f).fillMaxWidth()) {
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
                                                val parts = data.split(":")
                                                if (parts.size == 2) {
                                                    onIpScanned(parts[0], parts[1].toInt())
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
                }
            }

            Column(
                modifier = Modifier
                    .weight(0.4f)
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OutlinedTextField(
                    value = manualIp,
                    onValueChange = { manualIp = it },
                    label = { Text("Manual IP (e.g. 192.168.1.5)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        val parts = manualIp.split(":")
                        if (parts.size == 2) {
                            onIpScanned(parts[0], parts[1].toInt())
                        } else if (parts.size == 1) {
                            onIpScanned(parts[0], 8080)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = manualIp.isNotEmpty()
                ) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Connect Manually")
                }
            }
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
                    barcode.rawValue?.let { 
                        if (it.startsWith("CATCHIT:")) {
                            onDataScanned(it.removePrefix("CATCHIT:"))
                        }
                    }
                }
            }
            .addOnFailureListener {
                it.printStackTrace()
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    } else {
        imageProxy.close()
    }
}
