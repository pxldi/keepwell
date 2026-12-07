// Rain and snow (daylight.gd). One mesh of small quads whose vertices hold random numbers instead
// of positions: this shader places each quad in a box round [centre], lets it fall and wraps it
// back to the top, so a whole shower is one draw call with nothing to update from the CPU. The
// box wraps in world space, so drops stay where they are while the camera pans.
shader_type spatial;
render_mode unshaded, blend_mix, depth_draw_never, cull_disabled, shadows_disabled;

#include "res://daylight.gdshaderinc"

// Where the camera looks on the ground, and the box's half width, height and half depth.
uniform vec3 centre = vec3(16.0, 0.0, 16.0);
uniform vec3 extent = vec3(14.0, 10.0, 14.0);
// The share of the quads that show, so a shower and a storm use the same mesh.
uniform float density = 1.0;
// Tiles a second each drop falls, and the sideways drift of the wind.
uniform float speed = 14.0;
uniform vec2 wind = vec2(0.8, 0.45);
// False for rain: thin streaks along the fall. True for snow: round flakes that sway.
uniform bool flakes = false;
// A drop's or a flake's length and width in tiles.
uniform vec2 size = vec2(0.04, 0.55);
uniform vec4 colour : source_color = vec4(0.78, 0.85, 0.96, 0.5);

void vertex() {
	vec3 r = VERTEX;
	// A quad past the density folds to a point and draws nothing.
	float keep = step(UV2.x, density);
	float span = extent.y * 2.0;
	float fall = fract(r.y - TIME * speed / span);
	vec3 p;
	p.y = fall * span;
	vec2 drift = wind * (1.0 - fall) * span / speed;
	if (flakes) {
		float t = TIME * 0.9 + r.x * 31.0;
		drift += vec2(sin(t), cos(t * 0.8 + r.z * 17.0)) * 0.35;
	}
	vec2 box = extent.xz * 2.0;
	vec2 at = r.xz * box + drift;
	// Wrapped round the centre in world space.
	p.xz = centre.xz - extent.xz + mod(at - (centre.xz - extent.xz), box);
	vec3 right = normalize(INV_VIEW_MATRIX[0].xyz);
	vec3 along = flakes ? normalize(INV_VIEW_MATRIX[1].xyz) : normalize(vec3(wind.x / speed, -1.0, wind.y / speed));
	vec2 c = (UV - 0.5) * keep;
	vec3 w = p + right * c.x * size.x + along * c.y * size.y;
	POSITION = PROJECTION_MATRIX * VIEW_MATRIX * vec4(w, 1.0);
}

void fragment() {
	vec2 c = UV - 0.5;
	float a;
	if (flakes) {
		a = 1.0 - smoothstep(0.25, 0.5, length(c));
	} else {
		// A streak thins out at both ends.
		a = (1.0 - smoothstep(0.1, 0.5, abs(c.y))) * (1.0 - smoothstep(0.3, 0.5, abs(c.x)));
	}
	// The night dims the drops less than the world, so the rain still shows against it.
	ALBEDO = colour.rgb * mix(vec3(1.0), day_tint.rgb, 0.6);
	ALPHA = colour.a * a;
}
