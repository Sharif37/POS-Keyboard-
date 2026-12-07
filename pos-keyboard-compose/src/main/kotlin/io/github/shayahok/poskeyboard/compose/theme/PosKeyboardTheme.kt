// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.compose.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Color palette for [PosKeyboardTheme].
 */
@Immutable
public data class PosKeyboardColors(
    public val containerBackground: Color,
    public val containerBorder: Color,
    public val characterKeyBackground: Color,
    public val characterKeyPressedBackground: Color,
    public val characterKeyContent: Color,
    public val functionKeyBackground: Color,
    public val functionKeyPressedBackground: Color,
    public val functionKeyContent: Color,
    public val submitKeyBackground: Color,
    public val submitKeyPressedBackground: Color,
    public val submitKeyContent: Color,
    public val clearKeyBackground: Color,
    public val clearKeyPressedBackground: Color,
    public val clearKeyContent: Color,
    public val shiftActiveBackground: Color,
    public val shiftActiveContent: Color,
    public val disabledKeyBackground: Color,
    public val disabledKeyContent: Color
)

/**
 * Sizing and spacing tokens for [PosKeyboardTheme].
 */
@Immutable
public data class PosKeyboardDimensions(
    public val numericKeyHeight: Dp = 64.dp,
    public val qwertyKeyHeight: Dp = 54.dp,
    public val horizontalSpacing: Dp = 6.dp,
    public val verticalSpacing: Dp = 6.dp,
    public val containerPadding: PaddingValues = PaddingValues(8.dp),
    public val keyElevation: Dp = 1.dp,
    public val containerElevation: Dp = 8.dp
)

/**
 * Shape tokens for [PosKeyboardTheme].
 */
@Immutable
public data class PosKeyboardShapes(
    public val containerShape: Shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
    public val keyShape: Shape = RoundedCornerShape(8.dp)
)

/**
 * Typography tokens for [PosKeyboardTheme].
 */
@Immutable
public data class PosKeyboardTypography(
    public val characterKey: TextStyle,
    public val numericKey: TextStyle,
    public val functionKey: TextStyle,
    public val submitKey: TextStyle,
    public val secondaryLabel: TextStyle
)

/**
 * Complete theme configuration consumed by all POSKeyBoard composables.
 */
@Immutable
public data class PosKeyboardTheme(
    public val colors: PosKeyboardColors,
    public val dimensions: PosKeyboardDimensions,
    public val shapes: PosKeyboardShapes,
    public val typography: PosKeyboardTypography,
    public val icons: PosKeyboardIcons = PosKeyboardDefaults.icons()
) {
    public companion object {
        /**
         * Returns the active [PosKeyboardTheme] provided by [LocalPosKeyboardTheme].
         */
        public val current: PosKeyboardTheme
            @Composable
            @ReadOnlyComposable
            get() = LocalPosKeyboardTheme.current
    }
}

/**
 * CompositionLocal supplying the active [PosKeyboardTheme].
 */
public val LocalPosKeyboardTheme: ProvidableCompositionLocal<PosKeyboardTheme> =
    staticCompositionLocalOf { PosKeyboardDefaults.theme() }

/**
 * Default theme presets and tokens for POSKeyBoard.
 */
public object PosKeyboardDefaults {

    public fun lightColors(): PosKeyboardColors = PosKeyboardColors(
        containerBackground = Color(0xFFE9EDF2),
        containerBorder = Color(0xFFD0D7E0),
        characterKeyBackground = Color(0xFFFFFFFF),
        characterKeyPressedBackground = Color(0xFFDCE4EE),
        characterKeyContent = Color(0xFF111827),
        functionKeyBackground = Color(0xFFD5DCE6),
        functionKeyPressedBackground = Color(0xFFBCC7D6),
        functionKeyContent = Color(0xFF1F2937),
        submitKeyBackground = Color(0xFF0F766E),
        submitKeyPressedBackground = Color(0xFF115E59),
        submitKeyContent = Color(0xFFFFFFFF),
        clearKeyBackground = Color(0xFFFEE2E2),
        clearKeyPressedBackground = Color(0xFFFECACA),
        clearKeyContent = Color(0xFF991B1B),
        shiftActiveBackground = Color(0xFF2563EB),
        shiftActiveContent = Color(0xFFFFFFFF),
        disabledKeyBackground = Color(0xFFE5E7EB),
        disabledKeyContent = Color(0xFF9CA3AF)
    )

