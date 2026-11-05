> Consolidated current status: [all action items](STATUS.md). Older dated sections below retain their original scope and are not current completion claims.

> Current external-agent checkpoint: [4 November verification](EXTERNAL-AGENT-VERIFICATION-2026-11-04.md). Historical counts below retain their original scope.

# Simplify — implementation and verification inventory

Audited: 4 November 2026 (Asia/Kolkata).

This document distinguishes implementation from proof. It is not a claim that every feature works on the phone. Read alongside [running backlog](PROJECT-TODO.md), [conversation audit](CONVERSATION-AUDIT.md) and [verification report](TEST-REPORT.md).

## Evidence boundary

- Last committed baseline: `dbccc27c4641674b011bcafd304a93606eaf1c14` (Simplify 0.9.0; Savour 0.3.0).
- Existing TEST-REPORT records **34 Simplify integration groups** and **7 Savour groups** passing on API 35 emulator. Those suites were not rerun during this documentation-only audit.
- Prior delivery record says both signed APKs installed as in-place S24 updates, version codes 10 and 3, preserving existing data. Installation alone does not prove each feature's physical behavior.
- The interrupted expansion is a modified/untracked working tree. It has no complete integrated build/test sign-off. Its source is not evidence of a delivered release.
- Interrupted-work handover records a real harmless S24 connection test succeeding after a streaming fix: model access and completed plain-text inference. This audit did not rerun that test. Real structured planning, visual inference, web search and local inference remain separate checks.
- No fresh phone test, compilation, installation, app-code change or push was performed for this audit.

## Historical implemented baseline

### Subsequent recovery checkpoint — 4 November 2026

The user requested work to resume after the audit. Two compile errors were fixed and the current integrated source builds. Current emulator suites pass **34 Simplify** and **7 Savour** groups, with food retrieval testing updated for the in-Simplify draft behavior. A new isolated developer harness compiles selected exact production sources: **30 synthetic regression groups passed on emulator and S24** for streaming/provider parsing, battery eligibility and independent morning-note persistence. It was removed from the phone afterward. Normal Simplify on S24 remains0.9.0/code10 and was not upgraded. No new interface was implemented or approved, and no source was pushed.

The streaming parser now also fills missing text at each output/content index instead of dropping other segments when terminal output is partly populated. This is parser verification, not proof of live structured execution or local native generation. Full scope, fingerprints, test repairs and limitations: [recovery verification](RECOVERY-VERIFICATION-2026-11-04.md). [Proposal02](DESIGN-PROPOSAL-02.md) replaces the first proposal following the user's feedback; the concrete revised layouts await confirmation.

Morning saving now separates canonical persistence from optional indexing. Save failure prevents planning navigation; indexing failure preserves and truthfully reports the saved note. The pure/service path passed the isolated phone/emulator checks, and the actual morning save/failure navigation passed the disposable emulator UI suite. The normal S24 app has not received this new code; its full morning/live-agent workflow remains pending. No new layout was implemented.

Following the user's revised direction, self-reflection persistence/tools and a caring focus/review policy were added and tested in the isolated harness on both devices. Reflections are explicit, unscored local records, separate from moods/facts/goals, with edit/read/delete/retry support and additive legacy initialization. Coach context includes caring guidance, but raw reflection history is not automatically included. No new notification schedule or automatic inference of traits/goals was added. The policy suppresses broader attention on the proposed ordinary-home surface; actual home/notification integration and live-model tone are not yet verified. Night/weekly reflection screens await approval and implementation. These are backend foundations, not a delivered phone reflection feature.

The user's next revision removed explicit optional labels and separate reflection/activity/social sections. The night screen now accepts one account with a short guideline, mic and save action. `NightCheckIn` preserves old totals/attendance/feedback when unmentioned; it never substitutes zero/false for missing details. The final **30 focused groups passed on emulator and isolated S24**, and the **34-group emulator UI/integration suite passed** with assertions for the new night capture. The screen was visually inspected using synthetic data. Full narrative extraction, weekly integration and normal-phone UI checks remain open. This exact requested simplification is implemented locally, not deployed to the user's normal S24 app or treated as blanket approval of other screens.

