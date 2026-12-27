# Architectural & Product Decisions (`DECISIONS.md`)

Recorded autonomously per project guidelines. Each entry captures the decision, rationale, and constraints honored.

## 1. Product Identity & Scope
- **App Name:** `EvenLedger`
- **Package / Application ID:** `com.evenledger.app`
- **Core Promise:** 100% offline-first, zero-account, zero-ad, privacy-first group & trip expense ledger with no daily expense cap.
- **Trademarks & Originality:** Confirmed `EvenLedger` does not collide with prominent existing Play Store expense splitters (`FairTab`, `ClearTab`/`SettleTab`, `SplitLedger`, `Splitwise`, `Tricount`, `Splid`, `Settle Up`). All code, icons, strings, and UI designs are created originally from scratch.

## 2. Permissions & Privacy Posture
- **Zero Dangerous Permissions:** `AndroidManifest.xml` declares **zero** runtime/dangerous permissions (`protectionLevel="dangerous"`). Specifically:
  - No `CAMERA`, `READ_MEDIA_IMAGES`, `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `ACCESS_FINE_LOCATION`, `READ_CONTACTS`, or `POST_NOTIFICATIONS`.
- **Receipt Photo Attachments:** Uses Android Photo Picker (`ActivityResultContracts.PickVisualMedia`), which requires zero storage or media permissions. Selected receipt images are copied into app-private internal storage (`filesDir/receipts/`) on a background `Dispatchers.IO` coroutine so links never break if the user cleans their gallery.
- **Exports & Backups:** Uses Android Storage Access Framework (`ActivityResultContracts.CreateDocument` and `OpenDocument`) for CSV, printable PDF settlement reports, and JSON full-database backup/restore — requiring zero storage permissions.
- **Zero Network Calls & Zero Permissions:** The app contains zero HTTP clients, zero payment SDKs (`billing-ktx` removed at user request), zero analytics SDKs, and zero crash-reporting trackers—declaring zero user/network permissions in `AndroidManifest.xml` (`INTERNET`, `ACCESS_NETWORK_STATE`, and `BILLING` completely removed). Everything—including unlimited PDF settlement reports and receipt photos—is 100% free forever.

## 3. Financial Precision & Domain Math
- **Exact Integer Minor Units:** All monetary amounts are stored and calculated in minor units (`Long`, e.g., cents/paise/yen) paired with ISO currency precision (`0`, `2`, or `3` decimal places via `java.util.Currency` / curated currency table) — never `Float` or `Double` for balances.
- **Deterministic Rounding Remainder Distribution:** When splitting an odd minor-unit amount (e.g., `$10.00 / 3` = `333, 333, 333` with `1` cent remainder), remainders are deterministically assigned one minor unit per participant in deterministic sorted participant order (or itemized payer-last rule), ensuring the sum of split shares **always equals** the exact expense total down to the last cent/paise.
- **Multi-Currency Conversion:** Each group has a **Base Currency** (e.g., `INR`, `USD`, `EUR`, `GBP`, `JPY`). Expenses may be entered in any currency with an editable offline exchange rate saved per group/rate preset, storing both original amount + currency and converted base minor-unit amount cleanly.
- **Minimum-Cash-Flow Debt Simplification:** Implemented as a pure Kotlin domain engine (`DebtSimplifier`) using exact net-balance pairing (greedy min-cash-flow matching largest creditor with largest debtor, plus an option to toggle between **Simplified Transfers** and **Direct Pairwise Debts**). Covered by thorough unit tests including zero-sum invariants, rounding remainders, settlements, multi-currency conversions, and multi-payer scenarios.

## 4. Target SDK, Stack & Compatibility
- **Compile & Target SDK:** `compileSdk = 36`, `targetSdk = 36` (Android 16), `minSdk = 26` (Android 8.0, covering >95% active Play devices cleanly with `java.time` and adaptive icons).
- **Build Toolchain:** JDK 21 (Eclipse Temurin `21.0.11.10-hotspot` detected on machine), Gradle wrapper + AGP (using stable AGP + Kotlin + KSP configuration verified against installed SDK), Jetpack Compose + Material 3 (`1.3.x+` / Compose BOM 2025.12.x), Material 3 Adaptive (`ListDetailPaneScaffold` / `WindowSizeClass` responsive layouts), Room + KSP, Coroutines + StateFlow, SavedStateHandle for process-death state restoration, DataStore Preferences for theme/Pro/default-currency settings.
- **Edge-to-Edge & Predictive Back:** Full `enableEdgeToEdge()`, proper `WindowInsets` padding (never obscured by status bar, navigation bar, or display cutouts), and predictive back-friendly navigation.
- **Adaptive Layouts:** Supports compact phones, foldables (including tabletop/book-style unfolded widths), and tablets in both portrait and landscape orientations using `WindowSizeClass` (`Compact`, `Medium`, `Expanded`) — switching from bottom navigation + single-pane push navigation (`Compact`), to NavigationRail + single-pane (`Medium` or `Compact` height such as rotated landscape phones), to NavigationRail + two-pane Master-Detail (`Expanded` width with non-compact height on Foldables & Tablets).

## 5. Aesthetic Direction ("Editorial Mint Ledger")
- **Visual Identity:** Crisp financial-journal editorial aesthetic — clean high-contrast surfaces, tabular numeric alignment (`fontFeatureSettings = "tnum"`), semantic positive/negative balance tokens (deep emerald-mint for owed-to-you, warm terracotta/coral for you-owe, neutral slate for settled), restrained spring animations (`animateContentSize`, animated balance counters, smooth shared transitions), custom Compose Canvas category & member spending breakdown bars, and curated Light & Dark palettes defaulted on first run with an explicit 1-tap Material 3 Dynamic Color toggle in Settings.
- **Accessibility:** Minimum 48dp touch targets, semantic `contentDescription` labels on icons/charts, color never sole indicator (always paired with `+`/`-` sign and clear `"owes you"` / `"you owe"` text labels), font scaling verified up to large accessibility scales.

## 6. Storage / Environment Note (Windows Host)
- Local `C:\` drive has ~7.16 GB free, while `D:\` has ~20.3 GB free. To avoid exhausting `C:\` during Gradle builds, SDK downloads, and emulator storage, the Android SDK and Gradle User Home cache should reside on `D:\` (`D:\Android\Sdk` and `D:\.gradle`), while the Git project directory stays under `C:\Users\prath\.gemini\antigravity\scratch\EvenLedger`.

## 7. India / INR-First Default, Zero Payments & iOS Frosted Glass UI
- **Default Currency:** App defaults to **`INR (₹)`** out of the box (regardless of whether the device OS locale is `English (India)` or `English (United States)`, which is common in India), while supporting full switching to 27+ currencies in Settings or per group.
- **Indian Number Formatting:** `MoneyFormatter` uses Indian lakh/crore comma grouping (`₹1,25,000.00`, `₹1,00,00,000.00`) consistently for `INR`, and standard 3-digit grouping (`$1,250.00`, `¥2,500`) for international currencies.
- **Sample Data:** Built-in sample data showcases an Indian trip & flatshare (`Goa Weekend Trip` in INR with USD multi-currency FX conversion, plus `Indiranagar Flat` in INR).
- **100% Free Distribution (₹0 Store Registration):** Per user decision to skip Play Console's `$25` fee and remove payment options entirely, all in-app billing and feature limits were removed so the app runs 100% free with unlimited PDFs & receipts for distribution on **Samsung Galaxy Store**, **GitHub Releases**, and **F-Droid / PhonePe Appstore**.
- **iOS Glass Visual Language & Launch Reveal:** Redesigned surfaces with luminous ambient aurora backdrops, frosted translucent `GlassCard` layers, directional specular top rims, floating pill navigation dock, segmented glass tabs, and an animated cold-launch `EvenLedger` brand reveal (`AnimatedBrandIntro`).
