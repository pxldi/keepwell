---
name: Keepwell
description: A habit game where your days build a cel-shaded village in 3D and your army takes the lands around it.
colors:
  bronze-hi: "#f2d08a"
  bronze: "#c8913a"
  rim-gold: "#e2b867"
  outline: "#3a240c"
  ink: "#3a2414"
  ink-muted: "#6e5030"
  ink-faint: "#7a5a36"
  light-cream: "#fff3d6"
  short: "#b32a2a"
  parchment-hi: "#f9efd6"
  parchment: "#ecd8ad"
  parchment-lo: "#dcbd88"
  wood-hi: "#5b3b22"
  wood: "#3a2515"
  crimson-hi: "#d9564a"
  crimson-lo: "#7a1c1e"
  gold-hi: "#f6d67a"
  gold-lo: "#b07a1c"
  ember-hi: "#ffa94a"
  ember-lo: "#c9501a"
  blue-hi: "#5b98e0"
  blue-lo: "#1f437b"
  off-hi: "#d8c9a8"
  off-lo: "#a8946c"
  wax: "#a8232a"
  coin: "#e2b44f"
  brass: "#ecd29a"
  smoke: "#ad120a06"
  live-text: "#b4441a"
  fill-food: "#f6d36a"
  fill-timber: "#d39a63"
  fill-iron: "#dfe5ea"
  fill-embers: "#ffc46a"
typography:
  hero:
    fontFamily: "Grenze Gotisch"
    fontSize: "58sp"
    fontWeight: 700
    lineHeight: "58sp"
  display:
    fontFamily: "Grenze Gotisch"
    fontSize: "38sp"
    fontWeight: 700
    lineHeight: "38sp"
  banner:
    fontFamily: "Grenze Gotisch"
    fontSize: "24sp"
    fontWeight: 700
    lineHeight: "24sp"
  sheet-title:
    fontFamily: "Grenze"
    fontSize: "24sp"
    fontWeight: 700
    lineHeight: "28sp"
  title-large:
    fontFamily: "Grenze"
    fontSize: "21sp"
    fontWeight: 700
    lineHeight: "22sp"
  title:
    fontFamily: "Grenze"
    fontSize: "19sp"
    fontWeight: 700
    lineHeight: "20sp"
  button:
    fontFamily: "Grenze"
    fontSize: "21sp"
    fontWeight: 700
    lineHeight: "24sp"
  button-small:
    fontFamily: "Grenze"
    fontSize: "16sp"
    fontWeight: 700
    lineHeight: "18sp"
  number:
    fontFamily: "Grenze"
    fontSize: "15sp"
    fontWeight: 700
    lineHeight: "18sp"
  section:
    fontFamily: "Alegreya SC"
    fontSize: "14sp"
    fontWeight: 700
    letterSpacing: "0.06em"
  label:
    fontFamily: "Alegreya SC"
    fontSize: "13sp"
    fontWeight: 700
    letterSpacing: "0.05em"
  body:
    fontFamily: "Alegreya"
    fontSize: "14sp"
    fontWeight: 500
    lineHeight: "18sp"
  body-small:
    fontFamily: "Alegreya"
    fontSize: "13sp"
    fontWeight: 500
    lineHeight: "16sp"
rounded:
  chip: "8dp"
  field: "10dp"
  small: "11dp"
  row: "12dp"
  button: "14dp"
  card: "16dp"
  sheet: "20dp"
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
  button-crimson:
    backgroundColor: "{colors.crimson-hi} to {colors.crimson-lo}"
    textColor: "#ffffff"
    typography: "{typography.button}"
    rounded: "{rounded.button}"
    height: "50dp"
  button-gold:
    backgroundColor: "{colors.gold-hi} to {colors.gold-lo}"
    textColor: "{colors.ink}"
    typography: "{typography.button}"
    rounded: "{rounded.button}"
    height: "50dp"
  button-small:
    typography: "{typography.button-small}"
    rounded: "{rounded.small}"
    height: "36dp"
  sheet:
    backgroundColor: "{colors.parchment}"
    textColor: "{colors.ink}"
    typography: "{typography.sheet-title}"
    rounded: "{rounded.sheet}"
  row-card:
    backgroundColor: "#a6fffaec"
    textColor: "{colors.ink}"
    typography: "{typography.title}"
    rounded: "{rounded.row}"