| Capability | Implementation evidence | Verification and limits |
|---|---|---|
| Native Android app and update identity | `app` module, Java, Android 12+, display name Simplify; retained `app.still` application ID | Existing build/test/install record; old identifiers preserve upgrade compatibility, not forgotten user-facing branding |
| Manual reminders and inbox | `CommandParser`, `TaskStore`, editor in `MainActivity` | Historical storage/parser/UI tests; timed and unscheduled tasks |
| Alarm delivery | `AlarmEngine`, receiver, foreground service, alarm UI, reboot/time restore | Emulator real alarm, snooze, completion, overlap, recurrence and reboot checks; physical loudness/Samsung long-run delivery still need evidence |
| Reminder lifecycle | Agent tools create/list/reschedule/complete/snooze/recoverably remove/restore; manual permanent deletion separate | Batch validation, duplicate receipts, stale context and failure handling tested historically |
| Recurrence and defaults | Daily reminder anchor, configurable reminder/snooze defaults | Broader recurrence exists for calendar events, not arbitrary reminder rules |
| ChatGPT subscription connection | OAuth/browser flow, Keystore credential vault, model discovery, streaming planner | Mock protocol/refresh/OIDC tests; later real text test described above; not universal proof of account/provider capabilities |
| Bounded agent execution | Schemas, validated plans, journal, atomic task changes, receipts, limited replan | Historical integration tests; no arbitrary phone-control/purchase/payment capability |
| Agent/manual primary capture | `CapturePreferences`, shared message bar, manual override and no-agent fallback | Historical routing tests; original large-button design superseded by text composer |
| Voice home-screen widget | `VoiceWidget`, `WidgetLaunchActivity` | Emulator routing/pinning and S24 launcher binding recorded; actual phone recognition/action completion still open |
| Always-visible left mic and compact send | `MessageBar` on home/text conversation | Latest baseline emulator tests require mic during/after typing; real phone IME/lifecycle checks pending |
| Calm non-calendar home | `HomeMoment`, `CalmScene` | Due unfinished reminder surfaces; future tasks stay behind Reminders. No daily/weekly wins or inferred focus engine yet |
| Themes and dark default | `AppAppearance`, `Themes`, `ThemeActivity`, original vector artwork | Calm/Harry Potter/Mountain/Beach/Ember each light/dark, mode-specific custom colors; contrast/persistence/widget tests. Appearance settings historically separate per APK |
| Calendar | `DeviceCalendar`, `CalendarEventSpec`, life tools/UI | Selected writable calendar; events/reminders, all-day birthdays, daily/weekly/monthly/yearly recurrence; emulator actual provider insertion/retry tests |
| Check-ins and weekly review | `LifeStore`, `LifeActivity`, `RoutineSchedule`, receiver | Configurable 09:00 morning, 22:00 night, Sunday 15:00 weekly; local notes/manual activity/social records. Phone schedule delivery not fully verified |
| Manual physical activity audit | `LifeAudit` | Seven-day dates; nightly total takes precedence over separate manual workouts; missing is not zero. User target optional |
| Health Connect adapter | `HealthBridge` | Foreground optional steps/exercise permission and reads; real Samsung Health data synchronization unverified |
| Social goal and feedback | Life records/audit/receiver | Default 14-day gap with configurable cooldown; confirmed attendance only. Actual notification flow needs phone test |
| Event discovery adapters | `EventDiscovery`, city/travel/location resolution | Official BookMyShow/Misfits source validation tested synthetically; actual live provider search/account support remains open |
| Editable About me | Sourced facts, validity dates, manual edit/remove, Markdown projection/export, `ProfileLearner` | Attribution and stale-edit guards tested. Real profile-learning inference still unverified; current-fact deletion does not erase historical notes |
| Agent personality/style/goals docs | `CoachStore`, `CoachActivity`, `CoachActions` | Editable canonical docs, bounded previous revisions, restore, model tool validation and stale-edit guard tested |
| Monthly adaptation | Local preceding-month outcome/feedback guidance | Rule-based, disableable, user-authored goals unchanged; not model training or proven goal improvement |
| Audio mode | `CoachAudio`, `VoiceSession`, voice UI and agent profile | Tap-to-talk/TTS, no transcript while speaking, profile/name/greeting/voice/pace settings; synthetic cancellation/late-result tests; real S24 audio remains pending |
| Mood check-ins | Coach store and routine scheduler | Explicit reports; defaults 10:30/14:00/17:30/21:00, configurable/pause/disable, raw mood AI sharing off by default; scheduling logic tested, phone delivery open |
| Casual conversation retention | `AgentJournal.transientReply` | Completed zero-action responses omitted from durable history by default, optional retention; action/failed/retry records retained. Historical data not automatically purged |
| Food memories in Savour | Dish/repository/matcher/UI and official ordering links | 7 historical companion groups; likes/dislikes, outlet-specific memories, confirmed versus suggested cravings, filters/menu. No actual order placement or checkout access |
| Signed companion handoff | Fixed target/signature/version/request validation | Real emulator round trip historically tested. This architecture is now superseded by the user's single-app/package direction |

