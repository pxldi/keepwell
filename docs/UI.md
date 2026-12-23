# UI kit

The Compose kit for the clean card look: white cards with big round corners on a warm page, plum ink,
four accents and rounded type. [DESIGN.md](../DESIGN.md) says what each colour and component is for.
Screens are drawn for 390 dp of width and must hold at 360.

Code: `app/src/main/java/app/keepwell/ui/kit/`. Every screen is built from it. It takes plain values
(strings, numbers, icons, callbacks), never game state, so a screen maps its state onto it.

## Screen rules

- A screen shows a storage chip only for a resource something on that screen costs or pays. The
  table below is the whole rule; in code it is `BarsOn` in `ui/Bars.kt`, and a new screen or sheet
  gets a line there. When a sheet opens over the village, the chips of the sheet on top show.
- Gold, dew and iron are large chips that fill with a tint as the store fills. Embers are a small
  chip under them (`Hud` in `ui/Bars.kt`). In the code dew is `food` and gold is `timber`.
- Food, timber and embers show from the start: every building costs embers. Iron stays hidden
  until the store holds some or a price on the screen needs it, so a new owner meets it with the
  first raid or the forge. Its first showing gets a coral edge and a "New: iron" popover for five
  seconds, once (`GameState.seen`). Costs that cannot be paid are red anyway.
- A tap on a storage chip opens `StorePopover` (`ui/Look.kt`) under it: the store against its
  cap, what waits in piles, and the buildings that hold it. `StoreBars` fills its parent, so the
  clear layer that closes the popover covers the whole screen; a screen draws it after the foot
  bar so that layer also lies over the foot. On a full-height sheet (Army) the sheet covers the
  chips, as before.
- Actions answer with a `Notice` (`GameViewModel.notice`): one line of at most about 40 characters,
  amounts as icons, kind Info, Reward or Blocked. `GameViewModel` has `say`, `earn` and `fail`
  for the three. The day's yield (`dayNotice`) waits until the action's own notice has gone.
  `NoticeHost` at the app root shows them at `NoticeTop`, under the chips.
- Every fight starts on the campaign map: the village Battle button opens it. The map keeps its
  chrome to the edges: a thin title bar, a chip for an outpost raid, and a card at the foot that
  is one row with the main button until a tap opens the details. The daily defence has no chip:
  a raider camp besieges the Hearth on the map while today's defence is open and is a cold
  campfire before the first tower stands and once the day is held. Its compact "Defence" plaque
  (a shield, dull while nothing is on offer) and the camp itself open the defence card. Without a
  tower the card's Defend button is disabled and says "Build a tower first".
- Locked campaign places are fully hidden: no marker, no name, no lock. `PlaceMarker` has no
  locked state for that reason.

| Screen or sheet | Bars | Why |
| --- | --- | --- |
| Village, nothing open | food, timber, iron, embers | habits and buildings pay food, timber and embers; raids pay iron |
| Today, editor, sound, weekly chronicle | none | they spend nothing; Today pays, but keeps its earlier rule of no bars |
| Evening close | none | it looks back on the day and spends nothing |
| Build, Buildings tab | food, timber, iron, embers | the buildings cost all four |
| Build, Walls tab, and laying a wall | timber, iron | wall tiles |
| Placing a new building | what it costs | |
| A building | what its next level costs | none at the top level |
| A building still going up | none | nothing to pay; the Focus button speeds it |
| A goal building | embers | it is raised with embers |
| A wall tile | timber, iron | its upgrades |
| Trader | food, timber, iron | the offers cost food and timber and sell food and iron |
| Ready for more | embers | saying yes pays embers |
| Army camp, Troops tab | food, timber, iron | troops cost food, some also timber and iron |
| Army camp, Forge tab | food, iron | research |
| Campaign map, focus, battle | none | the map is kept clear for the land; focus and battle draw their own HUD |

## Motion

Every animation takes its timing from `KwMotion` (`KwMotion.kt`). Kit components carry their own
motion, so a screen built from the kit moves without extra code.

| Token | ms | Use |
| --- | --- | --- |
| `Press` | 90 | a button sinking under the finger |
| `Fast` | 150 | tab text, toggle knob, a panel leaving |
| `Base` | 220 | rows arriving, pills sliding between tabs, a tab's body swapping, the village foot bar |
| `Slow` | 300 | sheets and screens opening, bars filling, a star filling |
| `Count` | 420 | a number counting to its new value; longer so the count can be followed |
| `Flight` | 480 | a resource flying to its bar |
| `Travel` | 500 | the campaign camera pulling back from the village to the place it shows |
| `Stagger` | 35 | between rows (at most 8) or stars arriving one after another |

