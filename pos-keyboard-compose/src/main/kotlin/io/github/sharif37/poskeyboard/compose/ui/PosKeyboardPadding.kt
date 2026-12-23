// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import io.github.sharif37.poskeyboard.compose.controller.LocalPosKeyboardController

/**
 * Pads the bottom of this element by the part of it the keyboard covers, like `imePadding()` for the
 * Android keyboard. Use it with `KeyboardPresentationMode.BottomAnchored(overlayContent = true)`,
 * where the keyboard is drawn over the content instead of pushing it up.
 *
 * Only an element the keyboard overlaps horizontally is padded, so content beside a compact keypad
 * stays where it is.
 *
 * Put it on an element whose own size and position do not depend on this padding: a full-screen
 * scrim, a `fillMaxSize` / `weight(1f)` area, or the outside of a scroll container. Inside a scroll
 * container that shrinks this way, Compose keeps the focused field in view. Without a keyboard host
 * above it the modifier does nothing.
 */
public fun Modifier.posKeyboardPadding(): Modifier = composed {
    val controller = LocalPosKeyboardController.current
    if (controller == null) {
        Modifier
    } else {
        var bounds by remember { mutableStateOf<Rect?>(null) }
        val overlap = keyboardOverlap(bounds, controller.keyboardBounds)
        val bottom = with(LocalDensity.current) { overlap.toDp() }
        Modifier
            .onGloballyPositioned { bounds = it.boundsInWindow() }
            .padding(bottom = bottom)
    }
}

/** Height of [element] that [keyboard] covers from below, or 0 when they do not overlap horizontally. */
internal fun keyboardOverlap(element: Rect?, keyboard: Rect?): Float {
    if (element == null || keyboard == null || keyboard.height <= 0f) return 0f
    if (keyboard.left >= element.right || keyboard.right <= element.left) return 0f
    return (element.bottom - keyboard.top).coerceIn(0f, element.height)
}
