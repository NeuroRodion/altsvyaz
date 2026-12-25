package ru.neurorodion.altsvyaz.net

import org.json.JSONObject

/** Minimal JSON helpers over android.util.JSON. */
object Json {
    fun obj(raw: String?): JSONObject = try {
        if (raw.isNullOrEmpty()) JSONObject() else JSONObject(raw)
    } catch (e: Exception) { JSONObject() }

    fun get(o: JSONObject?, key: String): String = o?.optString(key, "") ?: ""

    fun bool(o: JSONObject?, key: String): Boolean = o?.optBoolean(key, false) ?: false

    fun body(vararg kv: String): String {
        val o = JSONObject()
        var i = 0
        while (i + 1 < kv.size) {
            try { o.put(kv[i], kv[i + 1]) } catch (e: Exception) { }
            i += 2
        }
        return o.toString()
    }
}
