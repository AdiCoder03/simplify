# Voice, mood and conversation memory

## Voice

Simplify's leftmost microphone is always present in the message bar, including during typing and after keyboard dismissal. Tapping it opens the face-first audio mode. **Tap to talk** requests microphone access through Android and starts one foreground speech-recognition turn. Recognition prefers the on-device service where available; the phone's installed speech provider may use an online service. No app recording file is created, no background microphone service is installed, and there is no automatic re-listening loop.

A completed recognition sends one request. Cancel discards it; generation tokens reject late results from an older cancelled/replaced turn and duplicate callbacks. Voice output reads only a new response for the current voice request, not saved chat history. Replies use the installed Android TTS engine and the selected voice/rate. The user can interrupt output; leaving the activity stops listening and speaking. Missing speech services, denied permission and unavailable voices have typed-input fallbacks. This is tap-to-talk plus spoken replies, not a full-duplex realtime voice model. Actual microphone recognition/playback depends on the installed phone services and remains a physical-device validation item.

Widget voice keeps its established recognizer-intent path and single auto-submit behavior. Manual widget capture remains reviewable. Audio mode hides the transcript/history; saved action history can be opened separately from the menu. Text mode shows a friendly face/greeting and the latest turn, with retained history available on request.

## Conversation retention

Completed zero-action responses are ephemeral by default: removed from the durable request journal, shown as the current in-memory reply, and absent after reopening the journal/process. They do not create an action receipt or an inbox task. The user can enable local casual retention. Pending/failed requests remain for reliable retry; durable action receipts, document revisions and explicit profile/goal/mood updates remain available. This change does not classify or erase old historical conversations and does not control the external provider's retention. AI requests continue to set `store=false`.

## Mood check-ins

Default slots are **10:30, 14:00, 17:30 and 21:00** in the phone's current timezone. The 210-minute interval can be changed to 180 or 240 minutes, with an editable waking window. Mood notifications use the gentle life-check-in channel, respect notification/DND settings, allow skipping, can be disabled or paused for 24 hours, and reject deliveries substantially outside the waking window. Android alarm/notification/battery restrictions still apply.

The check-in records explicit mood and energy ratings from 1–5 and an optional note. The app does not infer ratings from tone, missed check-ins, location or physiology. Raw mood notes/scores are omitted from normal AI context unless the user enables sharing. A local monthly aggregate can inform the approach document; it does not diagnose or label the person. No unprompted background AI call or health query runs for these notifications.

## Self-reflection foundation — 4 November working tree

`ReflectionStore` adds explicit night/weekly/on-demand reflections to the private life journal, with no new notification schedule. Records are unscored, separate from moods/facts/goals, editable with stable IDs and removable. Receipt-safe retries cannot duplicate a daily review or resurrect a deleted record. Typed save/read/delete tools validate quoted words, date/read bounds and explicit deletion. No automatic profile extraction or inclusion of the raw reflection journal in normal planning context is added. Explicit use through an online agent still sends that user's request to the provider; requested read results may appear in the existing action/conversation journal.

The backend and legacy-data boundaries pass isolated emulator/S24 checks. Following Revision03, the night capture uses one narrative with topic guidelines, without separate reflection/activity/social fields or optional badges. Its narrative save preserves earlier structured data when unmentioned. Live agent extraction/corrections, weekly integration and normal S24 UI verification remain pending. No missing topic should block saving or cause a streak/deficit/follow-up prompt. See LIFE07/MEM06 in PROJECT-TODO.md.

## Owner feedback revision — immediate voice entry

Owner reports the rest of the composer is good and explicitly requests that intentional voice entry starts recording without a second tap. This supersedes the earlier no-recording-until-Tap-to-talk rule for that entry action only. Home voice button, assistant voice button and Audio mode menu now start a foreground listening attempt immediately, subject to microphone permission/provider and busy state. Opening normal text screens, returning from background or restoring/rotating an audio screen does not automatically begin a new recording. Cancel remains visible while listening; no automatic re-listening loop.

Owner also requests open eyes, a more welcoming portrait and presence while typing. Vector eyes now have visible whites/irises/highlights and relaxed brows. Home displays a small companion above the composer when focused or nonempty; assistant text view retains its portrait. Rest of the composer was accepted by owner; this does not close outstanding camera/file/lifecycle limitations.

## Reliability checkpoint — QA06 and live synthetic planning

QA06 harness launch/reuse path is repaired: separate owned standard-root test tasks, unique monitors and a 10-second Activity creation wait. Existing-assistant/draft-preservation regression passes on emulator/S24; TTS was not established as a cause. Owner confirms first-tap listening and Cancel work. Also fixed the late cancelled-session result acceptance race in production CoachAudio, with token-gate regression coverage. Current build: 43 full emulator groups and 8 phone-safe S24 groups passed; in-place update succeeded. Two opt-in live synthetic reminder/check-in planning/execution groups passed on S24 without sending personal context or writing personal check-ins. AI02 remains partial for broader normal coordinator workflows. See [verification](RELIABILITY-VERIFICATION-2026-11-04.md).
