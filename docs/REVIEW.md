# Keepwell: gameplay and habit review

Reviewed on 2026-12-05 against the `feat/four-resources` branch (pull request 47, four resources and embers, not merged yet): `core/` (Game, Village,
Goals, Growth, Gates, Nudges, Trader, NightWatch, Onboarding, Campaign), the habit list UI and the
reminders. The G and H numbers are referred to from [ROADMAP.md](ROADMAP.md).

## Summary

The foundation is strong. The four resources are clear. Focus is the only speed-up. Hearth levels
wait for active days, there's a campaign with bosses, and `PlaythroughTest` keeps the pacing
honest. Two kinds of problem stand out:

1. **The game side is thin where Clash of Clans is rich.** There's no collect moment, no storage,
   few troops and defences, embers have little to spend on, and there's nothing to do once the
   campaign ends.
2. **The habit side rewards ticking more than building habits.** Every habit pays the same, so
   adding easy habits is the best strategy. Weekly habits can be ticked every day for full pay. A
   tap on "just 2 minutes" counts as an active day (gone with the tasks on 2026-12-06). Momentum is invisible. Nothing in the app
   groups habits into a routine.

---

## Part 1: resources, units and progression

### What works
- **Four resources, each with one job:** timber builds, food is for the army and the Hearth, iron
  comes from war, embers come from effort.
- **Build timers that focus speeds up 5×.** This ties the game straight to the
  anti-procrastination goal.
- **Hearth levels gated by active days (6, 18, 45, 72).** You can't rush them, and the
  "something new every 1–3 days" pacing test fills the time in between.
- **The campaign:** stars, tribute, bosses with mechanics, and the gate that needs 10 of the last
  14 days kept.

### Gaps compared with Clash of Clans

| # | Gap | Why it matters for fun | Where |
|---|---|---|---|
| G1 | **No collect moment.** The day's yield lands in the store all at once on the first action. | In CoC, tapping full collectors is the small reward that opens every session. Here the village doesn't react to your visit. | `Actions.markActive` |
| G2 | **No storage limit on any resource.** | With no limit there's no pressure to spend, no storage buildings to upgrade, and hoarding makes every cost trivial. CoC uses storages as a whole progression track. | `Stock`, `GameState.store` |
| G3 | **Few troops.** Up to Flame (about day 45) you have brutes, archers and colossi. The wisp comes at Flame and the ram at Blaze. | CoC opens a new troop at almost every Town Hall level. New toys are what make a level-up exciting. | `Troop` |
| G4 | **The army is cheap.** A brute costs 12 food against several hundred food a day, and training is instant. | Losing troops doesn't hurt and food isn't a choice, so food piles up. | `Troop.cost`, `Actions.train` |
| G5 | **Embers have few things to buy.** They're in every building cost (10–60), and goal buildings use them once. Nothing else spends them and there's no limit. | In CoC, gems are scarce and every spend is a decision. Here embers either block you, if you don't focus, or pile up, if you do. | `Kind.levels`, `Goals` |
| G6 | **Few defences:** a tower, walls, and the mortar from Blaze. No traps, and nothing aimed at fliers even though bat swarms raid from Hearth 2. | Laying out the base is half of CoC's fun. | `Kind.Tower`, `Kind.Mortar` |
| G7 | **No hero.** | In CoC the hero is the long-term attachment and a progress track of its own. It's also the best place to tie consistency to the game (see the Keeper, Phase C of ROADMAP.md). | none yet |
| G8 | **The content runs out.** After about day 93 nothing is left to build, and taken places can't be fought again. | A daily habit app has to work for years. CoC never ends because attacking is endless. | `Campaign.TARGETS` |
| G9 | **Research costs the same for every troop.** Each level is a flat 40/80/130 food plus iron. | Every research choice feels the same. | `Village.RESEARCH` |

---

## Part 2: how habits and routines plug in

### What works
- **Momentum is soft.** A miss dents it by one and there's no streak reset. The comeback bonus
  pays more the day after a miss. That matches the evidence: missing once doesn't break a habit,
  missing twice starts to.
- **Timed habits with windows** turn a vague intention into a set time, which is the strongest
  single habit technique. The trader and the night watch make the window an event.
- **Goal buildings** link what a habit is for to something visible in the village.
- **Growth** suggests a harder version after three good weeks, and saying no costs nothing.
- **Noon nudges** push without punishing, and nothing earned is ever taken away.

### Problems found in the code

| # | Problem | Effect on behaviour | Where |
|---|---|---|---|
| H1 | **Every habit pays the same** (10 plus momentum up to 10), whatever it is. | The best strategy is many trivial habits. Habit research says start with **few**. | `Rules.habitReward` |
| H2 | **A habit that's no longer due can still be ticked for full pay.** A 3×-a-week habit can be ticked 7 days a week. | You're paid for over-ticking, and the schedule means nothing. | `Actions.checkHabit` never checks `isDue` |
| H3 | **Weekly habits pay less.** Momentum counts days kept in the last 14, so a 3×-a-week habit tops out around 6, while a daily one reaches 10. The comeback bonus is daily-only. | Weekly habits are the right schedule for exercise, but they're punished for it. | `Rules.momentum` |
| H4 | **"Just 2 minutes" pays 2 embers every 2 minutes, with no limit, and makes the day active.** | It's farmable. It also makes Hearth active days and the campaign gate count days when no habit was kept. | Settled on 2026-12-06: the owner removed tasks and the 2-minute start. An active day now needs a habit kept or a focus minute. |
| H5 | **Momentum and history are invisible.** A habit row says "Every day" or "Kept today" and +N. The village has a 7-day strip for all habits together. | "Don't break the chain" works because you can see it, and here you can't, per habit. | `Habits.habitMeta`, `VillageScreen` |
| H6 | **No routines.** Habits are a flat list, and nothing chains "after I wake → water → stretch → plan the day". | Stacking habits onto one cue is how routines form. The app's own example timed habit is a morning one, but it stands alone. | none yet |
| H7 | **No easier version.** Growth only ever suggests harder. The "smallest version" was removed. | When a habit slips, the right move is to shrink it, and the app has no answer. It contradicts "starting beats finishing". | `Growth`. On 2026-12-06 the owner decided against an easier version, so this stays as it is. |
| H8 | **A reminder can only open the app.** | Each extra step loses a check-in. For untimed habits a "Kept" action is the biggest friction cut. | `Reminders.notify` |
| H9 | **Goal buildings stop growing.** They level at 7 and 21 days, stop at level 2 until you take a harder habit, and max out at 3. | A habit kept for 3 months looks the same as one kept for 3 weeks. Long-term consistency has no visible payoff. | `Goals.DAYS`, `Goals.cap` |
| H10 | **Which resource a habit pays is an arbitrary choice** in the editor. | It's a meaningless decision. Goal buildings already give the habit an identity, and the resource could follow from it. | `Habit.yields` |
| H11 | **No look back.** There's no weekly summary of what was kept and what it built. | Reflection, and the sense of being someone who keeps habits ("I'm someone who…"), are what make habits last. | none yet |

The plan that answers these findings is in [ROADMAP.md](ROADMAP.md).
