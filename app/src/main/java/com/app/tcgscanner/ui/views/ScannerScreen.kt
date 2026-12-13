package com.app.tcgscanner.ui.views

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.app.tcgscanner.R
import com.app.tcgscanner.models.UserPreferences
import com.app.tcgscanner.ui.components.CameraHardwareState
import com.app.tcgscanner.ui.components.CameraScannerViewfinder
import com.app.tcgscanner.ui.components.POKEMON_CARD_ASPECT_RATIO
import com.app.tcgscanner.ui.components.PokeballEmblem
import com.app.tcgscanner.ui.components.PokedexScreenHeader
import com.app.tcgscanner.ui.components.TCG_FLOATING_NAV_BAR_CLEARANCE
import com.app.tcgscanner.ui.components.TcgBackdrop
import com.app.tcgscanner.ui.components.rememberHoloBorderBrush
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
    userPreferences: State<UserPreferences>,
    onPhotoCaptured: (imagePath: String) -> Unit,
    onIdentifyRequested: (imagePath: String) -> Unit,
    onLoadCardsDetails: (cardIds: List<String>) -> Unit,
    onAddToCollection: (cardId: String) -> Unit,
    onOpenCardDetail: (cardId: String) -> Unit,
    onManualAddClick: () -> Unit,
    onBack: () -> Unit,
) {
    entry<ScannerRoute> {
        ScannerScreen(
            onPhotoCaptured = onPhotoCaptured,
        )
    }

    entry<ScanResultRoute> { key ->
        ScanResultScreen(
            imagePath = key.imagePath,
            scannerState = scannerState,
            pricingProvider = userPreferences.value.pricingProvider,
            onIdentifyRequested = onIdentifyRequested,
            onLoadCardsDetails = onLoadCardsDetails,
            onAddToCollection = onAddToCollection,
            onViewCardDetail = onOpenCardDetail,
            onManualAddClick = onManualAddClick,
            onBack = onBack,
        )
    }
}

@Composable
fun ScannerScreen(
    onPhotoCaptured: (imagePath: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LockPortraitOrientation()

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
    var showInfoDialog by rememberSaveable { mutableStateOf(false) }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = TCG_FLOATING_NAV_BAR_CLEARANCE),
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
                    .background(Color.Black),
            ) {
                CameraScannerViewfinder(
                    lensFacing = lensFacing,
                    imageCapture = imageCapture,
                    onHardwareStateChanged = { hardwareState = it },
                    modifier = Modifier.fillMaxSize(),
                )

                // Top frosted Pokédex HUD bar
                ScannerTopHud(
                    onInfoClick = { showInfoDialog = true },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 14.dp, start = 20.dp, end = 20.dp),
                )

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
                        .navigationBarsPadding()
                        .padding(
                            start = 24.dp,
                            end = 24.dp,
                            top = 18.dp,
                            bottom = TCG_FLOATING_NAV_BAR_CLEARANCE + 8.dp,
                        ),
                )
            }
        }
    }

    if (showInfoDialog) {
        ScannerInfoDialog(
            onDismiss = { showInfoDialog = false },
        )
    }
}

@Composable
private fun ScannerTopHud(
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulseTransition = rememberInfiniteTransition(label = "sensorPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sensorPulseAlpha",
    )

    Box(
        modifier = modifier,
    ) {
        Surface(
            modifier = Modifier.align(Alignment.Center),
            shape = RoundedCornerShape(999.dp),
            color = Color(0xFF141318).copy(alpha = 0.72f),
            border = BorderStroke(1.dp, TcgTheme.colors.holoAccent.copy(alpha = 0.45f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(TcgTheme.colors.holoAccent.copy(alpha = pulseAlpha)),
                )
                Text(
                    text = stringResource(R.string.scanner_live_badge),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = TcgTheme.colors.holoAccent,
                )
            }
        }

        Surface(
            onClick = onInfoClick,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(40.dp),
            shape = CircleShape,
            color = Color(0xFF141318).copy(alpha = 0.72f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(R.string.scanner_info_cd),
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ScannerInfoDialog(
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(TcgTheme.colors.holoAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = TcgTheme.colors.holoAccent,
                    modifier = Modifier.size(24.dp),
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.scanner_info_title),
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CropFree,
                        contentDescription = null,
                        tint = TcgTheme.colors.tcgGold,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.scanner_info_usage_heading),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoBullet(text = stringResource(R.string.scanner_info_usage_tip_frame))
                    InfoBullet(text = stringResource(R.string.scanner_info_usage_tip_focus))
                    InfoBullet(text = stringResource(R.string.scanner_info_usage_tip_glare))
                    InfoBullet(text = stringResource(R.string.scanner_info_usage_tip_manual))
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = TcgTheme.colors.holoAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.scanner_info_model_heading),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoBullet(text = stringResource(R.string.scanner_info_model_litert))
                    InfoBullet(text = stringResource(R.string.scanner_info_model_hybrid))
                    InfoBullet(text = stringResource(R.string.scanner_info_model_index))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_got_it),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
    )
}

