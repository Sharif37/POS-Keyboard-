// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.ui

import android.content.Context
import android.os.Build
import android.util.AttributeSet
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowInsets
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.AbstractComposeView
import io.github.sharif37.poskeyboard.compose.controller.PosKeyboardController
import io.github.sharif37.poskeyboard.compose.controller.PosKeyboardTarget
import io.github.sharif37.poskeyboard.compose.theme.LocalPosKeyboardTheme
import io.github.sharif37.poskeyboard.compose.theme.PosKeyboardDefaults
import io.github.sharif37.poskeyboard.compose.theme.PosKeyboardTheme
import io.github.sharif37.poskeyboard.core.config.DecimalConfig
import io.github.sharif37.poskeyboard.core.config.InputConstraints
import io.github.sharif37.poskeyboard.core.config.KeyboardConfig
import io.github.sharif37.poskeyboard.core.event.PosKeyEvent
import io.github.sharif37.poskeyboard.core.model.KeyboardLayout
import io.github.sharif37.poskeyboard.core.model.KeyboardType
import io.github.sharif37.poskeyboard.core.state.TextSnapshot

/**
 * View-system entry point: drop it into an XML layout and call [attachTo] to drive a classic
 * [EditText] with the in-app keyboard. The view is invisible (zero height) while the keyboard is hidden.
 */
public class PosKeyboardView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0) :
    AbstractComposeView(context, attrs, defStyleAttr) {

    private val controller = PosKeyboardController()
    private var themeState by mutableStateOf<PosKeyboardTheme?>(null)
    private var eventListener by mutableStateOf<((PosKeyEvent) -> Unit)?>(null)

    private class Attachment(
        val target: EditTextTarget,
        val previousFocusListener: View.OnFocusChangeListener?,
        val previousShowSoftInputOnFocus: Boolean
    )

    private val attachments = LinkedHashMap<EditText, Attachment>()

    private val windowFocusListener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
        // Some devices (large screens, adjustResize windows) auto-show the IME when the window regains
        // focus with a focused editor, regardless of showSoftInputOnFocus.
        if (hasFocus) enforceNoSystemKeyboard()
    }

    init {
        setOnApplyWindowInsetsListener { _, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && insets.isVisible(WindowInsets.Type.ime())) {
                enforceNoSystemKeyboard()
            }
            insets
        }
    }

    /** Keyboard type shown for the attached field. */
    public var keyboardType: KeyboardType
        get() = controller.currentType
        set(value) = controller.switchType(value, customLayout)

    /** Keyboard behavior and layout configuration. */
    public var config: KeyboardConfig
        get() = controller.config
        set(value) = controller.updateConfig(value)

    /** Layout used when [keyboardType] is [KeyboardType.CUSTOM]. */
    public var customLayout: KeyboardLayout?
        get() = controller.customLayout
        set(value) = controller.switchType(controller.currentType, value)

    /** Theme override; defaults to [PosKeyboardDefaults.theme]. */
    public var theme: PosKeyboardTheme?
        get() = themeState
        set(value) {
            themeState = value
        }

    /** Receives every key event. */
    public var onKeyEvent: ((PosKeyEvent) -> Unit)?
        get() = eventListener
        set(value) {
            eventListener = value
        }

    /**
     * Drives [editText] with this keyboard: disables the system keyboard for it
     * (`showSoftInputOnFocus = false`), shows the in-app keyboard on focus and keeps the caret and
     * selection in sync. Several fields can be attached to one view; the focused one is edited.
     * Attaching an already attached field replaces its previous settings.
     */
    public fun attachTo(
        editText: EditText,
        keyboardType: KeyboardType = this.keyboardType,
        constraints: InputConstraints = InputConstraints(),
        decimalConfig: DecimalConfig? = null,
        autoShowOnFocus: Boolean = true
    ) {
        detach(editText)
        val target = EditTextTarget(editText, keyboardType, constraints, decimalConfig, customLayout, autoShowOnFocus)
        val previous = editText.onFocusChangeListener
        attachments[editText] = Attachment(target, previous, editText.showSoftInputOnFocus)
        editText.showSoftInputOnFocus = false
        editText.onFocusChangeListener = View.OnFocusChangeListener { v, hasFocus ->
            previous?.onFocusChange(v, hasFocus)
            if (hasFocus) {
                controller.attachTarget(target)
                hideSystemKeyboard(v)
            } else {
                controller.detachTarget(target)
            }
        }
        if (editText.hasFocus()) {
            controller.attachTarget(target)
            hideSystemKeyboard(editText)
        }
    }

    /** Releases [editText] and restores its original behavior. */
    public fun detach(editText: EditText) {
        val attachment = attachments.remove(editText) ?: return
        controller.detachTarget(attachment.target)
        editText.onFocusChangeListener = attachment.previousFocusListener
        editText.showSoftInputOnFocus = attachment.previousShowSoftInputOnFocus
    }

    /** Releases every field attached with [attachTo]. */
    public fun detach() {
        attachments.keys.toList().forEach(::detach)
    }

    /** Shows the keyboard programmatically. */
    public fun show(): Unit = controller.show(controller.currentType)

    /** Hides the keyboard programmatically. */
    public fun hide(): Unit = controller.hide()

    /** Detaches all attached fields when the view leaves the window. */
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnWindowFocusChangeListener(windowFocusListener)
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnWindowFocusChangeListener(windowFocusListener)
        super.onDetachedFromWindow()
        detach()
    }

    /** Renders the keyboard while the controller reports it visible. */
    @Composable
    override fun Content() {
        val resolved = themeState ?: PosKeyboardDefaults.theme()
        CompositionLocalProvider(LocalPosKeyboardTheme provides resolved) {
            if (controller.isVisible) {
                PosKeyboard(
                    type = controller.currentType,
                    modifier = Modifier,
                    controller = controller,
                    theme = resolved,
                    onKeyEvent = { eventListener?.invoke(it) }
                )
            }
        }
    }

    private fun enforceNoSystemKeyboard() {
        attachments.keys.firstOrNull { it.hasFocus() }?.let { editText ->
            hideSystemKeyboard(editText)
            editText.post { hideSystemKeyboard(editText) }
        }
    }

    private fun hideSystemKeyboard(view: View) {
        (context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)
            ?.hideSoftInputFromWindow(view.windowToken, 0)
    }
}

private class EditTextTarget(
    private val editText: EditText,
    override val keyboardType: KeyboardType,
    override val constraints: InputConstraints,
    override val decimalConfig: DecimalConfig?,
    override val customLayout: KeyboardLayout?,
    override val autoShowOnFocus: Boolean
) : PosKeyboardTarget {

    override fun snapshot(): TextSnapshot {
        val text = editText.text?.toString().orEmpty()
        val start = editText.selectionStart.takeIf { it >= 0 } ?: text.length
        val end = editText.selectionEnd.takeIf { it >= 0 } ?: text.length
        return TextSnapshot(text, start, end)
    }

    override fun commit(text: String, cursorPosition: Int) {
        val editable = editText.text
        editable.replace(0, editable.length, text)
        editText.setSelection(cursorPosition.coerceIn(0, editText.length()))
    }

    override fun onSubmit() {
        editText.onEditorAction(EditorInfo.IME_ACTION_DONE)
    }
}
