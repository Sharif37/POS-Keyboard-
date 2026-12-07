// SPDX-License-Identifier: Apache-2.0
package io.github.sharif37.poskeyboard.sample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** The seven real-world POS scenarios demonstrated by the sample. */
enum class Scenario(val title: String, val subtitle: String) {
    LOGIN("1. Cashier login", "Masked numeric PIN"),
    SEARCH("2. Product search", "QWERTY + barcode scanner test"),
    QUANTITY("3. Product quantity", "Numeric keypad"),
    PRICE("4. Product price", "Decimal keypad"),
    CUSTOMER("5. Customer name & phone", "QWERTY <-> Numeric switching"),
    CHECKOUT("6. Checkout amount", "Quick-tender custom layout"),
    PLAYGROUND("7. Checkout playground", "Positioning modes, themes, XML demo")
}

@Composable
fun SampleApp() {
    var current by rememberSaveable { mutableStateOf<String?>(null) }
    val scenario = current?.let { Scenario.valueOf(it) }
    if (scenario == null) {
        Home(onOpen = { current = it.name })
    } else {
        Column(Modifier.fillMaxSize().statusBarsPadding().testTag("scenario_${scenario.name}")) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { current = null }, modifier = Modifier.testTag("back")) { Text("< Back") }
                Text(scenario.title, style = MaterialTheme.typography.titleMedium)
            }
            when (scenario) {
                Scenario.LOGIN -> LoginScenario()
                Scenario.SEARCH -> SearchScenario()
                Scenario.QUANTITY -> QuantityScenario()
                Scenario.PRICE -> PriceScenario()
                Scenario.CUSTOMER -> CustomerScenario()
                Scenario.CHECKOUT -> CheckoutScenario()
                Scenario.PLAYGROUND -> PlaygroundScenario()
            }
        }
    }
}

@Composable
private fun Home(onOpen: (Scenario) -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("POSKeyBoard sample", style = MaterialTheme.typography.headlineMedium)
        Text("No system keyboard is ever shown in these scenarios.")
        Scenario.entries.forEach { s ->
            Card(Modifier.fillMaxWidth().testTag("home_${s.name}")) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.title, style = MaterialTheme.typography.titleMedium)
                        Text(s.subtitle, style = MaterialTheme.typography.bodyMedium)
                    }
                    Button(onClick = { onOpen(s) }, modifier = Modifier.testTag("open_${s.name}")) { Text("Open") }
                }
            }
        }
    }
}
