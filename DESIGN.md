---
name: Wardian
description: A habit game where your habits are the weather inside glass vessels you keep alive.
colors:
  moss: "#b8d534"
  moss-dark: "#6f9a1d"
  on-moss: "#1a2405"
  dew: "#cfeef9"
  cap-coral: "#ff7a59"
  ground: "#0e2b23"
  deep: "#081a15"
  air: "#1d4a3b"
  ink: "#e9f3d6"
  muted: "#9fbf9a"
  slate: "#5a7d74"
  stake-label: "#e8d9b0"
  on-label: "#3b2a18"
  peat: "#4a2e1c"
  clay: "#8a5a33"
  stratum-loam: "#6b4126"
  stratum-umber: "#3b2416"
  stratum-dark: "#2a1a10"
  cork: "#b98a55"
  fern: "#4f8f2f"
  glass-tint: "#d8f3ee"
  pane-tint: "rgba(8, 26, 21, 0.45)"
  fog: "#e8f6f2"
typography:
  display:
    fontSize: "40sp"
    fontWeight: 800
    lineHeight: "44sp"
    letterSpacing: "-0.5sp"
  headline:
    fontSize: "28sp"
    fontWeight: 800
    lineHeight: "32sp"
    letterSpacing: "-0.4sp"
  title:
    fontSize: "17sp"
    fontWeight: 700
    lineHeight: "21sp"
  title-small:
    fontSize: "15sp"
    fontWeight: 600
    lineHeight: "18sp"
  body:
    fontSize: "14sp"
    fontWeight: 400
    lineHeight: "19sp"
  body-small:
    fontSize: "12sp"
    fontWeight: 400
    lineHeight: "15sp"
  label:
    fontSize: "18sp"
    fontWeight: 800
    lineHeight: "22sp"
  label-nav:
    fontSize: "12sp"
    fontWeight: 500
    lineHeight: "16sp"
rounded:
  tag: "20dp"
  vessel-tag: "18dp"
  toast: "18dp"
  row: "10dp"
  chip: "24dp"
  pill-md: "26dp"
  pill-lg: "34dp"
spacing:
  gap-sm: "8dp"
  gap-stake: "8dp"
  stack: "12dp"
  edge: "16dp"
  section: "16dp"
  inset: "24dp"
components:
  start-pill:
    backgroundColor: "{colors.moss}"
    textColor: "{colors.on-moss}"
    typography: "{typography.label}"
    rounded: "{rounded.pill-lg}"
    height: "68dp"
    padding: "0 10dp 0 24dp"
  start-pill-running:
    backgroundColor: "{colors.pane-tint}"
    textColor: "{colors.ink}"
    typography: "{typography.label}"
    rounded: "{rounded.pill-lg}"
    height: "68dp"
    padding: "0 10dp 0 24dp"
  stake:
    backgroundColor: "{colors.pane-tint}"
    textColor: "{colors.ink}"
    typography: "{typography.title}"
    rounded: "{rounded.tag}"
    width: "116dp"
    height: "92dp"
    padding: "12dp 10dp 12dp 14dp"
  stake-done:
    backgroundColor: "{colors.pane-tint}"
    textColor: "{colors.ink}"
    typography: "{typography.title}"
    rounded: "{rounded.tag}"
    width: "116dp"
    height: "92dp"
    padding: "12dp 10dp 12dp 14dp"
  stake-new:
    backgroundColor: "{colors.pane-tint}"
    textColor: "{colors.ink}"
    typography: "{typography.body-small}"
    rounded: "{rounded.tag}"
    width: "64dp"
    height: "92dp"
  dew-chip:
    backgroundColor: "{colors.pane-tint}"
    textColor: "{colors.dew}"
    typography: "{typography.label}"
    rounded: "{rounded.chip}"
    padding: "6dp 6dp 6dp 14dp"
  duration-chip:
    backgroundColor: "{colors.pane-tint}"
    textColor: "{colors.ink}"
    typography: "{typography.title-small}"
    rounded: "{rounded.pill-md}"
    height: "52dp"
  duration-chip-selected:
    backgroundColor: "rgba(90, 125, 116, 0.70)"
    textColor: "{colors.ink}"
    typography: "{typography.title-small}"
    rounded: "{rounded.pill-md}"
    height: "52dp"
  vessel-tag-open:
    backgroundColor: "{colors.pane-tint}"
    textColor: "{colors.ink}"
    typography: "{typography.title}"
    rounded: "{rounded.vessel-tag}"
    padding: "12dp"
  vessel-tag-locked:
    backgroundColor: "{colors.pane-tint}"
    textColor: "{colors.ink}"
    typography: "{typography.title}"
    rounded: "{rounded.vessel-tag}"
    padding: "12dp"
  nav-bar:
    backgroundColor: "rgba(8, 26, 21, 0.60)"
    textColor: "{colors.muted}"
    typography: "{typography.label-nav}"
  nav-item-selected:
    textColor: "{colors.moss}"
  snackbar:
    backgroundColor: "{colors.pane-tint}"
    textColor: "{colors.ink}"
    rounded: "{rounded.toast}"
  sheet:
    backgroundColor: "rgba(8, 26, 21, 0.55)"
    textColor: "{colors.ink}"
    rounded: "28dp 28dp 0 0"
