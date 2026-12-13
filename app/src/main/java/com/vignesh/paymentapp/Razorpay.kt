package com.vignesh.paymentapp

import android.app.Activity
import com.razorpay.Checkout
import org.json.JSONObject

private val TEST_KEY = Regex("^rzp_test_[A-Za-z0-9]+$")

/** Live keys are refused, so this screen can never take real money. */
fun isRazorpayTestKey(key: String) = TEST_KEY.matches(key)

/**
 * Opens Razorpay Standard Checkout. There is no order_id because the app has no server;
 * a real integration creates the order and verifies the signature on a server.
 */
fun openRazorpay(activity: Activity, key: String, amount: String) {
    require(isRazorpayTestKey(key))
    val options = JSONObject()
        .put("name", "Payment App")
        .put("description", "Test payment")
        .put("currency", "INR")
        .put("amount", amount.toBigDecimal().movePointRight(2).intValueExact()) // paise
    Checkout().apply { setKeyID(key) }.open(activity, options)
}
