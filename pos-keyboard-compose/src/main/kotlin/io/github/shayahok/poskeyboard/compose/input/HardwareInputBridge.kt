// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.input

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import io.github.shayahok.poskeyboard.core.input.HardwareScanDetector
import io.github.shayahok.poskeyboard.core.input.HardwareScanResult
import android.view.KeyEvent as AndroidKeyEvent

/**
 * Configuration of the hardware keyboard / HID barcode scanner bridge.
 *
 * @property terminatorKeys keys that end a scan or submit the field (Enter and Numpad Enter by default).
 * @property interKeyTimeoutMs max gap between keystrokes of a scanner burst.
 * @property minScanLength min characters for a burst to count as a scan.
 */
public data class HardwareInputConfig(
    /** Whether hardware key handling is active. */
    public val enabled: Boolean = true,
    public val terminatorKeys: Set<Key> = setOf(Key.Enter, Key.NumPadEnter),
    public val interKeyTimeoutMs: Long = 100L,
    public val minScanLength: Int = 3
)

/**
 * Handles hardware key events for a focused field. Printable characters pass through untouched (so
 * normal typing, Backspace and arrow navigation keep working natively). A terminator key is always
 * consumed, so no newline leaks into single-line fields; it fires [onHardwareScan] with the exact
 * scanned string for rapid HID bursts, or [onSubmit] otherwise.
 */
public fun Modifier.hardwareInputBridge(
    config: HardwareInputConfig = HardwareInputConfig(),
    onHardwareScan: ((String) -> Unit)? = null,
    onSubmit: (() -> Unit)? = null
): Modifier = composed {
    if (!config.enabled) return@composed Modifier
    val detector = remember(config.interKeyTimeoutMs, config.minScanLength) {
        HardwareScanDetector(config.interKeyTimeoutMs, config.minScanLength)
    }
    val scan by rememberUpdatedState(onHardwareScan)
    val submit by rememberUpdatedState(onSubmit)
    Modifier.onPreviewKeyEvent { event ->
        handleHardwareKey(event, config, detector, scan, submit)
    }
}

internal fun handleHardwareKey(
    event: KeyEvent,
    config: HardwareInputConfig,
    detector: HardwareScanDetector,
    onScan: ((String) -> Unit)?,
    onSubmit: (() -> Unit)?
): Boolean {
    val key = event.key
    if (key in config.terminatorKeys) {
        if (event.type == KeyEventType.KeyDown) {
            val result = detector.onTerminator(event.nativeKeyEvent.eventTime)
            if (result is HardwareScanResult.Scan && onScan != null) onScan(result.code) else onSubmit?.invoke()
        }
        return true
    }
    if (event.type != KeyEventType.KeyDown) return false
    val codePoint = event.utf16CodePoint
    val printable = codePoint > 0 &&
        !Character.isISOControl(codePoint) &&
        !event.isCtrlPressed &&
        !event.isAltPressed &&
        !event.isMetaPressed &&
        event.nativeKeyEvent.keyCode != AndroidKeyEvent.KEYCODE_UNKNOWN
    if (printable) {
        detector.onCharacter(String(Character.toChars(codePoint)), event.nativeKeyEvent.eventTime)
    } else {
        detector.reset()
    }
    return false
}
