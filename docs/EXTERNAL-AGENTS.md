# External agents and MCP extension contract

Working-tree backend, 4 November 2026. **Not a claim that every existing Android agent is compatible or that physical-device verification is finished.**

## What is implemented

- Native Android bound service `app.still/app.still.integrations.AgentMcpService`, discoverable through action `app.simplify.AGENT_MCP`; no Simplify chat or model call for direct execution.
- MCP JSON-RPC lifecycle and `tools/list`, `tools/call`, `ping`, `discover_addons`; protocol negotiation for2025-11-25,2025-06-18 and2025-03-26. This is an Android **custom transport**, not stdio or Streamable HTTP. Newer clients must negotiate a supported revision; no2026protocol conformance claim is made.
- Tool schemas derive from the existing `ToolCatalog`; strict external validation rejects unknown/missing/coerced args. Existing task/domain/life/coach handlers remain the executors.
- Public catalog contains feature metadata/readiness-of-implementation, including planned Music. It does not reveal records, grants or the user's enabled-package history. Discovery never activates a feature.
- Personal tools require explicit scoped grants pinned to the actual UID/package/current signing certificate. New scopes/features do not inherit access automatically. Shared-UID clients fail closed. No exported grant method exists.
- Revocation/expiry are checked on each request, including existing sessions. Identity-preserving renewal keeps request namespaces stable; caller-supplied IDs cannot retrieve another client's receipts.
- `get_diagnostics` uses its own scope and paged metadata. It does not expose raw task titles, conversations, tokens, images or exception messages.

## Connection status and remaining work

[Connection design04](CONNECTION-DESIGN-04.md) was explicitly approved and is implemented in Settings → Agent connections, alongside Diagnostics. Production screens and real cross-UID consent passed emulator tests. All 49 isolated checks also passed on the S24. Full installed-product end-to-end verification remains pending. Grants replace prior scopes; clients must request their complete desired scope set on renewal. Default-deny applies until approval.

There is no public HTTP server, OAuth authorization server, remote relay, stdio process bridge or generic URL connector yet. A hosted agent cannot reach the phone's Binder endpoint. A compatible native agent can embed the supplied SDK/adapter. A standard MCP client supporting only URL or stdio still needs an adapter; do not advertise automatic ChatGPT/Gemini/other-vendor app integration without testing that app's supported extension mechanism.

Some feature implementations remain drafts or companion-backed during the single-app migration. Calendar requires device permission. UI-only navigation tools (`open_food_app`, `open_life_review`, `find_social_events`) are excluded from external execution; opening a screen is not a headless operation. Camera/photo context, local model setup, live event discovery and future packages need dedicated headless adapters before all features are externally available. Purchases/payment/arbitrary shell/phone control are not offered.

## Android client contract

`shared/src/main/java/app/simplify/agents/SimplifyClient.java` is a small native adapter with no model dependency. A client must verify the known distributor signing certificate, not simply trust whatever package happens to be installed.

Client manifest visibility:

```xml
<queries><package android:name="app.still"/></queries>
```

Compatible agents can advertise a service intent `app.simplify.AGENT_CLIENT` so Simplify's connection picker can discover supporting apps without enumerating every installed package. This marker is discoverability, not authorization.

Example lifecycle:

```java
SimplifyClient client = new SimplifyClient(context, trustedSimplifySignerSha256);
JSONObject init = new JSONObject()
    .put("protocolVersion", "2025-11-25")
    .put("capabilities", new JSONObject())
    .put("clientInfo", new JSONObject().put("name", "my-agent").put("version", "1"));
client.request("initialize", init)
    .thenCompose(reply -> client.initialized())
    .thenCompose(ignored -> client.request("tools/list", new JSONObject()));
// Inspect JSON-RPC errors and tool isError results; close the client when finished.
```

Transport messages use `Messenger` Bundle fields `transport_version=1` and `jsonrpc=<UTF-8 JSON string>`, with `replyTo` set. Android supplies `Message.sendingUid`; no payload identity is accepted as authority. Request notifications have no response and cannot execute tools. Payloads are bounded, sessions are capped and request rates limited. The SDK has bounded pending requests and timeouts; a timeout/disconnect means completion may be unknown, not that a mutation was cancelled.

All normal tool calls include `request_id` (stable UUID per intended operation, reused on retry) and `user_text` (the exact user-authorized source, max2,000characters). New intended operations use new IDs. Simplify namespaces IDs per verified client and uses canonical receipts. MCP JSON-RPC IDs identify transport requests and are distinct from durable mutation IDs.

