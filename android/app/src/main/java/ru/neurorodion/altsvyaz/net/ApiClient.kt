package ru.neurorodion.altsvyaz.net

import android.util.Log
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

/** HTTP client with timeouts, used from background threads. */
object ApiClient {
    private const val TIMEOUT = 20000

    /** Провайдер текущего session_token (устанавливается репозиторием). */
    @Volatile
    var sessionTokenProvider: () -> String = { "" }

    private fun deviceModel(): String {
        return try {
            (android.os.Build.MANUFACTURER.orEmpty().trim() + " " + android.os.Build.MODEL.orEmpty().trim()).trim()
        } catch (_: Exception) { "" }
    }

    private fun deviceOs(): String {
        return try { "Android " + android.os.Build.VERSION.RELEASE } catch (_: Exception) { "Android" }
    }

    fun request(
        method: String,
        endpoint: String,
        jsonBody: String?,
        userKey: String,
        deviceFp: String,
        ownerKey: String? = null,
        timeoutMs: Int = TIMEOUT,
        bearerAuth: Boolean = false,
    ): String? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(Config.API_BASE + endpoint)
            val timeout = timeoutMs.coerceAtLeast(1000)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = timeout
                readTimeout = timeout
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("X-User-Key", userKey.ifEmpty { "guest" })
                setRequestProperty("X-Device-FP", deviceFp)
                setRequestProperty("X-App-Mode", if (Config.RUSTORE_BUILD) "rustore" else "site")
                val st = try { sessionTokenProvider() } catch (_: Exception) { "" }
                if (st.isNotEmpty()) {
                    setRequestProperty("X-Session-Token", st)
                    if (bearerAuth) setRequestProperty("Authorization", "Bearer $st")
                }
                val dm = deviceModel()
                if (dm.isNotEmpty()) setRequestProperty("X-Device-Model", dm)
                setRequestProperty("X-Device-OS", deviceOs())
                if (!ownerKey.isNullOrEmpty()) setRequestProperty("X-Owner-Key", ownerKey)
            }
            if (jsonBody != null) {
                conn.doOutput = true
                OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { w ->
                    w.write(jsonBody)
                }
            }
            val code = conn.responseCode
            val inputStream: InputStream? = if (code in 200..299) conn.inputStream else conn.errorStream
            if (inputStream == null) "{\"ok\":false,\"error\":\"http $code\"}" else {
                val sb = StringBuilder()
                BufferedReader(InputStreamReader(inputStream, StandardCharsets.UTF_8)).use { r ->
                    var line = r.readLine()
                    while (line != null) { sb.append(line); line = r.readLine() }
                }
                sb.toString()
            }
        } catch (e: Exception) {
            Log.e("AltSvyaz.Api", "request error", e)
            null
        } finally {
            conn?.disconnect()
        }
    }
}
