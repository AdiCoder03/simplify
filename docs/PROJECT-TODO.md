# Simplify — running delivery ledger

Updated: 4 November 2026 (Asia/Kolkata). Owner: project maintainer with the user as design approver.

Current consolidated status for every ID: [STATUS.md](STATUS.md). Older checkpoint narratives below are historical. UX09 is owner feedback; UX01 remains morning check-in (the earlier duplicate ID is corrected).

This is the active backlog. Read it before starting work and update it before reporting completion. The companion [implementation inventory](IMPLEMENTED.md) records what exists and its evidence. [Conversation audit](CONVERSATION-AUDIT.md) explains scope and superseded requests. [Delivery workflow](DELIVERY-WORKFLOW.md) defines completion.

## Status rules

- `[ ]` = outstanding. Source code alone does not close an item.
- `DRAFT` = code exists, but the current integrated build/verification is incomplete.
- `PARTIAL` = some requested behavior exists; the remainder is described.
- `BLOCKED` = a concrete external dependency prevents delivery; name it.
- `[x]` = acceptance criteria passed locally and on the S24, with evidence linked. UI also needs the user's explicit design approval.
- Preserve completed entries and dates; do not erase history or strike through an unfinished item.

The initial audit was documentation-only. The user subsequently requested implementation to start. Existing uncommitted work is preserved. Historical emulator results apply only to their dated releases; current evidence is recorded in the checkpoints below.

## Historical checkpoint — recovery started 4 November 2026

- Current source builds after two compile fixes; Simplify34 and Savour7 integration groups pass on the disposable emulator.
- Thirty focused synthetic parser/provider/battery-policy/check-in/reflection/care-policy groups pass on both emulator and physical S24. The isolated phone harness was removed; normal Simplify/data were not changed.
- [x] **TEST01 — isolated on-device regression harness.** Implemented and verified locally and on S24 on 4 November 2026. No UI/network/personal-store access. Evidence and exact scope: [recovery verification](RECOVERY-VERIFICATION-2026-11-04.md).
- **R02 status:** local build/regression baseline recovered; this does not verify all expansion drafts or the normal phone app. **AI01 status:** parser regressions verified on both devices; integrated live structured execution remains open under AI02. **AI04 status:** policy boundary tested, actual native runtime interruption remains open.
- **R03/UX01/UX03/UX07 status:** the user requested changes to both proposals; standing attention cards and separate optional/category forms are superseded by [Revision03](DESIGN-REVISION-03.md). The directly requested night-form removals are implemented/tested locally. Broader home/package designs and the portrait are not implicitly approved.
- No source commit/push or new master-app installation on S24 in this checkpoint.
- **UX01 status:** morning local-save service/failure boundaries now verified on both devices through the isolated harness; actual morning save and storage-failure navigation verified in the emulator UI. Normal S24 UI/live planning and design approval remain open. Failed optional indexing is distinct from failed canonical save; re-indexing coverage remains MEM02.
- **UX08/MEM06 status:** care/review policy and self-reflection persistence/tools now pass isolated local/S24 checks, including legacy-data preservation and deletion retries. No new reflection prompts/notifications or revised home UI have been deployed. Integration with night/weekly saves, editable reflection UI, live-agent tone and normal-phone flow verification remain open.
- **LIFE07 status:** one-account night capture, guidelines and removal of category/optional fields now pass the emulator UI suite. Narrative-only persistence passes isolated emulator/S24 checks and preserves unmentioned old totals/feedback. Agent extraction/corrections, weekly capture and normal S24 UI acceptance remain open. No additional UI approval request was made for the exact removals the user explicitly directed; this grants no approval to unrelated screens.

## Current product decisions

- One user-facing app: **Simplify**. Food, fitness, learning, music and future capabilities are optional packages, added only when explicitly requested by the user.
- The earlier separate Savour/Stride/Grove app direction is superseded. Preserve existing data during consolidation. Whether packages are installed modules or bundled, explicitly enabled capabilities is a design decision still to make; do not promise download-on-demand before implementing it.
- Simplify is the normal interaction surface. Keep task execution, providers, storage, domain logic and UI separable so capabilities can change independently.
- All interface designs need user approval before UI implementation. Existing drafts are not implicitly approved.
- Every feature and fix needs local verification and physical-phone verification before being called delivered. Installation is not functional verification.
- Defaults should work immediately; configuration remains optional. Use calm, caring encouragement and realistic expectations. The app's purpose is to take care of the user's experience and help fulfil their goals, without demanding perfection. Quality takes priority over speed.
- Home protects the current focus. Broader attention/reassessment belongs in nightly/weekly reviews or an explicitly requested review, not a standing guilt-inducing home list. Existing explicitly scheduled reminders remain functional.
- Check-ins use one natural spoken/typed account with brief topic guidelines. No explicit “optional” labels, separate movement/social/reflection boxes or repeated change/configuration choices in the daily flow. The user explicitly asks the agent for changes. [Revision03](DESIGN-REVISION-03.md) records this latest direction; older proposals do not override it.

