package de.melonclient.companion

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.text.NumberFormat
import java.util.Locale

class MainActivity : Activity() {
    private val BG = 0xFF0B100E.toInt()
    private val CARD = 0xFF141A18.toInt()
    private val GREEN = 0xFF2BD67B.toInt()
    private val RED = 0xFFFF5C5C.toInt()
    private val TEXT = 0xFFE8EDEA.toInt()
    private val MUTED = 0xFF8A968F.toInt()

    private lateinit var store: Store
    private lateinit var content: LinearLayout
    private lateinit var status: TextView
    private val tabButtons = ArrayList<TextView>()
    private var tab = 0
    private var busy = false

    private val d get() = resources.displayMetrics.density
    private fun dp(v: Int) = (v * d).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store(this)
        window.statusBarColor = BG
        window.navigationBarColor = BG
        Notifier.ensureChannel(this)
        PollJob.schedule(this)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        if (store.apiKey.isEmpty() || store.myName.isEmpty()) tab = 3

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(BG) }
        // header: logo, last check, refresh
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(8))
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.logo); adjustViewBounds = true
            layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f); scaleType = ImageView.ScaleType.FIT_START
        }
        val refresh = pillButton("Refresh") { refreshNow() }
        header.addView(logo); header.addView(refresh)
        root.addView(header)
        status = TextView(this).apply { setTextColor(MUTED); textSize = 12f; setPadding(dp(18), 0, dp(18), dp(8)) }
        root.addView(status)

        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(12), dp(4), dp(12), dp(8)) }
        listOf("Players", "Collections", "Streak", "Settings").forEachIndexed { i, name ->
            val b = TextView(this).apply {
                text = name; gravity = Gravity.CENTER; textSize = 14f; setTypeface(typeface, Typeface.BOLD)
                setPadding(0, dp(10), 0, dp(10))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(dp(4), 0, dp(4), 0) }
                setOnClickListener { tab = i; render() }
            }
            tabButtons.add(b); tabs.addView(b)
        }
        root.addView(tabs)

        val scroll = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, dp(12), dp(24)) }
        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
        // Android 15 draws apps edge to edge: keep the content clear of the status bar, camera cutout,
        // navigation bar and keyboard
        root.setOnApplyWindowInsetsListener { v, ins ->
            if (Build.VERSION.SDK_INT >= 30) {
                val bars = ins.getInsets(android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout())
                val ime = ins.getInsets(android.view.WindowInsets.Type.ime())
                v.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            } else {
                @Suppress("DEPRECATION")
                v.setPadding(ins.systemWindowInsetLeft, ins.systemWindowInsetTop, ins.systemWindowInsetRight, ins.systemWindowInsetBottom)
            }
            ins
        }
        root.requestApplyInsets()
        render()
        if (store.apiKey.isNotEmpty() && System.currentTimeMillis() - store.lastRunMs > 60_000) refreshNow()
    }

    override fun onResume() {
        super.onResume()
        if (::content.isInitialized) render()
    }

    // ---------------------------------------------------------------- setup code from the clipboard
    // "melonclient-setup:" + Base64(JSON {name, key, players}) - made from the MelonClient config on the PC

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) checkClipboard(false)  // clipboard can only be read while the app has the focus
    }

    private fun clipText(): String = try {
        val cm = getSystemService(android.content.ClipboardManager::class.java)
        cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()?.trim() ?: ""
    } catch (_: Exception) { "" }

    private fun checkClipboard(manual: Boolean) {
        val t = clipText()
        val i = t.indexOf("melonclient-setup:")
        if (i < 0) {
            if (manual) Toast.makeText(this, "No setup code in the clipboard", Toast.LENGTH_LONG).show()
            return
        }
        val code = t.substring(i + "melonclient-setup:".length).trim().split(Regex("\\s"))[0]
        if (!manual && getSharedPreferences("melon", MODE_PRIVATE).getString("lastSetup", "") == code) return
        val o = try {
            org.json.JSONObject(String(android.util.Base64.decode(code, android.util.Base64.DEFAULT), Charsets.UTF_8))
        } catch (_: Exception) {
            if (manual) Toast.makeText(this, "The setup code is damaged", Toast.LENGTH_LONG).show()
            return
        }
        val name = o.optString("name"); val key = o.optString("key")
        val names = o.optJSONArray("players")
        val list = (0 until (names?.length() ?: 0)).map { names!!.getString(it) }
        AlertDialog.Builder(this).setTitle("Import setup from MelonClient?")
            .setMessage(buildString {
                if (name.isNotEmpty()) append("Name: $name\n")
                if (key.isNotEmpty()) append("Hypixel API key: ${key.take(4)}…${key.takeLast(4)}\n")
                if (list.isNotEmpty()) append("Tracked players: ${list.joinToString(", ")}")
            })
            .setPositiveButton("Import") { _, _ ->
                getSharedPreferences("melon", MODE_PRIVATE).edit().putString("lastSetup", code).apply()
                if (name.isNotEmpty()) store.myName = name
                if (key.isNotEmpty()) store.apiKey = key
                val ps = store.players
                for (n in list) if (ps.none { it.name.equals(n, true) }) ps.add(PlayerState(n))
                store.players = ps
                // the code holds the key: clear the clipboard
                try { getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText("", "")) } catch (_: Exception) {}
                Toast.makeText(this, "Imported", Toast.LENGTH_SHORT).show()
                tab = 0; render(); refreshNow()
            }
            .setNegativeButton("Not now") { _, _ ->
                getSharedPreferences("melon", MODE_PRIVATE).edit().putString("lastSetup", code).apply()
            }.show()
    }

    // ---------------------------------------------------------------- helpers

    private fun round(color: Int, radius: Int, stroke: Int = 0) = GradientDrawable().apply {
        setColor(color); cornerRadius = radius * d
        if (stroke != 0) setStroke(dp(1), stroke)
    }

    private fun pillButton(label: String, onClick: () -> Unit) = TextView(this).apply {
        text = label; setTextColor(0xFF08110C.toInt()); textSize = 13f; setTypeface(typeface, Typeface.BOLD)
        background = round(GREEN, 20); setPadding(dp(16), dp(8), dp(16), dp(8)); setOnClickListener { onClick() }
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = round(CARD, 14, 0xFF1F2A26.toInt())
        setPadding(dp(14), dp(12), dp(14), dp(12))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, dp(6), 0, dp(6)) }
    }

    private fun text(s: String, size: Float = 14f, color: Int = TEXT, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color); if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun input(hint: String, value: String = "", password: Boolean = false) = EditText(this).apply {
        setText(value); this.hint = hint; setHintTextColor(0xFF55605A.toInt()); setTextColor(TEXT); textSize = 15f
        background = round(0xFF0F1513.toInt(), 10, 0xFF26302C.toInt()); setPadding(dp(12), dp(10), dp(12), dp(10))
        setSingleLine(true)
        inputType = if (password) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD else InputType.TYPE_CLASS_TEXT
    }

    private fun addRow(hint: String, button: String, onAdd: (String) -> Unit): LinearLayout {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(4), 0, dp(6)) }
        val e = input(hint).apply { layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(0, 0, dp(8), 0) } }
        row.addView(e)
        row.addView(pillButton(button) {
            val v = e.text.toString().trim()
            if (v.isNotEmpty()) { onAdd(v); e.setText("") }
        })
        return row
    }

    private fun ago(ms: Long): String {
        if (ms <= 0) return "?"
        val s = (System.currentTimeMillis() - ms) / 1000
        return when {
            s < 60 -> "just now"
            s < 3600 -> "${s / 60} min ago"
            s < 86400 -> "${s / 3600} h ${(s % 3600) / 60} min ago"
            else -> "${s / 86400} d ago"
        }
    }

    private fun num(v: Double) = NumberFormat.getIntegerInstance(Locale.US).format(v.toLong())

    // ---------------------------------------------------------------- refresh

    private fun refreshNow() {
        if (busy) return
        busy = true
        status.text = "Checking..."
        Thread {
            try { Poller.runOnce(applicationContext) } catch (_: Throwable) {}
            runOnUiThread { busy = false; render() }
        }.start()
    }

    // ---------------------------------------------------------------- screens

    private fun render() {
        tabButtons.forEachIndexed { i, b ->
            b.setTextColor(if (i == tab) 0xFF08110C.toInt() else TEXT)
            b.background = if (i == tab) round(GREEN, 12) else round(CARD, 12, 0xFF1F2A26.toInt())
        }
        val problem = store.lastProblem
        status.text = when {
            busy -> "Checking..."
            problem.isNotEmpty() -> "⚠ $problem"
            store.lastRunMs > 0 -> "Last check ${ago(store.lastRunMs)} · every ${maxOf(15, store.intervalMin)} min in the background" +
                    (if (store.lastSync.isNotEmpty()) "\n" + store.lastSync else "")
            else -> "Not checked yet"
        }
        status.setTextColor(if (problem.isNotEmpty()) RED else MUTED)
        content.removeAllViews()
        when (tab) {
            0 -> players()
            1 -> collections()
            2 -> streak()
            else -> settings()
        }
    }

    private fun players() {
        content.addView(addRow("Add a player (Minecraft name)", "Track") { name ->
            val list = store.players
            if (list.none { it.name.equals(name, true) }) { list.add(PlayerState(name)); store.players = list }
            render(); refreshNow()
        })
        if (store.apiKey.isEmpty()) content.addView(card().apply {
            addView(text("Hypixel API key missing", 15f, RED, true))
            addView(text("Online status needs your own key from developer.hypixel.net. Add it under Settings.", 13f, MUTED))
        })
        val list = store.players
        if (list.isEmpty()) content.addView(text("No players tracked yet. You get a notification when one comes online, goes offline or changes the island.", 13f, MUTED).apply { setPadding(dp(4), dp(12), dp(4), 0) })
        for (p in list) {
            val c = card()
            val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val dotColor = when { !p.known -> MUTED; p.online -> GREEN; else -> RED }
            top.addView(View(this).apply {
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(dotColor) }
                layoutParams = LinearLayout.LayoutParams(dp(10), dp(10)).apply { setMargins(0, 0, dp(10), 0) }
            })
            top.addView(text(p.name, 17f, TEXT, true).apply { layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) })
            top.addView(text(if (!p.known) "?" else if (p.online) "ONLINE" else "OFFLINE", 12f, dotColor, true))
            c.addView(top)
            if (p.known && p.online) c.addView(text(p.where, 15f, TEXT).apply { setPadding(dp(20), dp(4), 0, 0) })
            val since = if (p.sinceMs > 0) (if (p.online) "since " else "offline since ") + ago(p.sinceMs).removeSuffix(" ago") else ""
            c.addView(text(listOf(since, "checked ${ago(p.checkedMs)}").filter { it.isNotEmpty() }.joinToString(" · "), 12f, MUTED).apply { setPadding(dp(20), dp(2), 0, 0) })
            if (p.error.isNotEmpty()) c.addView(text(p.error, 12f, RED).apply { setPadding(dp(20), dp(2), 0, 0) })
            c.setOnLongClickListener {
                AlertDialog.Builder(this).setTitle("Stop tracking ${p.name}?")
                    .setPositiveButton("Remove") { _, _ -> store.players = store.players.filterNot { it.name.equals(p.name, true) }.toMutableList(); render() }
                    .setNegativeButton("Cancel", null).show()
                true
            }
            content.addView(c)
        }
        if (list.isNotEmpty()) content.addView(text("Hold a player to remove him.", 12f, MUTED).apply { setPadding(dp(4), dp(8), 0, 0) })
    }

    private fun collections() {
        content.addView(addRow("Add a collection (e.g. timite, wheat)", "Add") { q ->
            val list = store.collections
            if (list.none { it.query.equals(q, true) }) { list.add(CollectionCfg(q)); store.collections = list }
            render(); refreshNow()
        })
        if (store.myName.isEmpty()) content.addView(card().apply {
            addView(text("Your Minecraft name is missing", 15f, RED, true))
            addView(text("Set it under Settings to see your collections.", 13f, MUTED))
        })
        // range
        val ranges = listOf("24H" to 86_400_000L, "7D" to 7 * 86_400_000L, "30D" to 30 * 86_400_000L, "ALL" to Long.MAX_VALUE)
        val rr = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(2), 0, dp(4)) }
        ranges.forEachIndexed { i, (n, _) ->
            rr.addView(TextView(this).apply {
                text = n; textSize = 12f; setTypeface(typeface, Typeface.BOLD); gravity = Gravity.CENTER
                setTextColor(if (store.graphRange == i) 0xFF08110C.toInt() else MUTED)
                background = if (store.graphRange == i) round(GREEN, 10) else round(CARD, 10)
                setPadding(dp(14), dp(6), dp(14), dp(6))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, dp(6), 0) }
                setOnClickListener { store.graphRange = i; render() }
            })
        }
        content.addView(rr)
        val span = ranges[store.graphRange.coerceIn(0, 3)].second
        val now = System.currentTimeMillis()
        val list = store.collections
        if (list.isEmpty()) content.addView(text("No collections yet. Every check adds a point to the graph, so it fills up over time.", 13f, MUTED).apply { setPadding(dp(4), dp(12), dp(4), 0) })
        for (c in list) {
            val box = card()
            val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            head.addView(text(c.title.ifEmpty { c.query }.uppercase(), 16f, TEXT, true).apply { layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) })
            if (c.myRank > 0) head.addView(TextView(this).apply {
                text = "#${c.myRank}"; textSize = 13f; setTypeface(typeface, Typeface.BOLD); setTextColor(0xFF08110C.toInt())
                background = round(GREEN, 8); setPadding(dp(8), dp(2), dp(8), dp(2))
            })
            box.addView(head)
            val me = store.myName
            val mine = store.points(c.board, me).filter { span == Long.MAX_VALUE || it.first >= now - span }
            val rival = if (c.rival.isNotEmpty()) store.points(c.board, c.rival).filter { span == Long.MAX_VALUE || it.first >= now - span } else emptyList()
            box.addView(text(if (c.myAmount >= 0) num(c.myAmount) else "–", 26f, GREEN, true).apply { setPadding(0, dp(4), 0, 0) })
            // gain in the shown range and rate per hour
            if (mine.size >= 2) {
                val gain = mine.last().second - mine.first().second
                val hours = (mine.last().first - mine.first().first) / 3_600_000.0
                val rate = if (hours > 0.01) gain / hours else 0.0
                box.addView(text("+${num(gain)} in this range · ${num(rate)}/h", 13f, MUTED))
            }
            if (c.rival.isNotEmpty()) {
                val gap = if (c.rivalAmount >= 0 && c.myAmount >= 0) c.rivalAmount - c.myAmount else Double.NaN
                val line = if (gap.isNaN()) "Rival ${c.rival}: –"
                else if (gap > 0) "Rival ${c.rival} (#${c.rivalRank}) is ${num(gap)} ahead"
                else "You are ${num(-gap)} ahead of ${c.rival} (#${c.rivalRank})"
                box.addView(text(line, 13f, if (!gap.isNaN() && gap <= 0) GREEN else 0xFFFFB347.toInt()))
            }
            val g = GraphView(this)
            g.series = listOfNotNull(
                if (mine.isNotEmpty()) GraphView.Series(me, GREEN, mine) else null,
                if (rival.isNotEmpty()) GraphView.Series(c.rival, RED, rival) else null
            )
            g.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, dp(8), 0, 0) }
            box.addView(g)
            if (c.rival.isNotEmpty()) box.addView(text("— You   — ${c.rival}", 12f, MUTED))
            if (c.error.isNotEmpty()) box.addView(text(c.error, 12f, RED))
            box.setOnLongClickListener {
                AlertDialog.Builder(this).setTitle(c.title.ifEmpty { c.query })
                    .setItems(arrayOf("Set rival", "Remove collection")) { _, which ->
                        if (which == 0) askRival(c) else { store.collections = store.collections.filterNot { it.query.equals(c.query, true) }.toMutableList(); render() }
                    }.show()
                true
            }
            content.addView(box)
        }
        if (list.isNotEmpty()) content.addView(text("Hold a collection to set a rival or remove it. Data: eliteskyblock.com", 12f, MUTED).apply { setPadding(dp(4), dp(8), 0, 0) })
    }

    private fun statBox(label: String, value: String, color: Int = TEXT) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
        background = round(CARD, 14, 0xFF1F2A26.toInt()); setPadding(dp(6), dp(12), dp(6), dp(12))
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(dp(3), dp(6), dp(3), dp(6)) }
        addView(text(value, 17f, color, true).apply { gravity = Gravity.CENTER })
        addView(text(label, 11f, MUTED).apply { gravity = Gravity.CENTER })
    }

    private fun streak() {
        if (store.myName.isEmpty() || store.apiKey.isEmpty()) {
            content.addView(card().apply {
                addView(text("Name or API key missing", 15f, RED, true))
                addView(text("The streak uses your own Hypixel status. Set your Minecraft name and API key under Settings.", 13f, MUTED))
            })
            return
        }
        val now = System.currentTimeMillis()
        val st = Playtime.streak(store, now)
        val days = Playtime.lastDays(store, 30, now)

        val big = card().apply { gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(14), dp(18), dp(14), dp(16)) }
        big.addView(text("\uD83D\uDD25", 34f).apply { gravity = Gravity.CENTER })
        big.addView(text("${st.current}", 54f, GREEN, true).apply { gravity = Gravity.CENTER })
        big.addView(text(if (st.current == 1) "day login streak" else "day login streak", 14f, TEXT, true).apply { gravity = Gravity.CENTER })
        big.addView(when {
            st.playedToday -> text("Today counts ✓", 13f, GREEN)
            st.current > 0 -> text("Join Hypixel today to keep it!", 13f, 0xFFFFB347.toInt())
            else -> text("Join Hypixel today to start a streak", 13f, MUTED)
        }.apply { gravity = Gravity.CENTER; setPadding(0, dp(4), 0, 0) })
        if (store.selfOnline) big.addView(text("● Online now · ${store.selfWhere}", 13f, GREEN).apply { gravity = Gravity.CENTER; setPadding(0, dp(6), 0, 0) })
        content.addView(big)

        val week = days.takeLast(7).sumOf { it.second }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(statBox("today", Playtime.format(days.last().second), GREEN))
        row.addView(statBox("last 7 days", Playtime.format(week)))
        row.addView(statBox("longest streak", "${st.longest} d"))
        content.addView(row)

        val chart = card()
        val playedDays = days.count { it.second > 0 }
        chart.addView(text("Last 30 days", 15f, TEXT, true))
        chart.addView(text(if (playedDays > 0) "$playedDays days played · ${Playtime.format(days.sumOf { it.second } / playedDays)} on an average day" else "No play time recorded yet", 12f, MUTED))
        chart.addView(BarView(this).apply {
            this.days = days
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, dp(10), 0, 0) }
        })
        content.addView(chart)

        val sess = store.sessions.takeLast(8).reversed()
        val sc = card()
        sc.addView(text("Recent sessions", 15f, TEXT, true))
        val df = java.text.SimpleDateFormat("dd.MM  HH:mm", Locale.getDefault())
        val tf = java.text.SimpleDateFormat("HH:mm", Locale.getDefault())
        if (sess.isEmpty()) sc.addView(text(if (store.sampled.length() > 0) "Hypixel hides your login times, so the time is counted from the checks while you are online." else "None yet. Sessions show up after the next checks.", 12f, MUTED))
        for (s in sess) {
            val open = s[2] == 1L
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(6), 0, 0) }
            r.addView(text(df.format(java.util.Date(s[0])) + " – " + (if (open) "now" else tf.format(java.util.Date(s[1]))), 14f, TEXT)
                .apply { layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) })
            r.addView(text(Playtime.format(s[1] - s[0]), 14f, if (open) GREEN else MUTED, open))
            sc.addView(r)
        }
        content.addView(sc)
        if (store.selfError.isNotEmpty()) content.addView(text(store.selfError, 12f, RED).apply { setPadding(dp(4), dp(6), 0, 0) })
        val since = if (store.firstSelfCheckMs > 0) java.text.SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(java.util.Date(store.firstSelfCheckMs)) else "now"
        content.addView(text("Counted since $since: Hypixel only tells the last login, so older days cannot be loaded.", 11f, 0xFF55605A.toInt()).apply { setPadding(dp(4), dp(10), dp(4), 0) })
    }

    private fun askRival(c: CollectionCfg) {
        val e = input("Rival name (empty = none)", c.rival)
        val wrap = FrameLayout(this).apply { setPadding(dp(20), dp(8), dp(20), 0); addView(e) }
        AlertDialog.Builder(this).setTitle("Rival for ${c.title.ifEmpty { c.query }}").setView(wrap)
            .setPositiveButton("Save") { _, _ ->
                val list = store.collections
                list.firstOrNull { it.query.equals(c.query, true) }?.apply { rival = e.text.toString().trim(); rivalRank = -1; rivalAmount = -1.0 }
                store.collections = list; render(); refreshNow()
            }.setNegativeButton("Cancel", null).show()
    }

    private fun settings() {
        val c = card()
        c.addView(text("Your Minecraft name", 13f, MUTED))
        val name = input("e.g. MelonKingDe", store.myName); c.addView(name)
        c.addView(text("Hypixel API key", 13f, MUTED).apply { setPadding(0, dp(12), 0, 0) })
        val key = input("from developer.hypixel.net", store.apiKey, password = true); c.addView(key)
        c.addView(text("Needed for the online status. Development keys expire after a few days; then paste a new one here.", 12f, MUTED).apply { setPadding(0, dp(4), 0, 0) })
        content.addView(c)

        val c2 = card()
        c2.addView(text("Check every", 13f, MUTED))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(6), 0, dp(2)) }
        for (m in listOf(15, 30, 60)) {
            row.addView(TextView(this).apply {
                text = "$m min"; textSize = 13f; setTypeface(typeface, Typeface.BOLD); gravity = Gravity.CENTER
                val on = store.intervalMin == m
                setTextColor(if (on) 0xFF08110C.toInt() else TEXT)
                background = if (on) round(GREEN, 10) else round(0xFF0F1513.toInt(), 10, 0xFF26302C.toInt())
                setPadding(dp(16), dp(8), dp(16), dp(8))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, dp(8), 0) }
                setOnClickListener { store.intervalMin = m; PollJob.schedule(this@MainActivity); render() }
            })
        }
        c2.addView(row)
        c2.addView(text("Android allows background checks every 15 minutes at the most and may wait longer to save battery.", 12f, MUTED))
        content.addView(c2)

        val c3 = card()
        c3.addView(text("Notifications", 13f, MUTED))
        fun sw(label: String, get: Boolean, set: (Boolean) -> Unit) = Switch(this).apply {
            text = label; setTextColor(TEXT); textSize = 15f; isChecked = get
            setPadding(0, dp(6), 0, dp(6)); setOnCheckedChangeListener { _, v -> set(v) }
        }
        c3.addView(sw("Player comes online", store.notifyOnline) { store.notifyOnline = it })
        c3.addView(sw("Player goes offline", store.notifyOffline) { store.notifyOffline = it })
        c3.addView(sw("Player changes island or game", store.notifyMove) { store.notifyMove = it })
        c3.addView(sw("Streak reminder at 8 pm if you have not played yet", store.notifyStreak) { store.notifyStreak = it })
        c3.addView(sw("Share checks with MelonClient on the PC (fewer API calls)", store.syncWithPc) { store.syncWithPc = it })
        c3.addView(pillButton("Send a test notification") {
            Notifier.player(this, "test", "MelonClient Companion", "Notifications work!")
        }.apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, dp(8), 0, 0) } })
        content.addView(c3)

        content.addView(pillButton("Import setup code from the clipboard") { checkClipboard(true) }.apply {
            gravity = Gravity.CENTER
            setTextColor(TEXT); background = round(0xFF0F1513.toInt(), 20, 0xFF2BD67B.toInt())
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, dp(10), 0, 0) }
        })
        content.addView(pillButton("Save") {
            val changedName = !name.text.toString().trim().equals(store.myName, true)
            store.myName = name.text.toString()
            store.apiKey = key.text.toString()
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()
            if (changedName) store.collections = store.collections.onEach { it.myRank = -1; it.myAmount = -1.0 }
            tab = 0; render(); refreshNow()
        }.apply {
            gravity = Gravity.CENTER; textSize = 16f
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, dp(10), 0, 0) }
        })
        content.addView(text("MelonClient Companion 1.3 · not affiliated with Hypixel or Mojang", 11f, 0xFF55605A.toInt()).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(18), 0, 0)
        })
    }
}
