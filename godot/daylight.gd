extends Node3D
## The light of the time of day and the weather over the village. The scene's "daylight" holds
## them (stage/Scene.kt Daylight): "sun" from 0 at night to 1 by day, "warm" for the low sun of
## dawn and the golden hour, "arc" for the sun's way from rising (0) to setting (1), and "weather"
## by name. An empty one (battles, the campaign map) puts the light back as it always was.
##
## The models are cel-baked and drawn unlit, so the time of day reaches them as one colour they
## are multiplied by (the day_tint shader global, daylight.gdshaderinc). The lit ground takes the
## same colour in its own shaders; the sun here only moves, softens its shadows and flashes, and
## keeps the ground as bright as at noon, so the tint alone sets how dark the village is.

var main: Node
var sun: DirectionalLight3D
var env: Environment

## The light main.gd set up, which the village has by day and every other scene keeps.
const SUN_ENERGY := 0.38
const AMBIENT_ENERGY := 0.16
const SHADOW_OPACITY := 0.55
const SUN_TRAVEL := Vector3(0.45, -1.0, -0.75)
## The colour the world takes at night, and towards which the low sun pulls it at dawn and in the
## golden hour.
const NIGHT := Color(0.36, 0.43, 0.66)
const DAWN := Color(1.0, 0.86, 0.86)
const GOLDEN := Color(1.0, 0.85, 0.66)
## The rose of dusk, which the golden light turns to as the sun goes down.
const DUSK := Color(0.92, 0.76, 0.86)
## The darkest the world gets, as luma of the tint, so the village stays readable at night and in a
## storm; the lamps and the Hearth's glow carry the rest.
const DARKEST := 0.4
## How low the sun stands at rising and setting, in degrees; it is highest at noon, where the
## baked bands of the models have it.
const LOW_SUN := 24.0
## How far the sun swings round from its noon heading by evening, in degrees. More would cross the
## baked light of the models.
const SWING := 28.0
## Each weather: the colour it lays over the light, how much of the light still comes from the sun
## (the rest is soft sky light, so shadows fade), its haze (rgb and amount), rain and snow (share of
## the drops), and lightning.
const WEATHER := {
	"clear": {"tint": Color(1, 1, 1), "sun": 1.0, "haze": Color(0, 0, 0, 0)},
	"cloudy": {"tint": Color(0.86, 0.88, 0.93), "sun": 0.45, "haze": Color(0.8, 0.82, 0.86, 0.08)},
	"rain": {"tint": Color(0.74, 0.78, 0.86), "sun": 0.3, "haze": Color(0.7, 0.75, 0.82, 0.12), "rain": 0.55},
	"storm": {"tint": Color(0.6, 0.64, 0.76), "sun": 0.2, "haze": Color(0.55, 0.6, 0.7, 0.14), "rain": 1.0, "lightning": true},
	"snow": {"tint": Color(0.94, 0.96, 1.0), "sun": 0.55, "haze": Color(0.93, 0.95, 1.0, 0.14), "snow": 1.0},
	"fog": {"tint": Color(0.93, 0.94, 0.96), "sun": 0.25, "haze": Color(0.8, 0.83, 0.86, 0.32)},
}
## Quads in the shower mesh. A storm shows them all, rain a share.
const DROPS := 1600
## How far the glowing parts of the models (windows, water, embers) follow the night's tint. They
## dim less than the rest, so a window still glows, but not so bright that it outshines a lamp.
const GLOW_DIM := 0.5
## Seconds the light takes to move to a new time of day or weather.
const EASE := 0.8

## The light now and the light it moves to: tint, haze, sun share, heading and height.
var now := _neutral()
var goal := _neutral()
var shower: MeshInstance3D
var shower_mat: ShaderMaterial
var flash := 0.0
var next_flash := 0.0
var lightning := false
## The factor on the glow materials now, and how many there were, so they are set only on a change.
var glow_k := Color.WHITE
var glow_n := 0


func _ready() -> void:
	_put(now)
	set_process(false)


func apply(daylight: Dictionary) -> void:
	var first: bool = goal.get("neutral", false) != daylight.is_empty()
	goal = _neutral() if daylight.is_empty() else _light(daylight)
	var w: Dictionary = WEATHER.get(str(daylight.get("weather", "clear")), WEATHER["clear"])
	if daylight.is_empty():
		w = WEATHER["clear"]
	_shower(float(w.get("rain", 0.0)), float(w.get("snow", 0.0)))
	lightning = w.get("lightning", false)
	next_flash = randf_range(2.0, 6.0)
	# A new scene, as after a battle, takes its light at once; a change of hour or weather eases in.
	if first:
		now = goal.duplicate()
		_put(now)
	set_process(true)