    public fun darkColors(): PosKeyboardColors = PosKeyboardColors(
        containerBackground = Color(0xFF111827),
        containerBorder = Color(0xFF374151),
        characterKeyBackground = Color(0xFF1F2937),
        characterKeyPressedBackground = Color(0xFF374151),
        characterKeyContent = Color(0xFFF9FAFB),
        functionKeyBackground = Color(0xFF2B3544),
        functionKeyPressedBackground = Color(0xFF4B5563),
        functionKeyContent = Color(0xFFE5E7EB),
        submitKeyBackground = Color(0xFF0D9488),
        submitKeyPressedBackground = Color(0xFF0F766E),
        submitKeyContent = Color(0xFFFFFFFF),
        clearKeyBackground = Color(0xFF451A1A),
        clearKeyPressedBackground = Color(0xFF7F1D1D),
        clearKeyContent = Color(0xFFFCA5A5),
        shiftActiveBackground = Color(0xFF3B82F6),
        shiftActiveContent = Color(0xFFFFFFFF),
        disabledKeyBackground = Color(0xFF1A2230),
        disabledKeyContent = Color(0xFF6B7280)
    )

    public fun highContrastColors(): PosKeyboardColors = PosKeyboardColors(
        containerBackground = Color(0xFF000000),
        containerBorder = Color(0xFFFFFFFF),
        characterKeyBackground = Color(0xFF141414),
        characterKeyPressedBackground = Color(0xFF333333),
        characterKeyContent = Color(0xFFFFFFFF),
        functionKeyBackground = Color(0xFF262626),
        functionKeyPressedBackground = Color(0xFF4D4D4D),
        functionKeyContent = Color(0xFFFACC15),
        submitKeyBackground = Color(0xFF16A34A),
        submitKeyPressedBackground = Color(0xFF15803D),
        submitKeyContent = Color(0xFFFFFFFF),
        clearKeyBackground = Color(0xFFDC2626),
        clearKeyPressedBackground = Color(0xFFB91C1C),
        clearKeyContent = Color(0xFFFFFFFF),
        shiftActiveBackground = Color(0xFFFACC15),
        shiftActiveContent = Color(0xFF000000),
        disabledKeyBackground = Color(0xFF1F1F1F),
        disabledKeyContent = Color(0xFF737373)
    )

    public fun dimensions(): PosKeyboardDimensions = PosKeyboardDimensions()

    public fun shapes(): PosKeyboardShapes = PosKeyboardShapes()

    public fun typography(): PosKeyboardTypography = PosKeyboardTypography(
        characterKey = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Medium),
        numericKey = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
        functionKey = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
        submitKey = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
        secondaryLabel = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Normal)
    )

    public fun icons(): PosKeyboardIcons = PosKeyboardIcons()

    public fun theme(
        colors: PosKeyboardColors = lightColors(),
        dimensions: PosKeyboardDimensions = dimensions(),
        shapes: PosKeyboardShapes = shapes(),
        typography: PosKeyboardTypography = typography(),
        icons: PosKeyboardIcons = icons()
    ): PosKeyboardTheme = PosKeyboardTheme(
        colors = colors,
        dimensions = dimensions,
        shapes = shapes,
        typography = typography,
        icons = icons
    )

    public fun lightTheme(): PosKeyboardTheme = theme(colors = lightColors())

    public fun darkTheme(): PosKeyboardTheme = theme(colors = darkColors())

    public fun highContrastTheme(): PosKeyboardTheme = theme(colors = highContrastColors())

    public fun fieldTextStyle(): TextStyle = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.Medium,
        color = Color(0xFF111827)
    )
}
