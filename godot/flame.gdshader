// The Hearth's flame as the app icon draws it: three nested tongues of glowing clay (outer, middle,
// core) with side flicks, round at the foot and soft between the colours, swaying and flickering.
// Drawn on a quad that always faces the camera, anchored at its bottom edge on the fire bed.
shader_type spatial;
render_mode unshaded, cull_disabled, shadows_disabled, depth_draw_never;

uniform vec3 outer : source_color = vec3(1.0, 0.42, 0.06);
uniform vec3 middle : source_color = vec3(1.0, 0.72, 0.12);
uniform vec3 core : source_color = vec3(1.0, 0.95, 0.79);
uniform float seed = 0.0;
// The quad's width over its height; the shape is drawn in units of the quad's height.
uniform float aspect = 0.8;

void vertex() {
	// Face the camera, keeping the node's scale.
	MODELVIEW_MATRIX = VIEW_MATRIX * mat4(INV_VIEW_MATRIX[0], INV_VIEW_MATRIX[1], INV_VIEW_MATRIX[2], MODEL_MATRIX[3]);
	MODELVIEW_MATRIX = MODELVIEW_MATRIX * mat4(vec4(length(MODEL_MATRIX[0].xyz), 0.0, 0.0, 0.0), vec4(0.0, length(MODEL_MATRIX[1].xyz), 0.0, 0.0), vec4(0.0, 0.0, length(MODEL_MATRIX[2].xyz), 0.0), vec4(0.0, 0.0, 0.0, 1.0));
}

// How far inside a tongue the point is, sideways: positive inside, negative outside. The tongue
// is round at the bottom (radius r, standing on base) and drawn to a leaning point at height h.
float tongue(vec2 p, float base, float r, float h, float lean, float t, float ph) {
	vec2 q = p - vec2(0.0, base);
	float k = clamp(q.y / h, 0.0, 1.0);
	float sway = (sin(q.y * 7.0 - t * 6.5 + ph) * 0.035 + sin(t * 2.3 + ph) * 0.02) * k;
	float x = q.x - lean * k * k - sway;
	float w;
	if (q.y < r) {
		w = sqrt(max(r * r - (q.y - r) * (q.y - r), 0.0));
	} else {
		float u = clamp((q.y - r) / (h - r), 0.0, 1.0);
		w = r * pow(1.0 - u, 0.95) * (1.0 + 0.2 * sin(u * 3.14159));
	}
	if (q.y < 0.0 || q.y > h) {
		w = -1.0;
	}
	return w - abs(x);
}

float flame(vec2 p, float s, float t) {
	float f = 1.0 + 0.05 * sin(t * 9.0 + seed) + 0.04 * sin(t * 14.3 + seed * 2.0);
	float main = tongue(p, 0.02, 0.215 * s, 0.86 * s * f, 0.04, t, seed);
	float left = tongue(p - vec2(-0.13 * s, 0.0), 0.05, 0.1 * s, (0.5 + 0.06 * sin(t * 5.1 + seed)) * s, -0.09 * s, t, seed + 1.7);
	float right = tongue(p - vec2(0.13 * s, 0.0), 0.04, 0.09 * s, (0.42 + 0.07 * sin(t * 6.3 + seed + 2.0)) * s, 0.1 * s, t, seed + 3.1);
	return max(main, max(left, right));
}

void fragment() {
	vec2 p = vec2((UV.x - 0.5) * aspect, 1.0 - UV.y);
	float t = TIME;
	float d_outer = flame(p, 1.0, t);
	float d_mid = flame(p - vec2(0.0, 0.03), 0.68, t + 0.3);
	float d_core = flame(p - vec2(0.0, 0.05), 0.4, t + 0.6);
	// The distance jumps where a tongue ends; without the upper limit that jump drew a faint line.
	float aa = clamp(fwidth(d_outer), 0.0015, 0.015);
	// The outer tongue is darker at its rim, as a round thing is.
	vec3 c = mix(outer * vec3(0.96, 0.78, 0.74), outer, smoothstep(0.0, 0.07, d_outer));
	c = mix(c, middle, smoothstep(-0.012, 0.03, d_mid));
	c = mix(c, core, smoothstep(-0.012, 0.035, d_core));
	ALBEDO = c;
	ALPHA = smoothstep(-aa, aa, d_outer);
}
