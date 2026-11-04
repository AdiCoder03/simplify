# Recovery checkpoint — 4 November 2026

Scope: R01/R02 recovery, AI01/AI04 regressions, care/reflection foundations and LIFE07's user-directed narrative night capture. Working tree is uncommitted on top of `dbccc27c4641674b011bcafd304a93606eaf1c14`. Not a release or sign-off for all draft features.

## Changes made in this work session

1. Fixed an extra closing parenthesis in `ToolCatalog.list_updates` that prevented Java compilation.
2. Fixed `ImageShareActivity` chaining `Intent.setClipData`, whose return type is void. Clip data and URI grants are now applied separately.
3. Made `ResponseStream` preserve text by output/content index when a completed response omits all or some streamed text. Terminal text remains authoritative; stream deltas are used only after successful completion. Terminal source/tool metadata is preserved. Refusal, incomplete/failure, interrupted streams, excessive text and invalid/conflicting indexes reject the result.
4. Added an isolated `verification` module, compiling an explicit selection of the production source files into a disposable synthetic test harness. It has no launcher, network permission, product storage access or real account connection. It is a developer test artifact, not an optional user feature or another required app.
5. Replaced the obsolete mandatory food-UI-switch test with a real signed food-data search and an assertion that the answer renders in Simplify. Requests have unique fixture IDs to avoid matching old journal results. This verifies the transitional draft; it does not complete single-app data migration.
6. Fixed Savour's menu test to wait up to five seconds for the accessibility popup window. Main-thread idle is not sufficient to guarantee a new accessibility window is available. No Savour interface design was changed.
7. Extracted morning canonical persistence into `life/MorningCheckIn`. Failed primary saves propagate and stop planning navigation; failed optional update indexing no longer misreports an already saved note as lost. Longer notes can be preserved with indexing explicitly incomplete. The existing draft morning layout was not redesigned. The emulator UI test verifies a real save and injects a corrupt synthetic journal to prove the planning screen does not open after save failure; it restores valid state afterward.
8. After the user's design correction, added a pure `coach/CarePolicy` boundary: broader attention belongs in night/weekly/requested reviews, never ordinary home; active focus is bounded at two. Added caring/non-perfection guidance to online coach context and tool instructions. This is policy preparation, not implemented home behavior or proof of live model tone.
9. Added `life/ReflectionStore` to the existing life journal with additive legacy-data initialization, unscored explicit self-report, local save/edit/read/delete and retry-safe receipts. New reflection tools validate exact source words, bounded reads, independent tool batches and explicit deletion. Raw reflections are not added to automatic planning context. There is no new scheduler, notification or automatic profile/goal change. Approved night/weekly interface integration remains pending.
10. Applied the user's subsequent Revision03: night capture now has one text area, a mic, short topic guidelines and one save action, without activity/social/reflection fields, switches, optional labels or the crowded horizontal section tabs. Removed the morning “AI is optional” label. Multiline morning/night notes align at the top and retain up to6,000 characters. `NightCheckIn` changes only the saved narrative, preserving unmentioned legacy totals/attendance/feedback. This does not implement complete agent extraction from that narrative.

## Observed results

| Check | Environment | Result | What it does not prove |
|---|---|---|---|
| `assembleDebug assembleDebugAndroidTest --offline` | Local JDK17/SDK35, existing app/savour/stride/grove modules | Passed after the two compile repairs | New domain features do not gain coverage merely by compiling; Stride/Grove have no completed independent suites |
| Simplify full integration runner | Disposable API35 x86_64 emulator | **34 groups passed** after the final Revision03 night UI and care-guidance changes; UI tests verify removed fields, speech control, one daily narrative and legacy log preservation | No real ChatGPT, microphone, Health Connect synchronization or normal S24 integration proof |
| Savour full integration runner | Same disposable emulator, sequentially | **7 groups passed** after bounded accessibility wait | No live ordering/checkout or complete food migration |
| Isolated synthetic verification | Emulator | **30 groups passed** | No actual local-model generation or real network inference |
| Same isolated verification APK | Physical Galaxy S24 | **30 groups passed**; harness removed afterward; morning records used only harness-owned synthetic storage, cleaned afterward | Product app was not upgraded; does not prove the normal check-in UI/live planning workflow |
| Installed master version read | S24 package metadata | `app.still`, version0.9.0/code10 | Does not establish all settings/permissions or exact installed source |

## Focused regression groups

