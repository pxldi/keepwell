---
name: Keepwell
description: A habit game where your days build a cel-shaded village in 3D and your army takes the lands around it.
colors:
  moss: "#b8d534"
  moss-dark: "#6f9a1d"
  on-moss: "#1a2405"
  cap-coral: "#ff7a59"
  ground: "#0e2b23"
  deep: "#081a15"
  air: "#1d4a3b"
  ink: "#e9f3d6"
  muted: "#9fbf9a"
  slate: "#5a7d74"
  label: "#e8d9b0"
  glass-tint: "#d8f3ee"
  grass: "#4c8a34"
  food: "#e8c860"
  timber: "#c8925a"
  stone: "#c4c8c0"
  lore: "#9cc8f0"
  iron: "#a8b4c0"
  relic: "#e88ad8"
  star: "#f0c840"
typography:
  headline:
    fontSize: "28sp"
    fontWeight: 800
    lineHeight: "32sp"
    letterSpacing: "-0.4sp"
  title-large:
    fontSize: "22sp"
    fontWeight: 800
    lineHeight: "26sp"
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
  label-small:
    fontSize: "12sp"
    fontWeight: 500
    lineHeight: "16sp"
rounded:
  card: "24dp"
  pill: "26dp"
  start-pill: "34dp"
  chip: "18dp"
spacing:
  gap: "8dp"
  stack: "10dp"
  edge: "16dp"
  inset: "24dp"
components:
  pill-solid:
    backgroundColor: "{colors.moss}"
    textColor: "{colors.on-moss}"
    typography: "{typography.title}"
    rounded: "{rounded.pill}"
    height: "52dp"
  pill-glass:
    backgroundColor: "pane"
    textColor: "{colors.ink}"
    typography: "{typography.title}"
    rounded: "{rounded.pill}"
    height: "52dp"
  card:
    backgroundColor: "pane"
    textColor: "{colors.ink}"
    typography: "{typography.title}"
    rounded: "{rounded.card}"
    padding: "18dp"
  start-pill:
    backgroundColor: "{colors.moss}"
    textColor: "{colors.on-moss}"
    typography: "{typography.label}"
    rounded: "{rounded.start-pill}"
    height: "68dp"
---

# Design System: Keepwell

## Overview

Keepwell is a small world first and an app second. Every main screen is a full-bleed 3D scene (the village, the parade ground, the battlefield) or a drawn map, and the controls float over it as frosted glass. The scene is rendered by an embedded Godot engine through an orthographic camera at a fixed isometric angle. The models are cel-shaded with dark ink outlines baked in, and buildings share one height scale whatever their footprint: each level stands taller than the last and only the highest reaches the cap of 1.6 tiles, so nothing hides the village behind it. [docs/ART.md](docs/ART.md) has the modelling rules.

The mood is a sunny strategy board seen from above: bright grass, warm roofs, small figures that move. The panes stay dark green and quiet so the world keeps the colour.

## Colors

### Interface
- **Moss #b8d534** is the one action colour. Only the screen's main action is a solid moss pill. It also marks a placement ghost that fits and a target you have taken.
- **Coral #ff7a59** is for warnings and danger: a cost you cannot pay, a blocked placement, an enemy target, a health bar.
- **Ground #0e2b23, Deep #081a15 and Air #1d4a3b** form the backdrop gradient and the scrims at the top and bottom of every scene.
- **Ink #e9f3d6** for text, **Muted #9fbf9a** for secondary text, **Label #e8d9b0** for small tags such as a troop's level or a target's level.

### Resources
Each resource has one colour and one glyph, used everywhere it appears (the resource bar, costs, spoils, habit cards): food #e8c860 with a wheat ear, timber #c8925a with a log, stone #c4c8c0 with a block, lore #9cc8f0 with an open book, iron #a8b4c0 with an ingot, relics #e88ad8 with a gem, work #b8d534 with a hammer.

### World
Grass #4c8a34 with a lighter checker, dirt paths, warm roofs (orange, red, blue by building). The shader raises saturation by 1.1 so flat faces read clearly; it does not invent colour.

