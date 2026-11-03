# Architecture

## Rename compatibility

The product is Simplify. Its Android application ID and Java namespace remain `app.still` so existing installations update in place. Persisted preference names, Keystore aliases, signing-key alias and internal intent actions retain their original identifiers to preserve reminders and connections. The development signing property is `simplifyDebugKeystore`, with the previous property accepted for compatibility. New browser return links use `simplify://auth/complete`.

Simplify separates UI, interpretation, validation, durable state and Android delivery. The model is an untrusted planner with no direct access to storage or Android services.

## Request path

`AssistantActivity → AgentCoordinator → PlanningProvider → AgentPlan → ActionExecutor → AgentRepository / ReminderScheduler`

- **UI:** native activities and Ui helpers. Network work runs off the main thread. The application-scoped coordinator survives screen recreation; the journal restores interrupted requests after process loss.
- **Interpretation:** PlanningProvider is the replaceable port. ChatGptProvider uses the public Responses API and account model discovery; OfflinePlanningProvider wraps the bounded parser. PlanningContext captures tasks, defaults, clock, timezone and bounded history.
- **Protocol:** AgentPlan parses versioned JSON; ToolCatalog supplies schema and instructions. ResponseStream accepts only authoritative completed responses, never partial streamed actions.
- **Validation:** ActionRegistry checks all arguments on detached state. Only create/list/reschedule/complete/snooze/remove/restore and two preference keys are exposed. ActionExecutor rejects stale revisions, uses request IDs for duplicate protection and generates receipts from executed operations.
- **Persistence:** AndroidAgentRepository shares task preferences with TaskStore; tasks, defaults and execution receipts use one synchronous commit. Task and journal stores contain no account tokens.
- **Delivery:** ReminderScheduler adapts to AlarmEngine. Alarm registration cannot be atomic with disk writes. Failures produce a warning; lifecycle and reboot restore paths reconcile saved tasks. Deliveries validate current task state to ignore obsolete triggers.

## Account boundary

AccountSession separates planning from OAuth. ChatGptAccount handles issued client registration, profiles, model selection, serialized refresh and logout. OAuthAttempt uses PKCE, nonce/state and a loopback listener on 127.0.0.1; SignInService keeps the user-initiated browser flow alive. OidcVerifier validates signatures against trusted discovery/JWKS, issuer, audience, nonce and expiry. CredentialVault encrypts credentials using Android Keystore. HttpsTransport restricts requests to official HTTPS hosts without redirects.

This personal-device integration uses the public flow, without a backend or provider key. It never accesses another app's private storage or interfaces. Account limits or connectivity can prevent new plans; saved Android alarms remain independent.

## Adding features

1. Add a narrow capability to repository/scheduler ports where needed. Keep Android APIs out of the planner.
2. Add the exact schema and instructions to ToolCatalog and a matching validator/handler to ActionRegistry. Increment the plan version for incompatible protocol changes.
3. Validate detached state before side effects. Generate results from committed state. Keep unsupported actions explicitly unavailable.
4. Cover invalid batches, stale state, repeated requests and persistence failure in AgentChecks. Add device tests for new Android delivery behavior.
5. Extend receipts and disclosure when new information leaves the phone. Migrate persisted task changes; never silently discard unreadable records.

Add a model service by implementing PlanningProvider while retaining the executor and repository. Use AccountSession and HttpsTransport fixtures to replace account transport. Preserve the atomic task/default/receipt boundary when changing storage. UI styling is independent of tool execution.

## Limits

Requests are serialized, with at most eight actions and one stale-context replan. Inputs over 2,000 characters are rejected. The journal retains 100 runs; planning receives six recent completed turns. Execution receipts are retained for retry safety. No continuous health monitor, unbounded autonomous loop or cross-device sync exists. Profile Markdown export is available; it is not a full journal backup. Device permissions and Samsung background restrictions remain external requirements.

## Capture and widget boundary

CapturePreferences owns primary-button routing: automatic uses the agent only when connected; the persisted manual override always opens the editor. VoiceWidget only creates RemoteViews with an immutable direct activity PendingIntent. WidgetLaunchActivity resolves connection state at tap time, independent of the main-button preference. Activities consume the voice action once and preserve recognition state across recreation. Widget speech auto-submits the recognized text through AgentCoordinator; regular in-app Speak leaves text for review. No microphone service or background listener exists.

