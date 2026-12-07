extends Node3D
## Draws the scene the app sends through the Keepwell plugin: models and boxes by key, posed
## actors, the hearth fire and the woods round the village. The app owns the game, the camera and every touch,
## so this script only renders. Run on a desktop without the plugin, it shows dev/fixture.json.

const Forest := preload("res://forest.gd")
const Fire := preload("res://fire.gd")
const Fx := preload("res://fx.gd")
const Battle := preload("res://battle.gd")
const Lamps := preload("res://lamps.gd")
const Daylight := preload("res://daylight.gd")
const Villagers := preload("res://villagers.gd")

## Clip names by the number the app sends in a pose.
const CLIPS := ["Idle", "Walk", "Attack", "Sit"]
## Floats per actor in a pose array: id, x, y, z, yaw, tilt, visible, clip, time.
const POSE := 9

var bridge: Object
var have := -1
var items := {}
var actors := {}
var scenes := {}
var meshes := {}
var colours := {}
var fixed := {}
var cel := ShaderMaterial.new()
## The models a campaign map's woods and cloud are planted from (_plant), by the part after the map's name.
const TUFTS := ["tuft_grass_a", "tuft_grass_b", "tuft_flower", "tuft_flower_red", "tuft_white"]
const PLANTED := {
	"trees": ["map_tree_leaf_a", "map_tree_leaf_b", "map_tree_leaf_c", "map_tree_pine_a", "map_tree_pine_b"] + TUFTS,
	"clouds": ["map_puff"],
}
## The grounds of the village and the battles, which are planted with tufts of grass and flowers.
const GROUNDS := ["ground", "field"]
## The tile materials of those grounds, drawn with godot/grass.gdshader.
const GRASS := ["turf", "turf_dark", "plot", "plot_dark"]
## The patches buildings stand on (tools/art/parts.py pad), drawn as soft footprints with
## godot/patch.gdshader in the colours of the ground beneath (_ground). Trodden grass is the turf a
## little darker and yellower; a farm's or a lumber yard's dug yard leans to the bare earth; a
## raider camp's trampled mud leans to the soil and is darker at the walls.
const PATCHES := {
	"patch": {"tone": Vector3(1.06, 0.92, 0.66), "earth": 0.0, "mud": 0.0, "lift": 1.02, "opacity": 0.75, "shade": 0.26},
	"patch_dirt": {"tone": Vector3(1.0, 1.0, 1.0), "earth": 0.7, "mud": 0.0, "lift": 1.1, "opacity": 0.85, "shade": 0.3},
	"patch_rot": {"tone": Vector3(1.0, 1.0, 1.0), "earth": 0.0, "mud": 0.6, "lift": 0.75, "opacity": 0.85, "shade": 0.45},
}
## Corner radius of a square patch, and how far every footprint fades out past its patch, in tiles.
const PATCH_CORNER := 0.35
const PATCH_GROW := 0.35
## The colours of a battle field by the palette the app names (core/Terrain.kt), over [GROUND]. Colours
## are sRGB; turf scales every grass tile from its own colour; foliage recolours the green of the
## tufts and the trees (ground.gdshaderinc) by foliage_mix; bare is the earth, mud or ash that
## breaks through the grass (grass.gdshader); dead is the share of tufts lying withered.
const GROUND := {
	"turf": Color("#4c8a34"), "warm": Vector3(1.09, 1.07, 0.88), "cool": Vector3(0.87, 0.93, 1.0),
	"bare": Color("#7a5232"), "bare_mix": 0.0, "soil": Color("#7a5232"),
	"foliage": Color("#4f9a35"), "foliage_mix": 0.0, "water": Color.WHITE, "desat": 0.0, "tint": Color.WHITE,
	"dead": 0.0, "dead_colour": Color("#8c7f62"),
}
const GROUND_PALETTES := {
	"meadow": {},
	# Round the wolf den: deep blue-green grass, moss and leaf litter, dark trees.
	"forest": {
		"turf": Color("#336a3d"), "warm": Vector3(1.05, 1.08, 0.92), "cool": Vector3(0.8, 0.9, 1.02),
		"bare": Color("#4d5530"), "bare_mix": 0.3, "soil": Color("#4e3a26"),
		"foliage": Color("#25603f"), "foliage_mix": 0.8, "tint": Color("#eaf2ef"),
	},
	# The high ground towards the blight: dry golden grass, sandy earth, trees turning.
	"heath": {
		"turf": Color("#a59a55"), "warm": Vector3(1.1, 1.05, 0.85), "cool": Vector3(0.9, 0.92, 0.97),
		"bare": Color("#a2875a"), "bare_mix": 0.5, "soil": Color("#8b6338"),
		"foliage": Color("#c79a3c"), "foliage_mix": 0.8, "dead": 0.15, "dead_colour": Color("#b49b6a"),
	},
	# The Drowned Marsh: dark olive grass, mud, murky water, a cooler light.
	"marsh": {
		"turf": Color("#5c6e3c"), "warm": Vector3(1.05, 1.05, 0.9), "cool": Vector3(0.86, 0.93, 0.98),
		"bare": Color("#4d4130"), "bare_mix": 0.6, "soil": Color("#463626"),
		"foliage": Color("#566c39"), "foliage_mix": 0.8, "water": Color("#a09a58"), "tint": Color("#eef2f2"),
		"dead": 0.12, "dead_colour": Color("#7d7350"),
	},
	# Where the blight has the land: sick grey-violet grass, ash, grey tufts, many of them dead.
	"blight": {
		"turf": Color("#6f6a7c"), "warm": Vector3(1.06, 1.02, 1.04), "cool": Vector3(0.9, 0.9, 1.0),
		"bare": Color("#86817f"), "bare_mix": 0.5, "soil": Color("#4a4048"),
		"foliage": Color("#6d6878"), "foliage_mix": 1.0, "water": Color("#a088b8"), "desat": 0.55,
		"tint": Color("#f2eef6"), "dead": 0.35, "dead_colour": Color("#8f8576"),
	},
}
## The corner and size in tiles of the map of tiles the tufts hide on (_block): the village and
## the battle fields with room round them.
const BLOCKED_AT := Vector4(-16.0, -16.0, 64.0, 64.0)
## The models whose nodes are kept while another scene shows (_drop), by the end of their name,
## besides the grounds: a campaign map's land, woods and cloud. Building them again after every
## battle planted thousands of trees, tufts and puffs while the map waited to show.
const KEEP := ["_ground", "_trees", "_clouds"]
## Those kept nodes, out of the tree, by signature (_sig).
var kept := {}
## Per campaign map, the places whose cloud has been cleared while this process ran.
var lifted := {}
## The campaign maps' land and cloud, which draw with their own shaders (tools/art/campaign.py).
var swaps := {}
## Each campaign map's land material, with that map's land picture (_land).
var lands := {}
var world: Node3D
var cam: Camera3D
## The woods round the open square of the village (forest.gd).
var forest: Node3D
## The battle's one-off effects (fx.gd).
var fx: Node3D
## The battle's towers, shots, blows, traps and collapses (battle.gd).
var battle: Node3D
## The lamps of the buildings habits live at (lamps.gd), from the scene's "lamps".
var lamps: Node3D
## The light of the time of day and the weather (daylight.gd), from the scene's "daylight".
var daylight: Node3D
## The villager of each habit (villagers.gd), from the scene's "villagers".
var villagers: Node3D
var sky: ShaderMaterial
var reported := false
## Imported materials by what they draw, so every model shares one ink and one material per colour.
var shared := {}
## The grass by the colour of the tile material it stands in for.
var grass := {}
## The tufts and their ink, swaying (godot/sway.gdshader).
var sway := ShaderMaterial.new()
var sway_ink := ShaderMaterial.new()
## The tufts on a campaign map, which no building hides, so they take no map of tiles.
var map_sway := ShaderMaterial.new()
var map_sway_ink := ShaderMaterial.new()
var blocked := Image.create(int(BLOCKED_AT.z), int(BLOCKED_AT.w), false, Image.FORMAT_R8)
var blocked_tex: ImageTexture
## The battle field's own materials, which take its palette (_ground). The village's ground never
## draws with them, so a raid's colours cannot stay on it.
var field_grass := {}
var field_cel := ShaderMaterial.new()
var field_sway := ShaderMaterial.new()
var field_sway_ink := ShaderMaterial.new()
var field_soil: BaseMaterial3D
## The footprint materials (PATCHES) by kind and patch size, and the one each patch mesh draws with.
var patches := {}
var patch_of := {}
## The palette on the field's materials now.
var palette := ""
## Frames a second. The engine drew at the display's rate and kept a phone busy on the idle village.
## A scene may name its own rate ("fps", as a battle does); any other draws at CALM_FPS, and at
## REST_FPS once the camera, the scene and the effects have kept still for REST_AFTER seconds. The
## flame, the grass and the trees move by TIME, so they keep their speed at either rate.
const CALM_FPS := 30
const REST_FPS := 20
const REST_AFTER := 3.0
var scene_fps := 0
## The scene is a battle (stage/Scene.kt battle): battle.gd moves the towers only then.
var in_battle := false
var still := 0.0
var last_camera := PackedFloat32Array()
## When the scene now waiting for its models was first seen, in msec, for the log of each swap.
var wait_from := 0


