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
  stake-top: "6dp"
  stake-foot: "2dp"
  row: "10dp"
  chip: "24dp"
  pill-md: "26dp"
  pill-lg: "34dp"
spacing:
  gap-sm: "8dp"
  gap-stake: "10dp"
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
    backgroundColor: "{colors.ground}"
    textColor: "{colors.ink}"
    typography: "{typography.label}"
    rounded: "{rounded.pill-lg}"
    height: "68dp"
    padding: "0 10dp 0 24dp"
  stake-daily:
    backgroundColor: "{colors.stake-label}"
    textColor: "{colors.on-label}"
    typography: "{typography.title}"
    rounded: "{rounded.stake-top}"
    width: "104dp"
    height: "88dp"
    padding: "10dp"
  stake-weekly:
    backgroundColor: "{colors.moss}"
    textColor: "{colors.on-moss}"
    typography: "{typography.title}"
    rounded: "{rounded.stake-top}"
    width: "104dp"
    height: "88dp"
    padding: "10dp"
  stake-task:
    backgroundColor: "{colors.peat}"
    textColor: "{colors.stake-label}"
    typography: "{typography.title}"
    rounded: "{rounded.stake-top}"
    width: "104dp"
    height: "88dp"
    padding: "10dp"
  stake-done:
    backgroundColor: "{colors.slate}"
    textColor: "{colors.ink}"
    typography: "{typography.title}"
    rounded: "{rounded.stake-top}"
    width: "104dp"
    height: "88dp"
    padding: "10dp"
  dew-chip:
    backgroundColor: "rgba(207, 238, 249, 0.13)"
    textColor: "{colors.dew}"
    typography: "{typography.label}"
    rounded: "{rounded.chip}"
    padding: "8dp 8dp 8dp 12dp"
  duration-chip:
    backgroundColor: "{colors.ground}"
    textColor: "{colors.ink}"
    typography: "{typography.title-small}"
    rounded: "{rounded.pill-md}"
    height: "52dp"
  duration-chip-selected:
    backgroundColor: "{colors.slate}"
    textColor: "{colors.ink}"
    typography: "{typography.title-small}"
    rounded: "{rounded.pill-md}"
    height: "52dp"
  vessel-tag-open:
    backgroundColor: "{colors.stake-label}"
    textColor: "{colors.on-label}"
    typography: "{typography.title}"
    rounded: "{rounded.stake-top}"
    padding: "12dp"
  vessel-tag-locked:
    backgroundColor: "{colors.ground}"
    textColor: "{colors.ink}"
    typography: "{typography.title}"
    rounded: "{rounded.stake-top}"
    padding: "12dp"
  nav-bar:
    backgroundColor: "{colors.deep}"
    textColor: "{colors.muted}"
    typography: "{typography.label-nav}"
  nav-item-selected:
    textColor: "{colors.moss}"
  snackbar:
    backgroundColor: "{colors.air}"
    textColor: "{colors.ink}"
  sheet:
    backgroundColor: "{colors.ground}"
    textColor: "{colors.ink}"
---

# Design System: Wardian

## Overview

**Creative North Star: "The Weather Inside the Glass"**

Wardian is a dark Android app built from the materials of a sealed terrarium. The ground is bottle-glass green. The action colour is the moss growing inside. Habits sit on plant-stake labels, the currency is dew, and an unstarted day is fog on the glass. Every UI colour in `Glass` (Theme.kt) names a material from inside the vessel.

The screen has one subject: a 3D vessel rendered with SceneView and Filament. The flat Compose layer frames it with a header above and a row of stakes and one wide pill below. Density is low. A screen carries one headline, one 3D scene, one row of objects and at most one filled primary control.

Interaction is physical. The owner wipes fog off the jar to start the timer, rubs peat off a new item to reveal it, and watches stakes sink into the soil when a habit is done. Motion uses springs with low damping and slow fades.

**Key Characteristics:**
- Dark only. The ground is a radial gradient from Air through Ground to Deep.
- A 3D vessel fills the space between header and controls on the Jar and Focus screens.
- Flat-shaded low-poly models with one smooth, almost clear glass shell.
- Each component is drawn as a terrarium object: a stake, a dew counter, fog, mud.
- Custom drawn line icons in one 2-unit stroke on a 24-unit grid.

