// The app's GroundGradient (ui/Pane.kt): inner at the centre of the screen, middle halfway out to
// radius pixels, outer beyond. It shows wherever no ground is drawn.
shader_type canvas_item;

uniform vec4 inner : source_color = vec4(0.114, 0.29, 0.231, 1.0);
uniform vec4 middle : source_color = vec4(0.055, 0.169, 0.137, 1.0);
uniform vec4 outer : source_color = vec4(0.031, 0.102, 0.082, 1.0);
uniform float radius = 1500.0;

#include "res://daylight.gdshaderinc"

void fragment() {
	vec2 size = 1.0 / SCREEN_PIXEL_SIZE;
	float t = clamp(length(FRAGCOORD.xy - size * 0.5) / radius, 0.0, 1.0);
	COLOR = t < 0.5 ? mix(inner, middle, t * 2.0) : mix(middle, outer, t * 2.0 - 1.0);
	COLOR.rgb = daylight(COLOR.rgb);
}
