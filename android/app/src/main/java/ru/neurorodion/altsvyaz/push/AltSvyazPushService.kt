package ru.neurorodion.altsvyaz.push

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONObject
import ru.neurorodion.altsvyaz.MainActivity
import ru.neurorodion.altsvyaz.R
import ru.neurorodion.altsvyaz.data.CryptoE2EE
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.net.ApiClient
import ru.neurorodion.altsvyaz.net.Json
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Фоновая доставка уведомлений АльтСвязь без ForegroundService.
 *
 * Никакого постоянного служебного уведомления (на Xiaomi HyperOS / Android 14
 * система закрепляет любые startForeground-уведомления в шторке и не даёт их
 * смахнуть). Вместо этого:
 *  - точный будильник AlarmManager (setExactAndAllowWhileIdle) раз в ~20 секунд
 *    будит [PushAlarmReceiver], тот берёт PARTIAL_WAKE_LOCK, опрашивает API и
 *    планирует следующий будильник;
 *  - лёгкий периодический WorkManager (раз в 15 минут) страхует цепочку будильников,
 *    если система её сбросила;
 *  - системное уведомление (с setOngoing(false) и setAutoCancel(true)) появляется
 *    ТОЛЬКО когда реально пришло новое личное сообщение, ответ поддержки или
 *    взаимная симпатия.
 */
object AltSvyazPushService {

    private const val TAG = "AltSvyazPush"

    const val ACTION_STOP = "ru.neurorodion.altsvyaz.push.ACTION_STOP"
    const val ACTION_REPLY = "ru.neurorodion.altsvyaz.push.ACTION_REPLY"
    const val ACTION_POLL = "ru.neurorodion.altsvyaz.push.ACTION_POLL"

    const val EXTRA_OPEN_CODE = "push_open_code"
    const val EXTRA_OPEN_TITLE = "push_open_title"
    const val EXTRA_OPEN_SUPPORT = "push_open_support"
    const val EXTRA_OPEN_DATING = "push_open_dating"
    const val EXTRA_CHAT_CODE = "push_chat_code"
    const val EXTRA_CHAT_TITLE = "push_chat_title"
    const val EXTRA_NOTIF_ID = "push_notif_id"

    const val KEY_REPLY_TEXT = "push_reply_text"
    const val SUPPORT_CHAT_CODE = "__support__"

    /** Старый канал служебного уведомления — только для очистки на обновлении. */
    const val CH_SERVICE = "altsvyaz_push_service_v1"
    // v2: новые мягкие фирменные звуки уведомлений (старые каналы с прежним звуком не используются).
    const val CH_DM = "altsvyaz_push_messages_v2"
    const val CH_SUPPORT = "altsvyaz_push_support_v2"
    const val CH_DATING = "altsvyaz_push_dating_v2"
    const val CH_SILENT = "altsvyaz_push_silent_v1"

    const val FG_ID = 1
    const val NOTIF_DM_BASE = 10000
    const val NOTIF_SUPPORT_BASE = 20000
    const val NOTIF_DATING_BASE = 30000

    private const val PREFS_STATE = "altsvyaz_push_state"
    private const val KEY_DM_BASELINE = "dm_baseline"
    private const val KEY_DM_PREFIX = "dm_"
    private const val KEY_SUPPORT_BASELINE = "support_baseline"
    private const val KEY_SUPPORT_USER_LAST = "support_user_last"
    private const val KEY_SUPPORT_OWNER_LAST = "support_owner_last"
    private const val KEY_DATING_PREFIX = "dating_"
    private const val KEY_POLL_CYCLE = "poll_cycle"
    private const val KEY_LAST_POLL_AT = "last_poll_at"
    private const val KEY_FORCE_POLL = "force_poll"

    private const val SUPPORT_EVERY = 1
    private const val DATING_EVERY = 4

    /** Интервал точного будильника опроса — 2.5 секунды, чтобы сообщения и обращения приходили без задержки. */
    const val POLL_ALARM_INTERVAL_MS = 2_500L
    private const val WORK_NAME = "altsvyaz_push_periodic"
    private const val ALARM_REQUEST_CODE = 4201

    @Volatile
    var isRunning: Boolean = false
        private set