## P0 — recover the interrupted work and establish a trustworthy baseline

- [ ] **EXT01 — preferred-agent access to Simplify tools. PARTIAL; NARROW EMULATOR/S24 EVIDENCE.** Build a provider-neutral, headless tool gateway shared with external agents; no ChatGPT connection or Simplify conversation UI required for direct tool calls. Reuse schemas/validators/receipts rather than maintaining a weaker external executor. Calendar/device permissions and package readiness still apply. Verify native Android IPC and an MCP adapter path with representative compatible clients; do not claim every installed agent supports integration automatically.
- [ ] **EXT02 — discoverable add-ons and tools. PARTIAL; NARROW EMULATOR/S24 EVIDENCE.** Publish versioned capability/add-on metadata, input schemas, readiness/permission requirements and unavailable/planned status without exposing personal records. Allow agents to discover disabled/uninstalled add-ons; enabling them still requires explicit user intent. External tools must not silently launch Simplify screens as a substitute for headless execution.
- [ ] **EXT03 — scoped external-agent authorization. PARTIAL; NARROW EMULATOR/S24 EVIDENCE.** One-time user-controlled grants pinned to the installed client identity/signing certificate, with read/write scopes, expiry and revocation. Discovery conveys no data/mutation access. Review the connection/permissions UI with the user before implementation; default-deny until a grant exists. Do not reuse or expose model credentials.
- [ ] **EXT04 — interoperability and extension contract. PARTIAL; NARROW EMULATOR/S24 EVIDENCE.** Version/document the Android transport and MCP revision(s), provide a client integration example, and make future packages register through the same catalog/gateway. Standard MCP clients may need a transport adapter; hosted agents cannot directly access phone-local IPC. Test retries, stale state, revoked grants, malformed input, unavailable packages and permission denial on emulator and S24.

  Remaining headless adapters must explicitly include About me/profile reads, complete natural check-in capture/correction and audits, Health Connect summaries, photo-context handling, deal comparison and package activation as those features are completed. Public discovery now lists exact supported tools per add-on and marks coverage partial; it must never imply every function of a draft package is executable. Actual preferred-vendor agent integrations and HTTP/stdio/hosted adapters remain unverified/open.
- [ ] **LOG01 — failure logging everywhere. PARTIAL; NARROW EMULATOR/S24 EVIDENCE.** Central local, bounded diagnostics for crashes, handled exceptions, failed tool calls, denied/unavailable operations, network/auth/model failures, scheduling/storage failures and failed fallback paths. Include timestamp/component/operation/error type/code and safe correlation IDs; exclude tokens, raw requests, personal notes/photos and exception messages. Preserve useful diagnostics when a fallback succeeds. Audit all catch sites and non-exception failure callbacks/results.
- [ ] **LOG02 — diagnostics reliability/access. PARTIAL; NARROW EMULATOR/S24 EVIDENCE.** Test retention/rotation, malformed logs, concurrent writes, unavailable disk, recursion protection and uncaught-handler delegation. Logging must not make the original operation fail; record a sanitized fallback when persistence fails. Provide scoped diagnostics access and later approved view/export/clear UI. No automatic cloud upload. Power loss, OS/native termination and failed log storage cannot be guaranteed durable; state those limits honestly.

