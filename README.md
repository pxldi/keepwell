<p align="center"><img src="docs/icon.png" width="128" alt="Keepwell icon: a bronze lantern with a three-tongue flame on a teal night"></p>

<h1 align="center">Keepwell</h1>

<p align="center">A habit game for Android where your days build a village and your village goes to war.</p>

<p align="center">
<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/pxldi/keepwell"><img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" alt="Get it on Obtainium" height="54"></a>
</p>

Keepwell turns habits and focus sessions into the resources of a small village. You build farms, lumber camps, houses and towers, train troops and lead them against the bandits, forts and towns on the campaign map. The hearth's level sets what you can build, and each level has a name: Spark, Kindling, Ember.

<p align="center">
<img src="docs/screenshots/village.png" width="200" alt="A walled village at Hearth 5 with towers, houses, gold mines and a mill">
<img src="docs/screenshots/battle.png" width="200" alt="Clay brutes and wicker archers attacking the imp camp">
<img src="docs/screenshots/army.png" width="200" alt="The army sheet with the Keeper and the troops to train">
<img src="docs/screenshots/campaign.png" width="200" alt="The campaign map with the Hearth, a raider camp besieging it, roads, a river and the places taken">
</p>

## How it plays

- **Habits bring in resources.** Each habit brings in food or timber when you tick it. A day counts only when the habit itself is done.
- **Focus pays your builders.** Each minute of a focus session is one work, and finishing adds 20%. Every building needs work. Building takes real time, from 5 minutes for a farm to 8 hours for the hearth, and builders work 5 times faster while a session runs. Locking the phone is fine; switching to another app ends the session early at half the work.
- **Buildings yield on days you show up.** Farms, lumber camps, quarries and the library pay out on every active day.
- **War is yours to start.** The campaign map has seven places, from a wolf den to the old capital. You pick a target, drop your troops on the field and watch them fight. Iron only comes from war, and a place you take sends tribute every active day.
- **Defend when you like.** Raiders come in three waves for your hall. Your troops and towers hold it. Whatever they break is repaired the moment the fight ends, win or lose.

Your village is never lost: a defence repairs everything. Troops you send into an attack are spent, win or lose, and the ones you keep back stay in camp. A missed day lowers your momentum by one point, and the first habit after a miss pays a comeback bonus.

## What it is not

No account, no ads, no tracking, no subscription and no paywall. Everything runs on your phone, with one exception you choose: the local sky. If you turn it on, in the first tour or in Settings, the village follows your real daylight and weather. For that, the app sends a rough location (rounded to about 10 km) to [Open-Meteo](https://open-meteo.com), a free weather service with no account, at most every 30 minutes while the app is open. Without the location permission you can type a town instead: its name goes to Open-Meteo to find it, and then its rounded position is sent as above. Nothing else leaves the phone, and turning the sky off deletes the stored position. There are no other players and no raids you did not start.

## Status

Keepwell is a first playable version. It has the village with three Hearth levels and ten kinds of buildings, three kinds of troops with forge research, seven campaign targets, village defence, habits, reminders and focus sessions. Progress is saved on the phone. The models are simple shapes made by a script, and a proper art pass is planned. [PLAN.md](PLAN.md) has the game design and the roadmap.

Keepwell grew out of an earlier prototype called Wardian. Its saves do not carry over.

## Install

The Obtainium badge above adds this repository to [Obtainium](https://obtainium.imranr.dev), which installs each GitHub release and keeps it updated. You can also download the `.apk` from [Releases](https://github.com/pxldi/keepwell/releases).

Keepwell needs Android 13 or newer and OpenGL ES 3.0. Release builds contain only the arm64 native libraries.

## Build

You need JDK 21, the Android SDK (platform 37, build tools 37.0.0) and the Godot 4.7.2 editor, as `godot` on the PATH or in `GODOT`. The build stages `godot/` and the models into `app/build/godot/project` and exports them as one pack.

```bash
./gradlew :app:assembleDebug
```

```bash
./gradlew :app:testDebugUnitTest
```

The 3D models in `app/src/main/assets/models/` are built by the Blender scripts in `tools/art/`. Every model is made from primitives in code; the repository carries no third-party art. To rebuild all of them, or only the ones named:

```bash
blender -b --factory-startup --python tools/art/build.py -- app/src/main/assets/models [name ...]
```

Add `--preview <dir>` to also render each model, and each clip of a unit, from the game's camera.

The app does not ship the GLBs as they are: Godot imports them into its pack. Any new GLB in that folder reaches the game by its name with no change to `godot/`.

The launcher icon, the splash lantern and the store art come from the lantern model. `icon.py` renders it from the game's camera into a folder, and `store.py` outlines those renders and writes the launcher foregrounds, the splash bitmaps, `docs/store/` and `docs/icon.png`.

```bash
blender -b --factory-startup --python tools/art/icon.py -- <render-dir>
python3 tools/art/store.py <render-dir>
```

Debug builds have shortcuts behind a long press on the Hearth title: more resources, an extra active day, and a jump to Hearth 2 or 3.

## Stack

Kotlin, Jetpack Compose and Material 3. 3D runs on an embedded [Godot](https://godotengine.org) 4.7 engine behind the Compose UI (`godot/`, built into the app by the `godotPack` Gradle task), with an orthographic camera at a fixed isometric angle. The models carry their cel shading and ink outlines in their colours ([docs/ART.md](docs/ART.md)). The game rules, the battle simulation and the campaign are plain Kotlin in `app/src/main/java/app/keepwell/core/` with unit tests. A scripted playthrough in the tests checks that a plain player reaches every age and takes every target.

## Contributing

Saves from 0.5.0 on are played for real, so a new version must never lose one. The save is versioned JSON (`core/Save.kt`): a change to a field's meaning bumps `Save.CURRENT` and migrates the old JSON in `Save.decode`. Frozen 0.5.0 saves in `app/src/test/resources/saves/v7-*.json` are loaded by `SaveFixturesTest` in every build; those files are never edited.

Commit subjects follow [Conventional Commits](https://www.conventionalcommits.org) (`feat(scope): summary`). Release notes are generated from them with [git-cliff](https://git-cliff.org), and CI rejects pull requests whose commits don't follow the format.

## License

[GPL-3.0](LICENSE).
