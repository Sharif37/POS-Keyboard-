// SPDX-License-Identifier: Apache-2.0
@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package io.github.shayahok.poskeyboard.compose.ime

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import io.github.shayahok.poskeyboard.compose.controller.PosKeyboardController
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.collectLatest

/**
 * Prevents text fields inside [content] from opening the Android system keyboard, while keeping
 * focus, caret, selection and `TextFieldState` editing fully functional.
 *
 * Works by intercepting the platform text-input session (no IME connection is ever started) and
 * defensively hiding any already-visible system keyboard.
 */
@Composable
public fun SuppressSoftKeyboard(
    suppress: Boolean = true,
    content: @Composable () -> Unit
) {
    if (suppress) {
        val keyboard = LocalSoftwareKeyboardController.current
        LaunchedEffect(Unit) { keyboard?.hide() }
        InterceptPlatformTextInput(
            interceptor = { _, _ -> awaitCancellation() },
            content = content
        )
    } else {
        content()
    }
}

/**
 * Suppresses the system keyboard for descendants unless the controller's active target opted into it
 * (`useSystemKeyboard = true`), in which case text-input requests are forwarded to the platform.
 */
@Composable
internal fun ControllerSoftKeyboardGuard(
    controller: PosKeyboardController,
    content: @Composable () -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(controller) {
        snapshotFlow { controller.activeTarget to controller.systemKeyboardRequested }
            .collectLatest { (target, system) -> if (target != null && !system) keyboard?.hide() }
    }
    InterceptPlatformTextInput(
        interceptor = { request, next ->
            snapshotFlow { controller.systemKeyboardRequested }.collectLatest { system ->
                if (system) next.startInputMethod(request) else awaitCancellation()
            }
            awaitCancellation()
        },
        content = content
    )
}
