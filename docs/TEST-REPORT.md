# Verification — 0.3.0

Final Gradle debug and test builds succeeded on 2 November 2026. Both APKs installed on an Android API 35 x86_64 emulator. The native runner reported **13 integration groups passed**:

1. Persistent storage and unscheduled inbox.
2. Real AlarmManager delivery and foreground alarm service.
3. Snooze and completion.
4. Daily recurrence preserves local time.
5. Overlapping reminders and restore.
6. Agent batch validation, stale-context rejection and duplicate protection.
7. Storage failure isolation and truthful delivery warnings.
8. Saved preferences, snooze, recurrence and tool boundaries.
9. Streaming completion, interruption and quota failure.
10. Mock subscription provider, model discovery and transport boundary.
11. Cryptographic OIDC signature, issuer, audience, nonce and expiry.
12. Real loopback callback, PKCE, state and duplicate-parameter rejection.
13. Mock OAuth exchange, real encrypted Android vault, refresh rotation and logout.

The assistant screen also created a real timed reminder through its offline path. Continue with ChatGPT opened the official browser login page. No real credentials or consent were entered. Live sign-in and inference remain unverified; the owner elected to test on their S24.

Earlier checks verified screen-off alarm playback with DND allowing alarms and actual emulator reboot restoration followed by offline delivery. Physical S24 behavior, speaker loudness, Samsung restrictions and long-duration operation remain unverified.

Mocks use synthetic tokens and an isolated test vault. They establish protocol and failure handling, not production account eligibility or service acceptance.

## Simplify rename — 3 November 2026

Version 0.3.1 builds successfully and passes all 13 emulator integration groups. Refreshed home, editor, alarm and assistant screenshots show Simplify. Android update identity and credential/storage identifiers remain compatible. The S24 disconnected before this update could be installed.

## Agent-first capture and voice widget — 0.4.0

All 16 integration groups passed on API 35. New checks cover recoverable removal/restoration, atomic invalid batches and duplicate deletion, rejection of removed alarm scheduling and stale notification revival, the agent/manual routing matrix, registered RemoteViews with a tap action, and synthetic speech results. Manual voice leaves the request for review; agent widget voice submits exactly once without a real account or microphone. A real widget was pinned to the emulator launcher and tapping it reached the expected unconnected manual capture path; the emulator has no installed speech recognizer, so actual audio transcription remains a phone check. Live ChatGPT inference still awaits account sign-in.

Physical S24 check: version 0.4.0 installed as an in-place update. The large Ask Simplify button appeared with the saved agent connection. Samsung offered a 3 × 1 widget, Add succeeded, and AppWidgetManager confirmed it bound to the Samsung launcher. Actual spoken requests and live model execution remain to be tested by the owner.

## Appearance — 0.5.0

The emulator runner passes 17 integration groups. New coverage checks preset and custom foreground contrast against surfaces and gradients, persistence, invalid-input rejection without changing the previous selection, safe unknown-theme fallback and RemoteViews tint application for every preset. Home screens for Harry Potter, Mountain and Beach and the dark agent screen were visually inspected. Existing task/voice/account checks remain passing.

The final 0.5.0 APK installed successfully as an in-place update on the connected S24; installed version was verified. Theme selection on the physical phone is left to the owner.
