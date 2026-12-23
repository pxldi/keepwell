// A disc on the grass with a rim (marks.gd): where troops may not land, a finger sending troops, a
// spell spreading, the fog round a raider. The instance's custom data has how solid the inside and
// the rim are, the rim's width in radii, and 1 for fog, whose rim wavers slowly.
shader_type spatial;
render_mode unshaded, blend_mix, depth_draw_never, cull_disabled, shadows_disabled;

// How far the mesh reaches past the circle.
uniform float skirt = 1.15;

varying vec2 at;
varying vec4 look;
varying vec3 tint;

void vertex() {
	at = VERTEX.xz * skirt;
	look = INSTANCE_CUSTOM;
	tint = COLOR.rgb;
}

void fragment() {
	float d = length(at);
	float edge = 1.0 + look.w * 0.05 * sin(atan(at.y, at.x) * 5.0 + TIME * 0.8);
	float aa = fwidth(d);
	float inside = look.x * (1.0 - smoothstep(edge - aa, edge + aa, d));
	float rim = look.y * (1.0 - smoothstep(look.z * 0.5 - aa, look.z * 0.5 + aa, abs(d - edge)));
	ALBEDO = mix(tint / 12.92, pow((tint + 0.055) / 1.055, vec3(2.4)), step(0.04045, tint));
	ALPHA = inside + rim * (1.0 - inside);
}
