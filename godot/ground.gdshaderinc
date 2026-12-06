// The palette of a battle field (main.gd GROUND_PALETTES) on the cel-baked things that grow and
// lie on it: the tufts (sway.gdshader) and the field's trees, rocks and stream (fieldcel.gdshader).
// Green is found by how far it stands above red and blue, so leaves and blades take the palette's
// foliage colour and keep their baked light, and trunks, rocks and flowers keep theirs. The
// defaults change nothing, so the village draws as it always did.

uniform vec3 foliage : source_color = vec3(0.31, 0.604, 0.208);
uniform float foliage_mix = 0.0;
uniform vec3 water_tint : source_color = vec3(1.0);
uniform float desat = 0.0;
uniform vec3 tint : source_color = vec3(1.0);

float ground_luma(vec3 c) {
	return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

// The luma of the kit's leaf green (#4f9a35). In the compatibility renderer an unshaded colour and a
// source_color uniform both arrive as the sRGB values of the palette, so a leaf of that green in
// full light comes out as [foliage] itself, and a shaded one as a darker [foliage].
const float LEAF_LUMA = 0.513;

vec3 ground_regrade(vec3 c) {
	float l = ground_luma(c);
	float green = smoothstep(0.01, 0.06, c.g - max(c.r, c.b));
	c = mix(c, foliage * (l / LEAF_LUMA), green * foliage_mix);
	float blue = smoothstep(0.02, 0.1, c.b - max(c.r, c.g));
	c = mix(c, c * water_tint, blue);
	c = mix(c, vec3(ground_luma(c)), desat);
	return c * tint;
}