    // ------------------------------------------------------------------ facade

    /** Запускает фоновую доставку через будильник + WorkManager (без сервиса). */
    fun start(context: Context) {
        try {
            val app = context.applicationContext
            val session = Session(app).also { it.ensureDeviceIdentity() }
            if (!session.pushEnabled || session.username.isEmpty() || session.sessionToken.isEmpty()) return
            isRunning = true
            ensureChannels(app)
            PushScheduler.scheduleNext(app)
            PushScheduler.enqueuePeriodicWork(app)
        } catch (t: Throwable) {
            Log.e(TAG, "start failed", t)
        }
    }

    /** Останавливает фоновую доставку и снимает запланированные пробуждения. */
    fun stop(context: Context) {
        try {
            val app = context.applicationContext
            isRunning = false
            PushScheduler.cancel(app)
            try {
                WorkManager.getInstance(app).cancelUniqueWork(WORK_NAME)
            } catch (_: Exception) { }
        } catch (t: Throwable) {
            Log.e(TAG, "stop failed", t)
        }
    }

    /** Запускает доставку, только если пользователь вошёл и она включена. */
    fun ensureRunning(context: Context) {
        try {
            val session = Session(context.applicationContext).also { it.ensureDeviceIdentity() }
            if (!session.pushEnabled || session.username.isEmpty() || session.sessionToken.isEmpty()) return
            start(context)
        } catch (t: Throwable) {
            Log.e(TAG, "ensureRunning failed", t)
        }
    }

