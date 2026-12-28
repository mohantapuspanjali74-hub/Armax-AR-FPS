package com.promyth74.armax.core.camera

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Composable CameraX preview surface with tap-to-focus support.
 * Uses [PreviewView.ImplementationMode.COMPATIBLE] fallback gracefully on older GPUs.
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun CameraXPreviewSurface(
    modifier: Modifier = Modifier,
    onBindError: ((Throwable) -> Unit)? = null,
    onFocusTap: ((x: Float, y: Float) -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val controller = remember(context) { CameraXController(context) }
    val previewView = remember(context) {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    LaunchedEffect(lifecycleOwner, previewView) {
        val rotation = DisplayRotationHelper.currentSurfaceRotation(context)
        controller.bindPreview(
            lifecycleOwner = lifecycleOwner,
            previewView = previewView,
            targetRotation = rotation,
        ).onFailure { error ->
            onBindError?.invoke(error)
        }
    }

    DisposableEffect(controller) {
        onDispose { controller.release() }
    }

    AndroidView(
        factory = {
            previewView.apply {
                setOnTouchListener { view, event ->
                    if (event.action == MotionEvent.ACTION_UP) {
                        controller.focusAt(this, event.x, event.y)
                        onFocusTap?.invoke(event.x, event.y)
                        view.performClick()
                    }
                    true
                }
            }
        },
        modifier = modifier.fillMaxSize(),
    )
}
