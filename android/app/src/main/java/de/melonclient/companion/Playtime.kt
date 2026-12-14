package de.melonclient.companion

import java.util.Calendar

/**
 * Own play time on Hypixel: real sessions from lastLogin/lastLogout (Hypixel API), or, when Hypixel hides those,
 * the time between checks while online. Per day minutes, current and longest login streak.
 */
object Playtime {
    private const val DAY = 86_400_000L

    fun record(store: Store, now: Long, online: Boolean, login: Long, logout: Long) {
        if (store.firstSelfCheckMs == 0L) store.firstSelfCheckMs = now
        val last = store.lastSelfCheckMs
        store.lastSelfCheckMs = now
        if (login > 0) {
            val list = store.sessions
            val i = list.indexOfFirst { kotlin.math.abs(it[0] - login) < 300_000 }
            val s = when {
                online -> longArrayOf(login, now, 1)                                   // running session
                logout >= login -> longArrayOf(login, logout, 0)                       // finished session
                else -> null
            }
            if (s != null) {
                if (i >= 0) list[i] = s else list.add(s)
                // an older session that was still marked running ended when the new one started at the latest
                for (k in list.indices) if (list[k][2] == 1L && list[k][0] < login) list[k] = longArrayOf(list[k][0], minOf(list[k][1], login), 0)
                list.sortBy { it[0] }
                val cut = now - 400 * DAY
                store.sessions = list.filter { it[1] >= cut }.toMutableList()
            }
        } else if (online && last > 0) {
            // no login times: count the time since the last check (at most a little more than one interval)
            val add = minOf(now - last, (maxOf(15, store.intervalMin) + 5) * 60_000L)
            val o = store.sampled
            val k = dayKey(now)
            o.put(k, o.optLong(k, 0) + add)
            store.sampled = o
        }
    }

    fun dayStart(t: Long): Long = Calendar.getInstance().apply {
        timeInMillis = t; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun dayKey(t: Long): String = Calendar.getInstance().run {
        timeInMillis = t; "%04d-%02d-%02d".format(get(Calendar.YEAR), get(Calendar.MONTH) + 1, get(Calendar.DAY_OF_MONTH))
    }

    /** Milliseconds played on the day that starts at dayStart. */
    fun playedOn(store: Store, dayStart: Long, sessions: List<LongArray> = store.sessions): Long {
        val dayEnd = Calendar.getInstance().apply { timeInMillis = dayStart; add(Calendar.DAY_OF_MONTH, 1) }.timeInMillis
        var ms = 0L
        for (s in sessions) {
            val a = maxOf(s[0], dayStart); val b = minOf(s[1], dayEnd)
            if (b > a) ms += b - a
        }
        return ms + store.sampled.optLong(dayKey(dayStart), 0)
    }

    /** Played time per day, oldest first, for the last n days (today included). */
    fun lastDays(store: Store, n: Int, now: Long = System.currentTimeMillis()): List<Pair<Long, Long>> {
        val sessions = store.sessions
        val out = ArrayList<Pair<Long, Long>>()
        val c = Calendar.getInstance().apply { timeInMillis = dayStart(now); add(Calendar.DAY_OF_MONTH, -(n - 1)) }
        repeat(n) {
            val d = c.timeInMillis
            out.add(d to playedOn(store, d, sessions))
            c.add(Calendar.DAY_OF_MONTH, 1)
        }
        return out
    }

    data class Streak(val current: Int, val longest: Int, val daysPlayed: Int, val playedToday: Boolean)

    fun streak(store: Store, now: Long = System.currentTimeMillis()): Streak {
        val days = lastDays(store, 400, now)
        val played = days.map { it.second > 0 }
        var longest = 0; var run = 0
        for (p in played) { run = if (p) run + 1 else 0; longest = maxOf(longest, run) }
        val today = played.last()
        // the streak is still alive today until the day is over
        var cur = 0
        var i = if (today) played.size - 1 else played.size - 2
        while (i >= 0 && played[i]) { cur++; i-- }
        return Streak(cur, longest, played.count { it }, today)
    }

    fun format(ms: Long): String {
        val m = ms / 60_000
        return if (m >= 60) "${m / 60} h ${m % 60} min" else "$m min"
    }
}
