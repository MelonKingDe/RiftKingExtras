package de.melonclient.companion

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** A collection the user follows: what was typed, the Elite leaderboard it maps to, and an optional rival. */
data class CollectionCfg(
    var query: String,
    var board: String = "",
    var title: String = "",
    var rival: String = "",
    var myRank: Long = -1,
    var myAmount: Double = -1.0,
    var rivalRank: Long = -1,
    var rivalAmount: Double = -1.0,
    var error: String = ""
) {
    fun toJson(): JSONObject = JSONObject()
        .put("query", query).put("board", board).put("title", title).put("rival", rival)
        .put("myRank", myRank).put("myAmount", myAmount).put("rivalRank", rivalRank).put("rivalAmount", rivalAmount)
        .put("error", error)

    companion object {
        fun from(o: JSONObject) = CollectionCfg(
            o.optString("query"), o.optString("board"), o.optString("title"), o.optString("rival"),
            o.optLong("myRank", -1), o.optDouble("myAmount", -1.0), o.optLong("rivalRank", -1),
            o.optDouble("rivalAmount", -1.0), o.optString("error")
        )
    }
}

/** What is known about one tracked player. */
data class PlayerState(
    var name: String,
    var uuid: String = "",
    var known: Boolean = false,   // false until the first successful check
    var online: Boolean = false,
    var where: String = "",
    var sinceMs: Long = 0,        // when online/offline or the place last changed (0 = not known)
    var checkedMs: Long = 0,
    var error: String = ""
) {
    fun toJson(): JSONObject = JSONObject()
        .put("name", name).put("uuid", uuid).put("known", known).put("online", online).put("where", where)
        .put("sinceMs", sinceMs).put("checkedMs", checkedMs).put("error", error)

    companion object {
        fun from(o: JSONObject) = PlayerState(
            o.optString("name"), o.optString("uuid"), o.optBoolean("known"), o.optBoolean("online"),
            o.optString("where"), o.optLong("sinceMs"), o.optLong("checkedMs"), o.optString("error")
        )
    }
}

/** Settings and state in SharedPreferences, collection history in a JSON file. */
class Store(private val ctx: Context) {
    private val p = ctx.getSharedPreferences("melon", Context.MODE_PRIVATE)

    var apiKey: String
        get() = p.getString("apiKey", "") ?: ""
        set(v) = p.edit().putString("apiKey", v.trim()).apply()
    var myName: String
        get() = p.getString("myName", "") ?: ""
        set(v) = p.edit().putString("myName", v.trim()).apply()
    var intervalMin: Int
        get() = p.getInt("intervalMin", 15)
        set(v) = p.edit().putInt("intervalMin", v).apply()
    var notifyOnline: Boolean
        get() = p.getBoolean("notifyOnline", true)
        set(v) = p.edit().putBoolean("notifyOnline", v).apply()
    var notifyOffline: Boolean
        get() = p.getBoolean("notifyOffline", true)
        set(v) = p.edit().putBoolean("notifyOffline", v).apply()
    var notifyMove: Boolean
        get() = p.getBoolean("notifyMove", true)
        set(v) = p.edit().putBoolean("notifyMove", v).apply()
    var notifyStreak: Boolean
        get() = p.getBoolean("notifyStreak", true)
        set(v) = p.edit().putBoolean("notifyStreak", v).apply()
    var lastReminderDay: String
        get() = p.getString("lastReminderDay", "") ?: ""
        set(v) = p.edit().putString("lastReminderDay", v).apply()
    var syncWithPc: Boolean
        get() = p.getBoolean("syncWithPc", true)
        set(v) = p.edit().putBoolean("syncWithPc", v).apply()
    var lastSync: String
        get() = p.getString("lastSync", "") ?: ""
        set(v) = p.edit().putString("lastSync", v).apply()
    var lastRunMs: Long
        get() = p.getLong("lastRunMs", 0)
        set(v) = p.edit().putLong("lastRunMs", v).apply()
    var lastProblem: String
        get() = p.getString("lastProblem", "") ?: ""
        set(v) = p.edit().putString("lastProblem", v).apply()
    var graphRange: Int
        get() = p.getInt("graphRange", 1)
        set(v) = p.edit().putInt("graphRange", v).apply()

