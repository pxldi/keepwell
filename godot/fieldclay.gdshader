// The battle field's trees, rocks and stream: clay like every model (clay.gdshader), in the
// colours of the field's palette (ground.gdshaderinc). Only the field draws with it, so a raid's
// colours never reach the village or the buildings.
shader_type spatial;
render_mode unshaded, cull_back;

#include "res://clay.gdshaderinc"
#include "res://ground.gdshaderinc"

varying vec3 body;
varying vec3 normal;

void vertex() {
	body = clay_encode(COLOR.rgb);
	normal = mat3(MODEL_MATRIX) * NORMAL;
}

void fragment() {
	ALBEDO = clay_lit(ground_regrade(body), normalize(normal), INV_VIEW_MATRIX[2].xyz);
}
