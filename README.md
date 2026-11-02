# Still — personal Android assistant foundation

Version 0.2.0. Built for Android 12+; intended first device: Samsung Galaxy S24.

## Interface update

The home screen now highlights the next reminder, groups tasks into Upcoming / Inbox / Done, and keeps Add a reminder within easy reach. A keyboard-aware bottom sheet supports text and voice capture. Routine saves confirm without a blocking dialog. Task completion animates briefly and preserves the scroll position; draft text and selected tab survive activity recreation. Animations respect Android's animation setting. Setup details and the test alarm are available under the top-right settings icon. All icon actions have 48dp touch targets and accessible labels.

This is a working native reminder app foundation, not yet a general AI agent. It contains no network permission, API key, account, analytics or remote notification dependency. Spoken input is delegated to your installed speech provider, which may use its online service despite the offline preference.

[Development and screenshots](docs/DEVELOPMENT.md)

## Install and start

1. Transfer `Still-debug.apk` to your phone and open it. Permit that source to install this app if Android asks. This is a privately signed development build, not a Play Store release.
2. Open Still → **Setup & alarm settings**.
3. Enable notifications, Alarms & reminders, and full-screen alarm access. Ensure Do Not Disturb allows alarms.
4. In Samsung App info → Battery, choose Unrestricted if available. Check Background usage limits and keep Still out of Sleeping / Deep sleeping apps. Labels vary with One UI version.
5. Pick an alarm volume and whether to vibrate. At each alarm, Still sets the **system alarm volume** to your selected level; it does not change ringer volume or DND rules. The volume remains at the selected level after the alarm.
6. Use **Test alarm in 30 seconds**, lock the phone, and verify the sound and notification. Tap Done to stop; Snooze pauses it for ten minutes.

The app cannot grant its own Android permissions or install itself on your phone. A powered-off phone cannot sound an alarm. Force-stopping the app cancels its ability to run until you reopen it. After a reboot, alarms restore after the first unlock. Missed reminders then become due immediately. Do not treat this first build as a sole safety-critical or medical reminder.

## Commands supported offline

- `Remind me to drink water in 20 minutes`
- `Leave in 2 hours`
- `Call mum tomorrow at 9 am`
- `Read at 21:00` — next occurrence, using the phone's timezone
- `Stretch every day at 8 pm`
- Any other text becomes an inbox task **without an alarm**. The app says so explicitly. Use **Set time** to schedule it. It never invents a deadline.

Type a task then choose **Choose time** for an arbitrary date. Marking a daily occurrence Done schedules its next occurrence; snoozing preserves its original daily time. Delete removes the recurring series. Daily occurrences missed for several days are coalesced into one outstanding reminder.

## On-phone acceptance checks

Use ordinary, non-critical tasks until these pass on your actual phone.

| Check | Expected result |
|---|---|
| Screen locked, app not visible | Alarm sounds; full-screen view or high-priority notification appears, depending on Android state and settings |
| Ringer silent, alarm permission enabled | Alarm audio uses the alarm stream at the chosen volume |
| DND with alarms allowed | Alarm audible |
| DND blocking all interruptions | Not guaranteed audible; change DND rules and retest |
| Wi-Fi and mobile data off | Typed task scheduling and alarm delivery still work |
| Two tasks due together | Both retained; acknowledging one leaves the other active |
| Snooze then Done on a daily task | Snooze pauses ten minutes; next daily occurrence keeps original local time |
| Restart and unlock before due | Saved reminder restored |
| Restart with overdue reminder | Restored reminder delivered after unlock |
| Remove exact-alarm or notification permission | App reports setup needed and does not claim the reminder is armed |
| Force-stop then reopen | Saved reminders re-registered; test again |

## Implementation and extension points