    var players: MutableList<PlayerState>
        get() {
            val a = JSONArray(p.getString("players", "[]"))
            return MutableList(a.length()) { PlayerState.from(a.getJSONObject(it)) }
        }
        set(v) = p.edit().putString("players", JSONArray().apply { v.forEach { put(it.toJson()) } }.toString()).apply()

    var collections: MutableList<CollectionCfg>
        get() {
            val a = JSONArray(p.getString("collections", "[]"))
            return MutableList(a.length()) { CollectionCfg.from(a.getJSONObject(it)) }
        }
        set(v) = p.edit().putString("collections", JSONArray().apply { v.forEach { put(it.toJson()) } }.toString()).apply()

    fun uuidFor(name: String): String = p.getString("uuid_" + name.lowercase(), "") ?: ""
    fun rememberUuid(name: String, uuid: String) = p.edit().putString("uuid_" + name.lowercase(), uuid).apply()

    // ---------------------------------------------------------------- own play time: sessions [start, end, open]
    var sessions: MutableList<LongArray>
        get() {
            val a = JSONArray(p.getString("sessions", "[]"))
            return MutableList(a.length()) { i -> a.getJSONArray(i).let { longArrayOf(it.getLong(0), it.getLong(1), it.optLong(2, 0)) } }
        }
        set(v) = p.edit().putString("sessions", JSONArray().apply { v.forEach { put(JSONArray().put(it[0]).put(it[1]).put(it[2])) } }.toString()).apply()

    /** Minutes counted from checks while online (only used when Hypixel hides the login times). */
    var sampled: JSONObject
        get() = JSONObject(p.getString("sampled", "{}") ?: "{}")
        set(v) = p.edit().putString("sampled", v.toString()).apply()
    var lastSelfCheckMs: Long
        get() = p.getLong("lastSelfCheckMs", 0)
        set(v) = p.edit().putLong("lastSelfCheckMs", v).apply()
    var selfOnline: Boolean
        get() = p.getBoolean("selfOnline", false)
        set(v) = p.edit().putBoolean("selfOnline", v).apply()
    var selfWhere: String
        get() = p.getString("selfWhere", "") ?: ""
        set(v) = p.edit().putString("selfWhere", v).apply()
    var selfError: String
        get() = p.getString("selfError", "") ?: ""
        set(v) = p.edit().putString("selfError", v).apply()
    var firstSelfCheckMs: Long
        get() = p.getLong("firstSelfCheckMs", 0)
        set(v) = p.edit().putLong("firstSelfCheckMs", v).apply()

    // ---------------------------------------------------------------- history: "board|player" -> [[time, amount], ...]
    private val historyFile = File(ctx.filesDir, "history.json")

    @Synchronized
    fun history(): JSONObject = try {
        if (historyFile.exists()) JSONObject(historyFile.readText()) else JSONObject()
    } catch (e: Exception) {
        JSONObject()
    }

    @Synchronized
    fun addPoint(board: String, player: String, timeMs: Long, amount: Double) {
        val h = history()
        val key = board + "|" + player.lowercase()
        val arr = h.optJSONArray(key) ?: JSONArray()
        // same amount as the last two points: only move the last point forward (keeps the file small)
        val n = arr.length()
        if (n >= 2 && arr.getJSONArray(n - 1).getDouble(1) == amount && arr.getJSONArray(n - 2).getDouble(1) == amount) {
            arr.getJSONArray(n - 1).put(0, timeMs)
        } else {
            arr.put(JSONArray().put(timeMs).put(amount))
        }
        // keep 60 days
        val cut = timeMs - 60L * 24 * 3600 * 1000
        val kept = JSONArray()
        for (i in 0 until arr.length()) if (arr.getJSONArray(i).getLong(0) >= cut) kept.put(arr.getJSONArray(i))
        h.put(key, kept)
        historyFile.writeText(h.toString())
    }

    fun points(board: String, player: String): List<Pair<Long, Double>> {
        val arr = history().optJSONArray(board + "|" + player.lowercase()) ?: return emptyList()
        return List(arr.length()) { arr.getJSONArray(it).let { p -> p.getLong(0) to p.getDouble(1) } }
    }
}