func _process(delta: float) -> void:
	var k := minf(delta / EASE * 3.0, 1.0)
	var moving := false
	for key in ["tint", "haze"]:
		var a: Color = now[key]
		var b: Color = goal[key]
		now[key] = a.lerp(b, k)
		moving = moving or not a.is_equal_approx(b)
	for key in ["share", "heading", "height"]:
		var a: float = now[key]
		now[key] = lerpf(a, goal[key], k)
		moving = moving or absf(a - goal[key]) > 0.001
	if lightning:
		next_flash -= delta
		if next_flash <= 0.0:
			flash = 0.0
			next_flash = randf_range(5.0, 13.0)
		flash += delta
	_put(now)
	if shower != null and shower.visible:
		shower_mat.set_shader_parameter("centre", _looked_at())
	elif not moving and not lightning:
		set_process(false)


## The light by day, as main.gd sets it up.
func _neutral() -> Dictionary:
	return {"tint": Color.WHITE, "haze": Color(0, 0, 0, 0), "share": 1.0, "heading": 0.0, "height": _noon(), "glow": 0.0, "neutral": true}


## The light for daylight [d]: its tint, haze, how much of it comes from the sun, and where the sun stands.
func _light(d: Dictionary) -> Dictionary:
	var day := clampf(float(d.get("sun", 1.0)), 0.0, 1.0)
	var warm := clampf(float(d.get("warm", 0.0)), 0.0, 1.0)
	var arc := clampf(float(d.get("arc", 0.5)), 0.0, 1.0)
	var w: Dictionary = WEATHER.get(str(d.get("weather", "clear")), WEATHER["clear"])
	var tint := NIGHT.lerp(Color.WHITE, day)
	var evening := GOLDEN.lerp(DUSK, clampf((0.85 - day) / 0.4, 0.0, 1.0))
	tint *= Color.WHITE.lerp(DAWN if arc < 0.5 else evening, warm)
	tint *= w["tint"] as Color
	var luma := tint.get_luminance()
	if luma < DARKEST:
		tint = Color(tint.r, tint.g, tint.b) * (DARKEST / luma)
	# The sun only moves while it is up; the moon stands where the noon sun does.
	var up := smoothstep(0.0, 0.3, day)
	return {
		"tint": Color(tint.r, tint.g, tint.b),
		"haze": w["haze"],
		# At night the light is mostly soft moonlight and sky, so the shadows fade.
		"share": lerpf(0.45, 1.0, day) * float(w["sun"]),
		"heading": (arc - 0.5) * SWING * up,
		"height": lerpf(_noon(), lerpf(LOW_SUN, _noon(), sin(arc * PI)), up),
	}


## The noon sun's height in degrees, as main.gd points it.
func _noon() -> float:
	return rad_to_deg(asin(-SUN_TRAVEL.normalized().y))


## Puts light [l] on the sun, the ambient light and the shader globals.
func _put(l: Dictionary) -> void:
	var tint: Color = l["tint"]
	var f := _flash()
	if f > 0.0:
		tint = tint.lerp(Color(1.3, 1.35, 1.5), f * 0.7)
	RenderingServer.global_shader_parameter_set("day_tint", Vector4(tint.r, tint.g, tint.b, 1.0))
	var haze: Color = l["haze"]
	RenderingServer.global_shader_parameter_set("day_haze", Vector4(haze.r, haze.g, haze.b, haze.a))
	# The lamps glow as the world darkens, by night and under storm clouds alike.
	RenderingServer.global_shader_parameter_set("day_glow", clampf((1.0 - tint.get_luminance()) / (1.0 - DARKEST), 0.0, 1.0))
	_glows(Color.WHITE.lerp(tint, GLOW_DIM))
	if sun == null:
		return
	var height := deg_to_rad(float(l["height"]))
	var flat := Vector2(SUN_TRAVEL.x, SUN_TRAVEL.z).normalized().rotated(deg_to_rad(float(l["heading"])))
	var travel := Vector3(flat.x * cos(height), -sin(height), flat.y * cos(height))
	sun.look_at_from_position(Vector3.ZERO, travel, Vector3.UP)
	# Flat ground takes as much light as at noon, whatever the sun's height: the sun's share of it
	# comes from the sun and the rest from the sky, so the tint alone sets how bright the ground is.
	var noon_sun := SUN_ENERGY * sin(deg_to_rad(_noon()))
	var total := noon_sun + AMBIENT_ENERGY
	var share := noon_sun / total * float(l["share"])
	sun.light_energy = share * total / maxf(sin(height), 0.2) * (1.0 + f)
	sun.shadow_opacity = SHADOW_OPACITY * float(l["share"])
	if env != null:
		env.ambient_light_energy = (1.0 - share) * total


