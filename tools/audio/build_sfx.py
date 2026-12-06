#!/usr/bin/env python3
"""Cuts, fades, levels and converts the recorded sound effects into app/src/main/assets/sfx/.

    python3 tools/audio/build_sfx.py <folder with the downloaded recordings>

The recordings stay outside the repo; only the outputs and CREDITS.md are committed. The script
only cuts, fades, converts to mono or stereo Ogg Vorbis and sets the level with a fixed gain, so
the recordings keep their dynamics. An ambience loop crossfades its own tail into its head, so it
loops without a seam. CREDITS.md is written from the same table, so every file is credited.
"""
import json
import pathlib
import re
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
OUT = ROOT / "app/src/main/assets/sfx"

BSB = "Joseph Sardin (BigSoundBank)"
CC0 = "CC0 1.0"
CCBY = "CC BY 4.0"


def bsb(num, slug):
    return dict(author=BSB, licence=CC0, url=f"https://bigsoundbank.com/{slug}-s{num}.html")


def fs(user, sid, licence=CC0):
    return dict(author=f"{user} (Freesound)", licence=licence, url=f"https://freesound.org/people/{user}/sounds/{sid}/")


# name: source file, title, origin, cut (start, length or None), fades (in, out), level.
# A level is ("peak", dBFS) for a one-shot, ("rms", dBFS) for a loop. "loop" is (length, crossfade).
SOUNDS = {
    "ui_tap": dict(src="ui_tap", title="Wooden Short Click!", **fs("Robo9418", 840321), level=("peak", -10)),
    "ui_sheet_open": dict(src="ui_sheet", title="Wrapping cloth", **fs("ChuckleNutsDev", 718668), cut=(0.42, 0.38), fade=(0.02, 0.15), level=("peak", -14)),
    "ui_sheet_close": dict(src="ui_sheet", title="Wrapping cloth", **fs("ChuckleNutsDev", 718668), cut=(2.05, 0.4), fade=(0.02, 0.18), level=("peak", -15)),
    "ui_tab": dict(src="ui_tab", title="Turned Page", **bsb("0164", "turned-page"), level=("peak", -13)),
    "ui_error": dict(src="ui_error", title="Closed book #1", **bsb("1410", "closed-book-1"), cut=(0.3, 0.8), fade=(0.01, 0.3), level=("peak", -11)),
    "habit_kept": dict(src="habit_kept", title="Wax seal", **fs("Cerise_Virtuelle", 759526), cut=(0.85, 0.46), fade=(0.005, 0.1), level=("peak", -6)),
    "habit_kept_body": dict(src="habit_kept_body", title="traditional stamp.wav", **fs("I.fekry", 470710), cut=(0.42, 0.9), fade=(0.005, 0.3), level=("peak", -9)),
    "habit_timed": dict(src="habit_timed", title="Bronze bell #1", **bsb("2703", "bronze-bell-1"), fade=(0, 1.0), level=("peak", -10)),
    "streak": dict(src="streak", title="Chimes \"butterfly\" #1", **bsb("2087", "chimes-butterfly-1"), fade=(0, 0.5), level=("peak", -12)),
    "res_coins": dict(src="res_coins", title="Coins #2", **bsb("0194", "coins-2"), cut=(15.55, 1.4), fade=(0.01, 0.5), level=("peak", -11)),
    "res_timber": dict(src="res_timber", title="wooden log drop", **fs("ventousawins", 681416), cut=(6.4, 1.3), fade=(0.01, 0.4), level=("peak", -9)),
    "res_stone": dict(src="res_stone", title="Fall of Stone", **bsb("1022", "fall-of-stone"), cut=(16.45, 1.2), fade=(0.01, 0.4), level=("peak", -11)),
    "build_place": dict(src="build_place", title="Gavel, 1 blow", **bsb("1588", "gavel-1-blow"), level=("peak", -7)),
    "build_work": dict(src="build_work", title="Nail and Hammer #1", **bsb("0005", "nail-and-hammer-1"), cut=(5.75, 1.4), fade=(0.01, 0.25), level=("peak", -9)),
    "build_done": dict(src="build_done", title="Gavel, 3 Blows", **bsb("1590", "gavel-3-blows"), level=("peak", -7)),
    "hearth_roar": dict(src="hearth_roar", title="Big Branching Fire #1", **bsb("0987", "big-branching-fire-1"), cut=(3.3, 2.6), fade=(0.15, 1.4), level=("peak", -6)),
    "troop_trained": dict(src="troop_trained", title="Jumping on Grass #1", **bsb("1839", "jumping-on-grass-1"), cut=(0.75, 0.56), fade=(0.005, 0.2), level=("peak", -9)),
    "troop_deployed": dict(src="troop_deployed", title="Whoosh #5", **bsb("1797", "whoosh-5"), level=("peak", -12)),
    "unit_fall": dict(src="unit_fall", title="Body Fall #1", **bsb("2452", "body-fall-1"), cut=(0.7, 0.8), fade=(0.005, 0.3), level=("peak", -12)),
    "sword_hit": dict(src="sword_hit", title="Sword_Clash (7).wav", **fs("JohnBuhr", 326868), fade=(0, 0.4), level=("peak", -10)),
    "blow_thud": dict(src="blow_thud", title="Punch #5", **bsb("2460", "punch-5"), level=("peak", -10)),
    "arrow_shot": dict(src="arrow_shot", title="Archery", **bsb("0549", "archery"), cut=(0.6, 0.38), fade=(0.005, 0.1), level=("peak", -12)),
    "arrow_hit": dict(src="arrow_hit", title="An arrow on a target", **bsb("0548", "an-arrow-on-a-target"), cut=(0.1, 0.6), fade=(0.005, 0.2), level=("peak", -13)),
    "tower_shot": dict(src="tower_shot", title="Crossbow Shot.wav", **fs("spookymodem", 249810), cut=(0.5, 1.0), fade=(0.005, 0.3), level=("peak", -10)),
    "mortar": dict(src="mortar", title="Explosion #2", **bsb("1808", "explosion-2"), level=("peak", -6)),
    "ram_wall": dict(src="ram_wall", title="S10-24 Battering ram hits castle door; big wooden hit.wav", **fs("craigsmith", 675970), cut=(14.25, 1.2), fade=(0.01, 0.5), level=("peak", -6)),
    # A heavier stretch of the same pebble recording: several falls in a row read as a building coming down.
    "collapse": dict(src="res_stone", title="Fall of Stone", **bsb("1022", "fall-of-stone"), cut=(11.6, 3.2), fade=(0.01, 1.2), level=("peak", -6)),
    "spell_heal": dict(src="spell_heal", title="Chimes \"Dream\" #1", **bsb("2079", "chimes-dream-1"), fade=(0, 0.6), level=("peak", -15)),
    "spell_web": dict(src="spell_web", title="Spider web - stick - 3", **fs("Sadiquecat", 801807), cut=(3.65, 0.9), fade=(0.01, 0.3), level=("peak", -13)),
    "raiders_horn": dict(src="raiders_horn", title="Horn #5", **bsb("2524", "horn-5"), fade=(0, 1.0), level=("peak", -6)),
    "victory": dict(src="victory", title="fanfare1.flac", **fs("n2p5", 49477, CCBY), fade=(0, 0.8), level=("peak", -4)),
    "defeat": dict(src="defeat", title="Tibetan bowl struck #3", **bsb("2554", "tibetan-bowl-struck-3"), cut=(0, 6.0), fade=(0, 3.0), level=("peak", -7)),
    "levelup_bell": dict(src="levelup_bell", title="Bell 1 O'clock", **bsb("3446", "bell-1-o-clock"), fade=(0, 2.0), level=("peak", -5)),
    "trader_bell": dict(src="trader_bell", title="Small Bell #1", **bsb("0292", "small-bell-1"), fade=(0, 1.5), level=("peak", -10)),
    "bell_tower": dict(src="bell_tower", title="1 church bell", **bsb("0830", "1-church-bell"), cut=(0.7, 7.0), fade=(0.01, 2.5), level=("peak", -7)),
    "wisps": dict(src="wisps", title="Chimes \"Dream\" #8", **bsb("2086", "chimes-dream-8"), fade=(0, 0.6), level=("peak", -13)),
    "focus_start": dict(src="focus_start", title="Tibetan Bowl Struck #1", **bsb("1110", "tibetan-bowl-struck"), cut=(0, 8.0), fade=(0, 4.0), level=("peak", -8)),
    "focus_end": dict(src="focus_end", title="Tibetan bowl struck #2", **bsb("2553", "tibetan-bowl-struck-2"), cut=(0, 8.0), fade=(0, 4.0), level=("peak", -8)),
    "amb_day": dict(src="amb_day", title="Countryside", **bsb("0097", "countryside"), cut=(10.0, None), loop=(45.0, 3.0), level=("rms", -30)),
    "amb_wind": dict(src="amb_wind", title="Wind in Tall Grass", **bsb("0908", "wind-in-tall-grass"), cut=(5.0, None), loop=(40.0, 4.0), level=("rms", -32)),
    "amb_forge": dict(src="amb_forge", title="Anvil #1", **bsb("3589", "anvil-1"), cut=(2.0, None), loop=(24.0, 2.0), level=("rms", -34)),
    "amb_fire": dict(src="amb_fire", title="Fireplace #2", **bsb("0031", "fireplace-2"), cut=(5.0, None), loop=(40.0, 3.0), level=("rms", -32)),
    "amb_night": dict(src="amb_night", title="Campaign at Night #4", **bsb("1880", "campaign-at-night-4"), cut=(20.0, None), loop=(45.0, 3.0), level=("rms", -30)),
}


