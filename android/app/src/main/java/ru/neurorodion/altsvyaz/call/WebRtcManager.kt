package ru.neurorodion.altsvyaz.call

import android.content.Context
import android.media.AudioManager

/**
 * Аудиомаршрутизация звонка АльтСвязь 2.1.0 без нативных WebRTC-библиотек.
 *
 * Голос и видео передаёт системный WebView на собственную страницу /call.html
 * (браузерный RTCPeerConnection + getUserMedia), поэтому здесь остаётся только
 * переключение режима связи и громкой связи через AudioManager.
 */
class CallAudioRouter(context: Context) {
    private val appContext: Context = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val prevAudioMode: Int = try {
        audioManager?.mode ?: AudioManager.MODE_NORMAL
    } catch (_: Throwable) {
        AudioManager.MODE_NORMAL
    }

    private val prevSpeakerOn: Boolean = try {
        audioManager?.isSpeakerphoneOn ?: false
    } catch (_: Throwable) {
        false
    }

    init {
        startVoiceCall()
    }

    /** Обычный разговорный динамик у уха: режим связи, громкая связь выключена. */
    fun startVoiceCall() {
        try {
            audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager?.isSpeakerphoneOn = false
        } catch (_: Throwable) { }
    }

    /** Реальный переключатель громкой связи: isSpeakerphoneOn = on. */
    fun setSpeakerOn(on: Boolean) {
        try {
            audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager?.isSpeakerphoneOn = on
        } catch (_: Throwable) { }
    }

    /** Текущее состояние громкой связи. */
    fun isSpeakerOn(): Boolean = try {
        audioManager?.isSpeakerphoneOn ?: false
    } catch (_: Throwable) {
        false
    }

    fun release() {
        try {
            audioManager?.mode = prevAudioMode
            audioManager?.isSpeakerphoneOn = prevSpeakerOn
        } catch (_: Throwable) { }
    }
}