## Interrupted implementation — present in source, not delivered as a verified expansion

All rows below remain outstanding in PROJECT-TODO.md. Do not move them to the historical verified table until the current acceptance gates pass.

| Draft work | Concrete source/evidence | Still missing |
|---|---|---|
| Completed stream delta handling | `auth/ResponseStream.java`; `ConnectionActivity` harmless diagnostic | Regression suite and actual structured planner/check-in proof. One historical real plain-text result is narrow evidence |
| Local Qwen fallback and router | `local/LocalModel`, `RoutedProvider`, `LocalAiActivity`; optional native source path in Gradle | Reproducible runtime packaging/model delivery, licenses, actual local S24 generation and guard/routing tests. Model/runtime files on dev machine are not a working phone feature |
| Classified updates | `updates/UpdateStore`, `UpdatesActivity` | Complete capture-path integration, dedup/corrections/retries and local/phone tests |
| Category reviews | `ReviewSchedule`, `ReviewReceiver`, alarm restore hook | Consolidate with existing reviews, verify defaults, reliable delivery and user-approved UI |
| Morning form refresh | New `LifeActivity.morning()` with local draft/save and optional plan | Approved design, persistence/lifecycle failures and full phone workflow |
| Curly-haired woman with glasses | Replacement native `AgentFace` drawing | User visual approval and verification in all relevant screens/themes |
| Main-app domain screens | `HubActivity`, shared `DomainScreen`, `DomainActions` tool schemas | Compile, validate tools, tests and migration from required separate apps |
| Signed companion data RPC | `CompanionData`, shared `DataService`, service adapters | End-to-end/idempotency/permission tests; now a transitional draft, not target package architecture |
| Fitness | `FitnessData`, shared ledger/forms; `stride` module | Individual set/unknown-value cases, progression, edits and complete integration/verification; separate APK direction superseded |
| Learning | `LearningData`, shared ledger/forms; `grove` module | Source export privacy, dependency deletion, sharing and tests; separate APK direction superseded |
| Temporary photo context | `ImageSession`, `ImageCodec`, `PhotoAnalysis`, `PhotoActivity`, share targets | Lifecycle/privacy/error/source tests, live visual model test, approved UI; no default persistent app image copy intended |
| Explicit saved/private progress images | `PrivatePhotoProvider`, photo viewer and fitness hooks | Browse/delete, authorization/failure tests, migration, physical local-only verification |
| Dish screenshot review | Photo result food forms and Savour share forwarder | Real screenshot quality/ambiguity tests, duplicate safety, package consolidation |
| Rough meal calories | Fitness meal records and photo review form | Unknown/blank handling, source/range accuracy, no order=consumption assumption, reconciled totals |
| Checkout quote comparisons | `food/DealComparison`, `DealActivity` | Tested matching/stale/fee/eligibility rules and useful capture. No live personalized cross-service cart retrieval |

