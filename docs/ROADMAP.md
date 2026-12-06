# Keepwell: roadmap

Written on 2026-12-05 from the findings in [REVIEW.md](REVIEW.md); the G and H numbers point there. Everything here is a proposal until the owner says yes, and every number is a target that `PlaythroughTest` will check, as in [CONTENT.md](CONTENT.md).

Four phases. Each is about one PR and keeps the save backwards-compatible as now.

## Phase A: make the rules honest (small, do first)

Built 2026-12-06. H2, H3 and H8 as written. H4 fell away with tasks. H5 is in the editor only: the
8-week history and the momentum in words. The 14-seal strip stayed off the row to keep the Today
list short; the row's amount already includes the momentum.

1. **H2:** `checkHabit` pays only while a habit is due. Past its weekly count it can still be
   ticked, for the record and for goal days, but pays nothing.
2. **H3:** count momentum against what the habit asks: days kept ÷ days asked in the last 14,
   scaled to 10. Give weekly habits a comeback bonus too, for a missed week.
3. **H5:** each habit row shows a 14-seal strip and its momentum ("7 of last 10"). The editor
   shows the last 8 weeks.
4. **H8:** a "Kept" button on the reminder for habits without a window. Timed ones keep opening
   the app, because the window and the trader are the event.

## Phase B: the daily loop and routines (the heart of it)
1. **Collect (G1):** a kept habit fills a visible pile at its farm or lumber camp, and the
   buildings' daily yield fills too. Tapping collects it, with a sound and a number flying to the
   HUD. Nothing is lost if you never tap; it collects on the next one.
2. **Storages (G2):** add a granary and a timber yard. Their level sets a limit that grows with the
   Hearth, and an ember chest holds embers. Anything over the limit stays in the pile until there's
   room, so nothing is ever taken. This gives every Hearth level a storage upgrade, and spending a
   real decision.
3. **Habit slots (H1):** the number of habits that pay grows with the Hearth: 3 at Spark, 4 at
   Kindling, 5 at Ember, then +1 every other level. You can track any number of habits, but only
   that many pay, and you choose which. This builds "start small" into the progression, and a new
   slot becomes a Hearth reward.
4. **Routines (H6), built 2026-12-06 as cues and an embers bonus; the village event, the slot and moving the window up are still open:** group 2–5 habits in order behind one cue ("after I wake up"), with an
   optional window. Keeping the whole routine on a day pays a routine bonus of embers and fires a
   village event, such as the bell, a market or a festival fire, depending on the routine. A
   routine counts as one slot, so stacking habits is rewarded instead of spreading them out. The
   existing timed-habit window, trader and night watch move up to the routine.
5. **Resources follow goals (H10), built 2026-12-06:** sleep pays timber, exercise timber, study food and other food,
   with an override in the editor. One less decision when adding a habit.

## Phase C: army and war depth (where the CoC fun is)
1. **The Keeper, a hero (G7 and H9), built 2026-12-06:** a hero whose level comes from **consistency, not
   resources**. One level per 7 days on which every habit slot was kept, with no maximum, and
   misses never take a level away. The Keeper joins every attack and defence with one ability
   (a rally that heals and speeds nearby troops). This is the clearest link between the game and
   your habits: the strongest unit is how steady you've been.
2. **Spells, paid in embers (G5), built 2026-12-06:** an ember shrine opens at Kindling. Each spell is one use, made
   from embers: a rally horn (faster troops), an ember burst (area damage) and later a fog lift
   (cancels a boss's aura). That turns focus minutes into tactical power and gives embers a
   regular use.
3. **A troop at every Hearth level (G3), built 2026-12-06 without the per-troop research costs (G9):** for example, a shield-bearer at Kindling that soaks
   tower fire, a sling thrower at Ember that hits fliers, then the wisp and ram as now. Research
   costs per troop (G9).
4. **Real army costs (G4):** roughly 3× troop costs and a short training time (2–10 minutes) that
   focus speeds up like building does, so focus pays twice.
5. **More defences (G6), the air post built 2026-12-06; traps still open:** an air post against bats from Kindling, and hidden traps (a spike pit,
   a fire jar) that are cheap, placed and re-armed in one tap. Layout starts to matter.
6. **Endless content (G8):** blight incursions. Each week a few generated camps appear at the fog
   edge of the map, scaled to the Hearth and the army, and pay iron and embers. That gives a
   reason to attack between drops and keeps iron flowing after the campaign.
7. **Goal buildings keep growing (H9), built 2026-12-06:** their maximum level follows the Hearth like everything
   else, with each level needing more days kept (7, 21, 45, 90…). Growth still raises the cap
   early.

## Phase D: reflection (small, at any time)
Built on 2026-12-06 (`core/Chronicle.kt`, `ui/ChronicleSheet.kt`).

- **A weekly chronicle** on Monday's first open: one card listing the habits kept, the longest
  run, what was built and taken, and one line in the habit's own words ("You read on 6 of 7
  days. The scriptorium's scholars copied 49 food."). One tap closes it.

## Decided by the owner
- **2026-12-06: habits only.** The game has no tasks or to-do list, and no easier version of a
  habit. Tasks, their steps and the 2-minute start are removed, which settles H4. The easier
  version (H7, once Phase B item 5) is dropped.

## Decisions for the owner
1. Habit slots (B3). Limiting how many habits pay is the biggest change to how habits work.
   Alternative: every habit pays, but the 4th and later pay half.
2. Storage limits (B2). Does a limit go against "nothing is taken away", even though overflow
   waits in piles?
3. Should the Keeper count all habit slots kept, or "most of them" (for example ≥ 75 %)?
4. Training time for troops (C4). Is it worth the friction?
5. Order of work. My recommendation is A, then B1–B4, then C1–C2, then the rest.
