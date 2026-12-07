#!/usr/bin/env python3
"""Cuts, fades, levels and converts the recorded sound effects into app/src/main/assets/sfx/.

    python3 tools/audio/build_sfx.py <folder with the downloaded recordings> [--only name,name]

The recordings stay outside the repo; only the outputs and CREDITS.md are committed. The script
only cuts, fades, converts to mono or stereo Ogg Vorbis and sets the level with a fixed gain, so
the recordings keep their dynamics. An ambience loop crossfades its own tail into its head, so it
loops without a seam. A sound with "layers" mixes more recordings over the first, each cut and
faded the same way, before the level is set. "fx" is an ffmpeg filter chain run on one recording
after its cut (pitch, EQ), and "post" one run on the whole sound after the layers (compression,
echo). CREDITS.md is written from the same table, so every file is credited, with one row per
recording, and it names the effects each file went through.

--only builds just the named sounds and needs only their recordings; every other output stays as
it is. Without it every sound is built, which needs every recording.
"""
import argparse
import json
import pathlib
import re
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
OUT = ROOT / "app/src/main/assets/sfx"

BSB = "Joseph Sardin (BigSoundBank)"
CC0 = "CC0 1.0"


def bsb(num, slug):
    return dict(author=BSB, licence=CC0, url=f"https://bigsoundbank.com/{slug}-s{num}.html")


def fs(user, sid, licence=CC0):
    return dict(author=f"{user} (Freesound)", licence=licence, url=f"https://freesound.org/people/{user}/sounds/{sid}/")


def pitch(r):
    """Plays the recording r times faster, so its pitch moves by the same ratio."""
    return f"aresample=44100,asetrate={round(44100 * r)},aresample=44100"


def low(gain, f=90):
    """A low shelf, for weight under a thump or a boom."""
    return f"bass=g={gain}:f={f}:w=0.7"


def hp(f):
    return f"highpass=f={f}"


def lp(f):
    return f"lowpass=f={f}"


# Heavy hits keep their peaks in check, so ten of them at once do not stack into a clip.
SQUEEZE = "acompressor=threshold=-20dB:ratio=3:attack=4:release=160"


def echo(tail, delays, decays):
    """A short slapback off the village's walls; the pad makes room for it after the sound ends."""
    return f"apad=pad_dur={tail},aecho=0.9:0.8:{delays}:{decays}"


# What each filter is called in CREDITS.md.
EFFECTS = {"asetrate": "pitch", "bass": "EQ", "highpass": "EQ", "lowpass": "EQ", "acompressor": "compression", "aecho": "echo"}


