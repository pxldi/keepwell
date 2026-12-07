// The tufts of grass and the flowers on the ground (tools/art/terrain.py), swaying in the wind.
// Like cel.gdshader they are unlit with their light baked in, and the ink rim of a bloom sways
// with it. A tuft bends more the higher a point sits on it, and gusts roll across the ground, so
// neighbours move together and far ones do not. Tufts on a tile marked in [blocked] shrink away,
// so none pokes through a building or a wall. On a battle field the tufts take the field's palette
// (ground.gdshaderinc), and a share of them, picked by where they stand, lie withered and flat.
shader_type spatial;
render_mode unshaded, cull_back, shadows_disabled;

#include "res://ground.gdshaderinc"
#include "res://daylight.gdshaderinc"

uniform bool ink = false;
uniform vec3 ink_colour : source_color = vec3(0.169, 0.133, 0.188);
uniform vec2 wind = vec2(0.8, 0.45);
// One texel per tile, red over 0 where something stands; [blocked_at] is the world x, z of its
// first texel's corner and its size in tiles.
uniform sampler2D blocked : filter_nearest, repeat_disable, hint_default_black;
uniform vec4 blocked_at = vec4(-16.0, -16.0, 64.0, 64.0);
// The share of tufts that are dead, and their dry colour.
uniform float dead = 0.0;
uniform vec3 dead_colour : source_color = vec3(0.55, 0.5, 0.4);

varying float withered;

float tuft_hash(vec2 p) {
	vec3 q = fract(vec3(p.xyx) * 0.1031);
	q += dot(q, q.yzx + 33.33);
	return fract((q.x + q.y) * q.z);
}

vec3 encode(vec3 c) {
	return mix(c * 12.92, 1.055 * pow(c, vec3(1.0 / 2.4)) - 0.055, step(vec3(0.0031308), c));
}

void vertex() {
	vec3 root = MODEL_MATRIX[3].xyz;
	vec2 uv = (root.xz - blocked_at.xy) / blocked_at.zw;
	float gone = textureLod(blocked, uv, 0.0).r;
	withered = float(tuft_hash(root.xz * 7.3) < dead);
	// A dead tuft slumps to half its height and barely stirs.
	vec3 v = VERTEX * vec3(1.0, 1.0 - 0.5 * withered, 1.0);
	vec3 w = (MODEL_MATRIX * vec4(v * (1.0 - step(0.5, gone)), 1.0)).xyz;
	float h = max(w.y - root.y, 0.0);
	vec2 d = normalize(wind);
	float along = dot(root.xz, d);
	float gust = 0.5 + 0.5 * sin(TIME * 1.9 - along * 0.9) * sin(TIME * 0.7 - along * 0.33 + root.x * 0.2);
	float bend = ((0.25 + 0.75 * gust) * h * h * 2.0 + sin(TIME * 4.3 + root.x * 3.1 + root.z * 2.3) * h * 0.04) * (1.0 - 0.7 * withered);
	w.xz += d * bend;
	// Bending pulls the tip down a little, so a blade does not stretch.
	w.y -= bend * bend * 0.5;
	POSITION = PROJECTION_MATRIX * VIEW_MATRIX * vec4(w, 1.0);
}

void fragment() {
	vec3 c = encode(COLOR.rgb);
	c = mix(ground_regrade(c), dead_colour * (ground_luma(c) / LEAF_LUMA), withered);
	ALBEDO = daylight(ink ? ink_colour : c);
}
