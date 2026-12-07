extends Node3D
## The fight's moving parts, from the effects the app sends (stage/Fx.kt SHOT, AIM, STRIKE, TRAP):
## towers that turn to whom they follow and shoot, shots that fly and land, blows that spark,
## traps that snap or burn, and buildings that come down instead of vanishing.
##
## Every node here is made once and reused: shots, rings, scorch marks and flashes sit in pools,
## and the particle bursts are fx.gd's pooled ones. A frame only moves what is already there.
##
## The towers' moving parts are empties in their models, named pivot_<part> (tools/art/defence.py):
## the tower's archer and the arrow on its string, the air post's crossbow, the mortar's mount,
## barrel and banner. They move only in a battle (main.in_battle), so the village stays still.

## Shot kinds (stage/Fx.kt ShotKind).
const TOWER_ARROW := 1
const SHELL := 2
const BOLT := 3
const ARROW := 4
const STONE := 5
const WEB := 6
const BOULDER := 7

## The effects this file plays (stage/Fx.kt).
const SHOT := 7
const AIM := 8
const STRIKE := 9
const TRAP := 10

## Shots that can be in the air at once; past that the oldest one is reused.
const SHOTS := 24
## Rings, scorch marks and flashes that can show at once.
const MARKS := 6

## Where the mortar's muzzle and the air post's bolt tip sit from their pivots at rest, and the way
## the barrel, the crossbow and the archer point at rest (tools/art/defence.py).
const MUZZLE := Vector3(0.23, 0.483, 0.23)
const BARREL_REST := Vector3(0.3, 0.66, 0.3)
const BOLT_TIP := Vector3(0.23, 0.34, -0.14)
const BOW_REST := Vector3(0.36, 0.34, -0.22)
const ARCHER_REST := Vector3(1.0, 0.0, 1.0)
## Where the archer's bow hand is from its feet, along its facing and up.
const BOW_HAND := Vector2(0.1, 0.16)

## How high each kind of shot climbs over the middle of its flight: a base and a share of its length.
const ARC := {TOWER_ARROW: [0.15, 0.06], SHELL: [2.2, 0.22], BOLT: [0.05, 0.02], ARROW: [0.15, 0.07], STONE: [0.3, 0.1], WEB: [0.3, 0.08], BOULDER: [0.9, 0.15]}

var main: Node3D
var fx: Node3D
var clock := 0.0

## The towers of the battle on show, by structure id: their pivots and how they are turned now.
var towers := {}
## The pooled shots, the next one to hand out, and the marks on the ground and in the air.
var shots := []
var next_shot := 0
var rings := []
var scorches := []
var flashes := []
## Buildings coming down, and traps snapping, with their clocks.
var falling := []
## Towers whose model went this frame, and the three pools of marks, kept so a frame allocates nothing.
var gone := []
var marks := []
var snaps := []

var heads := {}
var inks := {}
var head_mats := {}
var ink_mat := StandardMaterial3D.new()
var trail_box := BoxMesh.new()
var smoke_mat := StandardMaterial3D.new()
var fire_mat := StandardMaterial3D.new()
var ring_mesh: ArrayMesh
var disc_mesh: ArrayMesh
var star_tex: Texture2D
var smoke_grow: Curve
var smoke_ramp: Gradient
var fire_ramp: Gradient
var spark_ramp: Gradient
var earth_mix: Gradient
var wood_mix: Gradient
var web_ramp: Gradient


func _ready() -> void:
	ink_mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	ink_mat.albedo_color = Color("2b2230")
	ink_mat.cull_mode = BaseMaterial3D.CULL_FRONT
	trail_box.size = Vector3.ONE
	for m in [smoke_mat, fire_mat]:
		m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
		m.vertex_color_use_as_albedo = true
		m.albedo_texture = fx.puff_tex
		m.cull_mode = BaseMaterial3D.CULL_DISABLED
	smoke_mat.render_priority = 1
	fire_mat.render_priority = 3
	fire_mat.no_depth_test = true
	_shapes()
	_ramps()
	for k in [TOWER_ARROW, SHELL, BOLT, ARROW, STONE, WEB, BOULDER]:
		_head(k)
	for i in SHOTS:
		shots.append(_shot())
	for i in MARKS:
		rings.append(_mark(ring_mesh, false))
		scorches.append(_mark(disc_mesh, false))
		flashes.append(_mark(null, true))
	marks = [rings, scorches, flashes]


## Plays the effect at [o] in [f] (fx.gd hands over SHOT, AIM, STRIKE and TRAP).
func play(f: PackedFloat32Array, o: int) -> void:
	var id := int(f[o + 1])
	var move := f[o + 3] > 0.5
	match int(f[o]):
		SHOT:
			_launch(id, int(f[o + 5]), Vector3(f[o + 2], 0.0, f[o + 4]), Vector3(f[o + 6], 0.0, f[o + 7]), f[o + 8], int(f[o + 9]), move)
		AIM:
			var t = _tower(id)
			if t != null:
				t.target = int(f[o + 5])
		STRIKE:
			_strike(id, Vector3(f[o + 2], 0.0, f[o + 4]), f[o + 5], f[o + 6] > 0.5, move)
		TRAP:
			_trap(id, Vector3(f[o + 2], 0.0, f[o + 4]), f[o + 5], f[o + 6] > 0.5, move)


## Finds the towers of a battle scene, so they idle before anyone comes in reach.
func scan() -> void:
	for key in main.items:
		if str(key).begins_with("s:"):
			_tower(int(str(key).substr(2)))


