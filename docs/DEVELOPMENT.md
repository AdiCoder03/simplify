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

The custom runner reports 17 integration groups and cleans tasks whose title starts with `TEST · `. Do not use it against personal task data. See README for tested behaviours and limitations.

## Signing and secrets

Android Studio uses its standard development key by default. An existing development key can be selected using the `simplifyDebugKeystore` (legacy `stillDebugKeystore` also accepted) Gradle property in your local Gradle user settings. It must have alias `stilldebug` and development password `android`; this option is for local development, not release signing. Signing keys, local paths and build outputs are excluded from Git. Keep the signing key consistent when updating an installed app to avoid uninstalling it and losing tasks.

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

Settings → Appearance offers Calm, Harry Potter, Mountain, Beach and custom background/accent colours. Presets and custom extremes are checked for foreground contrast, persistent selection, invalid-input preservation and widget RemoteViews tint application. Previews are saved separately as local deliverables; no phone screenshots are published.
