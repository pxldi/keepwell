// The soft light round a lit lamp (lamps.gd): a halo that faces the camera, or a pool of light
// lying on the ground. It adds light, so it never darkens what lies behind it, and it grows from
// [day] in clear daylight to [night] after dark (day_glow, daylight.gd).
shader_type spatial;
render_mode unshaded, blend_add, depth_draw_never, cull_disabled, shadows_disabled;

#include "res://daylight.gdshaderinc"

uniform vec3 colour : source_color = vec3(1.0, 0.72, 0.3);
uniform float day = 0.3;
uniform float night = 0.9;
// True for the halo, which turns to the camera; false for the pool on the ground.
uniform bool facing = true;

void vertex() {
	if (facing) {
		MODELVIEW_MATRIX = VIEW_MATRIX * mat4(INV_VIEW_MATRIX[0], INV_VIEW_MATRIX[1], INV_VIEW_MATRIX[2], MODEL_MATRIX[3]);
		MODELVIEW_MATRIX = MODELVIEW_MATRIX * mat4(vec4(length(MODEL_MATRIX[0].xyz), 0.0, 0.0, 0.0), vec4(0.0, length(MODEL_MATRIX[1].xyz), 0.0, 0.0), vec4(0.0, 0.0, length(MODEL_MATRIX[2].xyz), 0.0), vec4(0.0, 0.0, 0.0, 1.0));
	}
}

void fragment() {
	float d = length(UV - 0.5) * 2.0;
	float a = clamp(1.0 - d, 0.0, 1.0);
	ALBEDO = colour;
	ALPHA = a * a * mix(day, night, day_glow);
}
