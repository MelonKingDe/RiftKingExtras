package de.melonclient.companion

import android.content.Context

/** One round: checks every tracked player and collection, stores the results and notifies about changes. */
object Poller {
    private val lock = Any()

    fun runOnce(ctx: Context) = synchronized(lock) {
        val store = Store(ctx)
        val now = System.currentTimeMillis()
        var problem = ""

        // ---- results from MelonClient on the PC (posted at least every 5 minutes while the game runs)
        val pc = if (store.syncWithPc) Sync.fromPc(store.apiKey)?.takeIf { now - it.optLong("t") < 7 * 60_000L } else null
        val pcPlayers = pc?.optJSONObject("players")
        var apiCalls = 0
        val checked = org.json.JSONObject()

        // ---- players
        val players = store.players
        for (p in players) {
            try {
                val fromPc = pcPlayers?.optJSONObject(p.name.lowercase())
                val online: Boolean
                val where: String
                if (fromPc != null) {
                    online = fromPc.optBoolean("online"); where = if (online) fromPc.optString("where") else ""
                } else {
                    if (p.uuid.isEmpty()) {
                        p.uuid = store.uuidFor(p.name).ifEmpty { Api.uuidOf(p.name) }
                        store.rememberUuid(p.name, p.uuid)
                    }
                    val r = Api.status(p.uuid, store.apiKey)
                    online = r.first; where = r.second
                    apiCalls++
                    checked.put(p.name.lowercase(), org.json.JSONObject().put("online", online).put("where", where).put("checked", now))
                }
                val changed = p.online != online || p.where != where
                if (p.known && changed) {
                    p.sinceMs = now
                    when {
                        online && !p.online -> if (store.notifyOnline) Notifier.player(ctx, p.name, "${p.name} is online", where)
                        !online && p.online -> if (store.notifyOffline) Notifier.player(ctx, p.name, "${p.name} went offline", "Last seen: ${p.where}")
                        online -> if (store.notifyMove) Notifier.player(ctx, p.name, "${p.name} moved", "Now in $where")
                    }
                }
                p.known = true
                p.online = online
                p.where = where
                p.error = ""
            } catch (e: Exception) {
                p.error = e.message ?: e.javaClass.simpleName
                if (e is ApiException && (e.message ?: "").contains("key", true)) problem = e.message ?: ""
            }
            p.checkedMs = now
        }
        // save without losing players that were added or removed meanwhile
        val current = store.players
        store.players = current.map { c -> players.firstOrNull { it.name.equals(c.name, true) } ?: c }.toMutableList()

        // ---- collections (you and an optional rival)
        val cols = store.collections
        val me = store.myName
        for (c in cols) {
            try {
                if (c.board.isEmpty()) {
                    val b = Api.findCollection(c.query)
                    c.board = b.id
                    c.title = b.title.ifEmpty { c.query }
                }
                if (me.isNotEmpty()) {
                    val uuid = store.uuidFor(me).ifEmpty { Api.uuidOf(me).also { store.rememberUuid(me, it) } }
                    val (rank, amount) = Api.rank(c.board, uuid)
                    c.myRank = rank; c.myAmount = amount
                    if (amount >= 0) store.addPoint(c.board, me, now, amount)
                }
                if (c.rival.isNotEmpty()) {
                    val uuid = store.uuidFor(c.rival).ifEmpty { Api.uuidOf(c.rival).also { store.rememberUuid(c.rival, it) } }
                    val (rank, amount) = Api.rank(c.board, uuid)
                    c.rivalRank = rank; c.rivalAmount = amount
                    if (amount >= 0) store.addPoint(c.board, c.rival, now, amount)
                }
                c.error = ""
            } catch (e: Exception) {
                c.error = e.message ?: e.javaClass.simpleName
            }
        }
        val currentCols = store.collections
        store.collections = currentCols.map { c -> cols.firstOrNull { it.query.equals(c.query, true) } ?: c }.toMutableList()

        // ---- own play time (login streak): while the game runs, MelonClient says so; no API call needed
        val pcSelf = pc?.optJSONObject("self")
        if (pcSelf != null && pcSelf.optBoolean("online") && pcSelf.optLong("since") > 0) {
            Playtime.record(store, now, true, pcSelf.optLong("since"), 0)
            store.selfOnline = true
            store.selfWhere = pcSelf.optString("where")
            store.selfError = ""
        } else if (store.myName.isNotEmpty() && store.apiKey.isNotEmpty()) {
            try {
                val me = store.myName
                val uuid = store.uuidFor(me).ifEmpty { Api.uuidOf(me).also { store.rememberUuid(me, it) } }
                val (online, where) = Api.status(uuid, store.apiKey)
                val (login, logout) = Api.loginTimes(uuid, store.apiKey)
                Playtime.record(store, now, online, login, logout)
                store.selfOnline = online
                store.selfWhere = where
                store.selfError = ""
                // evening reminder when the streak would break today
                val st = Playtime.streak(store, now)
                val hour = java.util.Calendar.getInstance().apply { timeInMillis = now }.get(java.util.Calendar.HOUR_OF_DAY)
                val today = Playtime.dayKey(now)
                if (store.notifyStreak && hour >= 20 && !st.playedToday && st.current > 0 && store.lastReminderDay != today) {
                    store.lastReminderDay = today
                    Notifier.player(ctx, "streak", "Your ${st.current} day streak ends today",
                        "Join Hypixel before midnight to keep it")
                }
            } catch (e: Exception) {
                store.selfError = e.message ?: e.javaClass.simpleName
            }
        }

        // ---- tell MelonClient on the PC what was checked here
        if (store.syncWithPc && checked.length() > 0) {
            Sync.publish(store.apiKey, org.json.JSONObject().put("src", "app").put("t", now).put("players", checked))
        }
        store.lastSync = if (pc != null) "Using MelonClient's checks from the PC ($apiCalls own API calls)" else ""

        store.lastProblem = problem
        store.lastRunMs = now
    }
}
