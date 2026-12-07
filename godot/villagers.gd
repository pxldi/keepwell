extends Node3D
## The villager of each habit (core/Villagers.kt). The app adds them as actors and poses them; the
## scene's "villagers" says how each is dressed, by actor id: "lantern" shows the Hearth's lantern
## it carries once its habit was kept on enough days (tools/art/villagers.py names that part).

var main: Node


func apply(villagers: Array) -> void:
	for v in villagers:
		var a = main.actors.get(int(v["i"]))
		if a == null:
			continue
		var lit := bool(v.get("lantern", false))
		for n in (a.node as Node).find_children("*lantern*", "Node3D", true, false):
			(n as Node3D).visible = lit