func _ready() -> void:
	if Engine.has_singleton("Keepwell"):
		bridge = Engine.get_singleton("Keepwell")
		bridge.mark("ready")
	_stage()
	if bridge == null:
		_fixture()


func _exit_tree() -> void:
	for n in kept.values():
		n.free()
	kept.clear()


func _stage() -> void:
	cel.shader = load("res://cel.gdshader")
	field_cel.shader = load("res://fieldcel.gdshader")
	for m in [sway, sway_ink, field_sway, field_sway_ink]:
		m.shader = load("res://sway.gdshader")
		m.set_shader_parameter("blocked_at", BLOCKED_AT)
	for m in [sway_ink, field_sway_ink]:
		m.set_shader_parameter("ink", true)
	for m in [map_sway, map_sway_ink]:
		m.shader = sway.shader
	map_sway_ink.set_shader_parameter("ink", true)
	for name in ["terrain", "mapcloud"]:
		var m := ShaderMaterial.new()
		m.shader = load("res://%s.gdshader" % name)
		swaps["cloud" if name == "mapcloud" else name] = m
	var env := Environment.new()
	# The radial background on canvas layer -1 shows wherever no ground is drawn.
	env.background_mode = Environment.BG_CANVAS
	env.background_canvas_max_layer = -1
	env.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
	env.ambient_light_color = Color.WHITE
	env.ambient_light_energy = 0.16
	env.tonemap_mode = Environment.TONE_MAPPER_LINEAR
	var we := WorldEnvironment.new()
	we.environment = env
	add_child(we)

	var layer := CanvasLayer.new()
	layer.layer = -1
	var rect := ColorRect.new()
	rect.set_anchors_preset(Control.PRESET_FULL_RECT)
	sky = ShaderMaterial.new()
	sky.shader = load("res://sky.gdshader")
	rect.material = sky
	layer.add_child(rect)
	add_child(layer)

	# The sun of the baked cel bands, from the upper left (tools/art/kit.py). It lights the
	# ground and the building patches and casts every shadow.
	var sun := DirectionalLight3D.new()
	sun.light_energy = 0.38
	sun.shadow_enabled = true
	sun.shadow_opacity = 0.55
	sun.shadow_blur = 1.5
	sun.shadow_bias = 0.03
	sun.shadow_normal_bias = 1.2
	sun.directional_shadow_mode = DirectionalLight3D.SHADOW_ORTHOGONAL
	sun.directional_shadow_max_distance = 110.0
	add_child(sun)
	sun.look_at_from_position(Vector3.ZERO, Vector3(0.45, -1.0, -0.75), Vector3.UP)

	cam = Camera3D.new()
	cam.projection = Camera3D.PROJECTION_ORTHOGONAL
	cam.keep_aspect = Camera3D.KEEP_HEIGHT
	add_child(cam)
	cam.current = true

	world = Node3D.new()
	add_child(world)
	fx = Fx.new()
	fx.main = self
	add_child(fx)
	battle = Battle.new()
	battle.main = self
	battle.fx = fx
	fx.battle = battle
	add_child(battle)
	forest = Forest.new()
	forest.main = self
	forest.fx = fx
	add_child(forest)
	lamps = Lamps.new()
	lamps.main = self
	add_child(lamps)
	daylight = Daylight.new()
	daylight.main = self
	daylight.sun = sun
	daylight.env = env
	add_child(daylight)
	villagers = Villagers.new()
	villagers.main = self
	add_child(villagers)