    /** Запрос отключения оптимизации батареи и точных будильников (Xiaomi и др.). */
    fun requestBatteryExemption(context: Context) {
        try {
            val app = context.applicationContext
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val am = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                if (am != null && !am.canScheduleExactAlarms()) {
                    try {
                        val i = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                            .setData(Uri.parse("package:" + app.packageName))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        app.startActivity(i)
                    } catch (_: Exception) { }
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val pm = app.getSystemService(Context.POWER_SERVICE) as? PowerManager
                if (pm != null && pm.isIgnoringBatteryOptimizations(app.packageName)) return
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                    .setData(Uri.parse("package:" + app.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                app.startActivity(intent)
            }
        } catch (_: Exception) {
            // Некоторые прошивки не поддерживают диалог — открываем сведения о приложении.
            try {
                val app = context.applicationContext
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(Uri.parse("package:" + app.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                app.startActivity(intent)
            } catch (_: Exception) { }
        }
    }

    // ---------------------------------------------------------------- channels

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            // Убираем оставшийся от прошлых версий канал служебного уведомления
            // и закреплённую плашку «Фоновые уведомления работают».
            try {
                nm.cancel(FG_ID)
                nm.cancel("altsvyaz_push_service", FG_ID)
                if (nm.getNotificationChannel(CH_SERVICE) != null) {
                    nm.deleteNotificationChannel(CH_SERVICE)
                }
            } catch (_: Exception) { }
            createLoudChannel(context, nm, CH_DM, "Сообщения", "Личные сообщения АльтСвязь", R.raw.msg_in)
            createLoudChannel(context, nm, CH_SUPPORT, "Поддержка", "Ответы службы поддержки", R.raw.msg_in)
            createLoudChannel(context, nm, CH_DATING, "Знакомства", "Взаимные симпатии", R.raw.msg_in)
            if (nm.getNotificationChannel(CH_SILENT) == null) {
                val ch = NotificationChannel(CH_SILENT, "Без звука", NotificationManager.IMPORTANCE_DEFAULT)
                ch.description = "Уведомления без звука и вибрации"
                ch.setSound(null, null)
                ch.enableVibration(false)
                nm.createNotificationChannel(ch)
            }
        } catch (t: Throwable) {
            Log.e(TAG, "channels failed", t)
        }
    }

    private fun createLoudChannel(
        context: Context,
        nm: NotificationManager,
        id: String,
        name: String,
        description: String,
        rawRes: Int,
    ) {
        if (nm.getNotificationChannel(id) != null) return
        val ch = NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH)
        ch.description = description
        try {
            val uri = Uri.parse("android.resource://" + context.packageName + "/" + rawRes)
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            ch.setSound(uri, attrs)
        } catch (_: Exception) { }
        ch.enableVibration(true)
        ch.vibrationPattern = longArrayOf(0L, 250L, 150L, 250L)
        ch.enableLights(true)
        ch.setShowBadge(true)
        nm.createNotificationChannel(ch)
    }

    private fun openChatPendingIntent(context: Context, reqCode: Int, code: String, title: String): PendingIntent {
        val i = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_CODE, code)
            putExtra(EXTRA_OPEN_TITLE, title)
        }
        return PendingIntent.getActivity(
            context, reqCode, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun replyPendingIntent(context: Context, reqCode: Int, code: String, title: String): PendingIntent {
        val i = Intent(context, PushActionReceiver::class.java).apply {
            action = ACTION_REPLY
            data = Uri.parse("altsvyaz://push-reply/" + Uri.encode(code))
            putExtra(EXTRA_CHAT_CODE, code)
            putExtra(EXTRA_CHAT_TITLE, title)
            putExtra(EXTRA_NOTIF_ID, reqCode)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or (
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE
            else 0
            )
        return PendingIntent.getBroadcast(context, reqCode, i, flags)
    }

    private fun openSupportPendingIntent(context: Context, reqCode: Int): PendingIntent {
        val i = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_SUPPORT, true)
        }
        return PendingIntent.getActivity(
            context, reqCode, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun openDatingPendingIntent(context: Context, reqCode: Int): PendingIntent {
        val i = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_DATING, true)
        }
        return PendingIntent.getActivity(
            context, reqCode, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    // ------------------------------------------------------------------ poller

    private val polling = AtomicBoolean(false)

    /**
     * Один проход опроса: личные диалоги, поддержка (каждый 3-й проход) и
     * знакомства (каждый 10-й проход). Возвращает true, если опрос выполнен.
     */
    fun pollOnce(context: Context): Boolean {
        val app = context.applicationContext
        if (!polling.compareAndSet(false, true)) return false
        try {
            val session = Session(app).also { it.ensureDeviceIdentity() }
            if (!session.pushEnabled || session.username.isEmpty() || session.sessionToken.isEmpty()) {
                isRunning = false
                return false
            }
            isRunning = true
            ApiClient.sessionTokenProvider = { session.sessionToken }
            val state = statePrefs(app)
            val cycle = state.getInt(KEY_POLL_CYCLE, 0)
            val force = state.getBoolean(KEY_FORCE_POLL, false)
            Poller(app, session).run(cycle, force)
            state.edit()
                .putInt(KEY_POLL_CYCLE, cycle + 1)
                .putLong(KEY_LAST_POLL_AT, System.currentTimeMillis())
                .putBoolean(KEY_FORCE_POLL, false)
                .apply()
            return true
        } catch (t: Throwable) {
            Log.e(TAG, "push poll error", t)
            return false
        } finally {
            polling.set(false)
        }
    }

    private fun statePrefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE)

    /** Однопроходный опрос API и показ уведомлений только о новых событиях. */
    private class Poller(private val context: Context, private val session: Session) {

        fun run(cycle: Int, force: Boolean) {
            pollDmThreads()
            if (force || cycle % SUPPORT_EVERY == 0) pollSupport()
            if (force || cycle % DATING_EVERY == 0) pollDating()
        }

        private fun statePrefs(): SharedPreferences = statePrefs(context)

        // ------------------------------------------------------------- DM threads

        private fun pollDmThreads() {
            val raw = ApiClient.request("GET", "/api/dm/threads", null, session.userKey, session.deviceFp) ?: return
            val o = Json.obj(raw)
            if (!Json.bool(o, "ok")) return
            val arr = o.optJSONArray("threads") ?: return
            val state = statePrefs()
            val baselineDone = state.getBoolean(KEY_DM_BASELINE, false)
            val editor = state.edit()
            for (i in 0 until arr.length()) {
                val t = arr.optJSONObject(i) ?: continue
                val code = Json.get(t, "code").ifEmpty { Json.get(t, "user_key") }
                if (code.isEmpty()) continue
                val last = t.optJSONObject("last_message") ?: continue
                val id = last.optLong("id", 0L)
                if (id <= 0L) continue
                val mine = last.optBoolean("mine", false)
                val key = KEY_DM_PREFIX + code
                val prev = state.getLong(key, 0L)
                if (!baselineDone) {
                    // Первый запуск: запоминаем текущие сообщения как прочитанную базу,
                    // чтобы не присылать уведомления о старой переписке.
                    editor.putLong(key, id)
                    continue
                }
                if (id > prev) {
                    editor.putLong(key, id)
                    if (!mine) {
                        if (PushRuntime.appInForeground && PushRuntime.activeChatCode == code) continue
                        val title = Json.get(t, "display_name")
                            .ifEmpty { Json.get(t, "nick") }
                            .ifEmpty { Json.get(t, "username") }
                            .ifEmpty { "Новое сообщение" }
                        val text = dmPreview(code, id, last)
                        notifyDm(code, title, text)
                    }
                } else if (id < prev) {
                    editor.putLong(key, id)
                }
            }
            if (!baselineDone) editor.putBoolean(KEY_DM_BASELINE, true)
            editor.apply()
        }

        private fun dmPreview(code: String, msgId: Long, last: JSONObject): String {
            val type = Json.get(last, "attachment_type").ifEmpty { "text" }
            val rawText = Json.get(last, "text")
            if (rawText.isNotEmpty()) {
                if (!CryptoE2EE.isE2ee(rawText)) return rawText
                // E2EE: пробуем расшифровать через /api/dm (подтягиваем ключ собеседника).
                val decrypted = decryptDmPreview(code, msgId, rawText)
                return decrypted ?: "🔒 Зашифрованное сообщение"
            }
            return when (type) {
                "image" -> "📷 Фото"
                "audio" -> "🎤 Голосовое сообщение"
                "video_note" -> "⭕ Видеосообщение"
                else -> "Новое сообщение"
            }
        }

        private fun decryptDmPreview(code: String, msgId: Long, encText: String): String? {
            return try {
                val raw = ApiClient.request(
                    "GET",
                    "/api/dm?code=" + URLEncoder.encode(code, "UTF-8"),
                    null, session.userKey, session.deviceFp,
                ) ?: return null
                val o = Json.obj(raw)
                val pk = o.optJSONObject("peer")?.let { Json.get(it, "public_key") } ?: ""
                if (pk.isEmpty()) return null
                var wire = encText
                val arr = o.optJSONArray("messages")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val m = arr.optJSONObject(i) ?: continue
                        if (m.optLong("id", 0L) == msgId) {
                            val t = Json.get(m, "text")
                            if (t.isNotEmpty()) wire = t
                            break
                        }
                    }
                }
                CryptoE2EE.decrypt(context.applicationContext, session.userKey, pk, wire)
            } catch (_: Exception) {
                null
            }
        }

