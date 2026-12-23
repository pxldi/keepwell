// How clay takes the light, for everything the game models (clay, fieldclay, sway and forest
// .gdshader). One broad sun and a sky, both soft: the light wraps far round a shape, the side away
// from it turns to a warm plum and never to black, and a faint sheen runs along the rim, as on
// matt modelling clay. The contact shade is baked into the vertex colours (tools/art/kit.py clay).

// Towards the sun, which main.gd aims the same way for the shadows on the ground.
const vec3 CLAY_SUN = vec3(-0.339, 0.753, 0.565);
const vec3 CLAY_LIT = vec3(1.04, 1.015, 0.98);
const vec3 CLAY_SHADE = vec3(0.78, 0.66, 0.68);
const vec3 CLAY_SHEEN = vec3(1.0, 0.95, 0.9);

// Vertex colours are linear in the model, but Godot reads them as sRGB, so they are encoded back.
vec3 clay_encode(vec3 c) {
	return mix(c * 12.92, 1.055 * pow(max(c, vec3(0.0)), vec3(1.0 / 2.4)) - 0.055, step(vec3(0.0031308), c));
}

// The light on colour [c] where the surface faces [n] and the camera lies towards [view], both in
// the world and of unit length.
vec3 clay_lit(vec3 c, vec3 n, vec3 view) {
	float wrap = dot(n, CLAY_SUN) * 0.5 + 0.5;
	vec3 lit = c * mix(CLAY_SHADE, CLAY_LIT, smoothstep(0.12, 0.92, wrap));
	float rim = 1.0 - max(dot(n, view), 0.0);
	return mix(lit, CLAY_SHEEN, rim * rim * rim * 0.16 * (0.4 + 0.6 * wrap));
}