func _process(delta: float) -> void:
	delta = minf(delta, 0.05)
	clock += delta
	if main.in_battle:
		for id in towers:
			if not _pose(towers[id], delta):
				gone.append(id)
		# Erased after the loop, as a dictionary may not change while it is walked.
		if not gone.is_empty():
			for id in gone:
				towers.erase(id)
			gone.clear()
	for s in shots:
		if s.on:
			_fly(s, delta)
	for list in marks:
		for m in list:
			if m.on:
				_fade(m, delta)
	var i := 0
	while i < falling.size():
		if _fall(falling[i], delta):
			i += 1
		else:
			falling.remove_at(i)
	i = 0
	while i < snaps.size():
		if _snap(snaps[i], delta):
			i += 1
		else:
			snaps.remove_at(i)


# --- Towers ------------------------------------------------------------------------------------

## Tower s:[id] with its pivots, found once per model node; null for a building that does not move.
func _tower(id: int):
	var e = main.items.get("s:%d" % id)
	if e == null or not is_instance_valid(e.node):
		return null
	var t = towers.get(id)
	if t != null and t.node == e.node:
		return t
	var n: Node3D = e.node
	var parts := {}
	for name in ["barrel", "mount", "flag", "archer", "nock", "bow"]:
		var p := n.find_child("pivot_" + name, true, false) as Node3D
		if p != null:
			parts[name] = p
	if parts.is_empty():
		return null
	var rest := {}
	for name in parts:
		rest[name] = (parts[name] as Node3D).transform
	var kind := "mortar" if parts.has("barrel") else "tower" if parts.has("archer") else "airpost"
	var d: Vector3 = BARREL_REST if kind == "mortar" else ARCHER_REST if kind == "tower" else BOW_REST
	t = {"node": n, "kind": kind, "parts": parts, "rest": rest, "target": -1, "since": 9.0, "phase": float(id) * 1.7,
		"yaw0": atan2(d.x, d.z), "pitch0": atan2(d.y, Vector2(d.x, d.z).length()), "yaw": atan2(d.x, d.z), "pitch": atan2(d.y, Vector2(d.x, d.z).length())}
	t.axis0 = Vector3.UP.cross(Vector3(sin(t.yaw0), 0.0, cos(t.yaw0))).normalized()
	towers[id] = t
	return t


## Where tower [t] would point at [world]: its yaw and its pitch, in the model's own frame.
func _aim_at(t: Dictionary, world: Vector3) -> Vector2:
	var pivot: Node3D = t.parts.get("barrel", t.parts.get("bow", t.parts.get("archer")))
	var d: Vector3 = (t.node as Node3D).to_local(world) - pivot.position
	var flat := Vector2(d.x, d.z).length()
	var pitch: float
	match t.kind:
		"mortar":
			# A mortar lobs: the nearer the target, the steeper the barrel.
			pitch = deg_to_rad(lerpf(74.0, 50.0, clampf((flat - 2.0) / 7.0, 0.0, 1.0)))
		"airpost":
			pitch = clampf(atan2(d.y, flat), deg_to_rad(12.0), deg_to_rad(70.0))
		_:
			pitch = 0.0
	return Vector2(atan2(d.x, d.z), pitch)


## Turns and works tower [t] for a frame; false once its model is gone.
func _pose(t: Dictionary, delta: float) -> bool:
	if not is_instance_valid(t.node) or not (t.node as Node3D).is_inside_tree():
		return false
	t.since += delta
	var want: Vector2
	var a = main.actors.get(int(t.target)) if t.target >= 0 else null
	if a != null and (a.node as Node3D).visible:
		want = _aim_at(t, (a.node as Node3D).global_position + Vector3(0, 0.6 if t.kind == "airpost" else 0.3, 0))
	else:
		# Nobody in reach: the archer and the crossbow look round, the barrel settles to its rest.
		var look := 0.0 if t.kind == "mortar" else 0.75 * sin(clock * 0.45 + t.phase) + 0.25 * sin(clock * 1.3 + t.phase * 2.0)
		want = Vector2(t.yaw0 + look, t.pitch0)
	var k := 1.0 - exp(-delta * (9.0 if t.kind != "mortar" else 5.0))
	t.yaw = lerp_angle(t.yaw, want.x, k)
	t.pitch = lerpf(t.pitch, want.y, k)
	var turn := Basis(Vector3.UP, t.yaw - t.yaw0)
	# A recoil: out at once, back over a third of a second.
	var kick := clampf(t.since / 0.03, 0.0, 1.0) * exp(-maxf(t.since - 0.03, 0.0) * 7.0)
	match t.kind:
		"mortar":
			var tilt := turn * Basis(t.axis0, -(t.pitch - t.pitch0))
			var p: Node3D = t.parts.barrel
			var back: Vector3 = tilt * BARREL_REST.normalized()
			p.transform = Transform3D(tilt.scaled(Vector3(1.0 + 0.1 * kick, 1.0 - 0.12 * kick, 1.0 + 0.1 * kick)), t.rest.barrel.origin - back * 0.13 * kick)
			t.parts.mount.transform = Transform3D(turn, t.rest.mount.origin - Vector3(0, 0.03 * kick, 0))
		"airpost":
			var tilt := turn * Basis(t.axis0, -(t.pitch - t.pitch0))
			var back: Vector3 = tilt * BOW_REST.normalized()
			t.parts.bow.transform = Transform3D(tilt, t.rest.bow.origin - back * 0.08 * kick)
		"tower":
			# Just after the loose the archer snaps forward; with someone in reach it then nocks
			# again and draws, leaning back, and holds until the next shot.
			var drawing: bool = a != null
			var draw := (1.0 - exp(-maxf(t.since - 0.3, 0.0) * 6.0)) if drawing else 0.0
			var lean := deg_to_rad(12.0) * exp(-t.since * 9.0) - deg_to_rad(8.0) * draw
			var b := turn * Basis(Vector3(cos(t.yaw0), 0.0, -sin(t.yaw0)), lean)
			t.parts.archer.transform = Transform3D(b, t.rest.archer.origin)
			var fwd: Vector3 = b * ARCHER_REST.normalized()
			var nock: Node3D = t.parts.nock
			nock.visible = t.since > 0.22
			nock.transform = Transform3D(b, t.rest.nock.origin - fwd * 0.05 * draw)
	if t.parts.has("flag"):
		var sway: float = clock * 2.2 + t.phase
		t.parts.flag.transform = Transform3D(Basis(Vector3.UP, 0.3 * sin(sway)) * Basis(Vector3.RIGHT, 0.06 * sin(sway * 1.6)), t.rest.flag.origin)
	return true