Agent delete_task writes a deleted tombstone in the existing atomic transaction; no record is erased. Reconciliation cancels its alarm. AlarmEngine rejects deleted states and stale snooze/done actions cannot revive them. restore_task validates a new future due time (or inbox for a non-recurring task). Normal UI and task lists hide tombstones. PlanningContext separates up to 30 removed records from 150 open records so recovery does not crowd out active tasks. Existing manual Delete remains the separate, confirmed permanent-delete action.

## Appearance boundary

ThemePalette is an immutable semantic palette. Themes owns the preset registry, strict opaque RGB input validation, local appearance preferences, contrast rules and an immutable cache keyed by saved values. Ui reads these roles instead of mutable global colors. ThemedActivity applies the native light/dark control style before inflation and recreates existing screens on return when appearance changes. ThemeActivity is the preview/customization UI. ThemeArtwork draws original low-opacity vector motifs, with no image downloads or animation loop. VoiceWidget uses the same palette and refreshes all bound instances on selection.

To add a preset, register its palette, optional platform accent style and motif; theme contrast/widget checks cover every preset automatically. Keep warning colors and foreground roles distinct from decorative accents. Custom colors retain the chosen RGB values while text shades are adjusted for readability. Appearance remains outside AI tool preferences and cannot alter account or alarm settings.

## Master and companion boundary

The app module is Simplify; the savour module produces the separate app.simplify.savour APK with no compile dependency on Simplify. CompanionRequests provides explicit offline food routing and validates the open_food_app tool. The planner can select that tool, but it must be the only action in a plan: cross-app UI handoffs are not mixed with atomic reminder transactions. CompanionApps fixes the target component and checks its signing identity.

AgentCoordinator journals a handoff-ready state, and the foreground AssistantActivity claims it before startActivityForResult. Opened handoffs are not automatically replayed after process loss; the user can reopen them. The active request ID survives recreation. Results must have the expected protocol version and request ID, and map to a closed set of human-readable outcomes; opening a restaurant link is never reported as a completed purchase.

Savour’s HandoffActivity requires a signature permission defined by Simplify, verifies app.still as caller with matching signatures, and validates UUID/version/prompt bounds. It starts its own FoodActivity for review. The exported launcher ignores unverified handoff extras, preventing a caller from impersonating Simplify through the launcher. Only saved/reviewed/opened_link/cancelled returns; food records, credentials, address and payment details stay out of the protocol. Both supplied builds use the same development key; other distributors must configure a stable shared signing identity.

To add another companion, add a distinct explicit contract, allowlisted package/signature checks, a narrow planner tool and result mapping, plus a real round-trip test. Do not add generic package, URL, shell or payment execution parameters.

## Life feature boundaries — 0.7.0

`LifeStore` owns the versioned local journal, configuration, sourced profile and durable mutation receipts. JSON changes commit atomically; unreadable data is preserved. `about-me.md` is an AtomicFile projection of current canonical facts and can be regenerated. The profile has typed city/travel/interest/preference facts with optional dates. Quote attribution is validated before applying the entire extraction batch. Explicit removal or a no-longer-true statement is required for model deletion; the UI can remove a fact directly. `ProfileLearner` rejects stale extractions if manual facts changed while inference ran.

`LifeAudit` computes manual seven-day totals, giving nightly daily totals precedence over separate workouts for that date. It never adds Health Connect totals or infers absence from missing records. `HealthBridge` requests only foreground READ_STEPS/READ_EXERCISE and handles no permission, absent records and unsupported devices. `RoutineSchedule` computes local calendar occurrences. `RoutineReceiver` owns a gentle notification channel, exact scheduled check-ins and a separate daily social-goal assessment with a configurable gap/cooldown. AlarmEngine restores these after boot/time changes; existing ringing reminder behavior stays separate.

`DeviceCalendar` adapts Android Calendar Provider, with a selected writable calendar and a bounded recurrence vocabulary. An event and its reminder are inserted in one provider batch. A custom-app UUID marker deduplicates retries, including an interrupted receipt write. No attendee/invitation API is exposed. `CalendarEventSpec` validates lengths/dates/duration and UTC midnight semantics for all-day dates. Calendar permission and notification behavior remain device-owned.

