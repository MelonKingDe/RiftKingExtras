package de.melonclient.companion

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

class ApiException(msg: String) : Exception(msg)

/** Hypixel (status, needs the user's key), Mojang (name -> UUID) and Elite (collection leaderboards, no key). */
object Api {
    private const val ELITE = "https://api.eliteskyblock.com"

    private fun get(url: String, headers: Map<String, String> = emptyMap()): Pair<Int, String> {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10000
        c.readTimeout = 15000
        c.setRequestProperty("Accept", "application/json")
        c.setRequestProperty("User-Agent", "MelonClient-Companion/1.0 (Android)")
        headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
        return try {
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            code to (stream?.bufferedReader()?.use { it.readText() } ?: "")
        } finally {
            c.disconnect()
        }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    private fun elite(path: String): JSONObject {
        val (code, body) = get(ELITE + path)
        if (code == 404) throw ApiException("not found on Elite")
        if (code !in 200..299) throw ApiException("Elite: HTTP $code")
        return JSONObject(body)
    }

    /** Minecraft name -> undashed UUID (Mojang, Elite as fallback). */
    fun uuidOf(name: String): String {
        try {
            val (code, body) = get("https://api.mojang.com/users/profiles/minecraft/" + enc(name))
            if (code == 200) return JSONObject(body).getString("id")
        } catch (_: Exception) {
        }
        return elite("/account/" + enc(name)).getString("id").replace("-", "")
    }

    /** Online state and place of a player, via the Hypixel API with the user's key. */
    fun status(uuid: String, key: String): Pair<Boolean, String> {
        if (key.isBlank()) throw ApiException("No Hypixel API key set")
        val (code, body) = get("https://api.hypixel.net/v2/status?uuid=$uuid", mapOf("API-Key" to key))
        when (code) {
            403 -> throw ApiException("Hypixel API key is invalid or expired")
            429 -> throw ApiException("Too many requests, trying again later")
            200 -> {}
            else -> throw ApiException("Hypixel: HTTP $code")
        }
        val session = JSONObject(body).optJSONObject("session") ?: return false to ""
        val online = session.optBoolean("online", false)
        if (!online) return false to ""
        return true to Places.describe(session.optString("gameType"), session.optString("mode"), session.optString("map"))
    }

    /** lastLogin and lastLogout of a player (0 when hidden by his Hypixel API settings). */
    fun loginTimes(uuid: String, key: String): Pair<Long, Long> {
        if (key.isBlank()) throw ApiException("No Hypixel API key set")
        val (code, body) = get("https://api.hypixel.net/v2/player?uuid=$uuid", mapOf("API-Key" to key))
        if (code == 403) throw ApiException("Hypixel API key is invalid or expired")
        if (code != 200) throw ApiException("Hypixel: HTTP $code")
        val p = JSONObject(body).optJSONObject("player") ?: return 0L to 0L
        return p.optLong("lastLogin", 0L) to p.optLong("lastLogout", 0L)
    }

    // ---------------------------------------------------------------- Elite collection leaderboards

    data class Board(val id: String, val title: String, val collection: String, val itemId: String, val short: String,
                     val interval: String, val bestiary: Boolean)

    private var boards: List<Board> = emptyList()
    private var boardsTime = 0L

    @Synchronized
    fun boards(): List<Board> {
        if (boards.isNotEmpty() && System.currentTimeMillis() - boardsTime < 3_600_000L) return boards
        val all = elite("/leaderboards").getJSONObject("leaderboards")
        val out = ArrayList<Board>()
        for (k in all.keys()) {
            val o = all.getJSONObject(k)
            out.add(Board(k, o.optString("title"), o.optString("collection"), o.optString("itemId"), o.optString("short"),
                o.optString("intervalType"), o.has("bestiary") && !o.isNull("bestiary")))
        }
        boards = out
        boardsTime = System.currentTimeMillis()
        return out
    }

    private fun norm(s: String) = s.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "")

    /** The best matching collection leaderboard for a typed name like "timite" or "nether wart". */
    fun findCollection(query: String): Board {
        val q = norm(query)
        if (q.isEmpty()) throw ApiException("No collection name")
        var best: Board? = null
        var bestScore = 0
        for (b in boards()) {
            if (b.bestiary) continue
            var score = 0
            for (f in listOf(b.collection, b.itemId, b.short, b.title, b.id)) {
                val n = norm(f)
                if (n.isEmpty()) continue
                score = maxOf(score, when {
                    n == q -> 100
                    n == q + "collection" || n == "rift$q" -> 90
                    n.endsWith(q) || n.startsWith(q) -> 40
                    n.contains(q) -> 20
                    else -> 0
                })
            }
            if (score == 0) continue
            if (b.collection.isNotEmpty()) score += 10
            if (b.interval.isEmpty() || b.interval.equals("Current", true)) score += 5
            if (score > bestScore) { bestScore = score; best = b }
        }
        return best ?: throw ApiException("No collection called '$query' on Elite")
    }

    /** Rank and amount of a player (selected profile) on a leaderboard. */
    fun rank(board: String, uuid: String): Pair<Long, Double> {
        val profile = elite("/profile/$uuid/selected").getString("profileId")
        val pos = elite("/leaderboard/rank/" + enc(board) + "/" + uuid + "/" + profile)
        return pos.optLong("rank", -1) to pos.optDouble("amount", -1.0)
    }
}
