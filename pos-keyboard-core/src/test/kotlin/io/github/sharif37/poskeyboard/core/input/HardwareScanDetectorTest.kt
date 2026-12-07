// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.core.input

import org.junit.Assert.assertEquals
import org.junit.Test

class HardwareScanDetectorTest {
    private fun burst(d: HardwareScanDetector, code: String, gap: Long, start: Long = 0L): Long {
        var t = start
        code.forEach {
            d.onCharacter(it.toString(), t)
            t += gap
        }
        return t - gap
    }

    @Test fun `13 to 24 char bursts are scans`() {
        listOf(13, 18, 24).forEach { n ->
            val d = HardwareScanDetector()
            val code = "4006381333931123456789012".take(n)
            val last = burst(d, code, gap = 5)
            assertEquals(HardwareScanResult.Scan(code), d.onTerminator(last + 5))
        }
    }

    @Test fun `slow human typing is not a scan`() {
        val d = HardwareScanDetector()
        val last = burst(d, "12345", gap = 400)
        assertEquals(HardwareScanResult.NotAScan, d.onTerminator(last + 10))
    }

    @Test fun `delay before terminator is not a scan`() {
        val d = HardwareScanDetector()
        val last = burst(d, "123456", gap = 5)
        assertEquals(HardwareScanResult.NotAScan, d.onTerminator(last + 1000))
    }

    @Test fun `too short burst is not a scan and buffer resets`() {
        val d = HardwareScanDetector(minLength = 4)
        d.onCharacter("1", 0)
        d.onCharacter("2", 5)
        assertEquals(HardwareScanResult.NotAScan, d.onTerminator(10))
        val last = burst(d, "ABCDEF", gap = 5, start = 20)
        assertEquals(HardwareScanResult.Scan("ABCDEF"), d.onTerminator(last + 5))
    }

    @Test fun `stale partial input before a burst is discarded`() {
        val d = HardwareScanDetector()
        d.onCharacter("9", 0)
        val last = burst(d, "123456", gap = 5, start = 5000)
        assertEquals(HardwareScanResult.Scan("123456"), d.onTerminator(last + 5))
    }

    @Test fun `two scans back to back are reported separately`() {
        val d = HardwareScanDetector()
        var t = burst(d, "111111", 5)
        assertEquals(HardwareScanResult.Scan("111111"), d.onTerminator(t + 5))
        t = burst(d, "222222", 5, start = t + 50)
        assertEquals(HardwareScanResult.Scan("222222"), d.onTerminator(t + 5))
    }
}