var warm_queue: Array[String] = []


func _process(delta: float) -> void:
	if bridge != null:
		var v: int = bridge.sceneVersion()
		var waiting := false
		if v != have:
			var s = JSON.parse_string(bridge.scene())
			if not (s is Dictionary):
				have = v
				bridge.shown(v)
			else:
				if wait_from == 0:
					wait_from = Time.get_ticks_msec()
				if _loaded(s):
					var t0 := Time.get_ticks_msec()
					apply_scene(s)
					# Set after the scene is in: a script error inside apply_scene leaves this
					# version unapplied, so the next frame tries again instead of keeping half a scene.
					have = v
					still = 0.0
					_shown_after_draw(v, t0 - wait_from, Time.get_ticks_msec() - t0)
					wait_from = 0
					if not reported and not items.is_empty():
						bridge.mark("loaded")
				else:
					waiting = true
		if not waiting:
			var c: PackedFloat32Array = bridge.camera()
			if c != last_camera:
				last_camera = c
				still = 0.0
			apply_camera(c)
			fx.shake(cam)
			apply_poses(bridge.poses())
			var f: PackedFloat32Array = bridge.fx()
			if not f.is_empty():
				still = 0.0
			fx.play(f)
			_prewarm()
	_springs(delta)
	_pace(delta)
	if bridge != null and not reported and not items.is_empty():
		reported = true
		# Tells the app once the first real scene is on screen, for the time to first frame.
		await RenderingServer.frame_post_draw
		bridge.firstFrame()


## Tells the app that scene version [param v] is on screen, once the frame with it is drawn. The
## first frame of a new map can stall while its shaders compile, and the app holds its veil until then.
## A debug build logs where the time went: waiting for models, building the scene, drawing it.
func _shown_after_draw(v: int, waited: int, built: int) -> void:
	var t0 := Time.get_ticks_msec()
	await RenderingServer.frame_post_draw
	bridge.shown(v)
	if OS.is_debug_build():
		print("Keepwell scene %d: models %d ms, build %d ms, first frame %d ms" % [v, waited, built, Time.get_ticks_msec() - t0])


## Sets the frame cap (CALM_FPS). A drop bounce or live actors count as movement, like the camera and the effects.
func _pace(delta: float) -> void:
	still += delta
	if not actors.is_empty() or items.values().any(func(e): return e.drop > 0.0):
		still = 0.0
	var fps := scene_fps if scene_fps > 0 else REST_FPS if still >= REST_AFTER else CALM_FPS
	if Engine.max_fps != fps:
		Engine.max_fps = fps


## Camera floats: target x, target z, yaw, pitch, half height, distance, and the rectangle of the
## window the view fills as left, top, width, height in fractions of the window. An eleventh float
## over 0 is a vertical field of view in degrees and makes the camera a perspective one that fills
## the window, as the campaign map has it.
func apply_camera(c: PackedFloat32Array) -> void:
	if c.size() < 10:
		return
	var yaw := deg_to_rad(c[2])
	var pitch := deg_to_rad(c[3])
	var back := Vector3(cos(pitch) * sin(yaw), sin(pitch), cos(pitch) * cos(yaw))
	var target := Vector3(c[0], 0.0, c[1])
	if c.size() > 10 and c[10] > 0.0:
		cam.projection = Camera3D.PROJECTION_PERSPECTIVE
		cam.fov = c[10]
		cam.near = 1.0
		cam.far = c[5] * 3.0
		cam.h_offset = 0.0
		cam.v_offset = 0.0
		cam.look_at_from_position(target + back * c[5], target, Vector3.UP)
		return
	cam.projection = Camera3D.PROJECTION_ORTHOGONAL
	var h: float = max(c[9], 0.01)
	var size := 2.0 * c[4] / h
	cam.size = size
	cam.near = 0.5
	cam.far = c[5] * 3.0
	cam.look_at_from_position(target + back * c[5], target, Vector3.UP)
	var vp := get_viewport().get_visible_rect().size
	var cx := c[6] + c[8] / 2.0
	var cy := c[7] + h / 2.0
	# A view may fill less than the window (the army's parade), so the camera is scaled to its
	# rectangle and shifted until the target sits at that rectangle's centre.
	cam.v_offset = -(0.5 - cy) * size
	cam.h_offset = -(cx - 0.5) * size * vp.x / max(vp.y, 1.0)


