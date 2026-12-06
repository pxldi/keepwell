// A puff of the blight's cloud bank, lit softly by the sun and the sky (fog.gdshaderinc), with a
// darker foot where it meets the ground. Every puff knows its own centre, and the puffs inside the
// open square shrink away, so the bank parts when the Hearth levels up. Where a puff reaches into
// the open square it thins out in drifting wisps, so the edge of the fog has no hard line.
shader_type spatial;
render_mode unshaded, depth_prepass_alpha, cull_back, shadows_disabled;

#include "res://fog.gdshaderinc"

uniform float open_half = 10.0;
uniform vec2 centre = vec2(16.0, 16.0);
uniform vec3 foot : source_color = vec3(0.60, 0.56, 0.76);

varying vec3 world;
varying vec3 world_n;

void vertex() {
	// INSTANCE_CUSTOM: the puff's resting centre (x, z), a phase and how far past the edge it may
	// still show.
	vec2 c = INSTANCE_CUSTOM.xy;
	float ph = INSTANCE_CUSTOM.z;
	vec2 off = abs(c - centre);
	float d = max(off.x, off.y) - open_half + INSTANCE_CUSTOM.w;
	float k = smoothstep(-0.2, 1.6, d);
	float breathe = 1.0 + 0.045 * sin(TIME * 0.45 + ph * 3.1);
	VERTEX *= k * breathe;
	// Drift: a slow sway of the whole bank plus each puff's own bob. A puff that is parting rolls
	// outward as it shrinks.
	vec2 out_dir = normalize(c - centre + vec2(0.001));
	vec3 drift = vec3(sin(TIME * 0.11 + ph) * 0.22 + sin(TIME * 0.05) * 0.3, sin(TIME * 0.23 + ph * 1.7) * 0.05, cos(TIME * 0.09 + ph * 1.3) * 0.22);
	drift.xz += out_dir * (1.0 - k) * 1.2;
	vec4 w = MODEL_MATRIX * vec4(VERTEX, 1.0);
	w.xyz += drift;
	world = w.xyz;
	world_n = normalize((MODEL_MATRIX * vec4(NORMAL, 0.0)).xyz);
	POSITION = PROJECTION_MATRIX * VIEW_MATRIX * w;
}

void fragment() {
	float b = fog_billow(world, TIME);
	vec3 c = fog_colour(normalize(world_n), smoothstep(0.0, 1.3, world.y), b);
	// Where a puff sits on the ground it is in its own shadow.
	c = mix(foot, c, smoothstep(0.0, 0.6, world.y + (b - 0.5) * 0.3));
	ALBEDO = c;
	vec2 p = abs(world.xz - centre);
	float inside = max(p.x, p.y) - open_half;
	// Fine noise rags the edge into wisps instead of fading whole puffs.
	float wisp = fog_noise(world.xz * 1.7 + vec2(world.y * 1.3, 0.0) - wind * TIME * 2.0);
	ALPHA = fog_alpha(normalize(NORMAL), VIEW, b) * smoothstep(-0.1, 0.2, inside + (b - 0.5) * 1.0 + (wisp - 0.5) * 1.1);
}
