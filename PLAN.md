# Phase 2: Implementation Plan, Screen List & Task List

## 1. Architecture Overview (Clean Offline-First MVVM)

```
app/
├── data/
│   ├── local/
│   │   ├── EvenLedgerDatabase.kt       # Room DB + TypeConverters + Migrations
│   │   ├── dao/                        # GroupDao, MemberDao, ExpenseDao, SplitDao, SettlementDao
│   │   └── entity/                     # GroupEntity, MemberEntity, ExpenseEntity, ExpenseSplitEntity,
│   │                                   # ItemizedRowEntity, SettlementEntity, FxRateEntity
│   ├── preferences/
│   │   └── UserPreferencesRepository.kt # DataStore: dynamicColor, themeMode, defaultCurrency, proUnlocked
│   ├── billing/
│   │   └── ProEntitlementManager.kt    # Play Billing wrapper + offline-safe local entitlement cache
│   ├── export/
│   │   ├── PdfReportExporter.kt        # Native android.graphics.pdf.PdfDocument multi-page report
│   │   ├── CsvExporter.kt              # RFC-4180 escaped CSV export for group expenses & balances
│   │   ├── JsonBackupManager.kt        # Versioned full JSON export & transactional restore
│   │   └── ReceiptImageStore.kt        # Copies Photo Picker URIs to app-private filesDir/receipts/
│   └── repository/
│       └── LedgerRepository.kt         # Single source of truth combining Room flows & transactional writes
├── domain/
│   ├── model/                          # Pure Kotlin immutable domain models & CurrencySpec
│   ├── math/
│   │   ├── SplitCalculator.kt          # Equal, Exact, Percentage, Shares, Itemized Tax/Tip exact cent splits
│   │   └── DebtSimplifier.kt           # Net balances, Min-Cash-Flow greedy solver, Direct pairwise debts
│   └── format/
│       ├── MoneyFormatter.kt           # Locale-safe minor-unit formatting & parsing validation
│       └── TextSummaryFormatter.kt     # WhatsApp/SMS-friendly plain-text settlement breakdown
└── ui/
    ├── theme/                          # Color, Type (tabular numerals), Theme (Light/Dark + Dynamic Color)
    ├── components/                     # Adaptive scaffolds, MemberAvatar, MoneyText, CategoryChartCanvas,
    │                                   # EmptyStateView, ErrorBanner, CurrencyPickerSheet, ReceiptPreviewDialog
    ├── state/                          # Immutable UI state models + SavedStateHandle form persistence
    ├── viewmodel/                      # HomeViewModel, GroupDetailViewModel, AddExpenseViewModel,
    │                                   # SettleUpViewModel, InsightsViewModel, SettingsViewModel
    └── screens/                        # Composable screens (see Screen List below)
```

---

## 2. Screen List & Adaptive Layout Behavior

