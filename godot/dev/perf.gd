extends Node
## Desktop measure of what a battle costs to draw: plays a defence fixture through main.gd with a
## stand-in bridge, still for half a second and then for a second and a half under a busy stretch
## of effects (every tower shooting, hits, a building falling, fighters falling), and prints the
## draw calls and primitives per frame.
## Run under xvfb-run with the opengl3 driver and --fixed-fps 60:
##   godot --path <proj> --rendering-driver opengl3 --resolution 540x1200 --fixed-fps 60 \
##     res://dev/perf.tscn -- --fixture res://dev/fixture_art_hero_defence_far.json

var main: Node3D
var fake: Fake
var frame := -1
var fixture := {}
## Where each actor stands, by id, from the fixture's poses.
var at := {}
## Frames of each stretch: [draw calls, primitives].
var still := []
var busy := []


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
	var path := "res://dev/fixture_art_hero_defence_far.json"
	var args := OS.get_cmdline_user_args()
	for i in args.size():
		if args[i] == "--fixture":
			path = args[i + 1]
	fixture = JSON.parse_string(FileAccess.get_file_as_string(path))
	fake = Fake.new()
	fixture["battle"] = true
	fake.at = fixture
	fake.cam = PackedFloat32Array(fixture.get("camera", []))
	fake.pose = PackedFloat32Array(fixture.get("poses", []))
	for j in fake.pose.size() / 9:
		at[int(fake.pose[j * 9])] = Vector3(fake.pose[j * 9 + 1], 0.0, fake.pose[j * 9 + 3])
	main = load("res://main.tscn").instantiate()
	main.bridge = fake
	add_child(main)


func _process(_delta: float) -> void:
	if not fake.up:
		return
	frame += 1
	# A second to settle, half a second still, then a second and a half busy.
	if frame >= 60 and frame < 90:
		still.append(_info())
	elif frame >= 90 and frame < 180:
		if frame % 6 == 0:
			_volley(frame)
		busy.append(_info())
	elif frame >= 180:
		_report("still", still)
		_report("busy", busy)
		get_tree().quit()


## Each tower, the mortar and the air post shoot at an actor; one in three volleys hurts and fells.
func _volley(f: int) -> void:
	var ids := at.keys()
	var k := f / 6
	var towers := {"s:1": 2, "s:2": 3, "s:3": 1, "s:4": 1, "s:5": 1}
	var n := 0
	for key in towers:
		var e = main.items.get(key)
		if e == null:
			continue
		var from: Vector3 = e.node.position
		var id: int = ids[(k + n) % ids.size()]
		var to: Vector3 = at[id]
		_fx([7, int(str(key).substr(2)), from.x, 1.6, from.z, towers[key], to.x, to.z, 0.3 if towers[key] != 2 else 0.7, id])
		n += 1
	var hurt: int = ids[k % ids.size()]
	_fx([1, hurt, 1, 1, 0, 0.8, 0, 0, 0, 0])
	if k % 3 == 0:
		_fx([5, 0, at[hurt].x, 0, at[hurt].z, 0.9, 0, 0, 0, 0])
	if f == 96:
		_fx([4, 8, 14, 0, 10, 2, 0, 0, 0, 0])


## Adds one effect, cut or padded to the record size fx.gd reads.
func _fx(a: Array) -> void:
	var stride: int = main.fx.STRIDE
	a.resize(stride)
	for i in a.size():
		if a[i] == null:
			a[i] = 0
	fake.queued.append_array(PackedFloat32Array(a))


func _info() -> Array:
	return [RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_DRAW_CALLS_IN_FRAME),
		RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_PRIMITIVES_IN_FRAME)]


func _report(name: String, frames: Array) -> void:
	var calls := 0
	var prims := 0
	var top := [0, 0]
	for i in frames:
		calls += i[0]
		prims += i[1]
		top = [maxi(top[0], i[0]), maxi(top[1], i[1])]
	var n := maxi(frames.size(), 1)
	print("PERF %s: draw calls avg %d max %d, primitives avg %d max %d" % [name, calls / n, top[0], prims / n, top[1]])
