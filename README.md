# Notify Split

A native Android app that splits pasted text into chunks and delivers each chunk as a notification.

Built with Kotlin and Jetpack Compose (Material 3).

## What it does

- Paste, type, or import text (`.txt`)
- Receive shared text from other apps (Android Share -> Notify Split)
- Split by:
  - paragraph (blank line)
  - line break
  - custom separator
  - character limit (word-boundary aware)
  - word count
  - sentence
- Cleanup options:
  - remove empty lines
  - join lines into one paragraph with a custom join character
  - collapse extra whitespace
  - trim chunk edges
  - remove bullet/number markers
- Preview chunks before sending (edit, reorder, skip/enable, delete)
- Delivery modes:
  - **All at once**
  - **Drip** (interval) with start now / start after delay / start at time
  - **Manual** (send next one at a time)
  - **Auto (on dismiss)** — send a batch, then automatically send the next batch when those notifications are cleared
- Player notification (separate): media-style controls with Previous/Next to select chunk and Play/Pause to send the selected chunk notification
- Customizable notification title template (`{n}`, `{total}`) and optional body prefix/suffix
- Optional completion notification (off by default)
- Save/load local drafts
- Save/load settings presets
- Per-run send history
- Dark/light/system theme

## Project structure

```text
app/
  src/main/java/com/notifysplit/app/
    MainActivity.kt
    data/        # models, settings, drafts, presets, history
    notif/       # notification channels + drip foreground service
    split/       # text cleanup + splitting
    ui/          # Compose screen, view model, theme
.github/workflows/build-apk.yml
archive/         # original APK zip files moved here
```

## Build locally

Requirements:
- Android Studio (recommended) or Android SDK command-line tools
- JDK 17
- Android SDK Platform 35

```bash
./gradlew assembleDebug
```

APK output:
```text
app/build/outputs/apk/debug/app-debug.apk
```

## GitHub Actions (APK release)

Workflow: `.github/workflows/build-apk.yml`

- Builds a release APK on GitHub Actions
- Signs it (repo keystore secrets if configured, otherwise ephemeral CI key)
- Publishes the APK to a **GitHub Release** (not workflow artifacts)
- Runs on:
  - tag push matching `v*` (e.g. `v1.0.0`)
  - manual dispatch (`Actions` -> `Release APK` -> `Run workflow`)

## Permissions

- `POST_NOTIFICATIONS` (Android 13+) - show chunk notifications
- `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` - keep drip delivery running
- `VIBRATE` - notification vibration

## Notes

- Drip delivery uses a foreground service so it can continue while the app is in the background.
- Notification sound/pop-up behavior also depends on device notification/channel settings. Use the in-app **Test** button to verify.
