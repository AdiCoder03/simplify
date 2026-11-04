# Proposal 01 — one Simplify, calm daily attention

4 November 2026. Status: **superseded by [Proposal02](DESIGN-PROPOSAL-02.md) after user feedback; the always-present attention home was not approved**. Retained as design history, not an implementation instruction.

## Product structure

One launcher, one app and one conversation. Core reminders, daily check-ins, documents and settings remain available. Food, Fitness, Learning and Music are optional feature packages. Start with explicitly enabled in-app modules; do not require separate companion APKs. Later downloadable delivery can use the same contracts if it becomes necessary. This first phase does not promise Play-delivered dynamic modules.

Do not auto-enable a package from an inferred interest. If the user explicitly asks for a capability that is disabled, offer one clear Enable action explaining permissions/storage/integrations. Turning a package off hides its surface and stops its schedules/integrations; existing records remain until explicitly deleted. Show those records and delete options in package settings. Migration is additive and verified before any old companion can be removed.

## Home — dark default

Warm charcoal canvas, slightly lighter cards, soft sage accent, warm white primary text and muted secondary text. All existing themes retain distinct light and dark variants. 20dp outer gutters, 12dp card gaps, 48dp minimum touch targets. Small-looking icons can retain a larger invisible touch area.

```text
Simplify                                      Settings
Good evening.
You made room for a few good things today.

┌ Today went well ──────────────────────────────────┐
│ A walk and some reading                           │
│ Based on your check-in · edit                     │
└──────────────────────────────────────────────────┘

┌ A little attention ───────────────────────────────┐
│ How is the report going?                          │
│ [Done]  [More time]  [Leave it for now]             │
└──────────────────────────────────────────────────┘

             quiet themed illustration

This week                       View your reflection →
You returned to guitar practice twice.

[mic] [Tell Simplify what's on your mind…]     [send]

    Reminders         Explore         Documents
```

Home shows at most one attention card and one short wins summary. Evidence is visible; no fabricated congratulations or completion claims. With insufficient records, use a warm neutral greeting/artwork rather than implying an unlogged day went badly. “Leave it for now” only dismisses the home card for an agreed interval; it does not silently cancel the reminder or goal. Actual overdue-alarm controls remain clear and separate.

While typing, the artwork/wins section contracts, the left mic stays available, and only a compact send icon sits beside the field. Android Back closes the keyboard without losing the draft. No calendar grid or long overdue list on home. Reminders opens the full backlog.

## Morning check-in

```text
Back                                      Morning
A gentle start.
What's on your mind for today?

┌──────────────────────────────────────────────────┐
│ A priority, a thought, something to make room for… │
│                                                  │
│ [mic]                                            │
└──────────────────────────────────────────────────┘
                 [Save check-in]
                  Plan with Simplify →

              Today at a glance ▾
```

One primary save action; compact secondary link with breathing room. Save works on the phone before optional AI planning. Planning can suggest 1–2 realistic next steps and ask whether an ambiguous thought needs a reminder; it does not turn every intention into an alarm. Show explicit saved/failed state. Today at a glance is collapsed unless opened. Night check-in follows the same visual rhythm and asks what actually happened, with optional activity/social details.

## Explore / package management

```text
Back                                       Explore
Make Simplify useful in your own way.

Food       Memories, cravings, reviewed deals    Enable
Fitness    Workouts, cardio, local progress      Enable
Learning   Skills, practice and sources          Enable
Music      Familiar songs for your needs        Planned

Enabled packages open their own focused screen here.
Conversation can use any enabled package directly.
```

Only implemented, verified packages may offer Enable. Music remains labelled Planned until supported provider connections actually exist. Each enabled package has a focused overview, a small add action and a menu for history/settings/sharing. No mandatory extra apps or pages containing every form at once. Technical configuration belongs in settings, not daily use.

## Voice and agent appearance

Voice is a dedicated face-first screen with the requested curly-haired woman and owl-style glasses, one listening/talk control and a small exit-to-text control. Text chat also shows the face and a friendly greeting. History is hidden during voice. The portrait itself needs a separate visual approval; approving these layouts does not approve an unseen illustration. Voice/name/style remain customizable.

## Weekly focus

One Sunday-afternoon briefing: wins, evidence of repeated interests/effort, up to two suggested active pursuits, a small revisit list and anything requiring attention. Show “suggested from your recent pattern” and allow Keep / Change / Not now. Explicit user corrections take precedence. Other ideas remain stored, not treated as failures. No numeric productivity score or assumed capacity.

## Approval scope

Approval of Proposal 01 covers these layouts/interactions and the in-app optional-package direction. It does not close any implementation/test item, approve the portrait, authorize external purchases or prove provider integration feasibility. Record the user's response in PROJECT-TODO.md before UI implementation. Any material design change returns for review.
