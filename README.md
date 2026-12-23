<p align="center"><img src="docs/icon.png" width="128" alt="Keepwell icon: a round red lantern with a flame on mint"></p>

<h1 align="center">Keepwell</h1>

<p align="center">A habit game for Android. Keep your habits and a small clay village comes to life.</p>

<p align="center">
<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/pxldi/keepwell"><img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" alt="Get it on Obtainium" height="54"></a>
</p>

Keepwell puts your habits on the home screen, with a small clay village behind them. Hold a habit to keep it and the village answers: a villager walks out to work, a lamp is lit, something grows in the grass. A day with every habit kept brings a gift, and some gifts bring an animal that moves in for good. What your habits bring in builds the village, and later an army.

<p align="center">
<img src="docs/screenshots/village.png" width="160" alt="A walled clay village round the Hearth, with animals on the grass and today's habits in a card below">
<img src="docs/screenshots/animals.png" width="160" alt="The album of animals that moved in with the gifts of full days">
<img src="docs/screenshots/campaign.png" width="160" alt="The campaign map with the Hearth, roads, a river and the places taken">
<img src="docs/screenshots/battle.png" width="160" alt="Clay brutes and wicker archers attacking the imp camp">
<img src="docs/screenshots/army.png" width="160" alt="The army screen with the Keeper and the troops to train">
</p>

## How it plays

- **Pick a few habits.** The first screen has fifteen ready ones for movement, sleep, less phone and learning. A first village takes under a minute.
- **Hold a habit to keep it.** Each kept habit brings in its share of the day's harvest and one deed. Deeds start buildings, upgrades and attacks, so what you do today decides how much the village can do.
- **Full days bring gifts.** Ten animals can move in, from a hedgehog to a bear cub. Gifts count full days and not days in a row.
- **Focus helps your builders.** Building takes real time, and builders work 5 times faster while a focus session runs. Each minute also pays an ember. Locking the phone is fine; switching to another app ends the session early at half the embers.
- **Battles are yours to start.** Two campaign maps have seven places each, from a wolf den to the Mire Mother's nest. You drop your troops on the field and watch them fight. Once a day you can defend your own village.
- **Few reminders.** One a day for the whole village, at a time you pick on the first screen, or none. A single habit can have its own. A widget keeps habits from the phone's home screen.

Your village is never lost: a defence repairs everything, win or lose. Troops you send into an attack are spent, and the ones you keep back stay in camp. A missed day takes away nothing you built, and coming back after a break brings a gift.

## What it is not

No account, no ads, no tracking, no subscription and no paywall. Everything runs on your phone, with one exception you choose: the local sky. If you turn it on in Settings, the village follows your real daylight and weather. For that, the app sends a rough location (rounded to about 10 km) to [Open-Meteo](https://open-meteo.com), a free weather service with no account, at most every 30 minutes while the app is open. Without the location permission you can type a town instead: its name goes to Open-Meteo to find it, and then its rounded position is sent as above. Nothing else leaves the phone, and turning the sky off deletes the stored position. There are no other players and no raids you did not start.

## Status

Keepwell is young and made for daily use by its author first. It has five Hearth levels, more than twenty kinds of buildings, seven kinds of troops, two campaigns, village defence, habits to keep and habits to quit, routines, focus sessions, an app lock and a weekly look back. Progress is saved on the phone, and Settings can write it to a file. [PLAN.md](PLAN.md) has the game design and the roadmap.

Keepwell grew out of an earlier prototype called Wardian. Its saves do not carry over.

## Install

The Obtainium badge above adds this repository to [Obtainium](https://obtainium.imranr.dev), which installs each GitHub release and keeps it updated. You can also download the `.apk` from [Releases](https://github.com/pxldi/keepwell/releases).

Keepwell needs Android 13 or newer and OpenGL ES 3.0. Release builds contain only the arm64 native libraries.

## Build

You need JDK 21, the Android SDK (platform 37, build tools 37.0.0) and the Godot 4.7.2 editor, as `godot` on the PATH or in `GODOT`. The build stops if the editor has another version, because the app could not read its pack. The build stages `godot/` and the models into `app/build/godot/project` and exports them as one pack.

```bash
./gradlew :app:assembleDebug
```

```bash
./gradlew :app:testDebugUnitTest
```

The 3D models in `app/src/main/assets/models/` are built by the Blender scripts in `tools/art/`. Every model is made from simple shapes in code; the repository carries no third-party art. The fonts are Fredoka and Nunito, both under the Open Font License (`docs/licenses`). To rebuild all of them, or only the ones named:

```bash
blender -b --factory-startup --python tools/art/build.py -- app/src/main/assets/models [name ...]
```

Add `--preview <dir>` to also render each model, and each clip of a unit, from the game's camera.

The app does not ship the GLBs as they are: Godot imports them into its pack. Any new GLB in that folder reaches the game by its name with no change to `godot/`.

The launcher icon, the splash lantern and the store art are drawn from `docs/store/lantern.svg` and `docs/store/wordmark.svg`. `store.py` writes the launcher foregrounds, the splash bitmaps, `docs/store/` and `docs/icon.png` from them.

```bash
python3 tools/art/store.py
```

Debug builds have shortcuts behind a long press on the profile at the top left: more resources, an extra active day, and a jump to Hearth 2 or 3.

## Stack

Kotlin, Jetpack Compose and Material 3. 3D runs on an embedded [Godot](https://godotengine.org) 4.7 engine behind the Compose UI (`godot/`, built into the app by the `godotPack` Gradle task), with an orthographic camera at a fixed isometric angle. The models are soft clay with their contact shade baked in ([docs/ART.md](docs/ART.md)), and the interface follows [DESIGN.md](DESIGN.md). The game rules, the battle simulation and the campaign are plain Kotlin in `app/src/main/java/app/keepwell/core/` with unit tests. A scripted playthrough in the tests checks that a plain player reaches every age and takes every target.

## Contributing

Saves from 0.5.0 on are played for real, so a new version must never lose one. The save is versioned JSON (`core/Save.kt`): a change to a field's meaning bumps `Save.CURRENT` and migrates the old JSON in `Save.decode`. Frozen 0.5.0 saves in `app/src/test/resources/saves/v7-*.json` are loaded by `SaveFixturesTest` in every build; those files are never edited.

Commit subjects follow [Conventional Commits](https://www.conventionalcommits.org) (`feat(scope): summary`). Release notes are generated from them with [git-cliff](https://git-cliff.org), and CI rejects pull requests whose commits don't follow the format.

## License

[GPL-3.0](LICENSE).