        // ---------------------------------------------------------------- support

        private fun pollSupport() {
            val raw = ApiClient.request("GET", "/api/support/messages", null, session.userKey, session.deviceFp) ?: return
            val o = Json.obj(raw)
            if (!Json.bool(o, "ok")) return
            val isOwner = o.optBoolean("is_owner", false)
            val arr = o.optJSONArray("messages") ?: return
            val state = statePrefs()
            val baselineDone = state.getBoolean(KEY_SUPPORT_BASELINE, false)
            val key = if (isOwner) KEY_SUPPORT_OWNER_LAST else KEY_SUPPORT_USER_LAST
            val prev = state.getLong(key, 0L)
            var newestId = prev
            var newestText: String? = null
            var newestName = ""
            var newestCount = 0
            // Сообщения приходят в хронологическом порядке (у пользователя) либо
            // по убыванию ts (у создателя), поэтому ищем все новые входящие.
            for (i in 0 until arr.length()) {
                val m = arr.optJSONObject(i) ?: continue
                val id = m.optLong("id", 0L)
                if (id <= prev) continue
                val sender = Json.get(m, "sender").ifEmpty { "user" }
                val inbound = if (isOwner) sender != "support" else sender == "support"
                if (!inbound) {
                    if (id > newestId) newestId = id
                    continue
                }
                newestCount++
                if (id >= newestId) {
                    newestId = id
                    newestText = Json.get(m, "text")
                    newestName = Json.get(m, "display_name").ifEmpty { Json.get(m, "username") }
                }
            }
            if (!baselineDone) {
                // Запоминаем только реальный максимум id, чтобы не пропустить первое новое.
                var maxId = prev
                for (i in 0 until arr.length()) {
                    val m = arr.optJSONObject(i) ?: continue
                    val id = m.optLong("id", 0L)
                    if (id > maxId) maxId = id
                }
                state.edit().putLong(key, maxId).putBoolean(KEY_SUPPORT_BASELINE, true).apply()
                return
            }
            if (newestId > prev) {
                state.edit().putLong(key, newestId).apply()
                if (newestText != null) {
                    if (isOwner) {
                        if (PushRuntime.appInForeground && PushRuntime.activeChatCode == SUPPORT_CHAT_CODE) return
                        val who = newestName.ifEmpty { "Пользователь" }
                        val title = if (newestCount > 1) "Поддержка · $newestCount новых сообщений" else "Новое обращение в поддержку"
                        notifySupport(title, "$who: $newestText")
                    } else {
                        if (PushRuntime.appInForeground && PushRuntime.activeChatCode == SUPPORT_CHAT_CODE) return
                        notifySupport("Поддержка АльтСвязь", newestText)
                    }
                }
            }
        }

