# Keepwell: voice and words

This page is the direction for every line a player reads, as docs/ART.md is for every model. New
text follows it; text that breaks it is a bug. Commit messages, docs and code comments follow the
owner's plain-English rules instead.

## Who speaks

The game speaks, as a plain narrator. It talks to the player as "you", in the present tense, and
says what is there, what happened and what to do next. It never speaks as the village, a steward, a
scribe or any character, and it never says "we" or "I".

One exception: a setting the player states about themselves is in their own voice, first person
("My day starts at", "Remind me", "After I wake up"). Nothing else is.

Habit names are the player's own words and are shown as they typed them.

## Plain, not mannered

The world has its own names (the Hearth, dew, the blight). The sentences round those names are
ordinary English.

- Say what a thing is and does. "Adds dew to each day's harvest", not "Catches dew in silk nets".
- Objects do not act or feel. A building does not "own", "hear" or "watch"; the Hearth does not
  "burn brighter" in a sentence. Say what changes for the player.
- No poetic inversions, no flourishes that add no fact ("as the scribe wrote it down", "three good
  weeks", "the totem falls fast"), no puns, no jokes.
- One word for one thing. Pick the glossary word and use it everywhere, also in composed lines.

## How we name things

There are two kinds of words.

**World words** are Keepwell's own: the Hearth and its level names (Spark, Kindling, Ember, Flame,
Blaze, Bonfire, Beacon, Pyre, Furnace, Hearthfire, Sunfire, Starfire), the Keeper, the blight, dew,
gold, iron, embers, deed, pile, keepsake, outpost, tribute, spoils. Use them only for the thing
they name.

**Ordinary words** stay plain English. Every action is one: Build, Upgrade, Move, Train, Brew,
Research, Defend, Attack, Collect, Keep, Buy, Place, Put away, Set, Take down, Leave early.

Rules for a new name:

| Kind | Rule | Examples |
| --- | --- | --- |
| Building | An ordinary building word, with the resource or job in front if needed. One or two words, at most 14 characters. Lower case in running text; only the Hearth is capitalised. | dew catcher, gold mine, army camp, forge, ember shrine, bell tower |
| Troop | Material, then an ordinary role. | clay brute, wicker archer, bark shield, moss colossus, lantern wisp, stone ram |
| Enemy | A blight-world word (fog, rot, bog, mire, blight), then a plain creature. All enemies together are raiders. Bosses get a title with "the" and capitals. | fog wolf, rot imp, mire troll, blight champion, the Blight King, the Mire Mother |
| Map place | What stands there, then a plain place word. A proper name only for a land or a capital. | Wolf den, Hill fort, Abbey ruins, City of Varn, The Drowned Marsh |
| Action | An ordinary verb, the same one on the button and in the sentence that names the button. | Upgrade, Defend, Attack again |
| Spell, trap, keepsake | What it is, in two words. | Rally horn, Spike pit, Lantern arch |

A later feature follows the same table: a patrol building is a "patrol post". A habit you quit
counts "days without" and is confirmed, never "kept"; its place in the village is "the cairn".

## Words

Use the word on the left. Never the ones on the right.

| Word | Means | Not |
| --- | --- | --- |
| Hearth | the village's centre; its level is the village's level | hall, town hall, hearth in lower case |
| dew, gold, iron, embers | the four resources, lower case in running text | food, timber, elixir |
| store | what the village holds now | bank, stock |
| holds | how much a store or building can hold | cap, capacity, storage limit |
| pile | what waits at a building to be collected | harvest pile, waiting |
| harvest | what the yards bring in each day | yield (in copy) |
| deed | what a kept habit or a held focus session gives, spent to build, upgrade or attack | action point, energy, will |
| keep / kept | doing a habit today | tick, check, mark done, complete, done |
| kept day | a day with at least one habit kept or a focus session held | active day, day you show up |
| full day | a day every habit due was kept (levels the Keeper) | steady day |
| gift | what a full day brings, opened with a tap | present, reward, chest |
| animal | who moves into the village with a gift and stays | pet, friend, companion |
| routine | habits that share one cue | chain, stack |
| window | the time a timed habit counts in | slot |
| goal / goal building | what a habit is for; the building that grows with it | |
| focus session; held / left early | the timer; finished it / stopped it | completed, failed, abandoned |
| attack | a battle you start on the map, and its button | raid, fight, assault |
| defence / Defend | the one daily battle in which raiders come for the Hearth | raid, attack on you, nudge |
| raiders | every enemy, on the map and in a defence | monsters, foes |
| blight camp | a weekly enemy camp on the map | incursion |
| spoils | what an attack or a defence pays | loot, reward |
| tribute | what a taken place pays each kept day | income |
| taken | a place you won on the map | conquered, captured |
| builders, troops | people at work, people at war | workers, units, army members |
| health | how much a troop, raider or wall can take | hit points, HP |
| heal | what wisps and the rally horn do | mend |
| upgrade | raise a building, wall or the Hearth one level | raise, level up, temper |
| find; clear | a wild thing grown into the village (berry bush, fallen log, mushroom ring, mossy boulder, lost chest); the tap that takes it in | pickup, loot, harvest |
| set / sprung | a trap ready, a trap that went off; "set again" for a sprung one | armed, re-arm |
| screen lock; bank | the app lock; the minutes kept habits earn for locked apps | |

