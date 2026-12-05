// The floor of the cloud bank: fills the gaps between puffs with cloud shade so no grass shows
// through. It starts a little outside the open square with a wavy edge that the puffs cover.
shader_type spatial;
render_mode unshaded, cull_disabled, shadows_disabled;

uniform float open_half = 10.0;
uniform vec2 centre = vec2(16.0, 16.0);
uniform vec3 colour : source_color = vec3(0.80, 0.78, 0.92);

varying vec2 world_xz;

void vertex() {
	world_xz = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xz;
}

void fragment() {
	vec2 p = world_xz - centre;
	float wobble = sin(p.x * 1.7) * 0.25 + sin(p.y * 2.3 + 1.0) * 0.25;
	if (max(abs(p.x), abs(p.y)) < open_half + 1.1 + wobble) {
		discard;
	}
	ALBEDO = colour;
}
