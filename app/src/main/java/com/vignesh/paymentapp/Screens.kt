package com.vignesh.paymentapp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Page(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(title) },
            navigationIcon = {
                if (onBack != null) IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                }
            },
            actions = { actions() }
        )
    }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().imePadding()
                .verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    name: String, vpa: String, ready: Boolean, fromQr: Boolean,
    amount: String, amountLocked: Boolean, note: String,
    onAmount: (String) -> Unit, onNote: (String) -> Unit,
    apps: () -> List<UpiApp>, onPay: (UpiApp) -> Unit,
    onScan: () -> Unit, onClearQr: () -> Unit,
    onSettings: () -> Unit, onHistory: () -> Unit, onRazorpay: () -> Unit
) {
    var choices by remember { mutableStateOf<List<UpiApp>?>(null) }
    val valid = Upi.formatAmount(amount)

    Page("Payment App", actions = {
        IconButton(onClick = onHistory) { Icon(Icons.Filled.DateRange, "History") }
        IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, "Settings") }
    }) {
        OutlinedButton(onClick = onScan, Modifier.fillMaxWidth()) { Text("Scan any UPI QR") }
        OutlinedButton(onClick = onRazorpay, Modifier.fillMaxWidth()) { Text("Razorpay (test mode)") }

        if (!ready) {
            Text("Add the UPI ID you want to pay in Settings, or scan a QR.",
                textAlign = TextAlign.Center)
            Button(onClick = onSettings) { Text("Open Settings") }
            return@Page
        }

        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (fromQr) "Paying (from QR)" else "Paying",
                        style = MaterialTheme.typography.labelMedium)
                    Text(name, style = MaterialTheme.typography.titleLarge)
                    Text(vpa)
                }
                if (fromQr) IconButton(onClick = onClearQr) { Icon(Icons.Filled.Close, "Clear QR") }
            }
        }

        OutlinedTextField(
            value = amount,
            onValueChange = { if (Regex("^\\d{0,6}(\\.\\d{0,2})?$").matches(it)) onAmount(it) },
            label = { Text("Amount") },
            prefix = { Text("₹ ") },
            textStyle = MaterialTheme.typography.displaySmall,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            readOnly = amountLocked,
            singleLine = true,
            isError = amount.isNotEmpty() && valid == null,
            supportingText = { Text("₹1 to ₹1,00,000") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = note, onValueChange = { onNote(it.take(50)) },
            label = { Text("Note (optional)") }, readOnly = fromQr, singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { choices = apps() }, enabled = valid != null,
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) { Text(if (valid != null) "Pay ₹$valid" else "Pay") }
    }

    val list = choices
    if (list != null) {
        ModalBottomSheet(onDismissRequest = { choices = null }) {
            Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
                Text("Pay using", Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.titleMedium)
                if (list.isEmpty()) {
                    Text("No UPI app found. Install and set up GPay, PhonePe, Paytm or BHIM.",
                        Modifier.padding(20.dp))
                }
                list.forEach { app ->
                    ListItem(
                        headlineContent = { Text(app.label) },
                        modifier = Modifier.clickable { choices = null; onPay(app) }
                    )
                }
                ListItem(
                    headlineContent = { Text("Other UPI app") },
                    supportingContent = { Text("Choose from Android's app list") },
                    modifier = Modifier.clickable { choices = null; onPay(UpiApp("Other UPI app", "")) }
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun SettingsScreen(current: Payee, onBack: () -> Unit, onSave: (Payee) -> Unit) {
    var vpa by rememberSaveable { mutableStateOf(current.vpa) }
    var name by rememberSaveable { mutableStateOf(current.name) }
    var mc by rememberSaveable { mutableStateOf(current.merchantCode) }
    var note by rememberSaveable { mutableStateOf(current.note) }
    val mcValid = mc.isEmpty() || mc.length == 4
    val canSave = Upi.isValidVpa(vpa) && name.isNotBlank() && mcValid

    Page("Payment details", onBack = onBack) {
        OutlinedTextField(vpa, { vpa = it.trim() }, label = { Text("Payee UPI ID") },
            supportingText = { Text("Example: name@okaxis") },
            isError = vpa.isNotEmpty() && !Upi.isValidVpa(vpa),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(name, { name = it.take(50) }, label = { Text("Payee name") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(mc, { mc = it.filter(Char::isDigit).take(4) },
            label = { Text("Merchant code (optional)") },
            supportingText = { Text("4 digits. Only for a merchant UPI ID; leave empty for a personal one.") },
            isError = !mcValid,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(note, { note = it.take(50) }, label = { Text("Default note (optional)") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(onClick = { onSave(Payee(vpa, name.trim(), mc, note.trim())) }, enabled = canSave,
            modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Save") }
    }
}

@Composable
fun RazorpayScreen(savedKey: String, result: String, onBack: () -> Unit, onPay: (String, String) -> Unit) {
    var key by rememberSaveable { mutableStateOf(savedKey) }
    var amount by rememberSaveable { mutableStateOf("1") }
    val value = Upi.formatAmount(amount)

    Page("Razorpay test", onBack = onBack) {
        Text("Test mode only. No real money moves.", textAlign = TextAlign.Center)
        OutlinedTextField(key, { key = it.trim() }, label = { Text("Test Key ID") },
            supportingText = { Text("Starts with rzp_test_. Never enter the key secret.") },
            isError = key.isNotEmpty() && !isRazorpayTestKey(key),
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(amount,
            { if (Regex("^\\d{0,6}(\\.\\d{0,2})?$").matches(it)) amount = it },
            label = { Text("Amount") }, prefix = { Text("₹ ") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(onClick = { onPay(key, value!!) }, enabled = value != null && isRazorpayTestKey(key),
            modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Pay with Razorpay") }
        if (result.isNotEmpty()) Text(result, textAlign = TextAlign.Center)
    }
}

private fun colorOf(status: Status) = when (status) {
    Status.SUCCESS -> Color(0xFF15803D)
    Status.FAILED -> Color(0xFFB91C1C)
    else -> Color(0xFFB45309)
}

private fun date(time: Long) =
    SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()).format(Date(time))

@Composable
fun ResultScreen(txn: Txn?, onCopyAndOpen: (String) -> Unit, onDone: () -> Unit) {
    Page("Payment status") {
        if (txn != null) {
            Spacer(Modifier.height(24.dp))
            val icon = when (txn.status) {
                Status.SUCCESS -> Icons.Filled.CheckCircle
                Status.FAILED -> Icons.Filled.Warning
                else -> Icons.Filled.Info
            }
            Icon(icon, null, Modifier.size(88.dp), tint = colorOf(txn.status))
            Text(txn.status.title, style = MaterialTheme.typography.headlineSmall)
            Text("₹${txn.amount}", style = MaterialTheme.typography.displaySmall)
            Text("${txn.name}\n${txn.vpa}\n${date(txn.time)}", textAlign = TextAlign.Center)
            if (txn.reference.isNotBlank()) Text("UPI reference: ${txn.reference}")
            Text(
                if (txn.status == Status.SUCCESS)
                    "Reported by your UPI app. Confirm the money in your bank before relying on it."
                else
                    "Check your UPI app or bank before paying again, to avoid paying twice.",
                textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall
            )
            if (txn.status == Status.FAILED || txn.status == Status.UNKNOWN) {
                HorizontalDivider()
                Text("If your UPI app refused the payment, it may not allow app-launched payments to this ID. " +
                    "Once you are sure no money was taken, pay by ID inside the app.",
                    textAlign = TextAlign.Center)
                OutlinedButton(onClick = { onCopyAndOpen(txn.vpa) }) { Text("Copy UPI ID and open app") }
            }
        }
        Button(onClick = onDone, Modifier.fillMaxWidth()) { Text("Done") }
    }
}

@Composable
fun HistoryScreen(items: List<Txn>, onBack: () -> Unit) {
    Page("History", onBack = onBack) {
        if (items.isEmpty()) Text("No payments yet.")
        items.forEach { txn ->
            ListItem(
                headlineContent = { Text(txn.name) },
                supportingContent = { Text("${date(txn.time)}\n${txn.status.title}", color = colorOf(txn.status)) },
                trailingContent = { Text("₹${txn.amount}", style = MaterialTheme.typography.titleMedium) }
            )
            HorizontalDivider()
        }
    }
}