- [ ] **R01 — reconcile the dirty working tree.** Inventory every modified/untracked file, distinguish stable 0.9.0 code from interrupted drafts, preserve user data and avoid accidentally publishing unverified changes. Evidence: reviewed diff and scope list.
- [ ] **R02 — compile the complete current source.** Fix compilation/schema/module issues; run appropriate existing suites. The expansion has not had a complete post-integration build/test pass. Do not install a stale APK after a build failure.
- [ ] **R03 — approve the revised architecture and UI proposals.** Present the package management concept, home, text/voice, morning check-in and domain navigation for user review. Record exact approved revision; no silent approval by timeout.
- [ ] **R04 — replace cross-app storage/service dependencies with in-app package boundaries.** Migrate Savour data and any Stride/Grove records/photos/settings without losing IDs, receipts or privacy guarantees. Remove extra launcher apps only after migration is verified. Test upgrades with existing data and disabled packages.
- [ ] **R05 — establish a current S24 baseline.** Record installed version/signature, permission state, harmless connection test, reminder behavior, widget, speech/TTS, calendar and check-in behavior. Preserve personal data; destructive instrumentation runs only on disposable local test environments.
- [ ] **R06 — repair stale documentation.** README/architecture still contain old claims such as two apps, button layouts, calendar absence and unverified live inference. Rewrite after migration; until then this dated audit overrides those descriptions.
- [ ] **R07 — maintain feature-to-test traceability.** Give each backlog item local test IDs, device result, design approval where relevant, version/commit and remaining limitations. Update both ledgers on every delivery.

## P0 — agent reliability and local fallback

- [ ] **AI01 — finish the streaming fix. PARTIAL.** Delta-only output was missing from completed response handling; source fix and one harmless real S24 text inference succeeded in the interrupted work. Add regression cases for delta-only completion, multiple output indices, refusal, interrupted/incomplete/failed responses, bounded output and duplicate delivery. Prove partial output never executes an action.
- [ ] **AI02 — verify real structured planning.** Test a synthetic reminder/check-in request with no personal notes first, then an authorized normal workflow. A successful plain-text connection test does not prove structured task execution, profile updates, web search or photos.
- [ ] **AI03 — finish local Qwen delivery. DRAFT.** Pinned Qwen2.5 0.5B Q4_K_M model and llama.cpp runtime were downloaded/verified on the development machine; Java runner/import/settings/routing drafts exist. Package the runtime reproducibly, include licenses/checksums, install/verify the model privately, and demonstrate completed inference on the S24. Provide user-friendly optional install/remove/storage handling. Do not commit large model binaries or signing secrets.
- [ ] **AI04 — enforce the battery/runtime policy. DRAFT.** Test 29%, 30%, missing battery state, battery saver, thermal stress, cancellation, timeouts and battery dropping during inference. Never run local model inference below 30%, including routing. Online and deterministic tools may remain available.
- [ ] **AI05 — validate routing and honest fallback. DRAFT.** Local model may choose online when eligible; fall back when online fails. Test absent model/account, quota/auth/network failures, invalid route output and interrupted processes. Local conversational replies must never pretend an action was saved/executed. Prove core saves do not depend on either model.
- [ ] **AI06 — make connection/retry failures useful.** Provide actionable sanitized status, safe reconnect and retry with no duplicate mutations. Run regression tests against both local and online paths. Do not expose tokens or raw personal request logs in diagnostics.

## P0 — approved calm capture, home and attention model

- [ ] **UX01 — morning check-in redesign and save reliability. DRAFT.** Compact calm form, useful spacing, draft recovery, local save first, optional agent planning. Test empty/edited/repeated saves, lifecycle recreation, storage failure and online failure. Do not continue as if saved when persistence failed. Obtain design approval and verify on S24.
- [ ] **UX02 — new woman avatar. IMPLEMENTED; LATEST REVIEW PENDING.** Explicitly requested long wavy hair, round glasses, defined eyes, soft chin and darker neck without a jaw outline are implemented/installed. Latest owner satisfaction and full theme/small-size checks remain pending.
- [ ] **UX03 — dynamic home with protected focus. REVISED.** Latest user feedback supersedes a standing wins/attention dashboard: offer caring encouragement, something pleasant to look at and a clear indication of the one current focus; do not distract with unrelated imperfect/unfinished work. Broader attention and day/week assessments belong in nightly/weekly reviews or an explicitly requested review. Keep the non-calendar layout and large backlog out of the attention surface. Explicitly scheduled reminders retain their flow. [Proposal02](DESIGN-PROPOSAL-02.md) makes this concrete; revised design approval remains open. Include no-focus, focused, keyboard and scheduled-reminder states.
- [ ] **UX04 — realistic focus and revisiting. NEW.** Keep many intentions accessible while giving active attention to roughly 1–2 pursuits. Infer tentative focus from repeated behavior/effort and inclinations over time, not just a one-off declared goal. Let the user inspect/correct/override it; missing logs are not lack of effort. Do not silently discard other aspirations.
- [ ] **UX05 — weekly personal briefing. NEW/PARTIAL.** Extend the existing activity/social review with wins, actual effort, capacity, recurring interests, active focus and gently revisited items. Explain evidence/uncertainty and how behavior differs from stated intent. Keep goals user-owned and suggestions encouraging, never coercive. Avoid duplicate reviews/notifications.
- [ ] **UX06 — verify composer/audio/widget interactions on S24. PARTIAL.** Left mic always available, compact send, IME/back handling, text greeting, no history during voice, cancellable listening/TTS, customizable name/voice/style. Historical emulator coverage exists; real speech quality and interruption need phone evidence.
- [ ] **UX07 — approve and verify all optional-package interfaces.** Food, fitness, learning, music, photo context, documents and settings need coherent menus, alignment, spacing, accessibility, paired dark/light palettes, large-text and small-screen checks. Reuse existing appearance system; do not reproduce draft companion clutter.
- [ ] **UX08 — caring tone and focus protection across flows. DRAFT.** Use encouragement and care throughout. Do not impose perfection, shame, backlog comparisons, productivity scores or unsolicited neglected-goal reminders during focused work. Apply the nightly/weekly/on-demand review boundary to home, model guidance, notifications and audits without suppressing explicit alarms or urgent user requests. Check-ins accept one account with topic guidelines, not category forms or a checklist. Verify representative model outputs and actual device flows; policy code alone is insufficient. CarePolicy/backend guidance is implemented/tested in isolation; full interface/notification/model behavior remains pending.

