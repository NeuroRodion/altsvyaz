package ru.neurorodion.altsvyaz.util

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import ru.neurorodion.altsvyaz.R
import ru.neurorodion.altsvyaz.data.Session

/**
 * Фирменные звуки сообщений «АльтСвязь» (как в VK):
 *  - msg_in.wav  — мелодичный двухнотный сигнал входящего сообщения (~0.22 c)
 *  - msg_out.wav — короткий сигнал исходящего сообщения (~0.09 c)
 *
 * Звук уважает «Режим Фокуса», общую настройку звуков и индивидуальный
 * переключатель mute в карточке профиля чата/канала ([Session.toggleChatMute]).
 */
object MessageSoundPlayer {
    private var player: MediaPlayer? = null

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
        val resId = if (incoming) R.raw.msg_in else R.raw.msg_out
        try {
            val mp = MediaPlayer.create(
                context.applicationContext,
                resId,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
                1,
            ) ?: return
            player?.let { try { it.release() } catch (_: Exception) { } }
            player = mp
            mp.setOnCompletionListener { p ->
                try { p.release() } catch (_: Exception) { }
            }
            mp.start()
        } catch (_: Exception) { }
    }

    /** Входящее сообщение (новое чужое сообщение в чате). */
    fun playIncoming(context: Context, session: Session?, chatId: String) = playMessage(context, session, chatId, true)

    /** Исходящее сообщение (отправлено пользователем). */
    fun playOutgoing(context: Context, session: Session?, chatId: String) = playMessage(context, session, chatId, false)

    @Synchronized
    fun release() {
        try { player?.release() } catch (_: Exception) { }
        player = null
    }
}