        // ----------------------------------------------------------------- dating

        private fun pollDating() {
            val raw = ApiClient.request("GET", "/api/dating/feed?gender=all", null, session.userKey, session.deviceFp) ?: return
            val o = Json.obj(raw)
            if (!Json.bool(o, "ok")) return
            val arr = o.optJSONArray("profiles") ?: return
            val state = statePrefs()
            val editor = state.edit()
            for (i in 0 until arr.length()) {
                val p = arr.optJSONObject(i) ?: continue
                val uk = Json.get(p, "user_key")
                if (uk.isEmpty()) continue
                val mutual = p.optBoolean("mutual", false) ||
                    p.optBoolean("is_mutual", false) ||
                    p.optBoolean("liked_me", false) ||
                    p.optBoolean("liked_you", false)
                if (!mutual) continue
                val key = KEY_DATING_PREFIX + uk
                if (state.getBoolean(key, false)) continue
                editor.putBoolean(key, true)
                val title = p.optString("display_name", "").ifEmpty { p.optString("username", "") }.ifEmpty { "Новая симпатия" }
                if (PushRuntime.appInForeground) continue
                notifyDating(title)
            }
            editor.apply()
        }

        // ---------------------------------------------------------- notifications

        private fun notifyDm(code: String, title: String, text: String) {
            if (!session.notificationsOn) return
            val loud = session.soundsOn && !session.focusMode && !session.isChatMuted(code)
            val channel = if (loud) CH_DM else CH_SILENT
            val notifId = NOTIF_DM_BASE + (code.hashCode() and 0x0FFF)
            val openIntent = openChatPendingIntent(context, notifId, code, title)
            val replyIntent = replyPendingIntent(context, notifId, code, title)
            val replyAction = NotificationCompat.Action.Builder(
                R.drawable.ic_stat_notify,
                "Ответить",
                replyIntent,
            )
                .addRemoteInput(
                    RemoteInput.Builder(KEY_REPLY_TEXT)
                        .setLabel("Сообщение для $title…")
                        .build()
                )
                .setAllowGeneratedReplies(true)
                .build()
            val builder = NotificationCompat.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_stat_notify)
                .setColor(0xFF1A6DFF.toInt())
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true)
                .setOngoing(false)
                .setAutoCancel(true)
                .setOnlyAlertOnce(false)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setContentIntent(openIntent)
                .addAction(replyAction)
                .addAction(0, "Открыть", openIntent)
                .setDefaults(if (loud) NotificationCompat.DEFAULT_ALL else 0)
            if (loud) builder.setVibrate(longArrayOf(0L, 250L, 150L, 250L))
            post(notifId, builder.build())
        }

        private fun notifySupport(title: String, text: String) {
            if (!session.notificationsOn) return
            val loud = session.soundsOn && !session.focusMode
            val channel = if (loud) CH_SUPPORT else CH_SILENT
            val notifId = NOTIF_SUPPORT_BASE
            val openIntent = openSupportPendingIntent(context, notifId)
            val builder = NotificationCompat.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_stat_notify)
                .setColor(0xFF1A6DFF.toInt())
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true)
                .setOngoing(false)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setContentIntent(openIntent)
                .addAction(0, "Открыть", openIntent)
                .setDefaults(if (loud) NotificationCompat.DEFAULT_ALL else 0)
            if (loud) builder.setVibrate(longArrayOf(0L, 250L, 150L, 250L))
            post(notifId, builder.build())
        }

        private fun notifyDating(name: String) {
            if (!session.notificationsOn) return
            val loud = session.soundsOn && !session.focusMode
            val channel = if (loud) CH_DATING else CH_SILENT
            val notifId = NOTIF_DATING_BASE + (name.hashCode() and 0x0FFF)
            val text = "Вы и $name симпатизируете друг другу. Напишите первым!"
            val openIntent = openDatingPendingIntent(context, notifId)
            val builder = NotificationCompat.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_stat_notify)
                .setColor(0xFFFF4D8D.toInt())
                .setContentTitle("Взаимная симпатия 💗")
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true)
                .setOngoing(false)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_SOCIAL)
                .setContentIntent(openIntent)
                .addAction(0, "Открыть", openIntent)
                .setDefaults(if (loud) NotificationCompat.DEFAULT_ALL else 0)
            if (loud) builder.setVibrate(longArrayOf(0L, 250L, 150L, 250L))
            post(notifId, builder.build())
        }

        private fun post(notifId: Int, notification: Notification) {
            try {
                if (Build.VERSION.SDK_INT >= 33 &&
                    context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) return
                NotificationManagerCompat.from(context).notify(notifId, notification)
            } catch (t: Throwable) {
                Log.e(TAG, "notify failed", t)
            }
        }
    }

    // ----------------------------------------------------------------- schedule

    /** Планировщик: точный будильник (15–30 сек) + периодический WorkManager. */
    object PushScheduler {

        private fun alarmPendingIntent(app: Context): PendingIntent {
            val intent = Intent(app, PushAlarmReceiver::class.java).apply { action = ACTION_POLL }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            return PendingIntent.getBroadcast(app, ALARM_REQUEST_CODE, intent, flags)
        }

        /** Планирует следующий точный опрос через POLL_ALARM_INTERVAL_MS. */
        fun scheduleNext(context: Context) {
            try {
                val app = context.applicationContext
                val session = Session(app)
                if (!session.pushEnabled || session.username.isEmpty() || session.sessionToken.isEmpty()) return
                val am = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
                val pi = alarmPendingIntent(app)
                val triggerAt = SystemClock.elapsedRealtime() + POLL_ALARM_INTERVAL_MS
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        if (am.canScheduleExactAlarms()) {
                            am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
                        } else {
                            am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
                        }
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
                    } else {
                        am.setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
                    }
                } catch (_: SecurityException) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
                    } else {
                        am.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
                    }
                }
            } catch (t: Throwable) {
                Log.e(TAG, "alarm schedule failed", t)
            }
        }

        /** Снимает запланированный будильник. */
        fun cancel(context: Context) {
            try {
                val app = context.applicationContext
                val am = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
                am.cancel(alarmPendingIntent(app))
            } catch (t: Throwable) {
                Log.e(TAG, "alarm cancel failed", t)
            }
        }

        /** Страховка: периодический WorkManager раз в 15 минут (минимум платформы). */
        fun enqueuePeriodicWork(context: Context) {
            try {
                val req = PeriodicWorkRequestBuilder<PushPollWorker>(15, TimeUnit.MINUTES).build()
                WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    req,
                )
            } catch (t: Throwable) {
                Log.e(TAG, "enqueue work failed", t)
            }
        }
    }
}