## Where a shot from tower [t] leaves: the muzzle, the bolt's tip or the archer's bow hand.
func _muzzle(t: Dictionary) -> Vector3:
	match t.kind:
		"mortar":
			return (t.parts.barrel as Node3D).global_transform * (MUZZLE - Vector3.ZERO)
		"airpost":
			return (t.parts.bow as Node3D).global_transform * BOLT_TIP
		_:
			var f := ARCHER_REST.normalized()
			return (t.parts.archer as Node3D).global_transform * Vector3(f.x * BOW_HAND.x, BOW_HAND.y, f.z * BOW_HAND.x)


# --- Shots -------------------------------------------------------------------------------------

## Looses a shot of [kind] from [who] standing at [from] towards [to], following actor [target]
## while it flies, to land [time] seconds from now. [move] lets a shell's landing kick the camera.
func _launch(who: int, kind: int, from: Vector3, to: Vector3, time: float, target: int, move: bool) -> void:
	var start := from + Vector3(0, 1.4, 0)
	var from_tower := kind == TOWER_ARROW or kind == SHELL or kind == BOLT
	var t = _tower(who) if from_tower else null
	if t != null:
		# The shot leaves a barrel already turned to where it lands.
		var aim := _aim_at(t, to)
		t.yaw = aim.x
		t.pitch = aim.y if t.kind != "tower" else 0.0
		t.since = 0.0
		_pose(t, 0.0)
		start = _muzzle(t)
	elif not from_tower:
		var a = main.actors.get(who)
		if a != null:
			var n: Node3D = a.node
			start = n.global_position + n.global_basis.z.normalized() * 0.15 + Vector3(0, 0.45, 0)
		else:
			start = from + Vector3(0, 0.45, 0)
	var s: Dictionary = shots[next_shot]
	next_shot = (next_shot + 1) % SHOTS
	s.on = true
	s.kind = kind
	s.from = start
	s.to = to + Vector3(0, 0.05 if kind == SHELL else 0.35, 0)
	s.target = target
	s.t = 0.0
	s.time = maxf(time, 0.05)
	s.move = move
	var arc: Array = ARC.get(kind, [0.2, 0.05])
	s.apex = float(arc[0]) + float(arc[1]) * start.distance_to(s.to)
	var head: MeshInstance3D = s.head
	head.mesh = heads[kind]
	head.material_override = head_mats[kind]
	(s.ink as MeshInstance3D).mesh = inks[kind]
	s.node.visible = false
	s.trail.visible = kind != SHELL and kind != BOULDER and kind != STONE
	var tint: Color = Color(0.78, 0.6, 1.0, 0.45) if kind == WEB else Color(1.0, 0.97, 0.9, 0.5 if kind == BOLT else 0.35)
	(s.trail_mat as StandardMaterial3D).albedo_color = tint
	_place_shot(s, 0.0)
	var smoke: CPUParticles3D = s.smoke
	smoke.emitting = false
	if kind == SHELL:
		smoke.global_position = start
		smoke.restart()
		smoke.visible = false
		fx.fresh.append(smoke)
		_muzzle_blast(start, (s.to - start).normalized())
	fx.fresh.append(s.node)


## Moves shot [s] on by [delta] seconds, and lands it at the end of its flight.
func _fly(s: Dictionary, delta: float) -> void:
	s.t += delta
	# A shot follows its target, so it lands on the fighter the hit shows on.
	var a = main.actors.get(int(s.target)) if s.target >= 0 else null
	if a != null and (a.node as Node3D).visible:
		var p: Vector3 = (a.node as Node3D).global_position
		s.to = Vector3(p.x, s.to.y, p.z)
	var u: float = clampf(s.t / s.time, 0.0, 1.0)
	_place_shot(s, u)
	if s.kind == SHELL:
		(s.smoke as CPUParticles3D).global_position = (s.node as Node3D).global_position
		(s.head as Node3D).rotate_object_local(Vector3.RIGHT, delta * 9.0)
	if u >= 1.0:
		s.on = false
		s.node.visible = false
		s.trail.visible = false
		(s.smoke as CPUParticles3D).emitting = false
		_land(s.kind, s.to, s.move)


func _path(s: Dictionary, u: float) -> Vector3:
	return (s.from as Vector3).lerp(s.to, u) + Vector3(0, s.apex * 4.0 * u * (1.0 - u), 0)


