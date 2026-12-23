---
name: Keepwell
description: A habit game where kept habits bring a small clay village to life.
colors:
  ink: "#342c40"
  ink-soft: "#574d66"
  ink-muted: "#6a6078"
  ink-faint: "#776d85"
  page: "#f8f5f0"
  card: "#ffffff"
  well: "#efeae4"
  line: "#e4ddd6"
  edge: "#cbc2cc"
  coral: "#f0603f"
  coral-deep: "#c23f22"
  coral-tint: "#ffe8e0"
  sun: "#ffcb47"
  sun-deep: "#9a6500"
  sun-tint: "#fff3d2"
  leaf: "#35b588"
  leaf-deep: "#167a58"
  leaf-tint: "#ddf5ea"
  sky: "#4a98f0"
  sky-deep: "#2467b5"
  sky-tint: "#e0eeff"
  bad: "#d03540"
  bad-tint: "#ffe3e4"
  shade: "#241c30"
typography:
  hero: { fontFamily: "Fredoka", fontSize: "46sp", fontWeight: 600, lineHeight: "50sp" }
  display: { fontFamily: "Fredoka", fontSize: "30sp", fontWeight: 600, lineHeight: "34sp" }
  sheet-title: { fontFamily: "Fredoka", fontSize: "24sp", fontWeight: 600, lineHeight: "28sp" }
  title: { fontFamily: "Fredoka", fontSize: "17sp", fontWeight: 500, lineHeight: "21sp" }
  button: { fontFamily: "Fredoka", fontSize: "18sp", fontWeight: 600, lineHeight: "22sp" }
  number: { fontFamily: "Fredoka", fontSize: "15sp", fontWeight: 500, lineHeight: "18sp" }
  body: { fontFamily: "Nunito", fontSize: "15sp", fontWeight: 600, lineHeight: "20sp" }
  body-small: { fontFamily: "Nunito", fontSize: "13sp", fontWeight: 600, lineHeight: "17sp" }
  caption: { fontFamily: "Nunito", fontSize: "12sp", fontWeight: 700, lineHeight: "15sp" }
rounded:
  chip: "12dp"
  field: "14dp"
  small: "18dp"
  row: "20dp"
  button: "26dp"
  card: "26dp"
  sheet: "32dp"
spacing:
  hair: "2dp"
  xs: "4dp"
  s: "6dp"
  m: "8dp"
  l: "12dp"
  xl: "16dp"
  xxl: "20dp"
  sheet: "16dp"
components:
  button-coral: { backgroundColor: "{colors.coral}", textColor: "#ffffff", rounded: "{rounded.button}", height: "52dp" }
  button-sun: { backgroundColor: "{colors.sun}", textColor: "{colors.ink}", rounded: "{rounded.button}", height: "52dp" }
  button-sky: { backgroundColor: "{colors.sky}", textColor: "#ffffff", rounded: "{rounded.button}", height: "52dp" }
  sheet: { backgroundColor: "{colors.page}", textColor: "{colors.ink}", rounded: "{rounded.sheet}" }
  row-card: { backgroundColor: "{colors.card}", textColor: "{colors.ink}", rounded: "{rounded.row}" }
---

# Design System: Keepwell

## Overview

Habits come first and the village lives with them. The home screen is a small clay village with the
day's habits in a card at its foot. Holding a habit keeps it, and the village answers above the card:
the camera turns to the habit's home, its villager walks out and the lamp is lit.

The village, the campaign map and the battlefield are full-bleed 3D scenes drawn by an embedded Godot
engine. The models are soft clay with no outlines. [docs/ART.md](docs/ART.md) has the modelling rules.

The controls are clean and modern: white cards with big round corners, a lot of air, rounded type and
a few strong accents. They never imitate wood, paper or metal. The kit lives in
`app/src/main/java/app/keepwell/ui/kit/`, and [docs/UI.md](docs/UI.md) lists it component by component.
Screens are drawn for 390 dp of width and must hold at 360.

## Colors

`KwColors` in `KwTokens.kt` holds the palette. There are three grounds, plum ink and four accents. Each
accent has a full colour for fills, a deep one for text and edges, and a tint for grounds.

