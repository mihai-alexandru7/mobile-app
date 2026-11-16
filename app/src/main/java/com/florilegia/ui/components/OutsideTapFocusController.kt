package com.florilegia.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager

@Stable
class OutsideTapFocusController(
    val focusManager: FocusManager,
) {
    internal var containerCoords: LayoutCoordinates? by mutableStateOf(null)
    internal var targetCoords: LayoutCoordinates? by mutableStateOf(null)
    var isTargetFocused: Boolean by mutableStateOf(false)
        internal set

    fun clearIfOutside(localDownOffset: Offset) {
        if (!isTargetFocused) return
        val parent = containerCoords
        val target = targetCoords
        if (parent != null && parent.isAttached && target != null && target.isAttached) {
            val bounds = parent.localBoundingBoxOf(target, clipBounds = false)
            if (!bounds.contains(localDownOffset)) {
                focusManager.clearFocus()
            }
        } else {
            focusManager.clearFocus()
        }
    }
}

@Composable
fun rememberOutsideTapFocusController(): OutsideTapFocusController {
    val focusManager = LocalFocusManager.current
    return remember(focusManager) { OutsideTapFocusController(focusManager) }
}

fun Modifier.dismissFocusContainer(controller: OutsideTapFocusController): Modifier =
    this
        .onGloballyPositioned { controller.containerCoords = it }
        .pointerInput(controller) {
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial,
                )
                controller.clearIfOutside(down.position)
            }
        }

fun Modifier.dismissFocusOnTapOutsideTarget(controller: OutsideTapFocusController): Modifier =
    this
        .onGloballyPositioned { controller.targetCoords = it }
        .onFocusChanged { controller.isTargetFocused = it.hasFocus }