func apply_scene(s: Dictionary) -> void:
	var seen := {}
	var bank: Node3D = null
	# In a battle a building that falls comes down into its rubble, and a wall tile that breaks
	# sinks, instead of vanishing (battle.gd).
	var fight: bool = s.get("battle", false) == true
	for it in s.get("items", []):
		var key := str(it["k"])
		seen[key] = true
		var sig := _sig(it)
		var e = items.get(key)
		if e == null or e.sig != sig:
			var falls := fight and e != null and key.begins_with("s:") and str(it.get("m", "")).begins_with("rubble_")
			if falls and not kept.has(e.sig):
				battle.collapse(e.node)
			elif e != null:
				_drop(e)
			var n: Node3D = kept.get(sig)
			if n != null:
				kept.erase(sig)
			else:
				n = _make(it)
			if n == null:
				items.erase(key)
				continue
			world.add_child(n)
			e = {"node": n, "sig": sig, "drop": -1.0, "vel": 0.0, "sy": 1.0}
			# A building drops in with a bounce when it first shows or changes level; rubble heaps
			# up under the building that falls.
			if it.get("d", false):
				e.drop = 0.6
			elif falls:
				e.drop = 0.3
			items[key] = e
		elif it.get("d", false):
			var p: Array = it.get("p", [0, 0, 0])
			var old_pos: Vector3 = e.node.position
			if absf(old_pos.x - float(p[0])) > 0.01 or absf(old_pos.z - float(p[2])) > 0.01:
				e.drop = 0.82
				e.vel = 0.0
		_place(e, it)
		if str(it.get("m", "")).ends_with("_clouds"):
			_clear(e.node, str(it["m"]), s.get("clear", []))
			bank = e.node
	for key in items.keys():
		if not seen.has(key):
			if fight and str(key).begins_with("wall") and not kept.has(items[key].sig):
				battle.collapse(items[key].node)
			else:
				_drop(items[key])
			items.erase(key)
	if fight:
		battle.scan()
	if bank != null:
		_part(bank)

	var want := {}
	for a in s.get("actors", []):
		var id := int(a["i"])
		want[id] = true
		var old = actors.get(id)
		if old != null and old.model == a["m"]:
			continue
		if old != null:
			old.node.queue_free()
		var n := _instance(a["m"])
		if n == null:
			continue
		n.visible = false
		world.add_child(n)
		var player := n.find_child("AnimationPlayer", true, false) as AnimationPlayer
		if player != null:
			player.callback_mode_process = AnimationMixer.ANIMATION_CALLBACK_MODE_PROCESS_MANUAL
		actors[id] = {"node": n, "model": a["m"], "player": player, "clip": ""}
	for id in actors.keys():
		if not want.has(id):
			actors[id].node.queue_free()
			actors.erase(id)

	_backdrop(s)
	lamps.apply(s.get("lamps", {}))
	daylight.apply(s.get("daylight", {}))
	villagers.apply(s.get("villagers", []))
	_block(s.get("forest"))
	_ground(str(s.get("ground", "meadow")))
	scene_fps = int(s.get("fps", 0))
	in_battle = s.get("battle", false) == true
	_preload(s.get("preload", []))
	if OS.is_debug_build():
		var wrong := _verify(s)
		if not wrong.is_empty() and bridge != null:
			bridge.problem("%s; godot holds %s" % ["; ".join(wrong), ",".join(items.keys())])


## Takes item [e]'s node off the scene. A big model (KEEP) is kept out of the tree, so the next
## scene with it puts it back instead of building it again; any other node is freed.
func _drop(e: Dictionary) -> void:
	var model: String = e.sig.get_slice("|", 0)
	if not kept.has(e.sig) and (GROUNDS.has(model) or KEEP.any(func(k): return model.ends_with(k))):
		world.remove_child(e.node)
		kept[e.sig] = e.node
	else:
		e.node.queue_free()


## Starts a threaded load of every model in [names] (and its planted children) not loaded yet,
## and queues heavy KEEP models to be instantiated into [kept] one per idle frame.
func _preload(names: Array) -> void:
	var all: Array[String] = []
	for model in names:
		var m := str(model)
		all.append(m)
		for sub in _planted(m):
			all.append(str(sub))
	for model in all:
		var path := "res://models/%s.glb" % model
		if not scenes.has(model) and ResourceLoader.load_threaded_get_status(path) == ResourceLoader.THREAD_LOAD_INVALID_RESOURCE:
			if ResourceLoader.exists(path):
				ResourceLoader.load_threaded_request(path, "", false)
		if (GROUNDS.has(model) or KEEP.any(func(k): return model.ends_with(k))):
			var sig := "%s|0" % model
			if not kept.has(sig) and not warm_queue.has(model):
				warm_queue.append(model)


var warming := false


## Instantiates at most one ready heavy model from [warm_queue] into [kept] per frame, briefly
## drawing it as an invisible sub-pixel speck for one frame so Godot compiles its GLES3 shaders
## in the background before the player ever opens the campaign map.
func _prewarm() -> void:
	if not reported or warming or warm_queue.is_empty():
		return
	for i in warm_queue.size():
		var model := warm_queue[i]
		var sig := "%s|0" % model
		if kept.has(sig):
			warm_queue.remove_at(i)
			return
		var deps: Array = [model] + _planted(model)
		var ready := true
		for d in deps:
			var dm := str(d)
			if scenes.has(dm):
				continue
			var path := "res://models/%s.glb" % dm
			match ResourceLoader.load_threaded_get_status(path):
				ResourceLoader.THREAD_LOAD_LOADED:
					scenes[dm] = ResourceLoader.load_threaded_get(path)
				ResourceLoader.THREAD_LOAD_IN_PROGRESS:
					ready = false
				_:
					if ResourceLoader.exists(path):
						ResourceLoader.load_threaded_request(path, "", false)
						ready = false
		if ready:
			warm_queue.remove_at(i)
			var n := _instance(model)
			if n != null:
				_compile_shader(sig, n)
			return


func _compile_shader(sig: String, n: Node3D) -> void:
	warming = true
	n.position = Vector3(16.0, 0.0, 16.0)
	n.scale = Vector3(0.0001, 0.0001, 0.0001)
	world.add_child(n)
	await RenderingServer.frame_post_draw
	if is_instance_valid(n):
		if n.get_parent() == world:
			world.remove_child(n)
		n.position = Vector3.ZERO
		n.scale = Vector3.ONE
		if not kept.has(sig):
			kept[sig] = n
		else:
			n.queue_free()
	warming = false


## Hides the cloud of every campaign place in [open]. A place that opened since its map last
## showed, as after the battle that opened it, has its cloud lift and thin away; the first time a
## map shows, its open places are clear at once.
func _clear(clouds_node: Node, model: String, open: Array) -> void:
	var first := not lifted.has(model)
	var shown: Dictionary = lifted.get_or_add(model, {})
	for node in clouds_node.find_children("cloud_*", "Node3D", true, false):
		var c := node as Node3D
		var place := str(c.name).trim_prefix("cloud_")
		if not open.has(place) or not c.visible or c.has_meta("lifting"):
			continue
		if first or shown.has(place):
			c.visible = false
		else:
			c.set_meta("lifting", true)
			var t: Tween = c.create_tween().set_parallel().set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN)
			t.tween_property(c, "position:y", c.position.y + 6.0, 1.6)
			t.tween_property(c, "scale", Vector3(0.2, 0.2, 0.2), 1.6)
			t.chain().tween_callback(c.hide)
		shown[place] = true


