# Pizza request / companion repair — 4 November 2026

## Report and diagnosis

Owner reported that talking to the agent about pizza options produced a companion failure. Phone diagnostics contained repeated DomainScreen failures originating in CompanionData.call. The installed Savour 0.3/code3 APK did not declare CompanionService, although newer Simplify domain screens depended on it. Merely checking package installation and signing identity was insufficient. Separately, ToolCatalog still instructed the planner to delegate all food requests to Savour while later instructions said to keep them in Simplify. Broad deterministic craving/hunger routing also intercepted ordinary conversation.

## Fix

- Removed contradictory delegation instructions. General food/pizza ideas stay conversational; saved-memory tools apply to explicitly requested previous/liked dishes. Explicit records navigation still works. No live menus, prices, delivery availability or order/payment capability is invented.
- Narrowed deterministic navigation to explicit open/show/browse commands. Added an explicit saved-memory query route, retaining reminder precedence.
- Companion availability now checks the actual enabled/exported data service as well as the same signing identity. Binding failure emits safe diagnostics.
- Updated the owner's existing Savour install in place to the current compatible APK, preserving its private food store. No uninstall/data reset/import was performed; existing records were read successfully through the bridge without printing their contents.
- Fitness/learning domain screens and tools now use bundled local engines when there is no installed legacy owner. If an old companion is installed, it retains ownership; do not silently fork or overwrite its records. Existing legacy migration and full package activation remain unfinished. Food storage still uses the compatibility bridge pending migration; ordinary food suggestions no longer depend on it.

## Verification

- All product debug/test modules build offline (work/food-repair-build.log); added tests build (work/food-repair-tests-build.log).
- Full Simplify emulator suite: 46 groups passed (work/food-repair-full-emulator.log).
- S24: 11 phone-safe groups passed (work/food-repair-s24.log), including local fitness/learning writes/retries in prefixed test stores, compatible read-only food access, native scopes/revocation, composer and voice gates. Synthetic stores were removed; personal food records were only read locally.
- S24 real-model synthetic suite: 3 groups passed (work/food-repair-live-s24.log): reminder, pizza options with a nonempty conversational answer and no companion action, and exact-note check-in. No personal context was sent.
- Owner retried the original voice pizza request and explicitly confirmed: Yes, it works now.
- Diagnostics source audit:198 logged catches,4 expected-control-flow,16 logger-self-protection.
- Additional Savour UI suite encountered a system-level emulator ANR overlay; first attempt failed its accessibility-menu check (work/food-repair-savour.log). Emulator reboot/retry tracked below; this failure is not hidden or counted as passing.

## Build fingerprints

Simplify APK SHA-256: fb4c1a72b2b0c529d6e3d88798c3962e385e536c9f74b8d0b7abc8db17b81ef8
Savour APK SHA-256: 7043a0df67ffb6fe7710ad20fd569a9e6b546dc821cde2a81182956e2ab44499

Development version numbers remain 0.9.0/code10 and0.3.0/code3. No claim of a finished single-app migration or automatic live food checkout integration.

## Final storage and regression follow-up

Local fitness/learning ownership is durably pinned before local record access. A later companion installation cannot silently redirect those records; companions already present at first use retain ownership. No legacy data is merged or deleted. Optional agent learning context follows the chosen local owner. Tests check the persisted local-owner marker and clean its prefixed fixture preferences. Full migration remains separate.

Final build passed (work/food-repair-final-build.log), full emulator46groups and phone-safe S24 11groups passed again (work/food-repair-final-emulator.log, work/food-repair-final-s24.log). Savour UI suite passed all7groups after emulator reboot (work/food-repair-savour-retry.log); initial system-ANR failure remains recorded. Live3group evidence predates only the storage-owner pin, with planner instructions/provider unchanged; no unnecessary repeat live requests were made. Final Simplify APK installed in place and conversation opened.
