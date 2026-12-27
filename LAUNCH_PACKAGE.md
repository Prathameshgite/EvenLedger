# Launch & Distribution Package — EvenLedger (₹0 Cost, India / INR Focus)

---

## 1. Signed Release Build Instructions (`.apk` & `.aab`)

> **Security Rule:** Never store keystores or passwords inside the Git repository. Keep `.jks` files in a separate backed-up folder (e.g., `%USERPROFILE%\keystores\`) and store passwords in an encrypted password manager.

### Step 1: Generate a Release Keystore (Once)
Run in PowerShell outside the project directory:
```powershell
New-Item -ItemType Directory -Force -Path "$env:USERPROFILE\keystores" | Out-Null
& "C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot\bin\keytool.exe" -genkeypair -v `
  -keystore "$env:USERPROFILE\keystores\evenledger-release.jks" `
  -alias evenledger-release `
  -keyalg RSA -keysize 2048 -validity 10000
```

### Step 2: Build the Signed Release `.apk` (for GitHub Releases & Samsung Galaxy Store)
```powershell
Set-Location "C:\Users\prath\.gemini\antigravity\scratch\EvenLedger"
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot"
$env:ANDROID_HOME = "D:\Android\Sdk"
$env:GRADLE_USER_HOME = "D:\.gradle"

$pw = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
    [Runtime.InteropServices.Marshal]::SecureStringToBSTR(
        (Read-Host "Enter keystore password" -AsSecureString)
    )
)

.\gradlew.bat assembleRelease --no-daemon "-Pandroid.injected.signing.store.file=$env:USERPROFILE\keystores\evenledger-release.jks" "-Pandroid.injected.signing.store.password=$pw" "-Pandroid.injected.signing.key.alias=evenledger-release" "-Pandroid.injected.signing.key.password=$pw"

Remove-Variable pw
```
Signed `.apk` output:
`app\build\outputs\apk\release\app-release.apk`

*(If you ever choose to publish on Google Play later, run `.\gradlew.bat bundleRelease` with the same signing flags to output `app\build\outputs\bundle\release\app-release.aab`.)*

---

## 2. Store Listing Copy & Creative Asset Plan

### Store Title (28 / 30 characters)
`EvenLedger: Expense Splitter`

### Short Description (73 / 80 characters)
`Split trip & flat bills offline in ₹. Zero permissions, zero ads, 100% free.`

### Full Description
```
Split shared expenses fairly — 100% free, completely offline, built with INR (₹) & 25+ currencies, zero account sign-ups, zero ads, and zero permissions.

Whether you are planning a Goa weekend trip with friends, sharing a Bengaluru or Mumbai flat with roommates, splitting dinner tabs, or organizing group events, EvenLedger keeps every balance crystal clear in a luminous frosted-glass interface right on your device.

WHY EVENLEDGER
• 100% Free Forever: Unlimited groups, unlimited expenses, unlimited PDF reports, and unlimited receipt photos with zero paywalls.
• Zero Permissions & 100% Offline: Requests no internet, contacts, camera, location, or storage permissions. No login, no cloud servers, and no trackers.
• Smart Debt Simplification: Automatically minimizes the number of UPI or cash transfers needed to settle everyone up—or toggle to view direct pairwise debts anytime.

5 FLEXIBLE SPLIT MODES
• Equal Split: Divide evenly with exact paisa/cent-accurate remainder handling.
• Exact Amounts: Enter the exact amount each person owes.
• Percentages: Split by custom percentages totaling 100%.
• Shares / Weights: Split proportionally (e.g., 2x for couples, 1x for singles).
• Itemized Receipt Split: Assign individual dishes or items to specific people and distribute tax & tip proportionally.

BUILT FOR TRIPS & REAL LIFE
• India-Ready + Multi-Currency FX: Defaults to INR (₹) with Indian lakh/crore numbering (₹1,25,000.00), plus editable offline exchange rates saved per group.
• Multi-Payer Expenses: Support bills paid by two or more people at once.
• Receipt Photo Attachments: Attach receipt photos via the privacy-preserving Android Photo Picker (zero storage permissions required).
• Spending Insights: Visual category breakdown donut chart and per-member paid vs. fair share comparison bars.
• Open Exports & Backups: Share WhatsApp-ready text summaries, printable multi-page PDF Settlement Reports, CSV spreadsheets, and portable JSON backups.
```

### Category & Tags
- **Category:** Finance (or Tools / Travel & Local)
- **Tags:** Expense Splitter, Split Bills India, Group Expenses, Offline Utility, Frosted Glass UI

### Store Graphics & Screenshots (Ready in `docs/`)
- **App Icon (`512×512` PNG):** `docs/store/ic_play_store_512x512.png`
- **Feature Graphic (`1024×500` PNG):** `docs/store/feature_graphic_1024x500.png`
- **Phone Screenshots (`docs/screenshots/phone/`):** `01_empty_light.png` through `09_rotated_dark.png`
- **Foldable Screenshots (`docs/screenshots/foldable/`):** Two-pane Master-Detail + Portrait NavigationRail captures
- **Tablet Screenshots (`docs/screenshots/tablet/`):** Adaptive NavigationRail + two-pane ledger captures

---

## 3. Privacy Policy & Store Data Safety Answers

### Privacy Policy Hosting (`₹0` via GitHub Pages)
1. Replace `support@evenledger.app` in `PRIVACY_POLICY.md` and `docs/privacy-policy/index.html` with your email.
2. Push your repository to GitHub and enable **Settings → Pages → Deploy from branch (`master`) → `/docs`**.
3. Your live HTTPS URL is `https://<your-github-username>.github.io/<repo-name>/privacy-policy/`.

### Store Data Safety Answers (Samsung Galaxy Store / Optional Play Console)
Because Google Play Billing and all third-party SDKs are removed, `AndroidManifest.xml` declares **zero** network or user permissions:
- **Does your app collect or share any user data?** **No — zero data collected, zero data shared.**
- **Does the app transmit data off-device?** **No — zero network permissions (`INTERNET` not declared).**
- **Data deletion note:** All ledger records live purely on-device; users can delete items/groups in-app or uninstall to clear all app data.

---

## 4. ₹0 Distribution Strategy & 30-Day Launch Plan

### Free Distribution Channels (₹0 Registration Cost)
1. **GitHub Releases (`₹0`):** Upload your signed `app-release.apk` with screenshots, release notes, and SHA-256 checksum; link cleanly with Obtainium for effortless updates.
2. **Samsung Galaxy Store (`₹0`):** Register for a free Samsung Seller Portal account (no registration or annual fee; no Commercial Seller IAP paperwork needed since the app is 100% free) and upload the signed `.apk` + `docs/store/` graphics.
3. **Optional Bonus (`₹0`):** Submit to **PhonePe Appstore** (`₹0` listing) and **F-Droid / IzzyOnDroid** (if open-sourced under MIT/GPL) for high-trust organic privacy installs.

### 30-Day Launch Plan (Zero Spam / Zero Fake Reviews)
- **Days 1–7 (Packaging & Store Submission):** Enable GitHub Pages for `docs/privacy-policy/`, publish `v1.0.0` GitHub Release with signed `app-release.apk`, and submit to **Samsung Galaxy Store**.
- **Days 8–14 (High-Intent Communities):** Post genuine demos showing the iOS frosted-glass UI, animated launch reveal, and zero-permission offline privacy on `r/IndianDevelopers`, `r/androidapps`, `r/fossdroid` (if open-sourced), `r/privacy`, and `r/SideProject`.
- **Days 15–22 (WhatsApp Viral Loop & Technical Post):** Share a short write-up on Dev.to / Hashnode (*"Building an Offline Frosted-Glass INR Bill Splitter with Literally Zero Android Permissions"*); every trip summary shared into WhatsApp ends with `— EvenLedger Summary`.
- **Days 23–30 (Feedback & `v1.0.1` Polish):** Triage real user GitHub Issues / Galaxy Store reviews and ship a fast polish release.

---

## 5. Closed-Testing Plan (Only Needed If Later Submitting to Google Play)
If you later decide to pay the `$25` (`~₹2,125`) Google Play registration fee on a personal developer account created after Nov 13, 2023:
1. Upload a signed `app-release.aab` to **Play Console → Testing → Closed testing**.
2. Recruit **16–20 real testers** (buffered above 12) so **at least 12 remain opted-in for 14 consecutive days**, test *Goa Weekend Trip* + itemized splits + PDF export, ship 1 polish release around Day 9, then apply for Production.

---

## 6. Cost & Adoption Scenarios (100% Free Release Model)

> **Note:** With in-app payments removed, direct app revenue is **₹0** (`₹0` upfront cost as well). Below are illustrative Year-1 organic adoption estimates across `₹0`-fee Android channels (**no guarantees**):

- **Fixed Developer Outlay:** **`₹0`** (GitHub Releases, GitHub Pages, and Samsung Galaxy Store free app registration cost ₹0).
- **Server / Infra Running Cost:** **`₹0 / month`** (100% offline).

| Metric | Conservative | Expected | Optimistic |
| :--- | :---: | :---: | :---: |
| **Year-1 Direct & Galaxy Store Installs** | `1,500` | `8,000` | `30,000` |
| **Direct Monetary Revenue (100% Free App)** | `₹0` | `₹0` | `₹0` |
| **Hosting & Infra Cost** | `₹0` | `₹0` | `₹0` |
