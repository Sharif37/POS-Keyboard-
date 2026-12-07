// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.core.input

/** Result of a terminator key (Enter) arriving at a [HardwareScanDetector]. */
public sealed interface HardwareScanResult {
    /**
     * A rapid keystroke burst ending in a terminator: a barcode scan of [code].
     *
     * @property code The scanned code, without terminator.
     */
    public data class Scan(public val code: String) : HardwareScanResult

    /** The terminator followed normal (slow) typing or nothing. */
    public data object NotAScan : HardwareScanResult
}

/**
 * Pure, clock-injected detector that tells USB / Bluetooth HID barcode-scanner bursts apart from
 * human typing: every inter-key gap must be at most [interKeyTimeoutMs] and the burst must contain at
 * least [minLength] characters before the terminator.
 */
public class HardwareScanDetector(
    /** Maximum gap between keystrokes of a scanner burst, in milliseconds. */
    public val interKeyTimeoutMs: Long = 100L,
    /** Minimum number of characters for a burst to count as a scan. */
    public val minLength: Int = 3
) {
    init {
        require(interKeyTimeoutMs >= 0) { "interKeyTimeoutMs must be >= 0." }
        require(minLength >= 1) { "minLength must be >= 1." }
    }

    private val buffer = StringBuilder()
    private var lastTimeMs = 0L

    /** Records a printable character [text] typed at [timeMs]. */
    public fun onCharacter(text: String, timeMs: Long) {
        if (buffer.isNotEmpty() && timeMs - lastTimeMs > interKeyTimeoutMs) buffer.setLength(0)
        buffer.append(text)
        lastTimeMs = timeMs
    }

    /** Handles a terminator key at [timeMs] and resets the buffer. */
    public fun onTerminator(timeMs: Long): HardwareScanResult {
        val isScan = buffer.length >= minLength && timeMs - lastTimeMs <= interKeyTimeoutMs

        /** The scanned code, without terminator. */
        val code = buffer.toString()
        buffer.setLength(0)
        return if (isScan) HardwareScanResult.Scan(code) else HardwareScanResult.NotAScan
    }

    /** Discards any partially collected burst. */
    public fun reset() {
        buffer.setLength(0)
    }
}
