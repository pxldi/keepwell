extends Node
## What the app shows in the world besides the models: a battle's health bars, the rings on its
## grass and the fog round a raider (stage/Marks.kt), the village's sparks and dust (stage/Fx.kt
## BURST), and pictures of the app's own chips and plaques (stage/Marks.kt Pin). They are placed with
## the camera of the very frame they are drawn in, after its shake, so none of them slides over the
## ground as it moves.

## Floats per mark: kind, actor, x, y, z, size, a, b, w, rgb.
const MARK := 10
const BAR := 1
const RING := 2
const FOG := 3
## Floats per pin: id, picture, w, h, x, y, z, actor, dx, dy, scale, alpha.
const PIN := 12
## How far over the grass the rings lie, in tiles.
const LIFT := 0.05
## A ring that spreads (stage/Fx.kt RING): how solid and how wide its rim is, and how far it can rise.
const RIM := 0.8
const RIM_WIDTH := 0.07
const RISE := 0.85
## The ring mesh reaches this far past its circle, for the rim and the fog's wobble.
const SKIRT := 1.15
## A bar's height, and the white line round it, as shares of its width (bar.gdshader has them too).
const BAR_HIGH := 0.16
const BAR_LINE := 0.048
## How the sparks of a burst fly (stage/Fx.kt Motes).
const SPARKS := 0
const PETALS := 1
const DUST := 2
## How far each style falls (or rises) in the end, as a share of the burst's reach.
const DROP := [0.35, 0.6, -0.12]

## main.gd, for its actors and its camera.
var main: Node3D
## Pixels to a dp, for the size of the sparks.
var density := 1.0
var shade := 1.0
var marks := PackedFloat32Array()
## The pins' floats, and each one's texture by id with the picture it shows.
var pins := PackedFloat32Array()
var pictures := {}
var have := -1
## Rings spreading and bursts flying now.
var spreading := []
var bursts := []
var rings := MultiMeshInstance3D.new()
var bars := Node2D.new()
var motes := Node2D.new()
var labels := Node2D.new()
var bar_mat := ShaderMaterial.new()
var white: ImageTexture
var dot: ImageTexture


func _ready() -> void:
	var layer := CanvasLayer.new()
	layer.layer = 1
	add_child(layer)
	bar_mat.shader = load("res://bar.gdshader")
	bars.material = bar_mat
	# The app's pictures come with their colour already multiplied by their alpha.
	var premult := CanvasItemMaterial.new()
	premult.blend_mode = CanvasItemMaterial.BLEND_MODE_PREMULT_ALPHA
	labels.material = premult
	bars.draw.connect(_draw_bars)
	motes.draw.connect(_draw_motes)
	labels.draw.connect(_draw_labels)
	for n in [bars, motes, labels]:
		layer.add_child(n)
	var px := Image.create(2, 2, false, Image.FORMAT_RGBA8)
	px.fill(Color.WHITE)
	white = ImageTexture.create_from_image(px)
	dot = _dot()

	# All rings are one MultiMesh, so a field full of them costs one draw call.
	var plane := PlaneMesh.new()
	plane.size = Vector2(2.0, 2.0)
	var mat := ShaderMaterial.new()
	mat.shader = load("res://ring.gdshader")
	mat.set_shader_parameter("skirt", SKIRT)
	# Over the buildings' footprints and under the dust.
	mat.render_priority = 1
	plane.material = mat
	var mm := MultiMesh.new()
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.use_colors = true
	mm.use_custom_data = true
	mm.mesh = plane
	mm.instance_count = 32
	mm.visible_instance_count = 0
	rings.multimesh = mm
	rings.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	rings.custom_aabb = AABB(Vector3(-64, -1, -64), Vector3(160, 8, 160))
	add_child(rings)


## Takes this frame's marks and pins from the app. Call it once the camera and the actors stand.
func take(bridge: Object) -> void:
	marks = bridge.marks()
	shade = bridge.shade()
	var v: int = bridge.pinsVersion()
	if v == have:
		return
	have = v
	density = bridge.density()
	pins = bridge.pins()
	var seen := {}
	for j in pins.size() / PIN:
		var o := j * PIN
		var id := int(pins[o])
		seen[id] = true
		if pictures.has(id) and pictures[id][0] == pins[o + 1]:
			continue
		var w := int(pins[o + 2])
		var h := int(pins[o + 3])
		var px: PackedByteArray = bridge.picture(id)
		# The app may have taken a new picture since it told the size: that one comes next frame.
		if px.size() != w * h * 4:
			have = -1
			continue
		pictures[id] = [pins[o + 1], ImageTexture.create_from_image(Image.create_from_data(w, h, false, Image.FORMAT_RGBA8, px))]
	for id in pictures.keys():
		if not seen.has(id):
			pictures.erase(id)


