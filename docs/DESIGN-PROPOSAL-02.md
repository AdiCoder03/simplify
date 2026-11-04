# Proposal 02 — caring support and protected focus

4 November 2026. Replaces Proposal01's always-present attention/wins home. **User requested further changes: [Revision03](DESIGN-REVISION-03.md) removes explicit optional labels, separate reflection/activity/social sections and routine change controls.** This document is design history where it conflicts with that revision; other screens/portrait are not implicitly approved.

## Governing purpose

Take care of the user's experience and help them accomplish what matters to them. Be encouraging, caring and calm. Quality of support matters more than speed of feature delivery. Perfection is not an expectation placed on the user. A productive focus session must not be interrupted by comparisons with everything else they could have done.

Keep broader attention items, imperfect outcomes and reassessment in the nightly and weekly reviews, or an explicit requested review. Do not place an always-visible attention list, deficit count, guilt score or overdue-goal badge on home. One active focus can be shown clearly; a second pursuit can remain in the background without competing for attention. Explicit user-scheduled reminders still work as requested. This policy does not silently disable alarms, calendar events or urgent requests.

## Home

```text
Simplify                                      Settings
One thing at a time is enough.

                quiet themed illustration

┌ Your focus for now ───────────────────────────────┐
│ A little time with guitar                         │
│ A few minutes is a useful start.                   │
│ [Continue]                      Change focus →     │
└──────────────────────────────────────────────────┘

             I'm here when you need a hand.

[mic] [Tell Simplify what's on your mind…]     [send]

    Reminders         Explore         Documents
```

The focus must come from an actual chosen task or an inspectable tentative suggestion grounded in repeated interests/effort. Do not invent a specific activity for an empty account. With no usable focus, show the illustration and a neutral invitation: “What would you like to make a little room for?” The example guitar text is illustrative, not an assumption about this user. Continue opens the relevant item; Change focus is a light optional action, not a daily setup requirement. No timer, tracking or reminder is started unless explicitly requested.

Home stays calm while the user works. No automatic cycling among neglected goals, no unsolicited audit appearing after a completion, no automatic promotion of every unfinished intention to urgent. The full backlog remains reachable through Reminders/Explore without demanding attention. Explicit due reminders retain their delivery flow; home does not become a second broad audit channel.

While typing, illustration/focus contracts to keep the composer visible. The mic remains at the left; compact send at the right; Back dismisses the keyboard and preserves the draft. Default dark/paired themes, spacing, touch targets and accessibility follow Proposal01. The portrait still needs its separate visual review.

## Night check-in and reflection — one flow

```text
Back                                         Tonight
How did today feel?
A few words are enough. No perfect day needed.

┌ Your day ─────────────────────────────────────────┐
│ What happened, or what you would like remembered… │
│ [mic]                                            │
└──────────────────────────────────────────────────┘

              Activity & social details ▾

              A little reflection (optional) ▾
              What helped you today, or what would
              you like to understand a little better?

                     [Save check-in]
                  Review with Simplify →
```

Reflection is a collapsed optional section in the existing night check-in; at most one question is offered. Skipping it never blocks Save, marks a missing day, creates a streak or causes a follow-up nudge. If opened, it has one text field with speech input using the existing tap-to-talk flow. Save persists the check-in and any explicitly supplied reflection before optional AI. Existing manual movement/social totals and Health Connect behavior remain intact. Optional suggestions/revisiting appear only when opening this review, not on ordinary home.

## Weekly briefing and reflection

Use the existing configurable Sunday-afternoon review. Begin with meaningful effort/wins supported by actual logs, then show one or two realistic focus suggestions and a short revisit list if useful. Explain evidence and uncertainty without scoring productivity or comparing the user to an ideal schedule. Capacity, rest and changing priorities are legitimate. User corrections override inferred patterns.

Offer one optional reflection: “What felt worth making room for, and what would help next week feel gentler?” Keep edits, skipping and changing focus lightweight. No extra reflection notification or parallel weekly routine is added. Broader open items remain here or on explicit request. Missing activity records are unknown, not zero effort or a failure.

## Morning, packages and documents

Keep Proposal01's compact morning capture, local-save-first behavior and optional planning. Keep one Simplify launcher with explicitly enabled in-app packages, focused domain screens and core documents/settings. Reflection records are inspectable/editable/removable through Documents → Reflections and explicit conversational requests. They remain distinct from moods, facts and goals; insights do not silently become facts, commitments or rewritten personality documents. Details of the reflection-list/editor layout will be reviewed before implementation.

## Flow and privacy contract

- Preserve current task IDs, receipts, calendar integration, alarms, check-ins, draft recovery and speech cancellation.
- Fit reflection into existing night/weekly saves; add no mandatory step, separate prompt schedule or background inference.
- Self-reflections save locally without either online or local model. No default inclusion of the raw reflection journal in online planning context. Explicit conversational saving/reading through an online agent still uses that provider.
- A failed canonical save must not open planning as if it succeeded. Failed secondary indexing must not misreport a saved note as lost.
- Allow explicit on-demand reflection outside periodic reviews without making it another obligation.
- Verify actual warm/caring behavior with examples and feedback; a policy string alone is not proof the model follows it.

## Approval record

The user requested the above changes in response to Proposal01; the original always-visible attention design is not approved. This document makes the revised interaction concrete for confirmation. Current backend preparation may proceed independently; the revised layouts, review composition and reflection editor still require the user's design approval. The woman's portrait remains a separate approval.
