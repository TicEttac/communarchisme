extends Node

signal toggle_requested(is_playing: bool)

var plugin
var native_paths: Dictionary = {}

func _ready():
	if OS.get_name() == "Android":
		_request_notification_permission()
	if Engine.has_singleton("Communarchisme"):
		plugin = Engine.get_singleton("Communarchisme")
		plugin.toggle_requested.connect(_on_native_toggle_requested)
		plugin.startService()
	else:
		push_warning("Plugin Communarchisme non détecté")

func _on_native_toggle_requested(is_playing: bool):
	toggle_requested.emit(is_playing)

# Extrait un fichier res:// vers le stockage interne (une seule fois),
# retourne le chemin natif absolu utilisable par Kotlin.
func extract_song_to_native(res_path: String) -> String:
	if native_paths.has(res_path):
		return native_paths[res_path]

	var file_name = res_path.get_file()
	var dest_path = OS.get_user_data_dir() + "/" + file_name

	print("res path = ", res_path)
	print("dst path = ", dest_path)
	print("res exists? ", FileAccess.file_exists(res_path))
	if not FileAccess.file_exists(dest_path):
		print("File doesn't exist")
		var src = FileAccess.open(res_path, FileAccess.READ)
		if src == null:
			push_error("Unable to read %s : error %s" % [res_path, FileAccess.get_open_error()])
			return ""
		var dst = FileAccess.open(dest_path, FileAccess.WRITE)
		if dst == null:
			push_error("Unable to write %s : error %s" % [dest_path, FileAccess.get_open_error()])
			return ""
		dst.store_buffer(src.get_buffer(src.get_length()))
		src.close()
		dst.close()

	native_paths[res_path] = dest_path
	return dest_path

# À appeler quand tu veux lancer une piste : gère l'extraction + délègue au natif
func play_song(res_path: String):
	var native_path = extract_song_to_native(res_path)
	if native_path == "":
		print("Extration failed")
		push_error("Extraction failed.")
		return
	if plugin:
		plugin.playSong(native_path)

func pause_playback():
	if plugin:
		plugin.pausePlayback()

func _request_notification_permission():
	print("request notification entered")
	var permission_granted = OS.request_permission("android.permission.POST_NOTIFICATION")
	if permission_granted == true:
		return
	else:
		push_warning("Permission required for full functionality")