---

# Design System: Keepwell

## Overview

Keepwell is a small world first and an app second. The village, the parade ground and the battlefield are full-bleed 3D scenes drawn by an embedded Godot engine through an orthographic camera at a fixed isometric angle. The campaign map is drawn in Compose. The models are cel-shaded with dark ink outlines baked in, and buildings share one height scale whatever their footprint: each level stands taller than the last and only the highest reaches the cap of 1.6 tiles, so nothing hides the village behind it. [docs/ART.md](docs/ART.md) has the modelling rules.

The controls are a painted kit laid over the world: parchment sheets in bronze rims, oak headers and foot bars, crimson, gold and ember enamel buttons, wax seals and brass coins. The kit lives in `app/src/main/java/app/keepwell/ui/kit/`, and [docs/UI.md](docs/UI.md) lists it component by component. The approved mockups are `.impeccable/review/design/*-coc.png`. One CSS px in the mockups is one dp, at 390 dp wide.

The mood is a sunny strategy board seen from above, framed like a board game box: bright grass and warm roofs in the middle, oak, brass and parchment round the edges.

## Colors

`KwColors` in `KwTokens.kt` names the palette by material. Every painted surface is a gradient from a lit top colour to a deep bottom colour.

### Surfaces
- **Parchment #f9efd6 to #dcbd88** is the body of every sheet, lit at the top centre and browned at the edge.
- **Oak #5b3b22 to #3a2515** is the sheet header, the foot bar and the tab bar.
- **Bronze #c8913a in a dark outline #3a240c** rims every sheet and card. Buttons and tiles take a gold rim #e2b867 in the same outline.
- **Dark smoke, #120a06 at 68% to 75% (`KwColors.Glass`),** carries the HUD pieces that float on the village: storage chips, chips, event trays, notices, site timers and the running focus session's text (`SmokeTablet`). It has no blur.
- **Row cards** are cream #fffaec at 65% with a hairline #7a5320 at 25%. A live row is lit cream in an ember ring #ff9c34 with a soft orange glow. A selected row is a raised cream tablet in bronze.

### Enamel

Each tone has one role. A screen picks the tone by the role, never by what looks good beside it.

| Tone | Colours | Role | Examples |
| --- | --- | --- | --- |
| Crimson | #d9564a to #7a1c1e | the one main action of a sheet, card or screen | Attack, Upgrade, Raise, Save habit, Add habit, Yes, Build up an outpost, Keep fighting, Keep going, Done, Back to the village, Open Keepwell, and the close button |
| Gold | #f6d67a to #b07a1c | a secondary action beside the main one, or a small action in a row | Move, Done (placing walls), Buy, Brew, Research, Temper, Grant, Build and Train under Focus, and the Build tile |
| Ember | #ffa94a to #c9501a | the live thing: a focus session or a timed habit whose window is open | Start, Back to the session, Keep it now, Light the hearth, the coach's action |
| Blue | #5b98e0 to #1f437b | defending the village or an outpost | Defend |
| Off | #d8c9a8 to #a8946c | any button that cannot act now; `KwButton(enabled = false)` paints it | |

- A way out that gives something up is a `GhostButton`, never a filled button: Not now, End it, Leave early, Delete, Take down. A destructive action is never crimson.
- One crimson (or ember) button per foot bar or card. A second action there is gold or a ghost.

### Text
- **Ink #3a2414** on parchment, with **ink muted #6e5030** and **ink faint #7a5a36** for detail lines and kept habits.
- **Light cream #fff3d6** on oak, enamel and the village, always with a hard black drop (`KwTextShadow.OnDark`, `OnEnamel`) so it reads over white cloud and green grass.
- **Short #b32a2a** marks a cost the store cannot pay and a one-line reason something is blocked.
- **Live text #b4441a** is for time left in an open window.

### Resources
There are four, as in Clash of Clans: timber (its gold), food (its elixir), iron (its dark elixir) and embers (its gems). Each has one icon and one bar fill (`KwFill`), used everywhere it appears: food #f6d36a, timber #d39a63, iron #dfe5ea, embers #ffc46a. The kit still holds the stone, lore and relic icons and fills from before save version 6, and the work icon now marks only the forge; the game no longer uses the rest. The work fill #a7d65a stays for progress bars that are not a resource.

