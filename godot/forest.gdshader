// The trees of the woods round the village (forest.gd): clay like every model (clay.gdshaderinc),
// lit here because forest.gd turns every tree its own way. Each tree's leaves lean a touch yellower
// or bluer, and a few stand in blossom, so the woods are lively but stay one mass of related greens.
// Trees deeper in are darker and cooler, so the edge stands out and the depths read as shade. The
// crowns sway slowly in the same wind as the tufts.
shader_type spatial;
render_mode unshaded, cull_back, shadows_disabled;

#include "res://clay.gdshaderinc"
#include "res://daylight.gdshaderinc"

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
varying vec3 normal;
varying vec3 body;

const vec3 BLOSSOM = vec3(1.0, 0.76, 0.78);

void vertex() {
	tint = INSTANCE_CUSTOM.x;
	body = clay_encode(COLOR.rgb);
	depth = INSTANCE_CUSTOM.y;
	vec3 root = MODEL_MATRIX[3].xyz;
	vec3 w = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	normal = mat3(MODEL_MATRIX) * NORMAL;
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
	if (IN_SHADOW_PASS) {
		ALBEDO = vec3(0.0);
	} else {
		vec3 c = body;
		// Leaves are where green stands above red and blue; trunks and bark keep their colour.
		float green = smoothstep(0.01, 0.06, c.g - max(c.r, c.b));
		c *= mix(vec3(1.0), mix(vec3(0.92, 0.98, 1.05), vec3(1.09, 1.03, 0.88), tint * 0.5 + 0.5), green);
		c = mix(c, BLOSSOM * (c.g * 1.2), green * step(0.9, tint));
		c = clay_lit(c, normalize(normal), INV_VIEW_MATRIX[2].xyz);
		c *= mix(vec3(1.0), vec3(0.72, 0.80, 0.86), smoothstep(1.0, 12.0, depth));
		// In fog the woods fade more the deeper they stand.
		ALBEDO = daylight_haze(c, 1.0 + 0.06 * depth) * day_tint.rgb;
	}
}
