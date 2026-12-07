// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface

/** Entry point of the sample POS app (7 real-world keyboard scenarios). */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface { SampleApp() }
            }
        }
    }
}
