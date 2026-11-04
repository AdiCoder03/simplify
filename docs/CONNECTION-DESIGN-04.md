# Connection design 04 — use your preferred agent

4 November 2026. **Approved by the user: “Approve connection design”. Implemented in the working tree.** Production screens passed emulator tests; all 49 isolated checks also passed on the S24; full installed-product verification remains pending. See [current verification](EXTERNAL-AGENT-VERIFICATION-2026-11-04.md).

## Normal use

After a connection is approved, use the chosen agent's own interface. Simplify supplies authorized tools and add-on discovery directly. No Simplify chat, ChatGPT sign-in or extra LLM call is needed for a direct supported tool. Explicit Android permissions and feature availability still apply.

MCP support or a native adapter must exist in that agent. An app cannot add tool support inside an unrelated closed agent app. The current backend is a native Android MCP custom transport; it is not yet a hosted/Streamable HTTP endpoint that every existing MCP client can configure by URL.

## One-time connection

Only when the user asks to connect an agent:

```text
Back                                      Connections
Use Simplify with your agent

[Detected compatible agent]
Publisher / verified app identity

This agent is asking to use:
  Reminders               Read and change
  Learning                Read and change

It can use these features in its own interface.
You can disconnect it whenever you want.

                   [Allow access]
                       Cancel
```

Show the actual requested groups, not every possible permission. Do not preapprove unrelated data, diagnostics or model use. The user can narrow the requested scope before allowing access. No grant is created by discovery, installation or merely opening this screen. The caller's real package/UID/certificate is verified; a claimed display name is not identity.

The grant records read/write scopes and a bounded lifetime (proposed initial default90days). Expiry/renewal must be clear in connection details, without a repeated daily configuration task. Read-only access is a distinct choice when the agent only needs retrieval. Enabling online profile learning needs separate model-use consent, not just routine-setting access. Data the user shares with the preferred agent is subject to that agent's own processing; Simplify does not send its model credentials to the client.

## Manage an existing connection

Connection details show the approved feature groups, verified identity, last approval/expiry and a single Disconnect action. Disconnect stops future access immediately; already committed actions are not undone. An in-flight operation can finish, so the UI must not claim revocation cancels a committed reminder. Reconnecting the same verified identity preserves the retry namespace.

New features/add-ons are discoverable without being silently enabled. Unsupported/draft features are labelled accurately. If the chosen agent has no compatible adapter, say so clearly; do not show a fake Connected state or force its requests into Simplify chat.

## Diagnostics

Settings → Diagnostics is a quiet, deliberately opened screen. It shows redacted timestamp/component/error-type/code/correlation metadata, with pagination and a copy/export action. No raw conversation, token, photo or exception-message display by default. Logs remain local, bounded to200events/14days; no background uploading or repeated failure notifications. A Clear action is explicit, not automatic erasure after a successful fallback.

External diagnostics access is separately approved under `diagnostics:read`; access to reminders or learning alone does not include it. Disk failure leaves a bounded in-memory fallback and sanitized Android log entry; storage failure, power loss and OS termination mean universal durable capture cannot be promised.

## Approval boundary

Approve/revise this one-time connection and deliberately opened diagnostics concept before implementing the screens. This does not approve unrelated home/package/portrait layouts or grant any actual third-party app access. Current backend defaults to deny until a real user approval mechanism exists; grants in tests are synthetic emulator fixtures only.
