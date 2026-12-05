// The cloud over the campaign places not yet open: the village fog's soft cel bands (white tops,
// lavender undersides) and soft rim, on puffs that tools/art/campaign.py lays over the land.
shader_type spatial;
render_mode unshaded, depth_prepass_alpha, cull_back, shadows_disabled;

uniform vec3 lit : source_color = vec3(1.0, 0.995, 1.0);
uniform vec3 mid : source_color = vec3(0.90, 0.88, 0.97);
uniform vec3 shade : source_color = vec3(0.74, 0.71, 0.88);
uniform vec3 sun = vec3(-0.33, 0.74, 0.55);

varying vec3 world_n;

void vertex() {
	// A slow sway, out of step across the map, so the bank looks alive.
	vec3 w = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	w.x += sin(TIME * 0.11 + w.z * 0.13) * 0.25;
	w.z += cos(TIME * 0.09 + w.x * 0.11) * 0.25;
	world_n = normalize((MODEL_MATRIX * vec4(NORMAL, 0.0)).xyz);
	POSITION = PROJECTION_MATRIX * VIEW_MATRIX * vec4(w, 1.0);
}

void fragment() {
	float h = dot(normalize(world_n), normalize(sun)) * 0.5 + 0.5;
	vec3 c = mix(shade, mid, smoothstep(0.38, 0.5, h));
	c = mix(c, lit, smoothstep(0.66, 0.76, h));
	ALBEDO = c;
	ALPHA = smoothstep(0.02, 0.32, abs(dot(normalize(NORMAL), VIEW)));
}