func _place_shot(s: Dictionary, u: float) -> void:
	var p := _path(s, u)
	var ahead := _path(s, minf(u + 0.02, 1.0)) - _path(s, maxf(u - 0.02, 0.0))
	var n: Node3D = s.node
	n.position = p
	if ahead.length() > 1e-4:
		n.basis = Basis.looking_at(ahead.normalized(), Vector3.UP if absf(ahead.normalized().y) < 0.99 else Vector3.RIGHT)
	# A faint streak back along the last stretch of the path.
	if s.trail.visible:
		var tail := _path(s, maxf(u - 0.16, 0.0))
		var d := p - tail
		var tr: MeshInstance3D = s.trail
		if d.length() < 0.02:
			tr.scale = Vector3.ONE * 0.001
		else:
			tr.position = (p + tail) * 0.5
			var b := Basis.looking_at(d.normalized(), Vector3.UP if absf(d.normalized().y) < 0.99 else Vector3.RIGHT)
			# Scaled along its own axes, so the streak runs down the path behind the shot.
			tr.basis = Basis(b.x * 0.025, b.y * 0.025, b.z * d.length())


## What a shot of [kind] does as it lands at [at].
func _land(kind: int, at: Vector3, move: bool) -> void:
	var ground := Vector3(at.x, 0.0, at.z)
	match kind:
		SHELL:
			_ring(ground, 1.6, 0.4, Color(1.0, 0.9, 0.72, 0.85))
			_scorch(ground, 0.75, 4.0)
			_flash(ground + Vector3(0, 0.35, 0), 1.3, 0.16, Color(1.0, 0.78, 0.4))
			fx.fire(fx.pooled("shell_dust", _shell_dust), ground, 1.4)
			fx.fire(fx.pooled("shell_earth", _shell_earth), ground, 1.0)
			if move:
				# A kick of the camera, softer the further from the middle of the view it lands.
				var c: PackedFloat32Array = main.last_camera
				var d := Vector2(c[0] - at.x, c[1] - at.z).length() if c.size() >= 2 else 0.0
				fx.kick(0.11 * clampf(1.2 - d / 12.0, 0.3, 1.0), 0.28)
		STONE, BOULDER:
			fx.fire(fx.pooled("stone_dust", _stone_dust), ground, 0.8)
		WEB:
			_burst_at("web", at, 0.6)
		_:
			_burst_at("spark", at, 0.45)


func _burst_at(key: String, at: Vector3, life: float) -> void:
	fx.fire(fx.pooled(key, func() -> Node3D: return _sparks(key)), at, life)


## The mortar fires: a flash at the muzzle, a ring of smoke round it and a spray of sparks.
func _muzzle_blast(at: Vector3, dir: Vector3) -> void:
	_flash(at + dir * 0.1, 0.8, 0.12, Color(1.0, 0.82, 0.45))
	var ring: Node3D = fx.pooled("smoke_ring", _smoke_ring)
	ring.basis = Basis.looking_at(dir, Vector3.UP if absf(dir.y) < 0.99 else Vector3.RIGHT)
	fx.fire(ring, at, 1.0)
	var sp: Node3D = fx.pooled("muzzle_sparks", func() -> Node3D: return _sparks("muzzle"))
	sp.basis = Basis.looking_at(dir, Vector3.UP if absf(dir.y) < 0.99 else Vector3.RIGHT)
	fx.fire(sp, at, 0.6)


# --- Blows, traps and falls ----------------------------------------------------------------------

## Fighter [who]'s blow lands at [at]: a spark where it strikes, a thud of dust for a heavy one,
## and for the Keeper's staff a burst of the Hearth's flame and a ring along the ground.
func _strike(who: int, at: Vector3, heavy: float, keeper: bool, move: bool) -> void:
	var a = main.actors.get(who)
	var hit := at + Vector3(0, 0.35, 0)
	if a != null:
		# The weapon lands in front of the striker, on the line to its foe.
		var n: Node3D = a.node
		hit = n.global_position + n.global_basis.z.normalized() * (0.45 if keeper else 0.3) + Vector3(0, 0.05 if keeper else 0.35, 0)
	_flash(hit, 0.35 + 0.25 * heavy, 0.1, Color(1.0, 0.95, 0.8))
	if keeper:
		var ground := Vector3(hit.x, 0.0, hit.z)
		fx.fire(fx.pooled("keeper_flame", _keeper_flame), ground, 0.9)
		_ring(ground, 0.9, 0.3, Color(1.0, 0.71, 0.23, 0.9))
		_scorch(ground, 0.35, 2.0)
		_flash(ground + Vector3(0, 0.25, 0), 0.9, 0.14, Color(1.0, 0.7, 0.3))
		if move:
			fx.kick(0.045, 0.18)
	elif heavy > 0.8:
		fx.fire(fx.pooled("thud", _thud), Vector3(hit.x, 0.0, hit.z), 0.7)


## Trap [index] went off at [at]: a spike pit's stakes snap up in a spray of splinters, a fire jar
## bursts in a ring of flame [radius] wide.
func _trap(index: int, at: Vector3, radius: float, fire: bool, _move: bool) -> void:
	snaps.append({"key": "trap:%d" % index, "t": 0.0})
	if fire:
		var r: Node3D = fx.pooled("flame_ring", _flame_ring)
		r.scale = Vector3.ONE * maxf(radius, 0.5)
		fx.fire(r, at, 1.0)
		_ring(at, radius, 0.35, Color(1.0, 0.62, 0.25, 0.9))
		_scorch(at, radius * 0.6, 4.0)
		_flash(at + Vector3(0, 0.3, 0), radius, 0.15, Color(1.0, 0.75, 0.35))
	else:
		fx.fire(fx.pooled("splinters", _splinters), at, 0.8)


func _snap(e: Dictionary, delta: float) -> bool:
	e.t += delta
	var it = main.items.get(e.key)
	if it == null or not is_instance_valid(it.node):
		return e.t < 0.2
	var u: float = e.t / 0.32
	var n: Node3D = it.node
	# Up out of the ground, past its height and back.
	n.scale = Vector3(1.0, 1.0 if u >= 1.0 else 0.2 + 1.05 * sin(minf(u * 1.4, 1.0) * PI * 0.5) - 0.25 * maxf(u - 0.7, 0.0) / 0.3, 1.0)
	return u < 1.0


