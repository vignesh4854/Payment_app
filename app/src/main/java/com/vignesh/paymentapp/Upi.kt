package com.vignesh.paymentapp

import java.math.BigDecimal
import java.math.RoundingMode
import java.net.URLDecoder
import java.net.URLEncoder

/** Pure UPI link logic (no Android classes, so it is unit tested on the JVM). */
object Upi {
    private val VPA = Regex("^[A-Za-z0-9._-]{2,}@[A-Za-z][A-Za-z0-9]+$")
    val MAX_AMOUNT: BigDecimal = BigDecimal("100000")

    fun isValidVpa(vpa: String) = VPA.matches(vpa.trim())

    /** Returns the amount with two decimals, or null if it is not payable. */
    fun formatAmount(text: String): String? {
        if (!Regex("^\\d+(\\.\\d{0,2})?$").matches(text.trim())) return null
        val value = BigDecimal(text.trim())
        if (value < BigDecimal.ONE || value > MAX_AMOUNT) return null
        return value.setScale(2, RoundingMode.UNNECESSARY).toPlainString()
    }

    private fun encode(value: String) =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20").replace("%40", "@")

    private fun decode(value: String) =
        try { URLDecoder.decode(value, "UTF-8") } catch (e: IllegalArgumentException) { value }

    fun build(vpa: String, name: String, amount: String, note: String,
              merchantCode: String, txnRef: String): String {
        val params = mutableListOf("pa" to vpa.trim(), "pn" to name.trim())
        // mc and tr are merchant-only fields; personal IDs are sent without them.
        if (merchantCode.isNotBlank()) {
            params += "mc" to merchantCode.trim()
            params += "tr" to txnRef
        }
        if (note.isNotBlank()) params += "tn" to note.trim()
        params += "am" to amount
        params += "cu" to "INR"
        return "upi://pay?" + params.joinToString("&") { "${it.first}=${encode(it.second)}" }
    }

    /** Decoded query parameters of a upi://pay link, or null if it is not one. */
    fun parseLink(link: String): Map<String, String>? {
        if (!link.startsWith("upi://pay?", ignoreCase = true)) return null
        val map = parsePairs(link.substringAfter('?'), lowerKeys = true)
        return if (isValidVpa(map["pa"].orEmpty())) map else null
    }

    /**
     * A scanned QR is passed on as it was (merchant and signature fields intact).
     * The amount is added only when the QR does not carry one.
     */
    fun withAmount(link: String, amount: String): String {
        if (!parseLink(link)?.get("am").isNullOrBlank()) return link
        val kept = link.substringAfter('?').split('&')
            .filter { it.isNotEmpty() && !it.substringBefore('=').equals("am", true) }
        val hasCurrency = kept.any { it.substringBefore('=').equals("cu", true) }
        val extra = listOf("am=$amount") + if (hasCurrency) emptyList() else listOf("cu=INR")
        return "upi://pay?" + (kept + extra).joinToString("&")
    }

    private fun parsePairs(text: String, lowerKeys: Boolean): Map<String, String> =
        text.split('&').mapNotNull {
            val i = it.indexOf('=')
            if (i <= 0) return@mapNotNull null
            val key = it.substring(0, i)
            (if (lowerKeys) key.lowercase() else key) to decode(it.substring(i + 1))
        }.toMap()

    data class Result(val status: Status, val reference: String)

    /** Reads the "response" string a UPI app hands back. It is not proof of payment. */
    fun parseResponse(response: String?): Result {
        val map = parsePairs(response.orEmpty(), lowerKeys = true)
        val status = when (map["status"]?.uppercase()) {
            "SUCCESS" -> Status.SUCCESS
            "FAILURE", "FAILED" -> Status.FAILED
            "SUBMITTED", "PENDING" -> Status.PENDING
            else -> Status.UNKNOWN
        }
        val reference = listOf("approvalrefno", "txnid")
            .mapNotNull { map[it] }
            .firstOrNull { it.isNotBlank() && !it.equals("null", true) && it != "undefined" }
        return Result(status, reference.orEmpty())
    }
}

enum class Status(val title: String) {
    SUCCESS("Payment successful"),
    PENDING("Payment pending"),
    FAILED("Payment failed"),
    UNKNOWN("Payment not confirmed")
}
