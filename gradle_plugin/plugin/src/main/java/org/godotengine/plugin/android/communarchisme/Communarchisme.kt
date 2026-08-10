package org.godotengine.plugin.android.communarchisme

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.core.content.ContextCompat
import org.godotengine.godot.Godot
import org.godotengine.godot.plugin.GodotPlugin
import org.godotengine.godot.plugin.SignalInfo
import org.godotengine.godot.plugin.UsedByGodot

/**
 * Pont GDScript <-> Android.
 * La lecture audio reelle se fait desormais ICI, cote natif (dans PlaybackService,
 * via MediaPlayer), et non plus via l'AudioStreamPlayer de Godot -- necessaire car
 * le moteur Godot met en pause son traitement quand l'app perd le focus visuel
 * (ecran verrouille), ce qui coupait le son avec l'ancienne approche.
 *
 * GDScript ne fait plus que : choisir le fichier a jouer (apres extraction vers
 * le stockage interne) et reagir aux changements d'etat relayes par le natif.
 */
class Communarchisme(godot: Godot) : GodotPlugin(godot) {

    companion object {
        const val PLUGIN_NAME = "Communarchisme"
    }

    private var playbackService: PlaybackService? = null
    private var isBound = false

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val localBinder = binder as PlaybackService.LocalBinder
            playbackService = localBinder.getService()
            playbackService?.setPlugin(this@Communarchisme)
            isBound = true
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            playbackService = null
            isBound = false
        }
    }

    override fun getPluginName(): String = PLUGIN_NAME

    override fun getPluginSignals(): MutableSet<SignalInfo> {
        return mutableSetOf(
            // emis a chaque changement d'etat play/pause, quelle que soit la source
            // (notification, lockscreen, fin de piste)
            SignalInfo("toggle_requested", Boolean::class.javaObjectType)
        )
    }

    @UsedByGodot
    fun startService() {
        val activity = activity ?: return
        val intent = Intent(activity, PlaybackService::class.java)
        ContextCompat.startForegroundService(activity, intent)
        activity.bindService(intent, connection, Context.BIND_AUTO_CREATE)
    }

    // path = chemin ABSOLU natif (ex: OS.get_user_data_dir() + "/chanson.ogg"),
    // pas un chemin res://. Voir PlaybackManager.extract_song_to_native() cote GDScript.
    @UsedByGodot
    fun playSong(path: String) {
        playbackService?.playSong(path)
    }

    @UsedByGodot
    fun pausePlayback() {
        playbackService?.pausePlayback()
    }

    @UsedByGodot
    fun stopService() {
        val activity = activity ?: return
        if (isBound) {
            activity.unbindService(connection)
            isBound = false
        }
        activity.stopService(Intent(activity, PlaybackService::class.java))
    }

    // Appele par PlaybackService (notif / lockscreen / fin de piste) -> remonte a GDScript
    fun onToggleRequested(isPlaying: Boolean) {
        emitSignal("toggle_requested", isPlaying)
    }
}
