// The trees of the woods round the village (forest.gd). Cel-baked like every model (cel.gdshader),
// with three changes: each tree's leaves lean a little yellower or bluer, so the canopy is not one
// green; trees deeper in the woods are darker and cooler, so the edge stands out and the depths read
// as shade; and the crowns sway slowly in the same wind as the tufts. The ink hull is part of the
// same mesh (forest.gd _meshes), marked by a clear vertex colour, and sways with the tree.
shader_type spatial;
render_mode unshaded, cull_back, shadows_disabled;

#include "res://daylight.gdshaderinc"

uniform vec3 ink_colour : source_color = vec3(0.169, 0.133, 0.188);
uniform vec2 wind = vec2(0.8, 0.45);
// The plot's centre, and while a wider square is being cleared (forest.gd _clear_to) its half
// width, the seconds since the clearing started, and the timing forest.gd's WAVE and SHAKE give.
uniform vec2 centre = vec2(16.0, 16.0);
uniform float clear_half = 10.0;
uniform float clear_t = 99.0;
uniform float wave = 0.55;
uniform float shake_time = 0.5;

// INSTANCE_CUSTOM: x the tree's tint from -1 (cool) to 1 (warm), y its depth past the edge in
// tiles, z a phase for its sway.
varying float tint;
varying float depth;
varying float ink;

vec3 encode(vec3 c) {
	return mix(c * 12.92, 1.055 * pow(c, vec3(1.0 / 2.4)) - 0.055, step(vec3(0.0031308), c));
}

void vertex() {
	tint = INSTANCE_CUSTOM.x;
	ink = step(COLOR.a, 0.5);
	depth = INSTANCE_CUSTOM.y;
	vec3 root = MODEL_MATRIX[3].xyz;
	vec3 w = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	float h = max(w.y - root.y, 0.0);
	vec2 d = normalize(wind);
	float along = dot(root.xz, d);
	// A slow gust that rolls through the woods, and each tree's own small rock.
	float gust = 0.5 + 0.5 * sin(TIME * 0.9 - along * 0.35);
	float bend = h * h * (0.008 + 0.014 * gust) + h * 0.012 * sin(TIME * 1.7 + INSTANCE_CUSTOM.z);
	w.xz += d * bend;
	// The clearing's wave (forest.gd _wave) shakes the trees of the new edge as it passes them.
	vec2 off = root.xz - centre;
	float side = abs(off.x) >= abs(off.y) ? abs(off.y) : abs(off.x);
	float since = clear_t - clamp(side / max(clear_half, 1.0), 0.0, 1.0) * wave;
	float near = (1.0 - smoothstep(0.5, 2.5, depth)) * step(0.0, depth);
	float shake = step(0.0, since) * max(1.0 - since / shake_time, 0.0) * near;
	w.x += sin(since * 47.0 + INSTANCE_CUSTOM.z) * 0.05 * h * shake;
	w.z += cos(since * 41.0 + INSTANCE_CUSTOM.z) * 0.05 * h * shake;
	POSITION = PROJECTION_MATRIX * VIEW_MATRIX * vec4(w, 1.0);
}

void fragment() {
	vec3 c = encode(COLOR.rgb);
	// Leaves are where green stands above red and blue; trunks and bark keep their colour.
	float green = smoothstep(0.01, 0.06, c.g - max(c.r, c.b));
	c = mix(c, c * mix(vec3(0.9, 0.98, 1.08), vec3(1.1, 1.04, 0.82), tint * 0.5 + 0.5), green * abs(tint) * 0.8);
	float shade = smoothstep(1.0, 12.0, depth);
	c *= mix(vec3(1.0), vec3(0.66, 0.74, 0.82), shade);
	// In fog the woods fade more the deeper they stand.
	ALBEDO = daylight_haze(mix(c, ink_colour, ink), 1.0 + 0.06 * depth) * day_tint.rgb;
}
