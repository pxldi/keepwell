# UI kit

The Compose kit for the painted look the owner approved: parchment sheets in bronze rims, wood
headers and tab bars, crimson and gold enamel buttons, a HUD of storage bars and corner tiles over
the village. The reference is the mockup set in `.impeccable/mocks/hand` (`screens.py`,
`campaign_ui.py`, `fantasy4.py`). One CSS px there is one dp here, at 390 dp wide.

Code: `app/src/main/java/app/keepwell/ui/kit/`. Every screen is built from it. It takes plain values
(strings, numbers, icons, callbacks), never game state, so a screen maps its state onto it.

## Screen rules

- A screen shows a storage chip only for a resource something on that screen costs or pays. The
  table below is the whole rule; in code it is `BarsOn` in `ui/Bars.kt`, and a new screen or sheet
  gets a line there. When a sheet opens over the village, the chips of the sheet on top show.
- Food and timber, which habits pay, are large chips with a thin storage line. Embers and iron
  are a small second row under them, with no line (`Hud` in `ui/Bars.kt`).
- Food, timber and embers show from the start: every building costs embers. Iron stays hidden
  until the store holds some or a price on the screen needs it, so a new owner meets it with the
  first raid or the forge. Its first showing gets a gold rim and a "New: iron" popover for five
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
| `Fast` | 150 | tab text, toggle knob, a panel leaving, a seal stamped |
| `Base` | 220 | rows arriving, tablets sliding between tabs, a tab's body swapping, the village foot bar |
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
- Taps: `Modifier.kwClickable` (or `kwPress` with a shared interaction source) sinks the thing to
  86 to 98 percent of its size, smaller things deeper. No ripples on painted parts.
- Lists: `Modifier.kwAppear` fades a row in and lifts it 10 dp. A sheet provides `AppearOrder`,
  so its rows come one after another. `ListRow`, `TapRow`, `BuildingCard`, `SectionLabel` and
  `EventTray` use it.
- Numbers and fills: `StorageChip` counts and fills; `LabeledProgressBar` and a busy
  `BuildingCard` fill from empty when they first show (`animatedFill`).
- Earning: inside a `FlightLayer` (the app root has one) a gain flies from the last tap to its
  storage chip, the number counts up as it lands and the icon bumps. A chip hidden while the
  owner earned counts up from its old value when it shows again. `Flights.bump("Food")` bumps a
  chip without a change in the store, and `Flights.spot("Food")` says where its icon is.
- Rewards (`KwCelebrate.kt`): a kept habit's seal stamps down, squashes and settles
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
| `KwTokens.kt` | `KwColors` (palette by material: bronze, ink, parchment, wood, enamel, wax, coin, glass), `KwFill` (bar fills per resource), `KwSpace`, `KwRadius` |
| `KwPaint.kt` | `Corners`, `Ring`, `BoxShadow`, `kwFrame` (CSS box-shadow lists: drop shadows, outer rings, fill, inset shadows), `CssRadial` (CSS radial gradients), `KwBrush`, `KwShadow` |
| `KwType.kt` | `KwFonts`, `KwTypography`, `KwTheme`, `Kw.type` |
| `KwMotion.kt` | `KwMotion` (durations, easing), `kwReducedMotion`, `kwClickable`, `kwPress`, `kwAppear`, `animatedFill` |
| `KwFlight.kt` | `FlightLayer`, `Flights`: resources flying to their bar or a `flightTarget`, with a sparkle on landing |
| `KwCelebrate.kt` | rewards: `rememberCheer`, `kwStamp`, `kwBurst`, `BurstAt`, `kwPop`, `countUp`, `kwGlow`, `KwRays`, `KwToast`, `FlameFlare`, `KwFanfare`, `rememberKwHaptics` (light, firm, reject), `CheerColors` |
| `KwIcon.kt` | The 49 icons, generated |

Type:

| Face | Use | Styles |
| --- | --- | --- |
| Grenze Gotisch | display titles | `hero` 58, `display` 38, `displaySmall` 34, `banner` 24 |
| Grenze | buttons, titles, numbers | `sheetTitle` 24, `titleLarge` 21, `title` 19, `titleSmall` 17, `button` 21, `buttonSmall` 16, `tile` 17, `amount` 16, `number` 15 |
| Alegreya SC | small-caps labels | `section` 14, `label` 13, `caption` 11 |
| Alegreya | running text | `bodyLarge` 15, `body` 14, `bodySmall` 13 |

The fonts come from Google Fonts through the downloadable fonts provider
(`KwFonts.Downloadable`, certificates in `res/values/kw_font_certs.xml`). Each family lists the
device serif after the download, so text stays serif until the font arrives, and on phones
without Play services. `KwTheme` defaults to `KwFonts.Fallback` (serif only); screens pass
`KwFonts.Downloadable`.

## Components