## Colors

The palette is a closed set of terrarium materials on a near-black green ground.

### Primary
- **Moss Chartreuse** (moss): the filled primary control on every screen (Start pill, Close the lid, Plant it, the shop plus), the selected nav item and indicator (16% alpha), the weekly-habit stake, and the living moss mound in the 3D jar.
- **Deep Moss** (moss-dark): the shaded moss layer in the 3D models and Material's primary container.
- **Moss Ink** (on-moss): text and icons on Moss. The Start pill's play button inverts it, an on-moss disc carrying a Moss triangle.

### Secondary
- **Dew Blue** (dew): in Compose text and glyphs it marks dew: the counter, the drop glyph, shop prices. In the world it is also water and glass: the crystal model, the launcher icon's frame and glass, and the fallback shop swatch.

### Tertiary
- **Mushroom Coral** (cap-coral): the mushroom cap model and its shop swatch. Material's error role maps to it.

### Neutral
- **Ground** (ground): the main panel colour. The shop sheet, the running Start pill, unselected duration chips, locked vessel tags. It also draws the highlight stroke inside the dew drop glyph.
- **Deep** (deep): the darkest layer. Scaffold, nav bar, Material background and surface. At 90% alpha it is the scrim behind the rub-to-clean overlay.
- **Air** (air): the lit centre of the background gradient and the snackbar.
- **Ink** (ink): headlines and primary text on the dark ground.
- **Muted Sage** (muted): dates, subtitles, unselected nav items, locked and unaffordable shop rows.
- **Slate** (slate): the done state of a stake and the selected duration chip.
- **Stake Label** (stake-label): the parchment face of a daily-habit stake and an open vessel tag. Also the text colour on a task stake.
- **Label Ink** (on-label): text on Stake Label.

### Soil and vessel materials
- **Peat** (peat), **Clay** (clay), **Loam** (stratum-loam), **Umber** (stratum-umber), **Dark Stratum** (stratum-dark): the five soil strata in the jar model, the mud on the rub-to-clean overlay, and the soil on the launcher icon. Peat is also the task stake.
- **Cork** (cork): the jar lid in 3D. No 2D component uses it yet.
- **Fern** (fern): the fern model and its shop swatch.
- **Glass Tint** (glass-tint): the 3D glass material at 18% alpha on the jar, 14% on the carboy and tank, 22% on the tubes.
- **Fog** (fog): condensation on the jar, drawn at 50% to 78% alpha.

### Named Rules
**The Material Palette Rule.** `Glass` in Theme.kt holds 15 named materials, and the 3D models take their colours from `make_models.py`. A new UI colour gets a material name in `Glass` before a screen uses it.

**The Dew Means Currency Rule.** In Compose text and glyphs, Dew Blue marks a dew balance or price. Prices the owner cannot afford drop to Muted Sage.

**The Coral Rarity Rule.** Coral appears on mushrooms and on error states only.

## Typography

**Display Font:** none bundled. Theme.kt sets no `fontFamily`, so every role uses the device default (Roboto on stock Android).
**Body Font:** the same device default.

**Character:** a heavy, tightly tracked sans for headlines (ExtraBold, negative tracking) over a plain regular body. Bricolage Grotesque is the planned face (PLAN.md section 3). It is not in `res/font` and no code loads it. The type scale in the frontmatter is the one the planned face will inherit.

### Hierarchy
- **Display** (display): the running focus timer, centred under the jar.
- **Headline** (headline): one per screen. "Fog's still on", "Focus", "Glasshouse", "Plant something", "Something's in the mud".
- **Title** (title): stake titles, vessel tags, shop item names and prices, the Leave early text button.
- **Title Small** (title-small): the fog hint "Wipe the glass to start" and duration chip labels.
- **Body** (body): the date, subtitles under headlines, the Start pill's second line.
- **Body Small** (body-small): stake meta lines ("or just 1 page", "1 of 3 this week") and vessel tag meta.
- **Label** (label): the Start pill's first line, the Plant it and Close the lid buttons, the dew count.
- **Label Nav** (label-nav): navigation bar labels.

### Named Rules
**The One Headline Rule.** Each screen and each overlay sets exactly one Headline in Ink. On Focus, Glasshouse, the shop and the rub-to-clean overlay, supporting text sits below it in Body, Muted Sage.

