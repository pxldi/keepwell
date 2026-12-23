extends Node
## Desktop check of marks.gd: a defence fixture with bars, rings, sparks and two pins, drawn while
## the camera pans and shakes, through main.gd with a stand-in bridge. It fails when a label is not
## over its spot in the frame that was drawn. Run with --fixed-fps 60 under xvfb-run:
##   godot --path <proj> --rendering-driver opengl3 --resolution 540x1200 --fixed-fps 60 \
##     res://dev/marks_shot.tscn -- --out <dir>

const Fake := preload("res://dev/stand_in.gd")
## The pins' picture, in pixels: a plain magenta tile the check can find in the frame.
const TILE := 24
## Where the first pin stands, clear of every building's roof on screen.
const SPOT := Vector3(16.0, 3.0, 16.0)

var out := "user://marks"
var main: Node3D
var fake: Fake
var frame := -1
var worst := 0.0
var checked := 0


func _ready() -> void:
	var args := OS.get_cmdline_user_args()
	for i in args.size():
		if args[i] == "--out":
			out = args[i + 1]
	DirAccess.make_dir_recursive_absolute(out)
	fake = Fake.new()
	fake.at = JSON.parse_string(FileAccess.get_file_as_string("res://dev/fixture_art_hero_defence.json"))
	fake.at["battle"] = true
	fake.pose = PackedFloat32Array(fake.at.get("poses", []))
	_look(0)
	var px := PackedByteArray()
	for i in TILE * TILE:
		px.append_array([255, 0, 255, 255])
	fake.pixels = {1: px}
	fake.pin_list = PackedFloat32Array([1, 1, TILE, TILE, SPOT.x, SPOT.y, SPOT.z, -1, 0, 0, 1, 1])
	fake.pin_version = 1
	main = load("res://main.tscn").instantiate()
	main.bridge = fake
	add_child(main)


## The camera on frame [f]: a fast pan across the village.
func _look(f: int) -> void:
	fake.cam = PackedFloat32Array([15.0 + f * 0.12, 17.0 - f * 0.05, 45, 35, 9.0, 40, 0, 0, 1, 1])


func _process(_delta: float) -> void:
	if not fake.up:
		return
	frame += 1
	_look(frame)
	var ids := []
	for j in fake.pose.size() / 9:
		ids.append(int(fake.pose[j * 9]))
	var m := PackedFloat32Array()
	for i in ids.size():
		m.append_array([1, ids[i], 0, 1.2, 0, 0.5, 1.0 - i / float(ids.size()), 0, 0, 0xD03540 if i % 2 else 0x35B588])
	m.append_array([1, -1, 13.0, 2.1, 13.0, 1.4, 0.45, 0, 0, 0xD03540])
	m.append_array([2, -1, 14, 0, 10, 2.5, 0.13, 0, 0, 0xD03540])
	m.append_array([2, -1, 18, 0, 20, 0.5, 0.15, 0.7, 0.06, 0xFFCB47])
	if not ids.is_empty():
		m.append_array([3, ids[0], 0, 0, 0, 2.5, 0.26, 0.5, 0.05, 0xB3A6C4])
	fake.mark_list = m
	if frame == 5:
		_fx([6, 0, 0, 0.6, 0, 0.3])
		_fx([11, 0, 17, 0, 19, 3.0, 0.4, 0, 0xFFCB47, 0.6])
		_fx([11, 1, 20, 0.25, 18, 1.1, 0.35, 0.32, 0x6CE9CE, 0.6])
		_fx([12, 14, 12, 0.6, 18, 60, 0xFFCB47, 0xFFE08A, 0xFF6F61, 0.7])
		_fx([12, 112, 15, 0.6, 21, 60, 0x8ECB6A, 0x5FA85B, 0xC7E68A, 0.7])
		_fx([12, 212, 20, 0.1, 14, 70, 0xF7F1E6, 0xE6DCCB, 0xFFFFFF, 0.9])
	if frame > 40:
		print("MARKS %d frames, label at most %.2f px off its spot" % [checked, worst])
		get_tree().quit(0 if checked > 20 and worst <= 1.0 else 1)
		return
	await RenderingServer.frame_post_draw
	var img := get_viewport().get_texture().get_image()
	_check(img)
	if frame in [8, 14, 22]:
		img.save_png("%s/marks_%02d.png" % [out, frame])


## Finds the magenta tile in [img] and measures it against the spot under the camera that drew it.
func _check(img: Image) -> void:
	var want: Vector2 = main.cam.unproject_position(SPOT)
	var lo := Vector2(INF, INF)
	var hi := Vector2(-INF, -INF)
	for x in range(maxi(int(want.x) - 60, 0), mini(int(want.x) + 60, img.get_width())):
		for y in range(maxi(int(want.y) - 60, 0), mini(int(want.y) + 60, img.get_height())):
			var c := img.get_pixel(x, y)
			if c.r > 0.95 and c.g < 0.05 and c.b > 0.95:
				lo = lo.min(Vector2(x, y))
				hi = hi.max(Vector2(x + 1, y + 1))
	if hi.x - lo.x == TILE:
		checked += 1
		worst = maxf(worst, ((lo + hi) / 2.0).distance_to(want))


func _fx(a: Array) -> void:
	var r := PackedFloat32Array(a)
	r.resize(main.fx.STRIDE)
	fake.queued.append_array(r)
