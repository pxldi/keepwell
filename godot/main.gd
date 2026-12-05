extends Node3D

func _process(delta: float) -> void:
	$Box.rotate_y(delta)
