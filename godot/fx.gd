extends Node3D
## The battle's one-off effects, as the app sends them (stage/Fx.kt): a unit that is hurt flashes
## white and is knocked back a little, a building that is hit shakes, one that falls crumbles in
## dust and chunks and shakes the camera, and a fighter that falls goes down in a small poof.
## Shots, tower aims, blows and traps go to battle.gd, rings and the village's sparks to marks.gd. The dust and chunks are one-shot CPU
## particles, as in fire.gd, kept in pools (pooled) and fired again for each new moment.

## Floats per effect: kind, id, x, y, z, size, u, v, w, t.
const STRIDE := 10
const HURT := 1
const HIT_SITE := 2
const HIT_WALL := 3
const RAZE := 4
const POOF := 5
const SHAKE := 6
const SHOT := 7
const AIM := 8
const STRIKE := 9
const TRAP := 10
const RING := 11
const BURST := 12
## How many of one kind of burst can play at once; the oldest is fired again past that.
const POOL := 4
## Seconds a hurt unit draws white.
const FLASH := 0.1
## Seconds a knock, a squash or a building's shake takes to settle.
const KICK := 0.2

## main.gd, for its actors, its items and its camera.
var main: Node3D
## battle.gd, which plays the shots, aims, blows and traps.
var battle: Node3D
## marks.gd, which draws the rings and the sparks.
var marks: Node
var white := StandardMaterial3D.new()
var dust_mat := StandardMaterial3D.new()
var chunk_mat: Material
var puff_tex: Texture2D
var cube := BoxMesh.new()
var leaf := BoxMesh.new()
## The puffs' quad, turned to face the camera (_facing), and the camera turn it was made for.
var quad: ArrayMesh
var quad_for := Basis()
## What is shaking or flashing now: one entry per moved node.
var kicks := []
## Particle bursts and the time they are freed at. Each starts hidden (_burst).
var bursts := []
## Pooled bursts by kind (pooled): each entry is [holder, the time it hides at].
var pools := {}
## Pooled bursts fired this frame, shown from the next one (fire).
var fresh: Array[Node3D] = []
## The shared ramps of the dust and the chunks, made once.
var dust_ramp: Gradient
var dust_grow: Curve
var chunk_shrink: Curve
var stone_mix: Gradient
var clock := 0.0
var shake_amp := 0.0
var shake_len := 0.0
var shake_t := 0.0


func _ready() -> void:
	# The flash draws like a glowing part (main.gd _fix_material), so it shares that shader and the
	# first hit of a battle compiles nothing.
	white.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	white.albedo_color = Color(1.0, 0.97, 0.92)
	white.vertex_color_use_as_albedo = false
	white.cull_mode = BaseMaterial3D.CULL_BACK
	puff_tex = _puff_texture()
	# The dust is drawn over the ground and what stands in front, since a puff cut off where it
	# meets the ground reads as a flat-bottomed card.
	dust_mat.no_depth_test = true
	dust_mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	dust_mat.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	dust_mat.vertex_color_use_as_albedo = true
	dust_mat.albedo_texture = puff_tex
	dust_mat.render_priority = 2
	dust_mat.cull_mode = BaseMaterial3D.CULL_DISABLED
	cube.size = Vector3(1, 1, 1)
	leaf.size = Vector3(1.0, 0.25, 0.7)
	chunk_mat = main.clay if main != null else null
	_warm()


## Plays the effects in [f] (stage/Fx.kt), oldest first.
func play(f: PackedFloat32Array) -> void:
	for j in f.size() / STRIDE:
		var o := j * STRIDE
		var id := int(f[o + 1])
		var at := Vector3(f[o + 2], 0.0, f[o + 4])
		var move := f[o + 3] > 0.5
		match int(f[o]):
			HURT:
				_hurt(id, Vector3(f[o + 2], 0.0, f[o + 4]), f[o + 5], move)
			HIT_SITE:
				if move:
					_rattle(main.items.get("s:%d" % id), f[o + 5])
			HIT_WALL:
				if move:
					_rattle(main.items.get("wall:%d:%d" % [int(f[o + 2]), int(f[o + 4])]), f[o + 5])
			RAZE:
				_raze(at, f[o + 5], f[o + 3])
			POOF:
				_poof(at, f[o + 5])
			SHAKE:
				kick(f[o + 5], f[o + 3])
			SHOT, AIM, STRIKE, TRAP:
				if battle != null:
					battle.play(f, o)
			RING, BURST:
				marks.play(f, o, int(f[o]) == RING)


