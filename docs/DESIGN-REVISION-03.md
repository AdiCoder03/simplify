# Revision 03 — one natural account, no category form

4 November 2026. Records the user's explicit changes to Proposal02. These requested removals are being applied to the check-in; this is not blanket approval of other screens or the portrait.

## User-directed changes

- Remove explicit “optional” labels, separate reflection prompts/expanders and routine change/update controls from the daily interaction.
- Remove separate activity/social fields, switches and sections. Use short guidelines reminding the user what they can talk about, then let them give one natural account by voice or text.
- The user tells the agent explicitly when something needs changing. Do not make them manage parallel forms or treat the guideline as a checklist.
- Retain the caring, focus-first direction: broader reassessment at night/weekly or on request; no guilt-driven home dashboard.

## Night check-in

```text
Back                                         Tonight
How did today feel?

You can tell me about movement or exercise, people
you spent time with, how you felt, and anything you
noticed about yourself. Mention anything you want
me to remember or change.

┌ Your day ─────────────────────────────────────────┐
│ Tell me about your day…                           │
│                                                  │
│ [mic]                                            │
└──────────────────────────────────────────────────┘

                   [Save check-in]
```

One narrative input, speech and one save action. No extra category box, social-attendance switch, activity-minutes input, reflection expander, “optional” badge or step-by-step completion requirement. The night capture also avoids the crowded horizontal life-section tabs. General navigation/settings remain available elsewhere; no daily editing task is added.

The compact morning screen no longer labels AI as “optional”; its local-save guarantee remains. Weekly reflection should follow the same one-account/guideline principle when its UI is implemented. Changes to focus, records, preferences or goals are expressed to the agent rather than presented as repeated configuration chores. Core documents/settings may still provide access when deliberately opened.

## Data and flow guarantees

- Save the original account locally before network-dependent work. Speech cancellation or a model failure must not erase it.
- Preserve earlier activity totals, attendance and feedback when an updated narrative does not mention them. Missing details are unknown, not zero/no/false.
- Only explicit reports support structured movement/social/mood/reflection records; a guideline is not evidence an activity occurred. Never guess durations or mood scores from tone.
- Agent-based extraction/corrections must be retry-safe and preserve provenance. Do not claim the entire narrative-to-ledger path is implemented merely because the capture screen exists.
- Keep storage categories separate internally without making the user fill separate category forms.
- Retain existing alarm/calendar/check-in behavior. No new reflection schedule or mandatory follow-up questions.

## Implementation boundary at this checkpoint

Implemented locally: single narrative night capture, mic/guideline/save, removal of category inputs/optional labels, and narrative-only persistence that preserves legacy structured records. Isolated emulator/S24 backend checks and emulator UI/regression checks are recorded in the verification report.

Still open: normal S24 screen installation/verification, reliable agent extraction and explicit corrections from one account, weekly UI integration, revised home/package implementation and separate portrait approval. No unreviewed full-app build is being deployed to the user's phone.
