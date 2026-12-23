// A health bar (marks.gd): a round-ended trough in a white line, filled from the left. The colour's
// alpha says how full it is.
shader_type canvas_item;

uniform float shade = 1.0;
uniform vec3 trough : source_color = vec3(0.796, 0.761, 0.8);

// Half the bar's height and the line round it, in bar widths (marks.gd BAR_HIGH, BAR_LINE).
const float R = 0.08;
const float LINE = 0.048;

varying vec4 bar;

void vertex() {
	bar = COLOR;
}

// Signed distance to a round-ended bar from [x0] to [x1] with radius [r].
float pill(vec2 p, float x0, float x1, float r) {
	float x = clamp(p.x, x0 + r, max(x1 - r, x0 + r));
	return length(vec2(p.x - x, p.y)) - r;
}

void fragment() {
	vec2 p = vec2((UV.x - 0.5) * (1.0 + 2.0 * LINE) + 0.5, (UV.y - 0.5) * 2.0 * (R + LINE));
	float aa = fwidth(p.y) * 0.75;
	float well = pill(p, 0.0, 1.0, R);
	// A nearly empty bar still ends inside the trough's round end.
	float full = max(well, p.x - bar.a);
	vec3 c = mix(vec3(1.0), trough, 1.0 - smoothstep(-aa, aa, well));
	c = mix(c, bar.rgb, 1.0 - smoothstep(-aa, aa, full));
	COLOR = vec4(c, (1.0 - smoothstep(-aa, aa, pill(p, -LINE, 1.0 + LINE, R + LINE))) * shade);
}