**The Heavy Action Rule.** Text inside a Moss pill uses Label (ExtraBold, 18sp). A second line in the same pill uses Body at 80% alpha.

## Layout

The app is a single portrait column inside a Material Scaffold with edge-to-edge drawing.

- **Header:** start inset 24dp (inset), end inset 16dp, top 12dp. Headline and subtitle left-aligned. The dew chip sits at the right on the Jar screen, aligned to the header's bottom.
- **Scene:** the 3D scene takes all remaining height (`weight(1f)`). Overlays (fog, hint text, timer) are drawn in the same box.
- **Object row:** stakes and vessel tags run edge to edge with 16dp side padding (edge). Stakes are 104dp wide with 10dp gaps and scroll sideways. Vessel tags and duration chips split the width equally with 8dp gaps.
- **Primary control:** a full-width pill at the bottom with 16dp side padding, 16dp above it (section) and 12dp below it (stack).
- **Modal overlays:** the shop is a Material bottom sheet with 20dp side padding. The rub-to-clean overlay is centred on a 300dp circle and covers the navigation bar until the item is planted.

### Named Rules
**The Thumb Row Rule.** The stake row, the Start pill and the nav bar sit in the bottom third. The dew chip is the only daily control above the vessel.

## Elevation & Depth

Depth comes from the 3D scene and from tonal layering. Compose surfaces are flat.

- The background is a radial gradient (Air, Ground, Deep; radius 1500px) that lights the centre behind the jar. The 3D view renders to a transparent texture surface so the gradient shows through the glass.
- The nav bar has tonal elevation 0 and sits on Deep.
- Stakes carry the only shadow the code sets: Material elevation 6dp under the stake shape, so they read as objects standing in front of the ground.
- In 3D, the vessel shell is smooth-shaded glass with roughness 0.05 and alpha blending. Everything inside is flat-shaded and matte (roughness 0.8 to 1.0).
- Placed items scale with growth: seed 0.45, sprout 0.7, grown 1.0, flowering 1.15.

### Named Rules
**The Flat Panel Rule.** Sheets, chips, pills and tags carry no shadow. Only objects that stand in the soil (stakes) cast one.

**The Clear Glass Rule.** Vessel glass stays between 14% and 22% alpha. The soil, moss and companion inside must read through it.

## Shapes

- **Stakes** have a 6dp top radius and a 2dp foot radius, with a 16dp by 22dp triangular point below, drawn in the stake colour. Vessel tags use the same 6/2 corners without the point.
- **Pills and chips** are fully round: the radius is always half the height (68dp pill at 34dp, 64dp Plant it at 32dp, 52dp duration chip at 26dp, dew chip at 24dp).
- **Circles** hold single glyphs: the 48dp play disc in the Start pill, the 32dp plus in the dew chip, the 300dp rub-to-clean window, the 12dp shop swatches.
- **Rows** in the shop sheet clip to a 10dp radius for the touch ripple.
- **Glyphs** are drawn on a Canvas in a 2-unit round-cap stroke on a 24-unit grid: Jar, Focus, Glasshouse, Drop, Plus (2.4 units), Play (filled).
- **3D models** are low-poly. The jar shell and strata are lathed at 40 segments, the lid at 18, the mushroom at 10 to 14, the log at 9. Stones and moss tufts are jittered blobs. Fern fronds are drooping leaf strips.

## Components

### Start Pill (signature)
The one primary action on the Jar screen: start the smallest next step for two minutes.
- **Shape:** 68dp tall, full width less 16dp each side, fully round.
- **Idle:** Moss fill. Line one "Start: <step>" in Label; line two "just 2 minutes · <task>" in Body at 80%. A 48dp on-moss disc on the right holds a Moss play glyph.
- **Running:** Ground fill, Ink text. Line two counts down ("1:42 left · tap when the step is done"). The disc turns Moss with an on-moss plus glyph; tapping marks the step done.
- **Empty:** "Nothing waiting" and "Add a task to start small"; the pill is disabled.
- The Focus screen's "Close the lid · 25 min" and the overlay's "Plant it" (64dp) use the same Moss pill with a centred Label.