| # | Screen / Sheet | Purpose | Adaptive Layout Behavior |
| :--- | :--- | :--- | :--- |
| **1** | **Home / Groups Hub** (`GroupsScreen`) | Search/filter active & archived groups, overall net balance summary card ("You are owed" vs "You owe"), quick-add group FAB, onboarding empty state. | **Compact:** Single column + bottom bar.<br>**Medium/Expanded (Foldable/Tablet):** NavigationRail + **2-pane Master-Detail** (Groups list left, selected Group Detail right) so portrait/landscape tablets & unfolded foldables use space effortlessly. |
| **2** | **Create / Edit Group Sheet** (`GroupEditorSheet`) | Group name, emoji/icon badge, group type preset (Trip, Home/Roommates, Couple, Event), base currency selector, member chips (add/rename/archive members). | **Compact:** Modal bottom sheet.<br>**Medium/Expanded:** Centered Material 3 dialog (`widthIn(max = 560.dp)`). |
| **3** | **Group Detail Ledger** (`GroupDetailScreen`) | Sub-tabs (`Expenses`, `Balances`, `Charts`): chronological expense cards with payer & split summary, search & category filter, simplified vs direct transfer suggestions, inline "Settle Up" actions, export/share menu. | **Compact:** Full-screen push route with TopAppBar.<br>**Medium/Expanded:** Right detail pane inside 2-pane scaffold (with pane-expansion/collapse toggle). |
| **4** | **Add / Edit Expense** (`AddExpenseScreen`) | Amount + currency selector + offline FX rate override (when currency != group base), title, category chips, date picker, paid-by selector (single or multiple payers), **Split Mode Tabs** (`Equal`, `Exact`, `Percent`, `Shares`, `Itemized` with tax/tip), local receipt photo attach via Photo Picker, notes. Saved in `SavedStateHandle` across rotation & process death. | **Compact:** Vertical scroll + sticky Save bar.<br>**Medium/Expanded:** Two-column responsive form (Expense details + receipt left; Participant split matrix right). |
| **5** | **Expense Detail & Receipt Viewer** (`ExpenseDetailDialog` / Route) | Full itemized breakdown of who paid, each member's share, conversion note, and pinch/zoomable local receipt photo, plus Edit / Duplicate / Delete actions. | Responsive sheet/dialog with safe scroll & confirmation on destructive delete. |
| **6** | **Settle Up & Payment History** (`SettleUpSheet`) | Prefilled from suggested transfer (or manual payer -> receiver), editable amount & date/note, marks settlement in Room and updates balances immediately with animated transition. | Modal sheet / centered dialog. |
| **7** | **Group Insights & Multi-Currency FX** (`InsightsTab` + `FxRatesSheet`) | Interactive Compose Canvas category donut/bar chart, per-member total paid vs fair share comparison bars, and offline FX rate editor for currencies used in the group. | Adaptive 1-column (compact) or 2-column grid (medium/expanded). |
| **8** | **Settings, Backup & Pro Upgrade** (`SettingsScreen`) | Theme (System/Light/Dark), Material You Dynamic Color toggle, default currency, full JSON backup export & transactional restore (with preview/confirmation), CSV/PDF group export info, Privacy Guarantee ("Zero network / Zero tracking"), **EvenLedger Pro** info & one-time unlock showcase. | Single-column centered max-width container (`max = 720.dp`) on large screens. |

---

## 3. Data Schema (Room SQLite)

- `groups`: `id`, `name`, `iconKey`, `categoryTag`, `baseCurrencyCode`, `isArchived`, `simplifyDebts`, `createdAtEpochMs`, `updatedAtEpochMs`
- `members`: `id`, `groupId` (FK cascade), `name`, `colorIndex`, `isSelf`, `isArchived`, `sortOrder`
- `fx_rates`: `groupId` (FK cascade), `currencyCode`, `rateToBaseScaled` (`Long`, 6 decimal places micro-units, e.g., `1_000_000L` = `1.0`), `updatedAtEpochMs`
- `expenses`: `id`, `groupId` (FK cascade), `title`, `category`, `originalAmountMinor`, `currencyCode`, `fxRateToBaseScaled`, `baseAmountMinor`, `splitMode` (`EQUAL`, `EXACT`, `PERCENT`, `SHARES`, `ITEMIZED`), `taxMinor`, `tipMinor`, `expenseDateEpochDay`, `notes`, `receiptPath`, `createdAtEpochMs`, `updatedAtEpochMs`
- `expense_payers`: `expenseId` (FK cascade), `memberId` (FK cascade), `paidOriginalMinor`, `paidBaseMinor`
- `expense_splits`: `expenseId` (FK cascade), `memberId` (FK cascade), `inputValueScaled`, `owedBaseMinor`
- `itemized_rows`: `id`, `expenseId` (FK cascade), `label`, `amountMinor`, `participantMemberIdsCsv`, `sortOrder`
- `settlements`: `id`, `groupId` (FK cascade), `fromMemberId`, `toMemberId`, `amountBaseMinor`, `currencyCode`, `originalAmountMinor`, `settledDateEpochDay`, `note`, `createdAtEpochMs`