### Grounds
- **Page #f8f5f0** is the body of a sheet and of a full screen.
- **Card #ffffff** is a row, a tile or a panel on the page.
- **Well #efeae4** is a sunken place: a track, a tray, a field.
- **Glass, white at 95% (`KwColors.Glass`),** carries what floats over the village: chips, trays,
  notices, the home card and the navigation bar. It has no blur.

### Accents
Each accent has one role. A screen picks the accent by the role, never by what looks good beside it.

| Accent | Role | Examples |
| --- | --- | --- |
| Coral | the main action, and what is live now | Upgrade, Attack, Save, Start, Take a look, a tag such as "Defend" |
| Sun | a second action, a reward, a coin | Move, Buy, Speed, a full store's edge, the glow on a gift |
| Leaf | kept, done, on | a kept habit's badge and ring, a toggle that is on, a filled progress bar |
| Sky | defence and information | Defend, a hint |

- `KwColors.Bad` marks a cost the store cannot pay and a thing that removes.
- One coral button per screen, sheet foot or card. A second action there is sun or a quiet text button.
- A way out that gives something up is a `GhostButton`, never a filled button: Not now, End it, Leave
  early, Delete.

### Text
Ink #342c40 for titles, soft ink for body text, muted and faint ink for details. The faintest ink still
reads at 13 sp on the page. White text only stands on a filled accent, or on the scene itself with a
soft dark halo (`KwTextShadow.OnScene`).

### Resources
There are four: dew, gold, iron and embers. In the code they keep their old names (food, timber, iron,
embers). Each has one icon and one bar colour (`KwFill`), used everywhere it appears.

