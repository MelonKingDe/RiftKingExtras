package de.melonclient.companion

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Shares Hypixel checks with MelonClient on the PC: both post their results to a private ntfy.sh topic whose name is
 * a hash of the Hypixel API key (the key itself is never sent). Fresh results from the PC are used instead of
 * asking Hypixel again.
 */
object Sync {
    fun topic(key: String): String {
        val h = MessageDigest.getInstance("SHA-256").digest(("melonclient-sync:" + key.trim()).toByteArray(Charsets.UTF_8))
        return "melon-" + h.take(16).joinToString("") { "%02x".format(it) }
    }

    /** The newest message posted by the PC (src "pc") within the last 20 minutes, or null. */
    fun fromPc(key: String): JSONObject? {
        if (key.isBlank()) return null
        return try {
            val c = URL("https://ntfy.sh/" + topic(key) + "/json?poll=1&since=20m").openConnection() as HttpURLConnection
            c.connectTimeout = 8000; c.readTimeout = 10000
            val body = try { c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
            var best: JSONObject? = null
            for (line in body.lines()) {
                if (line.isBlank()) continue
                val ev = JSONObject(line)
                if (ev.optString("event") != "message") continue
                val m = try { JSONObject(ev.optString("message")) } catch (_: Exception) { continue }
                if (m.optString("src") != "pc") continue
                if (best == null || m.optLong("t") > best.optLong("t")) best = m
            }
            best
        } catch (_: Exception) {
            null
        }
    }

    fun publish(key: String, msg: JSONObject) {
        if (key.isBlank()) return
        try {
            val c = URL("https://ntfy.sh/" + topic(key)).openConnection() as HttpURLConnection
            c.connectTimeout = 8000; c.readTimeout = 10000
            c.requestMethod = "POST"; c.doOutput = true
            c.outputStream.use { it.write(msg.toString().toByteArray(Charsets.UTF_8)) }
            c.responseCode
            c.disconnect()
        } catch (_: Exception) {
        }
    }
}
