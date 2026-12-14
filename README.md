# RiftKingExtras (Fabric, Minecraft 26.2, client-side)

## Downloads

| | Newest version | Download |
|---|---|---|
| **MelonClient** (mod) | ![mod](https://img.shields.io/github/v/release/MelonKingDe/RiftKingExtras?filter=v*&label=mod&color=2BD67B) | [Latest release](https://github.com/MelonKingDe/RiftKingExtras/releases/latest) |
| **MelonClient Companion** (Android app) | ![app](https://img.shields.io/github/v/release/MelonKingDe/RiftKingExtras?filter=app-v*&label=app&color=2BD67B) | [MelonClient-Companion.apk](https://github.com/MelonKingDe/RiftKingExtras/releases/latest/download/MelonClient-Companion.apk) |

The newest app APK is always attached to the latest mod release as well.

Extras for Hypixel SkyBlock:

- **Collection tracker HUD:** track up to **7 collections** at once. Each one shows amount, Elite rank, session gain and
  items per hour. Every 5 minutes the mod syncs with Elite; pickups are counted locally in between, so the shown value
  is already right when Elite catches up.
- **Modern HUD:** dark rounded panel with a header, one card per collection and a colored bar on the left of each card.
  The Rift collections have fixed colors: Caducous Stem red, Living Metal Heart blue, Hemovibe dark red, Timite light
  blue, Half Eaten Carrot orange, Wilted Berberis brown, Agaricus Cap light red. Every other collection gets a stable
  color made from its name; to pick your own, set `"color": "#FF8800"` for that collection in
  `config/riftkingextras.json`. A thin line at the bottom of each card shows how much time is left until the rate timer
  pauses. Position **and size** (25% to 200%) are set under Move HUD (`/rke hud`).
- **Dropped items:** dropping an item and picking it up again is no gain (what you dropped is remembered for 5 minutes,
  the time an item needs to despawn). If Elite shows less than the mod shows, pickups of the last 10 minutes are kept
  (Elite can be a few minutes behind), anything beyond that was counted wrongly and is removed from the total and from
  the +N.
- **Gains you did not see:** when the Elite value is higher than what the mod counted (e.g. items taken out of a minion
  menu, or 1 Hemoglass = 160 Hemovibe), the difference is added to the green +N of the session. Items per hour still
  uses only what was seen entering the inventory.
- **Rate timer with auto pause:** the items/hour value is calculated from the time the timer was actually running.
  Each collection has its own timer: the first gain starts it, and it pauses automatically after 60 seconds without a
  gain. The next gain resumes it. Every collection shows **Up** (time the timer was running), **Down** (time it was
  paused) and a status (WAITING / ACTIVE / PAUSED). When the timer pauses, the idle minute is moved from Up to Down, so
  Down is the real pause time and the rate is not dragged down by it. The rate stays frozen while paused. The timer
  A separate **ALL** line shows the overall uptime and downtime of all collections together (active while any
  collection gains, paused after 60 seconds without any gain; its label is green/yellow/gray like the status). The timer
  lines can be switched off in the settings ("Timers in HUD"). Timers only run while you are in a world and restart each
  game session.
- **Minion Time Warp HUD:** a second, separate HUD in the same style. When the chat message "You have successfully
  warped time for your Minion" appears, a **48 hour real-time countdown** starts. The HUD shows the remaining time, when
  it is ready again (your local time), a progress bar and a pulsing READY when you can use it again. The end time is
  saved, so the countdown keeps running while the game is closed. It has its own position and size (`/rke timewarp hud`)
  and can be switched off in the settings. The message on Hypixel is "TIME WARP! You have successfully warped time for
  your Minions!" (the Enchanted Clock sends the same line for the Chocolate Factory and Aging Items, those are ignored).
  The "TIME WARP!" prefix is skipped, then the message has to *start* with the phrase, so other players cannot trigger it
  by typing it in chat. The phrase can be changed with `timewarpMessage` in the config. `/rke timewarp last` shows the
  last chat line the mod saw that contained "warped time", to check what arrives. If you missed the message:
  `/rke timewarp start` starts the timer by hand, `/rke timewarp reset` clears it.
- **Scoreboard HUD:** the Hypixel SkyBlock sidebar redrawn in the same style as the other HUDs (dark rounded panel,
  title in the header, accent colored line, thin separators). The vanilla sidebar is hidden while it is shown.
  - Lines are sorted into elements (date & lobby code, SkyBlock date, time, area, purse/piggy, bits, other currencies,
    objective, slayer quest, events, other lines, footer) plus extras: real time, the Minion Time Warp cooldown, **ping**
    and **server TPS**. The ping is measured with the vanilla ping packets (the tab list shows a fixed 1 ms on Hypixel);
    the TPS is an estimate from the corrections of the world time that the server sends.
    Under `Lines & order` every element can be switched on/off and moved up/down, and separators can be added or removed.
  - Numbers of currency lines can be shown as on Hypixel, short (1.2M) or long (1,234,567).
  - Custom title and custom footer with `&` color codes, accent color, text shadow, text and title alignment, line
    spacing, hiding separators at the start/end, condensing consecutive separators.
  - Hide it while Tab, chat or F3 is open. "Outside SkyBlock" restyles other scoreboards too.
  - Position and size (25% to 200%) with `/rke scoreboard hud`; without a saved position it sits at the right edge,
    vertically centered. While you are not on SkyBlock, the editor shows a sample board.
  - The mod finds the vanilla sidebar HUD element by itself; `/rke scoreboard status` shows what it hooked.
    `/rke scoreboard dump` lists the lines it reads, with the element each one was sorted into.
  - If the vanilla sidebar was visible at startup although "Hide vanilla one" is ON, or the game stops at startup with an
    error mentioning `scoreboard_sidebar`, set `"hideVanilla": false` in `config/riftkingextras-scoreboard.json`.
    Turning the option ON again needs a game restart (turning it OFF works immediately).
- **Inventory HUD:** a fourth HUD in the same style. Top: health bar and mana bar with numbers. Left: the 4 equipment
  items, right: the 4 armor pieces, in the middle your whole inventory (3 rows) above the hotbar, the selected hotbar slot
  is marked. Bottom: speed (left), the rift time bar with its number (middle) and rift damage (right).
  - Every item gets a **1 pixel frame in its rarity color** (taken from the rarity line of the item lore: common,
    uncommon, rare, epic, legendary, mythic, divine, special, very special, ultimate ...). The frame goes around the item
    slot, it does not follow the shape of the item texture.
  - **Rift or not:** the mod detects the Rift (the area line of the sidebar starts with the Rift symbol, or the action
    bar shows the rift time). In the Rift: health from the vanilla hearts, bottom bar = rift time, bottom right = rift
    damage. Everywhere else on SkyBlock: health from the action bar, bottom bar = SkyBlock level and xp to the next
    level (the vanilla xp bar shows both), bottom right = defense. Mana comes from the action bar in both cases.
  - The bars are thin (8 pixels); change `BAR_H` in `InventoryHud.java` if you want another height.
  - It **hides the vanilla hotbar** while it is shown (option, on by default). A second option (also on by default)
    hides the vanilla hearts, armor and food bars, the xp bar with its level number and the action bar. It only shows on
    SkyBlock unless you switch that off.
  - Mana and rift time are read from the action bar ("214/214 Mana", "73m16s Left"), speed and rift damage from the
    tab list. In the Rift the health is not in the action bar, so the bar shows your vanilla hearts (15 hearts = 15/15);
    on the other islands it uses the real health from the action bar. A wrong format only shows "-".
    Speed comes from the tab list when it has a "Speed" line. In the Rift it does not: open `/stats` once, the mod reads the
    speed from the menu and saves it. It also uses that number to calibrate your movement speed attribute, so the shown
    speed then follows equipment changes by itself. Without a calibration the attribute is used as value x 1000.
    `/rke stats` shows which source is used and which 'speed' items the last stats menu had.
    Speed and rift damage show gray while they are the last known values (saved in the config) and in color once the tab
    list has given a fresh one.
    The action bar is read directly from the game, so hiding it does not stop the mod from reading it.
    `/rke stats` shows what was read and what arrives.
  - SkyBlock keeps the equipment out of the normal inventory: the mod reads it when the "Your Equipment and Stats" menu
    (`/stats`) is open, remembers it and saves it in the config.
  - **Ability cooldown timers:** hotbar items with an ability (e.g. Weird Tuba) get a timer. The mod reads the ability
    and its cooldown from the item lore. When you use it, SkyBlock shows its name in the action bar (`-120 Mana (Howl)`):
    that starts the timer. The item is darkened like with the vanilla cooldown, the layer shrinks, and the seconds left
    are shown on it. Cooldown reductions (e.g. from your class) are not known to the mod, so the timer can run longer
    than the real cooldown. Only abilities that cost mana show their name in the action bar, so only those are timed.
    Switch it off with "Ability cooldown timers".
  - The **equipment** is read when the "Your Equipment and Stats" menu (`/stats`) or the loadouts menu (`/loadouts`) is
    open. There are **two sets**: the equipment you wear in the Rift and the one outside of it. Each is remembered
    separately (the set that matches where you are when you open the menu) and the HUD and the inventory screen show
    the set for where you are. Both are saved in the config, so they are still there after a restart (the saved items
    are read again once you are in a world).
  - Settings: `/rke inventory`, position and size: `/rke inventory hud`.
- **Music HUD:** a fifth HUD in the same style, modeled after the SpotifyOverlay mod. The whole HUD takes the **main color of the cover** (option "Cover color", fades smoothly to the next song) and the lyrics field disappears if there are no synced lyrics. It shows what is playing: cover,
  title (long titles scroll), artist, a progress bar with the times, and below it the **synced lyrics** that scroll
  smoothly in time with the song (3, 5 or 7 lines, current line highlighted, timing adjustable in steps of 100 ms).
  - **Works with the free version of Spotify, no Premium and no account link:** the song comes from the operating
    system's media session (the one behind your media keys), the lyrics come from the free public service
    [LRCLIB](https://lrclib.net) and are fetched while you play, nothing is stored in the mod. If LRCLIB has no synced
    lyrics for a song, the HUD says so.
  - Windows: a small helper program (`RiftKingMusicHelper.exe`, built from `MusicHelper/` and packed into the jar)
    reads the media session. It uses the **.NET 8 Runtime (x64)**, which must be installed on the PC (the plain runtime is
    enough, not the SDK or the Desktop runtime). Linux: install `playerctl`. macOS is not supported.
  - Pause, next and previous song work without Premium: with the keys below, with the buttons in `/rke music`, and with the
    small player at the bottom of the inventory screen (E). (They use the media controls of the system; Spotify itself
    may limit skipping on a free account.)
  - Keys (all changeable under Options > Controls): Right = next song, Left = previous, Down = restart the song,
    Up = play/pause, Page Up / Page Down = volume of the Spotify app (the volume shows in the header for a moment).
  - The profanity filter replaces strong swear words in the lyrics with stars (option, on by default).
  - Settings: `/rke music`, position and size: `/rke music hud`, `/rke music status` shows the source, the song, the
    lyrics state and the cover. Without a song playing the editor shows a sample.
- **Inventory screen (key E):** all features of the RiftKingInv mod, in the style of the HUDs. The normal inventory is
  replaced by a dark rounded panel with the RiftKingExtras header: armor on the left, the four **equipment** items
  (necklace, cloak, belt, gloves) on the right, your character in the middle, the inventory and hotbar below. Every slot
  has a **1 pixel frame and a light background in the rarity color** of its item (gray frame for an item without
  rarity, dark gray for an empty slot). Two columns of dark gray-purple **menu buttons** sit at the sides, exactly as
  tall as the armor and equipment slots; left click and right click open different SkyBlock menus (hover for the
  command): COL = collection / recipes, QST = quests / chapters, SKL = skills / levels, GDE = guides, CFT = craft,
  STO = storage / sacks, PET = pets / loadouts, WRP = warps / is. A click on an equipment slot runs `/stats`.
  At the bottom is a small **music player** (song, previous, play/pause, next). Switch the screen off with
  "Inventory screen" (Inventory category in the settings). **Remove the RiftKingInv jar**, both mods would replace the inventory.
- **All menus in the same style:** every chest-style menu (SkyBlock Menu, Skills, Sacks, Storage, Auction House, ...)
  looks like the inventory screen: dark rounded panel, the menu title in the header, a frame and a light background in
  the rarity color around the slots. The gray glass panes that fill the empty spaces of SkyBlock menus are hidden.
  The slots stay where they are, clicking works as before. Switch it off with "Menus (SkyBlock menu...)" under
  `/rke inventory`.
- **Social XP HUD:** the coop's Social XP (from Elite, the leaderboard `coop-social`, not the solo `social` one), your rank, the **XP gained since the
  game started** (green) and the **time played since the game started**, plus the XP per hour of that time. Between two
  Elite updates (every 5 minutes) the XP you see in the action bar (`+3.5 Social`) is added at once; whatever Elite has
  more than the mod counted, e.g. XP of your coop members, is added to the gain. Settings in the main settings screen
  ("Social XP HUD", "Move Social XP HUD").
- **Storage overlay:** the SkyBlock storage (`/storage`, `/enderchest`, `/backpack`) as one big screen in the style known
  from NotEnoughUpdates, Skyblocker and similar mods: **all 9 ender chest pages and 18 backpacks are always in view** in
  a scrollable panel (mouse wheel, scrollbar, or click on the scrollbar track). When you open a page, you do not get the
  normal storage: the overlay stays and the page you opened is **highlighted** (purple frame), its slots are the real
  ones, so you use it as usual. A click on another page opens it. The other pages show what they contained when you
  last opened them (the server only sends a page when you open it, so pages never opened say "Not opened yet"). Under the
  panel: **shortcut** buttons for every page, a **search** over everything the mod has seen (name and lore; matches get a
  purple frame, everything else is dimmed, page headers show how many were found, and the view jumps to the first match),
  and your **inventory** (move items in and out as in the normal storage). On a small GUI size more pages fit next to each
  other (up to 9 columns). Pages are saved per SkyBlock profile in
  `config/riftkingextras/storage/`, so they are there after a restart. Saved pages are read in the background as soon as
  you join (the items are built a little every tick), so the screen opens with all pages ready; only visible slots are drawn.
  The item models of the stored pages are worked out once and kept while the screen is open (same technique as
  Skysoft), instead of again for every item in every frame; clocks and compasses stay live, player heads refresh every 3 s. `/rke storage` opens the screen anywhere to look at the
  saved pages. Switch it off with "Storage overlay" (Inventory category in the settings).
  - Every page shows its **45 storage slots**: the first row of the menu (the buttons) is hidden and not searched.
  - The panel is exactly as wide as the pages and the scrollbar, your inventory is centered at the bottom, the
    shortcut buttons sit to the left of it.
  - **Storage GUI scale** (Storage overlay settings): sets a separate GUI size for the storage screen only. While it is open, the
    GUI scale of the game is switched to the value you chose (e.g. 2 instead of 3: smaller, so more pages fit), and
    switched back when you leave the storage (also when the game closes). "like game" changes nothing. Note: the scale
    is the game's own GUI scale, so the whole screen gets smaller, not only the pages.
- **Tracker HUD toggle:** "Tracker HUD: ON/OFF" in the main settings screen (`/rke`) hides the whole collection tracker
  HUD, including the player table. Its settings are kept.
- **Collection race:** the HUD of the Collection Tracker mod, in its own look (gold title, green rank chip, purple
  line and border, green / red amounts, GAP in yellow and NEED / DAY in aqua, days left with one decimal, purple progress bar). You against a rival (a player name, or the
  number 1) in one collection, with a goal date. It shows both amounts, **GAP** (or **LEAD** if you are ahead), **NEED /
  DAY** to catch up before the date, the days left, your progress against the rival's amount, your rank, and when it was
  updated. The data comes from Elite every 5 minutes; your own amount is live if the same collection is also in your
  tracker (under Collections). Set it up under `/rke race` ("Collection race..." in the settings): collection (typed
  name, e.g. `Timite`, matched with the Elite leaderboards), rival (`top` or a name), goal date (`dd.MM.yyyy`); "Apply and
  update now" saves and updates. `/rke race refresh` updates by hand.
- **Glow border:** the glowing border of the Collection Tracker mod for **every feature**: a soft pulsing glow and light
  streaks that run along the border of a panel. One main switch, one color (presets or any `#RRGGBB`), one speed, and each
  feature can be switched off separately: tracker, Timewarp HUD, scoreboard, inventory HUD, music, Social XP, race,
  inventory screen, menus and the storage overlay. Settings: `/rke glow` ("Glow border" in the Visuals category). It is
  off by default.
- **Settings screen in the style of a client** (like Lunar Client or NoRisk Client): press **H** or type `/rke`. A sidebar
  with the categories (HUDs, Inventory, Tools, Visuals) and the logo, a grid of **module cards** with animated switches,
  and a **settings page for every module** (click a card or "Settings"): switches, selectors (click the left or right half
  to go back or forward), color swatches and buttons such as "Move HUD". There is a search for modules, the mouse wheel
  scrolls, Escape goes back from a module to the grid. Bigger things (the list of collections, the race, the scoreboard
  lines, the scoreboard texts, the glow color) open their own pages in the same style: a back button, cards with
  text fields, switches and buttons; Enter in a text field runs the main action (e.g. Add). The old button menus were removed in 1.11.0;
  `/rke music`, `/rke scoreboard` and `/rke inventory` open the settings page of that module. The screen has the glow
  border too ("Settings screen" in the glow list).
  The **mushroom helper** has its own switch now ("Tools"), it is on by default like before.
- **Stalking:** type up to 5 player names and a HUD shows for each one whether he is **online** (green) or **offline**
  (red), **where** he is (on SkyBlock the island, e.g. "SkyBlock - Dwarven Mines"; otherwise the game, e.g. "Bed Wars") and
  since when this is the case. Optionally a chat line when someone comes online, goes offline or changes island. It
  asks the Hypixel API (`/v2/status`), which needs **your own Hypixel API key** from developer.hypixel.net (paste it under
  `/rke stalk`). Checks every 30 s to 5 min (default 60 s). Players who switched off "Online Status" in their Hypixel API
  settings always look offline. Settings: `/rke stalk` (or "Stalking" in the settings), `/rke stalk refresh` checks now.
- **Auto Rejoin** (Tools, like the Auto Skyblock Rejoin mod; off by default, a grey area of the Hypixel rules):
  when Hypixel puts you into a lobby or Limbo while you were on SkyBlock, it waits the "SkyBlock rejoin delay", goes
  from Limbo to a lobby with `/lobby`, waits the "Lobby delay" and sends `/play skyblock` (again every 30 s if it did not
  work). Back on SkyBlock it plays a sound (can be switched off) and, after the "warp delay", warps to the **Garden** (or
  your island, or stays in the hub) until you are there. **Auto reconnect**: on the disconnect screen it reconnects to
  Hypixel after the "Reconnect delay" (not if the reason mentions a ban). It does nothing if you left SkyBlock yourself
  (`/lobby`, `/l`, `/limbo`, `/play` of another game, or leaving the server). A small box at the top shows the countdown.
  All delays are sliders (drag, or click the value box: left half -1, right half +1).
- **Command Keybinds** (Tools, `/rke keybinds`): a key runs commands, e.g. `wardrobe`, `warp garden`, `call phillip`.
  Type the command (the `/` is optional; several commands separated by `;` are sent one after the other), press "Add",
  then press the key. Keys can be any keyboard key or the middle / side mouse buttons, optionally with Shift, Ctrl or
  Alt. Every bind has its own on/off switch and an "In menus" switch (also run while a chest or the inventory is open);
  "Allow all binds while a menu is open" does that for all. Never in the chat, on signs, or while you type in a text
  field. Edit changes the command, Delete removes it, Reset (click twice) deletes all. Saved in
  `config/riftkingextras-keybinds.json`.
- **Main menu** (Visuals, on by default): the Minecraft main menu in the style of an own client. The panorama behind a
  dark veil with drifting purple particles, a sidebar that slides in with the logo, "RIFTKING CLIENT" and big buttons
  (Join Hypixel highlighted at the top, Singleplayer, Multiplayer, Options, RiftKingExtras, Mods if Mod Menu is
  installed, Quit), small buttons for Language and Accessibility, a profile card with your skin face (with hat layer) and name at the top right and a
  status bar (Minecraft version, number of mods, clock, Mojang copyright). "Vanilla menu" shows the normal menu once.
- **Better F3** (Visuals, `/rke f3`; the features of the BetterF3 mod, own code): F3 shows modules instead of the
  vanilla text: Minecraft, FPS, Server (brand, ping, TPS, players), Coordinates, Chunks, Location (dimension, biome,
  light, day, local time), Entities, SkyBlock (area, profile, purse), System (Java, memory, CPU, GPU, display, OS),
  Miscellaneous (game mode, speed, health), Target (block, position, fluid, entity) and Help. You can order them,
  put each on the left or right, switch whole modules or single lines off, give each module a name and a value color,
  add or remove empty lines, add an empty line after every module, switch the text shadow, choose the background,
  the text size and the speed of the slide animation, open F3 automatically when joining, and hide the sidebar and
  boss bar while F3 is open. When an F3 chart (FPS, profiler, network) is open, the vanilla F3 screen is shown.
- **Viewmodel** (Visuals): the item in your hand in first person. **Offset** X / Y / Z, **Scale** X / Y / Z, **Rotation**
  X / Y / Z (sliders; the left hand is mirrored), **Swing speed** (10-300 %), **No Haste** (the swing speed ignores Haste
  and Mining Fatigue) and **No equip animation** (a new item appears at once, without lowering and raising). "Reset
  all" goes back to the normal look. Saved in `config/riftkingextras-viewmodel.json`.
- **AFK animation** (Visuals, cosmetic, only you see it): after a few seconds (2-60, default 5) without hitting, using an
  item, opening a menu or changing the item, the item in your hand plays an idle animation until you do something:
  **Inspect** (raised and turned to show one side, then the other, like inspecting a knife in CS:GO), **Spin** (a quick
  double twirl) or **Flip** (tossed up, one turn, caught). Speed 25-300 %.
- **Fixes** (new category in the settings; most are based on the same Minecraft methods as Skysoft):
  - **Keep cursor position**: when Minecraft briefly closes and reopens an inventory (as SkyBlock menus often do), the
    mouse stays where it was instead of jumping to the middle (within 1-5 s).
  - **Vanilla interface**: hide the recipe book in the inventory (on SkyBlock), the grey cooldown over Shortbows, the
    status effects at the top right.
  - **Menu buttons**: hide any button of the title screen or the pause menu (Realms, Language, Accessibility, Report
    Bugs, ...). The list fills itself with the buttons the mod has seen; you can also type a button text.
    **Join Hypixel**: the Multiplayer button on the title screen gets a "Join Hypixel" button beside it (connects to
    mc.hypixel.net).
  - **Entity fixes** (SkyBlock): hide dead entities during their death animation (with their nameplate), glitch mobs
    (mob player models without a nameplate that Hypixel left behind) and bugged nameplates (mob nameplates with no mob
    under them).
  - **No crop rotation**: crops without the random position offset and model rotation, only in the Garden or everywhere.
  - **Death sound**: a sound (Anvil, Wither, Ghast or Blaze) with its own volume when you die on SkyBlock.
  - **Centered crosshair**: the crosshair sits in the exact middle of the window.
  - **Keep server resource packs**: when a server sends a resource pack whose content (hash) is already loaded, it is
    not loaded again, so there is no loading screen (the server is told it was applied). The Hypixel SkyBlock pack
    (resourcepacks.hypixel.net/SkyBlock/) also stays loaded when you leave SkyBlock or the server, so going back is
    instant; if Hypixel updates the pack, the new one replaces the old one. Own implementation of the idea of the "Server
    Resource Pack Checker" mod (no code of it is used, that mod is "All Rights Reserved").
  Not built: "Player Head Skin Fix" (it needs deep changes in the skin loading that cannot be checked without a build).
- **Inventory buttons** (Inventory category; like Skysoft's): up to 32 buttons around the RiftKingExtras inventory screen
  (8 above, 8 below, 8 left, 8 right) that run a command (several with `;`). The small **+** in the top right corner
  of the inventory switches the edit mode: every free place shows a "+", a click opens the editor (command, a key that
  runs the button while the inventory is open, background, icon), dragging moves a button, the arrow keys move it one
  pixel, the mouse wheel resizes it (0.5x to 2x) and R resets it. Backgrounds: **RiftKing** (the dark rounded panel
  with the purple edge of the mod, the default) or Dark, Blue, Green, Orange, Purple, Red, Teal. Icons: your own items
  first (SkyBlock items keep their texture), then every Minecraft item, with a search, or the head of any player by
  name (the skin loads by itself). Saved in
  `config/riftkingextras-invbuttons.json`.
- **Tracked players:** add up to 6 player names (`/rke players`). The HUD shows a table with each player's collection,
  amount and rank and how much more (+) or less (-) you have than them. **Every player has his own collection**: click
  the collection button of a player to switch it, so player 1 can be on Timite while player 2 is on Agaricus Cap. A newly
  added player gets the collection set in "New player's collection". Their values are from the last Elite sync, yours is
  live, so the difference can be off by what Elite has not seen yet. Older configs are converted (all players keep the
  collection they were compared on before).
- **Settings screen** with the RiftKingExtras logo: press **H** (changeable in Options > Controls) or type `/rke`.
  From there: collections, tracked players, move and resize the HUD (sliders, live preview) and a manual sync.
- **Mushroom helper:** when the brown mushroom you look at turns into a red mushroom, the mod sends a single left click
  to break it, 2 to 5 ticks (random) after the change. The click is cancelled if you look away or the block changes in
  between. It never rotates your view, moves you or changes your hotbar slot.

> **Warning:** automatically clicking in reaction to the game state counts as a macro on Hypixel and can get you banned.
> You use this at your own risk. The tracker HUD alone only reads data.

## Adding collections
Open the settings > Collections and type the collection name as on the Elite leaderboard, e.g. `Wilted Berberis`
(leaderboard `wilted-berberis`). The name is also used to count pickups: an item named exactly like that entering your
inventory counts as +1 (not while a menu is open).

Some collections are fed by several items. **Timite** is built in: Youngite, Timite and Obsolite each count as 1 for it.
For any other collection, list the items in `itemNames` of that collection in `config/riftkingextras.json`, e.g.
`"itemNames": ["Item A", "Item B"]`; every listed item counts as 1.

## Commands
```
/rke                 open the settings screen
/rke collections     add or remove tracked collections
/rke players         add or remove tracked players
/rke hud             move the HUD
/rke music           music settings (page of the module)
/rke music hud       move and resize the music HUD
/rke music status    what the music HUD currently reads
/rke inventory       inventory HUD settings (page of the module)
/rke inventory hud   move and resize the inventory HUD
/rke stats           show what the inventory HUD read (health, mana, rift time, speed, items, hooks, ability timers, ping)
/rke scoreboard      scoreboard settings (page of the module)
/rke scoreboard dump  show the sidebar lines the mod reads and how it sorts them (for debugging)
/rke scoreboard status  show how the vanilla sidebar was hooked
/rke session reset   clear the session gain and all timers (they otherwise only reset when the game restarts)
/rke scoreboard hud  move and resize the scoreboard HUD
/rke sync            sync with Elite right now
/rke test            show the raw Elite responses for every collection (for debugging)
```

## Config (config/riftkingextras.json)
`apiBase`, `profilePath` and `rankPath` use the same defaults as the NameTagMod (config/nametaglines.json).
If you changed them there, use the same values here. A fresh config starts with Agaricus Cap.

## Privacy
Your Minecraft UUID is sent to the Elite API (api.eliteskyblock.com) for the lookups. For tracked players, the name is
sent to Mojang (name -> UUID) and the UUID to the Elite API. Please make sure you are allowed to use that API before
sharing the mod with others.

## Building (GitHub)
1. Create a new GitHub repository and upload the contents of this folder (keep `.github/` and `MusicHelper/`).
2. Open the **Actions** tab, wait for the `build` run, then download the artifact **RiftKingExtras-jar**.
3. Put `RiftKingExtras-<version>.jar` (e.g. `RiftKingExtras-1.0.0.jar`) into your `mods` folder (needs Fabric Loader + Fabric API for 26.2, Java 25).

The workflow installs the .NET 8 SDK and builds the Windows music helper into the jar. The helper does not bring its own
runtime, so it stays small; it needs the .NET 8 Runtime on the PC where you play. If a local build has no `dotnet`, the
mod still builds, but the music HUD then only works on Linux.

Local build: `gradle wrapper && ./gradlew build` (JDK 25) -> `build/libs/RiftKingExtras-<version>.jar` (not the `-sources.jar`).

## Version
The version is `mod_version` in `gradle.properties` (now **1.0.0**). It is part of the jar name, shown in the top right
of the settings screen (`/rke`), in the mod list, and printed by `/rke version`. To release a new version, change that
number (e.g. `1.1.0`) and build again.

## If the build fails on API names
The project was written against the API names of the working NameTagMod, but it could not be compiled here.
The places most likely to need a fix:
- `TrackerHud.rect(...)`: the fill method of `GuiGraphicsExtractor` (everything in the HUD is drawn with it)
- `MushroomBreaker`: `mc.hitResult`, `mc.gameMode.startDestroyBlock(...)`, `swing(...)`
- `CollectionTracker.countInInventory`: `getInventory()`, `getHoverName()`
- `InventoryHud`: `Player.getItemBySlot(EquipmentSlot)`, `Player.inventoryMenu`; the selected hotbar slot is found by reflection
- `StorageItemCache` + mixin `GuiGraphicsExtractorAccessor` (`guiRenderState`, `GuiItemRenderState`, `TrackingItemStackRenderState`, `getItemModelResolver().updateForTopItem` - as used by Skysoft on 26.x; if anything fails at runtime it falls back to the normal item drawing)
- `AutoRejoin` (`ClientSendMessageEvents.COMMAND`, `DisconnectedScreen`, `ConnectScreen.startConnecting` found by name, `ServerAddress.parseString`, `mc.getCurrentServer().ip`, `SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1f)`)
- `CommandKeybinds` (`InputConstants.isKeyDown(window, key)`, `GLFW.glfwGetMouseButton(window.handle(), ...)` - as used by Skysoft on 26.2)
- Mixins `ItemInHandRendererMixin` (`renderItem(LivingEntity, ItemStack, ItemDisplayContext, PoseStack, SubmitNodeCollector, int)` HEAD - as Skysoft on 26.2; `tick` TAIL with require = 0, fields of the equip animation by reflection) and `LivingEntitySwingMixin` (`getCurrentSwingDuration` RETURN, as Skysoft)
- Fix mixins: `AbstractRecipeBookScreen` (`init` before `updateScreenPosition`, `initButton`, field `recipeBookComponent`, accessor `RecipeBookComponent.visible`), `GuiGraphicsExtractor.itemCooldown`, `EntityRenderDispatcher.shouldRender`, `BlockStateBase.getSeed/getOffset`, `Hud.extractCrosshair` (redirect of the first `blitSprite`), all with require = 0 except the shadow and accessor fields; `ServerPackManager.pushPack/popPack/popAll` with the shadow fields `packLoadFeedback` and `packs` (as Skysoft), the entries are read by field name (id, hash, activationStatus); Fabric `ScreenEvents.AFTER_INIT` and `Screens.getWidgets`
- Better F3: mixin `DebugScreenOverlay.extractRenderState(GuiGraphicsExtractor)` HEAD (require = 0, as BetterF3); `Minecraft.debugEntries`, `isOverlayVisible`, the chart fields and `rebuildCurrentList` are read by name; lines that need other internal names (server brand, version name, day time, game mode) too
- `ChatOut` (chat line found by name at runtime: gui -> hud -> chat -> addClientSystemMessage)
- `StorageScreen` (`AbstractContainerScreen`: `mouseScrolled`, `mouseDragged`, `keyPressed(KeyEvent)`, `enableScissor`, `Slot.container`/`getContainerSlot()` - these signatures are the ones Skysoft uses on 26.x), `StorageCache` (`ChestMenu.getRowCount()`, item codec like the equipment)
- `RiftContainerScreen` / the menu takeover: `ContainerScreen`, `ChestMenu.getRowCount()`; the screen is swapped at the next tick like the inventory screen
- `SocialHud`: `ManagementFactory...getStartTime()` (wrapped, falls back to the first use)
- `mixin/SlotAccessor`, `mixin/AbstractContainerScreenAccessor`, `RiftInventoryScreen`: taken over from RiftKingInv, which builds on 26.2 (item drawing, `fill`, `text(Component)`, tooltips and the character preview are verified by it)
- `ItemRarity`: `DataComponents.LORE` / `ItemLore.lines()`
- `EquipmentStore`: `ItemStack.CODEC`, `RegistryOps.create(JsonOps.INSTANCE, ...)`, `mc.level.registryAccess()`
- `NetStats`: `mc.level.getGameTime()`, `ClientPacketListener.getPlayerInfo(UUID)`, `PlayerInfo.getLatency()`
- `AbilityCooldowns`: `DataComponents.LORE` / `ItemLore.lines()`
- `NetStats` / `mixin/ClientPacketListenerMixin`: the ping packets are found by reflection, the mixin (`handlePongResponse`) is optional (`require = 0`); without an answer the ping shows "-" (`/rke stats` explains)
- `StatsTracker`: `mc.getConnection().getOnlinePlayers()`, `PlayerInfo.getTabListDisplayName()`
- `MusicArt`: `NativeImage.read(...)`, `DynamicTexture`, `TextureManager.register(...)`, `RenderPipelines.GUI_TEXTURED` (copied from the SpotifyOverlay code, which runs on 26.1)
- `MusicKeybinds`: `InputConstants.KEY_RIGHT/LEFT/UP/DOWN/PAGEUP/PAGEDOWN`
- `MusicHelper/`: the C# helper needs the .NET 8 SDK; if the Windows part does not build, send me the log of the `buildMusicHelper` step
- `ScoreboardReader`: the scoreboard classes (`Scoreboard`, `Objective`, `PlayerScoreEntry`, `PlayerTeam`, `DisplaySlot`)
- `RiftKingExtrasClient`: `HudElementRegistry.replaceElement(...)` with the id `scoreboard_sidebar`
- `ScoreboardHud`: `text(...)` with a `Component`, `mc.debugEntries.isOverlayVisible()`, `mc.options.keyPlayerList.isDown()`
- `RiftKingExtrasClient`: `ClientReceiveMessageEvents.GAME` (chat message for the Timewarp timer)
- `CollectionsScreen` / `TrackedPlayersScreen`: `EditBox.getValue()` / `setHint(...)`

## Logo
The logo is a crystal split by a rift next to "RKE" and "RiftKing Extras" (`textures/gui/logo.png`); the mod icon
(`assets/riftkingextras/icon.png`, shown in Mod Menu) is the crystal alone on a dark tile; the same small crystal (`textures/gui/crystal.png`) stands in front of "RIFTKING EXTRAS" in every HUD header and the inventory screen, and (option "Show logo", scoreboard texts) in front of the scoreboard title.

## Credits
The Better F3 feature follows the BetterF3 mod by cominixo / TreyRuffy (MIT License); the code here is written
for this mod.

The collection race and the glow border come from the Collection Tracker mod (also by MelonKingDe, MIT).

The storage overlay is modeled after the storage overlay of Skysoft (GPL-3.0). RiftKingExtras only copies how it
behaves, the code is its own and no code of Skysoft is used.

The inventory screen comes from RiftKingInv (also by MelonKingDe).

The music HUD is modeled after the SpotifyOverlay mod (CC0, public domain); `MusicHelper/` is a rewrite of its helper and
`VolumeControl.cs` comes from it.

The scoreboard feature set is modeled after the CustomScoreboard mod by meowdding (LGPL 2.1), used with its author's
friend's permission for personal use. RiftKingExtras contains its own implementation and no code from that mod.

## Credits
The dye features are based on [DyeAddons](https://github.com/AlexanderMartens/DyeAddons) by Anlg, licensed under the
Apache License 2.0 (see `LICENSE-DyeAddons`). The code was moved into the package `de.example.riftkingextras.dyes`
and adapted for RiftKingExtras.
Doomscroll (YouTube Shorts, Reels and TikTok in game) is based on [Doomscroll](https://github.com/FlxmeMC/doomscroll) by
xFlxme, MIT license (see `LICENSE-Doomscroll`), moved into the package `de.example.riftkingextras.doomscroll`.
Frame blending is based on [Blend Frames](https://github.com/BRUNOXUU/blend-frames) by Brunu, MIT license (see
`LICENSE-BlendFrames`), moved into the package `de.example.riftkingextras.blendframes`.
Stylized chat prefixes follow the idea of [SkyOcean](https://github.com/meowdding/SkyOcean); the code and the badge
font are written for RiftKingExtras, no SkyOcean assets are used.

### Chat
Split chat (tabs with rules and own windows), chat heads, smooth chat, highlights, stacked duplicates, longer history,
keep chat when leaving, search, click to copy, text selection, message menu, peek chat and a window look editor.
Settings: RKE settings, category Chat. In the open chat: tab bar on top (+ edits tabs), Ctrl+F searches, drag to
select text, Ctrl/Alt+click copies, right-click or the dots open the message menu, Z (hold) peeks.
