package com.example.campusfaceattendance.ui.student

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Base64
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.io.ByteArrayOutputStream

private const val TAG = "FACE_CAMERA"
private const val MAX_SIDE = 800

@Composable
fun FaceCameraPreview(
    imageCapture: ImageCapture,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = context as LifecycleOwner

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null

        future.addListener({
            try {
                val cameraProvider = future.get()
                provider = cameraProvider

                val selector = try {
                    if (cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                } catch (e: Exception) {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    imageCapture
                )
            } catch (e: Exception) {
                Log.e(TAG, "BIND CAMERA FAILED", e)
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            provider?.unbindAll()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

fun captureFaceImage(
    context: Context,
    imageCapture: ImageCapture,
    onResult: (String?) -> Unit
) {
    imageCapture.takePicture(
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val encoded = try {
                    encodeFrame(image)
                } catch (e: Exception) {
                    Log.e(TAG, "ENCODE FRAME FAILED", e)
                    null
                } finally {
                    image.close()
                }

                onResult(encoded)
            }

            override fun onError(exception: ImageCaptureException) {
                Log.e(TAG, "CAPTURE FAILED", exception)
                onResult(null)
            }
        }
    )
}

private fun encodeFrame(image: ImageProxy): String {
    val source = image.toBitmap()
    val matrix = Matrix().apply {
        postRotate(image.imageInfo.rotationDegrees.toFloat())
    }

    val rotated = Bitmap.createBitmap(
        source,
        0,
        0,
        source.width,
        source.height,
        matrix,
        true
    )

    val longest = maxOf(rotated.width, rotated.height)

    val finalBitmap = if (longest > MAX_SIDE) {
        val ratio = MAX_SIDE.toFloat() / longest

        Bitmap.createScaledBitmap(
            rotated,
            (rotated.width * ratio).toInt(),
            (rotated.height * ratio).toInt(),
            true
        )
    } else {
        rotated
    }

    val output = ByteArrayOutputStream()
    finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)

    return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
}