## P1 — organized memory, profile, goals and audits

- [ ] **MEM01 — classified update streams. DRAFT.** Separate intents, ideas, actions, moods, aspirations and notes; independent work/personal/long-term/health/social/learning/finance areas. Preserve original account and provenance; support correction, multiple areas, deletion and review. Classification must not convert a thought into a commitment.
- [ ] **MEM02 — connect all capture paths.** Mirror relevant morning/night check-ins, explicit moods, completed actions, manual edits and domain logs consistently. Deduplicate automatic capture versus explicit model tools; retry/re-saving must not multiply records. Test classification errors and recategorization.
- [ ] **MEM03 — reasonable configurable audits. DRAFT/PARTIAL.** Existing weekly life/monthly coach reviews remain; draft defaults add work Friday 17:00, personal/learning Sunday 16:00, long-term monthly first 16:00, aspirations quarterly first 16:30. These are proposed implementation defaults, not user-approved commitments. Consolidate into a low-burden cadence with weekly Sunday afternoon review; avoid notification overload. Test timezones, DST, reboot and quiet/pause states.

  Latest care/focus direction requires broad category attention to be bundled into night/weekly reviews or requested explicitly, rather than independently interrupting focus at those draft category times. Preserve configurable existing mood check-ins and explicit alarms; avoid duplicate review notifications. Scheduler integration has not yet been changed or verified.
- [ ] **MEM04 — ongoing About me and agent documents. PARTIAL.** Existing editable profile/goals/personality/style/monthly guidance need end-to-end real-model validation, contradictory/expired fact handling, explicit additions/deletions and stale-edit protection. Extend with patterns/focus evidence while keeping speculation separate from facts.
- [ ] **MEM05 — memory and retention controls. PARTIAL.** Verify casual no-action conversations are not durably retained by default, actionable records are retained correctly, failures stay retryable and user edits/deletions have clear scope. Add coherent export/restore/erasure if needed for dependable long-term use; full backup/restore is not implemented.
- [ ] **MEM06 — natural self-reflection without another chore. REVISED/DRAFT.** Reflection belongs in the same nightly/weekly spoken/typed account, suggested briefly in guidelines; remove its separate box/expander/question and explicit optional labels. Keep on-demand access and explicit conversational inspection/edit/deletion. No mandatory answer, guilt, streaks or extra reminder. Keep underlying reflections separate from facts/moods/goals; no automatic trait inference or default raw-journal sharing. Preserve check-in/speech/reminder/save/retry flows. Storage/tools pass isolated checks; one-account extraction/corrections, weekly integration and normal-phone UI verification remain open.

## P1 — routines, calendar, movement and social life

