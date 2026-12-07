#!/usr/bin/env python3
"""Mixes a busy defence offline from the built effects and reports how loud it is against the music.

    python3 tools/audio/mix_battle.py [--music <keepwell-audio checkout>] [--out <wav>]

The volumes come from app/.../audio/Catalog.kt (each Sfx's trim, Music.gains, Music.TRIM_DB), from
Mix.kt (BATTLE_DB, which every sound on the battlefield gets) and from the default settings
(effects 8, music 7 of 10, squared as AudioSettings does), so the mix is what a phone plays at the
defaults. Each start gets the game's variation (pitch and volume) and a place on
screen; Sfx.gapMs and Sfx.voices drop starts as Audio.play does.

It reports three mixes, as integrated loudness (LUFS) and true peak (dBTP, ffmpeg ebur128):
- the battle alone, 20 seconds of three archer towers, two mortars, an air post, sixteen fighters
  at blows, falls, two traps and two buildings coming down;
- the same with the defence music under it, if the private music checkout is found;
- the worst moment: the ten loudest starts the voice caps allow, all at once, in the middle of the screen,
  alone and over the music.

--effects-step and --music-step set the two volume sliders (0 to 10); the defaults are the app's.
"""
import argparse
import math
import pathlib
import random
import re
import subprocess
import sys

import numpy as np

ROOT = pathlib.Path(__file__).resolve().parents[2]
SFX = ROOT / "app/src/main/assets/sfx"
CATALOG = ROOT / "app/src/main/java/app/keepwell/audio/Catalog.kt"
MIX = ROOT / "app/src/main/java/app/keepwell/audio/Mix.kt"
RATE = 44100
EFFECTS_STEP, MUSIC_STEP, STEPS = 8, 7, 10
VARY_RATE, VARY_VOLUME = 0.06, 0.15
TRACK = "defence_hearts_under_siege"


def catalog():
    """Each Sfx's file, volume, gap and voices, read from Catalog.kt so the mix follows the code."""
    text = CATALOG.read_text()
    body = text[text.index("enum class Sfx"):text.index("val path", text.index("enum class Sfx"))]
    sfx = {}
    for m in re.finditer(r"^\s+(\w+)\(\"(\w+)\"(.*)\),", body, re.M):
        rest = m.group(3)
        vol = re.match(r"\s*,\s*([\d.]+)f", rest)
        gap = re.search(r"gapMs = (\d+)", rest)
        voices = re.search(r"voices = (\d+)", rest)
        sfx[m.group(1)] = dict(file=m.group(2), volume=float(vol.group(1)) if vol else 1.0,
                               gap=int(gap.group(1)) if gap else 60, voices=int(voices.group(1)) if voices else 0,
                               varies="varies = true" in rest)
    trim = float(re.search(r"TRIM_DB = (-?[\d.]+)f", text).group(1))
    gain = float(re.search(rf'"{TRACK}" to (-?[\d.]+)f', text).group(1))
    bus = float(re.search(r"BATTLE_DB = (-?[\d.]+)f", MIX.read_text()).group(1))
    for s in sfx.values():
        s["volume"] *= 10 ** (bus / 20)
    return sfx, trim, gain


def decode(path, channels=1):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", str(path), "-ac", str(channels), "-ar", str(RATE), "-f", "f32le", "-"],
                         capture_output=True, check=True).stdout
    x = np.frombuffer(raw, dtype=np.float32)
    return x if channels == 1 else x.reshape(-1, channels)


def at_rate(x, r):
    """Plays x r times faster, as SoundPool's rate does: pitch and speed together."""
    if abs(r - 1) < 1e-4:
        return x
    n = int(len(x) / r)
    return np.interp(np.arange(n) * r, np.arange(len(x)), x).astype(np.float32)