### World
Pastel grass, warm roofs by the job of a building, one sun from the left. A placement ghost's
footprint is green (#b8d534) where it fits and coral (#ff7a59) where something is in the way.

## Typography

Two faces, both variable and shipped with the app (`res/font`, licences in `docs/licenses`), set in
`KwType.kt`.

| Face | Use |
| --- | --- |
| Fredoka | titles, buttons, numbers, habit names |
| Nunito | running text, labels, captions |

| Style | sp | Style | sp |
| --- | --- | --- | --- |
| hero | 46 | button, buttonSmall | 18, 15 |
| display, displaySmall | 30, 28 | tile, amount, number | 14, 16, 15 |
| sheetTitle | 24 | section | 16 |
| titleLarge, title, titleSmall | 20, 17, 16 | label, caption | 13, 12 |
| banner | 18 | bodyLarge, body, bodySmall | 16, 15, 13 |

Text is set in sentence case, also on buttons and labels. Body text explains in one or two short
sentences.

## Layout

### Home
- **Top left:** the profile pill (`ProfileBadge`): the Hearth's flame with its level, the Hearth's name,
  the date and a cog. A tap opens the settings. Event trays stack under it.
- **Top right:** storage chips. Gold, dew and iron are large chips that fill with a tint; embers are a
  small one.
- **Foot, the home card (`HomeBoard`):** "Today 1/4", a line that says what is left, the deeds, the
  gift, and a row of medals, one per habit. The gift's ring fills with the day's habits.
- **Foot, the bar (`NavRow`):** Focus and Build from the start. Battle comes with the first tower or
  troop, Army with the first army camp. Each place has a line that says how it stands.

A new village shows little. Things appear when they first mean something.

### Sheets and screens
Today, Build, the trader, the animals, settings and the building, site and wall sheets slide up over the
village. The army and the campaign map are full screens. A running focus session has its own screen.
Inside a sheet: 16 dp side padding, full-width rows, a left-aligned section label over each group.

## Elevation & Depth

Depth comes from the scene and from soft plum shadows (`KwShadow`): a faint one under a card on the page,
a wider one under what floats over the village, and the widest under a sheet. There are no rings, no
gloss and no gradients on controls. An open sheet dims the village under it.

## Shapes

Everything is round, and the bigger the thing, the bigger its corner (`KwRadius`): 12 dp chips, 14 dp
fields, 20 dp rows, 26 dp cards and buttons, 32 dp for the top of a sheet. Medals, badges and round
buttons are circles.

## Components

[docs/UI.md](docs/UI.md) lists every kit component with its file. This section says how the screens use
them.

### Habit medals
A medal is a habit's picture on a tinted disc with its name under it. Holding it for a moment fills a
green ring; when the ring closes the habit is kept, a green badge stamps down, sparks fly and the gain
flies to its pile. A quick tap opens the list of today. A slide scrolls the row and never keeps a habit.
A quit habit and a timed one outside its window cannot be kept here, so a hold on them says why.

### Gifts and animals
A full day, one on which every daily habit was kept, brings a gift. The first habit ever kept brings one
too, and so does the first one after four days or more away. The gift opens over the whole screen: a
closed box that rocks, a tap, then what it held. Each holds something for the store, and some bring an
animal that moves into the village for good (`core/Gifts.kt`). A tap on the gift before it is full opens
the album of animals, with pale places for those still to come. Gifts count full days and not days in a
row, so a missed day takes nothing away.

### Sheets
`KwSheet` has a grip, a title at the left and a round close button at the right. A back arrow comes before
the title only on a page pushed inside a sheet. The foot holds `SheetTabs` or the sheet's buttons in a
`SheetFoot`. A tab reads its name first ("Habits") with its state under it ("1/4 kept"). A sheet slides up
on a spring and stops at its content's height.

### Buttons
`KwButton` comes in three tones and three sizes (Small 36 dp, Regular 52 dp, Large 60 dp), with an optional
icon and a trailing cost. `GhostButton` is the quiet text action.

A button that cannot act now is `KwButton(enabled = false, reason = ...)`. It turns grey and shows the reason
as a second line ("Needs 12 more embers"). A tap on it shakes it sideways for 320 ms, plays the error sound
and the reject haptic, and shows the reason as a blocked notice. The reasons come from the same functions the
actions check (`Village.blockedBuild`, `blockedUpgrade`, `Deeds.blocked`, `Walls.blockedUpgrade`,
`shortfall`), so the button and the refusal say the same thing. A Small button has no room for the second
line: its row keeps the reason, and the tap still gives the notice.

### Notices
A notice is the answer to an action: a white pill with an icon and one line of at most about 40 characters.
It sits under the storage chips, stays 2.4 s, closes on a tap, and a new one replaces the old. There are three
kinds:
- Info: what happened ("Wall laid · 6 tiles").
- Reward: the amounts lead as icons and numbers, then the line ("Cook kept").
- Blocked: a red-tinted icon and the reject haptic ("Needs a deed").

A notice does not repeat what the screen already shows. For TalkBack it is a polite live region that reads the
line with its amounts in words.

### Store popover
A tap on a storage chip opens a card under it with a notch pointing at the chip: the resource and "159 / 280"
over a bar, what waits in the piles, and the buildings that hold it. A second tap, a tap anywhere else or 6 s
closes it. A resource met for the first time gets the same card with its "New: iron" line, once.

### Rows
A row card has a leading slot (mark, picture, icon), a title over a detail line, and a trailing amount, cost or
button. A tap does the row's action; a long press opens the editor where there is one. A habit row leads with a
`KeptMark`: an empty ring, a green badge when kept, a faint dot for a missed day, or a coral ring for today.

### Timed habit
A timed habit whose window is open leads the Today list on a live card: a timer, the name, "Open 06:45 to 07:15 ·
27 min left", its reward, a Keep it now button, and a line that opens the trader while his cart is here. A
closed window fades its row.

### Quit Habit
The editor of a new habit starts with Do / Quit. A quit habit has a name ("Smoking"), the line "When the urge comes, I" with the owner's habits to pick from or a well for a new one, and a reminder. It has no days, window, goal or routine. Opened again after its replacement was deleted, the editor says so and asks for a new one.

In Today its row shows the mark, the name and "23 days without · How did today go?", and a small sun Urge button. From 18:00 the row adds "Not today" (sun) and a muted "I slipped". Before 18:00 the day is open, never missed. The Evening sheet lists each open quit habit under "How did today go?" with the same two buttons, until the day turns at "My day starts at". A confirm says "24 days without", never the name. A slip shows no notice; the row keeps showing the days kept.

Urge opens a sheet with ten minutes counting down, a coral bar, "An urge peaks and then passes, often within ten minutes.", the replacement with its own Keep it, and the urges held today. Stop ends it at no cost. Closing the sheet leaves the timer running. Held to the end, a candle lights at the cairn with a few ember sparks and no notice.

Its place in the village is a cairn on two tiles, built from the game's rocks, standing stone and flower models: a ring of seven pebbles, a stone on the pile for each kept day up to ten, bigger ring stones at 7 days, a standing stone at 14, flowers at 30 and a great stone at 90. A mark drops its new piece in with gold sparks and a firm haptic. The habit's lantern stands behind the pile: waiting until the evening confirm, lit when kept, dark after a slip. On a kept day its villager stands watch beside it. A tap opens its sheet (days without, the stage, the next mark, Move and Urge); a long press lifts it like a keepsake.

### Event Trays
White pills under the profile, each with an icon, a title and one short line ("Trader · A sack of iron",
"Outpost · Hill fort", "Ready for more · Stretch"). The copy stays short because the storage chips sit beside
them. A tap opens what the tray offers.

### The Day's Rhythm
Once the owner's day has started ("My day starts at" in the settings, 04:00 by default), a white card over the home card says which habits are due and what keeping one brings today, such as a goal building's next level ("Read raises the scriptorium to level 2."). A tap, a keep or a spent deed puts it away for the day. From 18:00 an Evening tray ("2/3 kept") opens a short sheet: what the day's deeds started, the habits kept and still open, the quit habits to confirm, and the defence (once a tower stands) or piles that wait. It shows once an evening and never opens by itself. `core/Rhythm.kt` decides both; the setting changes what the village shows, never which day a keep counts for.

### Goal Buildings
Each goal building owns one part of the game, and keeping its goal makes that part stronger. It only adds: without the building, or on a missed day, the part works as it always did.

| Building | Goal | Owns | Its line on the sheet |
| --- | --- | --- | --- |
| Bell tower | Sleep and waking | the night defence: the village's towers, air posts and mortar, and the night watch's wisp | "Towers hit harder in a defence, and the night wisp is tougher." |
| Training yard | Exercise | troop strength: health of the village's troops | "Your troops have more health." |
| Scriptorium | Study and reading | forge research: what the forge asks for a troop level | "Forge research costs less." |
| Standing stone | Any other goal | the harvest: every yield and tribute | "Every harvest and tribute is bigger." |

The lines are words only, as docs/VOICE.md asks of a sheet; the sizes by level live in `core/Goals.kt` and docs/CONTENT.md. The four share one sheet: the building's picture with its level badge, its goal as the title and its line under it, the last seven days of its goal as marks, progress to the next level as a labelled bar in embers or in days kept with what that level brings ("Towers hit harder still."), the cap until a harder version is taken, and the Hearth's need. The Build sheet's goal cards say the same in a few words ("Towers hit harder").

### Placement
The Build sheet lists buildings in a two-column grid of cards, grouped by role: homes and food, defence, army and magic, and goals. Each card leads with the building's icon on a tinted stage, with the build time on the stage and the count built of allowed in its corner, then the name, a line on what it does and the cost as chips that turn red where the store is short. A kind that is not open yet greys its icon, shows a lock and says which Hearth level opens it. Within a group, what can be built comes first. The Walls tab shows the wall as one wide card and the traps as a pair.

Tapping a building in the Build sheet puts a ghost of it on the first free spot with a footprint frame. A tap on the ground moves it. A card at the bottom confirms or cancels.

### Building Sites
A building under way stands in a timber scaffold with a timber footprint frame. A new building rises from a fifth of its height to full height as the work goes on; an upgrade keeps its old model. A white chip over the site shows the time left and a progress bar. While a focus session runs, the chip carries "×5".

### Battle
The fight draws its own scene over everything. A top bar shows the target, the share destroyed, the time left and the stars. A bottom bar holds the troop chips with how many are left, Call them back or Leave, and Speed. The result card is a `FramedPanel` with the stars, the spoils, the troops spent and, after a defeat, what the scouts say.

### Campaign Map
A 3D map seen from the south: pastel land, water, roads and woods, with one landmark per place. `PlaceMarker`
tags name the places: Taken with stars, Again with a raid-again line, Next in coral with an arrow. Places not
yet open lie under cloud and have no name. A tap opens the place's card with what holds it, its spoils and
Attack. The map opens on the village's own card while today's defence waits and no troops are ready.

### Army
A full screen with the troops, a Forge tab (level, health, Research) and a Shrine tab. Each blocked action says
why in one line.

### First-run tour
A new game opens on the welcome (`ui/Tour.kt`): the flame, the name, one line, and a grid of fifteen ready
habits. The owner picks up to four, or writes their own, chooses whether one reminder a day may come, and taps
Start. A first village takes under a minute.

After it, each step is a `CoachMark` card and a `CoachPointer` that rings the real control. Nothing is blocked:
the owner does every step with the game's own controls. The steps are: keep one habit by holding its medal; see
its villager walk out; open the first gift and meet the hedgehog; spend the deed on a tower, which goes up in
seconds; the farewell. The first defence, the army and the local sky come later. The tour has no Skip (owner's
call, 2026-12-07).

### First-time moments
What the tour does not teach gets a moment of its own when the owner first reaches it: the army camp and the
workshop once one can be started, training once the first troop can be trained, and an attack on the wolf den
once troops wait in camp. A `CoachMark` with a title, one line and OK sits over the village and a `CoachPointer`
rings the control that starts it. It ends with OK or once the thing is started, and it counts as shown only once
its ring is on screen. One hint of any kind a day, none during the tour, none on the day the tour ends, and none
while a gift is open (`core/Hints.kt`).

### Reminder and widget
One reminder a day speaks for the whole village, at a time the owner picks at the welcome (20:00
is suggested) or not at all (`core/DayCall.kt`). A single habit can have its own as well. It speaks only when a
habit is open or a gift waits, never counts what was missed, and carries buttons that keep a habit from the
notification. After five days without a keep it comes once a week. The widget (`widget/TodayWidget.kt`) shows
today's habits and keeps one with a tap. The name of a quit habit never shows in either.

### What's new
On the first open after a themed update, an owner with an older save gets one card over the dimmed village
(`ui/NewsCard.kt`): the version, the theme as the title and two or three short lines. "Take a look" or the back
gesture closes it for good. It waits for the tour and the week's chronicle, and a new install never sees it. The
cards live in `core/WhatsNew.kt`.

### Launcher icon
A round clay lantern with a flame on mint. `tools/art/store.py` draws the launcher icon, the splash and the store
art from `docs/store/lantern.svg`.

## Icons

`KwIcon` names every icon and `KwIconImage` draws it. A component never needs to know which kind sits behind the
name.
- **Things in the world are renders of their own model:** buildings, troops, spells, traps, walls and the
  animals. The picture and the village show the same thing.
- **Everything else is a flat vector** in the kit's colours with no outline: the four resources, the habit
  pictures, the gift and the glyphs. Their sources are in `tools/ui/icons`.
- No emoji and no symbol characters in text.

## Do's and Don'ts

### Do:
- Keep the village visible on the home screen, and let a kept habit change something in it.
- Show a cost as icons and numbers, red where the store is short.
- Say why something is blocked in one short line ("Build a forge first").
- Keep one coral action per sheet foot.
- Answer an action with a notice of one short line; put amounts in it as icons.
- Show only the currencies the screen can spend.
- Put text over the village on a white card, or give it the soft halo.

### Don't:
- Don't sell anything, and don't pressure the owner to come back at a set hour. No notification calls when a
  building is ready.
- Don't destroy the village: a defence repairs everything, win or lose. Troops sent into an attack are spent; the
  home village never loses anything.
- Don't use flags or emblems tied to real armies or movements on banners and markers.
- Don't paint a surface outside `kwFrame`, or blur the world behind a panel.
- Don't draw wood, paper, metal or gloss on a control, and don't put an outline round a model or an icon.

### Gaps (known, not built)
- A Small `KwButton` shows no reason line. Its row says why instead.
- `BuildingCard` holds one cost. Most buildings cost two or three things, so the Build sheet draws its own cards
  (`ui/BuildSheet.kt`).
- Kit rows have no long press and no semantics. The screens wrap them.
- There is one light scheme. Night in the village does not darken the controls.
