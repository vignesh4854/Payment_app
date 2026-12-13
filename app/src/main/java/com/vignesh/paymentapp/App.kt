package com.vignesh.paymentapp

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

data class UpiApp(val label: String, val packageName: String)

private fun installedUpiApps(context: Context): List<UpiApp> {
    val pm = context.packageManager
    return pm.queryIntentActivities(Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay")), 0)
        .map { UpiApp(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}

private fun toast(context: Context, text: String) =
    Toast.makeText(context, text, Toast.LENGTH_LONG).show()

@Composable
fun App(store: Store, razorpayResult: String, onRazorpayPay: (String, String) -> Unit) {
    val context = LocalContext.current
    var screen by rememberSaveable { mutableStateOf("home") }
    var scanned by rememberSaveable { mutableStateOf<String?>(null) }
    var amount by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf(store.payee.note) }
    var resultId by rememberSaveable { mutableStateOf<String?>(null) }
    var lastApp by rememberSaveable { mutableStateOf("") }
    var payee by remember { mutableStateOf(store.payee) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = store.openTxnId
        val txn = store.history().firstOrNull { it.id == id }
        if (txn != null) {
            val data = result.data
            val parsed = Upi.parseResponse(data?.getStringExtra("response"))
            // A cancelled result with no data is not a proven failure.
            val status = if (result.resultCode != Activity.RESULT_OK && data == null) {
                Status.UNKNOWN
            } else parsed.status
            store.save(txn.copy(status = status, reference = parsed.reference))
            store.openTxnId = null
            resultId = txn.id
            screen = "result"
        }
    }

    // Who is being paid: the scanned QR if there is one, otherwise the saved payee.
    val qr = scanned?.let { Upi.parseLink(it) }
    val targetVpa = qr?.get("pa") ?: payee.vpa
    val targetName = qr?.let { it["pn"]?.ifBlank { null } ?: it["pa"] } ?: payee.name

    fun pay(app: UpiApp) {
        val value = Upi.formatAmount(qr?.get("am")?.ifBlank { null } ?: amount) ?: return
        val now = System.currentTimeMillis()
        val id = "PA$now"
        val link = scanned?.let { Upi.withAmount(it, value) }
            ?: Upi.build(payee.vpa, payee.name, value, note, payee.merchantCode, id)
        store.save(Txn(id, now, targetVpa, targetName, value, Status.UNKNOWN))
        store.openTxnId = id
        lastApp = app.packageName
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link))
            // An empty package name means "let Android show its own chooser".
            launcher.launch(
                if (app.packageName.isEmpty()) Intent.createChooser(intent, "Pay using")
                else intent.setPackage(app.packageName)
            )
        } catch (e: ActivityNotFoundException) {
            store.openTxnId = null
            toast(context, "Could not open ${app.label}")
        }
    }

    fun scan() {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
        GmsBarcodeScanning.getClient(context, options).startScan()
            .addOnSuccessListener { code ->
                val link = code.rawValue.orEmpty()
                val data = Upi.parseLink(link)
                if (data == null) toast(context, "This is not a UPI QR code")
                else {
                    scanned = link
                    amount = data["am"].orEmpty()
                    note = data["tn"].orEmpty()
                }
            }
            .addOnFailureListener {
                toast(context, "Scanner is not ready. Check internet and Google Play services, then retry.")
            }
    }

    fun reset() {
        scanned = null
        amount = ""
        note = payee.note
        screen = "home"
    }

    /** For payees that UPI apps refuse through a link: pay by ID inside the app. */
    fun copyAndOpen(vpa: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("UPI ID", vpa))
        val open = context.packageManager.getLaunchIntentForPackage(lastApp)
        toast(context, "UPI ID copied. Paste it under 'Pay UPI ID'.")
        if (open != null) context.startActivity(open)
    }

    BackHandler(enabled = screen != "home") { reset() }

    when (screen) {
        "settings" -> SettingsScreen(payee, onBack = { reset() }) {
            store.payee = it
            payee = it
            scanned = null
            note = it.note
            screen = "home"
        }
        "razorpay" -> RazorpayScreen(
            savedKey = store.razorpayKey,
            result = razorpayResult,
            onBack = { reset() },
            onPay = { key, value ->
                store.razorpayKey = key
                onRazorpayPay(key, value)
            }
        )
        "history" -> HistoryScreen(store.history(), onBack = { reset() })
        "result" -> ResultScreen(
            txn = store.history().firstOrNull { it.id == resultId },
            onCopyAndOpen = { copyAndOpen(it) },
            onDone = { reset() }
        )
        else -> HomeScreen(
            name = targetName,
            vpa = targetVpa,
            ready = qr != null || payee.isSet,
            fromQr = qr != null,
            amount = amount,
            amountLocked = !qr?.get("am").isNullOrBlank(),
            note = note,
            onAmount = { amount = it },
            onNote = { note = it },
            apps = { installedUpiApps(context) },
            onPay = { pay(it) },
            onScan = { scan() },
            onClearQr = { reset() },
            onSettings = { screen = "settings" },
            onHistory = { screen = "history" },
            onRazorpay = { screen = "razorpay" }
        )
    }
}
