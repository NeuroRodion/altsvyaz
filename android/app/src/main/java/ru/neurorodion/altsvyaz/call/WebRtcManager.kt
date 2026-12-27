package ru.neurorodion.altsvyaz.call

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build

/**
 * Аудиомаршрутизация звонка АльтСвязь 2.1.0 без нативных WebRTC-библиотек.
 *
 * Голос передаёт системный WebView на собственную страницу /call.html
 * (браузерный RTCPeerConnection + getUserMedia). Chromium на Android 12+
 * сам назначает аудиомаршрут и часто включает громкую связь, поэтому:
 *  • на API 31+ маршрут выбираем через setCommunicationDevice (ухо ↔ громкая);
 *  • на старых Android — через isSpeakerphoneOn;
 *  • CallScreen периодически вызывает enforceRouting(), пока идёт звонок,
 *    чтобы WebView не перебивал выбранный пользователем режим.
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

    @Volatile
    private var desiredSpeakerOn: Boolean = false

    init {
        startVoiceCall()
    }

    private fun findCommDevice(type: Int): AudioDeviceInfo? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        return try {
            audioManager?.availableCommunicationDevices?.firstOrNull { it.type == type }
        } catch (_: Throwable) {
            null
        }
    }

    private fun applyRoute(speakerOn: Boolean) {
        try {
            audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
        } catch (_: Throwable) { }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val desiredType = if (speakerOn) {
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            } else {
                AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
            }
            val device = findCommDevice(desiredType)
            if (device != null) {
                try {
                    if (audioManager?.setCommunicationDevice(device) == true) {
                        // Дополнительно выставляем совместимый флаг для MIUI/старых оболочек.
                        try { audioManager?.isSpeakerphoneOn = speakerOn } catch (_: Throwable) { }
                        return
                    }
                } catch (_: Throwable) { }
            }
        }
        try {
            audioManager?.isSpeakerphoneOn = speakerOn
        } catch (_: Throwable) { }
    }

    /** Обычный разговорный динамик у уха: режим связи, громкая связь выключена. */
    fun startVoiceCall() {
        desiredSpeakerOn = false
        applyRoute(false)
    }

    /** Переключатель громкой связи: true — динамик, false — разговорный динамик у уха. */
    fun setSpeakerOn(on: Boolean) {
        desiredSpeakerOn = on
        applyRoute(on)
    }

    /**
     * Возвращает выбранный пользователем маршрут, если WebView/Chromium его перебил.
     * Вызывается периодически во время звонка и после события connected.
     */
    fun enforceRouting() {
        val wantSpeaker = desiredSpeakerOn
        try {
            audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
        } catch (_: Throwable) { }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val desiredType = if (wantSpeaker) {
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            } else {
                AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
            }
            val currentType = try {
                audioManager?.communicationDevice?.type
            } catch (_: Throwable) {
                null
            }
            if (currentType != desiredType) {
                applyRoute(wantSpeaker)
            } else {
                // Даже при верном communicationDevice поддерживаем флаг для совместимости.
                try { audioManager?.isSpeakerphoneOn = wantSpeaker } catch (_: Throwable) { }
            }
        } else {
            val currentOn = try {
                audioManager?.isSpeakerphoneOn ?: wantSpeaker
            } catch (_: Throwable) {
                wantSpeaker
            }
            if (currentOn != wantSpeaker) applyRoute(wantSpeaker)
        }
    }

    /** Текущее реальное состояние громкой связи. */
    fun isSpeakerOn(): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val type = audioManager?.communicationDevice?.type
            if (type != null) type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            else audioManager?.isSpeakerphoneOn ?: desiredSpeakerOn
        } else {
            audioManager?.isSpeakerphoneOn ?: desiredSpeakerOn
        }
    } catch (_: Throwable) {
        desiredSpeakerOn
    }

    fun release() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager?.clearCommunicationDevice()
            }
        } catch (_: Throwable) { }
        try {
            audioManager?.mode = prevAudioMode
            audioManager?.isSpeakerphoneOn = prevSpeakerOn
        } catch (_: Throwable) { }
    }
}