class Mixer:
    def __init__(self, sfx, seconds, rng):
        self.sfx, self.rng = sfx, rng
        self.buf = np.zeros(int(seconds * RATE) + RATE * 4, dtype=np.float32)
        self.cache, self.last, self.playing = {}, {}, {}
        self.started = self.dropped = 0
        self.level = (EFFECTS_STEP / STEPS) ** 2

    def play(self, name, t, volume=1.0, rate=1.0, gain=1.0):
        s = self.sfx[name]
        vr, vv = (1.0, 1.0)
        if s["varies"]:
            vr = 1 + (self.rng.random() * 2 - 1) * VARY_RATE
            vv = 1 - self.rng.random() * VARY_VOLUME
        v = self.level * s["volume"] * volume * gain * vv
        ms = t * 1000
        if ms - self.last.get(name, -1e9) < s["gap"]:
            self.dropped += 1
            return
        live = [p for p in self.playing.get(name, []) if p[0] > ms]
        if s["voices"] and len(live) >= s["voices"]:
            quiet = min(live, key=lambda p: p[1])
            if quiet[1] >= v:
                self.dropped += 1
                return
            live.remove(quiet)
            # SoundPool stops the stolen voice; cut its samples from the mix from here on.
            self.buf[int(t * RATE):quiet[3]] -= quiet[2][int(t * RATE) - quiet[4]:quiet[3] - quiet[4]]
        if name not in self.cache:
            self.cache[name] = decode(SFX / f"{s['file']}.ogg")
        x = at_rate(self.cache[name], min(2.0, max(0.5, rate * vr))) * v
        i = int(t * RATE)
        end = min(len(self.buf), i + len(x))
        self.buf[i:end] += x[:end - i]
        live.append((ms + len(x) / RATE * 1000, v, x, end, i))
        self.playing[name] = live
        self.last[name] = ms
        self.started += 1


class Timeline:
    """Starts collected in any order and played in time order, as the gap and voice rules need."""
    def __init__(self, mixer):
        self.m, self.starts = mixer, []

    def play(self, name, t, volume=1.0, rate=1.0, gain=1.0):
        self.starts.append((t, name, volume, rate, gain))

    def run(self):
        for t, name, volume, rate, gain in sorted(self.starts):
            self.m.play(name, t, volume, rate, gain)
        return self.m


def defence(sfx, seconds, rng):
    """A busy defence, timed like the sim: towers on their cooldowns, fighters on theirs."""
    m = Timeline(Mixer(sfx, seconds, rng))
    flight = 0.3
    near = lambda: rng.uniform(0.55, 1.0)  # Ear gain of a spot somewhere on screen
    for tower in range(3):
        t = rng.uniform(0, 1.3)
        while t < seconds:
            g = near()
            m.play("BowLoose", t, gain=g)
            m.play("ArrowWhoosh", t + 0.03, gain=g)
            m.play("ArrowSpark" if rng.random() < 0.2 else "ArrowThunk", t + flight, gain=near())
            t += 1.3
    for mortar in range(2):
        t = rng.uniform(0, 4)
        while t < seconds:
            m.play("MortarLaunch", t, gain=near())
            g = near()
            # BattleSfx speeds the whistle up to fit a flight shorter than it.
            m.play("MortarWhistle", t + 0.05, rate=min(2.0, 0.6 / (flight - 0.05)), gain=g)
            m.play(rng.choice(["MortarBoom", "MortarBoom2"]), t + flight, gain=g)
            t += 4
    t = rng.uniform(0, 0.9)
    while t < seconds:
        g = near()
        m.play("BoltShot", t, gain=g)
        m.play("ArrowWhoosh", t + 0.03, 0.9, 0.8, g)
        m.play("BoltHit", t + flight, gain=near())
        t += 0.9
    blows = ["BladeHit", "SwordHit", "ClubHit", "BlowThud", "ClawHit", "ShieldBlock"]
    for f in range(16):
        t = rng.uniform(2, 4)
        while t < seconds:
            m.play(rng.choice(blows), t, gain=near())
            t += rng.uniform(0.9, 1.3)
    for i in range(10):
        m.play(rng.choice(["UnitFall", "UnitFall2", "UnitFallHeavy"]), rng.uniform(3, seconds), gain=near())
    m.play("TrapSpike", 5.0, gain=near())
    m.play("FireJar", 9.0, gain=near())
    m.play("Collapse", 8.0, gain=near())
    m.play("CollapseBig", 14.0, gain=near())
    return m.run()


