# SportTeam

![License](https://img.shields.io/badge/License-GPLv3-blue.svg)
![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B-green.svg)
![Development](https://img.shields.io/badge/Development-AI--Assisted-lightgrey.svg)

An offline-first Android application built with Kotlin and Jetpack Compose for managing youth **track & field (athletics)** groups (~50+ athletes) in a simple, informal way.

## Screenshot

<p align="center">
  <img src="docs/screenshots/dashboard.png" alt="SportTeam Dashboard" width="320" />
</p>

## Features

- **Parent Liaison & Athlete Roster**: Designed for club administrators handling parent communications — prioritize guardian name, phone/WhatsApp, email, home address, federation card ID, age group, active status, and subtle collapsible notes.
- **Quick Open-Standard CSV Import**: Bulk-import a ~50-athlete roster (including monthly fee and certificate expiry date) from any standard UTF-8 `.csv` file (comma, semicolon, or tab delimited — no proprietary formats), complete with a downloadable `.csv` template and duplicate detection.
- **Annual Medical Certificates with Photos**: Track issue and expiry dates, get in-app alerts for missing, expired, or soon-to-expire (<30 days) certificates, and capture certificate photos via Camera or Android Photo Picker with full-screen zoom.
- **Monthly Fees & Club Expenses**: Generate monthly fee records for active athletes, track payment status/method/receipt notes, send pre-filled WhatsApp reminders to parents, and log club expenses.
- **Trainings & Attendance**: Optional lightweight attendance tracking with roll-call search and age-group filters.
- **Strict In-App Reminders (Zero System Permissions)**: All alerts appear inside the app when opened — no background push permission (`POST_NOTIFICATIONS`) required.
- **Multi-Page A4 PDF Reports**: Export and share multi-page A4 PDF documents sized for 50+ athletes (Roster & Certificates, Monthly Fees, Attendance).
- **Self-Contained Backup & Restore**: Export all database tables and certificate photos to a single open `.json` file before upgrading APKs or switching phones, plus a one-tap reset to clear sample data.
- **100% Offline & Multi-Language**: Room SQLite local storage with automatic support for English (`en`), Italian (`it`), French (`fr`), Spanish (`es`), German (`de`), and Simplified Chinese (`zh-rCN`).

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material Design 3
- **Database**: Room + KSP
- **Images**: Coil + Android Photo Picker (`PickVisualMedia`) & `TakePicture` via `FileProvider`
- **PDF**: Native `android.graphics.pdf.PdfDocument`

## Building an APK

### Option 1: GitHub Actions (Recommended)

This repository includes `.github/workflows/build-apk.yml`, which automatically runs on pushes/PRs to `main`/`master` and on version tags (`v*`):
- Generates a temporary `debug.keystore`, runs unit tests, builds `app-debug.apk`, and uploads it as a downloadable workflow artifact.
- When pushing a `v*` tag or publishing a GitHub Release, it builds a **Release APK** (`SportTeam-<tag>.apk`) and attaches it directly to the Release page. If no signing secrets are set, CI generates an ad-hoc release keystore automatically (export a `.json` backup inside the app before uninstalling/reinstalling newer versions). For consistent in-place updates, optionally configure these 3 repository secrets in **Settings → Secrets and variables → Actions**:
  - `KEYSTORE_BASE64`: Base64-encoded `.jks` keystore file (key alias `upload`)
  - `STORE_PASSWORD`: Keystore password
  - `KEY_PASSWORD`: Key password

### Option 2: Local Gradle Build

1. Clone the repository and generate a `debug.keystore` in the project root (if not present):

   ```bash
   keytool -genkey -v -keystore debug.keystore \
     -storepass android -alias androiddebugkey -keypass android \
     -keyalg RSA -keysize 2048 -validity 10000 \
     -dname "CN=Android Debug,O=Android,C=US"
   ```

2. Build the debug APK:

   ```bash
   ./gradlew assembleDebug
   ```

   The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

## License

This project is licensed under the **GNU General Public License v3.0 (GPLv3)** — see the [LICENSE](LICENSE) file for details.