## Shakes the camera by [amp] world units for [length] seconds, unless a bigger shake is on.
func kick(amp: float, length: float) -> void:
	if amp >= shake_amp * (1.0 - shake_t / maxf(shake_len, 0.01)):
		shake_amp = amp
		shake_len = length
		shake_t = 0.0


## Shakes [cam] on top of the place main.gd has just put it, so call it after apply_camera.
func shake(cam: Camera3D) -> void:
	if shake_t >= shake_len or cam.projection != Camera3D.PROJECTION_ORTHOGONAL:
		return
	var k := 1.0 - shake_t / shake_len
	var a := shake_amp * k * k
	# Two out-of-step waves on each axis, so the shake is not a plain circle.
	cam.h_offset += a * (sin(shake_t * 71.0) * 0.7 + sin(shake_t * 43.0 + 1.1) * 0.3)
	cam.v_offset += a * (cos(shake_t * 59.0) * 0.7 + sin(shake_t * 37.0 + 2.3) * 0.3)


func _process(delta: float) -> void:
	delta = minf(delta, 0.05)
	clock += delta
	shake_t += delta
	var i := 0
	while i < kicks.size():
		var k: Dictionary = kicks[i]
		k.t += delta
		var alive := _kick(k)
		if not alive:
			kicks.remove_at(i)
		else:
			i += 1
	for n in fresh:
		n.visible = true
	fresh.clear()
	for key in pools:
		for e in pools[key]:
			if e[1] > 0.0 and clock >= e[1]:
				e[1] = 0.0
				(e[0] as Node3D).visible = false
	i = 0
	while i < bursts.size():
		# Shown from its second frame, once the emitter has placed its particles. A particle not
		# placed yet draws as a black quad on the Compatibility renderer.
		(bursts[i][0] as Node3D).visible = true
		if clock >= bursts[i][1]:
			bursts[i][0].queue_free()
			bursts.remove_at(i)
		else:
			i += 1


## Flashes actor [id] white; with [move] it also squashes and is knocked along [dir] by [hard] 0..1.
func _hurt(id: int, dir: Vector3, hard: float, move: bool) -> void:
	var a = main.actors.get(id)
	if a == null:
		return
	var root: Node3D = a.node
	var body: Node3D = null
	for c in root.get_children():
		if c is Node3D:
			body = c
			break
	if body == null:
		return
	var meshes: Array = root.get_meta("fx_meshes") if root.has_meta("fx_meshes") else []
	if meshes.is_empty():
		for m in root.find_children("*", "MeshInstance3D", true, false):
			meshes.append(m)
		root.set_meta("fx_meshes", meshes)
	# The knock is in the actor's own frame, which apply_poses turns and tips.
	var local := root.basis.inverse() * dir if move else Vector3.ZERO
	_start({"node": body, "t": 0.0, "hard": hard if move else 0.0, "dir": local, "meshes": meshes, "kind": HURT})


## Shakes a building or wall [e] (an entry of main.items) by [hard] 0..1. Its ground patch stays.
func _rattle(e, hard: float) -> void:
	if e == null or not is_instance_valid(e.node):
		return
	for c in (e.node as Node3D).get_children():
		if c is MeshInstance3D and not str(c.name).ends_with("_patch"):
			_start({"node": c, "t": 0.0, "hard": hard, "dir": Vector3.ZERO, "meshes": [], "kind": HIT_SITE})


func _start(k: Dictionary) -> void:
	var n: Node3D = k.node
	if not n.has_meta("fx_base"):
		n.set_meta("fx_base", [n.position, n.scale])
	for old in kicks:
		if old.node == n:
			kicks.erase(old)
			break
	kicks.append(k)
	_kick(k)