# Beds made from outputs above instead of from a recording: name to (title, origin of the source output).
# amb_build is two hammer bursts from build_work, the second a little lower, with rests between, so a
# site under construction sounds busy without a hammer every second.
DERIVED = {
    "amb_build": dict(title="Nail and Hammer #1", **bsb("0005", "nail-and-hammer-1")),
}


def derive():
    work = OUT / "build_work.ogg"
    run(["ffmpeg", "-nostdin", "-v", "error", "-y", "-i", str(work), "-i", str(work), "-filter_complex",
         "[0:a]aresample=44100,apad=pad_dur=5.2[a];"
         "[1:a]aresample=44100,asetrate=44100*0.89,aresample=44100,volume=-3dB,apad=pad_dur=6.4[b];"
         "[a][b]concat=n=2:v=0:a=1,pan=stereo|c0=c0|c1=c0,volume=-9dB[out]",
         "-map", "[out]", "-c:a", "libvorbis", "-q:a", "3", "-map_metadata", "-1", str(OUT / "amb_build.ogg")])


def run(args):
    return subprocess.run(args, capture_output=True, text=True, check=True)


def shaped(src, s, tmp):
    """Writes the cut, faded (or loop-crossfaded) piece as 32-bit float WAV at 44.1 kHz."""
    start, length = s.get("cut", (0.0, None))
    # Effects play as mono; ambience keeps its stereo width.
    ch = "2" if "loop" in s else "1"
    if "loop" in s:
        body, x = s["loop"]
        # The output is seg[x:body] then seg[body:body+x] crossfaded into seg[0:x], so its end
        # leads straight back into its start.
        graph = (
            f"[0:a]atrim={start}:{start + body + x},asetpts=N/SR/TB,asplit=2[a][b];"
            f"[a]atrim={x}:{body + x},asetpts=N/SR/TB[tail];"
            f"[b]atrim=0:{x},asetpts=N/SR/TB[head];"
            f"[tail][head]acrossfade=d={x}:c1=qsin:c2=qsin[out]"
        )
    else:
        trim = f"atrim={start}" + (f":{start + length}" if length else "")
        fi, fo = s.get("fade", (0.0, 0.0))
        dur = float(run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(src)]).stdout)
        end = min(dur, start + length) if length else dur
        chain = [trim, "asetpts=N/SR/TB"]
        if fi > 0:
            chain.append(f"afade=t=in:d={fi}")
        if fo > 0:
            chain.append(f"afade=t=out:st={max(0.0, end - start - fo):.3f}:d={fo}")
        graph = f"[0:a]{','.join(chain)}[out]"
    run(["ffmpeg", "-nostdin", "-v", "error", "-y", "-i", str(src), "-filter_complex", graph, "-map", "[out]",
         "-ac", ch, "-ar", "44100", "-c:a", "pcm_f32le", str(tmp)])


