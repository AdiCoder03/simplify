# Development

Simplify is a native Java Android app. It combines local reminders with a bounded AI task agent. See ARCHITECTURE.md for module boundaries and extension guidance.

## Build

Install Android Studio, Android SDK 35 and JDK 17. Open the repository and let Gradle sync. Run the `app` configuration on an Android 12+ emulator or device.

From the command line:

```sh
./gradlew assembleDebug assembleDebugAndroidTest
```

On Windows, use `gradlew.bat`. Android Studio normally creates `local.properties` with your SDK location. This file is intentionally ignored.

## Tests

The offline parser has ten standalone JVM checks:

```sh
javac -d parser-tests app/src/main/java/app/still/CommandParser.java tests/ParserTest.java
java -cp parser-tests ParserTest
```

For integration tests, install the app and Android test APKs on a disposable API 35 emulator, enable notification and exact-alarm permissions, then run:

```sh
adb shell am instrument -w app.still.test/app.still.SimplifyInstrumentation
```

The custom runner reports 34 integration groups and cleans tasks whose title starts with `TEST · `. Do not use it against personal task data. See README for tested behaviours and limitations.

## Signing and secrets

Android Studio uses its standard development key by default. An existing development key can be selected using the `simplifyDebugKeystore` (legacy `stillDebugKeystore` also accepted) Gradle property in your local Gradle user settings. Configure its alias and passwords through private local Gradle user properties; this option is for local development, not release signing. Signing keys, local paths and build outputs are excluded from Git. Keep the signing key consistent when updating an installed app to avoid uninstalling it and losing tasks.

## Screens



![Reminder editor](editor.png)

![Alarm](alarm.png)

## Assistant preview

The screenshot shows a synthetic offline test request; live ChatGPT verification is pending.

![Assistant](assistant.png)

## Capture settings

Use Settings to choose the manual-button override, manage your AI connection or add the voice widget.

The launcher widget uses AppWidgetProvider/RemoteViews and a direct activity PendingIntent. A short routing activity checks current connection state on every tap, so signing in or out never leaves a stale target. Foreground voice capture uses the installed speech provider; the widget auto-submits recognized agent requests once, while manual mode retains review before saving.

## Themes

Settings → Appearance offers Calm, Harry Potter, Mountain, Beach, Ember and mode-specific custom background/accent colours. Presets and custom extremes are checked for foreground contrast, persistent selection, invalid-input preservation and widget RemoteViews tint application. Previews are saved separately as local deliverables; no phone screenshots are published.

## Companion development

The root build produces both :app and :savour debug APKs. Install Simplify first, then the same-signed Savour APK before running the master instrumentation suite: its new round-trip checks require the real companion. Run Savour’s independent seven-group suite with `adb shell am instrument -w app.simplify.savour.test/app.simplify.savour.FoodInstrumentation`. Both runners are for disposable emulators. See savour/README.md and contracts/food-handoff-v1.json.

## Calendar and life feature development

The `life` package separates canonical persistence, audit/schedule computation, native calendar, optional health, profile extraction and event discovery from `LifeActivity` presentation. Add schemas to ToolCatalog and route through LifeActions; one life action is independent of reminder batches. Preserve UUID receipts and Calendar Provider duplicate markers. Source attribution and stale-extraction protection must remain when changing profile learning.

For emulator integration tests, grant READ_CALENDAR and WRITE_CALENDAR to app.still **on the disposable emulator only**. LifeChecks creates/removes its own local test calendar and restores the prior calendar selection. LifeUiChecks snapshots/restores the life journal and uses synthetic notes with profile inference disabled. Never run these tests against a personal phone. Health Connect needs a real permission grant and a data-writing source for live validation; empty emulator data is not a successful health-sync test.

## Local signing configuration

Both apps use Android's standard debug signer when no explicit signing file is configured. To build compatible updates to an existing installation, keep the signing file outside the repository and configure its path with `simplifyDebugKeystore` (legacy `stillDebugKeystore` is supported). Set `simplifyDebugKeyAlias`, `simplifyDebugStorePassword` and `simplifyDebugKeyPassword` in your private Gradle user properties as well. Signing passwords and keystore files must not be committed. Both companion APKs need the same signing identity for delegation.
