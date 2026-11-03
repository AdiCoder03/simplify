# Simplify

Version 0.5.0 — a native Android assistant for reminders, built first for the Samsung Galaxy S24 (Android 12+).

Tell **Ask Simplify** what you need. It can create, list, reschedule, complete, snooze, remove and restore tasks, and remember your default reminder time and snooze duration. It chooses supported defaults and shows assumptions in its receipt.

## Colours and themes

Open **Settings → Appearance** to choose **Calm**, **Harry Potter**, **Mountain** or **Beach**. Each has its own palette and original vector artwork; Harry Potter adds serif headings with midnight, parchment and gold colours. The selected theme applies to the home screen, editor, agent, alarm screen, controls and voice widget. Existing widgets update immediately when the theme changes.

**Your own colours** offers background/accent swatches and six-digit hexadecimal input. Custom palettes calculate readable text, secondary colours and primary-button text automatically. Themes are saved locally and survive restarts. Changing appearance never changes reminders, account credentials or capture preferences.

## Agent-first capture and voice widget

The large green home button opens **Ask Simplify** when an agent is connected. With no agent it opens **Add a reminder**. The separate small assistant button has been removed. In **Settings → Use manual reminder button**, choose manual capture even with an agent connected. AI connection and model controls remain in Settings.

Add **Talk to Simplify** from **Settings → Add voice widget to home screen**, or long-press the launcher and choose **Widgets → Simplify**. Tap the widget, speak, and the recognized request is sent automatically to the agent. Cancel speech to send nothing. The app opens visibly for capture and results; it does not listen in the background. With no agent connected, speech fills the manual editor for review and Save. The widget deliberately uses a connected agent even when the main button is set to manual.

Try “Remove my stretch reminder” or “Restore my stretch reminder tomorrow at 8 am”. Agent removal stops that reminder and its recurring series while retaining a recoverable record. Removed tasks are hidden from normal lists; ask to list removed reminders or restore one. They remain in local storage and a bounded set is included in AI context for restoration. Permanent erasure is not an agent tool. The widget supports the same bounded task tools as the app; arbitrary control of other apps is not implemented.

Voice recognition uses the installed speech provider, which may process audio online. If it is unavailable or cancelled, no agent action is submitted. The widget uses native [Android AppWidgetProvider and RemoteViews](https://developer.android.com/develop/ui/views/appwidgets).

## Connect ChatGPT

Open **Ask Simplify → settings → Continue with ChatGPT**. Sign in and approve plan usage in your browser, then return to Simplify. No API key or hosted backend is required. This implements the official [Sign in with ChatGPT](https://developers.openai.com/cookbook/articles/sign-in-with-chatgpt) personal-app flow. An eligible account and available plan allowance are required; models come from your account's model list. Live authorization and inference remain unverified pending testing on the owner's S24.

The app runs on your phone; AI inference runs online. On each AI request, Simplify sends your request, current task context (up to 150 open tasks), saved defaults, up to 30 recoverable removed tasks, timezone and recent completed conversation turns to OpenAI. Tasks and history are stored locally. OAuth credentials are encrypted using Android Keystore; backup is disabled. Signing out clears local credentials and attempts server-side revocation; task history remains. No analytics or shared API secret is included.

Try “Remind me to stretch tomorrow at 8 am”, “Move my stretch reminder to 9 am”, “Use 15 minutes for snooze”, or “What reminders do I have?”

Without a connection, **Add a reminder** supports timed offline commands and a date/time picker. Ask Simplify also handles a limited set of timed offline commands and labels offline mode.

## Alarm setup on your S24

1. Install the supplied development APK. Keep the same signing key for future updates.
2. Open **Setup & alarm settings**. Enable notifications, exact alarms and full-screen alarm access.
3. Allow alarms through Do Not Disturb. Exclude Simplify from Samsung Sleeping / Deep sleeping apps; choose Unrestricted battery use where available.
4. Choose alarm volume and vibration. Simplify sets system alarm volume to your chosen level when ringing; that volume remains afterward.
5. Run **Test alarm in 30 seconds**, lock your phone and verify sound, Done and Snooze. Repeat with the ringer silent and DND allowing alarms.

Saved reminders work without internet. A powered-off phone cannot ring. Reopen Simplify after force-stop; unlock once after reboot. Physical S24 delivery and long-term reliability need testing before relying on this development build.

Offline examples: “Read in 20 minutes”, “Call mum tomorrow at 9 am”, “Stretch every day at 8 pm”. Other text entered through Add becomes an inbox task without an alarm. Daily reminders preserve their local-time anchor after snoozing. Missed daily occurrences coalesce into one outstanding reminder. One-shot reminders use absolute instants; timezone changes do not move an already scheduled occurrence.

## Reliability and scope

AI produces a structured plan. Every action is checked locally before the entire batch is saved. Unknown tools, invalid dates and stale references are rejected. Request receipts prevent duplicate task creation on retry. Task changes and receipts are committed together; alarm registration follows separately and failures are reported. Only a fully completed AI response can trigger actions. A stale task snapshot can trigger one automatic replan.

Tools are limited to task management and two preferences. Calendar integration, third-party app control, purchases, message sending, richer recurrence and export/restore are not implemented. Uninstalling deletes local data.

## Development and verification

Use Android Studio, JDK 17 and Android SDK 35. Build with `./gradlew assembleDebug assembleDebugAndroidTest` (`gradlew.bat` on Windows). No third-party runtime dependencies are required.

The final build passed **17 integration groups** on an API 35 emulator, including actual alarm delivery, validation, duplicate protection, encrypted storage, mock OAuth/refresh and completed-response handling. Browser sign-in launch was verified. Live subscription authorization and inference are **not yet verified**; the owner chose to test on their S24.

- [Architecture and extension guide](docs/ARCHITECTURE.md)
- [Build and test instructions](docs/DEVELOPMENT.md)
- [Test report](docs/TEST-REPORT.md)
