// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.isOutOfBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.sharif37.poskeyboard.compose.controller.LocalPosKeyboardController
import io.github.sharif37.poskeyboard.compose.controller.PosKeyboardController
import io.github.sharif37.poskeyboard.compose.controller.rememberPosKeyboardController
import io.github.sharif37.poskeyboard.compose.ime.ControllerSoftKeyboardGuard
import io.github.sharif37.poskeyboard.compose.theme.LocalPosKeyboardTheme
import io.github.sharif37.poskeyboard.compose.theme.PosKeyboardDefaults
import io.github.sharif37.poskeyboard.compose.theme.PosKeyboardTheme
import io.github.sharif37.poskeyboard.core.event.PosKeyEvent
import io.github.sharif37.poskeyboard.core.model.KeyboardType
import kotlin.math.roundToInt

/** Where and how [PosKeyboardHost] presents the keyboard. */
public sealed interface KeyboardPresentationMode {
    /**
     * Docked to the bottom edge; pushes content up unless [overlayContent] is `true`.
     *
     * On tablets, set [maxHeightFraction] so a full QWERTY never takes more than that share of the
     * host height, and [compactNumericWidth] so numeric, decimal and custom keypads are docked as a
     * narrow panel at [compactAlignment] instead of stretching across the screen.
     */
    public data class BottomAnchored(
        /** When `true` the keyboard overlays content instead of pushing it up. */
        public val overlayContent: Boolean = false,
        /** Whether showing/hiding is animated. */
        public val animateVisibility: Boolean = true,
        /** Largest share of the host height the keyboard may take (`0 < fraction <= 1`); `1` disables the cap. */
        public val maxHeightFraction: Float = 1f,
        /** Width of a docked numeric / decimal / custom keypad; unspecified keeps it full width. QWERTY stays full width. */
        public val compactNumericWidth: Dp = Dp.Unspecified,
        /** Horizontal position of the compact keypad. */
        public val compactAlignment: Alignment.Horizontal = Alignment.End
    ) : KeyboardPresentationMode {
        init {
            require(maxHeightFraction > 0f && maxHeightFraction <= 1f) {
                "maxHeightFraction must be in (0, 1], was $maxHeightFraction."
            }
        }
    }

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
 *
 * While the keyboard is visible, Back hides it and clears focus before any other back handler runs
 * ([dismissOnBack]). A tap on [content] that nothing else handles (not a field, button or scroll)
 * hides it and clears focus too ([dismissOnOutsideTap]), as on a phone.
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
    dismissOnBack: Boolean = true,
    dismissOnOutsideTap: Boolean = true,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalPosKeyboardController provides controller,
        LocalPosKeyboardTheme provides theme
    ) {
        ControllerSoftKeyboardGuard(controller) {
            val keyboard: KeyboardSlot = { m, maxHeight ->
                DisposableEffect(controller) { onDispose { controller.keyboardBounds = null } }
                PosKeyboard(
                    type = controller.currentType,
                    modifier = m.onGloballyPositioned { controller.keyboardBounds = it.boundsInWindow() },
                    controller = controller,
                    theme = theme,
                    keyboardHeight = keyboardHeight,
                    maxKeyboardWidth = maxKeyboardWidth,
                    maxKeyboardHeight = maxHeight,
                    onKeyEvent = { onKeyEvent?.invoke(it) }
                )
            }
            val focusManager = LocalFocusManager.current
            val focusSink = remember { FocusRequester() }
            val dismiss: () -> Unit = {
                controller.hide()
                if (PARKS_FOCUS_ON_DISMISS) {
                    focusSink.requestFocus()
                } else {
                    focusManager.clearFocus(force = true)
                }
            }
            val contentModifier = Modifier.dismissKeyboardOnOutsideTap(dismissOnOutsideTap, controller, dismiss)
            val hostedContent: @Composable () -> Unit = {
                FocusSink(focusSink)
                content()
            }
            when (presentationMode) {
                is KeyboardPresentationMode.BottomAnchored ->
                    BottomHost(modifier, controller, presentationMode, contentModifier, hostedContent, keyboard)

                is KeyboardPresentationMode.Floating ->
                    FloatingHost(modifier, controller, presentationMode, contentModifier, hostedContent, keyboard)

                KeyboardPresentationMode.Inline -> Column(modifier) {
                    Box(Modifier.fillMaxWidth().then(contentModifier)) { hostedContent() }
                    if (controller.isVisible) keyboard(Modifier.testTag(KEYBOARD_TAG), Dp.Unspecified)
                }

                is KeyboardPresentationMode.FullScreen ->
                    FullScreenHost(modifier, controller, presentationMode, theme, hostedContent, keyboard)
            }
            // Composed after the content and only while visible, so it registers last and runs first.
            if (dismissOnBack && controller.isVisible) {
                BackHandler { dismiss() }
            }
        }
    }
}