## Multiplies the models' shared glow materials (main.gd _share) by [k]. They are unshaded
## materials, which the day_tint global does not reach. Each keeps its own colour in a meta.
func _glows(k: Color) -> void:
	if main == null or (k.is_equal_approx(glow_k) and main.shared.size() == glow_n):
		return
	glow_k = k
	glow_n = main.shared.size()
	for m: BaseMaterial3D in main.shared.values():
		if m.shading_mode != BaseMaterial3D.SHADING_MODE_UNSHADED or m.resource_name == "ink":
			continue
		if not m.has_meta("day"):
			m.set_meta("day", m.albedo_color)
		var c: Color = m.get_meta("day")
		m.albedo_color = Color(c.r * k.r, c.g * k.g, c.b * k.b, c.a)


## How bright a lightning flash is now, from 0 to 1: two quick strokes.
func _flash() -> float:
	if not lightning:
		return 0.0
	var t := flash
	return maxf(1.0 - absf(t - 0.05) / 0.06, 0.0) + 0.8 * maxf(1.0 - absf(t - 0.22) / 0.08, 0.0)


## Shows rain ([rain] of the drops) or snow, or neither. Only falling weather needs frames, and
## the scene asks for them itself (Scene.fps).
func _shower(rain: float, snow: float) -> void:
	if rain <= 0.0 and snow <= 0.0:
		if shower != null:
			shower.visible = false
		return
	if shower == null:
		shower = MeshInstance3D.new()
		shower.mesh = _drops()
		shower_mat = ShaderMaterial.new()
		shower_mat.shader = load("res://weather.gdshader")
		shower.material_override = shower_mat
		shower.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		# The vertices hold random numbers, not positions, so the mesh's own bounds mean nothing.
		shower.custom_aabb = AABB(Vector3(-1000, -1000, -1000), Vector3(2000, 2000, 2000))
		add_child(shower)
	shower.visible = true
	var flakes := snow > 0.0
	shower_mat.set_shader_parameter("flakes", flakes)
	shower_mat.set_shader_parameter("density", snow * 0.5 if flakes else rain)
	shower_mat.set_shader_parameter("speed", 1.6 if flakes else 16.0)
	shower_mat.set_shader_parameter("size", Vector2(0.11, 0.11) if flakes else Vector2(0.035, 0.6))
	shower_mat.set_shader_parameter("colour", Color(1.0, 1.0, 1.0, 0.9) if flakes else Color(0.8, 0.87, 0.97, 0.55))
	shower_mat.set_shader_parameter("centre", _looked_at())


## The shower's mesh: [DROPS] quads, each vertex holding its quad's three random numbers in place
## of a position, its corner in UV and the quad's rank for the density in UV2.
func _drops() -> ArrayMesh:
	var rng := RandomNumberGenerator.new()
	rng.seed = 7
	var verts := PackedVector3Array()
	var uv := PackedVector2Array()
	var uv2 := PackedVector2Array()
	var idx := PackedInt32Array()
	for i in DROPS:
		var r := Vector3(rng.randf(), rng.randf(), rng.randf())
		var rank := rng.randf()
		var base := verts.size()
		for c in [Vector2(0, 0), Vector2(1, 0), Vector2(1, 1), Vector2(0, 1)]:
			verts.append(r)
			uv.append(c)
			uv2.append(Vector2(rank, 0))
		idx.append_array([base, base + 1, base + 2, base, base + 2, base + 3])
	var arrays := []
	arrays.resize(Mesh.ARRAY_MAX)
	arrays[Mesh.ARRAY_VERTEX] = verts
	arrays[Mesh.ARRAY_TEX_UV] = uv
	arrays[Mesh.ARRAY_TEX_UV2] = uv2
	arrays[Mesh.ARRAY_INDEX] = idx
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arrays)
	return m


## Where the camera's view meets the ground, so the shower falls on what is on screen.
func _looked_at() -> Vector3:
	var cam: Camera3D = main.cam if main != null else null
	if cam == null:
		return Vector3(16, 0, 16)
	var t := cam.global_transform
	var ahead := -t.basis.z
	if absf(ahead.y) < 0.01:
		return Vector3(t.origin.x, 0, t.origin.z)
	return t.origin + ahead * (-t.origin.y / ahead.y)