### Plant Stakes (signature)
Habits and the now-task as labels pushed into the moss.
- **Shape:** 104dp by 88dp face, 10dp padding, plus the triangular point. Title (max 2 lines) at the top, meta line (Body Small, 78% alpha) at the bottom.
- **Variants:** daily habit on Stake Label; times-per-week habit on Moss; the now-task on Peat with Stake Label text and "task · 0 of 3 steps".
- **Done:** the stake turns Slate, its meta reads "done today", and it sinks 16dp on a spring (damping 0.5, medium-low stiffness). Ticking fires a Confirm haptic.

### Dew Chip
The currency counter and the shop entry point, top right of the Jar header.
- Dew at 13% alpha fill, 24dp radius. A 20dp drop glyph, the count in Label, then a 32dp Moss circle with an on-moss plus.
- When the balance changes the count tweens over 900ms and the drop bumps to 118% on a spring (damping 0.4).

### Fog
Condensation drawn over the jar on the Jar and Focus screens. It is the "not started" state and the focus timer.
- A vertical gradient of Fog clipped to the jar's silhouette at the home camera position, with white droplets at 70% alpha. The sides fade to about a third so the glass reads as curved.
- **Jar screen:** full density while the day is unstarted. A finger drag clears a round stroke 13% of the width wide. A wipe of 0.9 widths starts the two-minute timer. The rest fades out over 1400ms.
- **Focus screen:** non-interactive. Density rises with session progress up to 95%.
- The hint "Wipe the glass to start" sits 40dp above centre in Title Small, Ground at 75%.

### Rub-to-Clean Overlay
A new item arrives caked in mud and the owner rubs it clean.
- Deep scrim at 90%, a Headline ("Something's in the mud"), a Body subtitle, and a 300dp circular window over a 3D view of the item.
- The mud is 70 soil-coloured blobs and 120 specks. Rubbing clears an 18 by 18 grid, drops falling crumbs, and ticks a haptic every 4% cleared. At 62% the mud fades over 650ms, a Confirm haptic fires, and the item turns once over 1600ms.
- The Moss "Plant it" pill fades and scales in from 85%. The overlay swallows every touch behind it.

### Duration Chips
Three equal chips on the Focus screen, one per session length in minutes. 52dp tall, fully round. Ground when idle, Slate when selected, Ink text in Title Small. They act as radio buttons.

### Vessel Tags
One tag per vessel under the Glasshouse scene. Open vessels use Stake Label with Label Ink text ("Jar · open"). Locked vessels use Ground with Ink title and Muted meta ("Carboy · 600 dew") and are disabled.

### Navigation
Material 3 NavigationBar on Deep with three items: Jar, Focus, Glasshouse. Icons are the drawn glyphs at 24dp. Selected: Moss icon and label, Moss indicator at 16% alpha. Unselected: Muted Sage. Tabs crossfade (350ms in, 250ms out). Back returns to Jar.

### Snackbar and Sheet
The snackbar uses Air with Ink text. The shop is a Material modal bottom sheet on Ground, fully expanded, with a Headline, a Muted subtitle and rows of swatch, name and dew price.

### 3D Vessel
- The jar has a cork lid, five soil strata, a moss mound rising 0.09 units towards the centre, and the isopod companion. Placed items stand on the moss surface.
- Camera home position (0, 1.05, 2.35) looking at (0, 0.62, 0). The owner orbits it with a finger once the fog is gone. Rendering runs on demand.
- Placed items drop in on a spring (damping 0.45, low stiffness). The isopod wanders every 3.5 to 7 seconds and curls when the owner leaves a focus session early.
- The Glasshouse shows jar, carboy and tank joined by glass tubes, camera at (0.2, 1.6, 3.9).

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
- **Don't** put shadows on sheets, chips or pills.
- **Don't** stack generic rounded cards for habits. Draw each habit as a stake.
- **Don't** put a label or date line above a headline on new screens.
- **Don't** use emoji or Unicode symbols as icons.

### Gaps (planned, not built)
- Bricolage Grotesque is planned and not bundled. Every role renders in the device sans today.
- The cork band for headers does not exist. Cork appears only on the 3D lid.
- No reduced-motion fallback is coded. The springs, fades and the 1600ms item turn have no crossfade or instant alternative.
- Droplets running down the glass, the dew drop flying from a stake to the counter, and the light "daylight greenhouse" scheme are not built.
- Only the jar is alive. The carboy and tank are shown but locked.
