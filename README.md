# Simplify

> New online-search/location source is locally verified; live/S24 acceptance is pending reconnection. [Search evidence](docs/WEB-SEARCH-VERIFICATION-2026-11-05.md).

> Current action-item status: [all 79 items](docs/STATUS.md). Development checkpoint: see [running backlog](docs/PROJECT-TODO.md), [implementation status](docs/IMPLEMENTED.md), and [latest verification](docs/EXTERNAL-AGENT-VERIFICATION-2026-11-04.md). This repository includes unfinished drafts. The one-app optional-package migration and new composer are pending; historical companion documentation below describes the existing architecture.

Version 0.9.0 — a native Android assistant for reminders, built first for the Samsung Galaxy S24 (Android 12+).

Tell **Ask Simplify** what you need. It can create, list, reschedule, complete, snooze, remove and restore tasks, and remember your default reminder time and snooze duration. It chooses supported defaults and shows assumptions in its receipt.

## Master assistant and separate food app

Simplify now delegates food requests to **Savour**, a separate installable app with its own private food history. Install **Simplify-debug.apk** first, then **Savour-debug.apk**, using the matching supplied signing identity. Say **“Open Savour”**, **“I’m craving something crunchy and spicy”**, or **“Savour, remember I loved crispy paneer from Pind.”** The companion opens with the complete food request and offers an explicit return to Simplify. Capture forms are reviewed before saving.

Savour stores dish/outlet-specific likes, dislikes, notes, confirmed craving tags and separately labelled name-based suggestions. It searches your saved memories and opens saved Swiggy/Zomato restaurant links. It does not yet fetch menus, import order history, place orders or pay. Full details are in [Savour’s guide](savour/README.md).

Explicit food commands can route locally without a cloud model. Simplify’s connected planner can select the same bounded tool for other food requests. Reminder requests retain precedence; “Remind me to order dinner tomorrow” does not launch the food app. The main agent button and voice widget are available when either a model or a trusted Savour companion is connected; the manual override remains available.

The apps exchange only a bounded request and a completion category through a signed, versioned Android handoff. Model credentials, payment information and Savour’s food database are not shared. The project has two independent APK modules in one repository, with a shared documented [handoff contract](contracts/food-handoff-v1.json).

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

The final build passed **34 integration groups** on an API 35 emulator, including actual alarm delivery, validation, duplicate protection, encrypted storage, mock OAuth/refresh and completed-response handling. Browser sign-in launch was verified. Live subscription authorization and inference are **not yet verified**; the owner chose to test on their S24.

- [Architecture and extension guide](docs/ARCHITECTURE.md)
- [Build and test instructions](docs/DEVELOPMENT.md)
- [Test report](docs/TEST-REPORT.md)
## Life, calendar and personal memory — 0.7.0

Open **Settings → Life & calendar**, or ask for “morning check-in”, “night check-in”, “weekly review”, “open my calendar” or “about me”. These explicit navigation commands work without a model. Natural calendar/profile/logging requests use the connected planner.

- Morning **09:00**, night **22:00**, weekly **Sunday 15:00** are editable starting schedules. Each routine can be disabled; weekly day/time, activity target, social gap and repeated-nudge frequency are configurable.
- Calendar access is granted on the phone. Choose a writable calendar once; create single, daily, weekly, monthly or yearly events. Birthdays use yearly all-day dates. Native calendar reminders are saved alongside events. Upcoming events can be included in AI context; disable that independently in Life settings. Event notification behavior belongs to the calendar app.
- Night check-ins save your account of the day, an optional daily physical-activity total and confirmed social attendance/feedback. Resaving replaces that day's total. Daily totals take precedence over separately logged workouts. Morning check-ins show calendar/reminders and can send your written plan to the agent for review.
- Weekly review uses the past seven calendar dates. No activity target is assumed; set your own to receive a below-target comparison. Optional Android 14+ Health Connect access reads steps and exercise duration in the foreground. Samsung Health must actually write data there. Health totals stay separate from manual totals; unavailable/empty records never mean zero activity.
- Social reminders start when the social goal is enabled, defaulting to 14 days without a confirmed log, with a seven-day repeat cooldown. Both are adjustable. A separate daily check still runs if morning/night/weekly check-ins are disabled. Calendar bookings never count as attendance.
- **About me** is a current, editable private Markdown document with attributed facts, preferences and optional validity dates. Add/edit/remove facts or export a copy. With profile learning enabled, saved check-in notes and existing profile facts are sent to the connected model for quoted updates. Manual edits made during a pending extraction take precedence. Removing a current profile fact does not erase historical check-in notes or exported copies.
- Event search resolves a matching dated travel city before your current-city fact. You can change the search date/city or explicitly request approximate current location. Only the resolved city is sent, never coordinates. Relevant interests and recent social feedback help rank suggestions.
- Live event lookup requires a connected model/account that supports web search. Results must link to an official BookMyShow/Misfits page present in response source metadata. Unsupported/failed searches show an honest message and official browse links. No booking/payment occurs.

