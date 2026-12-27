# EvenLedger

![EvenLedger Banner](docs/store/feature_graphic_1024x500.png)

**100% free, offline-first shared expense & trip bill splitter for Android** — built with Kotlin, Jetpack Compose, and Material 3, featuring an **iOS frosted-glass UI**, **INR (`₹`) first defaults** with Indian lakh/crore numbering, and **zero Android permissions**.

> No accounts • No ads • No tracking • No daily expense limits • No in-app payments

---

## Features

- **5 Flexible Split Modes:** Equal, Exact amounts, Percentages (`100%`), Shares/Weights (`2x`, `1x`), and **Itemized receipt splits** with proportional tax & tip and deterministic remainder allocation.
- **Exact Paisa / Cent Math:** All monetary calculations use integer minor units (`Long`) — zero floating-point rounding drift.
- **Smart Debt Simplification:** Automatically minimizes transfers needed to settle everyone up (with a toggle for direct pairwise debts) and records settled payments.
- **India (`₹` INR) Ready + 25+ Currencies:** Defaults to `INR` with Indian numbering (`₹1,25,000.00`), plus editable per-group offline exchange rates for foreign travel.
- **Multi-Payer Support:** Split bills paid by two or more people at once.
- **Visual Insights:** Category breakdown donut chart and per-member *Paid vs. Fair Share* comparison bars.
- **Unlimited Exports & Backups:** Share WhatsApp-ready text summaries, printable multi-page PDF Settlement Reports, RFC-4180 formula-safe CSV spreadsheets, and portable JSON backup/restore via Storage Access Framework.
- **Receipt Photo Attachments:** Attach local receipt images through the privacy-preserving Android Photo Picker (no storage or camera permissions required).
- **Liquid-Glass UI & Motion:** Finger-draggable floating bottom capsule synced 1:1 with **Groups ↔ Settings** swiping, matching sliding glass capsules on tabs and theme switcher, **Gaussian-blurred modal backdrops** behind high-opacity frosted cards, aurora parallax drift, and animated brand intro shimmer.
- **Daily Essentials (100% Offline):** Optional **Friend UPI Copy Helper** (1-tap Copy UPI ID & exact amount), **swipe right to duplicate / swipe left to delete with Undo**, **Quick Bill templates** for recurring flatmate bills, **trip/monthly budget progress bars** (emerald / amber / coral), and **pinned favorite groups**.
- **Seamless Upgrades & Zero Permissions:** Safe Room `1 → 2` migration and `v1/v2` JSON backup compatibility. Declares **no** `INTERNET`, `ACCESS_NETWORK_STATE`, camera, contacts, location, notification, or storage permissions.

---

## Screenshots

| Empty State (Light) | Home Hub (Light) | Expenses (Light) | Dark Mode |
| :---: | :---: | :---: | :---: |
| ![Empty](docs/screenshots/phone/01_empty_light.png) | ![Home](docs/screenshots/phone/02_home_light.png) | ![Expenses](docs/screenshots/phone/03_ledger_expenses_light.png) | ![Dark](docs/screenshots/phone/08_home_dark.png) |

| Balances (Light) | Charts & FX (Light) | Add Expense (Light) | Settings (Dark) |
| :---: | :---: | :---: | :---: |
| ![Balances](docs/screenshots/phone/04_balances_light.png) | ![Charts](docs/screenshots/phone/05_charts_fx_light.png) | ![Add Expense](docs/screenshots/phone/06_add_expense_light.png) | ![Settings](docs/screenshots/phone/07_settings_dark.png) |

| Foldable Dual-Pane (Light) | Tablet Dual-Pane (Light) | Blurred New Group (Dark) | UPI Copy Helper (Light) |
| :---: | :---: | :---: | :---: |
| ![Foldable](docs/screenshots/foldable/02_home_light.png) | ![Tablet](docs/screenshots/tablet/02_home_light.png) | ![New Group](docs/screenshots/phone/10_new_group_blur_dark.png) | ![UPI Copy](docs/screenshots/phone/11_settle_upi_blur_light.png) |

---

## Install (Free APK)

1. Download the signed **`app-release.apk`** from the **Releases** page on this repository.
2. Open it on your Android device (**Android 8.0 / API 26 or newer**; target **API 36**) and allow installation from your browser/files app if prompted.
3. Works completely offline right away — tap **Sample Trip** to explore *Goa Weekend Trip* & *Indiranagar Flat*, or create your own group.

---

## Build & Sign From Source

### Requirements
- JDK 21
- Android SDK (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)

### Run Unit Tests & Debug APK
```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug --no-daemon
```

### Generate a Release Keystore & Signed APK (Windows PowerShell)
*(Keep your `.jks` keystore and password outside the repo — `.gitignore` already excludes `*.jks`, `*.keystore`, `*.apk`, and `*.aab`.)*

```powershell
New-Item -ItemType Directory -Force -Path "$env:USERPROFILE\keystores" | Out-Null
keytool -genkeypair -v `
  -keystore "$env:USERPROFILE\keystores\evenledger-release.jks" `
  -alias evenledger-release `
  -keyalg RSA -keysize 2048 -validity 10000

$pw = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR((Read-Host "Enter keystore password" -AsSecureString)))

.\gradlew.bat assembleRelease --no-daemon "-Pandroid.injected.signing.store.file=$env:USERPROFILE\keystores\evenledger-release.jks" "-Pandroid.injected.signing.store.password=$pw" "-Pandroid.injected.signing.key.alias=evenledger-release" "-Pandroid.injected.signing.key.password=$pw"

Remove-Variable pw
```

Output signed APK: `app/build/outputs/apk/release/app-release.apk`

---

## Privacy

See [PRIVACY_POLICY.md](PRIVACY_POLICY.md) (or host `docs/privacy-policy/index.html` via **GitHub Pages → `/docs`**). EvenLedger stores all data strictly on-device and collects zero data.

## Tech Stack

- Kotlin · Jetpack Compose · Material 3 · MVVM
- Room + KSP · DataStore Preferences · Kotlin Coroutines & Serialization · Coil 3
- Native `PdfDocument` · CSV Exporter · JSON Backup/Restore

## License

Released under the [MIT License](LICENSE).
