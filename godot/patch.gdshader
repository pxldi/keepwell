// The worn ground a building stands on (the .patch of tools/art/parts.py pad), drawn as a soft
// footprint in the grass the way Clash of Clans does it: trodden grass, a dug yard or raider mud
// that fades out over a ragged rounded edge, darker towards the walls where the building's foot
// shades it. The model's flat box only says where and how big; this shader grows it a little,
// rounds its corners and blends it over whatever ground lies beneath, so no square edge shows.
// It stays lit, so the buildings' shadows fall on it as on the grass (godot/grass.gdshader).
shader_type spatial;
render_mode blend_mix, depth_draw_never, cull_back, specular_disabled;

#include "res://daylight.gdshaderinc"

// The palette of the ground beneath (main.gd GROUND_PALETTES): its grass, bare earth and soil.
uniform vec3 turf : source_color = vec3(0.298, 0.541, 0.204);
uniform vec3 bare : source_color = vec3(0.478, 0.322, 0.196);
uniform vec3 soil : source_color = vec3(0.478, 0.322, 0.196);
// What this footprint is (main.gd PATCHES): the grass tinted by [tone], then mixed towards the
// bare earth and the soil, then brightened by [lift].
uniform vec3 tone = vec3(1.0);
uniform float earth = 0.0;
uniform float mud = 0.0;
uniform float lift = 1.0;
// How solid the footprint is in its middle, and how much the walls darken it.
uniform float opacity = 0.7;
uniform float shade = 0.3;
// The model's patch: half its size in x and z, and the radius of its corners. A round pad has
// [corner] equal to its half size.
uniform vec2 half_size = vec2(0.95);
uniform float corner = 0.3;
// How far the footprint fades out past the patch's own edge, in tiles.
uniform float grow = 0.3;

varying vec2 local;
varying vec2 world;

float hash(vec2 p) {
	vec3 q = fract(vec3(p.xyx) * 0.1031);
	q += dot(q, q.yzx + 33.33);
	return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
	vec2 i = floor(p);
	vec2 f = fract(p);
	vec2 u = f * f * (3.0 - 2.0 * f);
	return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}

// Signed distance to a rounded rectangle of half size [b] and corner radius [r].
float rounded(vec2 p, vec2 b, float r) {
	vec2 q = abs(p) - b + r;
	return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

void vertex() {
	// The box grows by [grow] on every side, so the fade can run out past the footprint.
	VERTEX.xz *= (half_size + grow) / half_size;
	local = VERTEX.xz;
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xz;
	NORMAL = vec3(0.0, 1.0, 0.0);
}

void fragment() {
	float d = rounded(local, half_size, corner);
	// A ragged edge from two scales of world-space noise, so no two footprints share an outline.
	float ragged = (noise(world * 2.1) - 0.5) * 0.34 + (noise(world * 5.3 + vec2(3.1, 7.7)) - 0.5) * 0.14;
	float a = 1.0 - smoothstep(-0.15, grow * 0.85, d + ragged);
	// The grown box's own edge always fades to nothing, whatever the noise does.
	a *= 1.0 - smoothstep(grow * 0.55, grow, d);
	vec3 c = mix(mix(turf * tone, bare, earth), soil, mud) * lift;
	// The contact shadow: a band just inside the edge, where most buildings' walls meet the ground.
	// Deeper in it eases off again, so an open yard like the Hearth's is not one dark stain.
	float e = d + ragged * 0.5;
	c *= 1.0 - shade * (smoothstep(0.1, -0.35, e) - 0.6 * smoothstep(-0.6, -1.1, e));
	// Open ground deep inside a big patch is trodden less, so it shows more of the grass.
	a *= 1.0 - 0.35 * smoothstep(-0.7, -1.2, d);
	// Mottling at a third of a tile, so the worn ground is not one flat colour.
	c *= 0.93 + 0.14 * noise(world * 3.4 + vec2(5.3, 1.9));
	ALBEDO = daylight_lit(c);
	ALPHA = clamp(a * opacity * (0.85 + 0.3 * noise(world * 1.7 + vec2(9.4, 4.2))), 0.0, 1.0);
	ROUGHNESS = 1.0;
}
