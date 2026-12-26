package ru.neurorodion.altsvyaz.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import ru.neurorodion.altsvyaz.data.Session
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * Фирменные мягкие звуки сообщений «АльтСвязь» (синтез через AudioTrack):
 *  • входящее  — приятный двухтональный мелодичный аккорд с плавным затуханием;
 *  • исходящее — очень тихий мягкий клик.
 * Без резких щелчков и писка: плавная атака (sin²), экспоненциальное затухание до нуля.
 * Уважает «Режим Фокуса», настройку звуков и mute конкретного чата.
 */
object MessageSoundPlayer {

    private const val SAMPLE_RATE = 44100

    @Volatile
    private var track: AudioTrack? = null

    private fun canPlay(session: Session?, chatId: String): Boolean {
        if (session == null) return true
        if (!session.soundsOn) return false
        if (session.focusMode) return false
        if (chatId.isNotBlank() && session.isChatMuted(chatId)) return false
        return true
    }

    @Synchronized
    fun playMessage(context: Context, session: Session?, chatId: String, incoming: Boolean) {
        if (!canPlay(session, chatId)) return
        // Входящее сообщение: короткий приятный системный звук уведомления
        // (RingtoneManager.TYPE_NOTIFICATION), с мягким фирменным синтезом как fallback.
        if (incoming) {
            try {
                val uri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
                val ringtone = if (uri != null) android.media.RingtoneManager.getRingtone(context.applicationContext, uri) else null
                if (ringtone != null) {
                    ringtone.play()
                    return
                }
            } catch (_: Exception) { }
        }
        try {
            val pcm = if (incoming) synthIncoming() else synthOutgoing()
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val t = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track?.let { try { it.stop(); it.release() } catch (_: Exception) { } }
            track = t
            t.write(pcm, 0, pcm.size)
            t.setVolume(if (incoming) 0.32f else 0.10f)
            t.play()
        } catch (_: Exception) { }
    }

    /** Мягкий двухтональный мелодичный сигнал входящего (~0.42 c). */
    private fun synthIncoming(): ShortArray {
        val duration = 0.42
        val n = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(n)
        // Два тона: тёплая терция E5 → A5 (мягкий аккорд с обертонами).
        val tones = doubleArrayOf(659.25, 880.0)
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            var v = 0.0
            // Первый тон звучит с 0.00 c, второй подключается плавно с 0.11 c.
            for ((idx, freq) in tones.withIndex()) {
                val start = if (idx == 0) 0.0 else 0.11
                if (t < start) continue
                val lt = t - start
                val attack = min(1.0, lt / 0.018)
                val env = attack * attack * exp(-lt * 6.5)
                // Чистая синусоида + тихий мягкий обертон.
                v += env * (0.72 * sin(2 * PI * freq * lt) + 0.16 * sin(2 * PI * freq * 2.0 * lt))
            }
            // Плавное затухание в самом конце, чтобы не было щелчка.
            val tail = min(1.0, (n - i).toDouble() / (SAMPLE_RATE * 0.04))
            out[i] = (v * tail * 0.85 * Short.MAX_VALUE * 0.9).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** Очень тихий мягкий клик отправки (~0.07 c). */
    private fun synthOutgoing(): ShortArray {
        val duration = 0.07
        val n = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(n)
        val freq = 720.0
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = min(1.0, t / 0.006)
            val env = attack * attack * exp(-t * 55.0)
            val v = env * (0.8 * sin(2 * PI * freq * t) + 0.2 * sin(2 * PI * freq * 0.5 * t))
            out[i] = (v * Short.MAX_VALUE * 0.55).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** Входящее сообщение (новое чужое сообщение в чате). */
    fun playIncoming(context: Context, session: Session?, chatId: String) = playMessage(context, session, chatId, true)

    /** Исходящее сообщение (отправлено пользователем). */
    fun playOutgoing(context: Context, session: Session?, chatId: String) = playMessage(context, session, chatId, false)

    @Synchronized
    fun release() {
        try { track?.stop(); track?.release() } catch (_: Exception) { }
        track = null
    }
}