@Composable
private fun InfoBullet(text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = TcgTheme.colors.holoAccent,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
        shape = RoundedCornerShape(32.dp),
        color = Color(0xFF141318).copy(alpha = 0.78f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalIconButton(
                onClick = onToggleTorch,
                enabled = hasFlashUnit && !isCapturing,
                modifier = Modifier
                    .size(48.dp)
                    .then(
                        if (isTorchOn) {
                            Modifier.border(
                                width = 1.5.dp,
                                color = TcgTheme.colors.tcgGold,
                                shape = CircleShape,
                            )
                        } else {
                            Modifier
                        },
                    ),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (isTorchOn) {
                        TcgTheme.colors.tcgGold
                    } else {
                        Color.White.copy(alpha = 0.14f)
                    },
                    contentColor = if (isTorchOn) {
                        TcgTheme.colors.onTcgGold
                    } else {
                        Color.White
                    },
                    disabledContainerColor = Color.White.copy(alpha = 0.06f),
                    disabledContentColor = Color.White.copy(alpha = 0.30f),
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
                modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Color.White.copy(alpha = 0.14f),
                    contentColor = Color.White,
                    disabledContainerColor = Color.White.copy(alpha = 0.06f),
                    disabledContentColor = Color.White.copy(alpha = 0.30f),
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
    val takePictureDescription = stringResource(R.string.scanner_take_picture)
    val ringBrush = rememberHoloBorderBrush(alpha = 0.9f)

    IconButton(
        onClick = onClick,
        enabled = !isCapturing,
        modifier = modifier
            .size(76.dp)
            .clip(CircleShape)
            .border(width = 3.dp, brush = ringBrush, shape = CircleShape)
            .padding(5.dp)
            .clip(CircleShape)
            .semantics { contentDescription = takePictureDescription },
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            PokeballEmblem(modifier = Modifier.fillMaxSize())

            if (isCapturing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        color = TcgTheme.colors.tcgGold,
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
    TcgBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            PokedexScreenHeader(title = stringResource(R.string.nav_scanner))

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = TCG_FLOATING_NAV_BAR_CLEARANCE),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.5.dp, rememberHoloBorderBrush(alpha = 0.5f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ScannerHeroIllustration(
                            modifier = Modifier.size(136.dp),
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = stringResource(R.string.camera_permission_title),
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.camera_permission_rationale),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = onRequestPermission,
                            shape = MaterialTheme.shapes.large,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TcgTheme.colors.pokeballRed,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .semantics(mergeDescendants = true) {},
                        ) {
                            Text(
                                text = stringResource(R.string.camera_permission_grant),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        if (hasRequestedPermission) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onOpenAppSettings,
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                            ) {
                                Text(stringResource(R.string.camera_permission_open_settings))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannerHeroIllustration(modifier: Modifier = Modifier) {
    val gold = TcgTheme.colors.tcgGold
    val holo = TcgTheme.colors.holoAccent
    val cardBlue = TcgTheme.colors.cardBackBlue

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(holo.copy(alpha = 0.22f), Color.Transparent),
                ),
                radius = size.minDimension * 0.52f,
            )

            // Stylized corner brackets around card silhouette
            val pad = 12.dp.toPx()
            val len = 20.dp.toPx()
            val stroke = 3.dp.toPx()
            val w = size.width
            val h = size.height

            drawLine(gold, Offset(pad, pad + len), Offset(pad, pad), stroke, StrokeCap.Round)
            drawLine(gold, Offset(pad, pad), Offset(pad + len, pad), stroke, StrokeCap.Round)

            drawLine(gold, Offset(w - pad - len, pad), Offset(w - pad, pad), stroke, StrokeCap.Round)
            drawLine(gold, Offset(w - pad, pad), Offset(w - pad, pad + len), stroke, StrokeCap.Round)

            drawLine(gold, Offset(pad, h - pad - len), Offset(pad, h - pad), stroke, StrokeCap.Round)
            drawLine(gold, Offset(pad, h - pad), Offset(pad + len, h - pad), stroke, StrokeCap.Round)

            drawLine(gold, Offset(w - pad - len, h - pad), Offset(w - pad, h - pad), stroke, StrokeCap.Round)
            drawLine(gold, Offset(w - pad, h - pad - len), Offset(w - pad, h - pad), stroke, StrokeCap.Round)
        }

        // Mini stylized Pokémon card silhouette
        Box(
            modifier = Modifier
                .width(64.dp)
                .aspectRatio(POKEMON_CARD_ASPECT_RATIO)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(cardBlue, cardBlue.copy(alpha = 0.78f)),
                    ),
                )
                .border(2.dp, gold, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            PokeballEmblem(modifier = Modifier.size(30.dp))
        }
    }
}

@SuppressLint("SourceLockedOrientationActivity")
@Composable
private fun LockPortraitOrientation() {
    val context = LocalContext.current
    DisposableEffect(context) {
        val activity = context.findActivity()
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose {
            if (activity != null && !activity.isChangingConfigurations) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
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

@Preview(showBackground = true)
@Composable
private fun CameraPermissionPromptDarkPreview() {
    TcgScannerTheme(darkTheme = true) {
        CameraPermissionPrompt(
            hasRequestedPermission = true,
            onRequestPermission = {},
            onOpenAppSettings = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}