## A building or a wall tile [n] comes down: it sinks and squashes into its dust with a lean, then
## goes. Its rubble (rubble_<size>) is already in its place and rises under it (main.gd).
func collapse(n: Node3D) -> void:
	var side := 1.0 if (int(n.position.x * 7.0 + n.position.z * 3.0) % 2) == 0 else -1.0
	falling.append({"node": n, "t": 0.0, "pos": n.position, "scale": n.scale, "rot": n.rotation, "side": side})


func _fall(e: Dictionary, delta: float) -> bool:
	e.t += delta
	var n: Node3D = e.node
	if not is_instance_valid(n):
		return false
	var u: float = e.t / 0.55
	if u >= 1.0:
		n.queue_free()
		return false
	var k := u * u
	var s: Vector3 = e.scale
	n.scale = Vector3(s.x * (1.0 + 0.12 * k), s.y * maxf(1.0 - 0.92 * k, 0.02), s.z * (1.0 + 0.12 * k))
	var r: Vector3 = e.rot
	n.rotation = r + Vector3(deg_to_rad(7.0) * k * e.side, 0.0, deg_to_rad(5.0) * k * e.side)
	var shake := sin(e.t * 60.0) * 0.03 * (1.0 - u)
	n.position = (e.pos as Vector3) + Vector3(shake, -0.06 * k, -shake)
	return true


# --- Marks: rings on the ground, scorch, flashes ------------------------------------------------

func _ring(at: Vector3, radius: float, life: float, colour: Color) -> void:
	var m := _free(rings)
	m.node.position = at + Vector3(0, 0.05, 0)
	m.on = true
	m.t = 0.0
	m.life = life
	m.size = radius
	m.colour = colour
	m.kind = "ring"
	_fade(m, 0.0)


func _scorch(at: Vector3, radius: float, life: float) -> void:
	var m := _free(scorches)
	m.node.position = at + Vector3(0, 0.035, 0)
	m.node.rotation.y = randf() * TAU
	m.on = true
	m.t = 0.0
	m.life = life
	m.size = radius
	m.colour = Color(0.2, 0.15, 0.13, 0.6)
	m.kind = "scorch"
	_fade(m, 0.0)


func _flash(at: Vector3, size: float, life: float, colour: Color) -> void:
	var m := _free(flashes)
	(m.node as MeshInstance3D).mesh = fx._facing()
	m.node.position = at
	m.on = true
	m.t = 0.0
	m.life = life
	m.size = size
	m.colour = colour
	m.kind = "flash"
	_fade(m, 0.0)


## The mark in [list] that is free, or else the one made longest ago.
func _free(list: Array) -> Dictionary:
	var best: Dictionary = list[0]
	for m in list:
		if not m.on:
			return m
		if m.t / m.life > best.t / best.life:
			best = m
	return best


func _fade(m: Dictionary, delta: float) -> void:
	m.t += delta
	var u: float = m.t / m.life
	var n: Node3D = m.node
	if u >= 1.0:
		m.on = false
		n.visible = false
		return
	n.visible = true
	var c: Color = m.colour
	match m.kind:
		"ring":
			# Out fast, thinning as it goes.
			var r: float = m.size * (0.25 + 0.75 * (1.0 - pow(1.0 - u, 3.0)))
			n.scale = Vector3(r, 1.0, r)
			c.a *= 1.0 - u
		"scorch":
			n.scale = Vector3(m.size, 1.0, m.size)
			c.a *= 1.0 - u * u
		"flash":
			var g: float = m.size * (0.5 + 0.5 * minf(u * 3.0, 1.0))
			n.scale = Vector3.ONE * g
			c.a = 1.0 - u
	(m.mat as StandardMaterial3D).albedo_color = c


# --- Making the pooled parts -----------------------------------------------------------------

func _shot() -> Dictionary:
	var n := Node3D.new()
	n.visible = false
	add_child(n)
	var head := MeshInstance3D.new()
	head.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	n.add_child(head)
	var ink := MeshInstance3D.new()
	ink.material_override = ink_mat
	ink.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	head.add_child(ink)
	var trail := MeshInstance3D.new()
	trail.mesh = trail_box
	var tm := StandardMaterial3D.new()
	tm.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	tm.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	trail.material_override = tm
	trail.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	trail.visible = false
	add_child(trail)
	var smoke := CPUParticles3D.new()
	smoke.amount = 14
	smoke.lifetime = 0.55
	smoke.local_coords = false
	smoke.emitting = false
	smoke.mesh = fx._facing()
	smoke.material_override = smoke_mat
	smoke.gravity = Vector3(0, 0.35, 0)
	smoke.direction = Vector3.UP
	smoke.spread = 180.0
	smoke.initial_velocity_min = 0.05
	smoke.initial_velocity_max = 0.2
	smoke.scale_amount_min = 0.12
	smoke.scale_amount_max = 0.2
	smoke.scale_amount_curve = smoke_grow
	smoke.color_ramp = smoke_ramp
	smoke.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(smoke)
	return {"node": n, "head": head, "ink": ink, "trail": trail, "trail_mat": tm, "smoke": smoke, "on": false,
		"kind": 0, "from": Vector3.ZERO, "to": Vector3.ZERO, "target": -1, "t": 0.0, "time": 1.0, "apex": 0.0, "move": false}


