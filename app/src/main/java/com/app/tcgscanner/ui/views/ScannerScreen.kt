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
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.app.tcgscanner.R
import com.app.tcgscanner.ui.components.CameraHardwareState
import com.app.tcgscanner.ui.components.CameraScannerViewfinder
import com.app.tcgscanner.ui.navigation.CapturedCardPreviewRoute
import com.app.tcgscanner.ui.navigation.ScanResultRoute
import com.app.tcgscanner.ui.navigation.ScannerRoute
import com.app.tcgscanner.ui.theme.TcgScannerTheme
import com.app.tcgscanner.ui.theme.TcgTheme
import com.app.tcgscanner.utils.captureCardPhotoToCache
import com.app.tcgscanner.viewmodels.CardScannerUiState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

fun EntryProviderScope<NavKey>.scannerSection(
    scannerState: StateFlow<CardScannerUiState>,
    onPhotoCaptured: (imagePath: String) -> Unit,
    onOpenScanResult: (imagePath: String) -> Unit,
    onIdentifyRequested: (imagePath: String) -> Unit,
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
            scannerState = scannerState,
            onRetake = onBack,
            onIdentifyCard = {
                onIdentifyRequested(key.imagePath)
                onOpenScanResult(key.imagePath)
            },
        )
    }

    entry<ScanResultRoute> { key ->
        ScanResultScreen(
            imagePath = key.imagePath,
            scannerState = scannerState,
            onIdentifyRequested = onIdentifyRequested,
            onViewCardDetail = onOpenCardDetail,
            onBack = onBack,
        )
    }
}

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
                        text = stringResource(R.string.scanner_align_hint),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                val captureFailedMessage = stringResource(R.string.scanner_capture_failed)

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
                                    error.localizedMessage ?: captureFailedMessage,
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
                    contentDescription = stringResource(
                        if (isTorchOn) {
                            R.string.scanner_disable_flashlight
                        } else {
                            R.string.scanner_enable_flashlight
                        },
                    ),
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
                    contentDescription = stringResource(R.string.scanner_switch_camera),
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
    val pokeballRed = TcgTheme.colors.pokeballRed
    val bandColor = Color(0xFF1C1B1C)
    val takePictureDescription = stringResource(R.string.scanner_take_picture)

    IconButton(
        onClick = onClick,
        enabled = !isCapturing,
        modifier = modifier
            .size(72.dp)
            .clip(CircleShape)
            .border(width = 3.dp, color = Color.White, shape = CircleShape)
            .padding(4.dp)
            .clip(CircleShape)
            .semantics { contentDescription = takePictureDescription },
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                val bandStroke = size.minDimension * 0.11f

                // Top red half
                drawArc(
                    color = pokeballRed,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                )

                // Bottom white half
                drawArc(
                    color = Color.White,
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = true,
                )

                // Horizontal center band
                drawLine(
                    color = bandColor,
                    start = Offset(0f, center.y),
                    end = Offset(size.width, center.y),
                    strokeWidth = bandStroke,
                )

                // Outer border
                drawCircle(
                    color = bandColor,
                    radius = radius - (bandStroke / 4f),
                    center = center,
                    style = Stroke(width = bandStroke * 0.55f),
                )

                // Center Poké Ball button
                drawCircle(
                    color = bandColor,
                    radius = radius * 0.34f,
                    center = center,
                )
                drawCircle(
                    color = Color.White,
                    radius = radius * 0.21f,
                    center = center,
                )
                drawCircle(
                    color = Color(0xFFD5D2D4),
                    radius = radius * 0.12f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }

            if (isCapturing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                    )
                }
            }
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
            text = stringResource(R.string.camera_permission_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.camera_permission_rationale),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onRequestPermission,
            modifier = Modifier.semantics(mergeDescendants = true) {},
        ) {
            Text(stringResource(R.string.camera_permission_grant))
        }
        if (hasRequestedPermission) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(onClick = onOpenAppSettings) {
                Text(stringResource(R.string.camera_permission_open_settings))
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
