// The campaign land. Its colours come from the map's land picture (tools/art/campaign.py land()):
// the land in RGB and the distance to the nearest road in alpha. The roads are cut out of that
// distance, so their edges stay sharp however close the camera comes; their colour is the mesh's
// colour attribute, in linear vertex colours like the cel models', which Godot decodes as sRGB, so
// it is encoded back. Unlike the models the land is lit, so the sun shapes the hills and the
// landmarks cast shadows.
//
// The meadows get the painted patches and the wind's bands of the village grass (grass.gdshader),
// at the map's scale. The roads are worn dirt: a ragged verge of trodden grass, a dark rim, two
// wheel ruts and pebbles, all from the one distance, which is the same either side of a road.
shader_type spatial;
render_mode cull_back, specular_disabled;

uniform sampler2D land : source_color, filter_linear_mipmap, repeat_disable;
// The world x, z of the picture's corner and its size, as campaign.py's X0, Z0, X1 - X0, Z1 - Z0.
uniform vec4 bounds = vec4(-30.0, -46.0, 60.0, 108.0);
// campaign.py ROAD_REACH: the road distance that alpha 255 stands for.
uniform float reach = 3.0;
// The wind that sways the tufts (sway.gdshader).
uniform vec2 wind = vec2(0.8, 0.45);

varying vec3 world;

vec3 encode(vec3 c) {
	return mix(c * 12.92, 1.055 * pow(c, vec3(1.0 / 2.4)) - 0.055, step(vec3(0.0031308), c));
}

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
	vec4 t = texture(land, (p - bounds.xy) / bounds.zw);
	vec3 c = t.rgb;

	// The meadow is where the picture is green, not rock, sand, snow or the haze over the far end.
	float meadow = smoothstep(0.0, 0.05, t.g - max(t.r, t.b));
	float n = noise(p * 0.21) * 0.6 + noise(p * 0.55 + vec2(7.1, 3.3)) * 0.4;
	vec3 g = c;
	g = mix(g, g * vec3(1.09, 1.07, 0.86), smoothstep(0.56, 0.64, n) * 0.75);
	g = mix(g, g * vec3(0.86, 0.93, 1.0), (1.0 - smoothstep(0.34, 0.42, n)) * 0.75);
	vec2 wd = normalize(wind);
	float along = dot(p, wd) - TIME * length(wind);
	float gust = noise(vec2(along * 0.24, dot(p, vec2(-wd.y, wd.x)) * 0.08));
	g = mix(g, g * vec3(1.08, 1.1, 0.94), smoothstep(0.6, 0.85, gust) * 0.45);
	c = mix(c, g, meadow);
	c *= 0.96 + 0.08 * noise(p * 3.7);

	float d = (t.a * 255.0 - 4.0) / 251.0 * reach;
	float w = max(fwidth(d) * 0.75, 0.004);
	// A ragged edge: the distance wanders a little, so the verge is not drawn with a ruler.
	float e = d + (noise(p * 1.7) - 0.5) * 0.16 + (noise(p * 6.3 + 2.3) - 0.5) * 0.07;
	vec3 road = encode(COLOR.rgb);
	// Trodden grass along the road, browner the nearer it gets.
	c = mix(c, c * vec3(0.9, 0.86, 0.74), (1.0 - smoothstep(0.7, 1.15, e)) * 0.65);
	// The dark rim of packed earth, then the road's bed with soft edges.
	c = mix(c, road * vec3(0.7, 0.64, 0.56), 1.0 - smoothstep(0.7 - w, 0.76 + w, e));
	vec3 dirt = road * (0.93 + 0.12 * noise(p * 2.1 + 5.0)) * (0.97 + 0.06 * noise(p * 7.3 + 3.1));
	// Two wheel ruts a cart's width apart, darker and damp, and a lighter crown between them.
	float far = 1.0 - smoothstep(0.03, 0.09, fwidth(d));
	float rut = (1.0 - smoothstep(0.03, 0.07 + w, abs(d - 0.24 + (noise(p * 2.9) - 0.5) * 0.04))) * far;
	dirt = mix(dirt, road * vec3(0.78, 0.72, 0.64), rut * 0.85);
	dirt = mix(dirt, dirt * vec3(1.05, 1.04, 1.02), (1.0 - smoothstep(0.08, 0.16, d)) * far);
	// Pebbles scattered on the bed: a few cells of a fine grid hold one, lit on top, dark below.
	vec2 q = p * 4.5;
	vec2 cell = floor(q);
	vec2 o = vec2(hash(cell + 11.0), hash(cell + 23.0)) * 0.5 - 0.25;
	vec2 f = fract(q) - 0.5 - o;
	float r = 0.09 + 0.07 * hash(cell + 5.0);
	float pd = length(f * vec2(1.0, 1.35));
	float aa = fwidth(pd) + 0.01;
	float peb = (1.0 - smoothstep(r - aa, r + aa, pd)) * step(0.7, hash(cell + 31.0)) * (1.0 - smoothstep(0.3, 0.6, fwidth(q.x)));
	vec3 stone = mix(road * vec3(1.18, 1.16, 1.12), road * vec3(0.62, 0.58, 0.54), smoothstep(-0.4 * r, 0.6 * r, f.y));
	dirt = mix(dirt, stone, peb * (1.0 - rut));
	c = mix(c, dirt, 1.0 - smoothstep(0.55 - w - 0.03, 0.57 + w + 0.03, e));
	ALBEDO = c;
	ROUGHNESS = 1.0;
}
