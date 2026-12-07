extends Node3D
## The lamps of the buildings habits live at. The scene's "lamps" maps an item key to "lit",
## "waiting" or "dark" (core/Homes.kt). Each lamp is the game's lantern model standing at the
## building's corner nearest the camera, where nothing hides it. Lit, its flame burns with a halo
## and a pool of light on the ground that grow as the village darkens (glow.gdshader); waiting, only
## an ember glows in it; dark, the glass is dark. No lamp is a real light: the Hearth's fire is the
## village's only one.

var main: Node

## The lantern's size on a building: about 0.8 tiles tall, which reads on a phone at the village's
## default zoom.
const SCALE := 0.7
## How far the lantern stands out from the building's corner, in tiles.
const OUT := 0.12
## The colours a waiting or dark lantern shows in place of its flame (the model's outer, middle and
## inner tongue): dark glass, and a low ember in the waiting one.
const GLASS := Color("#2e2630")
const EMBER := [Color("#2e2630"), Color("#b8401a"), Color("#ff8a2a")]

## Item key -> {"node": the lamp, "on": the building's node, "state": its state}.
var lamps := {}
var dark_glass: StandardMaterial3D
var ember := []
## A lit lantern's own flame materials, which the night does not dim.
var flame: Array = [null, null, null]
var halo: ShaderMaterial
var small_halo: ShaderMaterial
var pool: ShaderMaterial


func apply(want: Dictionary) -> void:
	for key in lamps.keys():
		var e = main.items.get(key)
		if not want.has(key) or e == null or e.node != lamps[key].on:
			lamps[key].node.queue_free()
			lamps.erase(key)
	for key in want:
		var e = main.items.get(key)
		if e == null:
			continue
		var l = lamps.get(key)
		if l == null:
			var n := _lamp()
			if n == null:
				return
			add_child(n)
			l = {"node": n, "on": e.node, "state": ""}
			lamps[key] = l
		_place(l)
		var state := str(want[key])
		if l.state != state:
			l.state = state
			_show(l.node, state)


## A lantern with its halo and its pool of light, both hidden until [_show].
func _lamp() -> Node3D:
	var lantern: Node3D = main._instance("lantern")
	if lantern == null:
		return null
	if halo == null:
		_materials()
	var n := Node3D.new()
	lantern.scale = Vector3.ONE * SCALE
	lantern.name = "lantern"
	n.add_child(lantern)
	var h := MeshInstance3D.new()
	h.name = "halo"
	var q := QuadMesh.new()
	q.size = Vector2(1.8, 1.8)
	# Rows for glow.gdshader to bend towards the camera; an odd count puts one through the middle.
	q.subdivide_depth = 7
	h.mesh = q
	h.position = Vector3(0, 0.45 * SCALE * 1.32, 0)
	h.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	n.add_child(h)
	var p := MeshInstance3D.new()
	p.name = "pool"
	var plane := PlaneMesh.new()
	plane.size = Vector2(2.6, 2.6)
	p.mesh = plane
	p.material_override = pool
	p.position = Vector3(0, 0.03, 0)
	p.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	n.add_child(p)
	return n


## Stands lamp [l] at the corner of its building nearest the camera.
func _place(l: Dictionary) -> void:
	var box: AABB = main._bounds(l.on)
	if box.size == Vector3.ZERO:
		l.node.position = (l.on as Node3D).global_position
		return
	var back := Vector3(1, 0, 1)
	if main.cam != null:
		back = main.cam.global_transform.basis.z
	var x := box.end.x + OUT if back.x >= 0.0 else box.position.x - OUT
	var z := box.end.z + OUT if back.z >= 0.0 else box.position.z - OUT
	l.node.position = Vector3(x, 0.0, z)


## Shows [state] on lamp [n]: the flame, an ember or dark glass, and the light round a lit one.
func _show(n: Node3D, state: String) -> void:
	var lantern := n.get_node("lantern")
	for mi in lantern.find_children("*", "MeshInstance3D", true, false):
		if str(mi.name).ends_with("_ink"):
			continue
		var mesh: Mesh = (mi as MeshInstance3D).mesh
		# The tongues are the model's glow surfaces, outer to inner, and the only ones main.gd
		# leaves as plain materials. They are found by order, since main.gd shares glow materials
		# by colour and a tongue may carry another model's material name.
		var tongue := -1
		for i in mesh.get_surface_count():
			if not (mesh.surface_get_material(i) is BaseMaterial3D):
				continue
			tongue += 1
			if tongue >= EMBER.size():
				break
			var over: Material = flame[tongue] if state == "lit" else ember[tongue] if state == "waiting" else dark_glass
			if over == null:
				# The model's own colours, kept from before daylight.gd dims the shared glow at night.
				var own := mesh.surface_get_material(i) as BaseMaterial3D
				over = own.duplicate()
				(over as BaseMaterial3D).albedo_color = own.get_meta("day", own.albedo_color)
				flame[tongue] = over
			(mi as MeshInstance3D).set_surface_override_material(i, over)
	var h := n.get_node("halo") as MeshInstance3D
	h.visible = state != "dark"
	h.material_override = halo if state == "lit" else small_halo
	h.scale = Vector3.ONE if state == "lit" else Vector3.ONE * 0.6
	n.get_node("pool").visible = state == "lit"


func _materials() -> void:
	dark_glass = StandardMaterial3D.new()
	dark_glass.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	dark_glass.albedo_color = GLASS
	for c in EMBER:
		var m := StandardMaterial3D.new()
		m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		m.albedo_color = c
		ember.append(m)
	var shader: Shader = load("res://glow.gdshader")
	halo = ShaderMaterial.new()
	halo.shader = shader
	halo.set_shader_parameter("colour", Color("#ffb54a"))
	halo.set_shader_parameter("day", 0.9)
	halo.set_shader_parameter("night", 1.0)
	small_halo = ShaderMaterial.new()
	small_halo.shader = shader
	small_halo.set_shader_parameter("colour", Color("#ff6a1a"))
	small_halo.set_shader_parameter("day", 0.2)
	small_halo.set_shader_parameter("night", 0.75)
	pool = ShaderMaterial.new()
	pool.shader = shader
	pool.set_shader_parameter("colour", Color("#ffa040"))
	pool.set_shader_parameter("facing", false)
	pool.set_shader_parameter("day", 0.0)
	pool.set_shader_parameter("night", 0.55)
