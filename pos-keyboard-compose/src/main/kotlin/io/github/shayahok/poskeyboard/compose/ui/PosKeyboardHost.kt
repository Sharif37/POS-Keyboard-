// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.shayahok.poskeyboard.compose.controller.LocalPosKeyboardController
import io.github.shayahok.poskeyboard.compose.controller.PosKeyboardController
import io.github.shayahok.poskeyboard.compose.controller.rememberPosKeyboardController
import io.github.shayahok.poskeyboard.compose.ime.ControllerSoftKeyboardGuard
import io.github.shayahok.poskeyboard.compose.theme.LocalPosKeyboardTheme
import io.github.shayahok.poskeyboard.compose.theme.PosKeyboardDefaults
import io.github.shayahok.poskeyboard.compose.theme.PosKeyboardTheme
import io.github.shayahok.poskeyboard.core.event.PosKeyEvent
import kotlin.math.roundToInt

/** Where and how [PosKeyboardHost] presents the keyboard. */
public sealed interface KeyboardPresentationMode {
    /** Docked to the bottom edge; pushes content up unless [overlayContent] is `true`. */
    public data class BottomAnchored(
        /** When `true` the keyboard overlays content instead of pushing it up. */
        public val overlayContent: Boolean = false,
        /** Whether showing/hiding is animated. */
        public val animateVisibility: Boolean = true
    ) : KeyboardPresentationMode

    /** Draggable panel clamped inside the host bounds. */
    public data class Floating(
        /** Initial position of the panel inside the host. */
        public val initialOffset: IntOffset = IntOffset.Zero,
        /** Preferred panel width (clamped to the host width). */
        public val width: Dp = 420.dp,
        /** Whether the panel can be dragged by its handle. */
        public val draggable: Boolean = true,
        /** Whether the drag handle is shown. */
        public val showDragHandle: Boolean = true
    ) : KeyboardPresentationMode

    /** Placed directly below [PosKeyboardHost]'s content, in the normal layout flow. */
    public data object Inline : KeyboardPresentationMode

    /**
     * Covers the whole host while visible, optionally with an input preview header.
     *
     * @property showPreviewHeader Whether the active field text is previewed above the keys.
     */
    public data class FullScreen(public val showPreviewHeader: Boolean = true) : KeyboardPresentationMode
}

/**
 * Hosts [content] and presents the in-app keyboard driven by [controller] in the chosen
 * [presentationMode]. The Android system keyboard is suppressed for all text fields inside [content]
 * (except targets with `useSystemKeyboard = true`).
 */
@Composable
public fun PosKeyboardHost(
    modifier: Modifier = Modifier,
    controller: PosKeyboardController = rememberPosKeyboardController(),
    presentationMode: KeyboardPresentationMode = KeyboardPresentationMode.BottomAnchored(),
    theme: PosKeyboardTheme = PosKeyboardDefaults.theme(),
    keyboardHeight: Dp = Dp.Unspecified,
    maxKeyboardWidth: Dp = Dp.Unspecified,
    onKeyEvent: ((PosKeyEvent) -> Unit)? = null,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalPosKeyboardController provides controller,
        LocalPosKeyboardTheme provides theme
    ) {
        ControllerSoftKeyboardGuard(controller) {
            val keyboard: @Composable (Modifier) -> Unit = { m ->
                PosKeyboard(
                    type = controller.currentType,
                    modifier = m,
                    controller = controller,
                    theme = theme,
                    keyboardHeight = keyboardHeight,
                    maxKeyboardWidth = maxKeyboardWidth,
                    onKeyEvent = { onKeyEvent?.invoke(it) }
                )
            }
            when (presentationMode) {
                is KeyboardPresentationMode.BottomAnchored -> BottomHost(modifier, controller, presentationMode, content, keyboard)
                is KeyboardPresentationMode.Floating -> FloatingHost(modifier, controller, presentationMode, content, keyboard)
                KeyboardPresentationMode.Inline -> Column(modifier) {
                    Box(Modifier.fillMaxWidth()) { content() }
                    if (controller.isVisible) keyboard(Modifier.testTag(KEYBOARD_TAG))
                }
                is KeyboardPresentationMode.FullScreen ->
                    FullScreenHost(modifier, controller, presentationMode, theme, content, keyboard)
            }
        }
    }
}

/** Test tag of the keyboard container rendered by [PosKeyboardHost]. */
public const val KEYBOARD_TAG: String = "pos_keyboard"

