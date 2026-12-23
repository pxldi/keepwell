// The floor of the woods round the village (forest.gd): moss and shade laid over the grass. It is
// clear inside the open square and thickens past its edge over a ragged band, so the grass runs
// in under the first trees and darkens into the woods. Past the ground model it is solid, so no
// backdrop shows between the trees at the camera's limits.
shader_type spatial;
render_mode unshaded, cull_disabled, shadows_disabled, depth_draw_never;

#include "res://daylight.gdshaderinc"

uniform float open_half = 10.0;
uniform vec2 centre = vec2(16.0, 16.0);
uniform vec3 moss : source_color = vec3(0.44, 0.68, 0.40);
uniform vec3 deep : source_color = vec3(0.27, 0.50, 0.38);

varying vec3 world;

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

void vertex() {
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
}

void fragment() {
	vec2 p = world.xz - centre;
	float n = noise(world.xz * 0.6) * 0.65 + noise(world.xz * 1.9 + vec2(3.1, 7.7)) * 0.35;
	float e = max(abs(p.x), abs(p.y)) - open_half + (n - 0.5) * 1.4;
	float a = smoothstep(0.3, 2.6, e);
	if (a <= 0.0) {
		discard;
	}
	// Patches of lighter moss on the shade, fewer deeper in.
	float far = smoothstep(2.0, 9.0, e);
	vec3 c = mix(moss, deep, far);
	c *= 0.9 + 0.2 * noise(world.xz * 0.35 + vec2(11.0, 5.0));
	ALBEDO = daylight_haze(c, 1.0 + 0.06 * e) * day_tint.rgb;
	ALPHA = mix(0.78, 1.0, far) * a;
}