# name: source file, title, origin, cut (start, length or None), fades (in, out), level.
# A level is ("peak", dBFS) for a one-shot, ("rms", dBFS) for a loop. "loop" is (length, crossfade).
# A layer is another recording with its own cut and fades, starting "at" seconds into the sound, its
# peak "mix" dB against the first recording's peak.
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
    "victory": dict(src="victory_trumpet", title="Real Trumpet Fanfare 1", **fs("qubodup", 855457), fade=(0, 1.0), fx=hp(120), level=("peak", -4)),
    "defeat": dict(src="defeat", title="Tibetan bowl struck #3", **bsb("2554", "tibetan-bowl-struck-3"), cut=(0, 6.0), fade=(0, 3.0), level=("peak", -7)),
    "levelup_bell": dict(src="levelup_bell", title="Bell 1 O'clock", **bsb("3446", "bell-1-o-clock"), fade=(0, 2.0), level=("peak", -5)),
    "trader_bell": dict(src="trader_bell", title="Small Bell #1", **bsb("0292", "small-bell-1"), fade=(0, 1.5), level=("peak", -10)),
    "bell_tower": dict(src="bell_tower", title="1 church bell", **bsb("0830", "1-church-bell"), cut=(0.7, 7.0), fade=(0.01, 2.5), level=("peak", -7)),
    "wisps": dict(src="wisps", title="Chimes \"Dream\" #8", **bsb("2086", "chimes-dream-8"), fade=(0, 0.6), level=("peak", -13)),
    "focus_start": dict(src="focus_start", title="Tibetan Bowl Struck #1", **bsb("1110", "tibetan-bowl-struck"), cut=(0, 8.0), fade=(0, 4.0), level=("peak", -8)),
    "focus_end": dict(src="focus_end", title="Tibetan bowl struck #2", **bsb("2553", "tibetan-bowl-struck-2"), cut=(0, 8.0), fade=(0, 4.0), level=("peak", -8)),
    # No sling recording was found; a lasso's last turn and its throw are used for the whirl and release.
    "sling_throw": dict(src="sling_throw", title="Lasso rope being spun, spinning through air then throw", **fs("zapsplat.com", 719638), cut=(0.85, 1.15), fade=(0.06, 0.15), level=("peak", -12)),
    # A blade on a shield with a wooden knock under it, for a shield of bark.
    "shield_block": dict(src="shield_hit", title="heavy sword against sword or shield", **fs("marchelonia", 588278), cut=(3.36, 0.6), fade=(0.002, 0.3), level=("peak", -13),
                         layers=[dict(src="club_wood", title="Wood Hitting wood.wav", **fs("worthahep88", 319213), cut=(2.03, 0.3), fade=(0.002, 0.15), at=0.0, mix=-5)]),
    "wings": dict(src="wings", title="Flight bird #3", **bsb("2893", "flight-bird-3"), cut=(0.16, 1.0), fade=(0.01, 0.3), level=("peak", -13)),
    "gallop": dict(src="gallop", title="Horse Gallop", **bsb("0611", "horse-gallop"), cut=(0.03, 1.05), fade=(0.005, 0.25), level=("peak", -11)),
    "axe_chop": dict(src="axe_chop", title="chopping wood_medium [459]", **fs("ElSchorscho", 847818), cut=(1.3, 0.9), fade=(0.005, 0.2), level=("peak", -10)),
    "farm_tap": dict(src="farm_tap", title="Annoyed Hen", **bsb("0453", "annoyed-hen"), cut=(0.04, 0.6), fade=(0.005, 0.12), level=("peak", -14)),
    # Only the end of the hand-drum roll is kept, up to and through its last hit.
    "war_drum": dict(src="war_drum", title="Christmas Drum Roll.wav", **fs("Teaganbear", 672596), cut=(2.0, None), fade=(0.1, 0.25), level=("peak", -9)),
    "trap_spike": dict(src="trap_spike", title="Rat swatter #1", **bsb("1235", "rat-swatter-1"), cut=(0.22, 0.5), fade=(0.005, 0.2), level=("peak", -11),
                       layers=[dict(src="trap_spike_clack", title="Trap", **bsb("1234", "trap"), cut=(0.33, 0.55), fade=(0.005, 0.25), at=0.04, mix=-3)]),
    "fire_jar": dict(src="fire_jar", title="Breaking pot short", **fs("anna_bliss", 810043), cut=(0.68, 1.3), fade=(0.005, 0.6), level=("peak", -12),
                     # The low roar of a big fire gives the burst its body.
                     layers=[dict(src="fire_jar_flame", title="flame burst ignite bbq barbecue.flac", **fs("kyles", 637533), fade=(0.02, 0.4), at=0.08, mix=-3),
                             dict(src="hearth_roar", title="Big Branching Fire #1", **bsb("0987", "big-branching-fire-1"), cut=(3.3, 0.9), fade=(0.08, 0.5), fx=f"{pitch(0.8)},{low(5)}", at=0.06, mix=-6)]),
    "festival": dict(src="festival", title="yay.wav", **fs("dr_skitz", 353923), cut=(0, 3.3), fade=(0.02, 1.0), level=("peak", -10),
                     layers=[dict(src="festival_drum", title="mid low-tom tension hit sequence fx 12 inch Sonor Force 3007 Maple Rack.wav", **fs("CVLTIV8R", 809543), cut=(0.55, 2.8), fade=(0.005, 0.8), at=0.1, mix=-5)]),
    "pile_collect": dict(src="pile_collect", title="Shuffling Through Gold Coins on a Soft Surface.wav", **fs("The_Frisbee_of_Peace", 575584), cut=(3.28, 0.7), fade=(0.03, 0.25), level=("peak", -13)),
    # Battle moments, in layers: a launch, a flight where one fits, and an impact with a tail.
    # The mortar: a deep tube thump with the ring of the barrel, a falling whistle, then a heavy boom
    # with dirt raining down and a short echo. Two booms, so a barrage does not repeat itself.
    "mortar_launch": dict(src="mortar_launch", title="120mm Mortar Shell Shot 2", **fs("qubodup", 854478), cut=(0, 1.6), fade=(0.003, 0.6), fx=f"{hp(30)},{low(4, 80)}", post=SQUEEZE, level=("peak", -7),
                          layers=[dict(src="mortar_ring", title="ANI Big Pipe Hit", **fs("ani_music", 244983), fade=(0, 0.4), fx=f"{pitch(0.62)},{lp(3000)}", at=0.0, mix=-9)]),
    "mortar_whistle": dict(src="mortar_whistle", title="FX swanee whistle down.wav", **fs("v0idation", 497093), cut=(0.3, 0.5), fade=(0.06, 0.12), fx=f"{pitch(0.8)},{hp(400)},{lp(6000)}", level=("peak", -16)),
    "mortar_boom": dict(src="mortar_boom", title="Explosion_Debris_Short_Stereo.wav", **fs("Nox_Sound", 560510), cut=(0, 1.9), fade=(0.002, 0.8), fx=low(5, 70), post=f"{echo(0.5, '150|330', '0.22|0.12')},{SQUEEZE}", level=("peak", -5),
                        layers=[dict(src="mortar", title="Explosion #2", **bsb("1808", "explosion-2"), at=0.0, mix=-4),
                                dict(src="mortar_dirt", title="Gravel Stone Dirt Debris Falling Small 1 12", **fs("Sheyvan", 569745), cut=(1.0, 1.6), fade=(0.05, 0.6), fx=hp(200), at=0.2, mix=-10)]),
    "mortar_boom_2": dict(src="mortar_boom", title="Explosion_Debris_Short_Stereo.wav", **fs("Nox_Sound", 560510), cut=(7.95, 3.0), fade=(0.002, 1.2), fx=low(5, 70), post=f"{echo(0.5, '170|360', '0.2|0.1')},{SQUEEZE}", level=("peak", -5),
                          layers=[dict(src="mortar", title="Explosion #2", **bsb("1808", "explosion-2"), fx=pitch(0.9), at=0.0, mix=-5),
                                  dict(src="mortar_dirt", title="Gravel Stone Dirt Debris Falling Small 1 12", **fs("Sheyvan", 569745), cut=(1.4, 1.6), fade=(0.05, 0.6), fx=hp(200), at=0.25, mix=-10)]),
    # The archer tower: a short creak of the drawn bow, the twang of the string, a whoosh past, and a
    # thunk in a body or a spark off armour.
    "bow_loose": dict(src="bow_creak", title="Bow Drawn", **fs("Paveroux", 490556), cut=(1.52, 0.14), fade=(0.02, 0.03), fx=hp(150), level=("peak", -11),
                      layers=[dict(src="bow_twang", title="Longbow Release 2.wav", **fs("saturdaysoundguy", 394179), cut=(0.08, None), fade=(0.002, 0.08), at=0.1, mix=12),
                              dict(src="arrow_shot", title="Archery", **bsb("0549", "archery"), cut=(0.6, 0.38), fade=(0.005, 0.1), at=0.1, mix=8)]),
    "arrow_whoosh": dict(src="arrow_whoosh", title="S27-05 Five arrows whoosh by.wav", **fs("craigsmith", 675821), cut=(0.27, 0.45), fade=(0.05, 0.12), fx=hp(250), level=("peak", -16)),
    "arrow_thunk": dict(src="arrow_thunk", title="ARROW_WOOD_IMPACT_SINGLE_ARCHERY_01.wav", **fs("JoeDinesSound", 534956), cut=(0.08, 0.45), fade=(0.002, 0.15), level=("peak", -12),
                        layers=[dict(src="punch_7", title="Punch #7", **bsb("2462", "punch-7"), cut=(0, 0.25), fade=(0.002, 0.1), at=0.0, mix=-8)]),
    "arrow_spark": dict(src="sword_hit", title="Sword_Clash (7).wav", **fs("JohnBuhr", 326868), cut=(0, 0.35), fade=(0.001, 0.2), fx=f"{pitch(1.35)},{hp(1500)}", level=("peak", -15),
                        layers=[dict(src="arrow_thunk", title="ARROW_WOOD_IMPACT_SINGLE_ARCHERY_01.wav", **fs("JoeDinesSound", 534956), cut=(0.08, 0.2), fade=(0.002, 0.08), at=0.0, mix=-6)]),
    # The air post's bolt thrower: a crossbow with a lower crossbow under it, and a heavy bolt landing.
    "bolt_shot": dict(src="bolt", title="Crossbow Firing and Hitting Target", **fs("Ali_6868", 384919), cut=(0, 0.45), fade=(0.002, 0.15), fx=low(3), level=("peak", -10),
                      layers=[dict(src="tower_shot", title="Crossbow Shot.wav", **fs("spookymodem", 249810), cut=(0.5, 0.6), fade=(0.005, 0.2), fx=pitch(0.8), at=0.0, mix=-5)]),
    "bolt_hit": dict(src="bolt", title="Crossbow Firing and Hitting Target", **fs("Ali_6868", 384919), cut=(0.66, 0.5), fade=(0.002, 0.2), level=("peak", -11),
                     layers=[dict(src="punch_6", title="Punch #6", **bsb("2461", "punch-6"), cut=(0.03, 0.3), fade=(0.002, 0.12), fx=pitch(0.85), at=0.0, mix=-6)]),
    # Troop blows by what strikes: an edge, a club or fist of clay and stone, or claws.
    "blade_hit": dict(src="blade_cut", title="Sword That Cuts", **bsb("0127", "sword-that-cuts"), cut=(0.08, 0.5), fade=(0.003, 0.2), level=("peak", -11),
                      layers=[dict(src="blade_sword", title="Sword Hit", **fs("qubodup", 442769), cut=(0, 0.4), fade=(0.002, 0.2), fx=hp(800), at=0.0, mix=-7)]),
    "club_hit": dict(src="punch_6", title="Punch #6", **bsb("2461", "punch-6"), cut=(0.03, 0.45), fade=(0.002, 0.2), fx=f"{pitch(0.85)},{low(4)}", level=("peak", -10),
                     layers=[dict(src="club_wood", title="Wood Hitting wood.wav", **fs("worthahep88", 319213), cut=(1.22, 0.3), fade=(0.002, 0.15), at=0.0, mix=-4)]),
    "claw_hit": dict(src="claw_scratch", title="Clawing or Scratching at wood", **fs("Wigglesworth", 830466), cut=(3.3, 0.32), fade=(0.01, 0.12), fx=hp(300), level=("peak", -12),
                     layers=[dict(src="punch_7", title="Punch #7", **bsb("2462", "punch-7"), cut=(0, 0.25), fade=(0.002, 0.1), fx=pitch(1.15), at=0.04, mix=-3)]),
    "unit_fall_2": dict(src="fall_2", title="Body Fall #2", **bsb("2453", "body-fall-2"), cut=(0.1, 0.9), fade=(0.005, 0.3), level=("peak", -12)),
    "unit_fall_heavy": dict(src="fall_5", title="Body fall #5", **bsb("2456", "body-fall-5"), cut=(0.72, 0.75), fade=(0.005, 0.3), fx=f"{pitch(0.85)},{low(4)}", level=("peak", -10)),
    # A building comes down: a wooden structure caving in, stones after it, and a low thud as it lands.
    "collapse_big": dict(src="collapse_wood", title="R29-04-Crashing Collapse of Wood Building.wav", **fs("craigsmith", 487142), cut=(0, 2.8), fade=(0.005, 1.2), fx=low(4), post=SQUEEZE, level=("peak", -6),
                         layers=[dict(src="res_stone", title="Fall of Stone", **bsb("1022", "fall-of-stone"), cut=(11.6, 3.0), fade=(0.01, 1.2), at=0.15, mix=-6),
                                 dict(src="fall_5", title="Body fall #5", **bsb("2456", "body-fall-5"), cut=(0.75, 0.4), fade=(0.005, 0.2), fx=pitch(0.7), at=0.0, mix=-2)]),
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
        if s.get("fx"):
            chain.append(s["fx"])
        graph = f"[0:a]{','.join(chain)}[out]"
    run(["ffmpeg", "-nostdin", "-v", "error", "-y", "-i", str(src), "-filter_complex", graph, "-map", "[out]",
         "-ac", ch, "-ar", "44100", "-c:a", "pcm_f32le", str(tmp)])


