# Phase 1: Market Research & Idea Selection

## Selection Criteria
1. Solves a real, frequent everyday problem with natural repeat usage and word-of-mouth potential.
2. Suitable for Google Play as a solo indie developer (deterministic core logic, zero backend maintenance, clean launch within solo scope).
3. Offline-first by design with **zero dangerous Android permissions** (`protectionLevel="dangerous"`).
4. Distinct, modern Material 3 UX across phones, foldables, and tablets (portrait & landscape).
5. Clear, consumer-friendly monetization without recurring subscription fatigue or ads.

---

## Comparison of 3 Original App Ideas

### Idea 1: **EvenLedger** — Offline-First Group & Trip Expense Splitter
- **Problem:** Splitting shared costs among roommates, couples, friends, dinner groups, and travelers without forcing every participant to create accounts, tolerate ads, or hit daily transaction caps.
- **User Demand:** Very high. Splitwise's imposition of a **3–4 expenses/day free-tier cap**, intrusive ads, and restricted search/currency features drove widespread user backlash across Google Play reviews and Reddit (`r/androidapps`, `r/apps`, `r/sideproject`), creating sustained demand for no-login, ad-free alternatives (*supersplit.app*, *split-circle.com*, *splitt-app.com*, *reddit.com*). Tricount gained 20M+ users with free unlimited entries, though Play users note gaps including the removal of direct CSV/PDF exports and limits on multi-payer/advanced splits (*gettakecontrol.app*, *splital.com*).
- **Competition & Differentiation:**
  - *Splitwise:* Tens of millions of users, ~4.0–4.3★ rating weighed down by 3–4/day cap, ads, and ~$3.99–$4.99/month ($29.99–$39.99/year) Pro paywall (*getfinny.app*, *supersplit.app*).
  - *Tricount:* 20M+ users, ~4.5–4.8★, free/no-ads, but cloud-link-centric and lacks direct CSV/PDF export (*gettakecontrol.app*).
  - *Splid:* Millions of downloads, ~4.7–4.8★, offline groups + free PDF export + one-time IAP for Excel exports (*appbrain.com*, *countclub.app*).
  - *Settle Up:* 1M+ Play downloads, ~4.7★ (50k+ reviews), ad-supported free tier; locks receipt photos, custom categories, recurring bills, and CSV/Excel exports behind Premium (*androidrank.org*, *google.com* Play listing).
  - **EvenLedger Edge:** 100% offline, zero-account, zero-ads, zero dangerous permissions; unlimited groups & expenses; equal/exact/percentage/shares splits **plus** itemized receipt line-item splitting with proportional tax & tip; multi-currency manual FX rates; minimum-cash-flow debt simplification; adaptive two-pane Material 3 UI; one-tap text summary, on-device PDF settlement report, CSV export, and full JSON backup/restore via Android Storage Access Framework (SAF).
- **Solo Build Effort:** **Medium (High Leverage).** Pure Kotlin/Compose/Room/Canvas/PDF-writer with deterministic integer minor-unit math (`Long`), no server costs, and high automated testability.
- **Revenue Potential:** **Strong.** Productivity/utility apps using a one-time IAP unlock typically convert **1%–3%** median and **4%–6%+** top decile (*bolderapps.com*), with utilities outperforming general consumer averages at ~1.5%–3.5% when users hit value *after* experiencing the core workflow. Organic word-of-mouth occurs naturally every time a user shares a settlement breakdown with group members.

---

### Idea 2: **UpkeepVault** — Offline Home, Appliance Warranty & Preventive Maintenance Vault
- **Problem:** Homeowners and renters lose paper receipts, miss warranty windows, and forget seasonal maintenance (HVAC filters, water filters, smoke alarm batteries, boiler servicing) amid rising appliance replacement costs (*home-app.app*).
- **User Demand:** Solid and growing among homeowners and landlords, driven by inflation and privacy concerns against cloud accounts (*google.com* Play listings, *home-app.app*).
- **Competition & Differentiation:**
  - *Product Care / Warranty Tracker*, *Homi*, *Home Inventory Warranty Report*, and *Appliance Warranty Tracker* compete actively on Google Play; many use ads or 5-item free limits plus $1.49–$3.99/month subscriptions or one-time lifetime unlocks (*homerockr.com*, *google.com* Play listings).
  - **Catch for Solo Launch & Google Play Rules:** Maintenance reminders are periodic (monthly/quarterly), creating lower 14-day engagement frequency during Google Play's mandatory **12-tester / 14-day closed testing** evaluation (*testerscommunity.com*). Additionally, proactive OS push alerts require `POST_NOTIFICATIONS` (a `dangerous` runtime permission on Android 13+), whereas avoiding it shifts reminders to widgets/calendar intents.
- **Solo Build Effort:** **Medium.** Room catalog, interval calculator, Photo Picker receipt attachments, SAF PDF export.
- **Revenue Potential:** **Moderate.** Smaller daily/weekly usage loop and slower organic viral coefficient than group expense sharing.