Easing: `Enter` (a fast start that settles, for things arriving), `Exit` (a slow start that
leaves, for things going), `Move` (fast out, slow in, for things changing in place). A press
comes back on a spring with one small overshoot.

- Things arriving use `Enter` and `Base` or `Slow`; things leaving are quicker, with `Exit` and
  `Fast` or `Base`.
- Holding: `Modifier.kwHold` fills a ring while the finger rests on a habit's medal and keeps the habit
  when it is full. Lifting early lets the ring drain, and a slide belongs to the row under it.
- Taps: `Modifier.kwClickable` (or `kwPress` with a shared interaction source) sinks the thing to
  86 to 98 percent of its size, smaller things deeper. No ripples.
- Lists: `Modifier.kwAppear` fades a row in and lifts it 10 dp. A sheet provides `AppearOrder`,
  so its rows come one after another. `ListRow`, `TapRow`, `BuildingCard`, `SectionLabel` and
  `EventTray` use it.
- Numbers and fills: `StorageChip` counts and fills; `LabeledProgressBar` and a busy
  `BuildingCard` fill from empty when they first show (`animatedFill`).
- Earning: inside a `FlightLayer` (the app root has one) a gain flies from the last tap to its
  storage chip, the number counts up as it lands and the icon bumps. A chip hidden while the
  owner earned counts up from its old value when it shows again. `Flights.bump("Food")` bumps a
  chip without a change in the store, and `Flights.spot("Food")` says where its icon is.
- Rewards (`KwCelebrate.kt`): a kept habit's badge stamps down, squashes and settles
  (`kwStamp`), a few sparks or petals in its resource's colours fly off it (`kwBurst`), its
  amount counts up (`countUp`) and pops (`kwPop`), and a gain for a pile flies to the pile's
  bubble (`flightTarget`, `Flights.launchTo`). The last habit of the day or a whole routine glows
  its rows once (`kwGlow`) with a stronger haptic. A streak of 3, 7, 14 or 30 days flares a flame
  (`FlameFlare`) and a one-line `KwToast`. A new Hearth level or a festival gets `KwFanfare`:
  embers, a pulsing badge and a card that leave by themselves, or at a tap. A won battle stamps
  its stars in one by one over `KwRays` and counts its spoils up. A finished building puffs dust.
  The rules: under 1.2 s each (the fanfare 2.5 s), few motes, soft round shapes, warm colours
  (`CheerColors`), no shake outside battle, haptics through `rememberKwHaptics`, sounds only from
  the `Sfx` catalog. Each modifier takes a count from `rememberCheer`, so a thing already earned
  when it first shows stays still.
- The camera (`IsoCam` in `ui/IsoStage.kt`, `ui/CameraTouch.kt`, `core/Coast.kt`): a drag moves the
  ground with the finger, and a flick lets it glide on and slow down. Past the edge the view
  follows less and less and springs back when the finger lifts; a pinch does the same at the
  closest and widest zoom. A finger put down stops a glide. The campaign map does this in one
  direction. Under reduced motion there is no glide and no stretch.
- Things that stand on a place in the world: a label (a site's time, a pile's bubble, a camp's
  plaque) is a normal composable with `Modifier.pinned` and a `rememberWorldPin` (`ui/WorldPin.kt`).
  Compose lays it out and keeps its taps and its TalkBack text, and Godot draws its picture at the
  spot in the same frame as the ground (`godot/marks.gd`). Drawn by Compose it would trail the ground
  while the camera moves. Its press and pop go through `kwPressScale` and `kwPopScale`, because
  Godot has to draw those too. Health bars, spell rings and bursts of sparks or petals go to
  Godot as numbers (`stage/Marks.kt`, `Fx.BURST`). Without Godot, in previews and screenshot
  tests, Compose draws the labels itself.