def measure(path, kind):
    """The peak or the RMS level in dBFS. astats reads the float samples as they are, so a peak
    over 0 dBFS after EQ or layering is measured right; volumedetect stops at 0."""
    err = subprocess.run(["ffmpeg", "-nostdin", "-i", str(path), "-af", "astats=measure_perchannel=none:measure_overall=Peak_level+RMS_level",
                          "-f", "null", "-"], capture_output=True, text=True).stderr
    key = "Peak level dB" if kind == "peak" else "RMS level dB"
    return float(re.search(key + r": (-?[\d.]+)", err).group(1))


def layered(raw, name, s, tmp, tmpdir):
    """Mixes each layer over the shaped piece in tmp, in place."""
    for i, layer in enumerate(s.get("layers", [])):
        part = tmpdir / f"{name}.layer{i}.wav"
        shaped(raw / f"{layer['src']}.ogg", layer, part)
        gain = measure(tmp, "peak") + layer["mix"] - measure(part, "peak")
        mixed = tmpdir / f"{name}.mixed.wav"
        delay = round(layer["at"] * 1000)
        run(["ffmpeg", "-nostdin", "-v", "error", "-y", "-i", str(tmp), "-i", str(part), "-filter_complex",
             f"[1:a]volume={gain:.2f}dB,adelay={delay}:all=1[l];[0:a][l]amix=inputs=2:duration=longest:normalize=0[out]",
             "-map", "[out]", "-c:a", "pcm_f32le", str(mixed)])
        mixed.replace(tmp)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("raw", help="folder with the downloaded recordings, one <src>.ogg each")
    ap.add_argument("--only", help="comma-separated sound names to build; the rest stay as they are")
    args = ap.parse_args()
    raw = pathlib.Path(args.raw).resolve()
    only = args.only.split(",") if args.only else list(SOUNDS)
    unknown = [n for n in only if n not in SOUNDS]
    if unknown:
        sys.exit(f"unknown sounds: {', '.join(unknown)}")
    OUT.mkdir(parents=True, exist_ok=True)
    tmpdir = ROOT / "build/sfx"
    tmpdir.mkdir(parents=True, exist_ok=True)
    report = {}
    for name in only:
        s = SOUNDS[name]
        src = raw / f"{s['src']}.ogg"
        tmp = tmpdir / f"{name}.wav"
        shaped(src, s, tmp)
        layered(raw, name, s, tmp, tmpdir)
        if s.get("post"):
            done = tmpdir / f"{name}.post.wav"
            run(["ffmpeg", "-nostdin", "-v", "error", "-y", "-i", str(tmp), "-af", s["post"], "-c:a", "pcm_f32le", str(done)])
            done.replace(tmp)
        kind, target = s["level"]
        gain = target - measure(tmp, kind)
        # A loop levelled by its average must not clip on its loudest crackle.
        gain = min(gain, -1.0 - measure(tmp, "peak"))
        out = OUT / f"{name}.ogg"
        run(["ffmpeg", "-nostdin", "-v", "error", "-y", "-i", str(tmp), "-af", f"volume={gain:.2f}dB",
             "-c:a", "libvorbis", "-q:a", "3", "-map_metadata", "-1", str(out)])
        report[name] = dict(gain_db=round(gain, 1), bytes=out.stat().st_size)
        print(f"{name:18} {kind} {target:>4} dB  gain {gain:+6.1f} dB  {out.stat().st_size // 1024:>4} KB")
    # amb_build is made from build_work, so it is remade only when build_work is.
    if "build_work" in only:
        derive()
    write_credits()
    print(json.dumps(dict(total_kb=sum(r["bytes"] for r in report.values()) // 1024)))


def effects(s):
    """The effects a sound went through, beyond the cut, the fades and the level, for CREDITS.md."""
    chains = " ".join([s.get("fx", ""), s.get("post", "")] + [p.get("fx", "") for p in s.get("layers", [])])
    named = {v for k, v in EFFECTS.items() if k + "=" in chains}
    if s.get("layers"):
        named.add("layered")
    return ", ".join(sorted(named)) or "none"


def write_credits():
    lines = [
        "# Sound credits",
        "",
        "Every file in this folder is made from CC0 recordings by `tools/audio/build_sfx.py`: cut, faded,",
        "levelled and converted to Ogg Vorbis. No file is synthesized. The Effects column names what",
        "else a file went through: layering with other recordings, pitch, EQ, compression or echo.",
        "",
        "The music is not in this repository. It is licensed from ELV Games: Music by pegonthetrack & ELVGames.",
        "",
        "| File | Title | Author | Source | Licence | Effects |",
        "|---|---|---|---|---|---|",
    ]
    for name, s in SOUNDS.items():
        fx = effects(s)
        for part in [s] + s.get("layers", []):
            title = part["title"].replace("|", "/")
            lines.append(f"| {name}.ogg | {title} | {part['author']} | {part['url']} | {part['licence']} | {fx} |")
    for name, s in DERIVED.items():
        lines.append(f"| {name}.ogg | {s['title']} | {s['author']} | {s['url']} | {s['licence']} | pitch |")
    (OUT / "CREDITS.md").write_text("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
