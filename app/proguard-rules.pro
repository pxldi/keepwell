# The Godot library ships no keep rules, and its native code finds Java classes, methods and
# fields by name through JNI.
-keep class org.godotengine.godot.** { *; }
-keep class * extends org.godotengine.godot.plugin.GodotPlugin { *; }
-keepclasseswithmembernames class * { native <methods>; }
