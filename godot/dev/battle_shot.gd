extends Node
## Desktop check of the battle animations (battle.gd, fx.gd): plays scripted moments in the hero
## defence village through main.gd with a stand-in for the app's bridge, and saves bursts of frames
## for contact sheets. The poses follow ui/BattleScreen.kt (strikePhase, the fall) and the records
## follow ui/BattleFx.kt, so the timing is the app's. Run with --fixed-fps 30 under xvfb-run:
##   godot --path <proj> --rendering-driver opengl3 --resolution 540x1200 --fixed-fps 30 \
##     res://dev/battle_shot.tscn -- --out <dir> [--only mortar]

const FPS := 30.0
const STRIDE := 10
## ui/BattleFx.kt: a shot's flight, a fall's two puffs.
const FLIGHT := 0.3
const MORTAR_FLIGHT := 0.7
const FALL := 0.3
const BREAK := 1.0
## ui/BattleScreen.kt: the Attack clip's blow and the seconds round it.
const STRIKE := 0.55
const WIND_UP := 0.42
const FOLLOW_THROUGH := 0.45

var out := "user://battle"
var only := ""
var main: Node3D
var fake: Fake
var frame := -1
var end := 0
## name -> {start, end, cam, saves}
var moments := {}
## frame -> Array of Callables
var timeline := {}
## id -> {m, x, z, yaw, blows: [frames], died: frame, clip}
var cast := {}
var marker: MeshInstance3D


class Fake:
	var version := 1
	var at := {}
	var cam := PackedFloat32Array()
	var pose := PackedFloat32Array()
	var queued := PackedFloat32Array()
	var up := false

	func sceneVersion() -> int: return version
	func scene() -> String: return JSON.stringify(at)
	func camera() -> PackedFloat32Array: return cam
	func poses() -> PackedFloat32Array: return pose
	func fx() -> PackedFloat32Array:
		var f := queued
		queued = PackedFloat32Array()
		return f
	func shown(v: int) -> void: up = up or v >= 1
	func mark(_s: String) -> void: pass
	func firstFrame() -> void: pass
	func problem(t: String) -> void: push_warning(t)


func _ready() -> void:
	var args := OS.get_cmdline_user_args()
	for i in args.size():
		if args[i] == "--out":
			out = args[i + 1]
		elif args[i] == "--only":
			only = args[i + 1]
	DirAccess.make_dir_recursive_absolute(out)
	var f := FileAccess.open("res://dev/fixture_art_hero_defence.json", FileAccess.READ)
	var s: Dictionary = JSON.parse_string(f.get_as_text())
	s.erase("poses")
	s.erase("camera")
	fake = Fake.new()
	fake.at = s
	_script()
	var actors := []
	for id in cast:
		actors.append({"i": id, "m": cast[id].m})
	fake.at["actors"] = actors
	main = load("res://main.tscn").instantiate()
	main.bridge = fake
	add_child(main)


func _process(_delta: float) -> void:
	if not fake.up:
		_pose(0)
		fake.cam = moments.values()[0].cam
		return
	frame += 1
	for name in moments:
		var m: Dictionary = moments[name]
		if frame == m.start:
			fake.cam = m.cam
	_pose(frame)
	for c in timeline.get(frame, []):
		(c as Callable).call()
	for name in moments:
		var m: Dictionary = moments[name]
		if (only == "" or only == name) and m.saves.has(frame):
			await RenderingServer.frame_post_draw
			get_viewport().get_texture().get_image().save_png("%s/%s_%03d.png" % [out, name, frame - m.start])
	if frame >= end:
		get_tree().quit()


# --- The moments -------------------------------------------------------------------------------

