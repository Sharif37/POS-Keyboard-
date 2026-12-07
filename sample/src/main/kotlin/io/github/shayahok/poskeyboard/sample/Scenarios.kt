// SPDX-License-Identifier: Apache-2.0
package io.github.shayahok.poskeyboard.sample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.shayahok.poskeyboard.compose.controller.rememberPosKeyboardController
import io.github.shayahok.poskeyboard.compose.input.PosKeyboardField
import io.github.shayahok.poskeyboard.compose.input.posKeyboardTarget
import io.github.shayahok.poskeyboard.compose.ui.PosKeyboardHost
import io.github.shayahok.poskeyboard.core.config.DecimalConfig
import io.github.shayahok.poskeyboard.core.config.InputConstraints
import io.github.shayahok.poskeyboard.core.event.PosKeyEvent
import io.github.shayahok.poskeyboard.core.layout.keyboardLayout
import io.github.shayahok.poskeyboard.core.model.KeyboardType

private val ScreenPadding = Modifier.fillMaxSize().padding(horizontal = 16.dp)

/** 1. Cashier login: masked numeric PIN. */
@Composable
fun LoginScenario() {
    val pin = rememberTextFieldState()
    var status by rememberSaveable { mutableStateOf("Enter PIN") }
    PosKeyboardHost {
        Column(ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PosKeyboardField(
                state = pin,
                keyboardType = KeyboardType.NUMERIC,
                isMasked = true,
                constraints = InputConstraints(maxLength = 6),
                modifier = Modifier.fillMaxWidth().testTag("pin_field"),
                placeholder = { Text("PIN") },
                onSubmit = { status = if (pin.text.length >= 4) "Welcome, cashier #${pin.text.length}" else "PIN too short" }
            )
            Text(status, modifier = Modifier.testTag("login_status"))
        }
    }
}

private data class Product(val sku: String, val name: String)

private val Catalog = listOf(
    Product("4006381333931", "Highlighter yellow"),
    Product("5449000000996", "Cola 330ml"),
    Product("8000500310427", "Hazelnut spread"),
    Product("POS-ITEM-000123456789012", "Gift basket"),
    Product("1001", "Apple juice"),
    Product("1002", "Banana bunch"),
    Product("1003", "Coffee beans 1kg")
)

/** 2. Product search: QWERTY field plus HID barcode scanner capture. */
@Composable
fun SearchScenario() {
    val query = rememberTextFieldState()
    var lastScan by rememberSaveable { mutableStateOf("none") }
    val text = query.text.toString()
    val results = Catalog.filter { it.name.contains(text, ignoreCase = true) || it.sku == text }
    PosKeyboardHost {
        Column(ScreenPadding, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PosKeyboardField(
                state = query,
                keyboardType = KeyboardType.QWERTY,
                modifier = Modifier.fillMaxWidth().testTag("search_field"),
                placeholder = { Text("Search or scan a barcode") },
                onHardwareScan = { code ->
                    lastScan = code
                    query.edit { replace(0, length, code) }
                }
            )
            Text("Last scan: $lastScan", modifier = Modifier.testTag("last_scan"))
            results.forEach { Text("${it.name}  (${it.sku})") }
            if (results.isEmpty()) Text("No match")
        }
    }
}

/** 3. Product quantity: numeric keypad. */
@Composable
fun QuantityScenario() {
    val qty = rememberTextFieldState("1")
    var cart by rememberSaveable { mutableStateOf("Cart is empty") }
    PosKeyboardHost {
        Column(ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Cola 330ml")
            PosKeyboardField(
                state = qty,
                keyboardType = KeyboardType.NUMERIC,
                constraints = InputConstraints(maxLength = 3),
                modifier = Modifier.fillMaxWidth().testTag("qty_field"),
                onSubmit = { cart = "Cart: ${qty.text.toString().ifEmpty { "0" }} x Cola 330ml" }
            )
            Button(onClick = {
                cart = "Cart: ${qty.text} x Cola 330ml"
            }, modifier = Modifier.testTag("add_to_cart")) { Text("Add to cart") }
            Text(cart, modifier = Modifier.testTag("cart_text"))
        }
    }
}