### World
Grass with a lighter checker, warm roofs (orange, red, blue by building). One sun from the upper left, so the two visible walls of every building differ in shade. A placement ghost's footprint is #b8d534 where it fits and #ff7a59 where something is in the way; a selected building's is #e8d9b0.

## Typography

Four faces from Google Fonts, set in `KwFonts` (`KwType.kt`) and loaded through the downloadable fonts provider. Each family lists the device serif after the download, so text stays serif while the font loads and on phones without Play services.

| Face | Use | Styles (sp) |
| --- | --- | --- |
| Grenze Gotisch | display titles only | hero 58, display 38, displaySmall 34, banner 24 |
| Grenze | buttons, titles, numbers | sheetTitle 24, titleLarge 21, title 19, titleSmall 17, button 21, buttonSmall 16, tile 17, amount 16, number 15 |
| Alegreya SC | small-caps labels | section 14, label 13, caption 11 |
| Alegreya | running text | bodyLarge 15, body 14, bodySmall 13 |

Grenze Gotisch never carries anything a player must read quickly. Section labels are centred small caps between groups of rows. Body text explains in one or two short sentences.

## Layout

- A screen has three layers: the world, the mist, the kit. `Mist` darkens the top 190 dp and the bottom 260 dp of a scene so the HUD reads on bright grass and cloud.
- There is no tab bar. The village HUD follows a base builder's layout:
  - Top left: the profile badge (the Hearth's flame in a bronze medallion, its level on a gold coin, the Hearth's name on a crimson banner). Event trays stack under it.
  - Top right: storage chips for the currencies this screen can spend. Food and timber are large chips with a thin storage line; embers and iron sit in a small row under them. The village shows food, timber and embers, plus iron once there is some, and iron's first showing gets a "New: iron" popover once. The trader shows food, timber and iron. A goal building shows embers alone. The Battle sheet shows food, timber and iron. The Today sheet and the editor show none.
  - Bottom corners: the Battle tile (crimson, with an orange "Defend" pip while today's defence still pays; no pip before the first tower stands) and the Build tile (gold).
  - Between them: the Today chip (a wax seal per habit).
  - Above that row: the Army chip and the builders chip.
- Today, Battle, Build, the trader, the building, site, wall and goal sheets, the growth sheet and the editor slide up over the village. Army and the campaign map are full screens. A running focus session has its own screen.
- Inside a sheet: 16 dp side padding, rows full width with 6 dp between them, a section label over each group.

## Elevation & Depth

Depth comes from the world and from paint. Nothing is blurred. Every painted surface goes through `kwFrame`, which draws the mockups' CSS box shadows in order: drop shadows, then rings outward from the edge, then the fill, then inset shadows.
- Sheets and cards: a bronze ring of 2 dp and an outline ring of 3.5 dp (`KwShadow.SheetRings`), and a drop of 10 dp blurred 24 dp.
- Buttons: a gold rim and an outline, a drop of 5 dp, and gloss (a light inset at the top, a dark inset at the bottom).
- Corner tiles: a thicker rim of 2.5 dp and 4.5 dp.
- Discs (coins, medals, steppers, wax seals) are radial gradients lit from the upper left.

An open sheet dims the village under it with a scrim from 20% black at the top to 60% at the foot.

## Shapes

Radii from `KwRadius`: 8 dp chips, 10 dp input wells, 11 dp small buttons, 12 dp rows, 14 dp buttons, 16 dp cards, 20 dp for the top of a sheet. Medals, coins, seals and the stepper buttons are circles. In the world, footprints are square frames of thin bars on the ground.

## Components

[docs/UI.md](docs/UI.md) lists every kit component with its file. This section says how the screens use them.

### Sheets
`ParchmentSheet` has an oak header (`SheetHeader`) with the title, an optional note at the left and the red close button at the right, then a parchment body. The X closes a sheet. A back arrow takes its place only on a page pushed inside a sheet: the editor opened from Today, and the app picker opened from screen time. The Focus screen wears the same oak bar, floating in a bronze rim, with an X. Its optional oak foot holds `SheetTabs` (Today: Habits, Focus; Build: Buildings, Walls, Keepsakes; Army: Troops, Forge, Shrine) or the sheet's buttons in a `SheetFoot`. A tab reads its name first ("Habits") with its state under it as a small muted note ("1/4 kept"). A sheet slides up on a spring and stops at its content's height. The Build sheet stops at 68% of the screen so the storage chips stay in view.

### Buttons
`KwButton` comes in five tones and three sizes (Small 36 dp, Regular 50 dp, Large 58 dp), with an optional leading icon and a trailing cost ("Upgrade · 30 embers"). `GhostButton` is the quiet text action in a foot bar, such as Delete; on parchment it takes ink muted. `CornerTile` is the square Battle and Build tile.

A button that cannot act now is `KwButton(enabled = false, reason = ...)`. It wears the Off enamel and shows the reason as a second line at caption size ("Needs 12 more embers"). A tap on it shakes it sideways for 320 ms, plays the error sound and the reject haptic, and shows the reason as a blocked notice. The reasons come from the same functions the actions check (`Village.blockedBuild`, `blockedUpgrade`, `Deeds.blocked`, `Walls.blockedUpgrade`, `shortfall`), so the button and the refusal say the same thing. A Small button has no room for the second line: its row keeps the reason, and the tap still gives the notice. A reason longer than about 28 characters also shows in full above the button.

### Notices
A notice is the answer to an action: a compact dark smoke tablet with a gold icon disc and one line of at most about 40 characters. It sits just under the storage chips, so it covers no chip and no sheet header. It slides down and fades in, stays 2.4 s, closes on a tap, and a new one replaces the old. There are three kinds:
- Info: what happened ("Wall laid · 6 tiles").
- Reward: the amounts lead as icons and numbers, then the line (a deed seal +1, dew +12, "Cook kept").
- Blocked: a crimson hairline rim and the reject haptic ("Needs a deed").

A notice does not repeat what the screen already shows. A new Hearth level and a festival have their fanfare instead. For TalkBack a notice is a polite live region that reads the line with its amounts in words.

### Store popover
A tap on a storage chip opens a parchment popover under it, with a notch pointing at the chip: the resource and "159 / 280" over a storage bar in its fill, "In piles 86" with a hint when some waits, and the buildings that hold it with their amounts. A second tap on the chip, a tap anywhere else or 6 s closes it. While it is open a clear layer takes the outside tap, so the tap does not reach the village. A resource met for the first time gets the same popover with its "New: iron" line, once.

### Rows
A row card has a leading slot (wax seal, medal, thumbnail, icon), a title over a detail line, and a trailing amount, cost or button. A tap does the row's action; a long press opens the editor where there is one. A habit row leads with a `WaxSeal`: an open dashed slot, a crimson kept seal, a faint missed slot, or today's slot ringed in ember.

### Timed Habit
A timed habit whose window is open leads the Today list on a live card: a timer medal, the name, "Open 06:45 to 07:15 · 27 min left", its reward and the embers it brings, an ember Keep it now button, and a line that opens the trader while his cart is here. A closed window fades its row.

### Quit Habit
The editor of a new habit starts with Do / Quit. A quit habit has a name ("Smoking"), the line "When the urge comes, I" with the owner's habits to pick from or a well for a new one, and a reminder. It has no days, window, goal or routine. Opened again after its replacement was deleted, the editor says so and asks for a new one.

In Today its row shows the seal, the name and "23 days without · How did today go?", and a small gold Urge button. From 18:00 the row adds "Not today" (gold) and a muted "I slipped". Before 18:00 the day is open, never missed. The Evening sheet lists each open quit habit under "How did today go?" with the same two buttons, until the day turns at "My day starts at". A confirm says "24 days without", never the name. A slip shows no notice; the row keeps showing the days kept.

Urge opens a sheet with ten minutes counting down, an ember bar, "An urge peaks and then passes, often within ten minutes.", the replacement with its own Keep it, and the urges held today. Stop ends it at no cost. Closing the sheet leaves the timer running. Held to the end, a candle lights at the cairn with a few ember sparks and no notice.

Its place in the village is a cairn on two tiles, built from the game's rocks, standing stone and flower models until the art pass makes it a model of its own: a ring of seven pebbles, a stone on the pile for each kept day up to ten, bigger ring stones at 7 days, a standing stone at 14, flowers at 30 and a great stone at 90. A mark drops its new piece in with gold sparks and a firm haptic. The habit's lantern stands behind the pile: waiting until the evening confirm, lit when kept, dark after a slip. On a kept day its villager stands watch beside it. A tap opens its sheet (days without, the stage, the next mark, Move and Urge); a long press lifts it like a keepsake.

### Event Trays
Dark smoke tablets under the profile, each with a gold icon disc, a title and one short line ("Trader · A sack of iron", "Outpost · Hill fort", "Ready for more · Stretch"). The copy stays short because the storage chips sit beside them. A tap opens what the tray offers.

### The Day's Rhythm
Once the owner's day has started ("My day starts at" in the settings, 04:00 by default), a dark smoke tablet over the foot row says which habits are due and what keeping one brings today, such as a goal building's next level ("Read raises the scriptorium to level 2."). A tap, a keep or a spent deed puts it away for the day. From 18:00 an Evening tray ("2/3 kept") opens a short sheet: what the day's deeds started, the habits kept and still open, the quit habits to confirm, and the defence (once a tower stands) or piles that wait. It shows once an evening and never opens by itself. `core/Rhythm.kt` decides both; the setting changes what the village shows, never which day a keep counts for.

### Goal Buildings
Each goal building owns one part of the game, and keeping its goal makes that part stronger. It only adds: without the building, or on a missed day, the part works as it always did.

| Building | Goal | Owns | Its line on the sheet |
| --- | --- | --- | --- |
| Bell tower | Sleep and waking | the night defence: the village's towers, air posts and mortar, and the night watch's wisp | "Towers hit harder in a defence, and the night wisp is tougher." |
| Training yard | Exercise | troop strength: health of the village's troops | "Your troops have more health." |
| Scriptorium | Study and reading | forge research: what the forge asks for a troop level | "Forge research costs less." |
| Standing stone | Any other goal | the harvest: every yield and tribute | "Every harvest and tribute is bigger." |

The lines are words only, as docs/VOICE.md asks of a sheet; the sizes by level live in `core/Goals.kt` and docs/CONTENT.md. The four share one sheet: the building in a brass medal with its level coin, its goal as the title and its line under it, the last seven days of its goal as wax seals, progress to the next level as a labelled bar in embers or in days kept with what that level brings ("Towers hit harder still."), the cap until a harder version is taken, and the Hearth's need. The Build sheet's goal cards say the same in a few words ("Towers hit harder").

### Placement
The Build sheet lists buildings in a two-column grid of cards, grouped by role: homes and food, defence, army and magic, and goals. Each card leads with the building's icon on a parchment stage, with the build time on the stage and the count built of allowed in its corner, then the name, a line on what it does and the cost as chips that turn red where the store is short. A kind that is not open yet greys its icon, shows a lock and says which Hearth level opens it. Within a group, what can be built comes first. The Walls tab shows the wall as one wide card and the traps as a pair.

Tapping a building in the Build sheet puts a ghost of it on the first free spot with a footprint frame. A tap on the ground moves it. An oak panel at the bottom confirms or cancels.

### Building Sites
A building under way stands in a timber scaffold with a timber footprint frame. A new building rises from a fifth of its height to full height as the work goes on; an upgrade keeps its old model. A dark smoke chip over the site shows the time left and an ember progress bar. While a focus session runs, the time turns gold and carries "×5".

### Battle
The fight draws its own scene over everything. A top bar shows the target, the share destroyed, the time left and the stars. A bottom bar holds the troop chips with how many are left, Call them back or Leave, and Speed. The result card is a parchment `FramedPanel` with the stars, the spoils, the troops spent and, after a defeat, what the scouts say.

### Campaign Map
A drawn map: grass, a river, pines, hills and roads. `PlaceMarker` plaques name the places: Taken with stars, Again with a raid-again line, Next in crimson with an arrow. Locked places are not shown at all. The plaques avoid each other and the markers. A tap opens the place's card with what holds it, its spoils and Attack.

### Army
A full screen with the troop list (Train) and a Forge tab (level, health, Research). Each blocked action says why in one line.

### First-run tour
A new game opens on the welcome (mockup `welcome-coc`): the Hearth's flame in its medallion, the
wordmark, one line, a grid of first habits and the ember "Start". After it, each step is
a `CoachMark` on dark oak in the middle of the village, or at the top while a sheet is open, and a
`CoachPointer` rings the real control to use. Nothing is blocked: the player does every step with
the game's own controls. The tour has no Skip and no End, as in Clash of Clans: a new player
finishes it once (owner's call, 2026-12-07).

It teaches the habit loop in this order: make a first habit and keep it once; the camera turns to
the habit's home, where its villager waits at the door, walks out to work and the lamp is lit;
the deed the keep gave pays for a tower, which the tour builds in seconds; the Battle tile opens
the map on the village's own card and Defend starts a first defence. That defence is a small fixed
wave from the tower's side that always holds. It counts as the day's defence and pays as one, so
the Battle tile does not ask for another; a lost one would take nothing. Then the local sky's opt-in, and a farewell with the camera
back on the habit's home. A village with no deed or gold left for a tower passes over the tower
and the defence, so no step can wait for ever.

### First-time moments
What the tour no longer teaches gets a moment of its own when the player first reaches it: the
army camp and the workshop once one can be started, training once the first troop can be trained,
and an attack on the wolf den once troops wait in camp. A `CoachMark` with no kicker, a title, one
line and OK sits over the village and a `CoachPointer` rings the control that starts it (Build,
Army, Battle); the ring follows into the sheet or screen that control opens (the building's card,
Build here, the clay brute's plus, the den's Attack). It ends with OK or once the thing is started,
and it counts as shown only once its ring is on screen. One hint of any kind a day, none during
the tour, and none on the day the tour ends (`core/Hints.kt`).

### What's new
On the first open after a themed update, an owner with an older save gets one card over the dimmed village (`ui/NewsCard.kt`): a gold disc, "New in 0.11", the update's theme as the title and two or three short lines that point at what is new without naming all of it. A crimson "Take a look" or the back gesture closes it for good; a tap beside it does nothing. It waits for the tour and the week's chronicle, and a new install never sees it. The cards live in `core/WhatsNew.kt`, one per themed update.

### Launcher Icon
A bronze lantern with a three-tongue flame on a teal night, rendered in Blender from the game's lantern model at the game's camera angle. README.md describes the pipeline.

## Icons

`KwIcon` names every icon and `KwIconImage` draws it. A component never needs to know which kind sits behind the name.
- **The four resources are flat vectors**: a wheat sheaf, two logs, an ingot and a flame, each a bold silhouette in two or three colours with a dark outline, so they read at 16 dp in cost rows.
- **Other things in the world are 3D renders**: items, units and buildings. `tools/ui/icons3d.py` installs 256 px renders as WebP in the density buckets for a 48 dp base.
- **UI glyphs stay vector**: close, back, forward, plus, info, settings, edit, lock, notify, day, focus, today. Their SVG sources are in `tools/ui/icons`, and `tools/ui/svg2vd.py` converts them.
- **A building's icon always comes from the game's own model**, rendered from the game's camera like the launcher icon, so the thumbnail and the village show the same building.
- No emoji and no symbol characters in text. Arrows, crosses, plus and minus and play marks are drawn or taken from the icon set.

## Do's and Don'ts

### Do:
- Keep the world visible on every main screen.
- Show a cost as icons and numbers, red where the store is short.
- Say why something is blocked in one short line ("Build a forge first").
- Keep one crimson or ember action per sheet foot; the rest are gold or ghost.
- Answer an action with a notice of one short line; put amounts in it as icons.
- Show only the currencies the screen can spend.
- Put text on the village on dark smoke or give it the hard drop.

### Don't:
- Don't put gems, speed-ups for sale or anything that pressures the owner to come back at a set hour. Build times are shown, but no notification calls the owner back when a building is ready.
- Don't destroy the village: a defence repairs everything, win or lose. Troops sent into an attack are spent, as in other base builders; the home village never loses anything.
- Don't use flags or emblems tied to real armies or movements on banners and markers.
- Don't paint a surface outside `kwFrame`, add a tab bar, or blur the world behind a panel.
- Don't use Grenze Gotisch for anything a player has to read quickly.

### Gaps (known, not built)
- A Small `KwButton` shows no reason line. Its row says why instead.
- A `KwButton` with a label, an icon and a cost wraps when three share a foot bar. The goal sheet moves Move into the body when Raise and Trader both show.
- `BuildingCard` holds one cost. Most buildings cost two or three things, so the Build sheet draws its own cards (`ui/BuildSheet.kt`).
- Kit rows have no long press and no semantics. The screens wrap them.
- `KwFill` has no relic fill.
- No troop portraits except the wisp. Every other troop shows the army helmet.
- The screenshot goldens use the serif fallback, because Robolectric cannot reach the font provider.
