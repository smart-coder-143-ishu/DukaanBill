# DukaanBill

Small shops ke liye modern Android billing app (Kotlin + Jetpack Compose + Room). Offline chalta hai.

## Features

- Shop setup (naam, GSTIN, address, state)
- Dashboard: aaj ki sale, pending udhaar, low-stock items, recent bills
- Billing: item search ya barcode scan, cart, discount, Cash/UPI/Card
- GST: GST-inclusive price, CGST+SGST (same state) ya IGST (dusra state)
- Items & stock: add/edit/delete, barcode scan se add, bill par stock auto-kam
- Khata: customer ke udhaar ka hisaab aur "paisa mila" entry
- Bill history
- Modern Material 3 UI, dark mode

## Tech

- Kotlin, Jetpack Compose, Material 3
- Room (local database), MVVM
- CameraX + ML Kit (barcode scanning)
- Min SDK 24

## Project structure

```
app/src/main/java/com/dukaanbill/app/
  MainActivity.kt        Navigation aur bottom bar
  data/                  Room entities, DAOs, database
  domain/GstCalculator   GST calculation
  ui/                    Theme, components, screens, scanner, ViewModel
```

## APK kaise banayein (GitHub Actions)

1. Repository mein `DukaanBill_Starter_Project.zip` upload karein (extract na karein).
2. `.github/workflows/build-apk.yml` file banayein.
3. Actions tab > Build Android APK > Run workflow.
4. Build ke baad Artifacts se `DukaanBill-debug-apk` download karein.

## Android Studio mein chalana

1. ZIP extract karke `DukaanBill` folder open karein.
2. `gradle.properties` mein `android.useAndroidX=true` rakhein.
3. Gradle sync karke Run dabayein.

## Abhi nahi hai

- PDF invoice aur WhatsApp share
- Thermal printer, UPI QR
- Reports aur charts
- Hindi language
- Play Billing subscription, backup

## Dhyan dein

GST ka hisaab asli dukaan mein use karne se pehle kisi CA se match karwa lein.
