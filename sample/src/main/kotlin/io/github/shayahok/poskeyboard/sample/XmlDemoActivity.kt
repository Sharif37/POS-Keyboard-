// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.sample

import android.os.Bundle
import android.widget.EditText
import androidx.activity.ComponentActivity
import io.github.shayahok.poskeyboard.compose.ui.PosKeyboardView
import io.github.shayahok.poskeyboard.core.config.DecimalConfig
import io.github.shayahok.poskeyboard.core.model.KeyboardType

/** Legacy XML screen driving classic `EditText`s with [PosKeyboardView]. */
class XmlDemoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_xml_demo)
        val keyboard = findViewById<PosKeyboardView>(R.id.pos_keyboard)
        keyboard.attachTo(findViewById<EditText>(R.id.xml_quantity), KeyboardType.NUMERIC)
        keyboard.attachTo(findViewById<EditText>(R.id.xml_price), KeyboardType.DECIMAL, decimalConfig = DecimalConfig())
    }
}