`LifeActions` handles one independent life operation per plan, outside the reminder transaction. Provider/network work executes on the coordinator worker. Calendar/profile mutations cannot be combined with reminder changes and partially apply a mixed batch. UI navigation uses journaled ready/opened states and a private foreground activity with a request-ID result. `PlanningContext` includes the canonical profile, settings, manual audit and optionally upcoming calendar. `ToolCatalog` is the model schema; explicit navigation is also available offline through `LifeRequests`.

`EventDiscovery` sends only chosen city/date/query, interests and recent event feedback. It requests official-domain web search, accepts only a completed response, and requires a returned official HTTPS URL to occur in actual source/annotation metadata. It is a source check, not proof of ticket availability or semantic accuracy. Live support depends on account/model eligibility; fallback is official browsing, never invented listings. Location is foreground coarse-only and resolves city locally through Geocoder. Bookings and payments stay outside Simplify.

Extend these by adding typed adapters/pure computations and emulator coverage. Keep shared profile context distinct from raw sensor data and validate every external result before side effects. No background inference loop or external backend is introduced.

## Shared appearance and calm home — 0.8.0

`shared/src/main/java/app/simplify/design/AppAppearance` is compiled into both independent APKs through their main Java source sets. It owns immutable paired palettes, semantic contrast calculations and mode-specific custom preferences. It contains no app resource IDs, network, purchase or cross-app storage code. Dark is the explicit default. App adapters apply matching platform theme resources; selections remain scoped to each APK. Simplify's Themes adapter also refreshes widgets and caches its immutable active palette by the complete appearance signature. Add future app modules to the same source set to inherit default-dark behavior and all theme pairs.

`HomeMoment` is a pure attention rule: only due unfinished reminders surface. MainActivity displays quiet vector artwork otherwise, with task management behind the Reminders shortcut. Home's visible-only refresh pauses during draft editing and dialogs. `CalmScene` draws once per layout/theme change, without a continuous animation loop. Insets shrink it above the IME. `MessageBar` provides the same bounded request field, speech action, compact accessible send action and IME submission in home and assistant. Home submission goes through the existing coordinator/manual capture policy; the redesign does not add a second execution path for agent tools or change widget speech semantics.

## Coach, voice and mood boundaries — 0.9.0

`coach/CoachStore` owns versioned profile/documents, receipt-safe edits, bounded document revisions and outcome/feedback events. Private Markdown files are regenerable projections. The generated monthly approach is separate from user-authored goals/personality; it uses preceding-calendar-month evidence, respects explicit feedback and a month marker, and never changes security or notification settings. A disabled review is omitted from planning guidance. `CoachActions` exposes standalone allowlisted document/profile/mood tools and rejects mixed reminder transactions. Planner context receives canonical documents; raw mood history is opt-in.

`CoachActivity` is the private document/profile/mood/settings/review UI, including reversible document edits and a prepared agent request. `AgentFace` is a static decorative vector. `CoachAudio` adapts foreground SpeechRecognizer and TTS lifecycles. `VoiceSession` is the independently testable cancellation/duplicate boundary. Microphone access is requested only after a tap; no recording files/background listening/hotword service are added. Voice UI is separate from saved transcript rendering and speech output is gated by the current voice request ID.

`AgentJournal.transientReply` removes completed zero-action runs from durable history while keeping the current response in memory. A new request clears stale transient display state; durable receipts, failure/retry state and explicit updates keep their existing semantics. Casual replies bypass ActionExecutor, so their text is not retained in action receipts. The user can opt into local casual retention. This is prospective; prior historical records are not reclassified or purged.

`RoutineSchedule` calculates waking-window 3–4-hour mood slots, pause handling and first-day monthly recurrence. `RoutineReceiver` restores these with existing boot/timezone hooks, posts gentle private notifications, rejects late mood deliveries outside the window and performs only local monthly computation. It never calls a model, records audio or reads Health Connect in the background.

Savour keeps its own storage/appearance boundaries. Its main screen contains search, a compact active-filter summary, memories and capture. FoodActivity's accessible overflow menu routes secondary controls. No menu action silently changes dish records or places an order.
