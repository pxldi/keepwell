# Wardian: plan

Wardian is an open-source Android habit game. Keeping habits, starting dreaded tasks and holding focus sessions earns **dew**. You spend dew on plants, stones and creatures and place them inside glass vessels. Over weeks the vessels multiply into a glasshouse, one vessel per area of life, joined by glass tubes.

GPL-3.0. No account, no ads, no tracking, no paywall. Releases go to GitHub Releases, installable with Obtainium. There is no store release for now.

## 1. What the market shows

| App | Rating (source) | Core loop | Top complaint |
|---|---|---|---|
| Monke – Habit Game (Android) | 3.0 from 132 reviews, 10K+ installs (Play, read 2026-12-04) | Habits and focus earn bananas, which buy decorations on islands; unlockable monke characters; editable world | Every feature needs a subscription ($9.99/month, $39.99/year or lifetime on iOS). An Android reviewer couldn't find the upgrade screen. |
| Monke (iOS) | 4.8, about 2K ratings (App Store) | Same, plus Live Activity, leagues, Discord guilds, hardcore focus with app blocking | Paywall right after install |
| Finch | about 4.9 (Play, per aggregators) | Self-care pet bird that grows with your goals | Premium upsell; "feels like feeding the app" (Slate) |
| Focus Friend | 4.4 Android, 4.3 iOS (Appbot, Sep 2025) | Bean knits while you focus, socks buy room decor; the bean is sad if you quit | Paid skins; some say it doesn't help |
| Forest | about 4.4 from 800K reviews (Play mirror) | Tree grows while you focus, dies if you leave | Bugs after updates, subscription pricing |
| Habitica | about 4.7 from 71K ratings (AppBrain) | RPG avatar; tasks deal damage and earn gold | Complex, no offline mode, sync errors. It is open source (GPL-3.0). |

I could not read live Play reviews for Finch, Forest or Habitica. Those ratings come from third-party mirrors.

Lessons:
1. People love the companion and the world. They hate paywalls and punishment, and the paid apps get 1-star reviews for both. A free GPL app that never takes away what you built has a clear position.
2. Forest's "your tree dies" and Monke's hardcore banana penalty work for some people and drive others away. Wardian uses a gentle cost instead: leaving focus early pays half, the companion curls up until you act again, and nothing is confiscated.
3. Monke treats starting as a side feature, but procrastination is a starting problem. Wardian pays for pressing "start" before any work is done.

## 2. Game design

### Core loop
```
habit / task step / focus minute ──► dew ──► shop ──► place in a vessel ──► it grows with active days
        ▲                                                                             │
        └──────────── a living glasshouse is the reason to come back ◄────────────────┘
```

### Earning (implemented in `core/Game.kt`, tested in `RulesTest.kt`)
| Action | Dew |
|---|---|
| Habit done | 10 + momentum (days kept in the last 14, capped at 10) |
| First habit after a missed day | +5 comeback bonus. The day after a miss pays the most. |
| Press "just 2 minutes" on a task | +3, before any work |
| Finish a task step | +5 |
| Focus session finished | 1 per minute, +20% |
| Focus session left early | half the minutes done; the companion curls up |

Momentum loses one point per miss and never resets to zero. Nothing ever lowers your balance except buying.

### Spending and growing
- **Shop:** plants, stones, mushrooms, moss, water features and props, gated by level (XP from habits and focus minutes).
- **Process states:** each placed thing grows from seed to sprout to grown to flowering with *active days*. Money can't buy growth.
- **Vessels:** a jar to start. You unlock bigger ones over time: carboy, tank, paludarium (water), greenhouse. Each vessel is tied to an area of life (body, mind, work, home), and the habits in that area water it.
- **Tubes:** glass tubes join vessels. Companions walk through them, so the glasshouse becomes a network you lay out.
- **Soil strata:** each week leaves a visible soil layer, coloured by how much you showed up. The side of the vessel is your history.
- **Companions:** you keep isopods, snails, a newt and a firefly swarm. A cocoon appears after every 7 active days and hatches into a random companion, weighted by rarity. Duplicates become colour variants, so nothing is wasted.

### Start-helpers (anti-procrastination)
- **Fogged glass:** every morning the vessel is fogged. To wipe it, you start: one finger stroke starts the 2-minute timer on your "now" task.
- **Now task:** one task at a time is pinned to the big button. The rest wait.
- **Split it:** a task is a list of steps, and the button always shows only the next one ("Open the tax letter", not "Do taxes").
- **Smallest version:** every habit can carry a version that still counts on a bad day ("1 page").
- Later: implementation intentions ("after coffee → stretch") as reminder anchors.

### Not in v1
App blocking and app limits. They need Accessibility or Usage Access permission, and they're the most fragile part of Monke. Leagues, social features and cloud sync are out too.

## 3. Visual identity

The name comes from the Wardian case. In 1829 Nathaniel Bagshaw Ward sealed a moth chrysalis in a glass jar of damp soil, and a fern sprouted and lived in it without care. Sealed glass cases built on his find carried living plants across oceans. The app icon is a Victorian Wardian case with a fern, modelled and rendered isometrically in Blender (`tools/icon/wardian_icon.py`). "Glasshouse" stays the name of the screen with every vessel.


The decision page compared four directions (Terrarium, Sticker Album, Habit Groove, Ink Keep). You chose the Terrarium, extended to 3D and many vessels. The direction contract is in `.impeccable/surfaces/app-src-main-java-app-wardian-ui.md`.

