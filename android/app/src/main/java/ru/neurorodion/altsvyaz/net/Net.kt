package ru.neurorodion.altsvyaz.net

import android.util.Log

typealias Callback = (org.json.JSONObject?, Boolean) -> Unit

/** Runs a GET request on a background thread and delivers the parsed response on the main thread. */
fun netGet(
    endpoint: String,
    session: ru.neurorodion.altsvyaz.data.Session,
    cb: Callback,
    ownerKey: String? = null,
) {
    val (uk, fp) = session.userKey to session.deviceFp
    Thread {
        val raw = ApiClient.request("GET", endpoint, null, uk, fp, ownerKey)
        val o = Json.obj(raw)
        val ok = Json.bool(o, "ok")
        runOnMain { cb(o, ok) }
    }.start()
}

fun netPost(
    endpoint: String,
    body: String,
    session: ru.neurorodion.altsvyaz.data.Session,
    cb: Callback,
    ownerKey: String? = null,
) {
    val (uk, fp) = session.userKey to session.deviceFp
    Thread {
        val raw = ApiClient.request("POST", endpoint, body, uk, fp, ownerKey)
        val o = Json.obj(raw)
        val ok = Json.bool(o, "ok")
        runOnMain { cb(o, ok) }
    }.start()
}

fun runOnMain(r: () -> Unit) {
    val runnable = Runnable {
        try { r() } catch (t: Throwable) { Log.e("AltSvyaz.Net", "callback error", t) }
    }
    try {
        android.os.Handler(android.os.Looper.getMainLooper()).post(runnable)
    } catch (t: Throwable) {
        try { r() } catch (_: Throwable) { }
    }
}
