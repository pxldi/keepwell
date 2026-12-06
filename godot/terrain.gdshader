// The campaign land. Its colours come from the map's land picture (tools/art/campaign.py land()):
// the land in RGB and the distance to the nearest road in alpha. The roads are cut out of that
// distance, so their edges stay sharp however close the camera comes; their colour is the mesh's
// colour attribute, in linear vertex colours like the cel models', which Godot decodes as sRGB, so
// it is encoded back. A fine grain in world space keeps the grass from looking smeared up close.
// Unlike the models the land is lit, so the sun shapes the hills and the landmarks cast shadows.
shader_type spatial;
render_mode cull_back, specular_disabled;

uniform sampler2D land : source_color, filter_linear_mipmap, repeat_disable;
// The world x, z of the picture's corner and its size, as campaign.py's X0, Z0, X1 - X0, Z1 - Z0.
uniform vec4 bounds = vec4(-30.0, -46.0, 60.0, 108.0);
// campaign.py ROAD_REACH: the road distance that alpha 255 stands for.
uniform float reach = 3.0;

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
	vec4 t = texture(land, (world.xz - bounds.xy) / bounds.zw);
	vec3 c = t.rgb * (0.96 + 0.08 * noise(world.xz * 3.7));
	float d = (t.a * 255.0 - 4.0) / 251.0 * reach;
	float w = max(fwidth(d) * 0.75, 0.004);
	vec3 road = encode(COLOR.rgb);
	c = mix(c, road * vec3(0.71, 0.66, 0.58), 1.0 - smoothstep(0.72 - w, 0.72 + w, d));
	c = mix(c, road * (0.97 + 0.06 * noise(world.xz * 5.3 + 3.1)), 1.0 - smoothstep(0.55 - w, 0.55 + w, d));
	ALBEDO = c;
	ROUGHNESS = 1.0;
}
