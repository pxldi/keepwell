extends Node3D
## The light of the time of day and the weather over every scene. The scene's "daylight" holds
## them; an empty one leaves the light as it always was. Empty until the light is drawn.

var main: Node
var sun: DirectionalLight3D
var env: Environment


func apply(_daylight: Dictionary) -> void:
	pass
