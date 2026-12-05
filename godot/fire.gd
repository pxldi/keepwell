extends Node3D
## The Hearth's fire. It grows with the level and turns from amber to gold to white, then pale
## blue at Flame and violet at Blaze (docs/CONTENT.md): the icon's inked flame (flame.gdshader), sparks, a soft glow and a warm
## light on the ground round it. The sparks are CPU particles, because the Compatibility renderer
## on phones and the emulator's host GPU draw those the same way.

## Outer tongue, middle tongue and core, by level. Levels past the table keep its last row.
const COLOURS := [
	["e8501a", "ff9a1f", "ffd34d"],
	["ff8a1a", "ffc22e", "fff1c9"],
	["ffb81f", "ffe58a", "ffffff"],
	["5b8cff", "8fcbff", "eef8ff"],
	["7a4dff", "b39bff", "f6f0ff"],
]

static var glow_texture: Texture2D

var level := 1
var light: OmniLight3D
var glow: MeshInstance3D
var base_energy := 1.0
var clock := 0.0


func _ready() -> void:
	if glow_texture == null:
		glow_texture = _glow_texture()
	var row: Array = COLOURS[clamp(level, 1, COLOURS.size()) - 1]
	var outer := Color(row[0])
	var inner := Color(row[1])
	var core := Color(row[2])
	# Height of the flame in tiles: a small fire at Spark, a tall one by Ember, still growing after.
	var s: float = min(0.75 + 0.4 * (level - 1), 2.2)

	var flame := MeshInstance3D.new()
	var quad := QuadMesh.new()
	quad.size = Vector2(0.8 * s, s)
	quad.center_offset = Vector3(0, s / 2.0 - 0.06, 0)
	flame.mesh = quad
	var fm := ShaderMaterial.new()
	fm.shader = load("res://flame.gdshader")
	fm.set_shader_parameter("outer", outer)
	fm.set_shader_parameter("middle", inner)
	fm.set_shader_parameter("core", core)
	fm.set_shader_parameter("seed", float(level) * 1.37)
	fm.render_priority = 1
	flame.material_override = fm
	flame.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	flame.custom_aabb = AABB(Vector3(-s, -0.2, -s), Vector3(2 * s, 2 * s, 2 * s))
	add_child(flame)
	add_child(_sparks(s, core, outer))

	glow = MeshInstance3D.new()
	var q := QuadMesh.new()
	q.size = Vector2(1, 1) * s * 1.8
	glow.mesh = q
	var gm := StandardMaterial3D.new()
	gm.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	gm.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	gm.blend_mode = BaseMaterial3D.BLEND_MODE_ADD
	gm.billboard_mode = BaseMaterial3D.BILLBOARD_ENABLED
	gm.albedo_texture = glow_texture
	gm.albedo_color = Color(outer, 0.3)
	gm.no_depth_test = false
	gm.render_priority = -1
	glow.material_override = gm
	glow.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	glow.position = Vector3(0, s * 0.35, 0)
	add_child(glow)

	light = OmniLight3D.new()
	light.light_color = outer.lerp(Color.WHITE, 0.2)
	base_energy = 0.9 + 0.35 * level
	light.light_energy = base_energy
	light.omni_range = 1.6 + 1.3 * s
	light.omni_attenuation = 1.4
	light.shadow_enabled = false
	light.position = Vector3(0, s * 0.5, 0)
	add_child(light)


func _process(delta: float) -> void:
	clock += delta
	# Two out-of-step waves make the flicker irregular without noise textures.
	var f := 0.82 + 0.1 * sin(clock * 11.0) + 0.08 * sin(clock * 17.3 + 1.7)
	light.light_energy = base_energy * f
	glow.scale = Vector3.ONE * (0.94 + 0.08 * f)


func _sparks(s: float, colour: Color, fade: Color) -> CPUParticles3D:
	var p := CPUParticles3D.new()
	p.amount = 4 + 3 * level
	p.lifetime = 1.4
	p.preprocess = 1.4
	p.local_coords = true
	p.emission_shape = CPUParticles3D.EMISSION_SHAPE_SPHERE
	p.emission_sphere_radius = 0.12 * s
	p.direction = Vector3.UP
	p.spread = 25.0
	p.gravity = Vector3(0, 0.3, 0)
	p.initial_velocity_min = 0.5 * s + 0.2
	p.initial_velocity_max = 0.9 * s + 0.3
	p.damping_min = 0.3
	p.damping_max = 0.6
	p.scale_amount_min = 0.05
	p.scale_amount_max = 0.09
	var ramp := Gradient.new()
	ramp.set_color(0, colour)
	ramp.set_color(1, Color(fade, 0.0))
	p.color_ramp = ramp
	var q := QuadMesh.new()
	q.size = Vector2(1, 1)
	p.mesh = q
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	m.billboard_mode = BaseMaterial3D.BILLBOARD_PARTICLES
	m.vertex_color_use_as_albedo = true
	m.albedo_texture = glow_texture
	m.render_priority = 2
	p.material_override = m
	p.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	return p


static func _glow_texture() -> Texture2D:
	var n := 64
	var img := Image.create(n, n, false, Image.FORMAT_RGBA8)
	for j in n:
		for i in n:
			var d := Vector2((i + 0.5) / n * 2.0 - 1.0, (j + 0.5) / n * 2.0 - 1.0).length()
			var a: float = clamp(1.0 - d, 0.0, 1.0)
			img.set_pixel(i, j, Color(1, 1, 1, a * a))
	img.generate_mipmaps()
	return ImageTexture.create_from_image(img)