- [ ] **LIFE01 — physical verification of existing calendar tools. PARTIAL.** Add dates/events, birthdays, weekly/monthly/yearly recurrence, selected writable calendar and duplicate-safe retries. Verify permission loss, timezone change and actual phone calendar results.
- [ ] **LIFE02 — scheduled routine delivery and useful check-in content. PARTIAL.** User defaults: morning 09:00, night 22:00, weekly Sunday afternoon (existing 15:00); all customizable. Morning asks what is on the user's mind to get done and whether anything needs a reminder; night asks what actually happened that day, including relevant activity/social feedback. Test these conversational outcomes, not just notification timing. Verify locked/silent/DND/background/reboot behavior on S24 and truthful setup guidance. No phone app can guarantee delivery when powered off/force-stopped or permissions prevent it.
- [ ] **LIFE03 — weekly movement audit. PARTIAL.** Prefer explicit nightly/manual activity, optionally read Health Connect; distinguish missing from zero and avoid double counting. Reconcile new fitness package with existing nightly totals and health data. Ask/accept a personal activity target rather than inventing one; physical Health Connect availability remains unverified.
- [ ] **LIFE04 — social-goal follow-up. PARTIAL.** Default 14 days without confirmed social activity, customizable. Verify attendance/feedback logging, cooldown and actual reminder delivery. Calendar booking alone is not attendance.

  Reconcile delivery with the new night/weekly review boundary: retain the gap/feedback logic, but do not surprise the user with unrelated social-deficit reminders while they are focused. This delivery consolidation is open work, not an implemented scheduling change.
- [ ] **LIFE05 — useful live social recommendations and weekly discovery. PARTIAL.** Preserve the explicit request for a recurring weekly check for social events, in addition to the separate inactivity nudge and on-demand search. A weekly review notification alone is not proof that discovery ran. Choose a low-burden configurable schedule and verify actual search/recommendation behavior. Use current or planned/travel city and preferences/feedback; validate live BookMyShow/Misfits search with the user's provider, dates, source links and graceful unavailable-service handling. No fabricated events or assumed ticket availability. Existing source-validation tests are not live lookup proof.
- [ ] **LIFE06 — monthly encouraging adaptation. PARTIAL.** Existing local rule-based review uses outcomes/feedback; validate phone presentation and real assistant use. The requested outcome is for attitude, communication style and personality guidance to adapt monthly to the user's behavior in ways that help fulfil their goals, calmly and encouragingly. A generated monthly note alone does not prove subsequent agent behavior changed appropriately. Expand cautiously for the new weekly focus feature, preserving explicit user wishes and notification settings. This is adaptation of guidance, not model training.

- [ ] **LIFE07 — one-account check-ins with trustworthy structured records. NEW/DRAFT.** Remove separate activity-minutes, attendance/feedback and reflection fields. Invite those topics in a short guideline and save one narrative first. Preserve prior totals/feedback when unmentioned. Complete agent extraction with source attribution, unknown-versus-zero handling, explicit corrections and retry-safe deduplication; do not guess from missing details or tone. Verify nightly/weekly flows, speech, edits, offline/model failure and legacy records locally and on S24. Narrative-only save and simplified night UI are implemented locally; full conversational tracking remains open.

## P1 — food package (formerly Savour)

- [ ] **FOOD01 — consolidate existing food memories. PARTIAL.** Preserve restaurant/outlet/dish likes/dislikes, craving tags, notes, links and feedback while moving into optional Simplify food package. Verify old installations and idempotent writes/history on retry.
- [ ] **FOOD02 — direct conversational food use. DRAFT/PARTIAL.** Save/search memories, explain cravings a dish might satisfy, retrieve previously liked dishes from named places and open relevant official ordering links without switching to a required companion app. Distinguish confirmed preferences from inferred tags.
- [ ] **FOOD03 — screenshot/order extraction. DRAFT.** Review extracted restaurant/outlet/dish/portion and feedback before saving. Unknown data stays unknown; do not equate an order with consumption. Test screenshots from both services and ambiguous/partial images.
- [ ] **FOOD04 — trustworthy deal comparison. DRAFT/PARTIAL.** Current code compares reviewed matching checkout quotes only. Finish stale-date handling and test same outlet/dish/portion/quantity, all fees/taxes/coupons/eligibility and final totals. Automatic retrieval of live personalized cross-app checkout prices is NOT implemented. Research supported integrations before promising it; explicitly state coverage and limitations.
- [ ] **FOOD05 — ordering with default address/payment. NOT IMPLEMENTED.** Original user request remains open, but existing tools only open official links. Determine feasible authorized service APIs/deep links and user confirmation boundary; never report a placed/paid order after merely opening a link. Prioritize useful browsing/reordering without promising unsupported checkout automation.
- [ ] **FOOD06 — rough calories. DRAFT.** Record plausible ranges/source/portion uncertainty and explicit consumption; never silently turn blank into zero. Integrate food and fitness ledgers without duplicate meals. Show estimates as estimates.

