package com.example.system

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.KeyEvent
import com.example.data.MediaPlaybackState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class KovaMediaListenerService : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishState()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishState()
        }

        override fun onSessionDestroyed() {
            detachController()
            refreshActiveSession()
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindBestController(controllers.orEmpty())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        _mediaState.value = _mediaState.value.copy(listenerEnabled = true)
        sessionManager = getSystemService(MediaSessionManager::class.java)
        val component = ComponentName(this, KovaMediaListenerService::class.java)
        runCatching {
            sessionManager?.addOnActiveSessionsChangedListener(sessionsListener, component)
            refreshActiveSession()
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
        detachController()
        _mediaState.value = MediaPlaybackState(listenerEnabled = false)
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
        detachController()
    }

    private fun refreshActiveSession() {
        val component = ComponentName(this, KovaMediaListenerService::class.java)
        val controllers = runCatching { sessionManager?.getActiveSessions(component) }.getOrNull().orEmpty()
        bindBestController(controllers)
    }

    private fun bindBestController(controllers: List<MediaController>) {
        val best = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull()

        if (best?.sessionToken != activeController?.sessionToken) {
            detachController()
            activeController = best
            activeController?.registerCallback(controllerCallback)
        }
        publishState()
    }

    private fun detachController() {
        runCatching { activeController?.unregisterCallback(controllerCallback) }
        activeController = null
    }

    private fun publishState() {
        val controller = activeController
        if (controller == null) {
            _mediaState.value = MediaPlaybackState(listenerEnabled = true)
            return
        }
        val metadata = controller.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
        val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        _mediaState.value = MediaPlaybackState(
            title = title,
            artist = artist,
            isPlaying = isPlaying,
            hasActiveSession = true,
            listenerEnabled = true,
        )
        currentControllerRef = controller
    }

    companion object {
        private val _mediaState = MutableStateFlow(MediaPlaybackState())
        val mediaState: StateFlow<MediaPlaybackState> = _mediaState.asStateFlow()

        @Volatile
        private var currentControllerRef: MediaController? = null

        fun isNotificationAccessGranted(context: Context): Boolean {
            val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                ?: return false
            return enabled.contains(context.packageName)
        }

        fun syncListenerStatus(context: Context) {
            val granted = isNotificationAccessGranted(context)
            if (_mediaState.value.listenerEnabled != granted) {
                _mediaState.value = _mediaState.value.copy(listenerEnabled = granted)
            }
        }

        fun sendPlayPause(context: Context) {
            val controller = currentControllerRef
            if (controller != null) {
                val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
                if (playing) controller.transportControls.pause() else controller.transportControls.play()
            } else {
                dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            }
        }

        fun sendNext(context: Context) {
            val controller = currentControllerRef
            if (controller != null) {
                controller.transportControls.skipToNext()
            } else {
                dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
            }
        }

        fun sendPrevious(context: Context) {
            val controller = currentControllerRef
            if (controller != null) {
                controller.transportControls.skipToPrevious()
            } else {
                dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            }
        }

        private fun dispatchMediaKey(context: Context, keyCode: Int) {
            val audioManager = context.getSystemService(AudioManager::class.java) ?: return
            val now = SystemClock.uptimeMillis()
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }
}