## Not implemented

- Single Simplify app with explicit optional feature package lifecycle and safe migration from companion installs.
- Dynamic day/week wins-and-attention home, realistic capacity/focus inference and comprehensive weekly briefing.
- Spotify/YouTube Music usage/preference ingestion or mood/need-based playlist generation/sync.
- Automatic Swiggy/Zomato ordering with default address/payment or verified live personalized best-price retrieval.
- Dependable danger detection/distress signaling, physiological experience-sharing network, brain interfaces or charging hardware.
- Full application export/restore, cross-device synchronization, or arbitrary control of other apps.

## Maintaining this inventory

For each delivery, record the backlog ID, implementation location, version/commit, approved UI revision, local evidence, physical S24 evidence and limitations. Keep older evidence as history and explicitly name regressions. Never use suite counts or an installed APK as a substitute for testing a new feature.

### Current isolated S24 checkpoint

The same 49-group external-agent/diagnostics/life-tool harness now passes on the physical S24 as well as the emulator. Production connection and diagnostics Activities run against fixture storage. Main product update/full cross-app phone workflow remains unverified. See the dated external-agent report for hashes and boundaries.

### Installed main-app S24 verification

Following explicit owner instruction, current Simplify installed as an in-place S24 update. Five dedicated phone-safe cross-app integration groups passed, after the same path passed on emulator. Consent, discovery, create/read/retry, revocation and diagnostics exercised the real installed product and separate native client. Exact temporary task/grant cleanup passed. Existing personal notes, check-ins and documents were not rewritten. See current external-agent report; broader package/vendor gaps remain.

### Approved composer checkpoint

Shared multimodal input controls are implemented and installed on S24. Current evidence: 42 emulator groups and 6 phone-safe device groups. See [composer verification](COMPOSER-VERIFICATION-2026-11-04.md) for hashes, provider/lifecycle gaps and pending owner feedback. Prior APK hashes describe prior builds.

### Voice/portrait revision verification

Current revision builds and passes 42 emulator groups. Updated APK installed on S24, but phone-safe rerun failed during consent while lock screen was showing; owner unlock/first-tap voice/portrait review requested. Device acceptance remains open. See [current voice verification](VOICE-WELCOME-VERIFICATION-2026-11-04.md); prior device passes do not validate this revision.

## Long wavy hair and tapered face follow-up

Owner explicitly requested long flowing wavy hair and a long sharp face, superseding the original curls/rounded face. Updated the existing native vector portrait, retaining open eyes and glasses. Build passed (work/wavy-portrait-build.log), revised emulator portrait visually inspected, and 6 focused integration groups passed on emulator and unlocked S24 (work/wavy-portrait-emulator.log, work/wavy-portrait-s24.log). Current APK installed in place. This clears the previously locked-device consent rerun; real first-tap speech/provider capture and owner appearance feedback remain pending. No personal speech recorded for these tests.

## Jaw, round glasses and eye-depth refinement

Owner explicitly requested a color boundary at chin/neck, circular glasses and sharper/deeper eyes. Implemented darker neck fill plus fine jaw contour, true circular frames without horizontal scaling, almond eye contours, stronger upper lids and shaded irises/highlights. Build passed (work/portrait-depth-build.log); synthetic emulator preview visually inspected. Six existing focused groups passed on emulator and S24 (work/portrait-depth-emulator.log and work/portrait-depth-s24.log). In-place S24 install succeeded; personal data was not reset. These checks prove rendering/workflow, not aesthetic approval; owner review requested. Live first-tap speech feedback remains open.

