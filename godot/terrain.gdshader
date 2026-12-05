// The campaign land. Its colours are in linear vertex colours like the cel models', and Godot
// decodes vertex colours as sRGB, so they are encoded back. Unlike the models it is lit, so the
// sun shapes the hills and the landmarks cast shadows on it.
shader_type spatial;
render_mode cull_back, specular_disabled;

vec3 encode(vec3 c) {
	return mix(c * 12.92, 1.055 * pow(c, vec3(1.0 / 2.4)) - 0.055, step(vec3(0.0031308), c));
}

void fragment() {
	ALBEDO = encode(COLOR.rgb);
	ROUGHNESS = 1.0;
}