def worst(sfx):
    """The ten loudest starts the voice caps allow, all at one moment, nothing turned down by distance."""
    m = Mixer(sfx, 4, random.Random(1))
    peaks = []
    for name, s in sfx.items():
        if not s["varies"]:
            continue
        x = decode(SFX / f"{s['file']}.ogg")
        peaks.append((float(np.max(np.abs(x))) * s["volume"], name))
    picks = []
    for p, name in sorted(peaks, reverse=True):
        picks += [name] * sfx[name]["voices"]
    picks = picks[:10]
    for i, name in enumerate(picks):
        # Starts a few milliseconds apart, as one tick's events are, so the gap rule does not drop them.
        m.last.pop(name, None)
        m.play(name, 0.0 + i * 0.001)
        m.last.pop(name, None)
    return m, picks


def loudness(path):
    err = subprocess.run(["ffmpeg", "-nostdin", "-i", str(path), "-af", "ebur128=peak=true", "-f", "null", "-"],
                         capture_output=True, text=True).stderr
    summary = err[err.rindex("Summary:"):]
    i = float(re.search(r"I:\s+(-?[\d.]+) LUFS", summary).group(1))
    tp = float(re.search(r"Peak:\s+(-?[\d.]+|-inf) dBFS", summary).group(1))
    return i, tp


def write(path, x):
    """Writes stereo. An effect plays the same in both speakers, so a mono mix is written to both
    channels: measured as mono it would read 3 LU quieter than the phone plays it."""
    if x.ndim == 1:
        x = np.stack([x, x], axis=1)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", str(path)],
                   input=x.astype(np.float32).tobytes(), check=True)


def main():
    global EFFECTS_STEP, MUSIC_STEP
    ap = argparse.ArgumentParser()
    ap.add_argument("--music", default=str(ROOT.parent / "keepwell-audio"), help="the private keepwell-audio checkout")
    ap.add_argument("--out", default=str(ROOT / "build/sfx"), help="folder for the mixed WAVs")
    ap.add_argument("--effects-step", type=int, default=EFFECTS_STEP)
    ap.add_argument("--music-step", type=int, default=MUSIC_STEP)
    args = ap.parse_args()
    EFFECTS_STEP, MUSIC_STEP = args.effects_step, args.music_step
    out = pathlib.Path(args.out)
    out.mkdir(parents=True, exist_ok=True)
    sfx, trim, gain = catalog()
    seconds = 20
    m = defence(sfx, seconds, random.Random(42))
    battle = m.buf[:seconds * RATE]
    write(out / "battle.wav", battle)
    i, tp = loudness(out / "battle.wav")
    print(f"battle alone      {i:6.1f} LUFS  {tp:5.1f} dBTP   ({m.started} starts, {m.dropped} dropped by gap or voices)")
    track = pathlib.Path(args.music) / "music" / f"{TRACK}.ogg"
    music = None
    if track.is_file():
        # A stretch from the middle of the track, past its opening.
        music = decode(track, 2)[40 * RATE:(40 + seconds) * RATE] * (MUSIC_STEP / STEPS) ** 2 * 10 ** ((gain + trim) / 20)
        write(out / "music.wav", music)
        mi, mtp = loudness(out / "music.wav")
        both = battle[:len(music), None] + music
        write(out / "battle_music.wav", both)
        bi, btp = loudness(out / "battle_music.wav")
        print(f"music alone       {mi:6.1f} LUFS  {mtp:5.1f} dBTP   ({TRACK} at music step {MUSIC_STEP})")
        print(f"battle and music  {bi:6.1f} LUFS  {btp:5.1f} dBTP   (battle {i - mi:+.1f} LU against the music)")
    else:
        print(f"no music checkout at {track.parent}; battle alone only", file=sys.stderr)
    w, picks = worst(sfx)
    write(out / "worst.wav", w.buf[:RATE * 3])
    wi, wtp = loudness(out / "worst.wav")
    print(f"ten at once       {wi:6.1f} LUFS  {wtp:5.1f} dBTP   ({', '.join(picks)})")
    if music is not None:
        both = w.buf[:RATE * 3, None] + music[:RATE * 3]
        write(out / "worst_music.wav", both)
        wmi, wmtp = loudness(out / "worst_music.wav")
        print(f"ten and music     {wmi:6.1f} LUFS  {wmtp:5.1f} dBTP   (effects step {EFFECTS_STEP}, music step {MUSIC_STEP})")


if __name__ == "__main__":
    main()
