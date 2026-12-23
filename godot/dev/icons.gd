extends Node
## Renders the icons of buildings, troops, spells and traps from the game's own models, in the
## game's own clay light, on a transparent background: <out>/<name>.png, square.
##   godot --path godot --rendering-driver opengl3 res://dev/icons.tscn -- --out <dir> [--only a,b] [--size n]
## under xvfb-run, with the models in res://models. `python3 tools/ui/icons3d.py <dir>` installs
## them. The emblems (spells, the fire jar, the flame) come from tools/art/build.py by name.

## Pixels a side, unless --size says otherwise.
const SIZE := 512
const YAW := 38.0
const PITCH := 28.0
## How much of the frame a model fills.
const FILL := 0.94

## Icon name -> pieces [model, x, z]. Names match KwIcon. The goal buildings keep the names they
## had as stand-ins (belltower, yard, scriptorium, menhir).
const ICONS := {
	# Ember (level 3) is the first ring of dressed stone; the first level reads as rubble at 48 dp.
	"hall": [["hall_3", 0, 0], ["hearthflame", 0, 0]],
	"house": [["house_1", 0, 0]], "camp": [["camp_1", 0, 0]], "farm": [["farm_1", 0, 0]],
	"lumber": [["lumber_1", 0, 0]], "workshop": [["barracks_1", 0, 0]], "stoneworks": [["stoneworks_1", 0, 0]],
	"loft": [["loft", 0, 0]], "granary": [["granary_1", 0, 0]], "timberyard": [["timberyard_1", 0, 0]],
	"emberchest": [["emberchest_1", 0, 0]], "tower": [["tower_1", 0, 0]], "mortar": [["mortar", 0, 0]],
	"airpost": [["airpost_1", 0, 0]], "patrolpost": [["patrolpost_1", 0, 0]], "forge": [["forge_1", 0, 0]],
	"watermill": [["watermill", 0, 0]], "shrine": [["shrine_1", 0, 0]], "belltower": [["belltower_1", 0, 0]],
	"yard": [["trainingyard_1", 0, 0]], "scriptorium": [["scriptorium_1", 0, 0]], "menhir": [["standingstone_1", 0, 0]],
	"statue": [["keepsake_statue", 0, 0]], "fountain": [["keepsake_fountain", 0, 0]],
	"keepsakebanner": [["keepsake_banner", 0, 0]], "arch": [["keepsake_arch", 0, 0]],
	# A short run of wall: three posts and the two pieces that join them, as the village lays it.
	"wall": [["wall_1", 0, 0], ["wall_1_x", 0.5, 0], ["wall_1", 1, 0], ["wall_1_x", 1.5, 0], ["wall_1", 2, 0]],
	"wall2": [["wall_2", 0, 0], ["wall_2_x", 0.5, 0], ["wall_2", 1, 0], ["wall_2_x", 1.5, 0], ["wall_2", 2, 0]],
	"wall3": [["wall_3", 0, 0], ["wall_3_x", 0.5, 0], ["wall_3", 1, 0], ["wall_3_x", 1.5, 0], ["wall_3", 2, 0]],
	"wall4": [["wall_4", 0, 0], ["wall_4_x", 0.5, 0], ["wall_4", 1, 0], ["wall_4_x", 1.5, 0], ["wall_4", 2, 0]],
	# Armed, a spike pit is a mat of leaves that raiders cannot see; sprung, its stakes show, which
	# is what the player has to recognise at a glance.
	"spikepit": [["trap_spike_sprung", 0, 0]], "firejar": [["firejar", 0, 0]],
	"rallyhorn": [["rallyhorn", 0, 0]], "emberburst": [["emberburst", 0, 0]], "foglift": [["foglift", 0, 0]],
	"brute": [["clay_brute", 0, 0]], "archer": [["wicker_archer", 0, 0]], "barkshield": [["bark_shield", 0, 0]],
	"slinger": [["wicker_slinger", 0, 0]], "colossus": [["moss_colossus", 0, 0]], "ram": [["stone_ram", 0, 0]],
	"wisp": [["lantern_wisp", 0, 0]], "keeper": [["keeper", 0, 0]],
	# The animals that move in with the gifts (core/Gifts.kt).
	"friend_hedgehog": [["friend_hedgehog", 0, 0]], "friend_squirrel": [["friend_squirrel", 0, 0]], "friend_fox": [["friend_fox", 0, 0]],
	"friend_duckling": [["friend_duckling", 0, 0]], "friend_cat": [["friend_cat", 0, 0]], "friend_owl": [["friend_owl", 0, 0]],
	"friend_badger": [["friend_badger", 0, 0]], "friend_lamb": [["friend_lamb", 0, 0]], "friend_fawn": [["friend_fawn", 0, 0]],
	"friend_bear": [["friend_bear", 0, 0]],
}
## Rendered only when named: the lantern of the launcher icon, the splash and the store art
## (tools/art/store.py).
const EXTRA := {"lantern": [["lantern", 0, 0]]}
## Troops that share a body need poses that tell them apart: the clip, the moment of it (0 to 1)
## and the degrees the figure is turned.
const POSES := {
	"archer": ["Attack", 0.55, 50.0], "slinger": ["Attack", 0.35, 0.0],
}
## Icons drawn from the front rather than the village's corner view: flat emblems and figures.
const FRONT := {"rallyhorn": 0.0, "emberburst": 0.0, "foglift": 0.0}


