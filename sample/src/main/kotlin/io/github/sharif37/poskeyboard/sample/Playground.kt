// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.sample

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.sharif37.poskeyboard.compose.controller.rememberPosKeyboardController
import io.github.sharif37.poskeyboard.compose.input.PosKeyboardField
import io.github.sharif37.poskeyboard.compose.theme.PosKeyboardDefaults
import io.github.sharif37.poskeyboard.compose.ui.KeyboardPresentationMode
import io.github.sharif37.poskeyboard.compose.ui.PosKeyboardHost
import io.github.sharif37.poskeyboard.core.config.DecimalConfig
import io.github.sharif37.poskeyboard.core.model.KeyboardType

/** 7. Multi-field checkout playground: positioning-mode and theme switchers plus the XML demo. */
@Composable
fun PlaygroundScenario() {
    var mode by rememberSaveable { mutableStateOf("Bottom") }
    var theme by rememberSaveable { mutableStateOf("Light") }
    val controller = rememberPosKeyboardController()
    val context = LocalContext.current
    val presentation = when (mode) {
        "Floating" -> KeyboardPresentationMode.Floating()
        "Inline" -> KeyboardPresentationMode.Inline
        "Full" -> KeyboardPresentationMode.FullScreen()
        else -> KeyboardPresentationMode.BottomAnchored()
    }
    val posTheme = when (theme) {
        "Dark" -> PosKeyboardDefaults.darkTheme()
        "Gboard" -> PosKeyboardDefaults.gboardLightTheme()
        "GboardDark" -> PosKeyboardDefaults.gboardDarkTheme()
        "Contrast" -> PosKeyboardDefaults.highContrastTheme()
        else -> PosKeyboardDefaults.lightTheme()
    }
    PosKeyboardHost(controller = controller, presentationMode = presentation, theme = posTheme) {
        Column(
            (if (mode == "Inline") Modifier.fillMaxWidth() else Modifier.fillMaxSize())
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Bottom", "Floating", "Inline", "Full").forEach { m ->
                    FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) }, modifier = Modifier.testTag("mode_$m"))
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Light", "Dark", "Contrast", "Gboard", "GboardDark").forEach { t ->
                    FilterChip(selected = theme == t, onClick = { theme = t }, label = { Text(t) }, modifier = Modifier.testTag("theme_$t"))
                }
            }
            PosKeyboardField(
                rememberTextFieldState(),
                KeyboardType.NUMERIC,
                Modifier.fillMaxWidth().testTag(
                    "pg_pin"
                ),
                isMasked = true,
                placeholder = {
                    Text("PIN")
                }
            )
            PosKeyboardField(
                rememberTextFieldState(),
                KeyboardType.DECIMAL,
                Modifier.fillMaxWidth().testTag("pg_price"),
                decimalConfig = DecimalConfig(),
                placeholder = { Text("Price") }
            )
            PosKeyboardField(rememberTextFieldState(), KeyboardType.QWERTY, Modifier.fillMaxWidth().testTag("pg_note"), placeholder = {
                Text("Order note")
            })
            val sku = rememberTextFieldState()
            Material3SkuField(sku, Modifier.fillMaxWidth().testTag("pg_sku"))
            Button(
                onClick = { context.startActivity(Intent(context, XmlDemoActivity::class.java)) },
                modifier = Modifier.fillMaxWidth().testTag("open_xml_demo")
            ) { Text("Open XML (PosKeyboardView) demo") }
        }
    }
}