---

## 4. Phased Task List

### Milestone 1: Project Foundation & Pure Domain Engine
- [ ] Configure Gradle Kotlin DSL (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`), Compose BOM, Material 3 + Adaptive, Room + KSP, DataStore, Coroutines, JUnit5/JUnit4 + Truth/Compose Test dependencies.
- [ ] Implement `CurrencySpec`, `MoneyFormatter` (safe parsing, overflow protection, minor-unit formatting), `SplitCalculator` (Equal, Exact, Percent, Shares, Itemized + proportional tax/tip), and `DebtSimplifier` (Min-Cash-Flow + Direct Pairwise).
- [ ] Write comprehensive JVM unit tests for all split modes, remainder allocation, FX conversion, multi-payer expenses, and debt simplification invariants; run and verify 100% pass.

### Milestone 2: Offline Data Layer & Repository
- [ ] Implement Room entities, DAOs, type converters, `EvenLedgerDatabase`, `UserPreferencesRepository` (DataStore), and `LedgerRepository` with transactional operations.
- [ ] Implement `ReceiptImageStore` (internal copy from Photo Picker URI + orphan cleanup) and `JsonBackupManager` / `CsvExporter` / `PdfReportExporter`.
- [ ] Write Room / Repository unit & instrumentation tests covering CRUD, cascade deletes, FX conversion updates, and JSON round-trip export/import.

### Milestone 3: Core Feature UI (Groups, Ledger, Add Expense, Debt Simplification)
- [ ] Implement Material 3 theme (`EditorialMintTheme`, Dark & Light palettes, Dynamic Color toggle, tabular numeric typography, edge-to-edge support).
- [ ] Build `GroupsScreen` + `GroupEditorSheet` (loading/empty/error states, quick demo sample loader for evaluation/first-run option, adaptive 2-pane scaffold).
- [ ] Build `GroupDetailScreen` (`Expenses` + `Balances` tabs) and `SettleUpSheet` with animated settlement cards.
- [ ] Build `AddExpenseScreen` with `SavedStateHandle` process-death & rotation persistence, all 5 split modes, multi-payer support, invalid input validation, and Photo Picker receipt attachment.
- [ ] Run on Android emulator, test core end-to-end flow (create group -> add multi-mode expenses -> view simplified debts -> settle up -> rotate screen).

### Milestone 4: Secondary Features & Adaptive Polish
- [ ] Build `InsightsTab` with custom Compose Canvas category breakdown chart & member paid-vs-share comparison bars.
- [ ] Build `FxRatesSheet` for per-group offline multi-currency rate management.
- [ ] Build `SettingsScreen` + `ProUpgradeSheet` (offline-safe `ProEntitlementManager`), SAF JSON backup/restore flow, CSV & PDF settlement report generation, and plain-text summary sharing via Android `Intent.ACTION_SEND`.
- [ ] Verify adaptive layouts and smooth animations on emulator across phone, foldable, and tablet configurations (portrait & landscape).

### Milestone 5: Verification, UI Testing & Screenshots
- [ ] Write Compose UI tests (`HomeScreenTest`, `AddExpenseSplitTest`, `AdaptiveLayoutTest`) verifying accessibility labels, validation errors, split calculations, rotation/state retention, and adaptive navigation.
- [ ] Run full unit test suite + instrumentation/UI test suite; fix every failure.
- [ ] Capture and save clean Play-ready screenshots for **Phone**, **Foldable**, and **Tablet** sizes (both light & dark / portrait & landscape).

### Milestone 6: Play Store Launch Package
- [ ] Generate complete `LAUNCH_PACKAGE.md` covering: signed `.aab` release instructions, Store listing (title, short/full description, icon & screenshot plan), Privacy Policy (hosted markdown/HTML), Google Play Data Safety form answers, pricing model + conservative/expected/optimistic revenue scenarios, 30-day marketing plan, and 12-testers / 14-day closed testing playbook.