Calendar, location and Health Connect are optional device permissions. Check-ins use their own gentle notification channel; exact-alarm/notification access is required, and DND can silence that channel. There is no background location or health surveillance. Raw Health Connect records are not sent to AI. App data remains in Android private storage; AI requests still use the online provider.

## Calm home and paired appearance — 0.8.0 / Savour 0.2.0

Both apps default to **dark mode**, independently of Android's system setting. Every preset—Calm, Harry Potter, Mountain, Beach and Ember—has distinct light and dark palettes. Switch mode in Simplify's **Settings → Appearance** or Savour's **Appearance** screen. Custom canvas/accent values are saved separately for each mode. Existing theme selection is kept; old custom colours remain available in the light palette. Native dialogs, fields, cards, system bars and the Simplify widget follow the chosen mode. Preferences belong to each app, so changing Savour does not unexpectedly recolour Simplify.

Simplify home is now a quiet illustrated space, not a schedule. Future reminders are tucked behind **Reminders**. An unfinished reminder that is due now surfaces **“How's it going?”** with Done and Snooze actions. Completed, deleted, inbox and future reminders do not demand attention. Home reassesses the moment while visible, without changing a draft mid-typing.

Type directly in the home message bar. The microphone fills a reviewable draft; sending uses the connected agent, or manual reminder capture when unconnected/overridden. The same compact bar appears in the agent conversation. While typing the mic hides, leaving a small send control next to the field, with an IME Send action. Home shortcuts are smaller and separated from the bar. Touch targets remain 48 dp. The scene contracts above the keyboard. Widget speech retains its existing automatic agent submission behavior.

## Friendly agent, documents and mood rhythm — 0.9.0

The microphone now stays at the **left edge** of the message bar while typing and after the keyboard is dismissed. Tap it to open audio mode. Your agent's face and friendly greeting appear in both text and audio views. Audio mode hides the chat transcript; tap to talk, cancel listening, and interrupt a spoken reply. Choose the name, greeting, face, installed voice and speaking pace in **Agent menu → Agent profile**. Voice uses your installed Android speech services and needs microphone permission on first use.

**Agent menu → Documents & goals** lets you view/edit the agent's attitude/personality/communication document and your goals, restore previous versions, open About me, and ask the connected agent to make a document change. **Monthly approach** shows a local reflection on the prior month's recorded outcomes and explicit feedback. It adapts the suggested support style without rewriting your goals or increasing reminder frequency. You can disable it or give feedback such as smaller steps or less pressure. Full product contracts: [Agent profile](docs/AGENT-PROFILE.md), [Voice and memory](docs/VOICE-AND-MEMORY.md).

Mood check-ins start every **3½ hours from 10:30 to 21:00**: 10:30, 14:00, 17:30 and 21:00. Change the interval/window, pause for 24 hours or turn them off in **Agent menu → Check-in settings**. Scores and notes are explicit self-report; missing check-ins are never treated as failure. Raw mood sharing with AI is separately off by default.

Completed casual responses with no actions are no longer retained locally by default. The current reply stays visible in memory; task/document/profile updates and action receipts remain durable. Enable casual retention if desired. Existing historical records are not silently erased. Pending/failed requests remain retryable.

Savour 0.3.0 has a cleaner search-first home with consistent gutters and spacing. The overflow menu holds restaurant/outlet filtering, liked-only selection, taste profile and appearance. The craving mic sits beside search; secondary controls no longer crowd the main page.
