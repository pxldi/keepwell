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
// The world height the halo is kept above: the ground the lamp stands on, and a little more.
uniform float ground = 0.05;

void vertex() {
	if (facing) {
		// A plane that faces the camera from 0.4 tiles up dips its lower half under the ground and
		// leans its upper half back into the building behind the lamp, and both cut the round glow
		// along a straight line. Each row of the halo (lamps.gd subdivides it) moves towards the
		// camera until it is above the ground and in front of the lamp, which in the village's
		// orthographic view changes only its depth, so the circle on screen stays whole.
		float s = length(MODEL_MATRIX[0].xyz);
		vec3 centre = MODEL_MATRIX[3].xyz;
		vec3 p = centre + (INV_VIEW_MATRIX[0].xyz * VERTEX.x + INV_VIEW_MATRIX[1].xyz * VERTEX.y) * s;
		vec3 to_cam = INV_VIEW_MATRIX[2].xyz;
		vec3 ahead = normalize(vec3(to_cam.x, 0.0, to_cam.z) + vec3(1e-5, 0.0, 0.0));
		float up = max(ground - p.y, 0.0) / max(to_cam.y, 0.2);
		float back = max(-dot(p - centre, ahead), 0.0) / max(dot(to_cam, ahead), 0.2);
		POSITION = PROJECTION_MATRIX * VIEW_MATRIX * vec4(p + to_cam * max(up, back), 1.0);
	} else {
		// A shader that writes POSITION in one branch must write it in all of them.
		POSITION = PROJECTION_MATRIX * (MODELVIEW_MATRIX * vec4(VERTEX, 1.0));
	}
}

void fragment() {
	float d = length(UV - 0.5) * 2.0;
	float a = clamp(1.0 - d, 0.0, 1.0);
	ALBEDO = colour;
	ALPHA = a * a * mix(day, night, day_glow);
}
