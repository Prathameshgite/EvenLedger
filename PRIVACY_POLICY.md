# Privacy Policy for EvenLedger

**Effective Date:** December 26, 2026  
**Developer:** EvenLedger Independent Developer  
**Contact:** `support@evenledger.app` *(replace with your support email before publishing)*

---

## 1. Overview
EvenLedger is designed from the ground up as an **offline-first, privacy-respecting** shared expense and trip ledger. You do not need to create an account, sign in, or connect to any developer-operated server to use EvenLedger.

---

## 2. Data Stored on Your Device
All ledger data you create in EvenLedger is stored **locally on your device** in a private SQLite database and DataStore preferences:
- Group names, member display names, and currency preferences
- Expense titles, amounts, categories, split distributions, notes, and dates
- Offline exchange rates and settlement records
- Optional receipt images you choose via the Android System Photo Picker (copied into app-private storage so they remain accessible offline)

The developer **cannot access, read, collect, or transmit** any of your ledger entries, member names, or receipt photos.

---

## 3. Permissions & System APIs Used
EvenLedger requests **zero dangerous Android permissions**. Specifically:
- **No** Camera, Microphone, Location, Contacts, SMS, Call Log, Notification, or Broad Storage permissions are requested.
- **Receipt Attachments:** Uses the privacy-preserving **Android Photo Picker**, granting EvenLedger access only to the specific photo you select.
- **Backups & Exports (JSON, CSV, PDF):** Uses the **Android Storage Access Framework (SAF)** so files are saved only to the exact folder or share sheet destination you select.

---

## 4. Optional In-App Purchase (Google Play Billing)
EvenLedger offers an optional one-time Pro unlock (`evenledger_pro_lifetime`) processed exclusively by **Google Play Billing**:
- Payment details and purchase verification are handled directly by Google Play; EvenLedger never sees your card number or Google account billing details.
- Google Play's official Billing Library may communicate with Google Play servers (`INTERNET` / `ACCESS_NETWORK_STATE` / `com.android.vending.BILLING`) to query product pricing, process your purchase, restore entitlements, and transmit standard Play Billing SDK service diagnostics as governed by the [Google Privacy Policy](https://policies.google.com/privacy).
- EvenLedger includes **zero** third-party advertising SDKs, **zero** behavioral analytics SDKs, and **zero** social trackers.

---

## 5. Data Retention & Deletion
Because your data resides exclusively on your device:
- You may delete individual expenses, settlements, receipt attachments, or entire groups inside the app at any time.
- Uninstalling EvenLedger removes all app-private database records and stored receipt photos (unless backed up by your device's own Android Auto Backup to your personal Google account, which you control in Android System Settings).
- Any JSON, CSV, or PDF files you manually export are under your direct file control.

---

## 6. Children's Privacy
EvenLedger does not knowingly collect personal information from anyone, including children under 13 (or the applicable age of digital consent in your jurisdiction).

---

## 7. Changes to This Policy
If future versions introduce optional cloud sync or new features that handle data differently, this Privacy Policy and the Google Play Data Safety section will be updated prior to release.
