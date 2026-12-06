extends Node3D
## The blight fog as a bank of cloud puffs round the open square, in the manner of a strategy
## game's search clouds: big soft heaps at the edge, larger and fewer further out. The bank is laid
## once per plot, and the shader hides the puffs inside the open square, so a bigger square parts
## the clouds instead of rebuilding them.

const SEED := 20261205

var near_mesh: MultiMeshInstance3D
var far_mesh: MultiMeshInstance3D
var floor_mesh: MeshInstance3D
var puff: ShaderMaterial
var floor_mat: ShaderMaterial
var laid_size := -1.0
var laid_open := INF
var open_now := -1.0
var tween: Tween


func _ready() -> void:
	puff = ShaderMaterial.new()
	puff.shader = load("res://clouds.gdshader")
	floor_mat = ShaderMaterial.new()
	floor_mat.shader = load("res://cloudfloor.gdshader")
	# The floor fades out towards the open square, so it is drawn with the transparent puffs and
	# has to go first: a puff's soft rim then blends over it, not under it.
	floor_mat.render_priority = -1
	near_mesh = _multi(_sphere(18, 9))
	far_mesh = _multi(_sphere(12, 6))
	floor_mesh = MeshInstance3D.new()
	var plane := PlaneMesh.new()
	plane.size = Vector2(160, 160)
	floor_mesh.mesh = plane
	floor_mesh.material_override = floor_mat
	floor_mesh.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(floor_mesh)
	visible = false


## Shows the bank round a square [open] tiles across in the middle of a plot [size] tiles across.
## A wider square than before parts the clouds over a few seconds.
func show_open(open: float, size: float) -> void:
	if size != laid_size or open < laid_open:
		_lay(open, size)
		_set_open(open / 2.0)
	elif open_now < 0.0 or not visible:
		_set_open(open / 2.0)
	elif open / 2.0 != open_now:
		if tween:
			tween.kill()
		tween = create_tween()
		tween.tween_method(_set_open, open_now, open / 2.0, 3.0).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
		open_now = open / 2.0
	visible = true


func clear() -> void:
	visible = false


func _set_open(h: float) -> void:
	open_now = h
	puff.set_shader_parameter("open_half", h)
	floor_mat.set_shader_parameter("open_half", h)


func _lay(open: float, size: float) -> void:
	laid_size = size
	laid_open = open
	var c := Vector2(size / 2.0, size / 2.0)
	puff.set_shader_parameter("centre", c)
	floor_mat.set_shader_parameter("centre", c)
	floor_mesh.position = Vector3(c.x, 0.05, c.y)
	var rnd := RandomNumberGenerator.new()
	rnd.seed = SEED + int(size)
	var near: Array = []
	var far: Array = []
	var inner := open / 2.0
	var reach := size / 2.0 + 16.0
	var step := 0.9
	var y := -reach
	while y < reach:
		var x := -reach
		while x < reach:
			var p := Vector2(x + rnd.randf_range(-0.45, 0.45), y + rnd.randf_range(-0.45, 0.45)) * 1.0
			x += step
			var d: float = max(abs(p.x), abs(p.y)) - inner
			if d < -0.6:
				continue
			# Puffs grow away from the edge: heaps of a tile or so at the edge, banks of two
			# tiles further out, so the edge is busy and ragged and the far bank is calm.
			var t: float = clamp(d / 6.0, 0.0, 1.0)
			var r := lerpf(0.75, 2.1, t) * rnd.randf_range(0.8, 1.25)
			var keep := 2.2 / (PI * r * r) * (1.6 if d < 1.5 else 1.0)
			if rnd.randf() > keep:
				continue
			var lift: float = clamp(d * 0.12, 0.0, 0.7)
			var at := Vector3(c.x + p.x, r * 0.32 + lift * rnd.randf(), c.y + p.y)
			var squash := Vector3(r, r * rnd.randf_range(0.72, 0.86), r * rnd.randf_range(0.9, 1.1))
			var xf := Transform3D(Basis.from_scale(squash).rotated(Vector3.UP, rnd.randf() * TAU), at)
			# A puff at the very edge may reach a little into the open ground, which rags the edge.
			var reach_in := rnd.randf_range(0.0, 0.9) if d < 1.2 else 0.6
			var custom := Color(at.x, at.z, rnd.randf() * TAU, reach_in)
			(near if r < 1.5 else far).append([xf, custom])
		y += step
	_fill(near_mesh, near)
	_fill(far_mesh, far)


func _fill(mm: MultiMeshInstance3D, puffs: Array) -> void:
	var m := mm.multimesh
	m.instance_count = 0
	m.use_custom_data = true
	m.transform_format = MultiMesh.TRANSFORM_3D
	m.instance_count = puffs.size()
	for i in puffs.size():
		m.set_instance_transform(i, puffs[i][0])
		m.set_instance_custom_data(i, puffs[i][1])
	# The shader moves puffs about, so the bounds stay generous.
	mm.custom_aabb = AABB(Vector3(-200, -5, -200), Vector3(400, 20, 400))


func _multi(mesh: Mesh) -> MultiMeshInstance3D:
	var mm := MultiMeshInstance3D.new()
	var m := MultiMesh.new()
	m.transform_format = MultiMesh.TRANSFORM_3D
	m.use_custom_data = true
	m.mesh = mesh
	mm.multimesh = m
	mm.material_override = puff
	mm.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(mm)
	return mm


func _sphere(segments: int, rings: int) -> SphereMesh:
	var s := SphereMesh.new()
	s.radius = 1.0
	s.height = 2.0
	s.radial_segments = segments
	s.rings = rings
	return s
