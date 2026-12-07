// The trees of the woods round the village (forest.gd). The models carry plain colours
// (tools/art/terrain.py forest) and this shader does the rest, because forest.gd turns every tree
// its own way. A crown is a few rough heaps with round normals, so the sun rounds each heap, and
// a small tiling picture of leaf clumps breaks that light up: every clump and every leaf in it is
// lit on its upper left and shaded on its lower right, in four flat tones. The leaves have no ink
// hull. Where a heap turns away from the camera its clumps part and the pixels between them are
// thrown away, so a crown's outline is its outermost clumps, round and lumpy, and none of the
// mesh's straight sides shows. A thin deep green line runs just inside that outline. Each tree's
// leaves lean only a touch yellower or bluer, so the woods stay one mass of related greens and the
// buildings stand out against it; trees deeper in the woods are darker and cooler, so the edge
// stands out and the depths read as shade; and the crowns sway slowly in the same wind as the
// tufts. A trunk keeps its ink hull, which is part of the same mesh (forest.gd _meshes), marked by
// a clear vertex colour, and sways with the tree.
//
// The leaves cost one texture read a pixel, and the pixels thrown away at the outline cost the
// woods their early depth write. The shadow pass does neither: it keeps no colour, so a crown's
// shadow is the whole heap.
shader_type spatial;
render_mode unshaded, cull_back, shadows_disabled;

#include "res://daylight.gdshaderinc"

uniform vec3 ink_colour : source_color = vec3(0.169, 0.133, 0.188);
uniform vec2 wind = vec2(0.8, 0.45);
// The plot's centre, and while a wider square is being cleared (forest.gd _clear_to) its half
// width, the seconds since the clearing started, and the timing forest.gd's WAVE and SHAKE give.
uniform vec2 centre = vec2(16.0, 16.0);
uniform float clear_half = 10.0;
uniform float clear_t = 99.0;
uniform float wave = 0.55;
uniform float shake_time = 0.5;

// The leaf clumps (tools/art/terrain.py leaves): red is the light on a clump and its leaves, from
// the shaded lower right to the lit upper left, green one tone per clump, and blue 1 at a clump's
// middle, falling to 0 between clumps.
uniform sampler2D leaves : filter_linear_mipmap, repeat_enable;
// How many tiles one repeat of the picture covers; it holds eight clumps across.
uniform float leaf_span = 2.1;
// Towards the sun, as kit.cel has it for the buildings.
uniform vec3 to_sun = vec3(-0.339, 0.753, 0.565);

// INSTANCE_CUSTOM: x the tree's tint from -1 (cool) to 1 (warm), y its depth past the edge in
// tiles, z a phase for its sway.
varying float tint;
varying float depth;
varying float ink;
// The surface's normal in the world, and where the pixel lies in the leaf picture.
varying vec3 normal;
varying vec2 leaf_uv;

// The four tones, from shade to a leaf's lit edge. Shade leans to the ink's violet, as on the
// buildings, and the lit edge to the sun's yellow.
const vec3 TONES[4] = vec3[4](vec3(0.5, 0.57, 0.66), vec3(0.72, 0.76, 0.79), vec3(1.0), vec3(1.13, 1.12, 0.98));
// Where one tone gives way to the next. A trunk has no leaves, so it never reaches the last.
const vec3 STEPS = vec3(-0.45, 0.1, 0.78);
// The leafy edge: how far out from a heap's middle, as the camera sees it (0 the middle, 1 the
// mesh's rim), its clumps start to part, and where the last of them is gone. That is short of the
// rim, so the mesh's own outline never shows.
const vec2 FRAY = vec2(0.62, 0.86);
// The line inside the outline: its width in pixels and its colour, as a part of the leaf's own.
const float LINE = 2.4;
const vec3 EDGE = vec3(0.3, 0.42, 0.46);

vec3 encode(vec3 c) {
	return mix(c * 12.92, 1.055 * pow(c, vec3(1.0 / 2.4)) - 0.055, step(vec3(0.0031308), c));
}