---

# Design System: Wardian

## Overview

**Creative North Star: "The Weather Inside the Glass"**

Wardian is a dark Android app built from the materials of a sealed terrarium. The ground is bottle-glass green. The action colour is the moss growing inside. Habits sit on glass tags standing in the soil, the currency is dew, and an unstarted day is fog on the glass. Every UI colour in `Glass` (Theme.kt) names a material from inside the vessel.

The screen has one subject: a 3D vessel rendered with SceneView and Filament. On the Jar screen it fills the whole window, and the controls float over it as panes of the vessel's own glass: a header above, a row of tags and one wide pill below. Density is low. A screen carries one headline, one 3D scene, one row of objects and at most one filled primary control.

Interaction is physical. The owner wipes fog off the jar to start the timer, rubs peat off a new item to reveal it, and watches stakes sink into the soil when a habit is done. Motion uses springs with low damping and slow fades.

**Key Characteristics:**
- Dark only. The ground is a radial gradient from Air through Ground to Deep.
- The 3D scene runs full bleed behind the controls on every tab.
- Controls are Pane glass: frosted, refracting glass with a light rim.
- Flat-shaded low-poly models with one smooth, almost clear glass shell, drawn as pixel art.
- Each component is drawn as a terrarium object: a glass tag, a dew counter, fog, mud.
- Custom drawn line icons in one 2-unit stroke on a 24-unit grid.

## Colors

The palette is a closed set of terrarium materials on a near-black green ground.

### Primary
- **Moss Chartreuse** (moss): the filled primary control on every screen (Start pill, Close the lid, Plant it, the shop plus), the selected nav item and indicator (16% alpha), the mark on a done tag, the now-task mark, and the living moss mound in the 3D jar.
- **Deep Moss** (moss-dark): the shaded moss layer in the 3D models and Material's primary container.
- **Moss Ink** (on-moss): text and icons on Moss. The Start pill's play button inverts it, an on-moss disc carrying a Moss triangle.

### Secondary
- **Dew Blue** (dew): in Compose text and glyphs it marks dew: the counter, the drop glyph, shop prices. In the world it is also water and glass: the crystal model, the launcher icon's frame and glass, and the fallback shop swatch.

### Tertiary
- **Mushroom Coral** (cap-coral): the mushroom cap model and its shop swatch. Material's error role maps to it.

### Neutral
- **Ground** (ground): the gradient's middle stop, Pane glass's fallback (at 94%) where the blur cannot run, and the fog hint text. It also draws the highlight stroke inside the dew drop glyph.
- **Deep** (deep): the darkest layer. Scaffold, nav bar, Material background and surface. At 90% alpha it is the scrim behind the rub-to-clean overlay.
- **Air** (air): the lit centre of the background gradient.
- **Ink** (ink): headlines and primary text on the dark ground.
- **Muted Sage** (muted): dates, subtitles, unselected nav items, locked and unaffordable shop rows.
- **Slate** (slate): the selected duration chip, at 70% over Pane glass.
- **Stake Label** (stake-label) and **Label Ink** (on-label): kept in `Glass` for the planned cork header band. No 2D component uses them since the glass pass.
- **Pane** (glass-tint in 2D): the vessel glass as a control material. Pane glass itself is tinted with Deep at 45% (pane-tint), so Muted text stays readable over the bright moss behind it; `Glass.Pane` is the faint fill of unselected chips inside the editor sheet.

