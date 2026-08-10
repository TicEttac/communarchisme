extends Control

var is_pressed: bool = false

const SONG_PATHS = [
	"res://sounds/USSR_anthem.ogg"]

# Called when the node enters the scene tree for the first time.
func _ready() -> void:
	PlaybackManager.toggle_requested.connect(_on_playback_toggle_requested)

func start_player():
	var song: String
	is_pressed = true
	song = SONG_PATHS[0]
	PlaybackManager.play_song(song)
	
	$Button.hide()
	#PlaybackManager.notify_playing_state(true)

func stop_player():
	is_pressed = false
	PlaybackManager.pause_playback()
	$Button.show()
	#PlaybackManager.notify_playing_state(false)

func _on_playback_toggle_requested(is_playing: bool):
	print("toggle requested")
	is_pressed = is_playing
	if is_playing:
		$Button.hide()
	else:
		$Button.show()


func _on_playback_button_pressed() -> void:
	if is_pressed == false:
		start_player()
	else:
		stop_player()
