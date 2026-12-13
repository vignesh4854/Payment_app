package com.vignesh.paymentapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Payee(val vpa: String = "", val name: String = "",
                 val merchantCode: String = "", val note: String = "") {
    val isSet get() = Upi.isValidVpa(vpa) && name.isNotBlank()
}

data class Txn(val id: String, val time: Long, val vpa: String, val name: String,
               val amount: String, val status: Status, val reference: String = "")

/** Settings and history, kept only on this phone. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("payment_app", Context.MODE_PRIVATE)

    var payee: Payee
        get() = Payee(
            prefs.getString("vpa", "")!!, prefs.getString("name", "")!!,
            prefs.getString("mc", "")!!, prefs.getString("note", "")!!
        )
        set(p) = prefs.edit().putString("vpa", p.vpa).putString("name", p.name)
            .putString("mc", p.merchantCode).putString("note", p.note).apply()

    /** The payment currently open in a UPI app; survives the app being killed. */
    var openTxnId: String?
        get() = prefs.getString("open", null)
        set(id) = prefs.edit().putString("open", id).apply()

    /** Razorpay test mode only. The key secret is never stored in the app. */
    var razorpayKey: String
        get() = prefs.getString("rzp_key", "")!!
        set(key) = prefs.edit().putString("rzp_key", key).apply()

    fun history(): List<Txn> {
        val array = JSONArray(prefs.getString("history", "[]"))
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            Txn(o.getString("id"), o.getLong("time"), o.getString("vpa"), o.getString("name"),
                o.getString("amount"), Status.valueOf(o.getString("status")), o.optString("ref"))
        }
    }

    fun save(txn: Txn) {
        val list = (listOf(txn) + history().filter { it.id != txn.id })
            .sortedByDescending { it.time }.take(100)
        val array = JSONArray()
        list.forEach {
            array.put(JSONObject().put("id", it.id).put("time", it.time).put("vpa", it.vpa)
                .put("name", it.name).put("amount", it.amount)
                .put("status", it.status.name).put("ref", it.reference))
        }
        prefs.edit().putString("history", array.toString()).apply()
    }
}
