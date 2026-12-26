package ru.neurorodion.altsvyaz.data

import android.content.Context
import android.os.SystemClock
import java.io.File

/**
 * Защита запуска: восстановление после повреждённых локальных данных
 * (SharedPreferences / старых SQLite-баз / кэша) и перехват ошибок старта.
 *
 * В проекте нет Room/SQLite — настройки и сессия хранятся в SharedPreferences.
 * Методы ниже намеренно удаляют и legacy-базы из папки databases (на случай обновления
 * поверх очень старой версии с SQLite), чтобы повреждённый файл никогда не
 * подвешивал запуск.
 */
object StartupRecovery {
    private const val CRASH_PREFS = "altsvyaz_startup_crash"
    private const val KEY_MESSAGE = "message"
    private const val KEY_TIME = "time"
    private const val MAX_MESSAGE = 600

    @Volatile private var processStartMs: Long = SystemClock.elapsedRealtime()

    @Volatile
    var firstFrameDrawn: Boolean = false
        private set

    /** Вызывается один раз в Application.onCreate(). */
    fun beginProcessStart() {
        processStartMs = SystemClock.elapsedRealtime()
        firstFrameDrawn = false
    }

    /** Первый кадр Compose реально применён — приложение больше не «висит на белом». */
    fun markFirstFrameDrawn() {
        firstFrameDrawn = true
    }

    /** Прошло ли слишком много времени с момента старта без первого кадра. */
    fun isStartupStalled(timeoutMs: Long = 8000L): Boolean =
        !firstFrameDrawn && (SystemClock.elapsedRealtime() - processStartMs) > timeoutMs

    /** Сохраняет ошибку запуска, чтобы при следующем старте показать экран восстановления. */
    fun recordCrash(context: Context, t: Throwable) {
        try {
            val age = SystemClock.elapsedRealtime() - processStartMs
            // Фиксируем только ошибки старта: до первого кадра или в первые 15 секунд.
            if (firstFrameDrawn && age > 15000L) return
            val msg = (t.javaClass.simpleName + ": " + (t.message ?: "")).take(MAX_MESSAGE)
            context.applicationContext
                .getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_MESSAGE, msg)
                .putLong(KEY_TIME, System.currentTimeMillis())
                .commit()
        } catch (_: Throwable) { }
    }

    fun lastCrash(context: Context): String? = try {
        val sp = context.applicationContext.getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
        val msg = sp.getString(KEY_MESSAGE, "") ?: ""
        msg.ifBlank { null }
    } catch (_: Throwable) {
        null
    }

    fun clearCrash(context: Context) {
        try {
            context.applicationContext
                .getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_MESSAGE)
                .remove(KEY_TIME)
                .commit()
        } catch (_: Throwable) { }
    }

    /** Устанавливает обработчик необработанных исключений главного потока на время старта. */
    fun installCrashHandler(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                if (thread === android.os.Looper.getMainLooper().thread) {
                    recordCrash(appContext, throwable)
                }
            } catch (_: Throwable) { }
            try {
                previous?.uncaughtException(thread, throwable)
            } catch (_: Throwable) {
                try { android.os.Process.killProcess(android.os.Process.myPid()) } catch (_: Throwable) { }
            }
        }
    }

    /**
     * Лечит повреждённые XML-файлы SharedPreferences ДО первого обращения к ним
     * (битый XML иначе может ронять getSharedPreferences / возвращать мусор).
     */
    fun sanitizeSharedPreferences(context: Context) {
        try {
            val dir = File(context.applicationInfo.dataDir, "shared_prefs")
            val files = dir.listFiles() ?: return
            for (f in files) {
                if (!f.isFile || !f.name.endsWith(".xml")) continue
                try {
                    javax.xml.parsers.DocumentBuilderFactory.newInstance()
                        .newDocumentBuilder()
                        .parse(f)
                } catch (_: Throwable) {
                    // Повреждённый XML — удаляем, SharedPreferences пересоздадутся с дефолтами.
                    try { f.delete() } catch (_: Throwable) { }
                }
            }
        } catch (_: Throwable) { }

        // Несовместимые типы значений в основной сессии — сбрасываем только её.
        try {
            val sp = context.applicationContext.getSharedPreferences("altsvyaz_prefs", Context.MODE_PRIVATE)
            sp.all.keys.forEach { key ->
                val v = sp.all[key]
                if (v != null && v !is String && v !is Boolean && v !is Int && v !is Long && v !is Float && v !is Set<*>) {
                    throw IllegalStateException("bad pref type")
                }
            }
        } catch (_: Throwable) {
            try {
                context.applicationContext
                    .getSharedPreferences("altsvyaz_prefs", Context.MODE_PRIVATE)
                    .edit().clear().commit()
            } catch (_: Throwable) { }
            try {
                context.applicationContext
                    .getSharedPreferences("altsvyaz_chat_appearance", Context.MODE_PRIVATE)
                    .edit().clear().commit()
            } catch (_: Throwable) { }
        }
    }

    /**
     * Полный сброс локального кэша и повреждённых локальных данных:
     * SharedPreferences, DataStore, кэш-папки, cacheDir/codeCacheDir и legacy-базы SQLite.
     * Вызывается только по явной кнопке «Сбросить кэш» на экране ошибки запуска.
     */
    fun resetLocalStorage(context: Context) {
        val app = context.applicationContext

        // 1) SharedPreferences: сначала через API (чистит и in-memory кэш), потом файлы.
        try {
            val dir = File(app.applicationInfo.dataDir, "shared_prefs")
            dir.listFiles()?.forEach { f ->
                if (f.isFile && f.name.endsWith(".xml")) {
                    val name = f.name.removeSuffix(".xml")
                    try {
                        app.getSharedPreferences(name, Context.MODE_PRIVATE)
                            .edit().clear().commit()
                    } catch (_: Throwable) { }
                    try { f.delete() } catch (_: Throwable) { }
                }
            }
        } catch (_: Throwable) { }

        // 2) Legacy SQLite/Room базы (на случай старой версии с БД).
        try { app.databaseList().forEach { name -> try { app.deleteDatabase(name) } catch (_: Throwable) { } } } catch (_: Throwable) { }
        try {
            val dbDir = File(app.applicationInfo.dataDir, "databases")
            dbDir.listFiles()?.forEach { it.deleteRecursively() }
        } catch (_: Throwable) { }

        // 3) DataStore.
        try {
            File(app.filesDir, "datastore").listFiles()?.forEach { it.deleteRecursively() }
        } catch (_: Throwable) { }

        // 4) Кэш.
        try { app.cacheDir.listFiles()?.forEach { it.deleteRecursively() } } catch (_: Throwable) { }
        try { app.codeCacheDir.listFiles()?.forEach { it.deleteRecursively() } } catch (_: Throwable) { }
        try { app.externalCacheDir?.listFiles()?.forEach { it.deleteRecursively() } } catch (_: Throwable) { }
    }
}
