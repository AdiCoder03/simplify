# Immediate voice entry and welcoming portrait — 4 November 2026

Explicit owner feedback authorizes this revision. Intentional Home/assistant/menu voice entry starts one foreground recognition attempt. New Activity audio-mode intent is consumed once; saved-state recreation does not rearm it. Permissions/provider availability and busy state still apply. Dictation behavior is unchanged. Portrait now has open eyes and a relaxed expression; Home adds a small companion during text focus/nonempty draft; assistant text view retains its portrait.

## Evidence

- Offline app/test APK build passed: work/voice-welcome-build.log.
- Full emulator suite: 42 integration groups passed: work/voice-welcome-emulator.log. Home check now asserts portrait visibility during typing. Assistant composer checks assert portrait presence.
- Manual synthetic-emulator inspection confirmed the revised portrait. Explicit audio-mode entry reached the speech-provider-unavailable message without a second tap (work/voice-entry.xml). This emulator has no recognition provider; it does not prove successful audio capture. An earlier permission prompt was resolved only on the disposable emulator.
- S24 in-place app/test installation succeeded, but current phone-safe run failed at Actual Android caller identity during cross-app consent (work/voice-welcome-s24.log). Android subsequently reported mDreamingLockscreen=true / NotificationShade. Treat this run as failed/pending rerun, not a passing device test. Fixture cleanup runs in finally. No personal speech was deliberately captured by the automated phone tests.
- Owner asked to unlock and to verify first-tap listening, cancel and portrait comfort. Pending response. Full rotation/resume/permission-denial recording matrix also remains open.

Current development APK SHA-256: a8842d05c3ee96b3405b77daf63780ae64b01f3655f24a73dd5de421de890f39

No universal success claim; previous 6-group phone result applies to the prior composer build.

## Long wavy hair and tapered face follow-up

Owner explicitly requested long flowing wavy hair and a long sharp face, superseding the original curls/rounded face. Updated the existing native vector portrait, retaining open eyes and glasses. Build passed (work/wavy-portrait-build.log), revised emulator portrait visually inspected, and 6 focused integration groups passed on emulator and unlocked S24 (work/wavy-portrait-emulator.log, work/wavy-portrait-s24.log). Current APK installed in place. This clears the previously locked-device consent rerun; real first-tap speech/provider capture and owner appearance feedback remain pending. No personal speech recorded for these tests.

## Jaw, round glasses and eye-depth refinement

Owner explicitly requested a color boundary at chin/neck, circular glasses and sharper/deeper eyes. Implemented darker neck fill plus fine jaw contour, true circular frames without horizontal scaling, almond eye contours, stronger upper lids and shaded irises/highlights. Build passed (work/portrait-depth-build.log); synthetic emulator preview visually inspected. Six existing focused groups passed on emulator and S24 (work/portrait-depth-emulator.log and work/portrait-depth-s24.log). In-place S24 install succeeded; personal data was not reset. These checks prove rendering/workflow, not aesthetic approval; owner review requested. Live first-tap speech feedback remains open.

## Softer chin without an outline

Owner requested softening the pointed chin, then clarified that neck color contrast alone is sufficient and the deliberate jaw line should be removed. The chin now has a rounded contour and no drawn jaw edge; darker neck fill remains. Current build passed (work/chin-no-outline-build.log) and 6 focused emulator groups passed (work/chin-no-outline-emulator.log). In-place S24 installation succeeded. Owner visual review remains pending.

The preceding soft-chin phone run stalled after five cross-app groups, including fixture cleanup, and was deliberately stopped/reopened; its result reports Process crashed after intervention (work/soft-chin-s24.log). Do not count it as a complete phone pass. New defect QA06: investigate the intermittent stall entering the assistant/composer check, including activity/TTS lifecycle; cause unconfirmed. No data clear/uninstall was performed. Full current-build device test remains pending; previous successful 6-group phone runs are historical.