---

### Idea 3: **PitLedger** — Offline Vehicle Fuel, Maintenance & Cost-per-Km Logbook
- **Problem:** Car and motorcycle owners want accurate fuel economy (MPG, L/100km, km/L), maintenance schedules by odometer/date, and clean service history reports for resale without forced subscriptions or ads.
- **User Demand:** High, with strong Reddit frustration (`r/androidapps`, `r/CarRepair`) over Drivvo's rising subscription prices, ads, and locked CSV export (*automateapp.info*, *autozis.com*), and over Simply Auto's cluttered rideshare-oriented UI (*google.com* Play listing).
- **Competition & Differentiation:**
  - *Fuelio (by Sygic):* 5M+ downloads, 4.2–4.3★, explicitly markets **"PRO features are free / no ads!"** with cloud backups (*automateapp.info*). Competing directly against a mature 5M-download zero-ad/free-pro incumbent makes organic user acquisition and paid Pro conversion much harder for a new solo app.
  - *Drivvo:* 5M+ downloads, 4.3–4.4★ (110k+ reviews), 2-vehicle free cap + ads + paid subscriptions (*drivvo.com*, *autozis.com*).
  - *Simply Auto:* Hundreds of thousands of downloads, ~4.4★, tiered Gold one-time / Platinum subscriptions (*pinionpress.org*, *getgaragehub.com*).
- **Solo Build Effort:** **Medium.** Fuel delta math, odometer reminders, Canvas charts, PDF resale log.
- **Revenue Potential:** **Moderate-Low (Crowded by Free Incumbent).** Fuelio offering its Pro feature set for free with no ads compresses willingness to pay unless adding hardware/OBD/crowdsourced fuel data (which conflicts with offline/zero-permission goals).

---

## Decision Matrix

| Criterion | EvenLedger (Group & Trip Splitter) | UpkeepVault (Home Warranty & Care) | PitLedger (Vehicle Logbook) |
| :--- | :--- | :--- | :--- |
| **User Demand & Pain** | Very High (Splitwise 3–4/day cap backlash) | Moderate-High (periodic pain) | High, well-served by free Fuelio |
| **Competitive Opening** | High (no-login + itemized split + clean export) | Moderate (cluttered/ad-heavy rivals) | Low (Fuelio Pro is free & ad-free) |
| **Daily/Weekly Frequency** | High (dinners, roommates, trips) | Low-Moderate (monthly/seasonal) | Moderate (weekly fuel stops) |
| **Zero-Permission Fit** | Excellent (Photo Picker + SAF + local math) | Good (Calendar intent workaround) | Good (manual odometer, no GPS needed) |
| **Organic Word-of-Mouth** | Strong (shared settlement summaries) | Low (private household tool) | Low (private driver tool) |
| **Solo Finishability** | High | High | High |
| **Verdict** | **SELECTED** | Runner-up | Not selected |

## Selected App
**EvenLedger** — an offline-first, zero-account, zero-ads, zero-dangerous-permissions group and trip expense splitter in Kotlin + Jetpack Compose + Material 3, featuring flexible & itemized splits, manual multi-currency FX rates, graph-based debt simplification, receipt photos via Android Photo Picker, adaptive phone/foldable/tablet layouts, and local PDF/CSV/JSON export via Storage Access Framework.

## Cited Sources (From Web Research)
- Splitwise 3–4 daily expense limit, ads, ~$3.99–$4.99/mo Pro pricing: `supersplit.app`, `splitwin.app`, `getfinny.app`, `medium.com`.
- Tricount 20M+ users, free model, CSV/PDF export gaps: `supersplit.app`, `gettakecontrol.app`, `splital.com`.
- Splid millions of downloads, 4.7–4.8★, offline groups, one-time IAP for Excel: `appbrain.com`, `google.com`, `countclub.app`, `splital.com`.
- Settle Up 1M+ Play downloads, 4.7★ (50k+ reviews), ads & gated features: `androidrank.org`, `google.com`.
- Home warranty & maintenance apps (*Product Care*, *Homi*, *Appliance Warranty Tracker*): `home-app.app`, `homerockr.com`, `google.com`.
- Vehicle trackers (*Fuelio* 5M+ free/no-ads Pro, *Drivvo* 5M+, *Simply Auto*): `automateapp.info`, `drivvo.com`, `autozis.com`, `pinionpress.org`, `getgaragehub.com`.
- Indie freemium one-time purchase conversion benchmarks (1%–3% median, 4%–6% top decile) & Play closed testing (12 testers / 14 consecutive days): `bolderapps.com`, `adapty.io`, `testerscommunity.com`, `google.com`.
- Play target API 36 deadline (Aug 31, 2026) & Material 3 Adaptive / Room 2.8.5 compatibility: `google.com`, `android.com`, `googleblog.com`.
