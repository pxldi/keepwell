// The light of the time of day and the weather (daylight.gd), on everything the village draws.
// Every scene without a daylight sets these back to white and no haze.

// The colour the world is multiplied by: white by day, blue and dimmer at night.
global uniform vec4 day_tint;
// The fog or haze the world fades towards, in rgb, and how far, in a.
global uniform vec4 day_haze;
// How strongly the lamps glow, 0 in clear daylight and 1 at night.
global uniform float day_glow;

vec3 daylight_haze(vec3 c, float more) {
	return mix(c, day_haze.rgb, clamp(day_haze.a * more, 0.0, 1.0));
}

vec3 daylight(vec3 c) {
	return daylight_haze(c, 1.0) * day_tint.rgb;
}

// The same for the lit ground (grass.gdshader, patch.gdshader). Its colour goes through Godot's
// lighting in linear light, which darkened a tinted colour more than the unlit models' plain
// multiply, and the dark blue of the grass most; the softer power brings the two close, as
// measured on the desktop's Compatibility renderer.
vec3 daylight_lit(vec3 c) {
	return daylight_haze(c, 1.0) * pow(day_tint.rgb, vec3(0.75));
}