- Between Godot scenes: a move between the village and the campaign map, and a battle closed over
  the map, passes through `Veil` (`ui/Veil.kt`). To the map the camera climbs: the village's (or
  the battle's) view widens and steepens while wisps of cloud stream down the window and thicken
  over 260 ms, and the controls fade out. The scene swaps under full cover and the wisps keep
  streaming until Godot reports the new scene drawn (`Feed.awaitSwap`; a cold map can take seconds
  to load). They thin out over 360 ms while the map's camera comes up from close over the place,
  and the map's first open then pulls back over `Travel`. Back to the village it is the same
  descent: the map's camera sinks towards the Hearth, the wisps stream up, and the village's view
  settles down into place. Scenes draw at 60 fps during the move (`Veil.FPS`, through the scene's
  `fps`). Reduced motion swaps at once.
- Notices (`KwNotice.kt`): `NoticeHost` slides a notice down by half its height and fades it in
  on `Base`, keeps it `NoticeMs` (2.4 s), and slides it up and out on `Exit`. A tap closes it; a
  new notice replaces the shown one at once. `Notices.later` queues one until nothing shows. A
  blocked notice plays `rememberKwHaptics().reject()`.
- Refusal: a tap on a `KwButton` with `enabled = false` shakes it sideways (7, -6, 4, -2 dp over
  320 ms), plays `Sfx.Error` and shows its reason as a blocked notice. Under reduced motion it
  does not shake.
- Reduced motion: when the system's animator duration scale is 0 (Remove animations),
  `kwReducedMotion()` is true. Compose then ends timed animations at once, and the kit skips the
  decoration: rows arriving, flights, stars popping, seal stamps, sparks, glows and embers.
  Haptics stay, and a fanfare's card still shows for its time. Previews and screenshot tests
  run this way, so goldens show everything at rest.

## Tokens

| File | What |
| --- | --- |
| `KwTokens.kt` | `KwColors` (grounds, ink and the four accents, each with a deep tone and a tint), `KwFill` (bar fills per resource), `KwSpace`, `KwRadius` |
| `KwPaint.kt` | `Corners`, `Ring`, `BoxShadow`, `kwFrame` (drop shadows, outer rings, fill), `KwBrush`, `KwShadow` |
| `KwType.kt` | `KwFonts`, `KwTypography`, `KwTheme`, `Kw.type` |
| `KwMotion.kt` | `KwMotion` (durations, easing), `kwReducedMotion`, `kwClickable`, `kwPress`, `kwPressScale`, `kwAppear`, `animatedFill` |
| `KwFlight.kt` | `FlightLayer`, `Flights`: resources flying to their bar or a `flightTarget`, with a sparkle on landing |
| `KwCelebrate.kt` | rewards: `rememberCheer`, `kwStamp`, `kwBurst`, `BurstAt`, `kwPop`, `kwPopScale`, `countUp`, `kwGlow`, `KwRays`, `KwToast`, `FlameFlare`, `KwFanfare`, `rememberKwHaptics` (light, firm, reject), `CheerColors` |
| `KwHold.kt` | `kwHold`, `rememberHoldProgress`: press and hold to keep a habit |
| `KwIcon.kt` | the icons, generated |

Type: Fredoka for titles, buttons and numbers, Nunito for running text. Both are variable fonts shipped in
`res/font`, so text looks the same offline, without Play services and in the screenshot tests. DESIGN.md
has the sizes.

## Components

