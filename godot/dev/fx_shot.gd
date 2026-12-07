extends Node
## Desktop check of fx.gd: plays a scripted battle moment through main.gd with a stand-in for the
## app's bridge, and saves chosen frames. Run with --fixed-fps 30 under xvfb-run:
##   godot --path <proj> --rendering-driver opengl3 --resolution 540x1200 --fixed-fps 30 \
##     res://dev/fx_shot.tscn -- --out <dir>

var out := "user://fx"
var main: Node3D
var fake: Fake
var frame := -1
## Frames after the scene is up to save, by name.
var saves := {}
var end := 0


## Answers main.gd's calls as stage/Bridge.kt does, from the timeline below.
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
	DirAccess.make_dir_recursive_absolute(out)
	fake = Fake.new()
	fake.at = {
		"items": [
			{"k": "ground", "m": "field", "p": [0, 0, 0]},
			{"k": "s:0", "m": "bigtent", "p": [9, 0, 7.5]},
			{"k": "s:1", "m": "house_1", "p": [6, 0, 7.5]},
			{"k": "s:2", "m": "tower_1", "p": [11, 0, 11]},
			{"k": "wall:12:11", "m": "wall_1", "p": [12.5, 0, 11.5]},
			{"k": "wall:12:12", "m": "wall_1", "p": [12.5, 0, 12.5]},
			{"k": "wall.z:12:11", "m": "wall_1_z", "p": [12.5, 0, 12]},
		],
		"actors": [{"i": 1, "m": "clay_brute"}, {"i": 2, "m": "rot_imp"}, {"i": 3, "m": "wicker_archer"}],
	}
	fake.cam = PackedFloat32Array([9.65, 10.35, 45, 35, 4.6, 40, 0, 0, 1, 1])
	main = load("res://main.tscn").instantiate()
	main.bridge = fake
	add_child(main)
	for n in [0, 1, 2, 3, 4, 6]:
		saves[15 + n] = "hurt_%02d" % n
	for n in [0, 1, 2, 4]:
		saves[30 + n] = "hit_%02d" % n
	for n in [-1, 0, 2, 4, 7, 11, 16, 24, 34]:
		saves[45 + n] = "raze_%02d" % (n + 1)
	for n in [0, 3, 6, 9, 12, 16, 22]:
		saves[100 + n] = "death_%02d" % n
	for n in [-1, 0, 3, 6, 10, 16]:
		saves[150 + n] = "main_%02d" % (n + 1)
	for n in [0, 4, 8]:
		saves[200 + n] = "wall_%02d" % n
	end = 220


func _process(_delta: float) -> void:
	if not fake.up:
		_pose(0)
		return
	frame += 1
	_pose(frame)
	_timeline(frame)
	if saves.has(frame):
		var name: String = saves[frame]
		await RenderingServer.frame_post_draw
		get_viewport().get_texture().get_image().save_png("%s/%s.png" % [out, name])
	if frame >= end:
		get_tree().quit()


## The actors: a brute and an imp trade blows, the archer stands by. The imp falls at frame 100.
func _pose(f: int) -> void:
	var t := f / 30.0
	var p := PackedFloat32Array()
	p.append_array([1, 8.2, 0, 9.6, 90, 0, 1, 2, fmod(t, 1.0)])
	var tilt := 0.0 if f < 100 else -minf((f - 100) / 30.0 * 300.0, 85.0)
	p.append_array([2, 9.0, 0, 9.6, -90, tilt, 1, 2 if f < 100 else -1, fmod(t + 0.5, 1.0)])
	p.append_array([3, 10.0, 0, 11.6, -60, 0, 1, 0, t])
	fake.pose = p


func _timeline(f: int) -> void:
	match f:
		15:
			_fx([1, 1, -1, 1, 0, 1.0])
		30:
			_fx([2, 1, 6, 1, 7.5, 0.8])
		45:
			_fx([4, 1, 6, 0, 7.5, 2, 6, 0, 0, 0.3, 0, 0.1])
			_swap("s:1", "rubble_2")
		100:
			_fx([1, 2, 1, 1, 0, 1.0])
		107:
			_fx([5, 2, 9.0, 0, 9.6, 0.8])
		150:
			_fx([4, 0, 9, 1, 7.5, 2, 6, 0, 0, 0.45, 0, 0.2])
			_swap("s:0", "rubble_2")
		200:
			_fx([4, 0, 12.5, -1, 12.5, 1])
			_drop("wall:12:12")
			_drop("wall.z:12:11")


## Takes records of the old six floats and pads each to main.fx.STRIDE.
func _fx(a: Array) -> void:
	for o in range(0, a.size(), 6):
		var r := PackedFloat32Array(a.slice(o, o + 6))
		r.resize(main.fx.STRIDE)
		fake.queued.append_array(r)


func _swap(key: String, model: String) -> void:
	for it in fake.at["items"]:
		if it["k"] == key:
			it["m"] = model
	fake.version += 1


func _drop(key: String) -> void:
	fake.at["items"] = fake.at["items"].filter(func(it): return it["k"] != key)
	fake.version += 1