/**
 * Получатель будильника опроса: берёт PARTIAL_WAKE_LOCK, опрашивает API
 * и сразу планирует следующий будильник.
 */
class PushAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != AltSvyazPushService.ACTION_POLL) return
        val app = context.applicationContext
        val pending = goAsync()
        Thread {
            var wl: PowerManager.WakeLock? = null
            try {
                val pm = app.getSystemService(Context.POWER_SERVICE) as? PowerManager
                wl = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "altsvyaz:poll")?.apply {
                    setReferenceCounted(false)
                    acquire(30_000L)
                }
                AltSvyazPushService.pollOnce(app)
            } catch (t: Throwable) {
                Log.e("AltSvyazPush", "alarm poll failed", t)
            } finally {
                try { AltSvyazPushService.PushScheduler.scheduleNext(app) } catch (_: Exception) { }
                try { wl?.let { if (it.isHeld) it.release() } } catch (_: Exception) { }
                try { pending.finish() } catch (_: Exception) { }
            }
        }.start()
    }
}

/**
 * Общее состояние между уведомлениями, активностью и Compose-экраном.
 */
object PushRuntime {
    val openChat = MutableStateFlow<Pair<String, String>?>(null)
    val openSupport = MutableStateFlow(false)
    val openDating = MutableStateFlow(false)