## The flying part of each kind of shot, and its ink hull. A stick lies along -z, the way a
## node looks, so it flies point first.
func _head(kind: int) -> void:
	var colour := Color("cfa672")
	var mesh: Mesh
	var hull: Mesh
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	match kind:
		TOWER_ARROW, ARROW:
			# The tower archer's arrow (tools/art/defence.py): a pale oak shaft and a steel point,
			# with red fletching so it reads as an arrow on the grass.
			mesh = _arrow(0.36, 0.01, 0.028, 0.07, 0.034, 0.09, Color("cfa672"), Color("c9d3db"), Color("f2706a"), 0.0)
			hull = _arrow(0.36, 0.01, 0.028, 0.07, 0.0, 0.0, Color(), Color(), Color(), 0.012)
		BOLT:
			# The air post's bolt: shorter and heavier for its length, with a steel head as big as the
			# one on the crossbow.
			mesh = _arrow(0.46, 0.017, 0.045, 0.1, 0.05, 0.12, Color("9c6b40"), Color("c9d3db"), Color("ece3c8"), 0.0)
			hull = _arrow(0.46, 0.017, 0.045, 0.1, 0.0, 0.0, Color(), Color(), Color(), 0.015)
		_:
			var r := {SHELL: 0.13, STONE: 0.07, WEB: 0.08, BOULDER: 0.12}.get(kind, 0.08) as float
			colour = {SHELL: Color("3e4048"), STONE: Color("9a8f7c"), WEB: Color("c4a0f8"), BOULDER: Color("5d6b3c")}.get(kind, colour)
			var s := SphereMesh.new()
			s.radius = r
			s.height = r * 2.0
			s.radial_segments = 8
			s.rings = 4
			var h := SphereMesh.new()
			h.radius = r + 0.025
			h.height = (r + 0.025) * 2.0
			h.radial_segments = 8
			h.rings = 4
			mesh = s
			hull = h
	if mesh is ArrayMesh:
		# The fletching is two flat fins, seen from both sides.
		m.vertex_color_use_as_albedo = true
		m.vertex_color_is_srgb = true
		m.cull_mode = BaseMaterial3D.CULL_DISABLED
	else:
		m.albedo_color = colour
	heads[kind] = mesh
	inks[kind] = hull
	head_mats[kind] = m


## An arrow [length] long from nock to point along -z, centred on its middle: a square shaft of
## half width [r], a four-sided point [head_r] wide at its base and [head_len] long, and two crossed
## fins [fin] out from the shaft along its last [fin_len]. With [grow] above 0 it is the ink hull:
## the shaft and the point grown by that much and no fins, as the fins are too thin to ink.
func _arrow(length: float, r: float, head_r: float, head_len: float, fin: float, fin_len: float,
		shaft: Color, point: Color, feather: Color, grow: float) -> ArrayMesh:
	var v := PackedVector3Array()
	var c := PackedColorArray()
	var tail := length * 0.5 + grow
	var neck := -length * 0.5 + head_len
	var tip := -length * 0.5 - grow * 2.0
	var w := r + grow
	var b := head_r + grow
	var corners := [Vector2(w, w), Vector2(-w, w), Vector2(-w, -w), Vector2(w, -w)]
	# The shaft: four sides and the nock's end; the point covers its front end.
	for i in 4:
		var p: Vector2 = corners[i]
		var q: Vector2 = corners[(i + 1) % 4]
		_face(v, c, [Vector3(p.x, p.y, tail), Vector3(q.x, q.y, tail), Vector3(q.x, q.y, neck), Vector3(p.x, p.y, neck)], Vector3(0, 0, (tail + neck) * 0.5), shaft)
	_face(v, c, [Vector3(w, w, tail), Vector3(-w, w, tail), Vector3(-w, -w, tail), Vector3(w, -w, tail)], Vector3(0, 0, 0), shaft)
	# The point: a pyramid on a square base, turned 45 degrees so its edges show from above.
	var base := []
	for i in 4:
		var a := TAU * i / 4.0
		base.append(Vector3(cos(a) * b, sin(a) * b, neck))
	var mid := Vector3(0, 0, (neck + tip) * 0.5)
	for i in 4:
		_face(v, c, [base[i], base[(i + 1) % 4], Vector3(0, 0, tip)], mid, point)
	_face(v, c, base, mid, point)
	# The fletching: one fin upright and one flat, each swept back from the shaft to the nock.
	if fin > 0.0:
		var front := tail - fin_len
		for axis in [Vector3.UP, Vector3.RIGHT]:
			for side in [1.0, -1.0]:
				var o: Vector3 = axis * side
				var quad := [o * r + Vector3(0, 0, front), o * (r + fin) + Vector3(0, 0, front + fin_len * 0.45),
					o * (r + fin) + Vector3(0, 0, tail), o * r + Vector3(0, 0, tail)]
				_face(v, c, quad, Vector3.ZERO, feather)
	return _array_mesh(v, c)


## Adds polygon [p] (a triangle or a flat quad) in colour [col], wound so that its front faces away
## from [inside]: Godot draws clockwise faces as fronts, and the ink hull culls them.
func _face(v: PackedVector3Array, c: PackedColorArray, p: Array, inside: Vector3, col: Color) -> void:
	for i in range(1, p.size() - 1):
		var a: Vector3 = p[0]
		var b: Vector3 = p[i]
		var d: Vector3 = p[i + 1]
		var n := (b - a).cross(d - a)
		if n.dot((a + b + d) / 3.0 - inside) > 0.0:
			var t := b
			b = d
			d = t
		for q in [a, b, d]:
			v.append(q)
			c.append(col)


