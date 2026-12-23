// Every model of the village: its own colour with the contact shade baked in, lit as clay
// (clay.gdshaderinc). It is worked out here and not by the engine's lights, so a model costs no
// light pass and a figure that turns is always lit from the same side.
shader_type spatial;
render_mode unshaded, cull_back;

#include "res://clay.gdshaderinc"
#include "res://daylight.gdshaderinc"

varying vec3 body;
varying vec3 normal;

void vertex() {
	body = clay_encode(COLOR.rgb);
	normal = mat3(MODEL_MATRIX) * NORMAL;
}

void fragment() {
	ALBEDO = daylight(clay_lit(body, normalize(normal), INV_VIEW_MATRIX[2].xyz));
}
