// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Built-in lightweight vector icons used on keyboard action keys without requiring
 * `material-icons-extended`.
 */
@Immutable
public data class PosKeyboardIcons(
    /** Icon used for the backspace key. */
    public val backspace: ImageVector = DefaultBackspaceIcon,
    /** Icon used for the shift key. */
    public val shift: ImageVector = DefaultShiftIcon,
    /** Icon used for the caps lock key. */
    public val capsLock: ImageVector = DefaultCapsLockIcon,
    /** Icon used for the enter key. */
    public val enter: ImageVector = DefaultEnterIcon,
    /** Icon used for the hide keyboard key. */
    public val hideKeyboard: ImageVector = DefaultHideKeyboardIcon
)

internal val DefaultBackspaceIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "PosBackspace",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(21f, 6f)
            lineTo(9f, 6f)
            lineTo(3f, 12f)
            lineTo(9f, 18f)
            lineTo(21f, 18f)
            close()
            moveTo(17f, 9.5f)
            lineTo(12f, 14.5f)
            moveTo(12f, 9.5f)
            lineTo(17f, 14.5f)
        }
    }.build()
}

internal val DefaultShiftIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "PosShift",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 4f)
            lineTo(4f, 13f)
            lineTo(9f, 13f)
            lineTo(9f, 20f)
            lineTo(15f, 20f)
            lineTo(15f, 13f)
            lineTo(20f, 13f)
            close()
        }
    }.build()
}

internal val DefaultCapsLockIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "PosCapsLock",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = SolidColor(Color.Black),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.5f,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 3f)
            lineTo(4f, 11.5f)
            lineTo(9f, 11.5f)
            lineTo(9f, 17f)
            lineTo(15f, 17f)
            lineTo(15f, 11.5f)
            lineTo(20f, 11.5f)
            close()
        }
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.2f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(6f, 20.5f)
            lineTo(18f, 20.5f)
        }
    }.build()
}

internal val DefaultEnterIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "PosEnter",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(19f, 5f)
            lineTo(19f, 13f)
            lineTo(5f, 13f)
            moveTo(9f, 9f)
            lineTo(5f, 13f)
            lineTo(9f, 17f)
        }
    }.build()
}

internal val DefaultHideKeyboardIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "PosHideKeyboard",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4f, 5f)
            lineTo(20f, 5f)
            lineTo(20f, 14f)
            lineTo(4f, 14f)
            close()
            moveTo(8f, 17.5f)
            lineTo(12f, 21f)
            lineTo(16f, 17.5f)
        }
    }.build()
}
