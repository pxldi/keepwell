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
1. **Collect (G1), built 2026-12-06 (`core/Piles.kt`):** a kept habit fills a visible pile at its farm or lumber camp, and the
   buildings' daily yield fills too. Tapping collects it, with a sound and a number flying to the
   HUD. Nothing is lost if you never tap; it collects on the next one.
2. **Storages (G2), built 2026-12-06 (`core/Storage.kt`): the Hearth holds a base of everything, the granary, timber yard and ember chest add food, timber and embers, and the forge adds iron. From Ember on, a Hearth level costs more than the level before holds alone.** Add a granary and a timber yard. Their level sets a limit that grows with the
   Hearth, and an ember chest holds embers. Anything over the limit stays in the pile until there's
   room, so nothing is ever taken. This gives every Hearth level a storage upgrade, and spending a
   real decision.
3. **Habit slots (H1), replaced 2026-12-06 by the daily harvest (`Rules.harvestShare`): the day's harvest is what the yards yield, and each kept habit brings in its share (1 / habits due that day). No habit pays a flat amount any more; momentum and coming back add 2 percent a point and 10 percent. A day with no habit due brings in the whole harvest on showing up.** The number of habits that pay grows with the Hearth: 3 at Spark, 4 at
   Kindling, 5 at Ember, then +1 every other level. You can track any number of habits, but only
   that many pay, and you choose which. This builds "start small" into the progression, and a new
   slot becomes a Hearth reward.
4. **Routines (H6), built 2026-12-06 as cues, an embers bonus and the village event (`core/Festivals.kt`: bell, market or festival fire by the time of day); the slot and moving the window up are still open:** group 2–5 habits in order behind one cue ("after I wake up"), with an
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
3. **A troop at every Hearth level (G3), built 2026-12-06, with per-troop research costs (G9) since #64:** for example, a shield-bearer at Kindling that soaks
   tower fire, a sling thrower at Ember that hits fliers, then the wisp and ram as now. Research
   costs per troop (G9).
4. **Real army costs (G4), training time built 2026-12-06 (`core/Training.kt`) with costs unchanged:** the workshop trains foot troops, the stoneworks colossi and rams, the lantern loft wisps, and the shrine brews spells, each with its own queue. A brute takes 5 minutes, a ram 22, and a full army at Hearth 4 or 5 about 3 to 4 hours, so 2 or 3 attacks fit a day. Queues run while the app is closed, a kept habit takes 15 minutes off each and focus runs them 3 times as fast. Roughly 3× troop costs and a short training time (2–10 minutes) that
   focus speeds up like building does, so focus pays twice.
5. **More defences (G6), built 2026-12-06: the air post (#58) and traps (`core/Traps.kt`):** an air post against bats from Kindling, and hidden traps (a spike pit,
   a fire jar) that are cheap, placed and re-armed in one tap. Layout starts to matter. Since
   `DefenceBalanceTest` the daily defence uses no troops from the camps: it is held by the
   defences, walls, traps, the Keeper and the night watch's wisp alone.
6. **Endless content (G8), built 2026-12-06 (`core/Incursions.kt`):** blight incursions. Each week a few generated camps appear at the fog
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

## Phase E: the next content drop (proposal, 2026-12-06)

Hearth 5 (Blaze) is the top today, and the Drowned Marsh is the last map. A player who keeps
most habits reaches Blaze in about 120 days (`PlaythroughTest`). This drop adds three Hearth
levels and a map, so a steady player has about 100 more days of new things. Every number is a
target for `PlaythroughTest`.

1. **Hearth 6 to 8 (Bonfire, Beacon, Pyre).** Each level opens one building level for every
   building, 2 more wall tiles per level, and one new thing from the list below. Days to reach
   each: 25, 30 and 35 after the one before.
2. **A third map, the Ashen Peaks (campaign 3).** Seven places on a mountain road, opened by
   taking the Mire Mother's nest. New foes: the ash golem (slow, breaks walls, immune to fire
   jars), the cinder wraith (a flier that sets buildings burning for a few seconds) and the
   boss, the Ember Tyrant, who calls golems from lava vents. The map uses the same art pipeline
   as the Vale and the Marsh (`tools/art/campaign.py`).
3. **One troop per new level.** Bonfire: the thorn druid, who roots raiders in place for 2 s.
   Beacon: the ember archer, whose arrows burn. Pyre: the hearth giant, a 4-place troop that
   only targets defences. Each gets its own research ladder (G9) and icon.
4. **One defence per new level.** Bonfire: a ballista that does triple damage to bosses.
   Beacon: a beacon tower that slows every raider in range. Pyre: a third trap, the snare,
   which holds one raider for 4 s.
5. **The Keeper learns.** At Keeper levels 5, 10 and 20 he gains a second ability: a shield
   wall (allies take half damage for 4 s), a war cry (raiders flee for 2 s) and a heal of the
   whole field. Levels still only come from steady weeks (C1).
6. **More village events (B4).** A weekly market day on the day with the most habits kept, a
   harvest feast when every habit was kept for a whole week, and a lantern night after 30 steady
   days. Each is a short scene in the village with a sound and a small reward, never a penalty.

## Phase F: polish (proposal, 2026-12-06)

Small, separate PRs that each make the game feel better without changing a rule.

1. **Village life.** Villagers walk between their houses and the yards, carry sacks to the farm
   pile and logs from the lumber camp, and gather round the hearth at night. No rule depends on
   them.
2. **Day and night.** The village light follows the real time of day: dawn, noon, dusk and a
   lit night, with the lanterns on. The night ambience already exists.
3. **Weather.** A light rain or snow some days, drawn by Godot, with its own ambience bed.
4. **Battle feel.** A short camera shake on a collapse, hit sparks, a slow-motion beat on the
   last building, and a replay of the last attack from the campaign card.
5. **Tutorial for the new systems.** One coach mark each the first time a pile, a festival, a
   blight camp or a sprung trap appears.
6. **Haptics.** A light tick on a collect, a stronger one on a star and on a Hearth level.
7. **Pinch to zoom** on the village and the campaign map, within the current limits.
8. **Accessibility.** Every new control gets a content description, and text scales with the
   system font size up to 1.3×.

## Decided by the owner
- **2026-12-06: storage caps like Clash of Clans (B2).** Whatever does not fit waits in a pile.
- **2026-12-06: no habit slots (B3).** The day's harvest is the yards' yield, shared among the habits due that day.
- **2026-12-06: training takes real time (C4)** at one building per troop kind, and troops stay cheap.
- **2026-12-06: habits only.** The game has no tasks or to-do list, and no easier version of a
  habit. Tasks, their steps and the 2-minute start are removed, which settles H4. The easier
  version (H7, once Phase B item 5) is dropped.

## Decisions for the owner
1. Should the Keeper count all habits kept, or "most of them" (for example ≥ 75 %)?
2. Order of work. My recommendation is A, then B1–B4, then C1–C2, then the rest.
3. Phase E: the three new Hearth levels and the Ashen Peaks, or a smaller drop of one level first.
4. Phase F: which polish items first. My recommendation is 5 (tutorial for the new systems), then 1 and 2.
