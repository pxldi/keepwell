extends Node3D
## The wild woods round the open square of the village and of a raid on it, in place of the old
## cloud fog: bushes and young trees at the edge, then oaks, firs and birches that grow taller and
## darker deeper in, on a mossy floor that hides the grass. The trees are drawn as MultiMeshes,
## one per kind in each block of the woods, so the camera's culling drops the blocks it cannot see.
## When the Hearth widens the square, the trees inside it shiver, topple outward in a puff of
## leaves and sink away while the floor's shade draws back.

## The tree models (tools/art/terrain.py forest), each about one tile high at size 1.
const KINDS := ["forest_oak", "forest_fir", "forest_birch", "forest_bush"]
## Each kind's height at size 1, for the cap that keeps the edge low on the camera's side.
const HEIGHT := {"forest_oak": 1.22, "forest_fir": 1.42, "forest_birch": 1.27, "forest_bush": 0.42}
const SEED := 20261207
## How far past the plot the woods reach, in tiles. The village camera, zoomed out to its limit in
## a corner, sees about 42 tiles from the plot's centre towards the bottom of the screen.
const REACH := 30.0
## The app holds the phone upright and its cameras look along the plot's diagonal, so a view is a
## long strip down that diagonal: no camera sees further than this across it, in tiles from the
## plot's centre (a village or raid camera zoomed out to its limit at the edge of its pan, with
## room for a wide phone). The floor still covers the corners past it.
const ACROSS := 36.0
## The woods are cut into square blocks this many tiles across, so the camera's culling can drop
## the ones it cannot see. Godot culls by axis-aligned bounds, so blocks turned to the camera's
## diagonal culled worse, and bigger blocks drew several times the trees on screen.
const BLOCK := 10.0
## Trees this close to the square cast shadows onto the grass, on the two sides whose shadows fall
## into the square (the sun shines towards +x and -z, main.gd). The rest stand in the floor's shade.
const SHADOW_DEPTH := 3.0
## A tree stands only this far or further past the edge of the square, in tiles.
const CUT := 0.15
## The clearing's timing in seconds: how long its wave takes from the middle of a side to a corner,
## how long a tree shivers before it lets go and how long it takes to sink, and how long the new
## edge shakes once the wave has passed it.
const WAVE := 0.55
const SHIVER := 0.16
const SINK := 0.42
const SHAKE := 0.5
## Past this depth, in tiles beyond the first square, the woods are big trees on a coarser lattice.
const DEEP := 7.0
## How far inside the plot's edge the first square ends: core/Village.kt opens 20 of 32 tiles at first.
const FIRST_MARGIN := 6.0

## main.gd, for its models, and fx.gd, for the puffs of leaves.
var main: Node3D
var fx: Node3D
var tree_mat := ShaderMaterial.new()
var floor_mat := ShaderMaterial.new()
var floor_mesh: MeshInstance3D
## Each kind's mesh, drawn with the woods' own materials.
var meshes := {}
## Every tree laid for this plot: kind, transform, depth past the square's edge and its custom data.
var trees: Array = []
## The MultiMeshInstance3Ds by block and kind and whether they cast shadows.
var blocks := {}
var laid_size := -1.0
var laid_open := -1.0
var open_now := -1.0
var tween: Tween
## Trees coming down: kind, laid transform, outward direction, start delay and whether it has puffed.
var falling: Array = []
var fall_meshes := {}
var fall_t := 0.0


func _ready() -> void:
	tree_mat.shader = load("res://forest.gdshader")
	tree_mat.set_shader_parameter("wave", WAVE)
	tree_mat.set_shader_parameter("shake_time", SHAKE)
	# The crowns' leaf clumps (tools/art/terrain.py leaves), with mipmaps so far crowns do not shimmer.
	var leaves := "res://models/forest_leaves.png"
	if ResourceLoader.exists(leaves):
		var img := (load(leaves) as Texture2D).get_image()
		img.generate_mipmaps()
		tree_mat.set_shader_parameter("leaves", ImageTexture.create_from_image(img))
	floor_mat.shader = load("res://forestfloor.gdshader")
	floor_mesh = MeshInstance3D.new()
	var plane := PlaneMesh.new()
	plane.size = Vector2(2.0 * (16.0 + REACH) + 20.0, 2.0 * (16.0 + REACH) + 20.0)
	floor_mesh.mesh = plane
	floor_mesh.material_override = floor_mat
	floor_mesh.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(floor_mesh)
	visible = false
	set_process(false)


## Shows the woods round a square [open] tiles across in the middle of a plot [size] tiles across.
## A wider square than before clears the trees in it, if the woods are on show.
func show_open(open: float, size: float) -> void:
	if meshes.is_empty():
		_meshes()
	if size != laid_size:
		_lay(open, size)
		_set_open(open / 2.0)
	elif open > laid_open and visible:
		_clear_to(open)
	elif open != laid_open:
		laid_open = open
		_stop_falling()
		_build(open)
		_set_open(open / 2.0)
	visible = true


