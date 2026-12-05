# Keepwell: content plan

The owner decided the direction on 2026-12-05 (PLAN.md, "Long-term direction"): no end, a climb like
Clash of Clans, timed habits with events, goals that own buildings, hard battles with bosses. This
file turns that into content. Everything below is a proposal until the owner says yes, and every
number is a target that `PlaythroughTest` will check once it is built.

## The Hearth

The town hall becomes the Hearth. The village's troops are hearth constructs, so they come from the
same fire. The Hearth's level replaces the age. Each level has a number and a name of its own, shown
together: "Hearth 4 · Flame". The owner approved the scheme and the names on 2026-12-05, and the
rename has shipped.

| Level | Name | Today | Target day |
|---|---|---|---|
| 1 | Spark | Hamlet | 0 |
| 2 | Kindling | Town | 9 |
| 3 | Ember | Keep | 19 |
| 4 | Flame | first drop | 32 |
| 5 | Blaze | second drop | 48 |
| 6 | Bonfire | third drop | 66 |
| 7 | Beacon | | |
| 8 | Pyre | | |
| 9 | Furnace | | |
| 10 | Hearthfire | | |
| 11 | Sunfire | | |
| 12 | Starfire | | |

Each content drop adds one level and its name, so a new name is needed every few weeks and the list
never has to be finished in advance. After level 6 each level should take about three weeks to
reach, which is also the drop cadence, so a player who keeps their habits reaches the top level
around the time the next drop lands.

The flame on the Hearth grows and changes colour with the level: amber, then gold, then white. The
active-day gate stays: each level needs more days kept, as the ages do now.

### The fog edge

The blight fog stands round the village. Every Hearth level pushes it back and opens more ground,
which is how the village expands. The plot is 32 tiles across; the open square is 20 tiles at
Spark, 22 at Kindling and 24 at Ember (built), then 2 more every second level up to 32. Nothing new
can be built under the fog, but what stood there before stays. The fog is a grey-lavender blanket
with a bank of cloud puffs along its edge, and raiders in a defence walk out of it.

### Height after level 3

`docs/ART.md` gives each level 0.2 more height up to the 1.6 cap, which fits three levels. From
level 4 on, buildings stay at the cap and change their material instead, in bands of three levels,
as walls already do:

| Levels | Look |
|---|---|
| 1 to 3 | timber and thatch (today's models) |
| 4 to 6 | stone walls, slate roofs |
| 7 to 9 | dressed stone with gold trim |
| 10 to 12 | emberstone, glowing seams |

Inside a band, small parts mark the level: one, two or three banners.

## The core

The core comes before any drop. It is the base the drops build on.

1. **Hearth and fog edge** (done). Rename the town hall and ages. The Wonder goes. A save that has a
   Wonder, or a Wonder site, gets its full cost back, relics included. Relics get new uses: Hearth
   levels from 4 on and outposts need them. Code facts: `Kind.Wonder` is in saves. `counts`,
   `maxLevel`, `Walls.COUNTS` and `Campaign.waves(age)` are tables with three entries that become
   per-level tables. Troop enum names are save ids and keep their names.
2. **Army camps.** Camps hold the army, and troops stand and wander in them. Houses get a new job:
   each house gives one builder. The balance needs checking (task `keepwell-army-camps`).
3. **Timed habits and the trader.** A habit gets a target time and a window, for example 7:00 with
   6:45 to 7:15. It can be ticked only inside the window. While the window is open, a trader's cart
   stands by the Hearth. The trader sells **embers**, a new resource found nowhere else, plus one
   rotating offer such as a cheap troop or a builder's hour. Embers level goal buildings (next
   point). The owner confirmed:
   - A missed window counts as a missed day for momentum.
   - The comeback bonus applies as usual.
   - A window that would run past midnight ends at 23:59.
   - The smallest version also has to be ticked inside the window, for now (see "Waiting for the
     owner").

   Built (`core/Trader.kt`, `TimedHabitTest`), waiting for review. A window is the target time
   with 10, 15 or 30 minutes either side and never crosses midnight. The cart stands from the
   window's start until 20 minutes after its end. The trader sells embers only to an owner who kept
   a timed habit in its window that day, 3 per habit, at 5 food or 3 work each, so opening the
   app in the window is not enough. The rotating offer changes daily and does not need the habit
   kept: a clay brute (4 food), a builder's hour (20 food, 10 timber), 5 iron (40 stone) or 20 lore
   (30 timber). All these prices are provisional; the owner will balance them later.
4. **Goal buildings.** Setting up a goal gives a building for it. The first ones:

   | Goal | Building | What it gives |
   |---|---|---|
   | Sleep and waking | Bell tower | rings at the wake time; builders work faster for an hour after it rings |
   | Exercise | Training yard | troops have more health |
   | Study and reading | Scriptorium | more lore |
   | Any other goal | Standing stone | a small boost to all yields |

   A goal building levels with how well the goal's habits are kept. A goal with a timed habit levels
   with embers from its event instead. Each Hearth level needs every goal building at a minimum
   level, so for an owner with a timed routine the routine is part of the climb. If a timed habit
   is deleted, its building keeps its level and from then on levels by days kept. Its count of days
   kept starts at zero.

   Built (`core/Goals.kt`, `GoalsTest`), waiting for review. A habit's editor has a goal (none,
   sleep, exercise, study, other), and the goal's building stands as soon as one habit has it. It
   is not in the build list and needs no builder. Without a timed habit it reaches level 2 at 7 days
   kept and level 3 at 21; with one it costs 12 and then 30 embers. Hearth 2 needs every goal
   building at level 1, Hearth 3 at level 2, later levels at 3. A goal with no habit left keeps its
   building and gates nothing. Effects by level 1, 2, 3: the bell rings when a sleep habit is kept
   and builders work 1.5, 2 or 2.5 times as fast for the next hour (not on top of focus); the
   training yard gives troops 5, 10 or 15 % more health; the scriptorium copies 4, 7 or 10 lore a
   day; the standing stone adds 5, 8 or 12 % to every daily yield. The ember costs, day thresholds
   and effect sizes are provisional; the owner will balance them later. A second playthrough with a
   timed wake-up habit and a study goal, paying for embers in spare work first, reaches Hearth 2 on day 9
   and Hearth 3 on day 19, as the plain one does.
