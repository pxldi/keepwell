extends RefCounted
## Stands in for the app's bridge (stage/Bridge.kt) in the desktop checks: it answers main.gd's calls
## from fields a check sets.

var version := 1
var at := {}
var cam := PackedFloat32Array()
var pose := PackedFloat32Array()
var queued := PackedFloat32Array()
var mark_list := PackedFloat32Array()
var pin_list := PackedFloat32Array()
var pin_version := 0
## RGBA pixels by pin id.
var pixels := {}
var finger := false
var up := false


func sceneVersion() -> int: return version
func scene() -> String: return JSON.stringify(at)
func camera() -> PackedFloat32Array: return cam
func poses() -> PackedFloat32Array: return pose
func marks() -> PackedFloat32Array: return mark_list
func shade() -> float: return 1.0
func pinsVersion() -> int: return pin_version
func pins() -> PackedFloat32Array: return pin_list
func picture(id: int) -> PackedByteArray: return pixels.get(id, PackedByteArray())
func density() -> float: return 1.4
func touched() -> bool: return finger


func fx() -> PackedFloat32Array:
	var f := queued
	queued = PackedFloat32Array()
	return f


func shown(v: int) -> void: up = up or v >= 1
func mark(_s: String) -> void: pass
func firstFrame() -> void: pass
func problem(t: String) -> void: push_warning(t)