func clear() -> void:
	visible = false


func _set_open(h: float) -> void:
	open_now = h
	floor_mat.set_shader_parameter("open_half", h)


## Each kind's mesh for the woods' shader (forest.gdshader). A model comes as two meshes, the tree
## and its ink hull (kit.ink). They are joined into one surface, the hull's vertices marked by a
## clear vertex colour, so a block of trees of one kind costs one draw call, not two.
func _meshes() -> void:
	for kind in KINDS:
		var path := "res://models/%s.glb" % kind
		var ps: PackedScene = main.scenes.get(kind) if main != null else null
		if ps == null:
			if not ResourceLoader.exists(path):
				continue
			ps = load(path)
		var n: Node3D = ps.instantiate()
		var verts := PackedVector3Array()
		var normals := PackedVector3Array()
		var colours := PackedColorArray()
		var index := PackedInt32Array()
		for mi in n.find_children("*", "MeshInstance3D", true, false):
			var src: Mesh = (mi as MeshInstance3D).mesh
			var ink := str(mi.name).ends_with("_ink")
			for i in src.get_surface_count():
				var a := src.surface_get_arrays(i)
				var base := verts.size()
				var v: PackedVector3Array = a[Mesh.ARRAY_VERTEX]
				verts.append_array(v)
				normals.append_array(a[Mesh.ARRAY_NORMAL])
				if ink or a[Mesh.ARRAY_COLOR] == null:
					for j in v.size():
						colours.append(Color(0, 0, 0, 0))
				else:
					colours.append_array(a[Mesh.ARRAY_COLOR])
				var idx = a[Mesh.ARRAY_INDEX]
				if idx == null:
					idx = range(v.size())
				for j in idx:
					index.append(base + j)
		var arrays := []
		arrays.resize(Mesh.ARRAY_MAX)
		arrays[Mesh.ARRAY_VERTEX] = verts
		arrays[Mesh.ARRAY_NORMAL] = normals
		arrays[Mesh.ARRAY_COLOR] = colours
		arrays[Mesh.ARRAY_INDEX] = index
		var mesh := ArrayMesh.new()
		mesh.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arrays)
		mesh.surface_set_material(0, tree_mat)
		meshes[kind] = mesh
		n.free()


## Plants the woods for a plot [size] tiles across round a square [open] tiles across. The draws
## depend only on the plot, so a tree stands where it stood before, and a wider square only takes
## the inner trees away.
func _lay(open: float, size: float) -> void:
	laid_size = size
	laid_open = open
	_stop_falling()
	var c := Vector2(size / 2.0, size / 2.0)
	floor_mat.set_shader_parameter("centre", c)
	tree_mat.set_shader_parameter("centre", c)
	floor_mesh.position = Vector3(c.x, 0.012, c.y)
	var bays := FastNoiseLite.new()
	bays.seed = SEED
	bays.frequency = 0.16
	trees.clear()
	# Depth is measured from the narrowest square the Hearth starts with, not from today's, so the
	# draws and the sizes do not change as the square grows.
	var edge := size / 2.0 - FIRST_MARGIN
	# The crowded edge is drawn on a fine lattice and the big trees further in on a coarse one, so
	# laying the woods takes a few thousand draws, not tens of thousands.
	_pass(c, edge, bays, 0.55, edge - 0.5, edge + DEEP, 0.0, DEEP)
	_pass(c, edge, bays, 1.1, edge + DEEP - 1.1, size / 2.0 + REACH, DEEP, INF)
	_build(open)


