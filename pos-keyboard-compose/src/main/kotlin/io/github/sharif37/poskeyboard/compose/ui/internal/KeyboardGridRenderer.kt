// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.compose.ui.internal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import io.github.sharif37.poskeyboard.compose.theme.PosKeyboardTheme
import io.github.sharif37.poskeyboard.compose.ui.KeyVisualState
import io.github.sharif37.poskeyboard.core.config.KeyTriggerMode
import io.github.sharif37.poskeyboard.core.model.KeyAction
import io.github.sharif37.poskeyboard.core.model.KeyDefinition
import io.github.sharif37.poskeyboard.core.model.KeyRole
import io.github.sharif37.poskeyboard.core.model.KeyboardPage
import io.github.sharif37.poskeyboard.core.state.ShiftState
import kotlin.math.floor

@Composable
internal fun KeyboardGridRenderer(
    page: KeyboardPage,
    theme: PosKeyboardTheme,
    triggerMode: KeyTriggerMode,
    hapticFeedbackEnabled: Boolean,
    repeatInitialDelayMs: Long,
    repeatIntervalMs: Long,
    shiftState: ShiftState,
    isNumericStyle: Boolean,
    keyboardHeight: Dp,
    maxKeyboardWidth: Dp,
    modifier: Modifier = Modifier,
    maxKeyboardHeight: Dp = Dp.Unspecified,
    keyContent: (@Composable (KeyDefinition, KeyVisualState, defaultContent: @Composable () -> Unit) -> Unit)? = null,
    maskCharacterAnnouncements: Boolean = false,
    onKeyAction: (key: KeyDefinition, resolvedAction: KeyAction, isLongClick: Boolean) -> Unit
) {
    val defaultRowHeight = if (isNumericStyle) {
        theme.dimensions.numericKeyHeight
    } else {
        theme.dimensions.qwertyKeyHeight
    }

    val resolvedRowHeight = if (keyboardHeight.isSpecified && page.rows.isNotEmpty()) {
        val totalVerticalSpacing = theme.dimensions.verticalSpacing * (page.rows.size - 1).coerceAtLeast(0)
        val available = (keyboardHeight - totalVerticalSpacing - 16.dp).coerceAtLeast(40.dp * page.rows.size)
        available / page.rows.size
    } else {
        defaultRowHeight
    }

    val capped = cappedRowHeight(resolvedRowHeight, page.rows.size, theme, maxKeyboardHeight)
    val density = LocalDensity.current
    // A capped row is rounded down to whole pixels so the rows never add up to more than the cap.
    val rowHeight = if (capped != resolvedRowHeight) with(density) { floor(capped.toPx()).toDp() } else resolvedRowHeight

    val widthConstraintModifier = if (maxKeyboardWidth.isSpecified) {
        Modifier.widthIn(max = maxKeyboardWidth)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = theme.dimensions.containerElevation, shape = theme.shapes.containerShape)
            .clip(theme.shapes.containerShape)
            .background(theme.colors.containerBackground)
            .border(width = 1.dp, color = theme.colors.containerBorder, shape = theme.shapes.containerShape),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(widthConstraintModifier)
                .padding(theme.dimensions.containerPadding),
            verticalArrangement = Arrangement.spacedBy(theme.dimensions.verticalSpacing)
        ) {
            page.rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(theme.dimensions.horizontalSpacing)
                ) {
                    row.keys.forEach { key ->
                        if (!key.isVisible || key.role == KeyRole.SPACER) {
                            Spacer(
                                modifier = Modifier
                                    .weight(key.weight)
                                    .height(rowHeight)
                            )
                        } else {
                            val isShifted = shiftState != ShiftState.OFF
                            val action = key.resolveAction(shifted = isShifted)
                            PosKeyButton(
                                key = key,
                                theme = theme,
                                triggerMode = triggerMode,
                                hapticFeedbackEnabled = hapticFeedbackEnabled,
                                repeatInitialDelayMs = repeatInitialDelayMs,
                                repeatIntervalMs = repeatIntervalMs,
                                shiftState = shiftState,
                                isNumericStyle = isNumericStyle,
                                modifier = Modifier
                                    .weight(key.weight)
                                    .height(rowHeight),
                                keyContent = keyContent,
                                maskCharacterAnnouncements = maskCharacterAnnouncements,
                                onLongClick = if (key.role == KeyRole.SHIFT) {
                                    { onKeyAction(key, KeyAction.LockCaps, true) }
                                } else {
                                    null
                                },
                                onTrigger = {
                                    onKeyAction(key, action, false)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Smallest row height the cap may shrink keys to. */
internal val MIN_CAPPED_ROW_HEIGHT: Dp = 40.dp

/**
 * Shrinks [rowHeight] so the whole keyboard (rows, spacing and vertical container padding) fits in
 * [maxKeyboardHeight], never below [MIN_CAPPED_ROW_HEIGHT].
 */
internal fun cappedRowHeight(rowHeight: Dp, rowCount: Int, theme: PosKeyboardTheme, maxKeyboardHeight: Dp): Dp {
    if (!maxKeyboardHeight.isSpecified || rowCount == 0) return rowHeight
    val spacing = theme.dimensions.verticalSpacing * (rowCount - 1)
    val padding = theme.dimensions.containerPadding
    val verticalPadding = padding.calculateTopPadding() + padding.calculateBottomPadding()
    val natural = rowHeight * rowCount + spacing + verticalPadding
    if (natural <= maxKeyboardHeight) return rowHeight
    return ((maxKeyboardHeight - spacing - verticalPadding) / rowCount).coerceAtLeast(MIN_CAPPED_ROW_HEIGHT)
}