## Starts the ring or the burst at [o] in [f].
func play(f: PackedFloat32Array, o: int, ring: bool) -> void:
	var at := Vector3(f[o + 2], f[o + 3], f[o + 4])
	var length := maxf(f[o + 9], 0.05)
	if ring:
		spreading.append({"at": at, "t": 0.0, "length": length, "from": f[o + 6], "to": f[o + 5], "fill": f[o + 7], "colour": _rgb(f[o + 8]), "rise": RISE if int(f[o + 1]) == 1 else 0.0})
		return
	var style := int(f[o + 1]) / 100
	var count := int(f[o + 1]) % 100
	var colours := [_rgb(f[o + 6]), _rgb(f[o + 7]), _rgb(f[o + 8])]
	var flying := []
	for i in count:
		var a := (i + randf() * 0.7) / count * TAU
		# Dust spreads over the ground, which the camera sees at a slant.
		var v := Vector2(cos(a), sin(a) * (0.5 if style == DUST else 1.0)) * randf_range(0.55, 1.0)
		flying.append({"v": v, "size": randf_range(0.7, 1.3), "colour": colours[i % 3], "spin": randf() - 0.5, "wait": randf() * 0.18})
	bursts.append({"at": at, "t": 0.0, "length": length, "style": style, "reach": f[o + 5], "motes": flying})


## Something here moves by itself, so the scene draws at its full rate.
func busy() -> bool:
	if not (spreading.is_empty() and bursts.is_empty()):
		return true
	for j in pins.size() / PIN:
		var a := pins[j * PIN + 11]
		if a > 0.0 and a < 1.0:
			return true
	return false


## Moves what plays on by [delta] seconds and draws everything where the camera now sees it.
func show_all(delta: float) -> void:
	delta = minf(delta, 0.05)
	for list in [spreading, bursts]:
		for e in list:
			e.t += delta
	spreading = spreading.filter(func(e): return e.t < e.length)
	bursts = bursts.filter(func(e): return e.t < e.length)
	_lay_rings()
	bar_mat.set_shader_parameter("shade", shade)
	for n in [bars, motes, labels]:
		n.visible = shade > 0.0
		n.queue_redraw()


## The world point of the mark or pin at [at]: over [actor] when it names one that is on show, else as given. Null when its actor is gone.
func _point(actor: int, at: Vector3):
	if actor < 0:
		return at
	var a = main.actors.get(actor)
	if a == null or not (a.node as Node3D).visible:
		return null
	var p: Vector3 = a.node.position
	return Vector3(p.x, at.y, p.z)


func _lay_rings() -> void:
	var mm := rings.multimesh
	var n := 0
	for j in marks.size() / MARK:
		var o := j * MARK
		var kind := int(marks[o])
		if kind != RING and kind != FOG:
			continue
		var at = _point(int(marks[o + 1]), Vector3(marks[o + 2], marks[o + 3], marks[o + 4]))
		if at != null:
			n = _ring(mm, n, at, marks[o + 5], marks[o + 6], marks[o + 7], marks[o + 8], 1.0 if kind == FOG else 0.0, _rgb(marks[o + 9]))
	for e in spreading:
		var k: float = e.t / e.length
		n = _ring(mm, n, e.at + Vector3(0.0, e.rise * k, 0.0), lerpf(e.from, e.to, k), e.fill * (1.0 - k), RIM * (1.0 - k), RIM_WIDTH, 0.0, e.colour)
	mm.visible_instance_count = n


## Writes ring [n] into [mm] and returns the next free place.
func _ring(mm: MultiMesh, n: int, at: Vector3, radius: float, fill: float, rim: float, width: float, wobble: float, colour: Color) -> int:
	if radius <= 0.0:
		return n
	if n >= mm.instance_count:
		# Growing drops what is laid, so this frame's first rings show again from the next one.
		mm.instance_count = mm.instance_count * 2
	var r := radius * SKIRT
	mm.set_instance_transform(n, Transform3D(Basis.from_scale(Vector3(r, 1.0, r)), at + Vector3(0.0, LIFT, 0.0)))
	mm.set_instance_color(n, colour)
	mm.set_instance_custom_data(n, Color(fill * shade, rim * shade, width / radius, wobble))
	return n + 1


