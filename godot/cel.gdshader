// The cel models' baked light. The bands are in linear vertex colours, but Godot reads vertex
// colours as sRGB and decodes them to linear first, so they are encoded back here. Without this
// every model draws darker and more saturated than its palette.
shader_type spatial;
render_mode unshaded, cull_back;

#include "res://daylight.gdshaderinc"

vec3 encode(vec3 c) {
	return mix(c * 12.92, 1.055 * pow(c, vec3(1.0 / 2.4)) - 0.055, step(vec3(0.0031308), c));
}

void fragment() {
	ALBEDO = daylight(encode(COLOR.rgb));
}
