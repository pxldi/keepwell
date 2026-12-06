// The floor of the cloud bank: fills the gaps between puffs with cloud shade so no grass shows
// through. Towards the open square it thins out over a ragged band, under the puffs' own soft
// edge, so the fog meets the grass without a line. clouds.gd draws it before the puffs.
shader_type spatial;
render_mode unshaded, cull_disabled, shadows_disabled, depth_draw_never;

#include "res://fog.gdshaderinc"

uniform float open_half = 10.0;
uniform vec2 centre = vec2(16.0, 16.0);
uniform vec3 colour : source_color = vec3(0.80, 0.78, 0.92);

varying vec3 world;

void vertex() {
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
}

void fragment() {
	vec2 p = world.xz - centre;
	float b = fog_billow(world, TIME);
	float d = max(abs(p.x), abs(p.y)) - open_half;
	float a = smoothstep(0.6, 2.2, d + (b - 0.5) * 1.6);
	if (a <= 0.0) {
		discard;
	}
	ALBEDO = colour * (0.94 + 0.1 * b);
	ALPHA = a;
}
