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

Requests are serialized, with at most eight actions and one stale-context replan. Inputs over 2,000 characters are rejected. The journal retains 100 runs; planning receives six recent completed turns. Execution receipts are retained for retry safety. No continuous health monitor, unbounded autonomous loop, calendar integration, cross-device sync or export exists. Device permissions and Samsung background restrictions remain external requirements.

## Capture and widget boundary

CapturePreferences owns primary-button routing: automatic uses the agent only when connected; the persisted manual override always opens the editor. VoiceWidget only creates RemoteViews with an immutable direct activity PendingIntent. WidgetLaunchActivity resolves connection state at tap time, independent of the main-button preference. Activities consume the voice action once and preserve recognition state across recreation. Widget speech auto-submits the recognized text through AgentCoordinator; regular in-app Speak leaves text for review. No microphone service or background listener exists.

Agent delete_task writes a deleted tombstone in the existing atomic transaction; no record is erased. Reconciliation cancels its alarm. AlarmEngine rejects deleted states and stale snooze/done actions cannot revive them. restore_task validates a new future due time (or inbox for a non-recurring task). Normal UI and task lists hide tombstones. PlanningContext separates up to 30 removed records from 150 open records so recovery does not crowd out active tasks. Existing manual Delete remains the separate, confirmed permanent-delete action.

## Appearance boundary

ThemePalette is an immutable semantic palette. Themes owns the preset registry, strict opaque RGB input validation, local appearance preferences, contrast rules and an immutable cache keyed by saved values. Ui reads these roles instead of mutable global colors. ThemedActivity applies the native light/dark control style before inflation and recreates existing screens on return when appearance changes. ThemeActivity is the preview/customization UI. ThemeArtwork draws original low-opacity vector motifs, with no image downloads or animation loop. VoiceWidget uses the same palette and refreshes all bound instances on selection.

To add a preset, register its palette, optional platform accent style and motif; theme contrast/widget checks cover every preset automatically. Keep warning colors and foreground roles distinct from decorative accents. Custom colors retain the chosen RGB values while text shades are adjusted for readability. Appearance remains outside AI tool preferences and cannot alter account or alarm settings.
