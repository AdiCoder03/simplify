# Local failure logging

4 November 2026 working tree. User requirement: if anything in the project fails, log it. This is an implementation/evidence contract, not a promise that every OS/hardware failure can be captured durably.

## Coverage

`DiagnosticsApplication` initializes a private `FailureJournal` for each product APK. Main-source exception catch sites record metadata, including handled/recovered failures and failures followed by successful fallback. An uncaught-Java handler records the event and delegates to Android's original handler; it does not swallow crashes. On next startup, available Android historical crash/native-crash/ANR/resource-related exit reasons are recorded without loading trace text.

Non-exception paths additionally cover alarm permission/scheduling failures, speech-recognition/TTS callbacks and return codes, Health Connect callback/unavailable errors, HTTP status failures, MCP protocol/authorization/tool errors and native transport replies. Future callbacks/false-status returns must be explicitly instrumented and tested; a catch-site audit cannot discover all semantic failure paths.

`node scripts/check-diagnostics.cjs --write` audits product main-source catches and regenerates [FAILURE-COVERAGE.json](FAILURE-COVERAGE.json). New unlogged catches fail the check. Known nonfailures are explicitly marked `diagnostics:expected` (browser callback polling and discovering an uninstalled add-on). Logger internals protect against recursion and use a sanitized Android-log fallback. The standalone deterministic language parser has no caught-exception sites.

## Stored metadata

- Random failure ID, timestamp, component, operation and stable error code.
- Exception class and up to eight class/method/line frames; no source paths or Throwable message/cause text.
- A canonical UUID correlation when supplied, never arbitrary request text or JSON-RPC IDs.
- Retention/drop count and a persistence-failure indicator.

No tokens, authorization headers, raw user requests, notes, photo/audio content, URLs, model output, account claims or arbitrary exception messages are stored. Existing diagnostic-file reads whitelist metadata fields so an unexpected `message`/extra field is not exported. Normal task/document/action journals have their existing separate retention policies; this logger does not replace them.

## Bounds, failure recovery and privacy

The local journal uses AtomicFile, a process-wide lock, at most200events, a384k-character storage bound and14days of phone wall-clock retention. Older/count-limited events rotate;14days is a maximum retention window, not a guarantee every event remains that long. Diagnostic corruption produces a safe recovery event. Temporary write failure retains a bounded in-memory snapshot and a sanitized Android log entry; pending metadata can persist when storage returns.

The journal is private, in the app's no-backup directory. There is no analytics service or automatic upload. Native client SDK errors use sanitized Android log codes rather than installing a global crash handler into an unrelated agent app. Preferred agents control their own logs and data processing; Simplify cannot log every failure inside someone else's application.

If disk is unavailable, a process is killed before persistence, memory is exhausted, power is lost or Android supplies no exit record, durable capture cannot be guaranteed. Logger failure must not replace the original operation result/crash. Available history is recorded on restart, not misrepresented as real-time crash delivery.

## Approved access and UI

Connection design04 was approved by the user. **Settings → Diagnostics** is implemented as a deliberately opened, theme-aware page. It reads local metadata, paginates, copies/shares only the displayed redacted page and supports an explicit confirmed Clear action. It creates no home attention feed or repeated notification. External agents need the separate `diagnostics:read` grant and use `get_diagnostics(cursor?,limit?)`, at most30records per page. An expired/rotated cursor fails clearly; restart from the newest page.

Granting reminders, learning or routine access does not grant diagnostics access. No external clear-log tool is exposed. Explicit UI clearing affects the failure journal only; notes, reminders, goals, grants and photos remain separate.

## Extension checklist

For each new failure path: assign a stable component/operation/code; record at the boundary that knows the failure occurred; retain the original user-visible error/fallback semantics; pass a safe UUID when available. Never pass user content into metadata fields or log `exception.toString()`/raw stacks. Include handled fallback failures. Test the caller's error result and the redacted event, then run the source audit, emulator tests and the appropriate isolated/real phone checks.

## Executor observation and source audit

DiagnosticExecutors observes submitted/scheduled Future failures while preserving caller exceptions and cancellation. The source guard rejects unobserved executor construction in product code. Current audit: 195 logged catch sites, 3 expected-control-flow sites and 16 logger-self-protection sites. This is source coverage, not proof of every runtime path.

Current source-guard checkpoint after domain-store repair:198 logged catch sites,4 expected-control-flow sites,16 logger-self-protection sites. Missing optional legacy owners are expected discovery; actual record-service binding failures are logged.

## Search/location checkpoint — locally verified, device pending

WEB01/WEB02 implemented in source: hosted search with verified source links, precise expected-location windows and coarse current-city permission flow. Latest52full emulator and49isolated groups pass. HTTP400 input/parameter issues corrected; streamed tool/citation preservation added. Final live account proof and S24 installation remain pending because the device disconnected after becoming unauthorized. No live-search success is claimed. MEAL01/MEAL02 record dynamic nutrition/craving/cuisine/culture planning and supplements/reminders; not implemented. See [current evidence](WEB-SEARCH-VERIFICATION-2026-11-05.md).
