@tool
extends EditorPlugin

var export_plugin: AndroidExportPlugin

func _enter_tree():
	export_plugin = AndroidExportPlugin.new()
	add_export_plugin(export_plugin)

func _exit_tree():
	remove_export_plugin(export_plugin)
	export_plugin = null

class AndroidExportPlugin extends EditorExportPlugin:
	var _plugin_name = "Communarchisme"

	func _supports_platform(platform):
		return platform is EditorExportPlatformAndroid

	func _get_android_libraries(platform, debug):
		print("android libraries loaded ! debug= ", debug)
		if debug:
			return PackedStringArray(["Communarchisme/bin/debug/Communarchisme-debug.aar"])
		else:
			return PackedStringArray(["Communarchisme/bin/release/Communarchisme-release.aar"])

	func _get_android_dependencies(platform, debug):
		return PackedStringArray(["androidx.media:media:1.7.0"])

	func _get_name():
		return _plugin_name