### Soil and vessel materials
- **Peat** (peat), **Clay** (clay), **Loam** (stratum-loam), **Umber** (stratum-umber), **Dark Stratum** (stratum-dark): the five soil strata in the jar model, the mud on the rub-to-clean overlay, and the soil on the launcher icon.
- **Cork** (cork): the jar lid in 3D. No 2D component uses it yet.
- **Fern** (fern): the fern model and its shop swatch.
- **Glass Tint** (glass-tint): the 3D glass material at 18% alpha on the jar, 14% on the carboy and tank, 22% on the tubes.
- **Fog** (fog): condensation on the jar, drawn at 50% to 78% alpha.

### Named Rules
**The Material Palette Rule.** `Glass` in Theme.kt holds 16 named materials, and the 3D models take their colours from `make_models.py`. A new UI colour gets a material name in `Glass` before a screen uses it.

**The Dew Means Currency Rule.** In Compose text and glyphs, Dew Blue marks a dew balance or price. Prices the owner cannot afford drop to Muted Sage.

**The Coral Rarity Rule.** Coral appears on mushrooms, error states and the armed Delete in the editor only.

## Typography

**Display Font:** none bundled. Theme.kt sets no `fontFamily`, so every role uses the device default (Roboto on stock Android).
**Body Font:** the same device default.

**Character:** a heavy, tightly tracked sans for headlines (ExtraBold, negative tracking) over a plain regular body. Bricolage Grotesque is the planned face (PLAN.md section 3). It is not in `res/font` and no code loads it. The type scale in the frontmatter is the one the planned face will inherit.

### Hierarchy
- **Display** (display): the running focus timer, centred under the jar.
- **Headline** (headline): one per screen. "Fog's still on", "Focus", "Glasshouse", "Plant something", "Something's in the mud".
- **Title** (title): stake titles, vessel tags, shop item names and prices, the Leave early text button.
- **Title Small** (title-small): duration chip labels and editor field headings. The fog hint "Wipe the glass to start" uses Title.
- **Body** (body): the date, subtitles under headlines, the Start pill's second line.
- **Body Small** (body-small): stake meta lines ("or just 1 page", "1 of 3 this week") and vessel tag meta.
- **Label** (label): the Start pill's first line, the Plant it and Close the lid buttons, the dew count.
- **Label Nav** (label-nav): navigation bar labels.

### Named Rules
**The One Headline Rule.** Each screen and each overlay sets exactly one Headline in Ink. On Focus, Glasshouse, the shop and the rub-to-clean overlay, supporting text sits below it in Body, Muted Sage.

**The Heavy Action Rule.** Text inside a Moss pill uses Label (ExtraBold, 18sp). A second line in the same pill uses Body at 80% alpha.

## Layout

The app is a single portrait column inside a Material Scaffold with edge-to-edge drawing.

- **Header:** start inset 24dp (inset), end inset 16dp, top 14dp. The headline comes first; the date or subtitle sits under it in Body, Muted. The dew chip sits at the right on the Jar screen, aligned to the header's top.
- **Scene:** on the Jar screen the scene is a stage 1.3 times the window width, at the aspect Fog's outline was drawn for (411:488). Its base (68% of its height) sits 250dp above the nav bar, so the moss shows above the tags and the soil strata run behind them. Fog and the hint share the stage. Focus uses the same stage, so the jar stays put between the two tabs (`JarStage`, World.kt). The Glasshouse scene fills the window less 60dp at the top and 40dp above the nav bar.
- **Object row:** stakes and vessel tags run edge to edge with 16dp side padding (edge). Tags are 116dp wide with 8dp gaps and scroll sideways; the New tag at the end is 64dp. Vessel tags and duration chips split the width equally with 8dp gaps.
- **Primary control:** a full-width pill at the bottom with 16dp side padding and 14dp above and below it.
- **Modal overlays:** the shop and the editor are Glass sheets (GlassSheet.kt) with 20dp side padding, drawn over the nav bar. The rub-to-clean overlay is centred on a 300dp circle and covers the navigation bar until the item is planted.

