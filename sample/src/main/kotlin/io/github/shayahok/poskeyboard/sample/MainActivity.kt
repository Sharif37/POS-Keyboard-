// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.shayahok.poskeyboard.compose.ui.NumericKeyboard
import io.github.shayahok.poskeyboard.core.event.PosKeyEvent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var value by remember { mutableStateOf("") }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = "PIN / Qty: $value",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        NumericKeyboard(
                            modifier = Modifier.fillMaxWidth(),
                            onKeyEvent = { event ->
                                when (event) {
                                    is PosKeyEvent.CharacterInput -> value += event.text
                                    is PosKeyEvent.Backspace -> {
                                        if (value.isNotEmpty()) value = value.dropLast(1)
                                    }
                                    is PosKeyEvent.Clear -> value = ""
                                    else -> Unit
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
