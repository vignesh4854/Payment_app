package com.vignesh.paymentapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpiTest {
    @Test fun amounts() {
        assertEquals("10.00", Upi.formatAmount("10"))
        assertEquals("1.50", Upi.formatAmount("1.5"))
        assertNull(Upi.formatAmount("0.99"))
        assertNull(Upi.formatAmount("100000.01"))
        assertNull(Upi.formatAmount("1.234"))
        assertNull(Upi.formatAmount(""))
    }

    @Test fun personalLinkHasNoMerchantFields() {
        assertEquals("upi://pay?pa=a.b@okaxis&pn=A%20B%26C&am=5.00&cu=INR",
            Upi.build("a.b@okaxis", "A B&C", "5.00", "", "", "PA1"))
    }

    @Test fun merchantLinkHasCodeAndReference() {
        assertEquals("upi://pay?pa=shop@ybl&pn=Shop&mc=5411&tr=PA1&tn=Order%201&am=5.00&cu=INR",
            Upi.build("shop@ybl", "Shop", "5.00", "Order 1", "5411", "PA1"))
    }

    @Test fun qrAmountIsAddedOrKept() {
        assertEquals("upi://pay?pa=a1@ybl&sign=x+y&am=2.00&cu=INR",
            Upi.withAmount("upi://pay?pa=a1@ybl&sign=x+y", "2.00"))
        val fixed = "upi://pay?pa=a1@ybl&am=9.00"
        assertEquals(fixed, Upi.withAmount(fixed, "2.00"))
        assertNull(Upi.parseLink("https://example.com"))
    }

    @Test fun razorpayAcceptsTestKeysOnly() {
        assertEquals(true, isRazorpayTestKey("rzp_test_AbC123"))
        assertEquals(false, isRazorpayTestKey("rzp_live_AbC123"))
    }

    @Test fun responses() {
        val ok = Upi.parseResponse("txnId=T1&Status=Success&ApprovalRefNo=123")
        assertEquals(Status.SUCCESS, ok.status)
        assertEquals("123", ok.reference)
        assertEquals(Status.FAILED, Upi.parseResponse("Status=FAILURE").status)
        assertEquals(Status.PENDING, Upi.parseResponse("status=SUBMITTED").status)
        assertEquals(Status.UNKNOWN, Upi.parseResponse(null).status)
    }
}
