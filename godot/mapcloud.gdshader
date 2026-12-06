// The cloud over the campaign places not yet open: the village fog's soft light and drifting
// billows (fog.gdshaderinc), on puffs that tools/art/campaign.py lays over the land. The underside
// of each puff thins out, so the cloud floats over the land instead of cutting into it.
shader_type spatial;
render_mode unshaded, depth_prepass_alpha, cull_back, shadows_disabled;

#include "res://fog.gdshaderinc"

varying vec3 world;
varying vec3 world_n;
varying float low;

void vertex() {
	// A slow sway, out of step across the map, so the bank looks alive.
	vec3 w = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	w.x += sin(TIME * 0.11 + w.z * 0.13) * 0.25;
	w.z += cos(TIME * 0.09 + w.x * 0.11) * 0.25;
	world = w;
	world_n = normalize((MODEL_MATRIX * vec4(NORMAL, 0.0)).xyz);
	// The puff is a unit sphere, so its own y says how near its underside a vertex is.
	low = VERTEX.y;
	POSITION = PROJECTION_MATRIX * VIEW_MATRIX * vec4(w, 1.0);
}

void fragment() {
	float b = fog_billow(world * 0.6, TIME);
	ALBEDO = fog_colour(normalize(world_n), low * 0.5 + 0.5, b);
	ALPHA = fog_alpha(normalize(NORMAL), VIEW, b) * smoothstep(-0.9, -0.3, low + (b - 0.5) * 0.4);
}
