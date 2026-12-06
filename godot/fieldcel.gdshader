// The battle field's trees, rocks and stream: cel-baked like every model (cel.gdshader), then
// coloured by the field's palette (ground.gdshaderinc). Only the field draws with it, so a raid's
// colours never reach the village or the buildings.
shader_type spatial;
render_mode unshaded, cull_back;

#include "res://ground.gdshaderinc"

vec3 encode(vec3 c) {
	return mix(c * 12.92, 1.055 * pow(c, vec3(1.0 / 2.4)) - 0.055, step(vec3(0.0031308), c));
}

void fragment() {
	ALBEDO = ground_regrade(encode(COLOR.rgb));
}
