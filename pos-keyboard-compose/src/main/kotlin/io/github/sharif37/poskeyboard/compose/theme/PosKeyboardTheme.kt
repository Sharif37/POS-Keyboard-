// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.theme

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
    /** Color of the container background. */
    public val containerBackground: Color,
    /** Color of the container border. */
    public val containerBorder: Color,
    /** Color of the character key background. */
    public val characterKeyBackground: Color,
    /** Color of the character key pressed background. */
    public val characterKeyPressedBackground: Color,
    /** Color of the character key content. */
    public val characterKeyContent: Color,
    /** Color of the function key background. */
    public val functionKeyBackground: Color,
    /** Color of the function key pressed background. */
    public val functionKeyPressedBackground: Color,
    /** Color of the function key content. */
    public val functionKeyContent: Color,
    /** Color of the submit key background. */
    public val submitKeyBackground: Color,
    /** Color of the submit key pressed background. */
    public val submitKeyPressedBackground: Color,
    /** Color of the submit key content. */
    public val submitKeyContent: Color,
    /** Color of the clear key background. */
    public val clearKeyBackground: Color,
    /** Color of the clear key pressed background. */
    public val clearKeyPressedBackground: Color,
    /** Color of the clear key content. */
    public val clearKeyContent: Color,
    /** Color of the shift active background. */
    public val shiftActiveBackground: Color,
    /** Color of the shift active content. */
    public val shiftActiveContent: Color,
    /** Color of the disabled key background. */
    public val disabledKeyBackground: Color,
    /** Color of the disabled key content. */
    public val disabledKeyContent: Color
)

/**
 * Sizing and spacing tokens for [PosKeyboardTheme].
 */
@Immutable
public data class PosKeyboardDimensions(
    /** Numeric key height. */
    public val numericKeyHeight: Dp = 64.dp,
    /** Qwerty key height. */
    public val qwertyKeyHeight: Dp = 54.dp,
    /** Horizontal spacing. */
    public val horizontalSpacing: Dp = 6.dp,
    /** Vertical spacing. */
    public val verticalSpacing: Dp = 6.dp,
    /** Container padding. */
    public val containerPadding: PaddingValues = PaddingValues(8.dp),
    /** Key elevation. */
    public val keyElevation: Dp = 1.dp,
    /** Container elevation. */
    public val containerElevation: Dp = 8.dp
)

/**
 * Shape tokens for [PosKeyboardTheme].
 */
@Immutable
public data class PosKeyboardShapes(
    /** Shape of the container shape. */
    public val containerShape: Shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
    /** Shape of the key shape. */
    public val keyShape: Shape = RoundedCornerShape(8.dp)
)

/**
 * Typography tokens for [PosKeyboardTheme].
 */
@Immutable
public data class PosKeyboardTypography(
    /** Text style of the character key. */
    public val characterKey: TextStyle,
    /** Text style of the numeric key. */
    public val numericKey: TextStyle,
    /** Text style of the function key. */
    public val functionKey: TextStyle,
    /** Text style of the submit key. */
    public val submitKey: TextStyle,
    /** Text style of the secondary label. */
    public val secondaryLabel: TextStyle
)

/**
 * Complete theme configuration consumed by all POSKeyBoard composables.
 */