func _ready() -> void:
	var out := "user://icons"
	var only := PackedStringArray()
	var size := SIZE
	var args := OS.get_cmdline_user_args()
	for i in args.size():
		if args[i] == "--out":
			out = args[i + 1]
		elif args[i] == "--only":
			only = args[i + 1].split(",")
		elif args[i] == "--size":
			size = int(args[i + 1])
	DirAccess.make_dir_recursive_absolute(out)
	# The game's own scene gives each model its materials (main.gd _fix).
	ProjectSettings.set_setting("keepwell/fixture", "res://dev/none.json")
	var main: Node = load("res://main.tscn").instantiate()
	add_child(main)
	await get_tree().process_frame
	var vp := SubViewport.new()
	vp.size = Vector2i(size, size)
	vp.transparent_bg = true
	vp.own_world_3d = true
	vp.msaa_3d = Viewport.MSAA_8X
	vp.render_target_update_mode = SubViewport.UPDATE_ALWAYS
	add_child(vp)
	var cam := Camera3D.new()
	cam.projection = Camera3D.PROJECTION_ORTHOGONAL
	vp.add_child(cam)
	cam.current = true
	var pieces := ICONS.duplicate()
	pieces.merge(EXTRA)
	for name in pieces:
		if not only.has(name) and not (only.is_empty() and ICONS.has(name)):
			continue
		var root := Node3D.new()
		vp.add_child(root)
		for piece in pieces[name]:
			var n: Node3D = main._instance(piece[0])
			if n == null:
				continue
			root.add_child(n)
			n.position = Vector3(piece[1], 0, piece[2])
			_strip(n, main)
			var pose: Array = POSES.get(name, ["Idle", 0.0, 0.0])
			n.rotation_degrees.y = pose[2]
			for ap in n.find_children("*", "AnimationPlayer", true, false):
				for clip in (ap as AnimationPlayer).get_animation_list():
					if clip.begins_with(pose[0]):
						ap.play(clip)
						ap.seek((ap as AnimationPlayer).get_animation(clip).length * pose[1], true)
						ap.pause()
		await get_tree().process_frame
		var yaw: float = FRONT.get(name, YAW)
		var basis := Basis.from_euler(Vector3(deg_to_rad(-PITCH), deg_to_rad(yaw), 0))
		var box := _seen(root, basis.inverse())
		var side := maxf(box.size.x, box.size.y) / FILL
		cam.size = side
		var c := box.get_center()
		cam.transform = Transform3D(basis, basis * Vector3(c.x, c.y, box.end.z + 5.0))
		cam.far = box.size.z + 20.0
		for k in 3:
			await get_tree().process_frame
		await RenderingServer.frame_post_draw
		var img := vp.get_texture().get_image()
		img.save_png("%s/%s.png" % [out, name])
		root.free()
	get_tree().quit()


## Takes the ground patch off: an icon stands on nothing.
func _strip(n: Node, main: Node) -> void:
	for mi in n.find_children("*", "MeshInstance3D", true, false):
		if main.patch_of.has((mi as MeshInstance3D).mesh):
			mi.free()


## The bounds of everything under [root], seen through the turned camera, vertex by vertex: the box
## of a turned box would be too big.
func _seen(root: Node3D, view: Basis) -> AABB:
	var first := true
	var box := AABB()
	for mi in root.find_children("*", "MeshInstance3D", true, false):
		var m := mi as MeshInstance3D
		var bones: Array[Transform3D] = []
		if m.skin != null:
			var sk := m.get_node(m.skeleton) as Skeleton3D
			for b in m.skin.get_bind_count():
				var at := m.skin.get_bind_bone(b)
				if at < 0:
					at = sk.find_bone(m.skin.get_bind_name(b))
				bones.append(sk.global_transform * sk.get_bone_global_pose(at) * m.skin.get_bind_pose(b))
		for s in m.mesh.get_surface_count():
			var arr := m.mesh.surface_get_arrays(s)
			var vs: PackedVector3Array = arr[Mesh.ARRAY_VERTEX]
			var bi = arr[Mesh.ARRAY_BONES]
			var step := maxi(vs.size() / 4000, 1)
			for i in range(0, vs.size(), step):
				var g: Vector3 = bones[bi[i * bi.size() / vs.size()]] * vs[i] if not bones.is_empty() else m.global_transform * vs[i]
				var p := view * g
				if first:
					box = AABB(p, Vector3.ZERO)
					first = false
				else:
					box = box.expand(p)
	return box