## Poses one kick at its time; false once it has settled and the node is back as it was.
func _kick(k: Dictionary) -> bool:
	var n: Node3D = k.node
	if not is_instance_valid(n):
		return false
	var base: Array = n.get_meta("fx_base")
	var u: float = k.t / KICK
	var done := u >= 1.0
	for m in k.meshes:
		if is_instance_valid(m):
			(m as GeometryInstance3D).material_override = white if k.t < FLASH else null
	if done:
		n.position = base[0]
		n.scale = base[1]
		return false
	var e := (1.0 - u) * (1.0 - u)
	var hard: float = k.hard
	if k.kind == HURT:
		# Out fast, back slowly; squashed at the moment of the blow.
		var out := minf(u / 0.2, 1.0) * (1.0 - u)
		n.position = base[0] + (k.dir as Vector3) * 0.14 * hard * out
		n.scale = (base[1] as Vector3) * Vector3(1.0 + 0.16 * hard * e, 1.0 - 0.2 * hard * e, 1.0 + 0.16 * hard * e)
	else:
		var j := sin(k.t * 70.0) * 0.06 * hard * e
		n.position = base[0] + Vector3(j, 0.0, -j * 0.6)
		n.scale = (base[1] as Vector3) * Vector3(1.0 + 0.03 * hard * e, 1.0 - 0.05 * hard * e, 1.0 + 0.03 * hard * e)
	return true


## A building of [size] tiles comes down at [at]: a burst of dust, a ring of it along the ground
## and chunks thrown out. [kind] is 1 for the main building, which throws more, and -1 for a wall tile.
func _raze(at: Vector3, size: float, kind: float) -> void:
	var s := size if kind >= 0.0 else 0.6
	var big := kind > 0.5
	var key := "raze:%.1f:%s" % [s, big]
	fire(pooled(key, func() -> Node3D: return _raze_burst(s, big)), at, 2.2)


func _raze_burst(s: float, big: bool) -> Node3D:
	var holder := Node3D.new()
	var dust := _dust(int(8 + 5 * s + (6 if big else 0)), 0.2 + 0.4 * s, 1.1 + 0.25 * s)
	dust.emission_sphere_radius = 0.3 * s
	dust.position.y = 0.25 * s
	dust.direction = Vector3.UP
	dust.spread = 70.0
	dust.initial_velocity_min = 0.6 + 0.4 * s
	dust.initial_velocity_max = 1.4 + 0.7 * s
	holder.add_child(dust)
	var ring := _dust(int(6 + 4 * s), 0.15 + 0.25 * s, 0.9 + 0.2 * s)
	ring.emission_shape = CPUParticles3D.EMISSION_SHAPE_RING
	ring.emission_ring_axis = Vector3.UP
	ring.emission_ring_radius = 0.42 * s
	ring.emission_ring_inner_radius = 0.3 * s
	ring.emission_ring_height = 0.05
	ring.position.y = 0.1
	ring.direction = Vector3.UP
	ring.spread = 90.0
	ring.flatness = 0.85
	ring.initial_velocity_min = 1.2 + 0.5 * s
	ring.initial_velocity_max = 2.0 + 0.8 * s
	holder.add_child(ring)
	holder.add_child(_chunks(int(3 + 2 * s + (4 if big else 0)), s))
	return holder


## A fighter fell at [at]: a small puff of dust about [width] across.
func _poof(at: Vector3, width: float) -> void:
	var e: Node3D = pooled("poof", func() -> Node3D:
		var h := Node3D.new()
		var p := _dust(9, 0.3, 0.55)
		p.position.y = 0.1
		p.direction = Vector3.UP
		p.spread = 90.0
		p.flatness = 0.8
		p.initial_velocity_min = 0.9
		p.initial_velocity_max = 1.7
		h.add_child(p)
		return h)
	var p := e.get_child(0) as CPUParticles3D
	p.emission_sphere_radius = 0.22 * width
	p.scale_amount_min = 0.3 * width * 0.7
	p.scale_amount_max = 0.3 * width * 1.3
	fire(e, at, 1.0)


## A burst of kind [key] from the pool, made by [build] while the pool is not full. The pool
## hands out its oldest burst once it is, so a busy fight reuses nodes instead of making them.
func pooled(key: String, build: Callable) -> Node3D:
	var pool: Array = pools.get(key, [])
	if pool.is_empty():
		pools[key] = pool
	if pool.size() < POOL:
		var n: Node3D = build.call()
		n.visible = false
		add_child(n)
		pool.append([n, 0.0])
		return n
	# The front is the one fired longest ago; it goes to the back as the newest.
	var e: Array = pool.pop_front()
	pool.append(e)
	return e[0]


## Fires pooled burst [n] at [at] for [life] seconds: every emitter in it starts again. It shows
## from the next frame, once the emitters have placed their particles (see _process).
func fire(n: Node3D, at: Vector3, life: float) -> void:
	n.position = at
	n.visible = false
	for c in n.get_children():
		if c is CPUParticles3D:
			(c as CPUParticles3D).restart()
	fresh.append(n)
	for key in pools:
		for e in pools[key]:
			if e[0] == n:
				e[1] = clock + life
				return