## Length by surface

Measured on a 390 dp wide phone. The button limit is the owner's; the two-line limit is what the
layout tests check (`TourWalkTest` counts lines). The rest is the shape each surface has today.

| Surface | Rule |
| --- | --- |
| Button | A verb first, sentence case, no full stop. About 18 characters at most. |
| Chip, badge, tag | A number and at most two words ("3/5 kept", "2 h 30 min"). |
| Sheet or card title | A short noun phrase, or a question when the sheet asks one ("Ready for more?"). Title case only for a sheet header. |
| Row or card body | Two lines at most. |
| Sheet intro or info note | Three short sentences at most. |
| Battle result | A title of a few words, a short line under it, then at most three short lines of detail. |
| Hint | Two sentences at most: what it is, then where to tap. |
| Notice | One short line. As few notices as possible. |
| Notification | A title of a few words, a body of one or two short sentences. |
| Blocked reason | Names the recovery: "Needs a deed", "Build a forge first". |

## Sentence rules

- Present tense, second person, active voice. Past tense only for what just happened ("Defence
  held").
- Say what happened or what to do, then stop.
- Numbers as icons where the kit can (`Amount`), never "+12 dew, +12 gold" in a sentence.
- Rules are not copy. One line says what a thing does; a number is fine when it is the fact
  ("Builders work 5 times faster while you focus"). No formulas or "so that" chains.
- No exclamation marks. No hype ("Amazing", "Epic"). No urgency ("Hurry", "Only today").
- No guilt and no pressure about a missed habit or a streak. A missed day is stated plainly or not
  at all; nothing is ever "lost" or "broken" for it.
- Never offer a smaller or easier version of a habit. A harder one may be offered.

## Formats

- Time of day: 24-hour "07:00", from `clockText` only. Never "7:00 AM" beside "07:35".
- Durations: "4 min", "2 h 30 min", "39 s". Never "4 minutes left" in a chip.
- Dates: "Tue 20 Jan", only where the HUD does not already show today.
- Counts: "3 of 5" in prose, "3/5" on chips and badges.
- Title case only for sheet headers; buttons and rows in sentence case.

## Before and after

Taken from the game as it stood on 2026-12-07.

| Before | After |
| --- | --- |
| Catches dew in silk nets for the harvest | Adds dew to each day's harvest. |
| Owns the watch. Grows as you keep your sleep habit, and your towers hit harder when raiders come. | Grows with your sleep habit. Towers hit harder in a defence. |
| Blight camps stand at the fog edge of the map this week. | Blight camps stand on the map this week, next to the places you have reached. |
| Lights the lantern wisps, fliers that mend the troops round them. | Trains lantern wisps, fliers that heal troops near them. |
| The week from 30 Nov, as the village's scribe wrote it down. | The week from 30 Nov. |
| You kept walk on 5 of 7 days. The training yard heard every one. | You kept Walk on 5 of 7 days. |
| The hearth burns brighter. | New buildings and levels open. |
| 1 more steady day to level 3. A steady day keeps every daily habit. | 1 more full day to level 3. On a full day, every habit due is kept. |
| Tribute from now on · Every day you show up | Tribute from now on · Each kept day |
| Raid again | Attack again |
| Temper | Upgrade |
| You kept Walk for three good weeks. A harder version keeps it worth doing. | You kept Walk for three weeks. Here is a harder version. |
| Momentum 4: kept 4 of the 9 days since it began, so its share of the harvest is 8% bigger. | Momentum 4: kept 4 of the 9 days since it began. Its harvest is 8% bigger. |
| Not yet. Every goal building has to keep up. | Every goal building needs this level first. |