### Softer chin refinement

Owner requested a less pointed, more realistic chin. Replaced the point with a short rounded cubic contour and matched the jaw edge, preserving neck color contrast, round glasses and defined eyes. Offline build and 6 focused emulator groups passed; synthetic preview visually inspected. Current APK installed in place on S24. Phone run is still pending; do not count prior passes as validation of this exact build. Logs: work/soft-chin-build.log, work/soft-chin-emulator.log, work/soft-chin-s24.log.

## Softer chin without an outline

Owner requested softening the pointed chin, then clarified that neck color contrast alone is sufficient and the deliberate jaw line should be removed. The chin now has a rounded contour and no drawn jaw edge; darker neck fill remains. Current build passed (work/chin-no-outline-build.log) and 6 focused emulator groups passed (work/chin-no-outline-emulator.log). In-place S24 installation succeeded. Owner visual review remains pending.

The preceding soft-chin phone run stalled after five cross-app groups, including fixture cleanup, and was deliberately stopped/reopened; its result reports Process crashed after intervention (work/soft-chin-s24.log). Do not count it as a complete phone pass. New defect QA06: investigate the intermittent stall entering the assistant/composer check, including activity/TTS lifecycle; cause unconfirmed. No data clear/uninstall was performed. Full current-build device test remains pending; previous successful 6-group phone runs are historical.

## Reliability checkpoint — QA06 and live synthetic planning

QA06 harness launch/reuse path is repaired: separate owned standard-root test tasks, unique monitors and a 10-second Activity creation wait. Existing-assistant/draft-preservation regression passes on emulator/S24; TTS was not established as a cause. Owner confirms first-tap listening and Cancel work. Also fixed the late cancelled-session result acceptance race in production CoachAudio, with token-gate regression coverage. Current build: 43 full emulator groups and 8 phone-safe S24 groups passed; in-place update succeeded. Two opt-in live synthetic reminder/check-in planning/execution groups passed on S24 without sending personal context or writing personal check-ins. AI02 remains partial for broader normal coordinator workflows. See [verification](RELIABILITY-VERIFICATION-2026-11-04.md).

## Pizza/companion failure repaired

Owner-reported pizza-options failure traced to contradictory food delegation instructions and an outdated installed Savour APK lacking its data service. Routing corrected; actual service availability checked; Savour updated in place; existing food records remain readable. Fitness/learning can now use bundled local stores when no legacy owner is installed; migration of existing companion data remains open. Passed 46 Simplify emulator groups,11 phone-safe S24 groups and3 live synthetic planning groups. Owner retried the voice request and confirmed it works. Additional Savour UI regression initially hit a system ANR overlay; see [repair evidence](FOOD-ROUTING-REPAIR-2026-11-04.md) for exact boundaries and retry status.

Final pizza-repair follow-up: pinned local fitness/learning ownership prevents later companion installs from redirecting records. Final source passes46emulator and11phone-safe groups; Savour7groups pass after system-ANR recovery. Live3groups passed with unchanged planner instructions, and owner confirmed the original pizza voice request works. Full package migration and live menus/checkout remain open.

## Search/location checkpoint — locally verified, device pending

WEB01/WEB02 implemented in source: hosted search with verified source links, precise expected-location windows and coarse current-city permission flow. Latest52full emulator and49isolated groups pass. HTTP400 input/parameter issues corrected; streamed tool/citation preservation added. Final live account proof and S24 installation remain pending because the device disconnected after becoming unauthorized. No live-search success is claimed. MEAL01/MEAL02 record dynamic nutrition/craving/cuisine/culture planning and supplements/reminders; not implemented. See [current evidence](WEB-SEARCH-VERIFICATION-2026-11-05.md).