## P1 — temporary photos and private progress photos

- [ ] **PHOTO01 — general visual context. DRAFT.** Picker/share screenshots/photos into Simplify, ask questions and review results. No persistent image copy unless explicitly requested; discard buffers on completion/cancel/expiry. Fix lifecycle/rotation behavior, errors and cancellation. Document online processing separately from local retention.
- [ ] **PHOTO02 — explicit local saves. DRAFT.** Provide discoverable view/delete controls for explicitly saved context images, preserving scope and preventing accidental upload. Test provider permissions/path handling and failed/partial saves.
- [ ] **PHOTO03 — local-only fitness progress photos. DRAFT.** Store privately on phone, show dated progress gallery, support deletion and ensure no AI/network upload/gallery/cloud-backup path. Verify permissions and upgrades; do not remove the user's original source image when discarding an app copy.

## P1 — fitness package (draft name Stride)

- [ ] **FIT01 — workout tracking. DRAFT.** Exercises, individual sets/reps/load, dates, edits/deletes and progress history. Test different loads per set, valid units and retry-safe writes. Make usable through the main assistant and optional package screens.
- [ ] **FIT02 — cardio and sports. DRAFT.** Duration, distance and optional estimated expenditure; unknown distance/calories must remain unknown. Distinguish sports from gym cardio without forcing configuration.
- [ ] **FIT03 — progress and calories. DRAFT.** Measurements, workout trends, meal intake ranges and local progress photos. Avoid invented calorie goals/net energy precision. Reconcile weekly movement review and existing logs.

## P1 — learning package (draft name Grove)

- [ ] **LEARN01 — cross-source progress. DRAFT.** Skills, books/courses/videos/papers/sites/podcasts, links/authors, source completion, practice sessions and milestones. Preserve useful context without claiming completion percentage equals proficiency. Main-assistant tools and package UI must share canonical data.
- [ ] **LEARN02 — easy, privacy-conscious sharing. DRAFT.** Share a skill's sources through Android share sheet; default export should not include private motivations/goals/practice history. Add preview/options and incoming link sharing if useful. Validate public URLs and source relationships.
- [ ] **LEARN03 — editing/deletion/reviews. DRAFT.** Correct source/session records, avoid orphan records when deleting skills, and include manageable learning reflections in weekly focus. Verify offline and phone workflows.

## P2 — music package (new request)

- [ ] **MUSIC01 — integration feasibility before implementation.** Audit supported Spotify and YouTube Music access, authorization, available usage/history/playlist data, regional/account restrictions and write permissions using current official sources. Do not assume a subscription grants an API or scrape private credentials. Clearly document unsupported features and import/export alternatives.
- [ ] **MUSIC02 — listening and preference memory.** Track available listening/repeat signals, likes/dislikes and playlists with provenance; distinguish explicitly reported mood/use from inferred associations. Provide correction, disconnect and deletion controls. No background microphone recording.
- [ ] **MUSIC03 — mood/need-based playlists.** Build suggestions from songs the user repeatedly returns to and the needs those songs have satisfied; account for explicit feedback and context. Explain why, allow edits and prevent repetitive overconfidence when history is sparse.
- [ ] **MUSIC04 — playlist creation and sync.** Preview before writing, choose target service, avoid duplicates, test unavailable tracks and permission loss; support sharing/export where direct writes are unsupported. Only claim successful creation after a real service response.
- [ ] **MUSIC05 — optional Simplify package.** Enable only on explicit request, integrate normal language/voice and weekly patterns without adding another mandatory app. UI requires approval; both local and S24 end-to-end tests required.

## P2 — reliability and delivery gates across every package

- [ ] **QA01 — automated regressions for new draft features.** Streaming, routing/battery, update classification/dedup, storage failure/retries, fitness/calorie unknowns, learning/export privacy, image lifecycle/providers, deal comparison and in-app package isolation/migration. Replace obsolete mandatory cross-app tests with package tests, retaining migration coverage.
- [ ] **QA02 — local UI verification.** Approved layouts in paired light/dark themes, large font, IME open/closed, back navigation, permissions denied, empty/loading/error/busy states; use synthetic data and dated screenshots.
- [ ] **QA03 — physical S24 verification.** Test each feature/fix actually changed, not just install it. Record build/hash/date/result; use harmless synthetic records and clean up only those. Do not run destructive test runners on personal stores.
- [ ] **QA04 — alarm dependability matrix.** Locked/screen-off, silent, DND configured, Samsung battery restrictions, reboot, timezone, overlapping alarms, snooze/done, permission revocation and missed occurrences. Long-duration delivery remains a separate check from immediate success.
- [ ] **QA05 — packaging and release.** After approval and passing checks: bump versions, verify signing/update preservation, produce APK/source archive, install authorized build, update docs and only then push when authorized. Do not publish secrets, user photos, credentials or large runtime/model binaries.

