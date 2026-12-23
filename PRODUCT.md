# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Stack

Kotlin, Jetpack Compose, single-activity app, minSdk 33. Local-first: one versioned JSON snapshot of the game state (kotlinx.serialization, AtomicFile), AlarmManager for reminders and the end of a focus session, a foreground service for the running session. 3D on an embedded Godot 4.7 engine (Compatibility renderer). No account. No network unless the owner turns on the local sky (in Settings): then the app sends a rough location, rounded to one decimal (about 10 km), to Open-Meteo (open-meteo.com) for the weather, at most every 30 minutes while it is open. A town typed instead of the location goes to Open-Meteo's geocoding. Nothing else leaves the phone.

## Users

The owner first: one person who wants to keep good habits and stop putting things off. Public second: the app is open source and anyone may install it, but a feature earns its place by helping the owner in daily use.

## Product Purpose

A habit tracker wrapped in a village builder. Habits and focus minutes become resources; resources build a village, train an army and win a campaign. The village and the war are the reason to come back. Habits come first on the home screen, and every kept habit visibly changes something in the village (decided 2026-12-23). Success: the owner opens it daily and keeps more habits.

## Positioning

The paid apps in this niche (Monke: every feature behind a subscription, 3.0 on Play; Finch, Focus Friend and Forest: upsells and paid skins are the top complaint) lock the game behind a paywall. Keepwell is free, GPL-3.0, has no account and no tracking, and never takes back what the user built. It borrows from Clash of Clans (base building, deploy-and-watch battles) and Age of Empires (ages, a campaign of places to take) with their build timers but without gems, paid speed-ups or other players. Focus is the only speed-up.

## Operating Context

- Daily check-ins on a phone, often in short bursts: tick a habit, collect the day's yield, build or train, leave.
- Focus sessions with the phone face-down or in hand, where leaving the app is the failure mode.
- Battles are short (15 to 50 seconds) and always started by the user.

## Capabilities and Constraints

v1 pillars:
1. Habits build a village: each kept habit brings in its share of the day's harvest and one deed; a focus session held to the end gives a deed too. Starting a building or an upgrade, building an outpost and launching an attack each take a deed, so the habits kept today set how much the village can do (`core/Deeds.kt`, decided 2026-12-07). Unspent deeds carry over up to a cap. Focus minutes and timed habits kept in their window pay embers.
2. War the user starts: a campaign map of seven targets over three Hearth levels; deploy-and-watch battles; iron only comes from war; taken places pay tribute.
3. Defence the user starts: raiders attack the hall in three waves; whatever breaks is repaired at once, win or lose.
4. A reason to come back: a full day brings a gift, some gifts bring an animal that moves in for good, and coming back after four days or more brings one too. Gifts count full days, never days in a row (`core/Gifts.kt`).
5. One reminder a day for the whole village, at a time picked on the first screen or not at all, and a home screen widget that keeps a habit with a tap (`core/DayCall.kt`, `widget/TodayWidget.kt`).
Habits only: the owner decided on 2026-12-06 that the game has no tasks or to-do list, and no easier version of a habit.
Quit habits (decided 2026-12-07): a habit can be one to stop, such as smoking. It names a normal habit the owner does instead when the urge comes. The owner confirms each evening that they did not ("Not today"); nothing keeps it by itself. A kept day pays like any kept habit. A slip takes nothing away and resets no count: the game shows the total of kept days ("23 days without"), with marks at 1, 3, 7, 14, 30 and 90 days. An Urge button runs a ten-minute timer that shows the replacement; holding to the end pays a few embers, at most three times a day. Its place in the village is a cairn that gains a stone per kept day. Its name never shows in a notification, a reminder or on the lock screen (`core/Quits.kt`).

Out of v1: gods and myth powers, app blocking (needs Accessibility), other players.

Name: Keepwell (a keep, kept well). Resources, four as in Clash of Clans: timber builds, food feeds the army and the forge, iron comes from war, embers come from effort. Hearth levels, each with a name: Spark, Kindling, Ember, then one more per content drop.

## Brand Commitments

- GPL-3.0.
- No store release for now. Releases are GitHub Releases, installable through Obtainium; the README carries an Obtainium badge.
- Must not resemble Monke: no monkeys, bananas, islands-with-cartoon-animals look.
- Must not copy a specific game's names, characters, art or maps.

## Evidence on Hand

None. No users, ratings, testimonials or press exist. Do not invent any.

## Product Principles

- The village is never taken away. A defence repairs everything. Troops sent into an attack are spent, as in Clash of Clans; the ones kept back stay in camp. A missed day costs momentum, never the village.
- War and defence happen only when the user starts them.
- Starting beats finishing: the smallest possible start is always one tap away.
- Every game layer serves a habit or a start; decoration that does neither is cut. The one kind of decoration is the keepsake: each marks a milestone the owner reached in a habit or in focus, and is bought with embers. Nothing in the game is sold for speed, and no decoration is sold without its milestone.
- Local and private by default.
