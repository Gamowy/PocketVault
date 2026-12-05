package com.app.tcgscanner.ui.views

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.app.tcgscanner.ui.components.CameraHardwareState
import com.app.tcgscanner.ui.components.CameraScannerViewfinder
import com.app.tcgscanner.ui.navigation.CapturedCardPreviewRoute
import com.app.tcgscanner.ui.navigation.ScanResultRoute
import com.app.tcgscanner.ui.navigation.ScannerRoute
import com.app.tcgscanner.ui.theme.TcgScannerTheme
import com.app.tcgscanner.ui.theme.TcgTheme
import com.app.tcgscanner.utils.captureCardPhotoToCache
import kotlinx.coroutines.launch

fun EntryProviderScope<NavKey>.scannerSection(
    onPhotoCaptured: (imagePath: String) -> Unit,
    onIdentifyCard: () -> Unit,
    onOpenCardDetail: (cardId: String) -> Unit,
    onBack: () -> Unit,
) {
    entry<ScannerRoute> {
        ScannerScreen(
            onPhotoCaptured = onPhotoCaptured,
        )
    }

    entry<CapturedCardPreviewRoute> { key ->
        CapturedCardPreviewScreen(
            imagePath = key.imagePath,
            onRetake = onBack,
            onIdentifyCard = onIdentifyCard,
        )
    }

    entry<ScanResultRoute> { key ->
        ScanResultScreen(
            cardId = key.cardId,
            confidence = key.confidence,
            onViewCardDetail = { onOpenCardDetail(key.cardId) },
            onBack = onBack,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    onPhotoCaptured: (imagePath: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA,
            ) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var hasRequestedPermission by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        hasRequestedPermission = true
    }

    LifecycleResumeEffect(Unit) {
        hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        onPauseOrDispose {}
    }

    var lensFacing by rememberSaveable { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var hardwareState by remember { mutableStateOf(CameraHardwareState()) }
    var isCapturing by remember { mutableStateOf(false) }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("TCG Scanner") },
            )
        },
    ) { innerPadding ->
        if (!hasCameraPermission) {
            CameraPermissionPrompt(
                hasRequestedPermission = hasRequestedPermission,
                onRequestPermission = {
                    permissionLauncher.launch(Manifest.permission.CAMERA)
                },
                onOpenAppSettings = {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    )
                    context.startActivity(intent)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(Color.Black),
            ) {
                CameraScannerViewfinder(
                    lensFacing = lensFacing,
                    imageCapture = imageCapture,
                    onHardwareStateChanged = { hardwareState = it },
                    modifier = Modifier.fillMaxSize(),
                )

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 16.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = Color.Black.copy(alpha = 0.55f),
                ) {
                    Text(
                        text = "Align Pokémon card inside the frame • Tap to focus",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                CameraControlsBar(
                    isTorchOn = hardwareState.isTorchOn,
                    hasFlashUnit = hardwareState.hasFlashUnit,
                    canSwitchCamera = hardwareState.hasBackCamera && hardwareState.hasFrontCamera,
                    isCapturing = isCapturing,
                    onToggleTorch = {
                        val camera = hardwareState.camera ?: return@CameraControlsBar
                        camera.cameraControl.enableTorch(!hardwareState.isTorchOn)
                    },
                    onCaptureClick = {
                        if (isCapturing || hardwareState.camera == null) return@CameraControlsBar
                        isCapturing = true
                        coroutineScope.launch {
                            runCatching {
                                captureCardPhotoToCache(
                                    context = context,
                                    imageCapture = imageCapture,
                                    mainExecutor = ContextCompat.getMainExecutor(context),
                                )
                            }.onSuccess { path ->
                                isCapturing = false
                                onPhotoCaptured(path)
                            }.onFailure { error ->
                                isCapturing = false
                                snackbarHostState.showSnackbar(
                                    error.localizedMessage ?: "Failed to capture card photo",
                                )
                            }
                        }
                    },
                    onSwitchCamera = {
                        hardwareState.camera?.cameraControl?.enableTorch(false)
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                            CameraSelector.LENS_FACING_FRONT
                        } else {
                            CameraSelector.LENS_FACING_BACK
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                )
            }
        }
    }
}

@Composable
private fun CameraControlsBar(
    isTorchOn: Boolean,
    hasFlashUnit: Boolean,
    canSwitchCamera: Boolean,
    isCapturing: Boolean,
    onToggleTorch: () -> Unit,
    onCaptureClick: () -> Unit,
    onSwitchCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = Color.Black.copy(alpha = 0.62f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalIconButton(
                onClick = onToggleTorch,
                enabled = hasFlashUnit && !isCapturing,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (isTorchOn) {
                        TcgTheme.colors.tcgGold
                    } else {
                        Color.White.copy(alpha = 0.16f)
                    },
                    contentColor = if (isTorchOn) {
                        TcgTheme.colors.onTcgGold
                    } else {
                        Color.White
                    },
                    disabledContainerColor = Color.White.copy(alpha = 0.08f),
                    disabledContentColor = Color.White.copy(alpha = 0.35f),
                ),
            ) {
                Icon(
                    imageVector = if (isTorchOn) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                    contentDescription = if (isTorchOn) "Disable flashlight" else "Enable flashlight",
                )
            }

            ShutterButton(
                isCapturing = isCapturing,
                onClick = onCaptureClick,
            )

            FilledTonalIconButton(
                onClick = onSwitchCamera,
                enabled = canSwitchCamera && !isCapturing,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Color.White.copy(alpha = 0.16f),
                    contentColor = Color.White,
                    disabledContainerColor = Color.White.copy(alpha = 0.08f),
                    disabledContentColor = Color.White.copy(alpha = 0.35f),
                ),
            ) {
                Icon(
                    imageVector = Icons.Filled.Cameraswitch,
                    contentDescription = "Switch front or back camera",
                )
            }
        }
    }
}

@Composable
private fun ShutterButton(
    isCapturing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        enabled = !isCapturing,
        modifier = modifier
            .size(72.dp)
            .clip(CircleShape)
            .border(width = 3.dp, color = Color.White, shape = CircleShape)
            .padding(6.dp)
            .clip(CircleShape)
            .background(TcgTheme.colors.pokeballRed),
    ) {
        if (isCapturing) {
            CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                color = Color.White,
                strokeWidth = 2.5.dp,
            )
        } else {
            Icon(
                imageVector = Icons.Filled.CameraAlt,
                contentDescription = "Take picture",
                tint = Color.White,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
private fun CameraPermissionPrompt(
    hasRequestedPermission: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.QrCodeScanner,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Camera access needed",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Allow camera permission to scan Pokémon TCG cards directly from the scanner tab.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onRequestPermission,
            modifier = Modifier.semantics(mergeDescendants = true) {},
        ) {
            Text("Grant Camera Permission")
        }
        if (hasRequestedPermission) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(onClick = onOpenAppSettings) {
                Text("Open App Settings")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanResultScreen(
    cardId: String,
    confidence: Float,
    onViewCardDetail: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Scan Result") },
                navigationIcon = {
                    IconButton(onClick = dropUnlessResumed(block = onBack)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Matched Card ID: $cardId",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Confidence: ${(confidence * 100).toInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Button(
                onClick = dropUnlessResumed(block = onViewCardDetail),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Open Card Details")
            }

            OutlinedButton(
                onClick = dropUnlessResumed(block = onBack),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Scan Another Card")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CameraPermissionPromptPreview() {
    TcgScannerTheme {
        CameraPermissionPrompt(
            hasRequestedPermission = true,
            onRequestPermission = {},
            onOpenAppSettings = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}