@Composable
private fun BottomHost(
    modifier: Modifier,
    controller: PosKeyboardController,
    mode: KeyboardPresentationMode.BottomAnchored,
    content: @Composable () -> Unit,
    keyboard: @Composable (Modifier) -> Unit
) {
    val kb: @Composable () -> Unit = {
        if (mode.animateVisibility) {
            AnimatedVisibility(
                visible = controller.isVisible,
                enter = expandVertically(expandFrom = Alignment.Top),
                exit = shrinkVertically(shrinkTowards = Alignment.Top)
            ) { keyboard(Modifier.testTag(KEYBOARD_TAG)) }
        } else if (controller.isVisible) {
            keyboard(Modifier.testTag(KEYBOARD_TAG))
        }
    }
    if (mode.overlayContent) {
        Box(modifier) {
            content()
            Box(Modifier.align(Alignment.BottomCenter)) { kb() }
        }
    } else {
        Column(modifier) {
            Box(Modifier.weight(1f).fillMaxWidth()) { content() }
            kb()
        }
    }
}

@Composable
private fun FloatingHost(
    modifier: Modifier,
    controller: PosKeyboardController,
    mode: KeyboardPresentationMode.Floating,
    content: @Composable () -> Unit,
    keyboard: @Composable (Modifier) -> Unit
) {
    BoxWithConstraints(modifier) {
        content()
        if (controller.isVisible) {
            val density = LocalDensity.current
            val parentW = constraints.maxWidth
            val parentH = constraints.maxHeight
            var offset by rememberSaveable(
                stateSaver = listSaver<IntOffset, Int>(save = { listOf(it.x, it.y) }, restore = { IntOffset(it[0], it[1]) })
            ) { mutableStateOf(mode.initialOffset) }
            var size by remember { mutableStateOf(IntSize.Zero) }
            val widthDp = with(density) { minOf(mode.width.roundToPx(), parentW).toDp() }

            fun clamp(o: IntOffset) = IntOffset(
                o.x.coerceIn(0, (parentW - size.width).coerceAtLeast(0)),
                o.y.coerceIn(0, (parentH - size.height).coerceAtLeast(0))
            )
            LaunchedEffect(parentW, parentH, size) { offset = clamp(offset) }

            Column(
                Modifier
                    .offset { clamp(offset) }
                    .width(widthDp)
                    .onSizeChanged { size = it }
                    .testTag(KEYBOARD_TAG)
            ) {
                if (mode.showDragHandle) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .background(
                                LocalPosKeyboardTheme.current.colors.containerBorder,
                                RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                            )
                            .semantics { contentDescription = "Drag keyboard" }
                            .testTag(DRAG_HANDLE_TAG)
                            .then(
                                if (mode.draggable) {
                                    Modifier.pointerInput(parentW, parentH, size) {
                                        detectDragGestures { change, drag ->
                                            change.consume()
                                            offset = clamp(IntOffset((offset.x + drag.x).roundToInt(), (offset.y + drag.y).roundToInt()))
                                        }
                                    }
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier.width(
                                40.dp
                            ).height(4.dp).background(LocalPosKeyboardTheme.current.colors.functionKeyContent, RoundedCornerShape(2.dp))
                        )
                    }
                }
                keyboard(Modifier)
            }
        }
    }
}

/** Test tag of the floating keyboard's drag handle. */
public const val DRAG_HANDLE_TAG: String = "pos_keyboard_drag_handle"

@Composable
private fun FullScreenHost(
    modifier: Modifier,
    controller: PosKeyboardController,
    mode: KeyboardPresentationMode.FullScreen,
    theme: PosKeyboardTheme,
    content: @Composable () -> Unit,
    keyboard: @Composable (Modifier) -> Unit
) {
    Box(modifier) {
        content()
        if (controller.isVisible) {
            Column(Modifier.fillMaxSize().background(theme.colors.containerBackground).testTag(KEYBOARD_TAG)) {
                if (mode.showPreviewHeader) {
                    val target = controller.activeTarget
                    val raw = target?.snapshot()?.text.orEmpty()
                    val shown = if (target?.isMasked == true) "•".repeat(raw.length) else raw
                    BasicText(
                        text = shown.ifEmpty { " " },
                        style = PosKeyboardDefaults.fieldTextStyle().copy(color = theme.colors.characterKeyContent),
                        modifier = Modifier.fillMaxWidth().padding(16.dp).testTag(PREVIEW_TAG)
                    )
                }
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    keyboard(Modifier)
                }
            }
        }
    }
}

/** Test tag of the full-screen input preview header. */
public const val PREVIEW_TAG: String = "pos_keyboard_preview"

/**
 * Hosts [content] inside a Compose [Dialog] together with an in-app keyboard, suppressing the
 * system keyboard in the dialog's own window (a plain [PosKeyboardHost] outside the dialog cannot
 * reach it).
 */
@Composable
public fun PosKeyboardDialogHost(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    controller: PosKeyboardController = rememberPosKeyboardController(),
    presentationMode: KeyboardPresentationMode = KeyboardPresentationMode.Inline,
    theme: PosKeyboardTheme = PosKeyboardDefaults.theme(),
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false),
    onKeyEvent: ((PosKeyEvent) -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        PosKeyboardHost(
            modifier = modifier,
            controller = controller,
            presentationMode = presentationMode,
            theme = theme,
            onKeyEvent = onKeyEvent,
            content = content
        )
    }
}
