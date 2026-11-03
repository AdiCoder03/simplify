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