def measure(path, kind):
    err = subprocess.run(["ffmpeg", "-nostdin", "-i", str(path), "-af", "volumedetect", "-f", "null", "-"],
                         capture_output=True, text=True).stderr
    key = "max_volume" if kind == "peak" else "mean_volume"
    return float(re.search(key + r": (-?[\d.]+) dB", err).group(1))


def main():
    raw = pathlib.Path(sys.argv[1]).resolve()
    OUT.mkdir(parents=True, exist_ok=True)
    tmpdir = ROOT / "build/sfx"
    tmpdir.mkdir(parents=True, exist_ok=True)
    report = {}
    for name, s in SOUNDS.items():
        src = raw / f"{s['src']}.ogg"
        tmp = tmpdir / f"{name}.wav"
        shaped(src, s, tmp)
        kind, target = s["level"]
        gain = target - measure(tmp, kind)
        # A loop levelled by its average must not clip on its loudest crackle.
        gain = min(gain, -1.0 - measure(tmp, "peak"))
        out = OUT / f"{name}.ogg"
        run(["ffmpeg", "-nostdin", "-v", "error", "-y", "-i", str(tmp), "-af", f"volume={gain:.2f}dB",
             "-c:a", "libvorbis", "-q:a", "3", "-map_metadata", "-1", str(out)])
        report[name] = dict(gain_db=round(gain, 1), bytes=out.stat().st_size)
        print(f"{name:18} {kind} {target:>4} dB  gain {gain:+6.1f} dB  {out.stat().st_size // 1024:>4} KB")
    derive()
    write_credits()
    print(json.dumps(dict(total_kb=sum(r["bytes"] for r in report.values()) // 1024)))


def write_credits():
    lines = [
        "# Sound credits",
        "",
        "Every file in this folder is a recording, cut, faded, levelled and converted to Ogg Vorbis by",
        "`tools/audio/build_sfx.py`. No file is synthesized. Files marked *modified* are CC BY works",
        "changed in that way; the CC0 files were changed the same way and need no mark.",
        "",
        "The music is not in this repository. It is licensed from ELV Games: Music by pegonthetrack & ELVGames.",
        "",
        "| File | Title | Author | Source | Licence |",
        "|---|---|---|---|---|",
    ]
    for name, s in SOUNDS.items():
        lic = s["licence"] + (", modified" if s["licence"] != CC0 else "")
        title = s["title"].replace("|", "/")
        lines.append(f"| {name}.ogg | {title} | {s['author']} | {s['url']} | {lic} |")
    for name, s in DERIVED.items():
        lines.append(f"| {name}.ogg | {s['title']} | {s['author']} | {s['url']} | {s['licence']} |")
    (OUT / "CREDITS.md").write_text("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