## The way the campaign camera looks: down 41.5 degrees towards -z (ui/CampaignScene.kt CampaignMap).
const MAP_VIEW := Vector3(0.0, -0.6626, -0.7490)
## How far a puff is kept off a landmark on screen, in world units, for its sway and soft rim.
const PART_MARGIN := 0.5


## Hides every puff of a closed place's cloud that floats in front of an open place's landmark, as
## the camera sees it, so a bank never covers a place the owner can fight. A closed place's bank
## lay over its neighbour: the Imp camp's covered the Old Mill after the first win. A puff counts
## when its outline and the landmark's overlap on the view plane and its near side is nearer than
## the landmark's far side.
func _part(bank: Node3D) -> void:
	var up := Vector3(0.0, -MAP_VIEW.z, MAP_VIEW.y)
	var side := Vector3.RIGHT
	var marks := []
	for key in items:
		if not str(key).begins_with("lm.") or str(key).ends_with(".flag"):
			continue
		var box := _bounds(items[key].node)
		if box.size == Vector3.ZERO:
			continue
		var lo := Vector2(INF, INF)
		var hi := Vector2(-INF, -INF)
		var far := -INF
		for i in 8:
			var p := box.get_endpoint(i)
			var q := Vector2(p.dot(side), p.dot(up))
			lo = lo.min(q)
			hi = hi.max(q)
			far = maxf(far, p.dot(MAP_VIEW))
		marks.append({"lo": lo, "hi": hi, "far": far})
	for c in bank.find_children("cloud_*", "Node3D", true, false):
		var cloud := c as Node3D
		if not cloud.visible or cloud.has_meta("lifting"):
			continue
		for mmi in cloud.find_children("*", "MultiMeshInstance3D", false, false):
			var mm: MultiMesh = (mmi as MultiMeshInstance3D).multimesh
			if not mmi.has_meta("laid"):
				var laid := []
				for i in mm.instance_count:
					laid.append(mm.get_instance_transform(i))
				mmi.set_meta("laid", laid)
			var laid: Array = mmi.get_meta("laid")
			var to_world: Transform3D = (mmi as Node3D).global_transform
			for i in laid.size():
				var t: Transform3D = to_world * (laid[i] as Transform3D)
				var at := Vector2(t.origin.dot(side), t.origin.dot(up))
				# The puff is a unit sphere, so its half extent along a direction w is |basis^T w|.
				var reach := Vector2((t.basis.transposed() * side).length(), (t.basis.transposed() * up).length()) + Vector2(PART_MARGIN, PART_MARGIN)
				var near := t.origin.dot(MAP_VIEW) - (t.basis.transposed() * MAP_VIEW).length()
				var hide := false
				for m in marks:
					if near < m.far and at.x + reach.x > m.lo.x and at.x - reach.x < m.hi.x and at.y + reach.y > m.lo.y and at.y - reach.y < m.hi.y:
						hide = true
						break
				var own: Transform3D = laid[i]
				mm.set_instance_transform(i, Transform3D(Basis().scaled(Vector3.ZERO), own.origin) if hide else own)


## The world bounds of what [n] draws, leaving out its ground patch.
func _bounds(n: Node) -> AABB:
	var box := AABB()
	var first := true
	for mi in n.find_children("*", "MeshInstance3D", true, false):
		if str(mi.name).ends_with("patch"):
			continue
		var b: AABB = (mi as MeshInstance3D).global_transform * (mi as MeshInstance3D).get_aabb()
		box = b if first else box.merge(b)
		first = false
	return box


## The woods and the ground gradient behind the scene.
func _backdrop(s: Dictionary) -> void:
	var woods = s.get("forest")
	if woods is Dictionary:
		forest.show_open(float(woods["open"]), float(woods["size"]))
	else:
		forest.clear()

	var bg = s.get("bg")
	if bg is Array and bg.size() == 4:
		sky.set_shader_parameter("inner", Color(bg[0]))
		sky.set_shader_parameter("middle", Color(bg[1]))
		sky.set_shader_parameter("outer", Color(bg[2]))
		sky.set_shader_parameter("radius", float(bg[3]))


## Starts a threaded load of every model [s] needs that is not loaded yet, and says whether all are
## in. Loading on other threads keeps the frames coming, so shaders compile meanwhile.
func _loaded(s: Dictionary) -> bool:
	var ready := true
	var names := []
	for it in s.get("items", []):
		if it.has("m"):
			names.append(str(it["m"]))
			names.append_array(_planted(str(it["m"])))
	for a in s.get("actors", []):
		names.append(str(a["m"]))
	if s.get("forest") is Dictionary:
		names.append_array(Forest.KINDS)
	if not s.get("lamps", {}).is_empty():
		names.append("lantern")
	for model in names:
		if scenes.has(model):
			continue
		var path := "res://models/%s.glb" % model
		match ResourceLoader.load_threaded_get_status(path):
			ResourceLoader.THREAD_LOAD_LOADED:
				scenes[model] = ResourceLoader.load_threaded_get(path)
			ResourceLoader.THREAD_LOAD_IN_PROGRESS:
				ready = false
			_:
				if ResourceLoader.exists(path) and ResourceLoader.load_threaded_request(path, "", false) == OK:
					ready = false
	return ready


## The small models Godot plants on [model] (_plant).
func _planted(model: String) -> Array:
	if GROUNDS.has(model):
		return TUFTS
	return PLANTED.get(model.get_slice("_", 1), [])


