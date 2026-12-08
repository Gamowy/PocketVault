package com.app.tcgscanner.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import com.app.tcgscanner.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Captures a still image using [ImageCapture], applies rotation from [ImageProxy.imageInfo],
 * saves the upright JPEG into app cache, and returns the resulting [File.getAbsolutePath].
 */
suspend fun captureCardPhotoToCache(
    context: Context,
    imageCapture: ImageCapture,
    mainExecutor: Executor,
): String {
    val encodedBytesWithRotation = suspendCancellableCoroutine { continuation ->
        imageCapture.takePicture(
            mainExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    image.use { proxy ->
                        val buffer: ByteBuffer = proxy.planes[0].buffer
                        val bytes = ByteArray(buffer.remaining())
                        buffer.get(bytes)
                        val rotation = proxy.imageInfo.rotationDegrees
                        if (continuation.isActive) {
                            continuation.resume(bytes to rotation)
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    if (continuation.isActive) {
                        continuation.resumeWithException(exception)
                    }
                }
            },
        )
    }

    return withContext(Dispatchers.IO) {
        val (bytes, rotationDegrees) = encodedBytesWithRotation
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: error(context.getString(R.string.error_decode_captured_image))

        val uprightBitmap = if (rotationDegrees != 0) {
            val matrix = Matrix().apply {
                postRotate(rotationDegrees.toFloat())
            }
            Bitmap.createBitmap(
                decoded,
                0,
                0,
                decoded.width,
                decoded.height,
                matrix,
                true,
            ).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val scansDir = File(context.cacheDir, "scans").apply { mkdirs() }
        val outputFile = File(scansDir, "card_scan_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outputFile).use { out ->
            uprightBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        uprightBitmap.recycle()

        outputFile.absolutePath
    }
}

suspend fun loadBitmapFromPath(
    imagePath: String,
    maxDimension: Int = 2048,
): Bitmap? = withContext(Dispatchers.IO) {
    val file = File(imagePath)
    if (!file.exists()) return@withContext null

    val boundsOptions = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
    }
    BitmapFactory.decodeFile(imagePath, boundsOptions)

    var sampleSize = 1
    val maxSide = maxOf(boundsOptions.outWidth, boundsOptions.outHeight)
    while (maxSide / sampleSize > maxDimension) {
        sampleSize *= 2
    }

    val decodeOptions = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
    }
    BitmapFactory.decodeFile(imagePath, decodeOptions)
}