## A tree of the woods (forest.gd) standing at [at] lets go of the ground as the clearing reaches
## it: a spray of leaves bursts from its crown [crown] tiles up and tumbles down slowly, and a low
## ring of dust rises at its foot. [size] is the tree's scale; a birch's leaves are yellower.
func leaves(at: Vector3, crown: float, size: float, birch := false) -> void:
	var holder := Node3D.new()
	holder.position = at
	add_child(holder)
	var p := _chunks(int(9 + 5 * size), 0.45 * size)
	p.position.y = crown
	p.lifetime = 1.4
	p.spread = 80.0
	p.gravity = Vector3(0, -2.0, 0)
	p.damping_min = 1.8
	p.damping_max = 3.0
	p.initial_velocity_min = 1.6 + 0.3 * size
	p.initial_velocity_max = 3.0 + 0.6 * size
	p.scale_amount_min = 0.14 + 0.03 * size
	p.scale_amount_max = 0.22 + 0.04 * size
	# Flat chips, so they flutter as they turn.
	p.mesh = leaf
	var green := Gradient.new()
	green.set_color(0, Color("8fbf45" if birch else "4f9a35").srgb_to_linear())
	green.set_color(1, Color("6fa23a" if birch else "2f7a45").srgb_to_linear())
	green.add_point(0.5, Color("d8df6a" if birch else "82c44e").srgb_to_linear())
	p.color_initial_ramp = green
	holder.add_child(p)
	var dust := _dust(int(4 + 2 * size), 0.16 + 0.12 * size, 0.8)
	dust.emission_shape = CPUParticles3D.EMISSION_SHAPE_RING
	dust.emission_ring_axis = Vector3.UP
	dust.emission_ring_radius = 0.3 * size
	dust.emission_ring_inner_radius = 0.15 * size
	dust.emission_ring_height = 0.05
	dust.position.y = 0.08
	dust.direction = Vector3.UP
	dust.spread = 90.0
	dust.flatness = 0.85
	dust.initial_velocity_min = 0.6
	dust.initial_velocity_max = 1.2 + 0.3 * size
	# Forest earth: a lighter, greener dust than a building's.
	var ramp := Gradient.new()
	ramp.set_color(0, Color(0.86, 0.85, 0.72, 0.75))
	ramp.set_color(1, Color(0.66, 0.66, 0.52, 0.0))
	dust.color_ramp = ramp
	holder.add_child(dust)
	_burst(holder, 1.6)


func _burst(n: Node3D, life: float) -> void:
	n.visible = false
	bursts.append([n, clock + life])


## A one-shot burst of [n] dust puffs of about [scale] tiles that lives [life] seconds.
func _dust(n: int, scale: float, life: float) -> CPUParticles3D:
	var p := CPUParticles3D.new()
	p.amount = maxi(n, 1)
	p.lifetime = life
	p.one_shot = true
	# All at once: a particle still waiting its turn draws as a black quad (see _process).
	p.explosiveness = 1.0
	p.local_coords = false
	p.emission_shape = CPUParticles3D.EMISSION_SHAPE_SPHERE
	p.gravity = Vector3(0, 0.25, 0)
	p.damping_min = 2.5
	p.damping_max = 4.0
	p.scale_amount_min = scale * 0.7
	p.scale_amount_max = scale * 1.3
	if dust_grow == null:
		dust_grow = Curve.new()
		dust_grow.max_value = 1.25
		dust_grow.add_point(Vector2(0.0, 0.45))
		dust_grow.add_point(Vector2(0.25, 1.0))
		dust_grow.add_point(Vector2(1.0, 1.25))
		dust_ramp = Gradient.new()
		dust_ramp.set_color(0, Color(0.96, 0.92, 0.84, 0.9))
		dust_ramp.set_color(1, Color(0.78, 0.72, 0.62, 0.0))
		dust_ramp.add_point(0.55, Color(0.86, 0.8, 0.7, 0.7))
	p.scale_amount_curve = dust_grow
	p.color_ramp = dust_ramp
	p.mesh = _facing()
	p.material_override = dust_mat
	p.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	p.emitting = true
	return p