## Marks every tile where a building, a site, a wall or a prop stands, so the tufts there hide
## (sway.gdshader). A tile counts when its centre lies inside a model's bounds. Tiles deep in the
## [woods] are marked too, since a tuft there would poke up through the forest's floor.
func _block(woods) -> void:
	if not items.values().any(func(e): return GROUNDS.has(e.sig.get_slice("|", 0))):
		return
	blocked.fill(Color.BLACK)
	if woods is Dictionary:
		var half := float(woods["open"]) / 2.0 + 1.5
		var mid := float(woods["size"]) / 2.0
		for x in blocked.get_width():
			for z in blocked.get_height():
				var at := Vector2(BLOCKED_AT.x + x + 0.5, BLOCKED_AT.y + z + 0.5) - Vector2(mid, mid)
				if maxf(absf(at.x), absf(at.y)) > half:
					blocked.set_pixel(x, z, Color.WHITE)
	for e in items.values():
		var root: Node3D = e.node
		if e.sig.begins_with("box|") or GROUNDS.has(e.sig.get_slice("|", 0)):
			continue
		var parts: Array = root.find_children("*", "GeometryInstance3D", true, false)
		parts.append(root)
		for part in parts:
			if not (part is MeshInstance3D or part is MultiMeshInstance3D):
				continue
			var box: AABB = (part as VisualInstance3D).global_transform * (part as VisualInstance3D).get_aabb()
			var x0 := maxi(ceili(box.position.x - BLOCKED_AT.x - 0.5), 0)
			var x1 := mini(floori(box.end.x - BLOCKED_AT.x - 0.5), blocked.get_width() - 1)
			var z0 := maxi(ceili(box.position.z - BLOCKED_AT.y - 0.5), 0)
			var z1 := mini(floori(box.end.z - BLOCKED_AT.y - 0.5), blocked.get_height() - 1)
			for x in range(x0, x1 + 1):
				for z in range(z0, z1 + 1):
					blocked.set_pixel(x, z, Color.WHITE)
	if blocked_tex == null:
		blocked_tex = ImageTexture.create_from_image(blocked)
		for m in [sway, sway_ink, field_sway, field_sway_ink]:
			m.set_shader_parameter("blocked", blocked_tex)
	else:
		blocked_tex.update(blocked)


## Puts palette [name] (GROUND_PALETTES) on the battle field's materials. Every scene sets one, and
## a scene that names none sets the meadow, so the field never keeps an old raid's colours.
func _ground(name: String) -> void:
	if name == palette:
		return
	palette = name
	var p: Dictionary = GROUND.duplicate()
	p.merge(GROUND_PALETTES.get(name, {}), true)
	# Each tile keeps its shade against the turf, in linear light, so the meadow is exactly today's.
	var scale: Color = (p["turf"] as Color).srgb_to_linear() / (GROUND["turf"] as Color).srgb_to_linear()
	for key in field_grass:
		var g: ShaderMaterial = field_grass[key]
		var own: Color = g.get_meta("own")
		var c := own.srgb_to_linear() * scale
		g.set_shader_parameter("base", Color(c.r, c.g, c.b).linear_to_srgb())
		g.set_shader_parameter("warm", p["warm"])
		g.set_shader_parameter("cool", p["cool"])
		g.set_shader_parameter("bare", p["bare"])
		g.set_shader_parameter("bare_mix", p["bare_mix"])
	if field_soil != null:
		field_soil.albedo_color = field_soil.get_meta("own") if name == "meadow" else p["soil"]
	# Every scene sets a palette, so the village's footprints take the meadow's and a raid's its own.
	for f: ShaderMaterial in patches.values():
		f.set_shader_parameter("turf", p["turf"])
		f.set_shader_parameter("bare", p["bare"])
		f.set_shader_parameter("soil", p["soil"])
	for m in [field_cel, field_sway, field_sway_ink]:
		m.set_shader_parameter("foliage", p["foliage"])
		m.set_shader_parameter("foliage_mix", p["foliage_mix"])
		m.set_shader_parameter("water_tint", p["water"])
		m.set_shader_parameter("desat", p["desat"])
		m.set_shader_parameter("tint", p["tint"])
	for m in [field_sway, field_sway_ink]:
		m.set_shader_parameter("dead", p["dead"])
		m.set_shader_parameter("dead_colour", p["dead_colour"])


## Checks in debug builds that every item of [s] has a live node in the tree with the item's model,
## and that nothing else is left. A miss here is a scene the app sent that is not on screen.
func _verify(s: Dictionary) -> PackedStringArray:
	var wrong := PackedStringArray()
	var keys := {}
	for it in s.get("items", []):
		var key := str(it["k"])
		if keys.has(key):
			wrong.append("item %s appears twice" % key)
		keys[key] = true
		var e = items.get(key)
		if e == null:
			if not it.has("m") or ResourceLoader.exists("res://models/%s.glb" % it["m"]):
				wrong.append("item %s has no node" % key)
		elif not is_instance_valid(e.node) or not e.node.is_inside_tree() or e.node.is_queued_for_deletion():
			wrong.append("item %s has a dead node" % key)
		elif e.sig != _sig(it):
			wrong.append("item %s shows %s, not %s" % [key, e.sig, _sig(it)])
		elif not (e.node as Node3D).visible:
			wrong.append("item %s is hidden" % key)
	for key in items:
		if not keys.has(key):
			wrong.append("node %s stayed after its item went" % key)
	return wrong


func apply_poses(p: PackedFloat32Array) -> void:
	for j in p.size() / POSE:
		var o := j * POSE
		var a = actors.get(int(p[o]))
		if a == null:
			continue
		var n: Node3D = a.node
		n.visible = p[o + 6] > 0.5
		n.position = Vector3(p[o + 1], p[o + 2], p[o + 3])
		n.rotation_degrees = Vector3(p[o + 5], p[o + 4], 0.0)
		var clip := int(p[o + 7])
		var player: AnimationPlayer = a.player
		if player == null or clip < 0 or clip >= CLIPS.size():
			continue
		var name: String = CLIPS[clip]
		if not player.has_animation(name):
			name = "Idle"
			if not player.has_animation(name):
				continue
		if a.clip != name:
			a.clip = name
			player.play(name)
		var length := player.get_animation(name).length
		var t := p[o + 8]
		# An attack arrives as a fraction of its clip, so the blow lands on the battle's tick.
		t = t * length if clip == 2 else fposmod(t, max(length, 0.001))
		player.seek(t, true)


func _sig(it: Dictionary) -> String:
	if it.has("m"):
		return "%s|%d" % [it["m"], int(it.get("f", 0))]
	return "box|%s|%s" % [str(it["b"]), str(it["c"])]


