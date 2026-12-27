# EvenLedger v1.1.0 — Liquid-Glass Motion & Daily Essentials

**100% free, offline-first, zero-permission shared expense splitter for Android (INR `₹` & 25+ currencies).**

## Liquid-Glass Animations & Blurred Modals
- **Finger-Draggable Liquid-Glass Dock:** Single physical frosted capsule moves 1:1 with your finger when dragging on the bottom dock **or** swiping horizontally between **Groups** and **Settings** (`HorizontalPager`), with subtle stretch/lift physics, specular rim glow, haptic midpoint tick, and damped spring snap.
- **Matching Sliding Glass Pills Everywhere:** Smooth spring-sliding liquid capsules on `Expenses | Balances | Charts & FX` tabs and `System | Light | Dark` theme selector.
- **Blurred Modal Backdrops & High-Opacity Frosted Cards:** Opening **New Shared Group**, **Edit Group**, **Expense Details**, **Record Settlement**, **Quick Bill Template**, **Exchange Rate**, or **Currency Picker** smoothly Gaussian-blurs and dims the entire background (`Android 12+`, dim frosted scrim on Android 8–11) behind opaque frosted milk/obsidian modal cards with zero bleed-through.
- **Smoother Micro-Motion:** Ambient aurora orb parallax while swiping between Groups and Settings, tactile spring press scale on cards and buttons, animated net balance transitions, and a diagonal specular shimmer sweep across the logo reveal.

## New Offline Features (Still Zero Permissions & 100% Free)
- **Friend UPI Copy Helper:** Add optional UPI IDs per group member inside **New / Edit Group**. In **Record Settlement**, tap **Copy UPI** or **Copy Amt** to copy straight to clipboard for PhonePe, GPay, or Paytm — zero raw payment intents, zero payment SDKs.
- **Swipe Actions & Duplicate Expense:** Swipe **right** on any expense to duplicate it for today, or swipe **left** to delete with an **Undo** snackbar (full lossless restore). Also includes a **Duplicate** button inside Expense Details.
- **Quick Bill Templates:** Save recurring flatmate/trip bills (Rent, WiFi, Electricity, Dinner) as frosted chips on the Expenses tab. Tap any chip to log it split equally for today with an Undo snackbar.
- **Trip / Monthly Budget Progress Bar:** Optional group budget in **New / Edit Group** renders an animated emerald / amber (85–99%) / coral (100%+) progress bar on both the Groups hub and inside the ledger.
- **Pin Favorite Groups:** Pin/unpin groups right from the card or group overflow menu — pinned groups always stay sorted at the top.

## Upgrade Safety & Backup Compatibility
- **Seamless In-Place Upgrade (`v1.0.0 → v1.1.0`):** Room schema migration (`1 → 2`) preserves all existing groups, members, FX rates, expenses, itemized rows, and settlements without data loss.
- **JSON Backup `v2` (Backward-Compatible):** Exports budgets, pins, UPI IDs, and Quick Bill templates while still decoding legacy `v1` JSON backups cleanly.

## Installation / Upgrading
1. Sign or download **`app-release.apk`** (`versionCode = 2`, `versionName = "1.1.0"`) signed with your existing release keystore.
2. Install directly over `v1.0.0` on **Android 8.0 / API 26 or higher** — your existing groups and expenses stay intact.
