# Payment App

Android app that pays through the UPI apps already on your phone, using a UPI intent.

## Use
1. Open **Settings** and enter the payee UPI ID and name (merchant code only for merchant IDs).
2. Enter an amount, tap **Pay**, pick a UPI app and finish with your UPI PIN there.
3. Or tap **Scan any UPI QR**.

## Razorpay (test mode)
Tap **Razorpay (test mode)**, enter your test Key ID (`rzp_test_...`) and an amount. Live keys are refused.
A real integration must create an order and verify the payment signature on a server.

## How UPI intent works
The app builds a link and asks Android to open it in a UPI app:

    upi://pay?pa=<upi id>&pn=<name>&am=10.00&cu=INR

| Field | Meaning |
|---|---|
| pa | payee UPI ID |
| pn | payee name |
| am | amount |
| cu | currency (INR) |
| tn | note |
| mc | merchant category code (merchants) |
| tr | your order reference (merchants) |

The UPI app handles the bank account and PIN, then returns a string such as
`txnId=..&Status=SUCCESS&ApprovalRefNo=..`. This app never sees your PIN or bank details.

To reuse it in your own app, copy `app/src/main/java/com/vignesh/paymentapp/Upi.kt`,
add the `<queries>` block from the manifest, and see `pay()` in `App.kt`.

## Limits
* The returned status can be wrong or faked. A real business must confirm each payment
  on its server through a payment gateway or bank API.
* UPI apps may refuse intent payments to personal UPI IDs. Use a merchant UPI ID for reliable results.

## Build
Every push to `main` runs GitHub Actions and uploads `PaymentApp.apk` as an artifact.
The latest APK is also on the `apk` branch.