## Lays the trees of one lattice of spots [step] tiles apart between [lo] and [hi] tiles from the
## plot's centre [c], keeping those [from] to [to] tiles past the first square's [edge].
func _pass(c: Vector2, edge: float, bays: FastNoiseLite, step: float, lo: float, hi: float, from: float, to: float) -> void:
	var rnd := RandomNumberGenerator.new()
	rnd.seed = SEED + int(c.x * 2.0) + int(step * 100.0)
	var dense := (step / 0.55) * (step / 0.55)
	var y := -hi
	while y < hi:
		var x := -hi
		while x < hi:
			var p := Vector2(x, y)
			x += step
			# The spots inside the first square and past the strip any camera sees draw nothing, so
			# they are skipped before the draws; every other spot makes all its draws.
			if maxf(absf(p.x), absf(p.y)) < lo or absf(p.x - p.y) * 0.7071 > ACROSS:
				continue
			p += Vector2(rnd.randf_range(-0.5, 0.5), rnd.randf_range(-0.5, 0.5)) * step
			var r_keep := rnd.randf()
			var r_kind := rnd.randf()
			var r_size := rnd.randf()
			var r_turn := rnd.randf()
			var r_tint := rnd.randf()
			var r_lean := rnd.randf()
			var cheb: float = maxf(absf(p.x), absf(p.y))
			var e := cheb - edge
			if e < -0.2 or e < from or e >= to:
				continue
			# Thick at the edge, where undergrowth and young trees crowd the light, then big trees
			# whose crowns meet, so little floor shows between them from the camera.
			var big := smoothstep(0.0, 12.0, e)
			if r_keep > lerpf(0.42, 0.08, big) * dense:
				continue
			var kind := _kind(e, r_kind)
			var k := lerpf(1.25, 2.35, big) * lerpf(0.82, 1.18, r_size)
			if kind == "forest_bush":
				k = lerpf(1.3, 2.1, r_size)
			# The camera looks from +x and +z, so a tall tree on those sides would hide the edge of
			# the square. There the woods start low and rise; behind the square they start tall.
			var near := p.x > 0.0 and p.x >= absf(p.y) or p.y > 0.0 and p.y >= absf(p.x)
			var cap := (0.7 + 0.42 * e) if near else (1.7 + 0.3 * e)
			var h: float = HEIGHT[kind] * k
			if h > cap:
				if kind != "forest_bush" and cap < 1.0:
					kind = "forest_bush"
					k = clampf(cap / HEIGHT[kind], 1.2, 2.0)
				else:
					k *= maxf(cap / h, 0.55)
			var stretch := lerpf(0.9, 1.15, r_lean)
			var basis := Basis(Vector3.UP, r_turn * TAU).scaled(Vector3(k, k * stretch, k))
			var at := Vector3(c.x + p.x, 0.0, c.y + p.y)
			# Bays of grass reach a little way into the woods here and there, so the edge is not a
			# ruled line. A tree in a bay stands back from the square by its depth.
			var bay := maxf(bays.get_noise_2d(at.x, at.z), 0.0) * 4.0
			trees.append({"kind": kind, "xf": Transform3D(basis, at), "cheb": cheb - bay, "tint": r_tint * 2.0 - 1.0})
		y += step


## The kind of tree at depth [e] past the edge, from the draw [r].
func _kind(e: float, r: float) -> String:
	if e < 1.6:
		return "forest_bush" if r < 0.5 else "forest_birch" if r < 0.72 else "forest_oak" if r < 0.9 else "forest_fir"
	if e < 5.0:
		return "forest_bush" if r < 0.18 else "forest_birch" if r < 0.36 else "forest_oak" if r < 0.7 else "forest_fir"
	# Deep in, the bushes are lost under the crowns, so none are drawn there.
	return "forest_birch" if r < 0.14 else "forest_oak" if r < 0.56 else "forest_fir"


## Fills the blocks with every tree outside a square [open] across.
func _build(open: float) -> void:
	var half := open / 2.0
	var c := Vector2(laid_size / 2.0, laid_size / 2.0)
	var groups := {}
	for t in trees:
		var e: float = t.cheb - half
		if e < CUT:
			continue
		var o: Vector3 = t.xf.origin
		var d := Vector2(o.x - c.x, o.z - c.y)
		var sunward := d.x < 0.0 and -d.x >= absf(d.y) or d.y > 0.0 and d.y >= absf(d.x)
		var key := [floori(d.x / BLOCK), floori(d.y / BLOCK), t.kind, e < SHADOW_DEPTH and sunward]
		if not groups.has(key):
			groups[key] = []
		groups[key].append([t.xf, Color(t.tint, e, fposmod(o.x * 0.37 + o.z * 0.61, TAU), 0.0)])
	for key in blocks:
		if not groups.has(key):
			blocks[key].queue_free()
	var kept := {}
	for key in groups:
		var mmi: MultiMeshInstance3D = blocks.get(key)
		if mmi == null:
			mmi = MultiMeshInstance3D.new()
			mmi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON if key[3] else GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
			# The crowns sway a little past their laid bounds.
			mmi.extra_cull_margin = 0.5
			add_child(mmi)
		_fill(mmi, key[2], groups[key])
		kept[key] = mmi
	blocks = kept


func _fill(mmi: MultiMeshInstance3D, kind: String, list: Array) -> void:
	var mesh: Mesh = meshes.get(kind)
	if mesh == null:
		return
	var mm := MultiMesh.new()
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.use_custom_data = true
	# The Compatibility renderer reads COLOR as the vertex colour times the instance colour, and an
	# instance colour that was never set as black once custom data is on.
	mm.use_colors = true
	mm.mesh = mesh
	mm.instance_count = list.size()
	for i in list.size():
		mm.set_instance_transform(i, list[i][0])
		mm.set_instance_color(i, Color.WHITE)
		mm.set_instance_custom_data(i, list[i][1])
	mmi.multimesh = mm