1. Delta-only structured plan survives successful thin completion.
2. Terminal text wins without duplicated streamed text.
3. Text-done event replaces accumulated partial deltas.
4. Interleaved numeric output/content indexes recover ordered text.
5. Partially populated terminal output keeps other streamed content.
6. Invalid indexes and conflicting tool/text indexes reject output.
7. CRLF SSE framing and comment keepalives work.
8. Terminal incomplete status rejects otherwise usable text.
9. Connection ending before completion never exposes a plan.
10. `[DONE]` alone is not successful completion.
11. Failed/incomplete/error events reject an accumulated valid-looking plan.
12. Streamed refusal blocks fallback text.
13. Terminal refusal blocks actions.
14. Empty/oversized text rejects output.
15. Completed source metadata remains intact.
16. Mock strict provider parses the thin completion using empty synthetic context and `store:false`.
17. Battery policy rejects29%, allows30% when other conditions permit, rejects missing battery state.
18. Battery saver/severe thermal state blocks local inference eligibility.
19. Actual morning canonical persistence/retries/date replacement in an isolated journal, with no model.
20. Failed primary save prevents optional processing and does not return success.
21. Index failure preserves the committed note and reports indexing incomplete.
22. Long-note save/input bounds distinguish preserved content from unsupported indexing.
23. Pure care policy hides broader attention on home and permits night/weekly/requested reviews, with at most two active pursuits. This tests policy, not implemented home integration.
24. Reflection journal initialization preserves existing facts/check-ins.
25. Reflection edits/retries keep one daily entry per review kind, preserve creation time and do not modify moods/goals/facts.
26. Invalid future dates/kinds/blank/oversized reflections do not mutate canonical state.
27. Deletion retries are safe; retrying an old save cannot resurrect a deleted reflection.
28. Reflection tool exact-quote/read/delete validation and rejection of mixed tool batches, using only harness-owned synthetic stores.
29. Narrative night save/retry/edit preserves old activity totals, social logs and metadata.
30. A new narrative never invents zero activity, absent social attendance or mood scores; invalid oversized saves preserve existing state.

The battery tests exercise the policy function only. Runtime shutdown when battery drops, actual process behavior, model installation and inference remain AI03–05. Tests of provider parsing do not execute or create a real reminder.

## Reproduction

```text
gradlew.bat :verification:assembleDebug --offline
adb -s <serial> install -t -r verification/build/outputs/apk/debug/verification-debug.apk
adb -s <serial> shell am instrument -w app.simplify.verification/app.simplify.verification.VerificationRunner
adb -s <serial> uninstall app.simplify.verification
```

The explicit `<serial>` must select the intended emulator or S24. This isolated runner is distinct from the product integration runners. **Never run `SimplifyInstrumentation` or `FoodInstrumentation` on personal phone data.** They are only for disposable emulators. Require a successful build exit before installing any APK and inspect the instrumentation result, not just the adb exit code.

## Fingerprints of tested artifacts

SHA256, taken after the final parser change and successful focused checks:

```text
app/src/main/java/app/still/auth/ResponseStream.java
0ca761083c83dafe3d7d575422db5db096461c57a3acb8c56ed3c8dab490eab4

app/src/main/java/app/still/life/MorningCheckIn.java
ecfc6b19411c53aa2501dcd8d6ca77818d25c3a79761781fbbef130777ec7b2a

app/src/main/java/app/still/life/ReflectionStore.java
af5986fef385fa13d6ffe0fe687f12c3abce597a8f2e37ff72ff34aa082add23

app/src/main/java/app/still/coach/CarePolicy.java
5faf832b00e5bf857f548d1ba967d42bfdc1fb45dd59f6aec004635bc9b83add

app/src/main/java/app/still/life/NightCheckIn.java
9910c8c0f1cd130e07d47b784593e84396055f369e2a21bf15f22b59e46e164e

verification/build/outputs/apk/debug/verification-debug.apk
3ba4db2702af8b192deec07dc486ca9c45cf322b69efacd790c738efc8977339

app/build/outputs/apk/debug/app-debug.apk (emulator development build)
6776d50419474160cccd6a7845ca9290698ad15e0c7c20b5fc664a6da3c76996
```

## Interrupted-source inventory and remaining gates

Modified baseline files cover Gradle/manifest wiring, agent/UI entry points, stream parsing, alarm restore and tool schemas. Untracked draft groups are `updates`, `local`, `media`, `domains`, shared ledgers/fitness/learning/media/UI/bridge, companion services, and the Stride/Grove modules. Documentation and this verification harness are additional local work. All are preserved; nothing has been discarded, committed or pushed in this recovery session.

These drafts still need behavior/privacy/migration tests. [Revision03](DESIGN-REVISION-03.md) records the exact requested night-form simplification; it was implemented locally and visually inspected using a synthetic emulator screenshot. Other home/package/portrait designs are not implicitly approved. No new master APK was installed on the S24 because the working tree also includes unapproved draft interfaces. On-device evidence is the isolated harness, not a newly deployed user-facing release.

Final synthetic logs are retained in workspace `work/checkin-focused-emulator.log`, `work/checkin-focused-s24.log` and `work/checkin-integration-emulator.log`. A synthetic emulator preview is `work/night-check-in-preview.png`. These are local test artifacts, not personal phone captures or published assets.

Next: obtain the design decision, implement single-app package boundaries and migrate data safely; then verify the real structured agent/morning workflow on the S24. Keep AI01/AI02 and R04/R05 open until those integrated checks pass.
