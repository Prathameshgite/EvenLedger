# Privacy Policy for EvenLedger

**Effective Date:** December 27, 2026  
**Developer:** EvenLedger Independent Developer  
**Contact:** `support@evenledger.app` *(replace with your support email before publishing)*

---

## 1. Overview
EvenLedger is designed from the ground up as a **100% free, offline-first, privacy-respecting** shared expense and trip ledger. You do not need to create an account, sign in, pay any fees, or connect to any internet server to use EvenLedger.

---

## 2. Zero Data Collection & Local-Only Storage
All ledger data you create in EvenLedger is stored **exclusively on your device** in a private SQLite database and DataStore preferences:
- Group names, member display names, and currency preferences
- Expense titles, amounts, categories, split distributions, notes, and dates
- Offline exchange rates and settlement records
- Optional receipt images you pick via the Android System Photo Picker (copied into app-private storage so they remain accessible offline)

The developer **never collects, reads, stores, sells, or transmits** any of your ledger entries, personal details, analytics, crash logs, or receipt photos.

---

## 3. Zero Permissions Requested
EvenLedger declares **zero Android runtime or network permissions**:
- **No** `INTERNET`, `ACCESS_NETWORK_STATE`, Camera, Microphone, Location, Contacts, SMS, Call Log, Notification, or Broad Storage permissions are requested.
- **Receipt Attachments:** Uses the privacy-preserving **Android Photo Picker**, granting EvenLedger access only to the specific photo you select.
- **Backups & Exports (JSON, CSV, PDF):** Uses the **Android Storage Access Framework (SAF)** so files are saved only to the exact folder or share destination you choose.

---

## 4. Zero Payments, Zero Ads, Zero Trackers
- EvenLedger includes **no** in-app purchases, **no** payment SDKs, **no** advertising SDKs, and **no** analytics/tracking libraries.

---

## 5. Data Retention & Deletion
Because your data resides exclusively on your device:
- You may delete individual expenses, settlements, receipt attachments, or entire groups inside the app at any time.
- Uninstalling EvenLedger removes all app-private database records and stored receipt photos.
- Any JSON, CSV, or PDF files you manually export are under your direct file control.

---

## 6. Children's Privacy
EvenLedger does not collect personal information from anyone, including children under 13 (or the applicable age of digital consent in your jurisdiction).

---

## 7. Changes to This Policy
If future versions introduce optional online features that collect or transmit data, this Privacy Policy will be updated prior to release.