func _script() -> void:
	# The mortar (s:1 at 13,13) turns to a wolf on the field, fires, and the shell lands on it.
	var w := 3001
	_actor(w, "fog_wolf", 15.8, 8.6, -35.0)
	_moment("mortar", 0, 80, [14.3, 10.6, -34, 35, 3.0, 40, 0, 0, 1, 1], [2, 10, 18, 20, 21, 22, 24, 27, 31, 35, 39, 41, 42, 44, 47, 51, 56, 64, 72, 79])
	_at(2, func(): _fx([8, 1, 0, 1, 0, w]))
	_shot(20, 1, Vector2(13, 13), 2, Vector2(15.8, 8.6), w, MORTAR_FLIGHT)
	_kill(20 + _frames(MORTAR_FLIGHT), w, Vector2(13, 13), 0.3)

	# A tower (s:3 at 13.5,17.5) and the air post (s:2 at 17.5,17.5) shoot at a wolf and bats.
	var v := 3002
	var bats := 3003
	_actor(v, "fog_wolf", 15.0, 20.0, -150.0)
	_actor(bats, "bat_swarm", 17.0, 20.6, -170.0)
	_moment("volley", 90, 160, [15.4, 19.0, 45, 35, 2.2, 40, 0, 0, 1, 1], [90, 98, 104, 108, 110, 111, 113, 115, 117, 119, 120, 122, 125, 128, 132, 136, 139, 141, 145, 150])
	_at(92, func(): _fx([8, 3, 0, 1, 0, v]); _fx([8, 2, 0, 1, 0, bats]))
	_shot(110, 3, Vector2(13.5, 17.5), 1, Vector2(15.0, 20.0), v, FLIGHT)
	_hurt(110 + _frames(FLIGHT), v, Vector2(13.5, 17.5))
	_shot(113, 2, Vector2(17.5, 17.5), 3, Vector2(17.0, 20.6), bats, FLIGHT)
	_hurt(113 + _frames(FLIGHT), bats, Vector2(17.5, 17.5))
	_shot(136, 3, Vector2(13.5, 17.5), 1, Vector2(15.0, 20.0), v, FLIGHT)
	_kill(136 + _frames(FLIGHT), v, Vector2(13.5, 17.5), 0.3)

	# A clay brute and a mire troll trade blows, a second apart.
	var brute := 3004
	var troll := 3005
	_actor(brute, "clay_brute", 19.4, 7.4, 90.0)
	_actor(troll, "mire_troll", 20.3, 7.4, -90.0)
	cast[brute].blows = [182, 212, 242]
	cast[troll].blows = [197, 227]
	var melee := []
	for n in range(176, 236, 2):
		melee.append(n)
	_moment("melee", 170, 240, [19.85, 7.6, 45, 35, 1.3, 40, 0, 0, 1, 1], melee)
	for b in cast[brute].blows:
		_blow(b, brute, troll, 1.0, false)
	for b in cast[troll].blows:
		_blow(b, troll, brute, 1.0, false)

	# The Keeper (raised health bar: the red bar is where ui/BattleScreen.kt draws it) strikes a wolf.
	var keeper := 1000
	var prey := 3006
	_actor(keeper, "keeper", 8.0, 16.4, 90.0)
	_actor(prey, "fog_wolf", 8.75, 16.4, -90.0)
	cast[keeper].blows = [268]
	var k := []
	for n in range(252, 290, 2):
		k.append(n)
	_moment("keeper", 250, 290, [8.4, 16.6, 45, 35, 1.2, 40, 0, 0, 1, 1], k)
	_blow(268, keeper, prey, 1.0, true)
	cast[prey].died = 268
	_at(268 + _frames(FALL), func(): _fx([5, prey, 8.75, 0, 16.4, 0.41]))
	_at(268 + _frames(BREAK), func(): _fx([5, prey, 8.75, 0, 16.4, 0.65]))
	_at(250, _bar.bind(keeper, 1.05))
	_at(289, _bar.bind(keeper, -1.0))

	# A house (s:8 at 14,10) and a wall tile come down.
	_moment("collapse", 300, 360, [13.3, 10.6, 45, 35, 2.4, 40, 0, 0, 1, 1], [300, 301, 302, 304, 306, 309, 312, 315, 319, 323, 328, 334, 341, 349, 359])
	_at(301, func():
		_fx([4, 8, 14, 0, 10, 2])
		_fx([6, 0, 0, 0.3, 0, 0.1])
		_swap("s:8", "rubble_2"))
	_at(309, func():
		_fx([4, 0, 12.5, -1, 11.5, 1])
		_drop("wall:12:11"))

	# A spike trap (trap:3 at 15.5,6.5) snaps on a wolf; a fire jar (trap:0 at 18.5,10.5) bursts.
	var snared := 3007
	_actor(snared, "fog_wolf", 15.5, 6.5, 0.0)
	_moment("traps", 370, 420, [17.0, 8.6, 45, 35, 2.6, 40, 0, 0, 1, 1], [370, 372, 373, 374, 376, 379, 383, 390, 392, 393, 394, 396, 399, 403, 408, 414])
	_at(372, func():
		_fx([10, 3, 15.5, 1, 6.5, 0.5, 0])
		_swap("trap:3", "trap_spike_sprung"))
	_hurt(372, snared, Vector2(15.5, 7.5))
	_at(392, func():
		_fx([10, 0, 18.5, 1, 10.5, 1.5, 1])
		_fx([5, 0, 18.5, 0, 10.5, 1.2])
		_fx([6, 0, 0, 0.25, 0, 0.08])
		_swap("trap:0", "trap_fire_sprung"))
	end = 420


func _moment(name: String, start: int, stop: int, cam: Array, saves: Array) -> void:
	moments[name] = {"start": start, "end": stop, "cam": PackedFloat32Array(cam), "saves": saves}
	end = maxi(end, stop)


func _actor(id: int, m: String, x: float, z: float, yaw: float) -> void:
	cast[id] = {"m": m, "x": x, "z": z, "yaw": yaw, "blows": [], "died": -1}


func _at(f: int, c: Callable) -> void:
	if not timeline.has(f):
		timeline[f] = []
	timeline[f].append(c)