/**
 * Before Android 9, `clearFocus()` hands focus straight back to the first focusable view (the text
 * field just dismissed), which would reopen the keyboard. There the host parks focus on [FocusSink].
 */
private val PARKS_FOCUS_ON_DISMISS: Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.P

/** Invisible focus target the host moves focus to on dismiss where [PARKS_FOCUS_ON_DISMISS] applies. */
@Composable
private fun FocusSink(requester: FocusRequester) {
    if (PARKS_FOCUS_ON_DISMISS) {
        Box(Modifier.size(0.dp).focusRequester(requester).focusTarget())
    }
}

/** Test tag of the keyboard container rendered by [PosKeyboardHost]. */
public const val KEYBOARD_TAG: String = "pos_keyboard"

private typealias KeyboardSlot = @Composable (modifier: Modifier, maxHeight: Dp) -> Unit

@Composable
private fun BottomHost(
    modifier: Modifier,
    controller: PosKeyboardController,
    mode: KeyboardPresentationMode.BottomAnchored,
    contentModifier: Modifier,
    content: @Composable () -> Unit,
    keyboard: KeyboardSlot
) {
    BoxWithConstraints(modifier) {
        val maxHeight = if (mode.maxHeightFraction < 1f && constraints.hasBoundedHeight) {
            this.maxHeight * mode.maxHeightFraction
        } else {
            Dp.Unspecified
        }
        val docked: @Composable () -> Unit = {
            val compact = mode.compactNumericWidth.isSpecified && controller.currentType != KeyboardType.QWERTY
            if (compact) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = mode.compactAlignment) {
                    keyboard(Modifier.width(mode.compactNumericWidth).testTag(KEYBOARD_TAG), maxHeight)
                }
            } else {
                keyboard(Modifier.testTag(KEYBOARD_TAG), maxHeight)
            }
        }
        val kb: @Composable () -> Unit = {
            if (mode.animateVisibility) {
                AnimatedVisibility(
                    visible = controller.isVisible,
                    enter = expandVertically(expandFrom = Alignment.Top),
                    exit = shrinkVertically(shrinkTowards = Alignment.Top)
                ) { docked() }
            } else if (controller.isVisible) {
                docked()
            }
        }
        if (mode.overlayContent) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().then(contentModifier)) { content() }
                Box(Modifier.align(Alignment.BottomCenter)) { kb() }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth().then(contentModifier)) { content() }
                kb()
            }
        }
    }
}

/**
 * Hides the keyboard and clears focus when a tap on this node ends without anything below it having
 * consumed it: text fields, buttons and scrolls consume their own gestures, so only taps on empty
 * content dismiss.
 */
private fun Modifier.dismissKeyboardOnOutsideTap(enabled: Boolean, controller: PosKeyboardController, onDismiss: () -> Unit): Modifier =
    if (!enabled) {
        this
    } else {
        pointerInput(controller) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (controller.activeTarget == null && !controller.isVisible) return@awaitEachGesture
                // Follow this pointer on the Final pass, after every child had its turn to consume it.
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == down.id }
                        ?: return@awaitEachGesture
                    if (change.isConsumed || change.isOutOfBounds(size, extendedTouchPadding)) return@awaitEachGesture
                    if (!change.pressed) {
                        onDismiss()
                        return@awaitEachGesture
                    }
                }
            }
        }
    }

@Composable
private fun FloatingHost(
    modifier: Modifier,
    controller: PosKeyboardController,
    mode: KeyboardPresentationMode.Floating,
    contentModifier: Modifier,
    content: @Composable () -> Unit,
    keyboard: KeyboardSlot
) {
    BoxWithConstraints(modifier) {
        Box(Modifier.matchParentSize().then(contentModifier))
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
                keyboard(Modifier, Dp.Unspecified)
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
    keyboard: KeyboardSlot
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
                    keyboard(Modifier, Dp.Unspecified)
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
    dismissOnBack: Boolean = true,
    dismissOnOutsideTap: Boolean = true,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        PosKeyboardHost(
            modifier = modifier,
            controller = controller,
            presentationMode = presentationMode,
            theme = theme,
            onKeyEvent = onKeyEvent,
            dismissOnBack = dismissOnBack,
            dismissOnOutsideTap = dismissOnOutsideTap,
            content = content
        )
    }
}
