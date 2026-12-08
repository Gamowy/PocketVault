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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.app.tcgscanner.R
import com.app.tcgscanner.ui.theme.TcgTheme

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

        CardFrameGuide(
            accentColor = TcgTheme.colors.tcgGold,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.76f)
                .aspectRatio(2.5f / 3.5f),
        )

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
private fun CardFrameGuide(
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cornerRadiusPx = 18.dp.toPx()
        val strokeWidthPx = 3.dp.toPx()
        val bracketLength = size.minDimension * 0.14f

        drawRoundRect(
            color = Color.White.copy(alpha = 0.28f),
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
            style = Stroke(width = 1.5.dp.toPx()),
        )

        val w = size.width
        val h = size.height

        // Top-left bracket
        drawLine(accentColor, Offset(0f, bracketLength), Offset(0f, 0f), strokeWidthPx, StrokeCap.Round)
        drawLine(accentColor, Offset(0f, 0f), Offset(bracketLength, 0f), strokeWidthPx, StrokeCap.Round)

        // Top-right bracket
        drawLine(accentColor, Offset(w - bracketLength, 0f), Offset(w, 0f), strokeWidthPx, StrokeCap.Round)
        drawLine(accentColor, Offset(w, 0f), Offset(w, bracketLength), strokeWidthPx, StrokeCap.Round)

        // Bottom-left bracket
        drawLine(accentColor, Offset(0f, h - bracketLength), Offset(0f, h), strokeWidthPx, StrokeCap.Round)
        drawLine(accentColor, Offset(0f, h), Offset(bracketLength, h), strokeWidthPx, StrokeCap.Round)

        // Bottom-right bracket
        drawLine(accentColor, Offset(w - bracketLength, h), Offset(w, h), strokeWidthPx, StrokeCap.Round)
        drawLine(accentColor, Offset(w, h - bracketLength), Offset(w, h), strokeWidthPx, StrokeCap.Round)
    }
}
