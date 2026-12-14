# MelonClient Companion (Android)

Small Android app next to the MelonClient mod:

- **Players**: the players you track, whether they are online and where (SkyBlock island or game), with a push
  notification when one comes online, goes offline or changes the island.
- **Collections**: your collection amount and Elite leaderboard rank, a graph over time (24 h / 7 d / 30 d / all),
  gain per hour, and an optional rival line.
- **Streak**: your own login streak on Hypixel (days in a row), longest streak, play time today / last 7 days,
  a 30 day bar chart and your recent sessions (from Hypixel's lastLogin/lastLogout), plus an 8 pm reminder.
- **Settings**: your Minecraft name, your Hypixel API key (developer.hypixel.net), how often to check.

Checks run in the background with Android's JobScheduler (every 15 minutes at the most; Android may wait longer to
save battery). No server, no account: everything stays on the phone.

The APK is built by GitHub Actions (`.github/workflows/android.yml`) and attached to a release `app-v<version>`.
