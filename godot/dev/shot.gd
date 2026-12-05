extends Node
## Desktop check: shows main.tscn with dev/fixture.json (or the file after --fixture), saves a
## frame after --wait seconds to --out, and quits. Run under xvfb-run with the opengl3 driver.

var out := "user://shot.png"
var wait := 2.0
var main: Node


func _ready() -> void:
	var args := OS.get_cmdline_user_args()
	for i in args.size():
		if args[i] == "--out":
			out = args[i + 1]
		elif args[i] == "--wait":
			wait = float(args[i + 1])
		elif args[i] == "--fixture":
			ProjectSettings.set_setting("keepwell/fixture", args[i + 1])
	main = load("res://main.tscn").instantiate()
	add_child(main)
	await get_tree().create_timer(wait).timeout
	await RenderingServer.frame_post_draw
	get_viewport().get_texture().get_image().save_png(out)
	get_tree().quit()