@Immutable
public data class PosKeyboardTheme(
    /** The colors of the theme. */
    public val colors: PosKeyboardColors,
    /** The dimensions of the theme. */
    public val dimensions: PosKeyboardDimensions,
    /** The shapes of the theme. */
    public val shapes: PosKeyboardShapes,
    /** The typography of the theme. */
    public val typography: PosKeyboardTypography,
    /** The icons of the theme. */
    public val icons: PosKeyboardIcons = PosKeyboardDefaults.icons()
) {
    /** Accessors for the active theme. */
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

    /** Light color palette. */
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

    /** Dark color palette. */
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

    /** High-contrast color palette for accessibility. */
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

    /** Default sizing and spacing tokens (>= 64dp numeric keys). */
    public fun dimensions(): PosKeyboardDimensions = PosKeyboardDimensions()

    /** Default shapes. */
    public fun shapes(): PosKeyboardShapes = PosKeyboardShapes()

    /** Default typography. */
    public fun typography(): PosKeyboardTypography = PosKeyboardTypography(
        characterKey = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Medium),
        numericKey = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
        functionKey = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
        submitKey = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
        secondaryLabel = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Normal)
    )

    /** Default vector icons. */
    public fun icons(): PosKeyboardIcons = PosKeyboardIcons()

    /** Builds a [PosKeyboardTheme]; unspecified parts use the light defaults. */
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

    /** Light theme preset. */
    public fun lightTheme(): PosKeyboardTheme = theme(colors = lightColors())

    /** Dark theme preset. */
    public fun darkTheme(): PosKeyboardTheme = theme(colors = darkColors())

    /** Gboard-style light palette: light grey panel, white letter keys, blue action key. */
    public fun gboardLightColors(): PosKeyboardColors = PosKeyboardColors(
        containerBackground = Color(0xFFECEFF1),
        containerBorder = Color(0xFFECEFF1),
        characterKeyBackground = Color(0xFFFFFFFF),
        characterKeyPressedBackground = Color(0xFFDADCE0),
        characterKeyContent = Color(0xFF202124),
        functionKeyBackground = Color(0xFFDADCE0),
        functionKeyPressedBackground = Color(0xFFC4C7CC),
        functionKeyContent = Color(0xFF202124),
        submitKeyBackground = Color(0xFF1A73E8),
        submitKeyPressedBackground = Color(0xFF1558B0),
        submitKeyContent = Color(0xFFFFFFFF),
        clearKeyBackground = Color(0xFFDADCE0),
        clearKeyPressedBackground = Color(0xFFC4C7CC),
        clearKeyContent = Color(0xFFD93025),
        shiftActiveBackground = Color(0xFF1A73E8),
        shiftActiveContent = Color(0xFFFFFFFF),
        disabledKeyBackground = Color(0xFFECEFF1),
        disabledKeyContent = Color(0xFF9AA0A6)
    )

    /** Gboard-style dark palette: charcoal panel, grey keys, light-blue action key. */
    public fun gboardDarkColors(): PosKeyboardColors = PosKeyboardColors(
        containerBackground = Color(0xFF202124),
        containerBorder = Color(0xFF202124),
        characterKeyBackground = Color(0xFF3C4043),
        characterKeyPressedBackground = Color(0xFF5F6368),
        characterKeyContent = Color(0xFFE8EAED),
        functionKeyBackground = Color(0xFF2D2E31),
        functionKeyPressedBackground = Color(0xFF4A4C50),
        functionKeyContent = Color(0xFFE8EAED),
        submitKeyBackground = Color(0xFF8AB4F8),
        submitKeyPressedBackground = Color(0xFF669DF6),
        submitKeyContent = Color(0xFF202124),
        clearKeyBackground = Color(0xFF2D2E31),
        clearKeyPressedBackground = Color(0xFF4A4C50),
        clearKeyContent = Color(0xFFF28B82),
        shiftActiveBackground = Color(0xFF8AB4F8),
        shiftActiveContent = Color(0xFF202124),
        disabledKeyBackground = Color(0xFF2D2E31),
        disabledKeyContent = Color(0xFF80868B)
    )

    /** Flat, tightly spaced Gboard-style sizing (keys stay >= 64dp tall for POS use). */
    public fun gboardDimensions(): PosKeyboardDimensions = PosKeyboardDimensions(
        horizontalSpacing = 4.dp,
        verticalSpacing = 4.dp,
        containerPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
        keyElevation = 0.dp,
        containerElevation = 0.dp
    )

    /** Square panel with softly rounded keys, as on Gboard. */
    public fun gboardShapes(): PosKeyboardShapes = PosKeyboardShapes(
        containerShape = RoundedCornerShape(0.dp),
        keyShape = RoundedCornerShape(8.dp)
    )

    /** Lighter key lettering, as on Gboard. */
    public fun gboardTypography(): PosKeyboardTypography = PosKeyboardTypography(
        characterKey = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Normal),
        numericKey = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Normal),
        functionKey = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
        submitKey = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium),
        secondaryLabel = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Normal)
    )

    /** Light theme that visually resembles Gboard (an approximation, not a copy). */
    public fun gboardLightTheme(): PosKeyboardTheme = theme(
        colors = gboardLightColors(),
        dimensions = gboardDimensions(),
        shapes = gboardShapes(),
        typography = gboardTypography()
    )

    /** Dark theme that visually resembles Gboard (an approximation, not a copy). */
    public fun gboardDarkTheme(): PosKeyboardTheme = theme(
        colors = gboardDarkColors(),
        dimensions = gboardDimensions(),
        shapes = gboardShapes(),
        typography = gboardTypography()
    )

    /** High-contrast theme preset. */
    public fun highContrastTheme(): PosKeyboardTheme = theme(colors = highContrastColors())

    /** Default text style for [io.github.sharif37.poskeyboard.compose.input.PosKeyboardField]. */
    public fun fieldTextStyle(): TextStyle = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.Medium,
        color = Color(0xFF111827)
    )
}