5. **Habit growth.** After about three good weeks on a habit, the game suggests a harder version: 1
   page becomes 5, wake 15 minutes earlier. Saying yes gives an ember bonus and raises the goal
   building's level cap. Saying no costs nothing.

   Built (`core/Growth.kt`, `GrowthTest`), waiting for review. "Good weeks" means kept on 6 of every
   7 days asked over the last 21 (18 days for a daily habit). The harder version is a timed sleep
   habit 15 minutes earlier, else the first number in the name raised (1 to 5, then up by half in
   fives), else one more day a week, else the owner writes it in the editor. Yes pays 10 embers
   and raises the goal building's cap by one. The owner confirmed that goal buildings stop at level 2 until then. Yes
   or no, the next suggestion waits 21 days.
6. **Consistency gates.** Some steps need days kept, as the Hearth already does. For example, the
   last place of each campaign opens only after 10 of the last 14 days were kept.
7. **Harder battles and the first boss.** Defence waves scale with the Hearth level. Campaign places
   are tuned so a full camp is not enough and the army has to fit the place. The City of Varn ends
   the first campaign with a boss: **the Blight King**, one large raider with a fog cloud that slows
   troops near him. The ordinary raider now called "Blight king" is renamed "blight champion".
8. **Nudges.** If nothing is done by noon, raiders gather at the fog edge. The owner chooses
   whether to fight them, and they leave at midnight if nobody does. Holding them pays a little
   iron. This keeps the rule that the owner starts every fight.

   Built (`core/Nudges.kt`, `NudgesTest`), waiting for review. "Nothing done" means no habit kept
   that day, and an owner with no habits is never nudged. The raiders are one wave, 5 to 7 units by
   Hearth level, standing inside the fog edge as props. They take nothing. Keeping a habit after
   noon does not send them away; only a fight does. The fight is optional and ignoring them costs
   nothing. Holding them pays iron in proportion to the share of buildings left standing, up to
   2 + 2 per Hearth level (4, 6, 8) and at least 1, once a day, so a well-built defence pays more.
   The amounts are provisional. A noon notification on its own "Nudges" channel says they are there; it reads the
   save when it fires and stays quiet once a habit is kept.

Models for the core: about 14. These are a restyled Hearth for levels 1 to 3, an army camp, the
trader's cart, three levels each of the bell tower, training yard and scriptorium, a standing stone,
and the Blight King.

## Drops

Each drop adds one Hearth level, higher levels for some buildings, at least one unit and a piece of
campaign. Every model is built by our own Blender scripts, so a drop should stay at about 6 to 8 new
models.

### Drop 1: Flame (Hearth 4)

- Level 4, in the stone band, for the Hearth, houses, towers and walls.
- New troop: **lantern wisp**, a flying light that heals troops near it.
- New raiders: **bog spider**, whose web slows troops, and **bat swarm**, which flies over walls.
- Campaign 2, **the Drowned Marsh**: seven places that end in a boss, **the Mire Mother**, a giant
  spider who calls up small spiders.
- New timed event: **night watch**. A bedtime habit ("in bed by 23:00") brings wisps that guard the
  village, and the next defence starts with a free wisp.

### Drop 2: Blaze (Hearth 5)

- Level 4 for farms, lumber camps, quarries and the library.
- New troop: **stone ram**, which goes for walls first.
- New defence: **ember mortar**, which hits an area.
- **Outposts**: taken places can be built up. A built-up outpost pays more tribute, and raiders try
  to take it back in an optional defence.

### Drop 3: Bonfire (Hearth 6)

- The fog moves back further (26 tiles), and level 5 for core buildings.
- New troop: **hearth drake**, a small flying fire-lizard that breathes in a line.
- Campaign 3, **the Ashen Hills**, with the boss **the Fog Wyrm**.
- New goal building: **kitchen garden** (eating well).

### Later, one line each

- Beacon: watchtowers that show the next campaign's map, and a fourth goal building.
- Pyre: troop level 4 at the forge, the raider **rot giant**.
- Furnace: the emberstone band begins, plus a new campaign.
- Seasonal events: a winter fair with timed evening habits and a summer festival.

## Open questions for the owner

- The Hearth names, and whether a name per level is right.
- Whether houses should give builders.

## Waiting for the owner

The current behaviour stays until the owner decides.

- Whether the smallest version of a timed habit also has to be ticked inside the window (point 3).
  Now it does.
