# Online search and location — 5 November 2026

Status: implemented and locally verified; final physical/live-account acceptance pending. Not a claim that web search is already working on the installed phone build.

## Implemented

- web_search(query,location,at,needs_location) performs a separate read-only hosted web lookup. The user can ask for current public information, local options, places/services and source links. General food style questions remain answerable without search; nearby/current restaurant requests select search rather than a records screen.
- The search model receives only the query, selected place, basis and requested/lookup timestamps in message-list format. It receives no full task/profile/calendar history from the search execution step. Normal planner context behavior remains separate. No browsing result becomes an application action, purchase, booking or payment.
- Results require a completed web_search_call plus safe provider citation metadata and usable text. Source URLs are displayed in the existing conversation and are clickable. No uncited model answer is passed off as live evidence. A successful server response alone is insufficient.
- Streaming now retains completed output items and citation-added events when terminal output is thin. Text fallback preserves existing annotations; refusal, index/type/ID conflicts, partial streams and incomplete terminal states still fail closed.
- Search location priority: explicit named place; precise saved expected-location window matching the supplied offset timestamp; matching dated planned city (marked date-level/arrival uncertainty); on-demand fresh approximate device city for current nearby searches. A specified time more than 30 minutes from now with no matching expected location is not silently replaced with today's GPS. Conflicting plans request an explicit place. Global search needs no GPS.
- save/read/delete_location_plan tools store explicit sourced places and offset-based point/time-window plans. End time is exclusive; empty end means only that timestamp, not an invented duration. Existing plans can be corrected by ID or explicitly cancelled, appear in About me Markdown, and are not proof of actual attendance. Planner context includes at most20 compact plan summaries.
- Only approximate Android location permission is requested on demand through the existing assistant. Permission denial keeps search retryable and allows explicit-city searches. No continuous/background tracking; device coordinates are not persisted or sent to the search model. Android's geocoder resolves a city and may itself use a system network service. Permission/fix/geocoder failures are explicit and logged without query/coordinate text.
- External-agent access requires new web:search plus models:invoke grants. Personal location selection additionally needs location:read; Android permission remains independent. Saved location plans use existing profile read/write scopes. Discovery marks web_search draft until live acceptance.
- Existing event-search request format also corrected to message-list input and no unsupported max_tool_calls field. Its live event accuracy remains a separate acceptance item.

## Evidence

- Final app/test/isolated APK builds passed offline (work/web-search-final-build.log).
- Latest full emulator suite:52groups passed (work/web-search-final-emulator.log).
- Latest isolated parser/protocol/UI suite:49groups passed (work/web-search-final-isolated.log).
- Focused suite including precise plans, source attribution, scoped denial and mocked transport:18groups passed before final current-city error wording/context minimization (work/web-search-location-emulator.log); final full suite covers the changed search policy/parser/storage code.
- Source audit:203 logged catches,4 expected-control-flow,16 logger-self-protection. Whitespace checks pass.
- Initial mock SSE fixture omitted the event type; corrected before passing stream tests. A test-only missing import was fixed; no failed build was installed.
- Early S24 prototype installed, but its phone-safe run failed during foreground cross-app consent. Live public-city tests exposed HTTP400 Input must be a list, then Unsupported parameter:max_tool_calls. Both request-shape issues corrected in source. A subsequent200response lacked accepted final citation evidence under the old parser; new streamed metadata handling is locally tested but has not been rechecked against the real account. A later attempt encountered a socket error. No successful live-search result is claimed.
- S24 then became unauthorized and disconnected. The final source/build is not installed or physically accepted. Owner reconnection/USB-dialog request remains pending. There is no matching advertised wireless endpoint. One computer-side auto-review timed out; the retry succeeded, so the remaining block is device access, not an unsafe-action rejection.

## Remaining acceptance

Reconnect S24, install final app/test APK, run focused and isolated checks; rerun liveWeb public-city lookup and inspect actual search/tool/citation metadata. Resolve any remaining service restriction rather than faking results. Then verify the real on-demand permission/current-city flow, denied/stale/unavailable cases, a saved future time-window search and owner experience. Normal provider/model support, source accuracy and future availability cannot be inferred from mock results. Supplement/meal planning is backlog work only.

## Artifacts and contract

Development version remains0.9.0/code10. Final app APK SHA-256:63406dd258563daf4263adb40b4c9475dfb9b09cf339f55ab83baa73dfd86c96
Final test APK SHA-256:a61ce1ad27269039d4c389b60aff321b114fce1f6e89411b272a32c4f67a6316

Official reference checked:[OpenAI web search](https://developers.openai.com/api/docs/guides/tools-web-search). Actual subscription-backed endpoint validation is narrower than the generic API:do not reintroduce rejected parameters based solely on the reference. Two focused searches are requested in instructions; this is not a server-enforced tool-call cap.