- `TaskStore`: durable private JSON in SharedPreferences, synchronous commits, schema isolated from the UI. Storage failures preserve existing data and surface an error rather than resetting it.
- `CommandParser`: bounded, offline command interpreter; plain Java and independently testable.
- `AlarmEngine`: exact user-visible `AlarmManager.setAlarmClock` registration, cancellation, snooze and daily recurrence.
- `AlarmReceiver`: validates deliveries against current task state to reject stale triggers.
- `AlarmService`: foreground alarm audio, optional vibration and private ongoing notification. Restarts restore ringing state. Two-minute alarm-clock watchdog retries active reminders if the service disappears.
- `RestoreReceiver`: restores alarm registrations on reboot, updates, time changes and exact-alarm permission grant. It does not start a media service directly from boot.
- `MainActivity`: capture, speech input, task list and setup.
- `AlarmActivity`: locked-screen acknowledgement, with queued simultaneous reminders.

One-shot reminders are stored as absolute instants. Daily reminders retain local hour/minute for their next occurrence; an already scheduled occurrence remains at its absolute instant if you change timezone. DST gaps use Java time's next valid local time. Native permission/channel changes can invalidate reminders between app visits; no continuous background readiness monitor is claimed.

The next useful modules are: a pluggable AI interpreter with structured actions and saved defaults; calendar integration; richer recurrence; export/restore; action history; and background health checks where Android permits. Keep AI interpretation separate from alarm execution. Never embed a shared provider secret in a distributed APK.

## Build

Open this folder in Android Studio with JDK 17 and Android SDK 35 installed. Sync Gradle and use Build APK(s). Android Gradle Plugin 8.7.3 and the included Gradle 8.9 wrapper are specified. This project has now built successfully with the standard Gradle wrapper, including an offline rebuild after dependencies were cached.

The original APK was built directly; the updated supplied APK is built with Gradle. Its manifest targets API 35 and minimum API 31. The local development signing key is retained in this chat's `work/` directory, outside the source archive. The configured local Gradle user home sets `stillDebugKeystore` so Android Studio builds reuse this key. Other machines use their normal debug key unless this property is configured. Do not uninstall a data-bearing build merely to switch keys without first implementing export/restore.

The tone is an original generated WAV asset. Java implementation uses Android platform APIs without third-party runtime dependencies.

## Verification completed here

- Ten JVM parser checks passed: relative time, tomorrow, recurrence, noon, midnight, unscheduled text, past-time rejection, invalid-time rejection, next occurrence and DST calendar arithmetic.
- All Java sources compiled against Android API 35; Android resources and manifest linked; D8 produced dex bytecode.
- APK alignment and cryptographic signature verified.
- Android Studio Rabbit 2 installed locally and the Still project opened (confirmed by the user).
- Gradle `assembleDebug` and `assembleDebugAndroidTest` succeeded. Standard wrapper offline build succeeded.
- Android API 35 x86_64 emulator: app installation and launch, UI screenshots, and five custom instrumentation test groups passed. These cover durable storage, inbox behaviour, actual AlarmManager delivery, foreground-service startup and audio-error checks, snooze, completion, daily anchors, overlapping reminders and the restore path. Test-created tasks are cleaned up before the runner exits.
- A screen-off test with DND allowing alarms displayed the full-screen alarm; Android audio diagnostics showed alarm-stream playback active and unmuted.
- A reminder entered through the UI survived an actual emulator reboot, re-registered without reopening Still, then fired with screen off, network disabled and DND allowing alarms. The full-screen reminder and active, unmuted alarm playback were verified; tapping Done stopped its foreground service.
- Testing exposed an Android 15 audio-focus timing issue. Alarm playback now waits for foreground-service publication, retries denied focus, and responds to focus changes.
- Physical Galaxy S24 behaviour, Samsung battery restrictions, actual speaker loudness and long-duration reliability remain **unverified on your phone**.

The custom runner can be invoked with `adb shell am instrument -w app.still.test/app.still.StillInstrumentation` after installing both debug APKs and granting notification/exact-alarm access. Use a disposable emulator: it removes tasks beginning with `TEST · ` before and after execution. It reports five integration groups rather than JUnit test cases.

Backups, calendar sync, general AI execution and app-store publication are not included in this version. Uninstalling deletes local tasks.