## A unit quad that faces the camera. The puffs are not billboards: the Compatibility renderer
## draws billboard particles at full size whatever their scale, so they could not grow or vary.
## The battle camera only pans and zooms, so the quad is made again only when it turns.
func _facing() -> ArrayMesh:
	var cam := get_viewport().get_camera_3d()
	var b := cam.global_basis.orthonormalized() if cam != null else Basis()
	if quad != null and b.is_equal_approx(quad_for):
		return quad
	quad_for = b
	var verts := PackedVector3Array()
	var uvs := PackedVector2Array()
	var normals := PackedVector3Array()
	for c in [Vector2(0, 0), Vector2(1, 0), Vector2(1, 1), Vector2(0, 0), Vector2(1, 1), Vector2(0, 1)]:
		verts.append(b.x * (c.x - 0.5) + b.y * (0.5 - c.y))
		uvs.append(c)
		normals.append(b.z)
	var arrays := []
	arrays.resize(Mesh.ARRAY_MAX)
	arrays[Mesh.ARRAY_VERTEX] = verts
	arrays[Mesh.ARRAY_TEX_UV] = uvs
	arrays[Mesh.ARRAY_NORMAL] = normals
	quad = ArrayMesh.new()
	quad.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arrays)
	return quad


## [n] chunks of stone and timber thrown up and out from a building [s] tiles wide.
func _chunks(n: int, s: float) -> CPUParticles3D:
	var p := CPUParticles3D.new()
	p.amount = maxi(n, 1)
	p.lifetime = 0.9
	p.one_shot = true
	p.explosiveness = 1.0
	p.local_coords = false
	p.emission_shape = CPUParticles3D.EMISSION_SHAPE_SPHERE
	p.emission_sphere_radius = 0.25 * s
	p.position.y = 0.35 * s
	p.direction = Vector3.UP
	p.spread = 55.0
	p.gravity = Vector3(0, -14.0, 0)
	p.initial_velocity_min = 3.0 + 0.4 * s
	p.initial_velocity_max = 4.5 + 0.6 * s
	p.angular_velocity_min = -540.0
	p.angular_velocity_max = 540.0
	p.particle_flag_rotate_y = true
	p.scale_amount_min = 0.1 + 0.02 * s
	p.scale_amount_max = 0.17 + 0.03 * s
	if chunk_shrink == null:
		chunk_shrink = Curve.new()
		chunk_shrink.add_point(Vector2(0.0, 1.0))
		chunk_shrink.add_point(Vector2(0.75, 1.0))
		chunk_shrink.add_point(Vector2(1.0, 0.0))
		# Stone grey to timber brown. The clay shader encodes vertex colours to sRGB, so they go in linear.
		stone_mix = Gradient.new()
		stone_mix.set_color(0, Color("6f6a62").srgb_to_linear())
		stone_mix.set_color(1, Color("6a4a2e").srgb_to_linear())
		stone_mix.add_point(0.5, Color("9a8a70").srgb_to_linear())
	p.scale_amount_curve = chunk_shrink
	p.color_initial_ramp = stone_mix
	p.mesh = cube
	p.material_override = chunk_mat
	p.emitting = true
	return p


## Draws one puff and one chunk for a frame under the camera, too small to see, so their shaders
## compile while the village loads and not when the first building falls.
func _warm() -> void:
	var cam := get_viewport().get_camera_3d()
	if cam == null:
		return
	var d := _dust(1, 0.001, 0.2)
	var c := _chunks(1, 0.001)
	c.scale_amount_min = 0.001
	c.scale_amount_max = 0.001
	for p in [d, c]:
		p.gravity = Vector3.ZERO
		p.initial_velocity_min = 0.0
		p.initial_velocity_max = 0.0
		p.position = Vector3.ZERO
		cam.add_child(p)
		p.position = Vector3(0, 0, -2.0)
		_burst(p, 0.3)


static func _puff_texture() -> Texture2D:
	var n := 64
	var img := Image.create(n, n, false, Image.FORMAT_RGBA8)
	for j in n:
		for i in n:
			var d := Vector2((i + 0.5) / n * 2.0 - 1.0, (j + 0.5) / n * 2.0 - 1.0).length()
			# A flat disc with a short soft rim, so the dust reads as cartoon puffs, not haze, and
			# a shade towards the lower right, away from the sun.
			var shade := 1.0 - 0.16 * smoothstep(0.1, 0.9, (i + j) / float(2 * n) + d * 0.3)
			img.set_pixel(i, j, Color(shade, shade, shade * 0.97, clampf((1.0 - d) / 0.18, 0.0, 1.0)))
	img.generate_mipmaps()
	return ImageTexture.create_from_image(img)
