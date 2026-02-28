# Offline Billing Android Starter

This project is a Kotlin Android starter for an offline billing app with:

- Local storage using Room (SQLite)
- MVVM + Repository architecture
- Product management, cart billing, sales history, CSV export
- Bluetooth thermal printer integration (ESC/POS)
- Local backup and restore
- Basic device-bound license validation
- Scheduled daily backup using WorkManager

## Project Structure

```text
offline-billing-android/
  app/
    src/main/java/com/yourcompany/billing/
      data/
      domain/
      presentation/
      utils/
      worker/
```

## Requirements

- Android Studio Ladybug or newer
- JDK 17
- Android SDK 34 installed

## Build and Run

1. Open `offline-billing-android` in Android Studio.
2. Let Gradle sync and download dependencies.
3. Run on a real Android device (recommended for Bluetooth printer testing).
4. Go to **Settings** tab:
   - Validate license key
   - Select paired Bluetooth printer
   - Create a backup
5. Add products from **Products** tab and complete bills in **Cart**.

## Key Components

- `BillingDatabase.kt`: Room database and DAOs
- `BillingRepository.kt`: Transactional sale completion
- `PrinterManager.kt`: ESC/POS print bridge
- `BackupManager.kt`: DB backup and restore
- `LicenseValidator.kt`: Device ID based key validation

## Important Notes

- Replace `LicenseValidator.SECRET` before production release.
- ProGuard is enabled in release builds.
- For production DB upgrades, replace destructive migration with proper migrations.
- This starter uses simple XML UI and manual ViewModel injection for clarity.

## Next Hardening Steps

- Add Room migration scripts
- Add instrumented tests for DB and billing flow
- Improve printer retry and connection state UI
- Encrypt backup files
- Add PIN-authenticated multi-user mode
