# Cuotas: cash or installments, and what you still owe each month

An Android app for the question every purchase in Argentina comes with: *"¿contado o en cuotas?"*. Write the cash
price (or the cash discount), the installments and the monthly inflation you expect, and it says which way is cheaper
in today's money, by how much, and above what monthly inflation the installments win. Then keep the purchases you
are paying in installments and see what each month brings: this month, next month, the coming months, and what is
left to pay.

- **Compare:** cash price or "% off paying cash"; each installment or the total; the first installment today or with
  next month's card statement. The result shows the installments' value today, the surcharge over cash and the
  break-even monthly rate.
- **My installments:** each purchase says which installment you're on ("Cuota 3 de 6 este mes") and how many are left.
  Delete with Undo, remove the finished ones, save a backup file and restore it.
- Works offline. No account, no ads, nothing sent anywhere (only "Send feedback", when you send it).
- Spanish (Argentina) and English, in the device's own number style ("$ 150.000", "2,5 %").

## Why this app
1. In Argentina almost every purchase offers both "X cuotas sin interés" and a cash discount, and the right choice
   flips with inflation: people do this sum in their heads every week, at the shop counter.
2. The answer needs present value (each installment is worth less as prices rise), which a phone calculator can't do
   quickly; the existing calculators are web pages full of ads or bank apps that want an account.
3. Card statements mix many purchases in installments; knowing what next month already owes is the other half of
   the same decision.
4. It is pure arithmetic on the phone: no server, no data from anyone, so it works offline and costs nothing to run.
5. Small and finished: easy to keep up to date, and useful to anyone with a credit card, not only one niche.

## Build
- `cd app && ./gradlew :android:testDebugUnitTest :android:assembleDebug`

## Problems or ideas

In the app: Send feedback (in the menu). If the app doesn't open at all, open an issue at
https://github.com/kleiders3010/cuotas/issues or email hello@jurisgames.com.

## Privacy
[apps.jurisgames.com/privacy](https://apps.jurisgames.com/privacy/)

## License
Apache-2.0. Uses AndroidX and Jetpack Compose (Apache-2.0).
