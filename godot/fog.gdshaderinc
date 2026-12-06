// What the village fog (clouds.gdshader, cloudfloor.gdshader) and the campaign cloud
// (mapcloud.gdshader) share: soft light bands from the sun and the sky, and two layers of noise in
// world space that drift at their own speeds. The noise is not tied to a puff, so no two puffs look
// alike and nothing repeats across the bank.

uniform vec3 lit : source_color = vec3(1.0, 0.995, 1.0);
uniform vec3 mid : source_color = vec3(0.90, 0.88, 0.97);
uniform vec3 shade : source_color = vec3(0.74, 0.71, 0.88);
// The light the sky throws on the faces that turn up and away from the sun.
uniform vec3 sky : source_color = vec3(0.80, 0.84, 1.0);
uniform vec3 sun = vec3(-0.33, 0.74, 0.55);
// World units a second the billows drift.
uniform vec2 wind = vec2(0.22, 0.08);

// A hash without sin, so it gives the same field on every GPU.
float fog_hash(vec2 p) {
	vec3 q = fract(vec3(p.xyx) * 0.1031);
	q += dot(q, q.yzx + 33.33);
	return fract((q.x + q.y) * q.z);
}

float fog_noise(vec2 p) {
	vec2 i = floor(p);
	vec2 f = fract(p);
	vec2 u = f * f * (3.0 - 2.0 * f);
	float a = fog_hash(i);
	float b = fog_hash(i + vec2(1.0, 0.0));
	float c = fog_hash(i + vec2(0.0, 1.0));
	float d = fog_hash(i + vec2(1.0, 1.0));
	return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

// 0 to 1: a broad layer and a finer one that moves the other way, so the billows change shape as
// they drift. Height shifts the field, so the side of a puff does not show the noise stretched.
float fog_billow(vec3 w, float t) {
	vec2 p = w.xz * 0.32 + vec2(w.y * 0.55, -w.y * 0.35);
	float a = fog_noise(p + wind * t);
	float b = fog_noise(p * 2.4 - wind.yx * t * 1.7 + vec2(17.3, 4.1));
	return a * 0.62 + b * 0.38;
}

// The colour of a cloud surface with world normal [n] at [height], 0 at the foot of the bank and
// 1 at its top. Half the light comes from the height and the billows, which do not change from one
// puff to the next, so where two puffs cut into each other both sides are lit nearly alike and the
// bank reads as one cloud. The bands are wide, so no hard line runs round a puff.
vec3 fog_colour(vec3 n, float height, float billow) {
	float facing = dot(n, normalize(sun)) * 0.5 + 0.5;
	float h = facing * 0.5 + height * 0.5 + (billow - 0.5) * 0.45;
	vec3 c = mix(shade, mid, smoothstep(0.22, 0.55, h));
	c = mix(c, lit, smoothstep(0.5, 0.85, h));
	c = mix(c, sky * mid, 0.3 * clamp(n.y, 0.0, 1.0) * (1.0 - smoothstep(0.5, 0.8, h)));
	return c * (0.93 + 0.1 * billow);
}

// How solid a cloud surface is: the rim of a puff thins out over a wide band, ragged by the
// billows, so overlapping puffs melt into one cloud.
float fog_alpha(vec3 view_n, vec3 view, float billow) {
	float facing = abs(dot(view_n, view)) + (billow - 0.5) * 0.3;
	return smoothstep(0.04, 0.5, facing);
}
