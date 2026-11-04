# Simplify delivery and approval workflow

Effective: 4 November 2026. User instruction: every feature/fix must be tested locally and on the phone; all interface designs require approval. The initial audit was documentation-only; the subsequent “start working” instruction authorizes implementation subject to these gates.

## Start each work session

1. Read PROJECT-TODO.md, IMPLEMENTED.md and the current diff. Preserve interrupted work and user data.
2. Add new requests immediately with stable IDs and acceptance criteria. Mark superseded decisions explicitly; do not silently drop requirements.
3. Choose a small end-to-end slice and announce its scope. Resolve architecture/dependencies before increasing feature breadth.

## Design approval gate

- Present a concrete screen/interaction proposal with meaningful states: normal, empty, loading/error, keyboard, light/dark and accessibility where relevant.
- Ask for approval of that specific revision before implementing interface changes. Record the user's actual response and any requested revisions in the ledger.
- Earlier blanket permission, silence, installed drafts or elapsed time are not approval. Non-UI investigation, tests and backend work may continue independently where authorized.

## Implementation gate

- Keep feature packages independent behind narrow typed contracts, with shared appearance and one user-facing Simplify shell.
- Make saves/receipts retry-safe, preserve migration data and record failure truthfully. Online/local model output never bypasses validation.
- Keep explicit consent and privacy rules: temporary context images by default, progress photos private/local, optional integrations/permissions, no secrets in source/diagnostics.
- Preferred agents must use the same validated tool/storage boundaries. Publish discoverable capability metadata, accurate readiness and explicit scopes; never make Simplify's chat a mandatory execution hop. New packages must declare their external tool/permission adapters.
- Every failure path needs redacted local diagnostics, including callbacks/false statuses and recovered fallbacks. Run `node scripts/check-diagnostics.cjs`; expected nonfailure control flow must be documented. See DIAGNOSTICS.md. Do not mistake catch-site coverage for proof of universal durable capture.

## Verification gate

For each backlog item, maintain this record:

```text
Requirement ID / scope:
Acceptance criteria:
Design revision + approval evidence (or not applicable):
Code revision/build ID:
Local tests + result/date:
Emulator UI/manual checks + result/date:
S24 version/build + steps + observed result/date:
Failure/permission/offline/retry cases:
Data migration/privacy checks:
Remaining limits/dependencies:
Status: open / draft / locally verified / device verified / complete
```

- Run meaningful automated/local checks for the behavior changed, then relevant regressions. Do not count existing tests as coverage of newly added code.
- Inspect approved UI on the emulator and S24, including actual mic/keyboard/audio interactions when changed.
- Test each feature/fix on the user's S24 using harmless fixtures and authorized real services where necessary. Do not run test runners that reset personal stores on the phone.
- An installed build, successful compile, mock provider, screenshot or plain-text AI response proves only its own narrow behavior.
- If the phone/account/permission is unavailable, retain the item as device verification pending. State exactly what passed and what remains; do not mark complete.
- Test actual failure modes: revoked permissions, model/network failure, low battery, interrupted requests, retries and restart where applicable.

## Close and release

1. Update the to-do entry and implementation inventory with evidence. Only close after local and S24 acceptance plus UI approval when applicable.
2. Update user-facing docs to describe actual behavior and limitations; preserve historical test reports as dated evidence.
3. Build final artifacts only after a successful build exit, verify signing/version and in-place data preservation. Do not mistake old APKs for fresh builds.
4. Push/install only within the current authorized scope. This documentation-only audit does not authorize a new push in this turn.
5. Report what works, what was tested and what remains. Keep unresolved defects visible and prioritize regressions over adding more features.

## Ongoing requirement capture

Every new user message must be reconciled against the active backlog: add, refine, supersede or answer it explicitly. At each checkpoint, review outstanding IDs against the conversation since the last checkpoint. Keep completed work with dates/evidence and link follow-up defects rather than overwriting history.

## Owner feedback and current push authorization

Latest owner instruction explicitly authorizes pushing current progress. Earlier documentation-only no-push restrictions were turn-specific. Keep drafts and remaining acceptance visible. At interface milestones, request owner design approval and ask about actual experience; ask for hands-on checks where speech, comfort or physical behavior cannot be established automatically. Never treat automated UI checks as subjective approval.