### Named Rules
**The Thumb Row Rule.** The stake row, the Start pill and the nav bar sit in the bottom third. The dew chip is the only daily control above the vessel.

## Elevation & Depth

Depth comes from the 3D scene and from Pane glass layered over it.

- The background is a radial gradient (Air, Ground, Deep; radius 1500px) that lights the centre behind the jar. The 3D view renders to a transparent texture surface so the gradient shows through the glass.
- **Pane glass** (`Modifier.pane`, Pane.kt) uses Haze's Glass effect (`haze-glass`, style Regular, forced to its dark response). On Android 13+ it refracts and blurs the scene behind it and draws a specular rim and a thin outline; on 12 it blurs; on 10 and 11 it draws Ground at 94%. Each tab draws its gradient and scene in a `World` layer (World.kt), the only Haze source, and its controls in a Column above it, so every pane samples the scene.
- Tags pass their press to the glass, so the pane answers a touch.
- The nav bar is Pane glass tinted Deep at 60%. On the Jar screen the scene runs on under it.
- Nothing casts a drop shadow. Glass separates by its rim and outline.
- In 3D, the vessel shell is smooth-shaded glass with roughness 0.05 and alpha blending. Everything inside is flat-shaded and matte (roughness 0.8 to 1.0).
- Placed items scale with growth: seed 0.45, sprout 0.7, grown 1.0, flowering 1.15.

### Named Rules
**The Pane Glass Rule.** Every control that is not the primary action is Pane glass: the dew chip, tags, chips, the running Start pill, the snackbar and the nav bar. The primary action stays solid Moss so it is never mistaken for glass. Bottom sheets are glass too: Material's ModalBottomSheet opens its own window where the glass has nothing to sample, so Wardian draws its own sheet in the app's tree. Inside a sheet, chips are plain fills; glass inside glass would read as a hole.

**The Clear Glass Rule.** Vessel glass stays between 14% and 22% alpha. The soil, moss and companion inside must read through it.

## Shapes

- **Tags** have a 20dp radius. Vessel tags use 18dp and the snackbar 18dp.
- **Pills and chips** are fully round: the radius is always half the height (68dp pill at 34dp, 64dp Plant it at 32dp, 52dp duration chip at 26dp, dew chip at 24dp).
- **Circles** hold single glyphs: the 48dp play disc in the Start pill, the 36dp plus in the dew chip, the 22dp state mark on a tag, the 300dp rub-to-clean window, the 12dp shop swatches.
- **Rows** in the shop sheet clip to a 10dp radius for the touch ripple.
- **Glyphs** are drawn on a Canvas in a 2-unit round-cap stroke on a 24-unit grid: Jar, Focus, Glasshouse, Drop, Plus (2.4 units), Play (filled), Close (2.2 units), Check (2.4 units).
- **3D models** are low-poly. The jar shell and strata are lathed at 40 segments, the lid at 18, the mushroom at 10 to 14, the log at 9. Stones and moss tufts are jittered blobs. Fern fronds are drooping leaf strips.

## Components

### Start Pill (signature)
The one primary action on the Jar screen: start the smallest next step for two minutes.
- **Shape:** 68dp tall, full width less 16dp each side, fully round.
- **Idle:** Moss fill. Line one "Start: <step>" in Label; line two "just 2 minutes · <task>" in Body at 80%. A 48dp on-moss disc on the right holds a Moss play glyph.
- **Running:** Pane glass, Ink text, Muted second line counting down ("1:42 left · tap when the step is done"). The disc turns Moss with an on-moss check; tapping marks the step done.
- **Empty:** Pane glass, "Nothing waiting" and "Add a task and start small", a Moss disc with a plus. Tapping opens the editor on a new task.
- The Focus screen's "Close the lid · 25 min" and the overlay's "Plant it" (64dp) use the same Moss pill with a centred Label.