func _mark(mesh: Mesh, flash: bool) -> Dictionary:
	var n := MeshInstance3D.new()
	n.mesh = mesh
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	m.cull_mode = BaseMaterial3D.CULL_DISABLED
	if flash:
		m.albedo_texture = star_tex
		m.no_depth_test = true
		m.render_priority = 4
	else:
		m.vertex_color_use_as_albedo = true
		m.render_priority = 1
	n.material_override = m
	n.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	n.visible = false
	add_child(n)
	return {"node": n, "mat": m, "on": false, "t": 0.0, "life": 1.0, "size": 1.0, "colour": Color.WHITE, "kind": ""}


## The flat ring of a shockwave and the soft disc of a scorch, both one unit wide, on the ground.
func _shapes() -> void:
	var segs := 28
	var v := PackedVector3Array()
	var c := PackedColorArray()
	for i in segs:
		var a0 := TAU * i / segs
		var a1 := TAU * (i + 1) / segs
		var o0 := Vector3(cos(a0), 0, sin(a0))
		var o1 := Vector3(cos(a1), 0, sin(a1))
		for p in [[o0, 1.0], [o0 * 0.8, 0.0], [o1, 1.0], [o1, 1.0], [o0 * 0.8, 0.0], [o1 * 0.8, 0.0]]:
			v.append(p[0])
			c.append(Color(1, 1, 1, p[1]))
	ring_mesh = _array_mesh(v, c)
	v = PackedVector3Array()
	c = PackedColorArray()
	for i in segs:
		var a0 := TAU * i / segs
		var a1 := TAU * (i + 1) / segs
		# A ragged rim, so the scorch reads as a burn and not a stamp.
		var r0 := 1.0 + 0.18 * sin(a0 * 5.0)
		var r1 := 1.0 + 0.18 * sin(a1 * 5.0)
		for p in [[Vector3.ZERO, 1.0], [Vector3(cos(a1) * r1, 0, sin(a1) * r1), 0.0], [Vector3(cos(a0) * r0, 0, sin(a0) * r0), 0.0]]:
			v.append(p[0])
			c.append(Color(1, 1, 1, p[1]))
	disc_mesh = _array_mesh(v, c)
	# The flash: a round glow with four short rays, white at the middle.
	var n := 64
	var img := Image.create(n, n, false, Image.FORMAT_RGBA8)
	for j in n:
		for i in n:
			var p := Vector2((i + 0.5) / n * 2.0 - 1.0, (j + 0.5) / n * 2.0 - 1.0)
			var d := p.length()
			var ray := maxf(1.0 - absf(p.x) * 7.0, 0.0) + maxf(1.0 - absf(p.y) * 7.0, 0.0)
			var a := clampf((0.55 - d) / 0.12, 0.0, 1.0) + clampf(ray * (1.0 - d), 0.0, 1.0)
			var w := clampf((0.3 - d) / 0.2, 0.0, 1.0)
			img.set_pixel(i, j, Color(1.0, 1.0 - 0.1 * (1.0 - w), 1.0 - 0.35 * (1.0 - w), clampf(a, 0.0, 1.0)))
	img.generate_mipmaps()
	star_tex = ImageTexture.create_from_image(img)


func _array_mesh(v: PackedVector3Array, c: PackedColorArray) -> ArrayMesh:
	var arrays := []
	arrays.resize(Mesh.ARRAY_MAX)
	arrays[Mesh.ARRAY_VERTEX] = v
	arrays[Mesh.ARRAY_COLOR] = c
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arrays)
	return m


func _ramps() -> void:
	smoke_grow = Curve.new()
	smoke_grow.max_value = 2.0
	smoke_grow.add_point(Vector2(0.0, 0.6))
	smoke_grow.add_point(Vector2(1.0, 2.0))
	smoke_ramp = _ramp(Color(0.62, 0.58, 0.55, 0.75), Color(0.75, 0.72, 0.68, 0.0))
	fire_ramp = _ramp(Color(1.0, 0.95, 0.7, 1.0), Color(0.55, 0.3, 0.2, 0.0))
	fire_ramp.add_point(0.3, Color(1.0, 0.62, 0.2, 0.95))
	spark_ramp = _ramp(Color("ffe9a8").srgb_to_linear(), Color("ff8a3d").srgb_to_linear())
	earth_mix = _ramp(Color("6a4a2e").srgb_to_linear(), Color("4b5a2a").srgb_to_linear())
	earth_mix.add_point(0.5, Color("8a6a44").srgb_to_linear())
	wood_mix = _ramp(Color("cfa672").srgb_to_linear(), Color("5e3d27").srgb_to_linear())
	web_ramp = _ramp(Color("e2ccff").srgb_to_linear(), Color("9a6ad8").srgb_to_linear())


func _ramp(a: Color, b: Color) -> Gradient:
	var g := Gradient.new()
	g.set_color(0, a)
	g.set_color(1, b)
	return g


## Tiny bright chips: a hit's spark, the mortar's muzzle sparks, a web's splat.
func _sparks(key: String) -> Node3D:
	var h := Node3D.new()
	var p: CPUParticles3D = fx._chunks(10 if key == "muzzle" else 6, 0.25)
	p.position = Vector3.ZERO
	p.emission_sphere_radius = 0.04
	p.lifetime = 0.35 if key != "muzzle" else 0.5
	p.spread = 70.0 if key != "spark" else 180.0
	p.direction = Vector3(0, 0, -1) if key == "muzzle" else Vector3.UP
	p.gravity = Vector3(0, -9.0, 0)
	p.initial_velocity_min = 1.5 if key != "muzzle" else 2.5
	p.initial_velocity_max = 3.0 if key != "muzzle" else 4.5
	p.scale_amount_min = 0.035
	p.scale_amount_max = 0.06
	p.color_initial_ramp = web_ramp if key == "web" else spark_ramp
	p.material_override = null
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.vertex_color_use_as_albedo = true
	p.material_override = m
	h.add_child(p)
	return h