/** 4. Product price: decimal keypad with 2 decimal places. */
@Composable
fun PriceScenario() {
    val price = rememberTextFieldState()
    val value = price.text.toString().toBigDecimalOrNull()
    PosKeyboardHost {
        Column(ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PosKeyboardField(
                state = price,
                keyboardType = KeyboardType.DECIMAL,
                decimalConfig = DecimalConfig(maxDecimalPlaces = 2, maxIntegerDigits = 6),
                modifier = Modifier.fillMaxWidth().testTag("price_field"),
                placeholder = { Text("0.00") }
            )
            Text(
                text = if (value == null) "Total with 8% tax: -" else "Total with 8%% tax: %.2f".format(value.toDouble() * 1.08),
                modifier = Modifier.testTag("price_total")
            )
        }
    }
}

/** 5. Customer name and phone: QWERTY <-> Numeric switching driven by focus. */
@Composable
fun CustomerScenario() {
    val name = rememberTextFieldState()
    val phone = rememberTextFieldState()
    var saved by rememberSaveable { mutableStateOf("Not saved") }
    PosKeyboardHost {
        Column(ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PosKeyboardField(
                name,
                KeyboardType.QWERTY,
                Modifier.fillMaxWidth().testTag("name_field"),
                placeholder = { Text("Customer name") }
            )
            PosKeyboardField(
                phone,
                KeyboardType.NUMERIC,
                Modifier.fillMaxWidth().testTag("phone_field"),
                constraints = InputConstraints(maxLength = 15),
                placeholder = { Text("Phone") }
            )
            Button(onClick = {
                saved = "Saved: ${name.text} / ${phone.text}"
            }, modifier = Modifier.testTag("save_customer")) { Text("Save customer") }
            Text(saved, modifier = Modifier.testTag("customer_saved"))
        }
    }
}

/** Quick-tender layout built with the `keyboardLayout` DSL. */
val TenderLayout = keyboardLayout(id = "cash_tender") {
    page(id = "main") {
        row {
            key("1")
            key("2")
            key("3")
            customKey("exact", "EXACT", "EXACT_TENDER")
        }
        row {
            key("4")
            key("5")
            key("6")
            customKey("cash_10", "$10", "QUICK_CASH", "10")
        }
        row {
            key("7")
            key("8")
            key("9")
            customKey("cash_20", "$20", "QUICK_CASH", "20")
        }
        row {
            key(".")
            key("0")
            backspaceKey()
            submitKey("PAY")
        }
    }
}

const val CHECKOUT_TOTAL = 47.35

/** 6. Checkout amount with a quick-tender custom keyboard. */
@Composable
fun CheckoutScenario() {
    val tendered = rememberTextFieldState()
    var message by rememberSaveable { mutableStateOf("Amount due: %.2f".format(CHECKOUT_TOTAL)) }
    val controller = rememberPosKeyboardController()
    fun setAmount(v: String) = tendered.edit { replace(0, length, v) }
    PosKeyboardHost(
        controller = controller,
        onKeyEvent = { e ->
            if (e is PosKeyEvent.CustomAction) {
                when (e.actionId) {
                    "EXACT_TENDER" -> setAmount("%.2f".format(CHECKOUT_TOTAL))
                    "QUICK_CASH" -> setAmount(e.payload.orEmpty())
                }
            }
        }
    ) {
        Column(ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Total: %.2f".format(CHECKOUT_TOTAL))
            PosKeyboardField(
                state = tendered,
                keyboardType = KeyboardType.CUSTOM,
                customLayout = TenderLayout,
                decimalConfig = DecimalConfig(maxDecimalPlaces = 2),
                controller = controller,
                modifier = Modifier.fillMaxWidth().testTag("tender_field"),
                placeholder = { Text("Cash tendered") },
                onSubmit = {
                    val paid = tendered.text.toString().toDoubleOrNull() ?: 0.0
                    message =
                        if (paid >=
                            CHECKOUT_TOTAL
                        ) {
                            "Change due: %.2f".format(paid - CHECKOUT_TOTAL)
                        } else {
                            "Short by %.2f".format(CHECKOUT_TOTAL - paid)
                        }
                }
            )
            Text(message, modifier = Modifier.testTag("checkout_message"))
        }
    }
}

/** Helper showing the Material 3 interop path (`OutlinedTextField` + `posKeyboardTarget`). */
@Composable
internal fun Material3SkuField(state: TextFieldState, modifier: Modifier = Modifier) {
    OutlinedTextField(
        state = state,
        label = { Text("SKU (Material 3)") },
        modifier = modifier.posKeyboardTarget(state, KeyboardType.NUMERIC)
    )
}