## Earlier exploratory ideas — retained, not silently turned into product work

- [ ] **DISC01 — serious-unsafe/distress detection.** Earlier question, no implemented feature or validated detection method. Requires separate opt-in scope and dependable alert/failure design before any build; do not infer danger solely from wearable physiology.
- [ ] **DISC02 — wearable experiential recommendation/sharing network.** Activity/physiology/location-based experience recommendations, explicit feelings/choices/reasons and meaningful sharing incentives were discussed, not implemented. Separate research scope; no claim that sensors expose raw subjective experience.
- [ ] **DISC03 — wireless charging side-table.** Selectively activated charging cells/device compatibility were discussed, not an Android deliverable and not built.
- [ ] **DISC04 — perception/sensory augmentation/brain interfaces and animation.** Featureless-room perception, sensory substitution and shared knowledge were conceptual exploration. No hardware/BCI/animation has been built; only pursue as a separately requested project.

## Completion log

Documentation audit created on 4 November 2026. TEST01 subsequently completed as scoped above; production feature acceptance remains open. See IMPLEMENTED.md and the dated recovery evidence for verification boundaries.

## External-agent checkpoint — 4 November 2026

Connection design 04 approved and implemented. Native adapter, scoped grants, discovery, redacted diagnostics and headless profile/check-in/audit APIs passed emulator tests. See [current report](EXTERNAL-AGENT-VERIFICATION-2026-11-04.md). EXT/LOG acceptance remains open pending S24 checks. Standard HTTP/stdio/vendor adapters, remaining headless feature gaps, conflicting request-ID fingerprint binding and load tests remain open. Package activation/migration remains R04. No release or push at this checkpoint.

### S24 verification follow-up

Debugging authorized after the owner enabled it. All 49 current isolated synthetic groups passed on the S24 without accessing personal product storage or a live model. This clears the isolated-device gate, not full installed-product acceptance. EXT/LOG items remain open for their documented end-to-end and interoperability gaps. Main product app was not updated; no push performed.

### Main-app S24 follow-up

Current development APK updated in place and 5 dedicated non-destructive native-client integration groups passed on emulator and S24. This clears the phone gate for discovery/consent/task retry/revocation/diagnostics; keep EXT/LOG open for remaining transport adapters, feature coverage, request-ID hardening and load tests. No automatic universal-agent claim or release/push.

## Latest request — composer and ongoing feedback

- [ ] **UI05 — ChatGPT-style multimodal composer. PARTIAL; APPROVED.** See [design 05](COMPOSER-DESIGN-05.md). Shared composer implemented and tested; image-only Files, camera thumbnail and review-screen handoff remain limitations. Preserve prior always-available mic and temporary-photo requirements.
- [ ] **UX09 — owner experience review.** Ask for S24 experience and interface feedback at meaningful milestones, request hands-on checks for subjective/audio/device behavior, record responses and follow-up defects. Current feedback request is pending.
- **SYNC01 — progress push authorized.** Owner explicitly requested pushing current progress, including clearly labelled drafts. This is a source checkpoint rather than feature-complete release; preserve open acceptance gates.

### UI05 implementation checkpoint

Design explicitly approved. Shared rounded composer implemented and installed on S24; 42 emulator integration groups and 6 phone-safe S24 groups pass. Keep UI05 open: owner experience feedback, actual camera/mic providers, full lifecycle/font/theme matrix, general file support and inline multimodal completion remain pending. Photos currently hand off to the explicit review/Continue flow; camera uses a temporary preview. UX09: owner has not used the build enough yet and will report issues during use; new targeted hands-on request sent.

### Latest owner experience feedback

Rest of composer accepted. **UI06 — immediate intentional voice entry / welcoming open-eyed portrait / face while typing:** implemented in working tree. Intentional entry starts one foreground listening attempt; rotation/resume does not automatically restart it. Home typing companion added; assistant already keeps portrait visible. Verify microphone start/stop with owner on S24; visual comfort remains owner-reviewed. Keep provider/lifecycle matrix open.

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

## QA06 — intermittent device-test stall

