# AGENTS.md — Postal Shift & Rotation Calendar

## Project Identity
- **App Name:** Postal Shift & Rotation Calendar
- **Package / Application ID:** `com.independent.postalshift`
- **Target Platform:** Android (Min SDK 26, Compile/Target SDK 35)

## Strict Compliance & Privacy Guardrails
1. **100% Offline-Only:** The application must function completely offline at all times.
2. **Zero Internet Permissions:** `android.permission.INTERNET` and `android.permission.ACCESS_NETWORK_STATE` must NEVER be added to `AndroidManifest.xml` or pulled in via third-party libraries. Verify the merged manifest remains free of network permissions.
3. **Zero Portal Scraping or Integration:** Never scrape, connect to, authenticate against, or automate LiteBlue, eLRA, Virtual Timecard, or any USPS or government web portal.
4. **Zero Trademark or Government Affiliation:** Never include official USPS logos, sonic eagle marks, postal service seals, or any claim or implication of government affiliation or endorsement. Clearly identify the app as an independent offline scheduling utility.
5. **Local-Only Data Ownership:** All shift logs, leave entries, and settings remain exclusively on-device in Room and DataStore Preferences. Backup and restore must use Android's Storage Access Framework (SAF) for user-controlled local JSON files with zero cloud sync.

## Approved Tech Stack
- **Language:** Kotlin (JVM 17 / JDK 21 compatible build)
- **UI:** Jetpack Compose with Material 3 (`androidx.compose.material3`)
- **Local Database:** Room (`androidx.room`) with KSP annotation processing
- **Preferences:** Jetpack DataStore Preferences (`androidx.datastore:datastore-preferences`)
- **Background Scheduling:** WorkManager (`androidx.work:work-runtime-ktx`) for local offline shift reminder notifications
- **Serialization:** `kotlinx.serialization-json` for local SAF JSON backup/restore
- **Date/Time:** `java.time` (`LocalDate`, `LocalTime`, `YearMonth`, `DayOfWeek`)
- **Testing:** JUnit 4 + Kotlin Coroutines Test

## Domain Rules
- **Postal Work Week:** Saturday through Friday (7 days).
- **6-Week Rotating NS Day Schedule:**
  - Six color groups: `BLACK`, `YELLOW`, `BLUE`, `GREEN`, `ORANGE`, `BROWN`.
  - Sunday is a fixed Non-Scheduled (NS) day for all groups.
  - Rotating NS day advances one weekday each postal week: `Mon -> Tue -> Wed -> Thu -> Fri -> Sat -> Mon`.
  - Week 4 (Friday off) followed by Week 5 (Saturday + Sunday off) produces the signature **Fri–Sat–Sun 3-day long weekend**.
- **Bi-Weekly Pay Periods:**
  - Exactly 14 days, running Saturday (Week 1 start) through Friday (Week 2 end).
  - Payday falls on the Friday 7 days after the pay period ends (every other Friday).
  - Handles 26-period and 27-period pay years and leap years deterministically.

## Verification Standards
- Every phase must pass automated Gradle verification (`./gradlew testDebugUnitTest` and `./gradlew assembleDebug`) with zero errors and resolved compiler warnings before advancing.
- Never silently skip failing tests or suppress compiler errors.