    @Volatile
    var appInForeground: Boolean = false

    @Volatile
    var activeChatCode: String? = null

    fun requestOpenChat(code: String, title: String) {
        if (code.isEmpty()) return
        openChat.value = code to title.ifEmpty { "Чат" }
    }
}

/**
 * Обработка действий из push-уведомлений: быстрый ответ прямо из шторки.
 */
class PushActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != AltSvyazPushService.ACTION_REPLY) return
        val results = RemoteInput.getResultsFromIntent(intent) ?: return
        val reply = results.getCharSequence(AltSvyazPushService.KEY_REPLY_TEXT)?.toString()?.trim().orEmpty()
        val code = intent.getStringExtra(AltSvyazPushService.EXTRA_CHAT_CODE).orEmpty()
        val notifId = intent.getIntExtra(AltSvyazPushService.EXTRA_NOTIF_ID, 0)
        if (reply.isEmpty() || code.isEmpty()) return

        val pending = goAsync()
        Thread {
            val app = context.applicationContext
            try {
                val session = Session(app).also { it.ensureDeviceIdentity() }
                ApiClient.sessionTokenProvider = { session.sessionToken }
                var wireText = reply
                // Шифруем ответ E2EE, как в обычном чате (если у собеседника есть ключ).
                try {
                    val raw = ApiClient.request(
                        "GET",
                        "/api/dm?code=" + URLEncoder.encode(code, "UTF-8"),
                        null, session.userKey, session.deviceFp,
                    )
                    val o = Json.obj(raw)
                    val pk = o.optJSONObject("peer")?.let { Json.get(it, "public_key") } ?: ""
                    if (pk.isNotEmpty() && !CryptoE2EE.isE2ee(reply)) {
                        CryptoE2EE.encrypt(app, session.userKey, pk, reply)?.let { wireText = it }
                    }
                } catch (_: Exception) { }
                val body = JSONObject().put("code", code).put("text", wireText).toString()
                val respRaw = ApiClient.request("POST", "/api/dm", body, session.userKey, session.deviceFp)
                val ok = Json.bool(Json.obj(respRaw), "ok")
                try {
                    val nm = NotificationManagerCompat.from(app)
                    if (ok) {
                        nm.cancel(notifId)
                    } else {
                        // Не удалось отправить — обновляем уведомление подсказкой.
                        val title = intent.getStringExtra(AltSvyazPushService.EXTRA_CHAT_TITLE).orEmpty()
                        val failed = NotificationCompat.Builder(app, AltSvyazPushService.CH_SILENT)
                            .setSmallIcon(R.drawable.ic_stat_notify)
                            .setContentTitle(title.ifEmpty { "АльтСвязь" })
                            .setContentText("Не удалось отправить ответ — откройте чат")
                            .setOngoing(false)
                            .setAutoCancel(true)
                            .build()
                        nm.notify(notifId, failed)
                    }
                } catch (_: Exception) { }
            } catch (t: Throwable) {
                Log.e("AltSvyazPush", "reply failed", t)
            } finally {
                try { pending.finish() } catch (_: Exception) { }
            }
        }.start()
    }
}