## The square grows to [open] across while the woods show. A wave runs out from the middle of
## each side to the corners: each tree in its way shivers, throws up its leaves and sinks into the
## ground, the trees of the new edge shake as it passes (forest.gdshader), and the floor's shade
## draws back behind them.
func _clear_to(open: float) -> void:
	var old_half := laid_open / 2.0
	var half := open / 2.0
	laid_open = open
	_stop_falling()
	var c := Vector2(laid_size / 2.0, laid_size / 2.0)
	var rnd := RandomNumberGenerator.new()
	rnd.seed = SEED + int(open)
	for t in trees:
		if t.cheb - old_half < CUT or t.cheb - half >= CUT:
			continue
		var o: Vector3 = t.xf.origin
		var d := Vector2(o.x - c.x, o.z - c.y)
		falling.append({"kind": t.kind, "xf": t.xf, "delay": _wave(d, half) + rnd.randf_range(0.0, 0.1), "puffed": false,
				"spin": rnd.randf_range(-1.0, 1.0)})
	_build(open)
	for kind in KINDS:
		var list := falling.filter(func(f): return f.kind == kind)
		if list.is_empty():
			continue
		var mmi := MultiMeshInstance3D.new()
		mmi.extra_cull_margin = 2.0
		add_child(mmi)
		_fill(mmi, kind, list.map(func(f): return [f.xf, Color(0.0, -1.0, 0.0, 0.0)]))
		fall_meshes[kind] = [mmi, list]
	if tween:
		tween.kill()
	tween = create_tween()
	tween.tween_interval(0.15)
	tween.tween_method(_set_open, open_now, half, 1.0).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
	tree_mat.set_shader_parameter("clear_half", half)
	fall_t = 0.0
	set_process(true)


## Seconds after the clearing starts that its wave reaches a tree at [d] from the plot's centre,
## on a square [half] tiles from the centre: at once in the middle of a side, WAVE at a corner.
## forest.gdshader works out the same for the trees of the new edge.
func _wave(d: Vector2, half: float) -> float:
	var along := absf(d.y) if absf(d.x) >= absf(d.y) else absf(d.x)
	return clampf(along / maxf(half, 1.0), 0.0, 1.0) * WAVE


func _stop_falling() -> void:
	for v in fall_meshes.values():
		v[0].queue_free()
	fall_meshes.clear()
	falling.clear()
	tree_mat.set_shader_parameter("clear_t", 99.0)
	set_process(false)


## A tree being cleared, [t] seconds after the wave reached it: a shiver and a squash, then it
## springs up a little and sinks into the ground with a twist, shrinking as it goes.
func _fallen(f: Dictionary, t: float) -> Transform3D:
	var xf: Transform3D = f.xf
	if t <= 0.0:
		return xf
	var k := xf.basis.get_scale().y
	if t < SHIVER:
		var u := t / SHIVER
		var wob := sin(t * 60.0) * 0.08 * (1.0 - u)
		var squash := Vector3(1.0 + 0.08 * u, 1.0 - 0.14 * u, 1.0 + 0.08 * u)
		return Transform3D(Basis(Vector3.FORWARD, wob) * xf.basis.scaled_local(squash), xf.origin)
	var u := clampf((t - SHIVER) / SINK, 0.0, 1.0)
	# Up a little on the release, then down, faster and faster.
	var lift := sin(minf(u * 3.0, 1.0) * PI) * 0.12 * k
	var down: float = u * u * HEIGHT[f.kind] * 1.1
	var b := Basis(Vector3.UP, f.spin * u * 1.2) * xf.basis.scaled_local(Vector3.ONE * maxf(1.0 - 0.6 * u * u, 0.001))
	return Transform3D(b, xf.origin + Vector3(0.0, lift - down * k, 0.0))


func _process(delta: float) -> void:
	fall_t += minf(delta, 0.05)
	tree_mat.set_shader_parameter("clear_t", fall_t)
	var done := fall_t >= WAVE + SHAKE
	for kind in fall_meshes:
		var mmi: MultiMeshInstance3D = fall_meshes[kind][0]
		var list: Array = fall_meshes[kind][1]
		var mm := mmi.multimesh
		for i in list.size():
			var f: Dictionary = list[i]
			var t: float = fall_t - f.delay
			if t < SHIVER + SINK:
				done = false
			mm.set_instance_transform(i, _fallen(f, t))
			# The leaves fly as the tree lets go of the ground.
			if not f.puffed and t >= SHIVER and fx != null:
				f.puffed = true
				var xf: Transform3D = f.xf
				var crown: float = HEIGHT[kind] * xf.basis.get_scale().y * 0.6
				fx.leaves(xf.origin, crown, xf.basis.get_scale().x * (0.6 if kind == "forest_bush" else 1.0), kind == "forest_birch")
	if done:
		_stop_falling()