## The shell's burst: earth and dust thrown up and out.
func _shell_dust() -> Node3D:
	var h := Node3D.new()
	var d: CPUParticles3D = fx._dust(10, 0.55, 1.3)
	d.emission_sphere_radius = 0.35
	d.position.y = 0.2
	d.direction = Vector3.UP
	d.spread = 60.0
	d.initial_velocity_min = 1.0
	d.initial_velocity_max = 2.2
	h.add_child(d)
	var ring: CPUParticles3D = fx._dust(8, 0.35, 0.9)
	ring.emission_shape = CPUParticles3D.EMISSION_SHAPE_RING
	ring.emission_ring_axis = Vector3.UP
	ring.emission_ring_radius = 0.5
	ring.emission_ring_inner_radius = 0.35
	ring.emission_ring_height = 0.05
	ring.position.y = 0.08
	ring.direction = Vector3.UP
	ring.spread = 90.0
	ring.flatness = 0.85
	ring.initial_velocity_min = 2.0
	ring.initial_velocity_max = 3.0
	h.add_child(ring)
	return h


func _shell_earth() -> Node3D:
	var h := Node3D.new()
	var c: CPUParticles3D = fx._chunks(8, 0.8)
	c.position.y = 0.1
	c.color_initial_ramp = earth_mix
	c.initial_velocity_min = 3.0
	c.initial_velocity_max = 5.0
	h.add_child(c)
	return h


func _stone_dust() -> Node3D:
	var h := Node3D.new()
	var d: CPUParticles3D = fx._dust(5, 0.22, 0.6)
	d.emission_sphere_radius = 0.08
	d.position.y = 0.1
	d.direction = Vector3.UP
	d.spread = 80.0
	d.flatness = 0.6
	d.initial_velocity_min = 0.6
	d.initial_velocity_max = 1.2
	h.add_child(d)
	return h


func _thud() -> Node3D:
	var h := Node3D.new()
	var d: CPUParticles3D = fx._dust(6, 0.22, 0.6)
	d.emission_shape = CPUParticles3D.EMISSION_SHAPE_RING
	d.emission_ring_axis = Vector3.UP
	d.emission_ring_radius = 0.2
	d.emission_ring_inner_radius = 0.1
	d.emission_ring_height = 0.02
	d.position.y = 0.06
	d.direction = Vector3.UP
	d.spread = 90.0
	d.flatness = 0.9
	d.initial_velocity_min = 1.0
	d.initial_velocity_max = 1.6
	h.add_child(d)
	return h


## The Keeper's staff on the ground: a burst of the Hearth's flame and sparks rising from it.
func _keeper_flame() -> Node3D:
	var h := Node3D.new()
	var f: CPUParticles3D = fx._dust(10, 0.3, 0.6)
	f.material_override = fire_mat
	f.color_ramp = fire_ramp
	f.emission_sphere_radius = 0.15
	f.position.y = 0.15
	f.direction = Vector3.UP
	f.spread = 35.0
	f.gravity = Vector3(0, 1.5, 0)
	f.initial_velocity_min = 1.0
	f.initial_velocity_max = 2.2
	h.add_child(f)
	var held := _sparks("spark")
	var s := held.get_child(0) as CPUParticles3D
	held.remove_child(s)
	held.free()
	s.position.y = 0.2
	h.add_child(s)
	return h


## A fire jar's burst: flame thrown out in a ring along the ground, one unit wide (scaled by the trap's reach).
func _flame_ring() -> Node3D:
	var h := Node3D.new()
	var f: CPUParticles3D = fx._dust(14, 0.32, 0.7)
	f.material_override = fire_mat
	f.color_ramp = fire_ramp
	f.emission_shape = CPUParticles3D.EMISSION_SHAPE_RING
	f.emission_ring_axis = Vector3.UP
	f.emission_ring_radius = 0.3
	f.emission_ring_inner_radius = 0.2
	f.emission_ring_height = 0.05
	f.position.y = 0.15
	f.direction = Vector3.UP
	f.spread = 90.0
	f.flatness = 0.7
	f.gravity = Vector3(0, 1.2, 0)
	f.initial_velocity_min = 1.8
	f.initial_velocity_max = 2.6
	h.add_child(f)
	return h


func _smoke_ring() -> Node3D:
	var h := Node3D.new()
	var r: CPUParticles3D = fx._dust(10, 0.16, 0.8)
	r.material_override = smoke_mat
	r.color_ramp = smoke_ramp
	r.emission_shape = CPUParticles3D.EMISSION_SHAPE_RING
	r.emission_ring_axis = Vector3(0, 0, 1)
	r.emission_ring_radius = 0.16
	r.emission_ring_inner_radius = 0.12
	r.emission_ring_height = 0.02
	r.direction = Vector3(0, 0, -1)
	r.spread = 70.0
	r.flatness = 0.0
	r.gravity = Vector3(0, 0.4, 0)
	r.initial_velocity_min = 0.6
	r.initial_velocity_max = 1.0
	h.add_child(r)
	return h


func _splinters() -> Node3D:
	var h := Node3D.new()
	var c: CPUParticles3D = fx._chunks(7, 0.4)
	c.position.y = 0.1
	c.color_initial_ramp = wood_mix
	c.scale_amount_min = 0.05
	c.scale_amount_max = 0.09
	c.initial_velocity_min = 2.0
	c.initial_velocity_max = 3.2
	h.add_child(c)
	return h