- **Ground:** bottle-glass green (#0e2b23 to #081a15), like looking through glass.
- **Action colour:** moss chartreuse #b8d534. It is the only button colour.
- **Currency:** dew blue #cfeef9.
- **Soil:** peat and clay browns (#2a1a10, #4a2e1c, #6b4126, #8a5a33).
- **Accent:** coral #ff7a59, used only on mushrooms and alerts.
- **Components from the world:** plant-stake labels for habits, a cork band for headers, condensation as the "not started" state. There are no generic cards.
- **Type:** Bricolage Grotesque (OFL), bundled, for display and UI. Roboto stays the fallback, sizes in sp, mapped to Material roles.
- **Material 3** handles structure (navigation bar, sheets, snackbars, Back) and is themed from these colours. Dark is the default because the use scene is mornings and evenings indoors. A light "daylight greenhouse" scheme comes later.

### Motion
The motion should feel slow, wet and weighty.
- The vessel turns with your finger and settles with a soft spring when you let go.
- Fog fades under your finger along the wipe path. Droplets form and run down the glass.
- A dew drop flies from the habit stake into the counter. The stake sinks into the soil when done.
- A placed item drops in, squashes a little and stands up. Growth steps use a scale-and-wobble.
- During focus the lid closes and condensation builds slowly. Leaving early curls the companion into a ball.
- Every animation has a reduced-motion fallback (crossfade or instant).

### Tactile moments
Small physical rituals that make the app satisfying, each with a haptic signature. The prototype has the first two and the cocoon hatch, plus the haptic on ticking a habit.
1. **Wipe the fog** to start the day's first step.
2. **Rub it clean:** a new item arrives caked in peat. Rubbing removes the mud with grit-like haptic ticks and falling crumbs. Past 62% the rest slides off with a confirm buzz, and the item turns once before you plant it.
3. **Push the stake in:** you hold a habit stake and it sinks into the soil with a soft thud.
4. **A dew drop flies** from the stake into the counter, and the counter wobbles when it lands.
5. **Tap the glass:** the isopod turns to look. If you tap twice, it curls up.
6. **Pop the cork** to start a focus session. Pressing it back in at the end makes a squeak-and-seal haptic.
7. **Cocoon hatch:** a cocoon shakes when held. Rubbing it warms it until it splits.
8. **Water with a tilt:** tilting the phone pours the week's dew. Droplets run along the glass and soak into the soil as a new stratum.
9. **Prune:** dragging a withered leaf off a plant snaps it with a crisp tick. The plant puffs up slightly afterwards.
10. **Tube connect:** you drag a tube between two vessels and it clicks into place. The first companion through it is a little celebration.

## 4. Tech stack

| Concern | Choice | Why |
|---|---|---|
| Language/UI | Kotlin, Jetpack Compose, Material 3 | Native, as asked |
| 3D | SceneView 4.x (Filament 1.77, gltfio) | Compose-native, small, renders on demand, glTF assets, glass via `KHR_materials_transmission` |
| Assets | glTF/GLB from Blender. In the prototype, a Python script (`tools/make_models.py`) generates them procedurally. | Original and GPL-clean |
| Fog | Compose Canvas overlay with a wipe mask. Later an AGSL `RuntimeShader` on API 33+ for droplets and refraction. | Cheap, works from API 29 |
| Data | One versioned JSON snapshot of the game state (kotlinx.serialization, AtomicFile); DataStore for settings later | Local-first. The state is one small aggregate that the pure rules already pass around, the format round-trips in JVM tests, and it needs no annotation processor. Room can follow when history needs queries. |
| Reminders | WorkManager + exact alarms for timed reminders | Survives reboots |
| Focus | Foreground service with an ongoing notification for the timer. Leaving the app is detected with lifecycle `ON_STOP`. | Android's counterpart to Monke's Live Activity |
| Widgets | Glance: today's stakes and the dew count | Later in v1 |
| DI | Manual (one `AppContainer`) | Small app, fewer moving parts |
| Tests | JUnit for rules; Compose UI tests and Roborazzi screenshots later | Rules are pure functions |
| Build/release | Gradle 9.6, AGP 9.3, GitHub Actions builds signed APKs, git-cliff release notes, Conventional Commits | Obtainium reads GitHub Releases |
| minSdk/target | 29 / 36 (compile 37) | Shader effects on 33+, fallbacks below |

Battery: the 3D view renders only while something moves (drag, spring, growth animation, focus fog) and is paused when off-screen. Only the focused vessel uses real refraction. The shelf uses a cheap glass material.

## 5. Roadmap

1. **Prototype (this folder):** one 3D vessel you can turn, fog wipe to start, habit stakes, buy and place, a focus session, and a shelf with three vessels and tubes. State is in memory only.
2. **Alpha:** persistence, habit/task editor, reminders, the focus foreground service, cocoon hatching, strata from real history, Bricolage bundled. First GitHub release with an Obtainium badge.
3. **Beta:** vessel unlocks and tube building, Glance widget, backup/export to a file, the light scheme, AGSL droplets, a model pass in Blender.
4. **Later:** more biomes (paludarium water, desert jar), seasonal items, implementation-intention reminders, tablet layout.

## 6. Open decisions
- Whether vessels map to areas of life (the current plan) or are free-form.
- Sound: a soft glass-and-water palette, or silence.