func _frames(seconds: float) -> int:
	return roundi(seconds * FPS)


## A shot as BattleFx.launch sends it: from the shooter, at the target, landing [flight] later.
func _shot(f: int, who: int, from: Vector2, kind: int, to: Vector2, target: int, flight: float) -> void:
	_at(f, func(): _fx([7, who, from.x, 1, from.y, kind, to.x, to.y, flight, target]))


## A blow landing on [id] from [from]: the flinch away from it.
func _hurt(f: int, id: int, from: Vector2) -> void:
	_at(f, func():
		var a: Dictionary = cast[id]
		var d := (Vector2(a.x, a.z) - from).normalized()
		_fx([1, id, d.x, 1, d.y, 1.0]))


## A killing blow: the flinch, the fall and its two puffs.
func _kill(f: int, id: int, from: Vector2, h: float) -> void:
	_hurt(f, id, from)
	cast[id].died = f
	var a: Dictionary = cast[id]
	_at(f + _frames(FALL), func(): _fx([5, id, a.x, 0, a.z, h * 0.7 + 0.2]))
	_at(f + _frames(BREAK), func(): _fx([5, id, a.x, 0, a.z, h + 0.35]))


## A melee blow as BattleFx sends it on the tick: the striker's STRIKE and the target's HURT.
func _blow(f: int, who: int, target: int, heavy: float, keeper: bool) -> void:
	var a: Dictionary = cast[who]
	_at(f, func(): _fx([9, who, a.x, 1, a.z, heavy, 1.0 if keeper else 0.0]))
	_hurt(f, target, Vector2(a.x, a.z))


# --- Poses, as ui/BattleScreen.kt places them --------------------------------------------------

func _pose(f: int) -> void:
	var p := PackedFloat32Array()
	var t := f / FPS
	for id in cast:
		var a: Dictionary = cast[id]
		if a.died >= 0 and f >= a.died:
			var since: float = (f - a.died) / FPS
			var k := clampf(since / FALL, 0.0, 1.0)
			var b := (since - FALL) / 0.16
			var bounce := sin(b * PI) * 9.0 if b >= 0.0 and b <= 1.0 else 0.0
			var sink := maxf(since - BREAK + 0.1, 0.0) * 3.0
			p.append_array([id, a.x, -minf(sink, 0.6), a.z, a.yaw, -(86.0 * k * k - bounce), 1 if since < BREAK + 0.12 else 0, -1, 0])
			continue
		var clip := 0
		var time: float = t + id * 0.61
		if not a.blows.is_empty():
			var last := -1000.0
			var next := 1000.0
			for b in a.blows:
				var bt: float = b / FPS
				if bt <= t:
					last = bt
				elif next > 999.0:
					next = bt
			var ph := _phase(t - last, next - t, 1.0)
			if ph >= 0.0:
				clip = 2
				time = ph
		p.append_array([id, a.x, 0, a.z, a.yaw, 0, 1, clip, time])
	fake.pose = p
	if marker != null:
		var n = main.actors.get(marker.get_meta("id"))
		if n != null and is_instance_valid(n.node):
			marker.global_position = (n.node as Node3D).global_position + Vector3(0, marker.get_meta("h"), 0)


## ui/BattleScreen.kt strikePhase, or -1 when the fighter is between blows and stands.
func _phase(since: float, until: float, cooldown: float) -> float:
	var wind := minf(WIND_UP, cooldown * 0.45)
	var follow := minf(FOLLOW_THROUGH, cooldown * 0.45)
	if until <= 0.0:
		return STRIKE
	if until < wind:
		return STRIKE * (1.0 - until / wind)
	if since < follow:
		return STRIKE + (1.0 - STRIKE) * (since / follow)
	return -1.0


## A thin red bar at [h] over actor [id]: where the overlay's health bar sits; h < 0 removes it.
func _bar(id: int, h: float) -> void:
	if h < 0.0:
		if marker != null:
			marker.queue_free()
			marker = null
		return
	marker = MeshInstance3D.new()
	var box := BoxMesh.new()
	box.size = Vector3(0.5, 0.05, 0.05)
	marker.mesh = box
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.albedo_color = Color(0.85, 0.2, 0.15)
	marker.material_override = m
	marker.rotation_degrees.y = 45.0
	marker.set_meta("id", id)
	marker.set_meta("h", h)
	main.add_child(marker)


# --- The bridge's queue ------------------------------------------------------------------------

func _fx(a: Array) -> void:
	var r := PackedFloat32Array(a)
	r.resize(STRIDE)
	for i in range(a.size(), STRIDE):
		r[i] = 0.0
	fake.queued.append_array(r)


func _swap(key: String, model: String) -> void:
	for it in fake.at["items"]:
		if it["k"] == key:
			it["m"] = model
	fake.version += 1


func _drop(key: String) -> void:
	fake.at["items"] = fake.at["items"].filter(func(it): return it["k"] != key)
	fake.version += 1