| Component | File | Notes |
| --- | --- | --- |
| `FramedPanel` | `KwSurfaces.kt` | a round card, white (`Card`) or for over the village (`Glass`) |
| `KwSheet` | `KwSurfaces.kt` | grip, title, `CloseButton`, optional `leading` (`HeaderNote`, or `BackButton` on a pushed page with `closable = false`) and `bottomBar` |
| `SheetHeader` | `KwSurfaces.kt` | the title line; `floating = true` makes it a card of its own, for the Focus screen |
| `SheetTabs`, `SheetFoot` | `KwSurfaces.kt` | the bar at a sheet's foot, with tabs or with buttons; `SheetTab(label, note)` reads the label first |
| `SectionLabel`, `Modifier.rowCard` | `KwSurfaces.kt` | the left-aligned heading of a group; the card rows sit on (plain, selected, live) |
| `KwButton` | `KwButtons.kt` | tones Coral, Sun, Sky, Off (one role each, see DESIGN.md); sizes Small, Regular, Large; leading icon and trailing cost; `enabled = false` paints Off, shows `reason` as a caption line (not on Small) and refuses a tap with a shake and a blocked notice |
| `GhostButton` | `KwButtons.kt` | quiet text action such as Delete, Not now, End it, Leave early |
| `NavTile`, `KwPip` | `KwButtons.kt` | a place in the bar under the home card with a line on how it stands; the coral tag at its shoulder ("Defend") |
| `StorageChip` | `KwHud.kt` | HUD storage chip, large with a fill or small; a tap opens `StorePopover` (`ui/Look.kt`) |
| `KwPopover`, `NewResourceBanner` | `KwHud.kt` | a card with a notch at `notchFromEnd` from its right edge, hung under a chip; the first-sight "New: iron" popover |
| `KwNotice`, `NoticeHost`, `Notices`, `ProvideNotices` | `KwNotice.kt` | one-line white pill (Info, Reward, Blocked) with amounts as icons; the host at the app root and the channel `KwButton` reaches through `LocalNotices` |
| `GlassTablet` | `KwHud.kt` | white card for running text over the village |
| `ProfileBadge`, `FlameMedallion`, `LevelCoin` | `KwHud.kt` | the profile pill: the flame on a tinted disc, its level badge, the name and a cog |
| `ResourceChip`, `Amount` | `KwHud.kt` | white pill over the village; icon and amount inline, red when short |
| `EventTray` | `KwHud.kt` | collapsible tray under the profile; caller owns `expanded` |
| `KeptMark`, `HabitRow`, `ListRow`, `RowText` | `KwRows.kt` | mark states Open, Kept, Missed, Now |
| `BuildingCard` | `KwRows.kt` | thumbnail card; states Ready, Busy (progress fill), Short, Locked |
| `LockBadge`, `StatTile`, `LabeledProgressBar` | `KwRows.kt` | |
| `KwToggle`, `KwStepper`, `StepButton` | `KwControls.kt` | |
| `SegmentedChoice`, `ChoiceCard` | `KwControls.kt` | |
| `StarRating` | `KwControls.kt` | optional raised middle star for results |
| `PlaceMarker` | `KwControls.kt` | campaign tags: Taken, Again, Next |
| `FieldLabel`, `FieldWell` | `KwControls.kt` | editor labels and the input well |
| `CoachMark`, `StepDots` | `KwCoach.kt` | a tour step on a white card: kicker, title, body, quiet actions and one main action; dots for the steps |
| `CoachPointer`, `Modifier.coachTarget` | `KwCoach.kt` | coral ring and bobbing arrow at a control tagged by name; it takes no touches |

`KitSamples.kt` holds one sample per component. It feeds the `@Preview`s, the screenshot tests
and the contact sheet.

## Rules

- No emoji and no symbol characters in text. Arrows, crosses, plus and minus, play marks are
  drawn as vectors or taken from the icon set.
- Every surface goes through `kwFrame`, so corners and shadows stay consistent.
- No wood, paper, metal or gloss on a control.

## Icons

`KwIcon` names every icon. Behind a name is either a vector drawable or a bitmap, and
`KwIcon.painter()` returns a Painter for both, so components never care which. `KwIconImage` also
takes any Painter.

- Buildings, troops, spells, traps, walls and the animals are renders of the game's own models, made in the
  game's own clay light by `godot/dev/icons.gd` (512 px, transparent). `tools/ui/icons3d.py` copies the
  renders into `tools/ui/icons3d` and writes `kw_icon_<name>.webp` into the density buckets for a 96 dp
  base, the size the Build sheet draws.
- Everything else is a flat vector in the kit's colours: the four resources, the habit pictures, the gift
  and the glyphs. Their SVG sources are in `tools/ui/icons`. `tools/ui/svg2vd.py` converts them into
  `res/drawable/kw_icon_*.xml` and rewrites `KwIcon.kt`. It skips names that have a WebP.

Rerun them when the art changes, renders first, and never edit a generated drawable:

    xvfb-run godot --path godot --rendering-driver opengl3 res://dev/icons.tscn -- --out <dir>
    python3 tools/ui/icons3d.py <dir>
    python3 tools/ui/svg2vd.py

`KitIconTest` renders every icon; `python3 tools/ui/icon_diff.py sheet.png` compares the vector
ones with the SVGs rendered by rsvg-convert.

## Screenshot tests

Goldens are in `app/src/test/screenshots/` (Roborazzi on Robolectric, no device):

    ./gradlew :app:recordRoborazziDebug     # after a deliberate change
    ./gradlew :app:verifyRoborazziDebug     # fails on any changed pixel

Plain `testDebugUnitTest`, which CI runs, renders the samples without comparing them.