Document reads return `document_revision`. Document rewrites must supply it; stale edits reject. Retrying an already committed edit returns its original receipt before checking the old revision, so it cannot duplicate document revisions.

Tool errors return `isError:true` with a safe failure reference; protocol/access errors return JSON-RPC errors. The caller must inspect both. No failure result claims cancellation/rollback of an operation already committed. Explicit data-correction/removal rules still apply. `routines:write` alone cannot enable online profile learning; that also needs `models:invoke`.

## Extending the catalog

1. Add a typed, validated domain operation and canonical receipt behavior.
2. Register its schema in `ToolCatalog`, explicit scope in `CapabilityCatalog`, and readiness/direct handler in `ExternalToolGateway`.
3. Add public add-on metadata without personal activation state. Planned/unavailable capabilities stay truthful.
4. Keep interactive Android permission/setup steps out of execution receipts; describe requirements and fail clearly until ready.
5. Test unapproved, read-only, approved, revoked, expired, stale, malformed and retried calls, including another UID. Verify no chat UI/model side effect.
6. Add local diagnostics for exceptions and non-exception failures, and run `node scripts/check-diagnostics.cjs`.

External access never shares the user's model access token or bypasses validator/permission/storage boundaries. Outcomes from external use also need full reconciliation with the future unified focus/audit system; single-app package migration remains R04, not completed by this transport.

## Sources and compatibility basis

- [MCP tools/lifecycle](https://modelcontextprotocol.io/specification/2025-11-25/server/tools), [lifecycle negotiation](https://modelcontextprotocol.io/specification/2025-11-25/basic/lifecycle).
- [MCP transports](https://modelcontextprotocol.io/specification/2025-11-25/basic/transports) permits custom bindings; this implementation does not claim HTTP authorization conformance.
- [Android bound services](https://developer.android.com/develop/background-work/services/bound-services) supplies the native transport; [Android security guidance](https://developer.android.com/privacy-and-security/security-tips) recommends identity-aware platform IPC.

## Headless life tools and retry limits

`read_profile` returns paged sourced facts; `read_checkins` returns paged natural accounts; `save_checkin` saves a quoted morning/night account without a model call or overwriting unmentioned structured logs. `read_life_audit` distinguishes unknown movement, explicit zero and unset targets. Separate grants apply; structured results use `data`.

Reuse a request UUID only for an unchanged retry. Receipts are client-namespaced, but conflicting reuse with changed arguments is not fingerprint-bound yet. This hardening remains open before public interoperability release. New intents require new IDs.

## Physical product verification follow-up

The main app has now been updated in place on the S24. Five dedicated phone-safe real cross-UID integration groups passed for discovery, consent, task create/read/retry, revocation, diagnostics and fixture cleanup. The 49 isolated checks also passed. Other workflows and vendor-specific compatibility remain separate acceptance gates.

## Pizza/companion failure repaired

Owner-reported pizza-options failure traced to contradictory food delegation instructions and an outdated installed Savour APK lacking its data service. Routing corrected; actual service availability checked; Savour updated in place; existing food records remain readable. Fitness/learning can now use bundled local stores when no legacy owner is installed; migration of existing companion data remains open. Passed 46 Simplify emulator groups,11 phone-safe S24 groups and3 live synthetic planning groups. Owner retried the voice request and confirmed it works. Additional Savour UI regression initially hit a system ANR overlay; see [repair evidence](FOOD-ROUTING-REPAIR-2026-11-04.md) for exact boundaries and retry status.

Fitness/learning readiness now includes bundled local stores where no legacy owner exists. Local ownership is pinned; pre-existing legacy data owners remain separate until explicit migration. Food-memory tools still require the compatible installed Savour data service. None of this implements package installation/activation or live ordering.

## Search/location checkpoint — locally verified, device pending

WEB01/WEB02 implemented in source: hosted search with verified source links, precise expected-location windows and coarse current-city permission flow. Latest52full emulator and49isolated groups pass. HTTP400 input/parameter issues corrected; streamed tool/citation preservation added. Final live account proof and S24 installation remain pending because the device disconnected after becoming unauthorized. No live-search success is claimed. MEAL01/MEAL02 record dynamic nutrition/craving/cuisine/culture planning and supplements/reminders; not implemented. See [current evidence](WEB-SEARCH-VERIFICATION-2026-11-05.md).
