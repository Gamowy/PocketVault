package com.app.tcgscanner.ui.components

import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.TorchState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.viewfinder.compose.MutableCoordinateTransformer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.app.tcgscanner.R
import com.app.tcgscanner.ui.theme.TcgTheme
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

data class CameraHardwareState(
    val camera: Camera? = null,
    val hasBackCamera: Boolean = false,
    val hasFrontCamera: Boolean = false,
    val hasFlashUnit: Boolean = false,
    val isTorchOn: Boolean = false,
    val errorMessage: String? = null,
)

@Composable
fun CameraScannerViewfinder(
    lensFacing: Int,
    imageCapture: ImageCapture,
    onHardwareStateChanged: (CameraHardwareState) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val lensUnavailableMessage = stringResource(R.string.camera_lens_unavailable)
    val cameraStartErrorMessage = stringResource(R.string.camera_start_error)

    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var hasBackCamera by remember { mutableStateOf(false) }
    var hasFrontCamera by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    val coordinateTransformer = remember { MutableCoordinateTransformer() }

    val preview = remember {
        Preview.Builder().build().apply {
            setSurfaceProvider { request ->
                surfaceRequest = request
            }
        }
    }

    LaunchedEffect(lifecycleOwner, lensFacing, imageCapture) {
        errorMessage = null
        try {
            val cameraProvider = ProcessCameraProvider.awaitInstance(context)
            hasBackCamera = cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
            hasFrontCamera = cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)

            val selector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()

            if (!cameraProvider.hasCamera(selector)) {
                boundCamera = null
                errorMessage = lensUnavailableMessage
                onHardwareStateChanged(
                    CameraHardwareState(
                        camera = null,
                        hasBackCamera = hasBackCamera,
                        hasFrontCamera = hasFrontCamera,
                        hasFlashUnit = false,
                        isTorchOn = false,
                        errorMessage = errorMessage,
                    ),
                )
                return@LaunchedEffect
            }

            cameraProvider.unbindAll()
            val camera = cameraProvider.bindToLifecycle(
                lifecycleOwner,
                selector,
                preview,
                imageCapture,
            )
            boundCamera = camera
            onHardwareStateChanged(
                CameraHardwareState(
                    camera = camera,
                    hasBackCamera = hasBackCamera,
                    hasFrontCamera = hasFrontCamera,
                    hasFlashUnit = camera.cameraInfo.hasFlashUnit(),
                    isTorchOn = camera.cameraInfo.torchState.value == TorchState.ON,
                    errorMessage = null,
                ),
            )
        } catch (t: Throwable) {
            boundCamera = null
            errorMessage = t.localizedMessage ?: cameraStartErrorMessage
            onHardwareStateChanged(
                CameraHardwareState(
                    camera = null,
                    hasBackCamera = hasBackCamera,
                    hasFrontCamera = hasFrontCamera,
                    hasFlashUnit = false,
                    isTorchOn = false,
                    errorMessage = errorMessage,
                ),
            )
        }
    }

    DisposableEffect(boundCamera, lifecycleOwner) {
        val camera = boundCamera
        if (camera == null) {
            onDispose { }
        } else {
            val torchObserver = Observer<Int> { state ->
                onHardwareStateChanged(
                    CameraHardwareState(
                        camera = camera,
                        hasBackCamera = hasBackCamera,
                        hasFrontCamera = hasFrontCamera,
                        hasFlashUnit = camera.cameraInfo.hasFlashUnit(),
                        isTorchOn = state == TorchState.ON,
                        errorMessage = errorMessage,
                    ),
                )
            }
            camera.cameraInfo.torchState.observe(lifecycleOwner, torchObserver)
            onDispose {
                camera.cameraInfo.torchState.removeObserver(torchObserver)
            }
        }
    }

    Box(modifier = modifier) {
        surfaceRequest?.let { request ->
            CameraXViewfinder(
                surfaceRequest = request,
                coordinateTransformer = coordinateTransformer,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(request, boundCamera) {
                        detectTapGestures { offset ->
                            focusTapOffset = offset
                            val surfaceCoords = with(coordinateTransformer) {
                                offset.transform()
                            }
                            val point = SurfaceOrientedMeteringPointFactory(
                                request.resolution.width.toFloat(),
                                request.resolution.height.toFloat(),
                            ).createPoint(surfaceCoords.x, surfaceCoords.y)
                            boundCamera?.cameraControl?.startFocusAndMetering(
                                FocusMeteringAction.Builder(
                                    point,
                                    FocusMeteringAction.FLAG_AF,
                                ).build(),
                            )
                        }
                    },
            )
        }

        ScannerHudOverlay(
            accentColor = TcgTheme.colors.tcgGold,
            modifier = Modifier.fillMaxSize(),
        )

        focusTapOffset?.let { tapOffset ->
            FocusReticleOverlay(
                center = tapOffset,
                accentColor = TcgTheme.colors.tcgGold,
                onFinished = { focusTapOffset = null },
                modifier = Modifier.fillMaxSize(),
            )
        }

        errorMessage?.let { message ->
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Text(
                    text = message,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun ScannerHudOverlay(
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "scannerBeam")
    val scanProgress by infiniteTransition.animateFloat(
        initialValue = 0.06f,
        targetValue = 0.94f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scanBeamProgress",
    )

    Canvas(
        modifier = modifier.graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
        },
    ) {
        val frameWidth = size.width * 0.76f
        val frameHeight = (frameWidth / POKEMON_CARD_ASPECT_RATIO).coerceAtMost(size.height * 0.68f)
        val clampedWidth = frameHeight * POKEMON_CARD_ASPECT_RATIO
        val left = (size.width - clampedWidth) / 2f
        val top = ((size.height - frameHeight) / 2f) - 12.dp.toPx()
        val cornerRadiusPx = 18.dp.toPx()
        val frameSize = Size(clampedWidth, frameHeight)
        val topLeft = Offset(left, top)

        // Dimmed outside scrim with clear card cutout
        drawRect(color = Color.Black.copy(alpha = 0.46f))
        drawRoundRect(
            color = Color.Transparent,
            topLeft = topLeft,
            size = frameSize,
            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
            blendMode = BlendMode.Clear,
        )

        // Subtle inner card outline
        drawRoundRect(
            color = Color.White.copy(alpha = 0.24f),
            topLeft = topLeft,
            size = frameSize,
            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
            style = Stroke(width = 1.25.dp.toPx()),
        )

        // Animated yellow scanning line inside the card frame
        val beamY = top + (frameHeight * scanProgress)
        drawLine(
            color = accentColor,
            start = Offset(left + 10.dp.toPx(), beamY),
            end = Offset(left + clampedWidth - 10.dp.toPx(), beamY),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Precision rounded gold corner brackets with subtle glow
        val bracketLen = clampedWidth * 0.14f
        val r = cornerRadiusPx
        val glowStroke = Stroke(
            width = 7.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        val mainStroke = Stroke(
            width = 3.2.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        val right = left + clampedWidth
        val bottom = top + frameHeight

        val corners = listOf(
            // Top-left
            Path().apply {
                moveTo(left, top + bracketLen)
                lineTo(left, top + r)
                quadraticTo(left, top, left + r, top)
                lineTo(left + bracketLen, top)
            },
            // Top-right
            Path().apply {
                moveTo(right - bracketLen, top)
                lineTo(right - r, top)
                quadraticTo(right, top, right, top + r)
                lineTo(right, top + bracketLen)
            },
            // Bottom-left
            Path().apply {
                moveTo(left, bottom - bracketLen)
                lineTo(left, bottom - r)
                quadraticTo(left, bottom, left + r, bottom)
                lineTo(left + bracketLen, bottom)
            },
            // Bottom-right
            Path().apply {
                moveTo(right - bracketLen, bottom)
                lineTo(right - r, bottom)
                quadraticTo(right, bottom, right, bottom - r)
                lineTo(right, bottom - bracketLen)
            },
        )

        corners.forEach { cornerPath ->
            drawPath(path = cornerPath, color = accentColor.copy(alpha = 0.24f), style = glowStroke)
            drawPath(path = cornerPath, color = accentColor, style = mainStroke)
        }

        // Tiny side alignment ticks at horizontal midpoint
        val midY = top + frameHeight / 2f
        val tickLen = 7.dp.toPx()
        drawLine(
            color = Color.White.copy(alpha = 0.5f),
            start = Offset(left - tickLen - 4.dp.toPx(), midY),
            end = Offset(left - 4.dp.toPx(), midY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color.White.copy(alpha = 0.5f),
            start = Offset(right + 4.dp.toPx(), midY),
            end = Offset(right + tickLen + 4.dp.toPx(), midY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun FocusReticleOverlay(
    center: Offset,
    accentColor: Color,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = remember(center) { Animatable(1.35f) }
    val alpha = remember(center) { Animatable(1f) }

    LaunchedEffect(center) {
        scale.animateTo(1f, animationSpec = tween(durationMillis = 220))
        delay(550.milliseconds)
        alpha.animateTo(0f, animationSpec = tween(durationMillis = 260))
        onFinished()
    }

    Canvas(modifier = modifier) {
        val radius = 26.dp.toPx() * scale.value
        val reticleColor = accentColor.copy(alpha = alpha.value)
        drawCircle(
            color = reticleColor,
            radius = radius,
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )
        drawCircle(
            color = reticleColor.copy(alpha = alpha.value * 0.6f),
            radius = 3.dp.toPx(),
            center = center,
        )
    }
}