func _make(it: Dictionary) -> Node3D:
	if it.has("m"):
		var n := _instance(it["m"])
		if n != null and it.get("bare", false):
			# Standing on the campaign land, a building or a site leaves its ground patch behind.
			for patch in n.find_children("*patch", "Node3D", true, false):
				patch.free()
		if n != null and int(it.get("f", 0)) > 0:
			var fire := Fire.new()
			fire.level = int(it["f"])
			var mark := n.find_child("flame*", true, false) as Node3D
			(mark if mark != null else n).add_child(fire)
		return n
	var b: Array = it["b"]
	var mi := MeshInstance3D.new()
	mi.mesh = _box(Vector3(b[0], b[1], b[2]))
	mi.material_override = _colour(str(it["c"]))
	mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	return mi


func _place(e: Dictionary, it: Dictionary) -> void:
	var n: Node3D = e.node
	var p: Array = it.get("p", [0, 0, 0])
	n.position = Vector3(p[0], p[1], p[2])
	n.rotation_degrees = Vector3(float(it.get("rx", 0.0)), float(it.get("r", 0.0)), 0.0)
	var sc: Array = it.get("s", [1, 1, 1])
	e.sy = float(sc[1])
	n.scale = Vector3(sc[0], sc[1] * (e.drop if e.drop > 0.0 else 1.0), sc[2])


## The drop bounce: a spring from 0.6 to full height with the Filament scene's damping ratio 0.42
## and stiffness 400, so buildings land the way they did.
func _springs(dt: float) -> void:
	dt = min(dt, 0.05)
	for e in items.values():
		if e.drop <= 0.0:
			continue
		var acc: float = -400.0 * (e.drop - 1.0) - 2.0 * 0.42 * 20.0 * e.vel
		e.vel += acc * dt
		e.drop += e.vel * dt
		if abs(e.drop - 1.0) < 0.002 and abs(e.vel) < 0.01:
			e.drop = -1.0
		var n: Node3D = e.node
		n.scale.y = e.sy * (e.drop if e.drop > 0.0 else 1.0)


## Puts a MultiMesh of the named model at every empty under [root] named tree_<kind>_<n> (the
## model map_tree_<kind>) or puff_<place>_<n> (map_puff), as tools/art/campaign.py lays out the
## campaign maps' woods and cloud, or tuft_<kind>_<n> (tuft_<kind>), as tools/art/terrain.py lays
## out the grass. One small model per kind draws a whole forest in a few calls.
func _plant(root: Node, field := false, map := false) -> void:
	var groups := {}
	var found := root.find_children("tree_*", "Node3D", true, false) + root.find_children("puff_*", "Node3D", true, false)
	found += root.find_children("tuft_*", "Node3D", true, false)
	for node in found:
		if node is MeshInstance3D:
			continue
		var nm := str(node.name)
		var model := nm.substr(0, nm.rfind("_"))
		model = "map_puff" if nm.begins_with("puff_") else model if nm.begins_with("tuft_") else "map_" + model
		var key := [node.get_parent(), model]
		if not groups.has(key):
			groups[key] = []
		groups[key].append((node as Node3D).transform)
		node.free()
	for key in groups:
		var tree := _instance(key[1])
		if tree == null:
			continue
		for mi in tree.find_children("*", "MeshInstance3D", true, false):
			var at := Transform3D.IDENTITY
			var p: Node = mi
			while p != tree:
				at = (p as Node3D).transform * at
				p = p.get_parent()
			var mm := MultiMesh.new()
			mm.transform_format = MultiMesh.TRANSFORM_3D
			mm.mesh = (mi as MeshInstance3D).mesh
			mm.instance_count = groups[key].size()
			for i in mm.instance_count:
				mm.set_instance_transform(i, groups[key][i] * at)
			var mmi := MultiMeshInstance3D.new()
			mmi.multimesh = mm
			mmi.cast_shadow = (mi as MeshInstance3D).cast_shadow
			if str(key[1]).begins_with("tuft_"):
				# Tufts sway, so they draw with their own shader; they are too small to cast a shadow.
				var m := mm.mesh.surface_get_material(0)
				var ink := m != null and m.resource_name == "ink"
				if field:
					mmi.material_override = field_sway_ink if ink else field_sway
				elif map:
					mmi.material_override = map_sway_ink if ink else map_sway
				else:
					mmi.material_override = sway_ink if ink else sway
				mmi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
			key[0].add_child(mmi)
		tree.free()


func _instance(model: String) -> Node3D:
	var ps: PackedScene = scenes.get(model)
	if ps == null:
		# Only a model the scene did not wait for (_loaded) gets here, and it loads now.
		var path := "res://models/%s.glb" % model
		if not ResourceLoader.exists(path):
			push_warning("no model " + model)
			return null
		ps = load(path)
		scenes[model] = ps
	var n := ps.instantiate() as Node3D
	_fix(n, model == "field")
	if model.ends_with("_ground"):
		_land(n, model)
	if model.ends_with("_trees") or model.ends_with("_clouds") or GROUNDS.has(model):
		_plant(n, model == "field", not GROUNDS.has(model))
	return n


## Gives the land of campaign map [model] its colours and roads from the picture tools/art/campaign.py
## writes next to it. The picture gets mipmaps here, so the far end of the map does not shimmer.
func _land(n: Node, model: String) -> void:
	var path := "res://models/%s.png" % model
	if not ResourceLoader.exists(path):
		return
	if not lands.has(model):
		var img := (load(path) as Texture2D).get_image()
		img.generate_mipmaps()
		var m := (swaps["terrain"] as ShaderMaterial).duplicate() as ShaderMaterial
		m.set_shader_parameter("land", ImageTexture.create_from_image(img))
		lands[model] = m
	for mi in n.find_children("*", "MeshInstance3D", true, false):
		var mesh: Mesh = (mi as MeshInstance3D).mesh
		for i in mesh.get_surface_count():
			if mesh.surface_get_material(i) == swaps["terrain"]:
				mesh.surface_set_material(i, lands[model])