## Typography

The system sans with heavy weights. Headlines (28sp, ExtraBold) name the screen. Titles (17sp, Bold) name cards. Body text (14sp) explains, in one or two short sentences. Numbers in the resource bar and costs use the small label size next to their glyph.

## Layout

- A screen has three layers: the world, the scrims, the glass.
- The header sits top-left: the screen name and one line of status ("Hearth 3 · Ember" and the date, "13 ready · 13 of 13 space used").
- Actions sit at the bottom, within thumb reach, above the navigation bar. On the village: Build and Defend, the habit cards, then the start pill.
- Cards are full width with 16dp side margins and 10dp between them.

## Elevation & Depth

Depth comes from the world and the glass, not from shadows on controls. Panes blur and tint what is behind them (Haze); the world is the only blur source. The 3D scene has one sun from the upper left so the two visible walls of every building differ in shade.

## Shapes

Fully rounded pills for actions, 24dp corners for cards and sheets, 18dp for troop chips in battle. In the world, footprints are square frames of thin bars on the ground.

## Components

### Start Pill (signature)
The moss pill at the bottom of the village: "Start: <next step>" with "just 2 minutes · +2 work for starting" below and a round play button. While the 2-minute timer runs it turns to glass and counts down.

### Habit Cards
Three glass cards in a row. Each shows the habit's name, a tick circle, what it brings in (glyph and amount) and, for a habit set to some days a week, its weekly count. A long press opens the editor.

### Resource Bar
A glass strip under the header with every resource's glyph and amount.

### Placement
Tapping a building in the Build sheet puts a ghost of it on the first free spot with a footprint frame: moss where it fits, coral where something is in the way. A tap on the ground moves it; the bar at the bottom confirms or cancels.

### Building Sites
A building under way stands in a timber scaffold (#c8925a) with a timber footprint frame. A new building rises from a fifth of its height to full height as the work goes on; an upgrade keeps its old model. A small dark chip over the site shows the time left and a moss progress bar. While a focus session runs the time is moss and carries "×5". The site's card shows the same bar, the time left now and with focus, and a Focus button.

### Battle
Full-screen scene with a top bar (target, share destroyed, time left, stars) and a bottom bar (troop chips with how many are left, Call them back or Leave, Speed). Hit bars, arrows and blows are drawn on an overlay. Before the first drop, the zones where you may not deploy show as soft circles around enemy buildings. The result card shows stars, what was brought home and which troops were spent.

### Campaign Map
A drawn map: grass with darker patches, a river, pines, grey hills, dashed roads to places not yet open. Markers are round: moss with a flag for taken places, coral with crossed blades for open ones, grey under fog for the rest. The card below names the selected place, what holds it, its spoils and tribute, and the Attack button.

### Army
A parade ground at the top with every troop in camp standing in ranks. Below, a card per troop with its level, stats, cost and Train button, and a forge row once a forge exists.

### Sheets
Build, the building card and the editor are glass sheets that slide up over the navigation bar.

### Launcher Icon
The level 3 hearth, rendered in Blender from the game's own model at the game's camera angle, at a quarter size and scaled up without smoothing. The background is a radial gradient from #1a4436 to Deep. The monochrome layer is the hall's silhouette.

## Do's and Don'ts

### Do:
- Keep the world visible on every main screen.
- Show a cost as glyphs and numbers, coral where the store is short.
- Say why something is blocked in one short line ("Build a workshop first").
- Keep one solid moss action per screen.

### Don't:
- Don't put gems, speed-ups for sale or anything that pressures the owner to come back at a set hour. Build times are shown, but no notification calls the owner back when a building is ready.
- Don't destroy the village: a defence repairs everything, win or lose. Troops sent into an attack are spent, as in other base builders; the home village never loses anything.
- Don't use flags or emblems tied to real armies or movements on banners and markers.
- Don't add opaque cards over the world when a glass pane will do.

### Gaps (planned, not built)
- Modelled assets and walk and attack animations ([PLAN.md](PLAN.md), art pass).
- A bundled display font.
