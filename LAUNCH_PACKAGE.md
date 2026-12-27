# Phase 4: Google Play Launch Package — EvenLedger (India / INR Focus)

---

## 1. Signed `.aab` Release Build Instructions

> **Security Rule:** Never store keystores or passwords inside the Git repository. Keep `.jks` files in a separate backed-up folder (e.g., `D:\Keys\` or `~/keystores/`) and add backups to an encrypted password manager.

### Step 1: Generate an Upload Keystore (Once)
Run in PowerShell / Terminal outside the project directory:
```powershell
New-Item -ItemType Directory -Force -Path "$env:USERPROFILE\keystores"
keytool -genkeypair -v `
  -keystore "$env:USERPROFILE\keystores\evenledger-upload.jks" `
  -alias evenledger-upload `
  -keyalg RSA -keysize 2048 -validity 10000
```

### Step 2: Build the Signed Release App Bundle (`.aab`)
Do **not** commit credentials. Pass signing properties via Gradle command-line flags (or an untracked `keystore.properties` already ignored by `.gitignore`):
```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot"
$env:ANDROID_HOME = "D:\Android\Sdk"
$env:GRADLE_USER_HOME = "D:\.gradle"

.\gradlew.bat bundleRelease `
  -Pandroid.injected.signing.store.file="$env:USERPROFILE\keystores\evenledger-upload.jks" `
  -Pandroid.injected.signing.store.password="<STORE_PASSWORD>" `
  -Pandroid.injected.signing.key.alias="evenledger-upload" `
  -Pandroid.injected.signing.key.password="<KEY_PASSWORD>"
```
Output bundle path:
`app\build\outputs\bundle\release\app-release.aab`

### Step 3: Enable Play App Signing & Configure SKU (India Primary Price)
1. In **Google Play Console -> App Integrity -> Play App Signing**, let Google manage the app signing key while using `evenledger-upload.jks` as your upload key.
2. In **Google Play Console -> Monetize -> In-app products**, create one-time product ID:
   - **Product ID:** `evenledger_pro_lifetime` (must match `ProEntitlementManager.PRO_SKU_ID`)
   - **India Price:** **`₹199 INR`** (tax-inclusive MRP on Google Play India, UPI / NetBanking / Card / Play Balance eligible; enable Google Play country-localized pricing for international travelers too).

---

## 2. Store Listing Copy & Creative Asset Plan

### Store Title (28 / 30 characters)
`EvenLedger: Expense Splitter`

### Short Description (73 / 80 characters)
`Split trip & roommate bills offline. No account, no ads, zero daily caps.`

### Full Description
```
Split shared expenses fairly — completely offline, built with INR (₹) & 25+ currencies, zero account sign-ups, zero ads, and no daily expense limits.

Whether you are planning a Goa weekend trip with friends, sharing a Bengaluru or Mumbai flat with roommates, splitting dinner tabs, or organizing group events, EvenLedger keeps every balance crystal clear right on your device.

WHY EVENLEDGER
• 100% Offline-First & Private: No login, no cloud account, no analytics trackers, and zero dangerous Android permissions.
• No Daily Limits: Log as many expenses as your trip needs.
• Smart Debt Simplification: Automatically minimizes the number of UPI or cash transfers needed to settle everyone up—or toggle to view direct pairwise debts anytime.

5 FLEXIBLE SPLIT MODES
• Equal Split: Divide evenly with exact paisa/cent-accurate remainder handling.
• Exact Amounts: Enter the exact amount each person owes.
• Percentages: Split by custom percentages totaling 100%.
• Shares / Weights: Split proportionally (e.g., 2x for couples, 1x for singles).
• Itemized Receipt Split: Assign individual dishes or items to specific people and distribute tax & tip proportionally.

BUILT FOR TRIPS & REAL LIFE
• India-Ready + Multi-Currency FX: Defaults to INR (₹) with Indian numbering (₹1,25,000.00), plus offline editable exchange rates saved per group for international travel.
• Multi-Payer Expenses: Support bills paid by two or more people at once.
• Receipt Photo Attachments: Attach receipt photos via the privacy-preserving Android Photo Picker (zero storage permissions required).
• Spending Insights: Visual category breakdown donut chart and per-member paid vs. fair share comparison bars.
• Open Exports & Backups: Export group ledgers as clean WhatsApp-ready text summaries, printable multi-page PDF Settlement Reports, CSV spreadsheets, and portable JSON full backups.

FAIR PRICING, ZERO SUBSCRIPTION FATIGUE
All core features—unlimited groups, unlimited expenses, all 5 split modes, debt simplification, CSV export, JSON backups, plus 3 free PDF reports and 5 receipt attachments—are free forever. An optional ₹199 one-time Pro purchase unlocks unlimited PDF reports and unlimited receipt archives.
```

### Category & Tags
- **Category:** Finance (or Tools / Travel & Local secondary fit; Finance best matches expense splitters)
- **Tags:** Expense Splitter, Split Bills India, Group Expenses, Trip Budget, Offline Utility

### Store Icon & Feature Graphic Plan
1. **Play Store Icon (`512×512 px`, 32-bit PNG, standard adaptive Play masking):**
   - Render the vector artwork from `ic_launcher_background.xml` + `ic_launcher_foreground.xml` (deep emerald `#0F3D33` background, crisp off-white `#F5FBF8` split-ledger glyph with emerald `#1D8A68` and terracotta `#E07A5F` balance bars).
2. **Feature Graphic (`1024×500 px`, 24-bit PNG or JPEG, zero transparency):**
   - Deep forest emerald `#0F3D33` gradient backdrop.
   - Left safe-zone headline: `"Split Trips & Flat Bills in ₹ Offline"` + `"No login • No ads • No daily limits"`.
   - Right side: crisp angled phone & tablet frames featuring `03_ledger_expenses_light.png` and `05_charts_fx_light.png`.

### Screenshot Plan (Phone, Foldable & Tablet)
Upload 6–8 localized 24-bit PNG screenshots per Play device bucket (using real captures from `docs/screenshots/`):
- **Phone (`1080×2400` captures in `docs/screenshots/phone/`):**
  1. `02_home_light.png` — *"Track trip & flatmate balances in ₹ at a glance"*
  2. `03_ledger_expenses_light.png` — *"INR & foreign currency expenses with zero daily caps"*
  3. `04_balances_light.png` — *"Simplify group debts into fewer UPI/cash transfers"*
  4. `05_charts_fx_light.png` — *"Category charts & offline exchange rates"*
  5. `06_add_expense_light.png` — *"5 split modes: Equal, Exact, %, Shares, Items"*
  6. `08_home_dark.png` — *"Crisp dark mode & Material You support"*
- **Foldable / Large Screen (`2208×1840` captures in `docs/screenshots/foldable/`):**
  - Showcase two-pane Master-Detail (`02_home_light.png`, `04_balances_light.png`, `05_charts_fx_light.png`, `06_add_expense_light.png`).
- **Tablet 7" & 10" (`2560×1600` captures in `docs/screenshots/tablet/`):**
  - Showcase adaptive NavigationRail + two-pane ledger (`02_home_light.png`, `05_charts_fx_light.png`, `06_add_expense_light.png`, `08_home_dark.png`).

---

## 3. Privacy Policy & Google Play Data Safety Answers

### Privacy Policy URL Hosting
Host `PRIVACY_POLICY.md` publicly (e.g., GitHub Pages at `https://<your-handle>.github.io/evenledger/privacy-policy`) and paste the live HTTPS URL in **Play Console -> App content -> Privacy policy**.

### Google Play Data Safety Questionnaire Answers
> **Important Technical Fact:** EvenLedger's own code collects **zero** user data and makes **zero** network requests. However, integrating `com.android.billingclient:billing-ktx:7.1.1` merges `INTERNET`, `ACCESS_NETWORK_STATE`, `com.android.vending.BILLING`, and `com.google.android.datatransport`. Play Console requires disclosing SDK-level transmissions.

- **Does your app collect or share any of the required user data types?** **Yes** *(strictly due to Google Play Billing SDK's transaction tokens and internal `datatransport` service telemetry; zero user ledger data leaves the device)*.
- **Is all of the user data collected by your app encrypted in transit?** **Yes** *(Google Play Billing and `datatransport` use HTTPS/TLS)*.
- **Do you provide a way for users to request that their data is deleted?** **No external account exists** (explain in Play Console notes: no developer account or server database exists; all ledger data is local on-device and users can delete groups/expenses in-app or uninstall). *Note: If you remove `billing-ktx` and release completely free without IAP, you can declare **"No data collected / No data shared"**.*
- **Data Types to Declare (while `billing-ktx` is included):**
  1. **Financial info -> Purchase history**
     - Collected: **Yes** | Shared: **No** | Ephemeral: No | Required/Optional: Optional (only if user purchases EvenLedger Pro) | Purpose: **App functionality** (unlocking and restoring `evenledger_pro_lifetime`).
  2. **App info and performance -> Diagnostics** *(Play Billing SDK `datatransport` service logs)*
     - Collected: **Yes** | Shared: **No** | Purpose: **Analytics / App functionality** (Google Play Billing stability diagnostics).
  3. **Device or other IDs** *(Play Services / Billing SDK installation identifiers if flagged by Play SDK Index)*
     - Collected: **Yes** | Shared: **No** | Purpose: **App functionality / Fraud prevention**.
- **All Other Data Categories** (Location, Personal info, Contacts, Photos/Videos, Files/Docs, Messages, Web browsing, App activity): **Not collected / Not shared**. *(Photo Picker photos and SAF files stay strictly on-device.)*

---

## 4. Pricing Model & 30-Day Marketing Plan (India Focus)

### Pricing Model
- **Model:** **Free Core + One-Time Lifetime IAP (`₹199 INR`)**, UPI / Google Play Billing compatible, with Play Console localized pricing optional for international users.
- **Why ₹199 One-Time Wins in India:** Indian users switching away from Splitwise overwhelmingly reject recurring ₹200–₹400/month subscriptions for a utility app, whereas a **₹199 one-time UPI-friendly unlock** (below the psychological ₹200 threshold) converts naturally once users love their trip/flatmate workflow.
- **Free vs. Pro Split:**
  - **Free Forever (No lock-in):** Unlimited groups, unlimited expenses, all 5 split modes, multi-currency FX rates, simplified & direct debts, WhatsApp/text summary sharing, CSV export, JSON backup/restore, plus 3 PDF reports and 5 receipt photo attachments.
  - **EvenLedger Pro (`₹199` one-time):** Unlimited multi-page PDF Settlement Reports + unlimited local receipt archives.

### 30-Day Launch Marketing Plan (Zero Fake Reviews / Zero Spam)
- **Days 1–7 (Pre-Launch & Play Store ASO):**
  - Publish Privacy Policy page and clean landing page (`GitHub Pages`) showcasing INR trip & flatshare screenshots for phone, foldable, and tablet.
  - Optimize India Play Store keywords (*expense splitter india, split bills no login, trip cost calculator INR, flatmate expense tracker offline*).
  - Share honest build story + short screen recording on `r/IndianDevelopers`, `r/SideProject`, and `r/androiddev` inviting early closed testers.
- **Days 8–14 (Launch Week — High-Intent Communities):**
  - Publish genuine launch posts (respecting community self-promotion rules) on `r/androidapps`, `r/india`, `r/solotravel`, and `r/privacy`: *"Built a 100% offline INR bill splitter after Splitwise's daily limit — no login, no ads, itemized splits, zero dangerous permissions."*
  - Launch on **Product Hunt** and **Hacker News (`Show HN`)** highlighting exact paisa-level integer math and zero-permission Photo Picker/SAF design.
- **Days 15–22 (Natural WhatsApp Viral Loop & Content):**
  - Leverage India's natural group-chat sharing: every settled trip summary pasted into WhatsApp ends with `— EvenLedger Summary`, driving organic searches from friends on the trip.
  - Publish 2 helpful walkthrough posts on Dev.to / Hashnode: *"Why offline bill splitters shouldn't ask for Contacts or Storage permissions"* and *"Simplifying group trip debts using exact integer math."*
- **Days 23–30 (Retention & Store Funnel Tuning):**
  - Monitor Play Console ANR/crash vitals and respond genuinely to early Play Store reviews; ship a fast v1.0.1 polish update incorporating real Indian travel/flatmate feedback.
  - Test Play Store Listing Experiment on screenshot #1 (Home INR Net Balance vs. Itemized Split) and evaluate promotional festive-travel timing (long weekends, Goa/Himachal holiday seasons).

---

## 5. Closed-Testing Plan (12+ Testers for 14 Consecutive Days)

Required for **personal Google Play developer accounts created on or after November 13, 2023** before Production access unlocks.

### Setup & Recruitment (Target: 16–20 Testers as Safety Buffer)
1. Upload the signed release `.aab` to **Play Console -> Testing -> Closed testing** (create a dedicated track, e.g., `Closed Beta v1.0`). *Do not use Internal Testing—it does not count toward the 14-day clock.*
2. Create a Google Group (e.g., `evenledger-beta@googlegroups.com`) or collect 16–20 Gmail addresses from friends, college/office peers, and genuine Android dev communities (`r/AndroidClosedTesting` / Indie India developer Discords — genuine mutual testing only, never paid bots or fake accounts).
3. Send every tester:
   - The Google Play **web opt-in URL** (`https://play.google.com/apps/testing/com.evenledger.app`).
   - Clear instructions: **Opt in -> Install from Play Store -> Open and actively test across multiple days -> Keep installed for all 14 consecutive days.**

### 14-Day Engagement Cadence (Google Checks Real Usage)
- **Days 1–3:** Verify at least 14+ testers show "Opted-in" in Play Console (buffer above 12 prevents one opt-out from resetting the 14-day clock). Ask testers to explore `Goa Weekend Trip` or create an `INR` group.
- **Days 4–7:** Ask testers to split a restaurant bill using **Items** (plus GST/service charge), test a multi-currency FX expense, and test Light/Dark themes + PDF/CSV export. Collect honest bug/UX notes via a Google Form.
- **Days 8–11:** Ship **one clean polish release** (`versionCode = 2`) addressing tester feedback—signals active iteration without resetting the 14-day timer.
- **Days 12–14:** Confirm **>= 12 testers stayed opted-in for 14 consecutive days**, then fill Play Console's **Apply for Production** questionnaire detailing real bugs found and improvements shipped.

---

## 6. Revenue Estimates (Year 1 — India / INR Projections)

> **Disclaimer:** These scenarios are illustrative planning models anchored to published indie utility conversion benchmarks (Phase 1 research: `1%–3%` median and `4%–6%+` top-decile one-time IAP conversion rates; `1.5%–3.5%` typical utility range). Actual installs and conversions depend heavily on Play Store ranking, reviews, retention, and marketing execution; there are **no guarantees**.

### Shared India / INR Model Assumptions
- **Play Store List Price (India):** **`₹199`** one-time (`evenledger_pro_lifetime`, tax-inclusive MRP).
- **Net Payout Per Conversion (India Billing Math):**
  - Gross Play Store ticket (incl. 18% GST): **`₹199.00`**
  - Pre-GST base price (`₹199 / 1.18`): **`₹168.64`**
  - Google Play Indie Service Fee (`15%` tier on first `$1M`/yr, `₹25.30`): **`-₹25.30`**
  - **Net Creator Payout per Paid Conversion:** **`~₹143 INR`** *(rounded conservatively from `₹143.34`)*
- **Fixed Developer Outlay:** Google Play Developer registration (`$25 USD` ≈ **`₹2,125 INR`** one-time) + free GitHub Pages hosting (**`₹0`**).
- **Server / Backend Running Cost:** **`₹0 / month`** (100% offline on-device).

### Year-1 Scenarios (12 Months in Production, India Primary Market)

| Metric | Conservative | Expected | Optimistic |
| :--- | :---: | :---: | :---: |
| **Total Organic & Referral Installs (Year 1)** | `4,000` | `18,000` | `65,000` |
| **Install-to-Pro Conversion Rate** | `1.0%` | `2.0%` | `3.2%` |
| **Paid Pro Conversions (`₹199` SKU)** | `40` | `360` | `2,080` |
| **Net Payout Per Conversion (after GST & 15% Play fee)** | `₹143` | `₹143` | `₹143` |
| **Estimated Net Year-1 Revenue (INR)** | **`₹5,720`** | **`₹51,480`** | **`₹2,97,440`** |
| **Estimated First 90-Day Net Revenue (INR)** | `~₹950–₹1,500` | `~₹8,500–₹12,500` | `~₹45,000–₹65,000` |

### Break-Even & Key Drivers
- **Break-Even Point:** Just **`15` paid `₹199` Pro unlocks** (`15 × ₹143 = ₹2,145`) recover the `₹2,125` (`$25`) one-time Google Play Console registration fee—covered even under the **Conservative** Year-1 model (`40` unlocks).
- **Conversion Note for India:** India historically sees slightly lower paid conversion percentages (`1.0%–2.5%`) than US/EU markets, balanced by much larger organic travel/college/flatmate WhatsApp word-of-mouth volume when an app is genuinely free, lightweight, and ad-free with `₹199` UPI checkout.