## The models are cel-baked: their light is in the vertex colours and their ink hull is flat, so
## only the ground and the building patches are lit. Godot's glTF import does not flag every file
## the same way, so each material is set once by its name. The battle field's [field] gets its own
## grass, soil and cel materials, which take the raid's palette (_ground).
func _fix(n: Node, field := false) -> void:
	if n is MeshInstance3D and n.mesh != null:
		var mesh: Mesh = n.mesh
		var lit := true
		for i in mesh.get_surface_count():
			var m := mesh.surface_get_material(i) as BaseMaterial3D
			if patch_of.has(mesh) or m != null and PATCHES.has(m.resource_name):
				# Stays lit and casts no shadow. It draws past its mesh, so it needs a wider cull margin.
				mesh.surface_set_material(i, _patch(mesh, m))
				(n as MeshInstance3D).extra_cull_margin = PATCH_GROW
				continue
			if m == null:
				lit = false
				continue
			if m.resource_name == "cel":
				mesh.surface_set_material(i, field_cel if field else cel)
				lit = false
				continue
			if GRASS.has(m.resource_name):
				# Lit like the tile it stands in for, so it keeps the shadows.
				var cache := field_grass if field else grass
				if not cache.has(m.resource_name):
					var g := ShaderMaterial.new()
					g.shader = load("res://grass.gdshader")
					g.set_shader_parameter("base", m.albedo_color)
					g.set_meta("own", m.albedo_color)
					cache[m.resource_name] = g
					# A new field material has no palette yet, so the next _ground sets it again.
					palette = ""
				mesh.surface_set_material(i, cache[m.resource_name])
				continue
			if field and m.resource_name == "soil":
				if field_soil == null:
					_fix_material(m)
					field_soil = m.duplicate() as BaseMaterial3D
					field_soil.set_meta("own", m.albedo_color)
					palette = ""
				mesh.surface_set_material(i, field_soil)
				continue
			if swaps.has(m.resource_name):
				# The campaign land keeps its shadow, since its hills are not flat; cloud casts none.
				mesh.surface_set_material(i, swaps[m.resource_name])
				lit = false
				if m.resource_name == "cloud":
					n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
				continue
			if not fixed.has(m):
				fixed[m] = _share(m)
			var f: BaseMaterial3D = fixed[m]
			mesh.surface_set_material(i, f)
			if f.shading_mode == BaseMaterial3D.SHADING_MODE_UNSHADED:
				lit = false
		# The ground and the patches are flat, so their own shadow falls only on themselves. Not
		# casting it saves a shadow shader on the first frame.
		if lit:
			n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	for c in n.get_children():
		_fix(c, field)


## The footprint material for the patch [mesh] with the imported material [m] (PATCHES). The shader
## needs the patch's size and whether it is square or round (the campaign landmarks stand on discs),
## so the mesh's vertices are read once and patches of one kind and size share a material.
func _patch(mesh: Mesh, m: BaseMaterial3D) -> ShaderMaterial:
	if patch_of.has(mesh):
		return patch_of[mesh]
	var verts: PackedVector3Array = mesh.surface_get_arrays(0)[Mesh.ARRAY_VERTEX]
	var half := Vector2.ZERO
	for v in verts:
		half = Vector2(maxf(half.x, absf(v.x)), maxf(half.y, absf(v.z)))
	# A box has a vertex at each corner of its bounds; a disc has none there.
	var square := false
	for v in verts:
		square = square or (absf(v.x) > half.x - 0.01 and absf(v.z) > half.y - 0.01)
	var key := "%s|%.2f|%.2f|%s" % [m.resource_name, half.x, half.y, square]
	if not patches.has(key):
		var f := ShaderMaterial.new()
		f.shader = load("res://patch.gdshader")
		var kind: Dictionary = PATCHES[m.resource_name]
		for k in kind:
			f.set_shader_parameter(k, kind[k])
		f.set_shader_parameter("half_size", half)
		f.set_shader_parameter("corner", PATCH_CORNER if square else minf(half.x, half.y))
		f.set_shader_parameter("grow", PATCH_GROW)
		patches[key] = f
		# A new footprint has no palette yet, so the next _ground sets it again.
		palette = ""
	patch_of[mesh] = patches[key]
	return patch_of[mesh]


## The one material every model uses for what [m] draws: ink, a glow or a lit colour.
func _share(m: BaseMaterial3D) -> BaseMaterial3D:
	_fix_material(m)
	var key := "%s|%s|%d" % [m.resource_name if m.resource_name == "ink" else "", m.albedo_color.to_html(), m.shading_mode]
	if not shared.has(key):
		shared[key] = m
	return shared[key]


func _fix_material(m: BaseMaterial3D) -> void:
	if m.resource_name == "ink":
		m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		m.vertex_color_use_as_albedo = false
	elif m.emission_enabled:
		# Glow is flat: the base colour lifted by half its emission.
		var c := m.albedo_color.srgb_to_linear()
		var g := m.emission.srgb_to_linear() * m.emission_energy_multiplier
		m.albedo_color = Color(min(c.r + g.r * 0.5, 1.0), min(c.g + g.g * 0.5, 1.0), min(c.b + g.b * 0.5, 1.0)).linear_to_srgb()
		m.emission_enabled = false
		m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		m.vertex_color_use_as_albedo = false
		# Glowing parts are closed shapes, so culling their backs draws the same and lets them
		# share the ink's shader instead of compiling one of their own.
		m.cull_mode = BaseMaterial3D.CULL_BACK
	else:
		# The ground and the patches: lit by the sun and the sky, without a shine.
		m.vertex_color_use_as_albedo = false
		m.specular_mode = BaseMaterial3D.SPECULAR_DISABLED


func _box(size: Vector3) -> BoxMesh:
	var key := str(size)
	if not meshes.has(key):
		var b := BoxMesh.new()
		b.size = size
		meshes[key] = b
	return meshes[key]


func _colour(hex: String) -> StandardMaterial3D:
	if not colours.has(hex):
		var m := StandardMaterial3D.new()
		m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		m.albedo_color = Color(hex)
		colours[hex] = m
	return colours[hex]


func _fixture() -> void:
	var path: String = ProjectSettings.get_setting("keepwell/fixture", "res://dev/fixture.json")
	var f := FileAccess.open(path, FileAccess.READ)
	if f == null:
		return
	var s = JSON.parse_string(f.get_as_text())
	if not (s is Dictionary):
		return
	apply_scene(s)
	apply_camera(PackedFloat32Array(s.get("camera", [])))
