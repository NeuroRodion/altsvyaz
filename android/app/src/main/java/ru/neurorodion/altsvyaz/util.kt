package ru.neurorodion.altsvyaz

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.BatteryManager
import android.os.PowerManager

object DeviceUtils {
    /** Точный список @username создателя (без ложных совпадений вроде rods_2026). */
    private val CREATOR_USERNAMES = setOf(
        "rod_2026", "rodska_2026", "rodion_dev", "rod_2027", "rod_2025", "rids_2026",
    )

    /** Создатель приложения «АльтСвязь»: строго по @username или точному имени. */
    fun isCreator(username: String, displayName: String = ""): Boolean {
        val u = username.trim().lowercase()
        if (u in CREATOR_USERNAMES) return true
        val d = displayName.trim().lowercase()
        return d == "родион" || d == "родя" || d == "rodion" || d == "rod"
    }

    fun batteryPct(context: Context): Int {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return -1
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        } else {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level < 0 || scale <= 0) -1 else (level * 100 / scale)
        }.coerceIn(0, 100).takeIf { it >= 0 } ?: -1
    }

    fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}

/**
 * Скриншоты и запись экрана в АльтСвязь не запрещаются: FLAG_SECURE никогда не
 * устанавливается (функция оставлена для совместимости и всегда снимает флаг).
 */
@Suppress("UNUSED_PARAMETER")
fun applyScreenProtection(context: Context, enabled: Boolean) {
    var ctx: Context? = context
    while (ctx != null && ctx !is android.app.Activity) {
        ctx = (ctx as? android.content.ContextWrapper)?.baseContext
    }
    val activity = ctx as? android.app.Activity ?: return
    try {
        activity.window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
    } catch (_: Exception) { }
}
