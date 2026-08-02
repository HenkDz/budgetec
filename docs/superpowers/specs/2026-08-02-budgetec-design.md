# Budgetec — Android Spending Tracker Design

**Date:** 2026-08-02
**Status:** Approved by user (2026-08-02)
**Working name:** Budgetec (changeable)

## 1. Goal

A personal Android spending tracker for a single user in Algeria (DZD) with the fastest possible way to record a purchase. The signature flow: while paying with cash, tap a **2000 DZD bill button** on the phone's home-screen widget (or in the app), type the **change** received, and the app computes and saves the purchase amount (`bill − change`) in a couple of taps. Also supports direct custom amounts (cashouts), an optional category per entry, and a per-month budget with a live "left this month" figure.

## 2. Tech stack

- **Kotlin + Jetpack Compose** — single-activity app, Material 3
- **Room** — local SQLite database (the only storage; no backend, no accounts, no internet)
- **Glance** — official Compose-style AppWidget API for the home-screen widget
- **Gradle** with version catalog, minSdk 26, compile/target 35
- Amounts stored as **integers in dinars** (no floats, no decimals — avoids rounding bugs; DZD has no minor unit in practice)
- No DI framework, no navigation library beyond a simple manual state switch — keep it minimal

## 3. Data model (Room)

### Table `transactions`
| column | type | notes |
|---|---|---|
| id | Long PK auto | |
| type | String | `PURCHASE` \| `CASHOUT` |
| amount | Int | dinars, always > 0 |
| category | String? | nullable, one of fixed presets |
| note | String? | nullable, short free text |
| createdAt | Long | epoch millis |

### Table `budgets`
| column | type | notes |
|---|---|---|
| yearMonth | String PK | `"2026-08"` |
| amount | Int | dinars |
| updatedAt | Long | |

### Categories
Fixed preset list (no CRUD): **Food, Transport, Home, Phone, Health, Other**. Stored as plain strings.

## 4. Screens (bottom nav: Today · Calendar · History · Budget)

### 4.0 Visual style (added 2026-08-02)
Approved mockup look: bill buttons use vertical gradients (2000: #1E40AF→#3B82F6, 1000: #065F46→#10B981, 500: #5B21B6→#8B5CF6) with 16dp corners; the budget card uses a green gradient (#10B981→#047857); keypad keys are 14dp rounded with soft shadow; transaction rows are 16dp rounded. The widget renders the same look via gradient **shape drawables** fed to `GlanceModifier.background(ImageProvider(resId))` (14dp corner radius; Glance 1.1 has no Brush support, so drawables are the mechanism).

### 4.1 Today (home)
- Budget card: month name, **left** (big), budget & spent figures, progress bar (spent/budget). If no budget set for the month, a "Set budget" prompt card instead (spending still tracked).
- Month rollover: on open, if current month has no budget row → dialog "Set August budget?" prefilled with last month's amount (or Skip).
- Recent transactions list (today first, then recent days).
- Floating "+" button → Quick Add.
- Amounts formatted with thousands separators: `41,500 DZD`.

### 4.2 Quick Add (the core screen)
Two entry paths:

**A. Pay-with-bill path** (default, big buttons):
1. Big bill buttons: **2000** (blue), **1000** (green), **500** (purple) + **"Enter amount"** button.
2. Tap a bill → keypad appears (digits 1-9, 0, 00, ⌫), bill preselected.
3. Type the change received → **purchase = bill − change computed live** and shown big.
4. Optional category chips (single select) + optional note.
5. Save. Type is always `PURCHASE`.

**B. Custom amount path** (via "Enter amount" button, widget "+", or FAB):
- Segmented toggle **Purchase | Cashout** (default Purchase), keypad to type the full amount, optional category + note, Save.

- **Undo snackbar** for 5 s after every save (removes the row).
- Validation: change must be **strictly less than the bill** ("Change must be less than the bill"); Save disabled until a valid amount exists.

### 4.3 History
- All transactions grouped by day, month navigation (‹ month ›), each row: category icon/dot, name (category or "Cashout"), time/date, amount.
- Long-press a row → bottom sheet: **edit** (amount, category, note — not type) or **delete** (with confirmation).

### 4.3b Calendar (added 2026-08-02)
- Month grid, weeks start Sunday, ‹ month › navigation capped at the current month.
- Each day cell shows the day number (today circled in the primary color) and the day's **total spend** beneath it in small text (blank if 0).
- Tapping a day highlights it and shows that day's transactions below the grid with a "Day · total DZD" header; tapping again deselects.
- Reuses `TransactionRow` for entries; totals computed from all loaded transactions (no extra queries).

### 4.4 Budget
- Current month: budget amount, spent, left, progress bar; edit budget (mid-month changes allowed).
- Past months list: budget, spent, left.

## 5. Home-screen widget (Glance, medium 4×2)

- Header: `BUDGETEC` + **"41,500 DZD left"** (live).
- 2×2 button grid: **2000 / 1000 / 500 / +**.
- Tap a bill → launches the app directly on **Quick Add with that bill preselected** (keypad shown).
- Tap **+** → Quick Add custom path (no bill, full amount).
- Widget "left" refreshes after every save (Glance update triggered by the app).

## 6. Edge cases & error handling

- Change ≥ bill → blocked with friendly message.
- Save disabled on empty/invalid input.
- Undo (5 s snackbar) after each save.
- Edit/delete via long-press with confirm on delete.
- Month rollover prompt as in 4.1.
- No budget → prompt card, tracking unaffected.
- Widget tap while app in background → app brings up Quick Add correctly (single-activity intent extras).
- All amounts integer; formatting with separators.

## 7. Testing & verification

- **Unit tests**: bill−change computation, validation (change ≥ bill rejected), formatting.
- **Emulator (AVD API 36, available)**: install debug APK; automate key flows with UI Automator: bill+change save → row appears & budget decreases; custom cashout; budget set/edit; month rollover dialog; edit/delete via long-press; undo works.
- **Widget**: add to emulator home screen; tapping 2000/1000/500/+ opens Quick Add with correct preselect; "left" updates after saves; screenshot.
- **Screenshots** of all screens for user review.

## 8. Non-goals (YAGNI)

No cloud sync/backup, no accounts, no multi-currency, no recurring transactions, no spending analytics beyond monthly sums, no category CRUD, no widgets sizes other than medium, no CSV export (unless user asks later).
