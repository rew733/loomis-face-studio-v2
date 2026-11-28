package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.Locale

@Stable
class ZoomableViewportState(
    val minScale: Float = 1f,
    val maxScale: Float = 5f,
    private val scope: CoroutineScope
) {
    var scale by mutableFloatStateOf(1f)
        private set

    var offset by mutableStateOf(Offset.Zero)
        private set

    var viewportSize by mutableStateOf(IntSize.Zero)
        internal set

    private val scaleAnim = Animatable(1f)
    private val offsetXAnim = Animatable(0f)
    private val offsetYAnim = Animatable(0f)

    val isZoomed: Boolean
        get() = scale > minScale + 0.02f || offset.getDistance() > 2f

    fun clampOffset(candidate: Offset, targetScale: Float): Offset {
        if (targetScale <= minScale + 0.01f || viewportSize == IntSize.Zero) {
            return Offset.Zero
        }
        val maxX = viewportSize.width * (targetScale - 1f) * 0.5f
        val maxY = viewportSize.height * (targetScale - 1f) * 0.5f
        return Offset(
            x = candidate.x.coerceIn(-maxX, maxX),
            y = candidate.y.coerceIn(-maxY, maxY)
        )
    }

    fun applyTransform(centroid: Offset, pan: Offset, zoomChange: Float) {
        val oldScale = scale
        val newScale = (oldScale * zoomChange).coerceIn(minScale, maxScale)
        if (viewportSize == IntSize.Zero) {
            scale = newScale
            return
        }
        val center = Offset(viewportSize.width * 0.5f, viewportSize.height * 0.5f)
        val scaleFactor = if (oldScale > 0f) newScale / oldScale else 1f
        // Keep the pinch centroid anchored under the user's fingers
        val focusedOffset = (offset + center - centroid) * scaleFactor - (center - centroid) + pan
        scale = newScale
        offset = clampOffset(focusedOffset, newScale)
    }

    fun screenToContent(screenPos: Offset): Offset {
        if (viewportSize == IntSize.Zero) return screenPos
        val center = Offset(viewportSize.width * 0.5f, viewportSize.height * 0.5f)
        return (screenPos - center - offset) / scale + center
    }

    fun animateTo(targetScale: Float, targetOffset: Offset = offset) {
        val clampedScale = targetScale.coerceIn(minScale, maxScale)
        val clampedOffset = clampOffset(targetOffset, clampedScale)
        val spec = spring<Float>(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f)

        scope.launch {
            scaleAnim.snapTo(scale)
            scaleAnim.animateTo(clampedScale, spec) {
                scale = value
            }
        }
        scope.launch {
            offsetXAnim.snapTo(offset.x)
            offsetXAnim.animateTo(clampedOffset.x, spec) {
                offset = Offset(value, offset.y)
            }
        }
        scope.launch {
            offsetYAnim.snapTo(offset.y)
            offsetYAnim.animateTo(clampedOffset.y, spec) {
                offset = Offset(offset.x, value)
            }
        }
    }

    fun toggleDoubleTapZoom(tapScreenPos: Offset, zoomInScale: Float = 2.6f) {
        if (scale > minScale + 0.25f) {
            reset()
        } else {
            val center = Offset(viewportSize.width * 0.5f, viewportSize.height * 0.5f)
            val targetOffset = (center - tapScreenPos) * (zoomInScale - 1f)
            animateTo(zoomInScale, targetOffset)
        }
    }

    fun zoomIn(step: Float = 0.75f) {
        val nextScale = (scale + step).coerceIn(minScale, maxScale)
        val ratio = if (scale > 0f) nextScale / scale else 1f
        animateTo(nextScale, offset * ratio)
    }

    fun zoomOut(step: Float = 0.75f) {
        val nextScale = (scale - step).coerceIn(minScale, maxScale)
        if (nextScale <= minScale + 0.05f) {
            reset()
        } else {
            val ratio = if (scale > 0f) nextScale / scale else 1f
            animateTo(nextScale, offset * ratio)
        }
    }

    fun reset() {
        animateTo(minScale, Offset.Zero)
    }
}

@Composable
fun rememberZoomableViewportState(
    key: Any? = Unit,
    minScale: Float = 1f,
    maxScale: Float = 5f
): ZoomableViewportState {
    val scope = rememberCoroutineScope()
    return remember(key, minScale, maxScale) {
        ZoomableViewportState(
            minScale = minScale,
            maxScale = maxScale,
            scope = scope
        )
    }
}

/**
 * Reusable zoomable and pannable viewport with centroid-anchored pinch zoom,
 * double-tap-to-zoom, pan bounds clamping, and floating accessible zoom controls.
 */
@Composable
fun ZoomableImageViewport(
    state: ZoomableViewportState,
    gesturesEnabled: Boolean = true,
    showZoomControls: Boolean = true,
    onSingleTapContent: ((contentOffset: Offset) -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(scale: Float, offset: Offset) -> Unit
) {
    val transformModifier = if (gesturesEnabled) {
        Modifier
            .pointerInput(state) {
                detectTransformGestures { centroid, pan, zoomChange, _ ->
                    state.applyTransform(centroid, pan, zoomChange)
                }
            }
            .pointerInput(state, onSingleTapContent) {
                detectTapGestures(
                    onDoubleTap = { tapPos ->
                        state.toggleDoubleTapZoom(tapPos)
                    },
                    onTap = { tapPos ->
                        onSingleTapContent?.invoke(state.screenToContent(tapPos))
                    }
                )
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { state.viewportSize = it }
            .then(transformModifier)
            .testTag("zoomable_image_viewport")
    ) {
        content(state.scale, state.offset)

        if (showZoomControls) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .testTag("zoom_controls_bar")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    IconButton(
                        onClick = { state.zoomIn() },
                        enabled = state.scale < state.maxScale - 0.05f,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("zoom_in_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "تكبير الصورة",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = String.format(Locale.US, "%.1f×", state.scale),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    IconButton(
                        onClick = { state.zoomOut() },
                        enabled = state.scale > state.minScale + 0.05f,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("zoom_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "تصغير الصورة",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    AnimatedVisibility(
                        visible = state.isZoomed,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        IconButton(
                            onClick = { state.reset() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reset_zoom_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CenterFocusStrong,
                                contentDescription = stringResource(R.string.cd_reset_view),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}