| Component | File | Notes |
| --- | --- | --- |
| `FramedPanel` | `KwSurfaces.kt` | parchment or wood card in a bronze rim |
| `ParchmentSheet` | `KwSurfaces.kt` | wood header, title, `CloseButton`, optional `leading` (`HeaderNote`, or `BackButton` on a pushed page with `closable = false`) and `bottomBar` |
| `SheetHeader` | `KwSurfaces.kt` | the oak header bar; `floating = true` gives it a bronze rim and rounded corners, for the Focus screen |
| `SheetTabs`, `SheetFoot` | `KwSurfaces.kt` | the wood bar at a sheet's foot, with tabs or with buttons; `SheetTab(label, note)` reads the label first, the note under it small and muted |
| `SectionLabel`, `Modifier.rowCard` | `KwSurfaces.kt` | centred small caps; the card rows sit on (plain, selected, live) |
| `KwButton` | `KwButtons.kt` | tones Crimson, Gold, Ember, Blue, Off (one role each, see DESIGN.md); sizes Small, Regular, Large; leading icon and trailing cost; `enabled = false` paints Off, shows `reason` as a caption line (not on Small) and refuses a tap with a shake and a blocked notice |
| `GhostButton` | `KwButtons.kt` | quiet text action such as Delete, Not now, End it, Leave early; pass `color = KwColors.InkMuted` on parchment |
| `CornerTile` | `KwButtons.kt` | Battle, Build, Army tiles with an optional pip or word tag ("Defend") |
| `StorageChip` | `KwHud.kt` | HUD storage chip, large with a storage line or small; a tap opens `StorePopover` (`ui/Look.kt`) |
| `KwPopover`, `NewResourceBanner` | `KwHud.kt` | parchment popover with a notch at `notchFromEnd` from its right edge, hung under a chip; the first-sight "New: iron" popover |
| `KwNotice`, `NoticeHost`, `Notices`, `ProvideNotices` | `KwNotice.kt` | one-line dark smoke notice (Info, Reward, Blocked) with amounts as icons; the host at the app root and the channel `KwButton` reaches through `LocalNotices` |
| `SmokeTablet` | `KwHud.kt` | dark smoke tablet for light running text over the village |
| `ProfileBadge`, `FlameMedallion`, `LevelCoin` | `KwHud.kt` | flame medallion, level coin, crimson name banner |
| `ResourceChip`, `Amount` | `KwHud.kt` | chip on dark glass; icon and amount inline, red when short |
| `EventTray` | `KwHud.kt` | collapsible tray under the profile; caller owns `expanded` |
| `WaxSeal`, `HabitRow`, `ListRow`, `RowText` | `KwRows.kt` | seal states Open, Kept, Missed, Now |
| `BuildingCard` | `KwRows.kt` | thumbnail card; states Ready, Busy (progress fill), Short, Locked |
| `LockBadge`, `StatTile`, `LabeledProgressBar` | `KwRows.kt` | |
| `KwToggle`, `KwStepper`, `StepButton` | `KwControls.kt` | |
| `SegmentedChoice`, `ChoiceCard` | `KwControls.kt` | |
| `StarRating` | `KwControls.kt` | optional raised middle star for results |
| `PlaceMarker` | `KwControls.kt` | campaign plaques: Taken, Again, Next |
| `FieldLabel`, `FieldWell` | `KwControls.kt` | editor labels and the input well |
| `CoachMark`, `StepDots` | `KwCoach.kt` | a tour step on oak: kicker, title, body, quiet actions and one ember action; dots for the steps |
| `CoachPointer`, `Modifier.coachTarget` | `KwCoach.kt` | ember ring and bobbing gold arrow at a control tagged by name; it takes no touches |

`KitSamples.kt` holds one sample per component. It feeds the `@Preview`s, the screenshot tests
and the contact sheet.

## Rules

- No emoji and no symbol characters in text. Arrows, crosses, plus and minus, play marks are
  drawn as vectors or taken from the icon set.
- Grenze Gotisch only for display titles. Never for anything a player has to read quickly.
- Every painted surface goes through `kwFrame`, so frames, rings and shadows stay consistent.

## Icons

`KwIcon` names every icon. Behind a name is either a vector drawable or a bitmap, and
`KwIcon.painter()` returns a Painter for both, so components never care which. `KwIconImage` also
takes any Painter.

- UI glyphs stay vector: close, back, forward, plus, info, settings, edit, lock, notify, day,
  focus, today. Their SVG sources are in `tools/ui/icons`.
- The four resources (food, timber, iron, embers) are flat vectors: bold silhouettes in two or
  three colours with a dark outline, drawn on a 24 unit grid so they read at 16 dp in cost rows.
- Other things in the world (items, units, buildings) are 3D renders. `tools/ui/icons3d.py`
  takes the 256 px PNGs (kept in `tools/ui/icons3d`), writes `kw_icon_<name>.webp` into the
  density buckets for a 48 dp base (192 px at xxxhdpi), and deletes the vector of that name.
- Buildings, the wall and the traps are rendered from the game's own models by
  `tools/ui/building_icons.py` (Blender), with the camera, sun and ink of the troop icons. Those
  renders are 512 px, and `icons3d.py` installs a render of 512 px or more for a 96 dp base,
  because the Build sheet draws them at about 96 dp.
- Any world icon without a render yet stays a vector converted from its SVG.

`tools/ui/svg2vd.py` converts the SVGs into `res/drawable/kw_icon_*.xml` and rewrites `KwIcon.kt`,
skipping names that have a WebP. It keeps linear and radial gradients (bounding-box units are
moved to viewport units), fill and stroke opacity, rotations and dashed strokes. Rerun both when
the art changes, bitmaps first, and never edit a generated drawable:

    python3 tools/ui/icons3d.py .impeccable/mocks/hand/icons3d
    python3 tools/ui/svg2vd.py .impeccable/mocks/hand/icons

`KitIconTest` renders every icon; `python3 tools/ui/icon_diff.py sheet.png` compares the vector
ones with the SVGs rendered by rsvg-convert.

## Screenshot tests

Goldens are in `app/src/test/screenshots/` (Roborazzi on Robolectric, no device):

    ./gradlew :app:recordRoborazziDebug     # after a deliberate change
    ./gradlew :app:verifyRoborazziDebug     # fails on any changed pixel

The goldens use the serif fallback, because Robolectric cannot reach the font provider. Plain
`testDebugUnitTest`, which CI runs, renders the samples without comparing them.
`python3 tools/ui/kit_sheet.py` builds a contact sheet of the goldens beside crops of the mockups.