### Glass Tags (signature)
Habits and open tasks as glass tags standing in the jar's soil, plus a New tag at the end.
- **Shape:** 116dp by 92dp Pane glass, 20dp radius. Title (Title, Ink, max 2 lines) top left, a 22dp state mark top right, the meta line (Body Small, Muted) at the bottom.
- **Marks:** an open habit has an empty ring (Muted at 55%). A done habit has a Moss disc with an on-moss check. The now-task has a Moss ring with a Moss play glyph. Other open tasks have no mark, sit at 70% opacity and read "tap to do first".
- **Done:** the mark fills Moss with a check, the meta reads "done today", and the tag sinks 8dp on a spring (damping 0.5, medium-low stiffness). Ticking fires a Confirm haptic. A tap on a done tag does nothing; its label says "<habit> is done today".
- **Tap:** checks a habit, starts the now-task, or moves another task to the front. **Long press:** opens the editor sheet on that habit or task, with a LongPress haptic.
- **New:** a 64dp tag with a Plus glyph and "New". It opens the editor sheet on a new habit; a switch at the top turns it into a task.

### Dew Chip
The currency counter and the shop entry point, top right of the Jar header.
- A fully round Pane. A 20dp drop glyph, the count in Label, then a 36dp Moss circle with an on-moss plus.
- When the balance changes the count tweens over 900ms and the drop bumps to 118% on a spring (damping 0.4).

### Fog
Condensation drawn over the jar on the Jar and Focus screens. It is the "not started" state and the focus timer.
- A vertical gradient of Fog clipped to the jar's silhouette at the home camera position, with white droplets at 70% alpha. The sides fade to about a third so the glass reads as curved.
- **Jar screen:** full density while the day is unstarted. A finger drag clears a round stroke 13% of the width wide. A wipe of 0.9 widths starts the two-minute timer. The rest fades out over 1400ms.
- **Focus screen:** non-interactive. Density rises with session progress up to 95%.
- The hint "Wipe the glass to start" sits 12% of the stage height above its centre, in Title, Ground at 80%.

### Rub-to-Clean Overlay
A new item arrives caked in mud and the owner rubs it clean.
- The whole window frosts over: one Pane tinted Deep at 62%. Then a Headline ("Something's in the mud"), a Body subtitle, and a 300dp circular window over a 3D view of the item.
- The mud is 70 soil-coloured blobs and 120 specks. Rubbing clears an 18 by 18 grid, drops falling crumbs, and ticks a haptic every 4% cleared. At 62% the mud fades over 650ms, a Confirm haptic fires, and the item turns once over 1600ms.
- The Moss "Plant it" pill fades and scales in from 85%. The overlay swallows every touch behind it.

### Cocoon Hatch
A cocoon owed for seven active days, opened from the "A cocoon is waiting" pill above the stakes. The pill is Pane glass with 26dp corners, the Cocoon glyph in Label, and appears once the fog is wiped.
- The same frosted window and 300dp circle as Rub-to-Clean. The 3D view is pixelated like the jar.
- Holding the cocoon shakes it, with a tick every 260ms. Rubbing warms it: four widths of finger travel take it from cold to splitting, with a tick every 5%. The circle shifts from bottle green to peat brown and a Coral glow spreads past its edge.
- At the split a Confirm haptic fires, the two halves swing apart and shrink, 22 silk flecks fly out, and the companion springs up and turns to a three-quarter view over 1800ms. The companion is saved at the split.
- Before the split a "Later" text button (and Back) closes it and keeps the cocoon. After it the Moss "Let it in" pill closes it. Screen readers get a "Warm the cocoon" action that warms it a third of the way.

### Duration Chips
Three equal chips on the Focus screen, one per session length in minutes. 52dp tall, fully round Pane glass. Selected adds Slate at 70%, Ink text in Title Small. They act as radio buttons.

### Vessel Tags
One tag per vessel under the Glasshouse scene. Pane glass, 18dp radius, Ink title. The open vessel's meta ("Jar · open") is Moss. Locked vessels sit at 70% opacity, show their price in Muted ("Carboy · 600 dew") and are disabled.

### Navigation
Material 3 NavigationBar on Pane glass (Deep at 60%) with three items: Jar, Focus, Glasshouse. Icons are the drawn glyphs at 24dp. Selected: Moss icon and label, Moss indicator at 16% alpha. Unselected: Muted Sage. Tabs crossfade (350ms in, 250ms out). Back returns to Jar.

### Snackbar and Sheets
The snackbar is a Pane with an 18dp radius and Ink text in Body. It sits at the top, 76dp under the status bar, over the lid, so it never covers the tags or the Start pill. The shop is a Glass sheet, with a Headline, a Muted subtitle and rows of swatch, name and dew price.

