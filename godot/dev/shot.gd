extends Node
## Desktop check: shows main.tscn with dev/fixture.json (or the file after --fixture), saves a
## frame after --wait seconds to --out, and quits. Run under xvfb-run with the opengl3 driver.
## --burst N saves N frames instead, --every K frames apart, as <out>_00.png, <out>_01.png and on,
## to see motion; give --fixed-fps 30 too, so the frames are evenly spaced in game time.

var out := "user://shot.png"
var wait := 2.0
var burst := 0
var every := 2
var main: Node


func _ready() -> void:
	var args := OS.get_cmdline_user_args()
	for i in args.size():
		if args[i] == "--out":
			out = args[i + 1]
		elif args[i] == "--wait":
			wait = float(args[i + 1])
		elif args[i] == "--burst":
			burst = int(args[i + 1])
		elif args[i] == "--every":
			every = maxi(int(args[i + 1]), 1)
		elif args[i] == "--fixture":
			ProjectSettings.set_setting("keepwell/fixture", args[i + 1])
	main = load("res://main.tscn").instantiate()
	add_child(main)
	# A fixture may pose its actors ("poses", as stage/Scene.kt Poses packs them). The models load
	# on other threads, so the poses go on every frame until the shot.
	var poses := PackedFloat32Array(_fixture().get("poses", []))
	var end := Time.get_ticks_msec() + int(wait * 1000)
	while Time.get_ticks_msec() < end:
		await get_tree().process_frame
		if not poses.is_empty():
			main.apply_poses(poses)
	if burst <= 0:
		await RenderingServer.frame_post_draw
		get_viewport().get_texture().get_image().save_png(out)
		get_tree().quit()
		return
	var stem := out.get_basename()
	for n in burst:
		for k in every:
			await get_tree().process_frame
			if not poses.is_empty():
				main.apply_poses(poses)
		await RenderingServer.frame_post_draw
		get_viewport().get_texture().get_image().save_png("%s_%02d.png" % [stem, n])
	get_tree().quit()


func _fixture() -> Dictionary:
	var f := FileAccess.open(ProjectSettings.get_setting("keepwell/fixture", "res://dev/fixture.json"), FileAccess.READ)
	if f == null:
		return {}
	var s = JSON.parse_string(f.get_as_text())
	return s if s is Dictionary else {}