func _draw_bars() -> void:
	var cam: Camera3D = main.cam
	var unit: float = main.get_viewport().get_visible_rect().size.y / cam.size
	for j in marks.size() / MARK:
		var o := j * MARK
		if int(marks[o]) != BAR:
			continue
		var at = _point(int(marks[o + 1]), Vector3(marks[o + 2], marks[o + 3], marks[o + 4]))
		if at == null:
			continue
		var w := marks[o + 5] * unit
		var size := Vector2(w * (1.0 + 2.0 * BAR_LINE), w * (BAR_HIGH + 2.0 * BAR_LINE))
		var c := _rgb(marks[o + 9])
		# The shader reads how full the bar is from the alpha, so every bar is in one batch.
		c.a = marks[o + 6]
		bars.draw_texture_rect(white, Rect2(cam.unproject_position(at) - size / 2.0, size), false, c)


func _draw_labels() -> void:
	var cam: Camera3D = main.cam
	for j in pins.size() / PIN:
		var o := j * PIN
		var pic = pictures.get(int(pins[o]))
		var a := pins[o + 11] * shade
		if pic == null or a <= 0.0:
			continue
		var at = _point(int(pins[o + 7]), Vector3(pins[o + 4], pins[o + 5], pins[o + 6]))
		if at == null or cam.is_position_behind(at):
			continue
		var tex: Texture2D = pic[1]
		var size := tex.get_size() * pins[o + 10]
		var corner := cam.unproject_position(at) + Vector2(pins[o + 8], pins[o + 9]) - size / 2.0
		# On whole pixels its text is as sharp as the app drew it.
		labels.draw_texture_rect(tex, Rect2(corner.round(), size), false, Color(a, a, a, a))


func _draw_motes() -> void:
	var cam: Camera3D = main.cam
	for e in bursts:
		var p: float = e.t / e.length
		var centre := cam.unproject_position(e.at)
		var reach: float = e.reach
		var px := 3.0 * density * clampf(reach / (34.0 * density), 0.6, 1.4)
		for m in e.motes:
			var q := clampf((p - m.wait) / (1.0 - m.wait), 0.0, 1.0)
			if q <= 0.0 or q >= 1.0:
				continue
			var out := 1.0 - pow(1.0 - q, 3.0)
			var at: Vector2 = centre + m.v * reach * out + Vector2(0.0, DROP[e.style] * q * q * reach)
			var c: Color = m.colour
			var fade := (1.0 if q < 0.5 else 2.0 - 2.0 * q) * shade
			var s: float = px * m.size
			match e.style:
				PETALS:
					motes.draw_set_transform(at, m.spin * 5.2 * q + m.v.x, Vector2.ONE)
					_disc(Vector2.ZERO, Vector2(s * 1.4, s * 0.75), Color(c, fade))
					motes.draw_set_transform(Vector2.ZERO, 0.0, Vector2.ONE)
				DUST:
					s *= 1.6 + 2.2 * q
					_disc(at, Vector2(s, s), Color(c, 0.5 * fade))
				_:
					s *= 1.0 - 0.5 * q
					_disc(at, Vector2(s, s) * 2.3, Color(c, 0.28 * fade))
					_disc(at, Vector2(s, s), Color(c, fade))


func _disc(at: Vector2, r: Vector2, c: Color) -> void:
	motes.draw_texture_rect(dot, Rect2(at - r, r * 2.0), false, c)


## A white disc with a soft edge, which every spark is drawn with, so they batch.
func _dot() -> ImageTexture:
	var n := 64
	var img := Image.create(n, n, false, Image.FORMAT_RGBA8)
	for x in n:
		for y in n:
			var d := Vector2(x + 0.5 - n / 2.0, y + 0.5 - n / 2.0).length() / (n / 2.0)
			img.set_pixel(x, y, Color(1, 1, 1, 1.0 - smoothstep(0.88, 1.0, d)))
	img.generate_mipmaps()
	return ImageTexture.create_from_image(img)


## The colour in a float that holds 0xRRGGBB (stage/Fx.kt rgb).
func _rgb(f: float) -> Color:
	var v := int(f)
	return Color8((v >> 16) & 255, (v >> 8) & 255, v & 255)