- [x] **QA06 — assistant/composer phone-test stall (reproduced harness launch path).** Instrumentation assumed a new singleTop Activity and could reuse an open screen. Owned standard-root tasks plus bounded creation monitoring resolve the regression on emulator and S24; unsent fixture draft preservation checked. No TTS deadlock was established. See reliability verification.

## Reliability checkpoint — QA06 and live synthetic planning

QA06 harness launch/reuse path is repaired: separate owned standard-root test tasks, unique monitors and a 10-second Activity creation wait. Existing-assistant/draft-preservation regression passes on emulator/S24; TTS was not established as a cause. Owner confirms first-tap listening and Cancel work. Also fixed the late cancelled-session result acceptance race in production CoachAudio, with token-gate regression coverage. Current build: 43 full emulator groups and 8 phone-safe S24 groups passed; in-place update succeeded. Two opt-in live synthetic reminder/check-in planning/execution groups passed on S24 without sending personal context or writing personal check-ins. AI02 remains partial for broader normal coordinator workflows. See [verification](RELIABILITY-VERIFICATION-2026-11-04.md).

## Pizza/companion failure repaired

Owner-reported pizza-options failure traced to contradictory food delegation instructions and an outdated installed Savour APK lacking its data service. Routing corrected; actual service availability checked; Savour updated in place; existing food records remain readable. Fitness/learning can now use bundled local stores when no legacy owner is installed; migration of existing companion data remains open. Passed 46 Simplify emulator groups,11 phone-safe S24 groups and3 live synthetic planning groups. Owner retried the voice request and confirmed it works. Additional Savour UI regression initially hit a system ANR overlay; see [repair evidence](FOOD-ROUTING-REPAIR-2026-11-04.md) for exact boundaries and retry status.

Final pizza-repair follow-up: pinned local fitness/learning ownership prevents later companion installs from redirecting records. Final source passes46emulator and11phone-safe groups; Savour7groups pass after system-ANR recovery. Live3groups passed with unchanged planner instructions, and owner confirmed the original pizza voice request works. Full package migration and live menus/checkout remain open.

## Online search, time-aware location and meal planning

- [ ] **WEB01 — source-backed online search in conversation.** Search current public information when asked, including nearby food/activities/services; return usable source links and distinguish live lookup from model knowledge. Handle provider/tool/network/empty-result failures truthfully, log failures without queries/private location, and expose appropriately scoped headless access. Test mocked source verification and real searches locally/S24.
- [ ] **WEB02 — current and expected location for search.** Explicit requested place wins. Resolve a requested timestamp in its timezone; use a matching explicitly recorded planned city for that date, stating date-level uncertainty. Use on-demand approximate current device location for current nearby requests, with Android permission and freshness checks. Do not substitute today's GPS location for an unknown future destination. Handle denied permission, stale fixes, conflicting plans and unlocated searches; avoid background tracking or silently updating profile facts.
- [ ] **MEAL01 — dynamic meal planning with cravings and preferences.** Design an adaptable day/week meal plan that can be updated conversationally as cravings, appetite, plans and actual eating change. Combine macro- and micronutrient coverage with taste, cuisine, cultural/dietary preferences and relevant user-provided restrictions/goals. Reuse known preferences and actual intake; support substitutions and revisions without treating a craving/order as consumption. Nutrition estimates need portions/provenance/uncertainty, not invented precision or targets. UI/design requires approval and local/S24 acceptance. Not implemented.
- [ ] **MEAL02 — supplements in meal planning and requested reminders.** Ask about supplements the user takes or wants included, retain user-provided names/instructions/timings and account for them in the plan. Do not invent a supplement regimen or infer deficiencies/doses. Create linked, editable, duplicate-safe reminders only if the user provides timings and explicitly asks for reminders; supplement logging/consumption remains separate from reminder completion. Handle schedule changes/cancellation and verify delivery locally/on S24. Not implemented.

## Search/location checkpoint — locally verified, device pending

WEB01/WEB02 implemented in source: hosted search with verified source links, precise expected-location windows and coarse current-city permission flow. Latest52full emulator and49isolated groups pass. HTTP400 input/parameter issues corrected; streamed tool/citation preservation added. Final live account proof and S24 installation remain pending because the device disconnected after becoming unauthorized. No live-search success is claimed. MEAL01/MEAL02 record dynamic nutrition/craving/cuisine/culture planning and supplements/reminders; not implemented. See [current evidence](WEB-SEARCH-VERIFICATION-2026-11-05.md).
