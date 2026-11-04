# External-agent verification — 4 November 2026

Working-tree checkpoint, not a released version. Connection design 04 was explicitly approved by the user. No version bump, phone product update or push was performed.

## Results

- All product debug and Android test APKs build offline successfully.
- 49 isolated synthetic verification groups passed on API 35 emulator: protocol/schema validation, identity/scopes/revocation, privacy, log recovery, Future failures, profile/check-in/audit tools and exact production connection/diagnostics screens.
- 41 Simplify integration groups passed on emulator, including real cross-UID native calls and consent, retry receipts, stale document revisions, grant separation and headless life tools.
- 7 Savour integration groups passed in the preceding unchanged-domain checkpoint.
- After the owner enabled debugging, S24 SM-S921E (RZCY90G4CLH) became authorized. The exact current isolated verification APK installed successfully and all 49 synthetic groups passed, including production connection/diagnostics screens, grant identity/revocation, failure logging, and headless life tools. Only fixture storage was used; no personal data or live network. The main product APK was not updated and its complete cross-app workflow is not yet verified on the phone.

Raw local logs: work/external-tools-focused-s24.log, work/external-tools-focused-emulator.log, work/external-tools-emulator.log, work/external-tools-savour.log and work/agent-tools-build.log.

## Implemented behavior

Native Android MCP custom transport and model-independent client SDK; default-deny certificate-pinned scopes, consent/disconnect, public add-on metadata, direct supported tool execution, paged redacted diagnostics. Profile/check-in/audit tools preserve provenance and unknown values. Document retry receipts are checked before stale revisions. Future failures are observed without swallowing errors.

## Acceptance still open

Full installed-product S24 end-to-end tests, manual visual QA beyond automated UI checks, standard HTTP/stdio and vendor adapters, single-app package migration/activation, remaining headless photo/event/model adapters, conflicting request-ID argument fingerprinting and transport load testing. No universal installed-agent compatibility claim. Logging cannot guarantee durable capture on power loss, failed storage or unreported OS termination; third-party agents control their own logs. Natural-account save does not infer structured activity corrections automatically.

## Build fingerprints (SHA-256)

- `app/build/outputs/apk/debug/app-debug.apk`: `d69cec9c00e944464f8f39901c8966d281b38260a586f12ca33aa3aa030e2b21`
- `verification/build/outputs/apk/debug/verification-debug.apk`: `57b2a86059a553cfcc4c8cb6f4d9596dbda914d6b4f04efc74cb5df00d00a80a`
- `savour/build/outputs/apk/debug/savour-debug.apk`: `7043a0df67ffb6fe7710ad20fd569a9e6b546dc821cde2a81182956e2ab44499`

## Main installed-app S24 follow-up

Owner explicitly requested installation and end-to-end verification. Simplify app.still updated in place successfully on S24; no uninstall/clear-data. Added a dedicated phoneSafe instrumentation route, first verified on the disposable emulator, then run on the S24. All 5 groups passed on both: real cross-UID default-deny discovery; actual production consent/caller verification and narrowed scopes; canonical task create/read/unchanged retry; live revocation and separately scoped redacted diagnostics; exact fixture cleanup. Only a UUID-named unscheduled task and the verification client grant were temporarily changed. Notes, documents and check-ins were not overwritten. The normal destructive emulator suite was not run on the phone.

Logs: work/phone-safe-build.log, work/phone-safe-emulator.log, work/phone-safe-s24.log. Product remains development version 0.9.0/code10; product APK hash above remains valid (only instrumentation changed). This verifies the native adapter workflow, not universal vendor compatibility, calendar/model/purchase flows or every package. No push performed.
