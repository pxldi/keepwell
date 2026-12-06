// The grass of the village and the battle fields, in place of the flat tile colour. It stays lit
// by the sun so it takes the buildings' shadows, and its colour wanders in soft-edged patches of
// world-space noise, sunnier and yellower in one place and cooler in another, the way a painted
// meadow is never one green. Slow bands of light roll across it with the wind (the same wind that
// sways the tufts, sway.gdshader).
shader_type spatial;
render_mode cull_back, specular_disabled;

uniform vec3 base : source_color = vec3(0.298, 0.541, 0.204);
uniform vec2 wind = vec2(0.8, 0.45);

varying vec3 world;

float hash(vec2 p) {
	vec3 q = fract(vec3(p.xyx) * 0.1031);
	q += dot(q, q.yzx + 33.33);
	return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
	vec2 i = floor(p);
	vec2 f = fract(p);
	vec2 u = f * f * (3.0 - 2.0 * f);
	return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}

void vertex() {
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
}

void fragment() {
	vec2 p = world.xz;
	float n = noise(p * 0.17) * 0.6 + noise(p * 0.47 + vec2(7.1, 3.3)) * 0.4;
	// Two tones over the base with narrow soft edges, so the patches read as painted shapes.
	vec3 c = base;
	c = mix(c, c * vec3(1.09, 1.07, 0.88), smoothstep(0.56, 0.64, n) * 0.8);
	c = mix(c, c * vec3(0.87, 0.93, 1.0), (1.0 - smoothstep(0.34, 0.42, n)) * 0.8);
	// Fine grain at about a fifth of a tile, so the grass does not look like a flat sheet up close.
	c *= 0.965 + 0.07 * noise(p * 4.3 + vec2(1.7, 9.2));
	// The wind's bands: long soft streaks across its direction that drift with it.
	vec2 d = normalize(wind);
	float along = dot(p, d) - TIME * length(wind);
	float across = dot(p, vec2(-d.y, d.x));
	float gust = noise(vec2(along * 0.28, across * 0.09));
	c = mix(c, c * vec3(1.1, 1.12, 0.94), smoothstep(0.6, 0.85, gust) * 0.5);
	ALBEDO = c;
	ROUGHNESS = 1.0;
}