### Editor Sheet
A Glass sheet for adding and editing habits and tasks. A Glass sheet is Pane glass tinted Deep at 55% with 28dp top corners, a drag handle, a Deep scrim at 45%; Back, a scrim tap or a drag down past 120dp closes it. A new item starts with a Habit or Task switch (radio chips, Slate at 80% when selected, Pane at 7% when not). Habits: name, "How often" (Daily or 1 to 6 times a week), and an optional smallest version. Tasks: name and steps; each step has a Close button, done steps show a check and are struck through, and "Add a step" appends one. Fields are outlined text fields with a Moss focus border and cursor. The Moss save pill fades to 40% while the draft is incomplete. Delete is a text button that needs a second tap and turns Coral to confirm.

### 3D Vessel
- The jar has a cork lid, five soil strata, a moss mound rising 0.09 units towards the centre, and the companions (up to eight shown). Placed items stand on the moss surface. A waiting cocoon stands on the top of the mound and twitches every 5 to 11 seconds.
- Camera home position (0, 1.05, 2.35) looking at (0, 0.62, 0). The owner orbits it with a finger once the fog is gone. Rendering runs on demand.
- Placed items drop in on a spring (damping 0.45, low stiffness). Each species has its own gait: the isopod wanders every 3.5 to 7 seconds, the snail takes short slow steps, the newt darts, and the firefly swarm drifts 0.3 units above the moss. When the owner leaves a focus session early they all curl up: the isopod into a ball, the snail into its shell, the newt flat, the swarm low.
- Companion colours come as separate GLBs (`isopod.glb`, `isopod_1.glb`, `isopod_2.glb`), generated by `tools/make_models.py`.
- The Glasshouse shows jar, carboy and tank joined by glass tubes, camera at (0.2, 1.6, 3.9).
- Every 3D scene and the fog pass through `Modifier.pixelated` (ui/Pixel.kt): an AGSL shader on the layer that gives each 3dp block the colour at its centre. On models, a solid block next to a see-through one drops to 70% of its own colour, which outlines every silhouette, and the grade lifts saturation 1.25 and contrast 1.08. The fog gets the blocks only. The Compose UI stays sharp.

### Launcher Icon
An adaptive icon. The foreground is a Blender render of a Victorian Wardian case seen isometrically: a pale frame with ridge finials, faint glass, a Moss fern rosette on a mound of moss, two coral caps and a stone, soil strata and a clay tray. `tools/icon/wardian_icon.py` builds and renders it from primitives; the PNGs sit in `mipmap-*/ic_launcher_foreground.png`. The background is a vector radial gradient from #1a4436 to Deep. The monochrome layer is the same render with soil, moss and mushrooms removed, so the frame and fern read in one colour. `docs/icon.png` is the composite for the README.

## Do's and Don'ts

### Do:
- **Do** take every new colour from a vessel material and add it to `Glass` before use.
- **Do** keep one Moss pill as the primary control of a screen, 68dp tall and fully round.
- **Do** draw new icons with the `Glyph` Canvas set: 2-unit round stroke, 24-unit grid.
- **Do** give tappable objects a physical response: a spring, a sink, a haptic.
- **Do** let the transparent 3D surface show the radial ground gradient through the glass.
- **Do** keep every new 3D model low-poly and flat-shaded, with roughness 0.8 or higher, except glass.

### Don't:
- **Don't** set Compose text or glyphs in Dew Blue unless they show dew.
- **Don't** use Coral outside mushrooms and error states.
- **Don't** put drop shadows on anything; glass separates by its rim.
- **Don't** make the primary Moss pill glass.
- **Don't** give habits coloured cards by type. Every habit and task is the same glass tag; state shows in its mark.
- **Don't** put a label or date line above a headline on new screens.
- **Don't** use emoji or Unicode symbols as icons.

### Gaps (planned, not built)
- Bricolage Grotesque is planned and not bundled. Every role renders in the device sans today.
- The cork band for headers does not exist. Cork appears only on the 3D lid.
- No reduced-motion fallback is coded. The springs, fades and the 1600ms item turn have no crossfade or instant alternative.
- Droplets running down the glass, the dew drop flying from a stake to the counter, and the light "daylight greenhouse" scheme are not built.
- Only the jar is alive. The carboy and tank are shown but locked.
