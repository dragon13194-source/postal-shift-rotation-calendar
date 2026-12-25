# PLAN.md — Postal Shift & Rotation Calendar

## Overview
Build **Postal Shift & Rotation Calendar** (`com.independent.postalshift`), a 100% offline-only Android utility for tracking 6-week rotating Non-Scheduled (NS) days, Saturday-to-Friday bi-weekly pay periods, federal postal holidays, daily shift/overtime/leave logs, local JSON backups, and shift reminders.

---

## Phase 1: Project Skeleton, Core Math Engines, Room DB & Unit Tests
**Goal:** Establish a clean, warning-free Android Gradle project with rock-solid pure-Kotlin schedule math and local persistence.

### Deliverables
1. **Gradle & Android Skeleton:**
   - Root `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, Gradle wrapper (`gradlew` / `gradlew.bat`), `gradle/libs.versions.toml`.
   - `app/build.gradle.kts` configured with Kotlin 2.0, Compose compiler, Material 3, Room + KSP, DataStore Preferences, WorkManager, `kotlinx.serialization-json`, and JUnit 4.
   - `AndroidManifest.xml` with zero `INTERNET` or `ACCESS_NETWORK_STATE` permissions.
2. **Core Domain Engines (`com.independent.postalshift.domain`):**
   - `NsColorGroup` enum (`BLACK`, `YELLOW`, `BLUE`, `GREEN`, `ORANGE`, `BROWN`).
   - `RotationScheduleEngine`: 6-week rotating NS day math (Sunday fixed off + rotating `Mon -> Tue -> Wed -> Thu -> Fri -> Sat` yielding Fri–Sat–Sun long weekends), lookup of rotating group for any date, long-weekend detection, and customizable anchor support.
   - `PayPeriodEngine`: Bi-weekly Saturday-to-Friday 14-day pay-period calculator, Payday Friday calculation, pay-year & period number (supporting 26- and 27-period years), and week-of-period (Week 1 / Week 2).
   - `FederalHolidayCalculator`: All 11 observed U.S. federal postal holidays including Saturday/Sunday observed date shifts and Dec 31 carry-back for Saturday New Year's Day.
   - `ShiftHoursCalculator`: Computes Regular, Overtime (OT), and Penalty Overtime (POT) hours from start/end times and unpaid meal deduction, plus 2-week pay-period aggregation.
3. **Persistence Layer (`com.independent.postalshift.data`):**
   - Room `ShiftEntryEntity`, `ShiftEntryDao`, and `PostalShiftDatabase`.
   - `UserPreferencesRepository` backed by DataStore Preferences.
   - `BackupJsonSerializer` for schema-versioned local JSON backup/restore.
4. **Unit Tests (`app/src/test`):**
   - `RotationScheduleEngineTest`: 6-week cycle progression, all 6 color groups, Fri–Sat–Sun long weekend verification, year/leap-year rollovers, pre-anchor historical dates.
   - `PayPeriodEngineTest`: Sat-to-Fri boundaries, payday Fridays, leap years (2024, 2028), 26- vs 27-pay-period years (2025, 2026, 2027), Week 1/Week 2 indexing.
   - `FederalHolidayCalculatorTest`: Fixed & floating holidays, weekend observance rules, year-boundary Dec 31 observance.
   - `ShiftHoursCalculatorTest` & `BackupJsonSerializerTest`: OT/POT calculations, pay-period summation, JSON round-trip serialization.

### Verification Gate
- Run `./gradlew testDebugUnitTest` — **100% pass, 0 failures**.

---

## Phase 2: Material 3 Jetpack Compose Calendar UI & Shift Logging
**Goal:** Deliver a polished, intuitive offline Material 3 UI for viewing rotating NS schedules and logging shifts/leave.

### Deliverables
1. **Material 3 Theme & Design System (`ui/theme`):**
   - Light & Dark color schemes with accessible, high-contrast color tokens for all 6 NS color groups.
2. **State Management (`ui/CalendarViewModel`):**
   - Reactive `StateFlow` combining DataStore preferences, Room shift entries for visible calendar/pay-period ranges, selected month, selected date, and computed schedule metadata.
3. **Monthly Calendar Grid (`ui/components/CalendarGrid`):**
   - Saturday-to-Friday weekly rows aligned to postal workweeks.
   - Rotating NS color indicators, explicit highlight for the user's selected NS group & Fri–Sat–Sun long weekends, Payday badges, federal postal holiday markers, and shift/leave entry badges.
   - Color-Group Selector bar (`Black`, `Yellow`, `Blue`, `Green`, `Orange`, `Brown`).
4. **Shift & Leave Bottom Sheet (`ui/components/ShiftLogBottomSheet`):**
   - Tap any calendar day to inspect schedule details (NS status, Pay Period, Holiday) and log:
     - Start Time & End Time (with quick presets & auto-calculate Regular / OT / Penalty OT)
     - Regular Hours, Overtime (OT), Penalty Overtime (POT)
     - Annual Leave (AL), Sick Leave (SL)
     - Free-form Notes
     - Save / Delete actions persisted to Room.

### Verification Gate
- Run `./gradlew assembleDebug` — **zero errors and zero compiler warnings**.

---

## Phase 3: Pay-Period Summary, SAF JSON Backup/Restore, Reminders & CI Delivery
**Goal:** Complete reporting, local data portability, offline reminders, and automated APK build pipeline.

### Deliverables
1. **2-Week Pay-Period Summary Card (`ui/components/PayPeriodSummaryCard`):**
   - Displays current/selected Saturday-to-Friday pay period (`PP XX · YYYY`), Payday date, Week 1 vs Week 2 breakdown, and combined totals for Regular, OT, Penalty OT, AL, SL, and Total Hours.
   - Previous/Next pay-period navigation controls.
2. **Local JSON Backup & Restore via SAF (`data/BackupManager`):**
   - Export all Room shift entries and DataStore preferences to a local `.json` file via `ActivityResultContracts.CreateDocument`.
   - Import and validate `.json` backups via `ActivityResultContracts.OpenDocument` with clear status feedback.
3. **WorkManager Shift Reminders (`worker/ShiftReminderWorker` & `worker/ReminderScheduler`):**
   - Local daily reminder notification scheduled via WorkManager alerting carriers of upcoming scheduled workdays, NS days, or long weekends.
   - Settings sheet for enabling/disabling reminders, configuring reminder time, adjusting schedule anchors if needed, and displaying the independent offline compliance notice.
4. **CI / Delivery:**
   - `.github/workflows/build-apk.yml` to run unit tests and build/upload `app-debug.apk` automatically on push.
   - Full verification (`./gradlew testDebugUnitTest assembleDebug`), merged manifest zero-internet check, and local git commit ready to push.

### Verification Gate
- `./gradlew testDebugUnitTest assembleDebug` passes 100%, `app/build/outputs/apk/debug/app-debug.apk` exists and is verified free of `INTERNET` permission.
