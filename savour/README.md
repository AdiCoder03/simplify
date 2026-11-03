# Savour — food memories and craving search

Savour 0.3.0 is a separate Android app (`app.simplify.savour`) with its own launcher icon, process and private local store. It works independently of Simplify and does not require a model account or internet permission.

## What it does

- Saves dishes against the exact restaurant and outlet/area, with liked/neutral/disliked ratings, customisations and tasting notes.
- Records cravings the dish actually satisfied separately from aspects you disliked. Suggested tags from dish names remain explicitly unconfirmed and have lower ranking weight.
- Searches saved memories by taste dimensions, common synonyms, dish type, explicit restaurant name and outlet. Confirmed positive experience outranks inferred tags; liked-only filtering is the default. Negative tastes exclude records with contrary saved evidence. Missing evidence is not a guarantee about ingredients or preparation.
- Retains up to 50 feedback snapshots per dish, so editing a rating or notes does not erase earlier experiences.
- Opens saved official HTTPS Swiggy/Zomato restaurant or dish links for manual menu review, address selection and checkout.

This build does not fetch live menus, automatically import order history, create carts, place orders or pay. There is no platform account connection yet. The short name-based suggestion rules are local heuristics, not ingredient analysis or a model that can know how an untried dish tastes.

## Start

Tap **Remember a dish**, enter its name, restaurant and branch, select a rating and describe what worked. Choose confirmed tastes and disliked aspects. Add full restaurant links from `swiggy.com` or `zomato.com` if you want to reopen them later.

Try a search such as **crunchy and spicy but not greasy**, **creamy pasta**, or select an exact outlet with **All places**. **Your taste** summarizes confirmed feedback. **Speak** uses your installed speech recognizer, which may use its online service; no audio is recorded by a background service.

## Simplify as the master

Install the updated Simplify APK first, then Savour, signed with the same development key. In Simplify or its voice widget, say:

- “Open Savour.”
- “I’m craving crunchy and spicy food.”
- “Savour, remember I loved crispy paneer from Pind.”

The first two open craving search. Explicit “I liked/loved/disliked/hated … from/at …” feedback can prefill a form for review; it is never silently saved. When done, use **Back to Simplify**. Simplify receives only a completion category, not Savour’s food database. A reminder such as “Remind me to order dinner tomorrow at 8 pm” remains a reminder.

Explicit food handoffs work without a cloud model. More ambiguous requests can use Simplify’s connected planner to choose the same bounded handoff tool. Android identity/signature checks restrict the delegation path; there is no arbitrary app-launch tool.

## Storage and extension

FoodRepository separates persistence from the UI. LocalFoodRepository writes a versioned, private JSON envelope with synchronous commits. It preserves unreadable data instead of resetting it, validates edits before writes and bounds the store to 2,000 dishes / 4 MB. TasteMatcher owns the query parser, evidence weights and ranking reasons. OrderingLinks owns the official-domain boundary. FoodActivity renders capture, review and search. HandoffActivity owns the versioned inter-app request/result contract.

Add a platform integration behind an ordering provider later; do not grant the matcher direct payment or browser automation access. Production Swiggy/Zomato ordering remains dependent on their approval and supported account/payment flows. Keep credential stores separate from taste memories and from Simplify’s model credentials.

Backups/export are not implemented. Uninstalling Savour deletes its food memories; uninstalling Simplify does not delete Savour’s store.

## Build and tests

From the repository root, run `./gradlew :savour:assembleDebug :savour:assembleDebugAndroidTest`. The app is independent of the `:app` module at compile time. Both modules can be built with the root `assembleDebug` task. JDK 17 / SDK 35 are required.

Install the debug app and test APK on a disposable emulator, then run `adb shell am instrument -w app.simplify.savour.test/app.simplify.savour.FoodInstrumentation`. Five groups cover durable feedback history, ranking and constraints, ordering-link validation, handoff/capture validation and corrupt-store preservation. No real orders or microphone input are used.

## Savour 0.2.0 appearance

Dark mode is enabled by default. Open **Appearance** for Calm, Harry Potter, Mountain, Beach or Ember. Each has a distinct light/dark palette and matching native controls. Custom background/accent colours are stored separately by mode. Your selection is local to Savour; it uses the same shared palette implementation as Simplify without sharing food records or app preferences.

## Savour 0.3.0 navigation

The home screen is focused on craving search and saved dishes. Use the **⋯ menu** for restaurant/outlet selection, liked-only filtering, taste profile, appearance and clearing search. Active filters stay visible below search. The mic is aligned to the left of the search field; header, content and capture action share consistent horizontal gutters. Dish capture/review and signed Simplify handoff behavior are unchanged.
