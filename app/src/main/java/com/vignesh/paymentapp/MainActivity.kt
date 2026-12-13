package com.vignesh.paymentapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener

class MainActivity : ComponentActivity(), PaymentResultWithDataListener {
    private var razorpayResult by mutableStateOf("")

    override fun onPaymentSuccess(paymentId: String?, data: PaymentData?) {
        razorpayResult = "Test payment successful\nPayment ID: ${paymentId.orEmpty()}"
    }

    override fun onPaymentError(code: Int, response: String?, data: PaymentData?) {
        razorpayResult = "Test payment not completed (code $code)\n${response.orEmpty()}"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = Store(applicationContext)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF1A56DB))) {
                App(store, razorpayResult) { key, amount ->
                    razorpayResult = ""
                    try {
                        openRazorpay(this, key, amount)
                    } catch (e: Exception) {
                        razorpayResult = "Could not open Razorpay: ${e.message}"
                    }
                }
            }
        }
    }
}
