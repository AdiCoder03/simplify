# Reliability and live synthetic planning — 4 November 2026

## QA06: existing assistant launch during instrumentation

The old test used startActivitySync for a singleTop assistant, assuming a new Activity. Emulator task logs showed reused top instances (launch result 3); attempts using new-task/multiple-task/document flags alone still returned the same instance and failed the new regression assertion. This establishes a harness reuse defect consistent with the prior hang; no original ANR trace proves a TTS deadlock, so that hypothesis is not presented as fact.

TestActivities now opens an owned standard MainActivity root, then launches the assistant above it using a unique intent/monitor and a 10-second Activity-monitor wait. It removes only test tasks when finished. The regression opens a second assistant with the first already open, checks distinct instances/tasks and verifies the original synthetic unsent draft remains unchanged. ComposerChecks and the audio-screen test use the helper. This bounds Activity creation monitoring, not every possible main-thread/network wait in the entire suite.

The 7-group focused suite passed on emulator and S24 after the harness repair (work/qa06-emulator.log, work/qa06-s24.log). QA06 is fixed for this reproduced launch/reuse path; unrelated future stalls require separate evidence. A streamed emulator APK installer also stalled; stopping only its identified installer command and using non-streaming installation succeeded. This was a development-tool failure, not a claimed app crash.

## Real structured planning, synthetic context only

Opt-in instrumentation mode livePlanning calls the existing production ChatGptProvider using the saved phone account, but constructs only synthetic contexts: no personal tasks, notes, documents, calendar, profile or chat history. The account wrapper keeps automatic model choice in memory; credentials stay in the app. This mode is separate from ordinary phoneSafe tests and never runs by default.

Two groups passed on the S24 (work/live-planning-s24.log):

1. A real model returned exactly one valid unscheduled create_task action with the synthetic title. Production validation/execution committed it once despite an unchanged retry, using an in-memory repository and test scheduler. No real alarm was scheduled.
2. A real model returned exactly one save_checkin action preserving the exact synthetic note/date/kind. Production LifeDataTools saved it once in a uniquely named test LifeStore. No activity or mood was invented; the test store was deleted in finally.

This proves real provider→structured parse→validators→isolated execution for these two cases. It does not prove normal coordinator execution with personal context, every planner tool, scheduled alarm delivery, local fallback or natural-account extraction into structured activity/social records. Failures are logged with sanitized type/status, not model output or tokens.

Official reference checked: [Structured Outputs](https://developers.openai.com/api/docs/guides/structured-outputs?api-mode=responses). Android launch references: [Instrumentation](https://developer.android.com/reference/android/app/Instrumentation), [tasks and back stack](https://developer.android.com/guide/components/activities/tasks-and-back-stack).

## Voice cancellation

Owner confirmed first-tap listening and cancellation work as expected on the S24. Code review separately found that onResults did not consume/check the current VoiceSession token: a late cancelled-session result could be delivered while a new session was listening. CoachAudio now calls acceptResult with the originating token and recording/closed state before processing words. The gate consumes a valid turn once, ignores stale results without consuming the current turn, and rejects stopped/closed input. A null result bundle becomes no words. Late irrelevant error callbacks are ignored before logging a current-turn failure.

Synthetic session-gate tests run on emulator and physical S24. They do not generate a real provider callback race or claim universal provider reliability. Owner feedback predates this narrow hardening patch; speech provider/permission/lifecycle matrix remains open. No interface redesign was introduced.

## Final verification and installation

- Offline app + test APK build passed (work/voice-session-build.log).
- Full emulator suite: 43 integration groups passed (work/voice-session-full-emulator.log).
- S24 in-place app/test update succeeded; 8 phone-safe groups passed (work/voice-session-s24.log), including launch reuse regression, synthetic task/grant cleanup, composer and voice gate.
- Diagnostics source guard passed: 198 logged catches,3 expected-control-flow,16 logger-self-protection. Whitespace checks passed.
- No personal store reset, document/check-in overwrite, purchase or personal speech recording was performed by these automated checks. Normal installed app left on Home. Version remains development 0.9.0/code10.

Final app APK SHA-256: b17bee985664621e8fe0517f39f06051864b4886e32c4c33cf99e088d1f30568
Final test APK SHA-256: 06a29755baea4561d16fbd9515953b443fee25fd32c6f49a73e56cf22730ab25

## Remaining gates

AI02 stays partial: broader normal request flow/coordinator context and tool coverage. UX06/UI06 remain partial for provider interruptions, permissions, lifecycle, widget and TTS matrix. Optional-package migration, local model delivery and other STATUS.md items are unchanged.