void vertex() {
	tint = INSTANCE_CUSTOM.x;
	ink = step(COLOR.a, 0.5);
	depth = INSTANCE_CUSTOM.y;
	vec3 root = MODEL_MATRIX[3].xyz;
	vec3 w = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	normal = normalize(mat3(MODEL_MATRIX) * NORMAL);
	// The picture is laid flat to the camera, which never turns, and hangs on the tree: it is
	// measured from the tree's root before the wind bends it, and shifted per tree, so no two
	// crowns show the same clumps and none slides as the camera pans.
	vec3 rel = w - root;
	vec3 right = vec3(VIEW_MATRIX[0].x, VIEW_MATRIX[1].x, VIEW_MATRIX[2].x);
	vec3 up = vec3(VIEW_MATRIX[0].y, VIEW_MATRIX[1].y, VIEW_MATRIX[2].y);
	leaf_uv = vec2(dot(rel, right), dot(rel, up)) / leaf_span + INSTANCE_CUSTOM.z * vec2(0.37, 0.61);
	float h = max(w.y - root.y, 0.0);
	vec2 d = normalize(wind);
	float along = dot(root.xz, d);
	// A slow gust that rolls through the woods, and each tree's own small rock.
	float gust = 0.5 + 0.5 * sin(TIME * 0.9 - along * 0.35);
	float bend = h * h * (0.008 + 0.014 * gust) + h * 0.012 * sin(TIME * 1.7 + INSTANCE_CUSTOM.z);
	w.xz += d * bend;
	// The clearing's wave (forest.gd _wave) shakes the trees of the new edge as it passes them.
	vec2 off = root.xz - centre;
	float side = abs(off.x) >= abs(off.y) ? abs(off.y) : abs(off.x);
	float since = clear_t - clamp(side / max(clear_half, 1.0), 0.0, 1.0) * wave;
	float near = (1.0 - smoothstep(0.5, 2.5, depth)) * step(0.0, depth);
	float shake = step(0.0, since) * max(1.0 - since / shake_time, 0.0) * near;
	w.x += sin(since * 47.0 + INSTANCE_CUSTOM.z) * 0.05 * h * shake;
	w.z += cos(since * 41.0 + INSTANCE_CUSTOM.z) * 0.05 * h * shake;
	POSITION = PROJECTION_MATRIX * VIEW_MATRIX * vec4(w, 1.0);
}

void fragment() {
	if (IN_SHADOW_PASS) {
		ALBEDO = vec3(0.0);
	} else {
		vec3 base = encode(COLOR.rgb);
		vec3 c = base;
		// Leaves are where green stands above red and blue; trunks and bark keep their colour.
		float green = smoothstep(0.01, 0.06, base.g - max(base.r, base.b));
		c = mix(c, c * mix(vec3(0.95, 0.99, 1.05), vec3(1.05, 1.02, 0.9), tint * 0.5 + 0.5), green * abs(tint) * 0.6);
		// The normal is made unit length for every pixel: a tone cut from a value that runs straight
		// across a triangle would show the triangle.
		vec3 n = normalize(normal);
		vec3 leaf = texture(leaves, leaf_uv).rgb;
		// The leafy edge: the nearer a heap's rim, the deeper a pixel must lie in a clump to be
		// kept. The bar rises faster than a clump's depth can, so what is kept is one lobed
		// shape with no loose dots round it.
		float facing = dot(n, INV_VIEW_MATRIX[2].xyz);
		float out_ = sqrt(max(1.0 - facing * facing, 0.0));
		float bar = clamp((out_ - FRAY.x) / (FRAY.y - FRAY.x), 0.0, 1.0) * 1.02;
		float keep = leaf.b - bar;
		if (green > 0.5 && keep < 0.0) {
			discard;
		}
		// A clump's own light counts for more than the heap's, as in a drawing of leaves: the tones
		// follow the clumps, and the heap's round light tips them lighter or darker. Cut from the
		// heap's light alone, they would follow the mesh's few sides.
		float light = dot(n, to_sun) * mix(1.0, 0.55, green) + (leaf.r - 0.5) * 1.9 * green;
		float soft = clamp(fwidth(light) * 0.75, 0.004, 0.2);
		vec3 over = smoothstep(STEPS - soft, STEPS + soft, vec3(light));
		c *= mix(mix(mix(TONES[0], TONES[1], over.x), TONES[2], over.y), TONES[3], over.z);
		// Every clump has its own tone, from a cooler, darker green to a warmer, lighter one.
		c *= mix(vec3(1.0), mix(vec3(0.9, 0.93, 0.96), vec3(1.1, 1.07, 0.9), leaf.g), green);
		// The line: the last pixels before the outline, fading inwards. It is drawn only where
		// clumps are being cut, or every gap between two clumps in a crown's middle would get one.
		float line = (1.0 - smoothstep(0.5, LINE, keep / max(fwidth(keep), 0.0001))) * smoothstep(0.05, 0.3, bar) * green;
		c = mix(c, base * EDGE, line * 0.9);
		float shade = smoothstep(1.0, 12.0, depth);
		c *= mix(vec3(1.0), vec3(0.66, 0.74, 0.82), shade);
		// In fog the woods fade more the deeper they stand.
		ALBEDO = daylight_haze(mix(c, ink_colour, ink), 1.0 + 0.06 * depth) * day_tint.rgb;
	}
}
