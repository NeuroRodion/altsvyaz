package ru.neurorodion.altsvyaz.push

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.Worker
import androidx.work.WorkerParameters

/**
 * Автозапуск фоновой доставки уведомлений после перезагрузки телефона,
 * обновления APK и быстрой перезагрузки (Xiaomi/Honor/Huawei/Samsung).
 * ForegroundService больше не используется — только точный будильник
 * AlarmManager и страховочный периодический WorkManager.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in BOOT_ACTIONS) return
        Log.i(TAG, "boot action: $action")
        try { AltSvyazPushService.ensureChannels(context) } catch (_: Exception) { }
        try { AltSvyazPushService.ensureRunning(context) } catch (t: Throwable) { Log.e(TAG, "boot start failed", t) }
        try { scheduleWatchdog(context) } catch (_: Exception) { }
    }

    companion object {
        private const val TAG = "AltSvyazPushBoot"

        private val BOOT_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            "com.htc.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_MY_PACKAGE_REPLACED,
        )

        /**
         * Планирует цепочку точных будильников (каждые ~20 секунд) и
         * страховочный периодический WorkManager (раз в 15 минут).
         * Имя сохранено для совместимости с вызовами из UI.
         */
        fun scheduleWatchdog(context: Context) {
            try {
                AltSvyazPushService.PushScheduler.scheduleNext(context)
                AltSvyazPushService.PushScheduler.enqueuePeriodicWork(context)
            } catch (t: Throwable) {
                Log.e(TAG, "watchdog schedule failed", t)
            }
        }
    }
}

/**
 * Страховочный воркер WorkManager: раз в 15 минут опрашивает API и
 * восстанавливает цепочку точных будильников, если система её сбросила.
 * Постоянных уведомлений не создаёт.
 */
class PushPollWorker(
    appContext: Context,
    params: WorkerParameters,
) : Worker(appContext, params) {
    override fun doWork(): Result {
        return try {
            AltSvyazPushService.pollOnce(applicationContext)
            AltSvyazPushService.PushScheduler.scheduleNext(applicationContext)
            Result.success()
        } catch (t: Throwable) {
            Log.e("AltSvyazPush", "worker poll failed", t)
            Result.retry()
        }
    }
}
